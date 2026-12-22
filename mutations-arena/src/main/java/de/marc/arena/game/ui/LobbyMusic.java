package de.marc.arena.game.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lobby-Radio: volle Notenblock-Lieder aus dem Resource Pack (erzeugt von tools/musik), die gemischt nacheinander laufen.
 * Ohne Pack spielt der Server die kurzen Klassiker Ton für Ton. Alles läuft über den Regler „Musikblöcke“.
 */
public final class LobbyMusic {

    /** Lied aus dem Pack. */
    private record Song(String id, String display, String mood, String genre, Material icon, long millis) {}

    private record Track(Sound sound, float volume, int[][] steps) {}
    /** Kurzes Lied, das der Server selbst spielt. */
    private record Classic(String id, String display, String mood, Material icon, int ticksPerStep, List<Track> tracks, int length) {}

    private static final String RADIO = "radio", OFF = "aus";
    /** So oft läuft ein Klassiker im Radio, bevor der nächste kommt. */
    private static final int CLASSIC_ROUNDS = 4;
    private static final long GAP = 1500;

    /** Was ein Spieler gerade hört. */
    private static final class Playing {
        Song song;
        Classic classic;
        boolean pack;
        long until;
        int step, sub, rounds;
        /** Nächste Lieder im Radio. */
        final List<Song> queue = new ArrayList<>();
    }

    private final GameManager manager;
    private final YamlConfiguration prefs;
    private final Runnable save;
    private final List<Song> songs = new ArrayList<>();
    private final List<Classic> classics = new ArrayList<>();
    private final Map<UUID, Playing> playing = new HashMap<>();

    LobbyMusic(GameManager manager, YamlConfiguration prefs, Runnable save) {
        this.manager = manager;
        this.prefs = prefs;
        this.save = save;
        buildClassics();
        try (InputStream in = manager.plugin().getResource("lobbymusik.json")) {
            if (in != null) for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                Material icon = Material.matchMaterial(o.get("icon").getAsString());
                songs.add(new Song(o.get("id").getAsString(), o.get("titel").getAsString(), o.get("stimmung").getAsString(),
                        o.get("genre").getAsString(), icon == null ? Material.MUSIC_DISC_13 : icon, o.get("ms").getAsLong()));
            }
        } catch (Exception e) { manager.plugin().getLogger().warning("lobbymusik.json: " + e); }
    }

    // ------------------------------------------------------------------ Einstellung

    /** „radio“, „aus“ oder die Kennung eines Liedes in Dauerschleife. */
    private String choice(Player p) {
        String c = prefs.getString(p.getUniqueId() + ".lied");
        if (c != null) return c;
        // frühere Versionen: -1 = aus
        return prefs.getInt(p.getUniqueId() + ".musik", 0) < 0 ? OFF : RADIO;
    }

    private void choose(Player p, String c) {
        prefs.set(p.getUniqueId() + ".lied", c);
        save.run();
    }

    private Song song(String id) { for (Song s : songs) if (s.id().equalsIgnoreCase(id)) return s; return null; }
    private Classic classic(String id) { for (Classic s : classics) if (s.id().equalsIgnoreCase(id)) return s; return null; }

    /** Lied sofort starten; danach geht das Radio weiter. */
    private void playNow(Player p, Song s, Classic c) {
        Playing st = playing.computeIfAbsent(p.getUniqueId(), k -> new Playing());
        silence(p, st);
        st.queue.remove(s);
        start(p, st, s, c);
    }

    /** Eine Zeile für das Haustier-Menü. */
    String status(Player p) {
        if (choice(p).equals(OFF)) return "Aus";
        Playing st = playing.get(p.getUniqueId());
        String n = st == null ? null : title(st);
        return n == null ? "Radio" : "Läuft: <white>" + n;
    }

    private static String title(Playing st) { return st.song != null ? st.song.display() : st.classic != null ? st.classic.display() : null; }

    /** /musik radio | weiter | aus | Liedname */
    boolean command(Player p, String arg) {
        String a = arg.toLowerCase(java.util.Locale.ROOT);
        switch (a) {
            case OFF -> off(p);
            case RADIO -> { choose(p, RADIO); skip(p); }
            case "weiter" -> { choose(p, RADIO); skip(p); }
            default -> {
                Song s = Screen.pack(p) ? song(a) : null;
                Classic c = s == null ? classic(a) : null;
                if (s == null && c == null) return false;
                choose(p, RADIO);
                playNow(p, s, c);
            }
        }
        return true;
    }

    public List<String> names() {
        List<String> out = new ArrayList<>(List.of(RADIO, "weiter", OFF));
        for (Song s : songs) out.add(s.id());
        for (Classic c : classics) out.add(c.id());
        return out;
    }

    private void off(Player p) {
        choose(p, OFF);
        leave(p);
    }

    private void skip(Player p) {
        Playing st = playing.get(p.getUniqueId());
        if (st == null) return;
        silence(p, st);
        next(p, st);
    }

    // ------------------------------------------------------------------ Abspielen

    /** Jeden Tick für Spieler in der Lobby. */
    void tick(Player p) {
        String c = choice(p);
        if (c.equals(OFF)) { leave(p); return; }
        Playing st = playing.computeIfAbsent(p.getUniqueId(), k -> new Playing());
        boolean pack = Screen.pack(p) && !songs.isEmpty();
        // Pack kam gerade erst (beim Laden verstummt alles) oder ist weg: neu anfangen
        if (st.pack != pack) { silence(p, st); st.pack = pack; st.song = null; st.classic = null; }
        if (st.song == null && st.classic == null) { next(p, st); return; }
        if (st.song != null) { if (System.currentTimeMillis() >= st.until) next(p, st); return; }
        classicTick(p, st);
    }

    /** Nächstes Lied: Dauerschleife oder gemischtes Radio ohne Wiederholung, bis alle dran waren. */
    private void next(Player p, Playing st) {
        String c = choice(p);
        Song loop = st.pack ? song(c) : null;
        Classic cl = loop == null ? classic(c) : null;
        if (loop != null || cl != null) { start(p, st, loop, cl); return; }
        if (!st.pack) {
            int i = st.classic == null ? (int) (Math.random() * classics.size()) : classics.indexOf(st.classic) + 1;
            start(p, st, null, classics.get(i % classics.size()));
            return;
        }
        if (st.queue.isEmpty()) {
            st.queue.addAll(songs);
            Collections.shuffle(st.queue);
            if (st.queue.size() > 1 && st.queue.getFirst() == st.song) Collections.swap(st.queue, 0, st.queue.size() - 1);
        }
        start(p, st, st.queue.removeFirst(), null);
    }

    private void start(Player p, Playing st, Song s, Classic c) {
        st.song = s;
        st.classic = c;
        st.step = st.sub = st.rounds = 0;
        if (s == null) return;
        st.until = System.currentTimeMillis() + s.millis() + GAP;
        p.playSound(p, key(s), SoundCategory.RECORDS, 0.7f, 1f);
        if (p.getOpenInventory().getTopInventory().getHolder() instanceof MusicMenu m) m.render();
    }

    private static String key(Song s) { return "mutationsarena:musik." + s.id(); }

    private void silence(Player p, Playing st) { if (st.song != null) p.stopSound(key(st.song), SoundCategory.RECORDS); }

    /** Spieler ist nicht mehr in der Lobby (oder hat die Musik aus). */
    void leave(Player p) {
        Playing st = playing.remove(p.getUniqueId());
        if (st != null) silence(p, st);
    }

    /** Wer die Welt gewechselt hat, bei dem ist der Client schon still. */
    void sweep(World w) {
        for (UUID u : new ArrayList<>(playing.keySet())) {
            Player p = Bukkit.getPlayer(u);
            if (p == null) playing.remove(u); else if (!p.getWorld().equals(w)) leave(p);
        }
    }

    void quit(Player p) { playing.remove(p.getUniqueId()); }

    void stop() { for (UUID u : new ArrayList<>(playing.keySet())) { Player p = Bukkit.getPlayer(u); if (p != null) leave(p); } }

    private void classicTick(Player p, Playing st) {
        Classic song = st.classic;
        if (st.sub == 0) {
            Location l = p.getLocation();
            for (Track t : song.tracks()) {
                int[] notes = t.steps()[st.step % t.steps().length];
                if (notes == null) continue;
                for (int n : notes) p.playSound(l, t.sound(), SoundCategory.RECORDS, t.volume(), (float) Math.pow(2.0, (n - 12) / 12.0));
            }
        }
        if (++st.sub < song.ticksPerStep()) return;
        st.sub = 0;
        st.step = (st.step + 1) % song.length();
        if (st.step == 0 && ++st.rounds >= CLASSIC_ROUNDS) next(p, st);
    }

    // ------------------------------------------------------------------ Klassiker

    /** Notenname (z. B. "C#4") → Notenblock-Stufe 0–24 (F#3 … F#5). */
    private static int note(String s) {
        String[] pcs = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
        String name = s.substring(0, s.length() - 1);
        int oct = s.charAt(s.length() - 1) - '0';
        int pc = 0;
        for (int i = 0; i < pcs.length; i++) if (pcs[i].equals(name)) pc = i;
        return Math.max(0, Math.min(24, oct * 12 + pc - 42));
    }

    /** Spur aus Text: Schritte durch Leerzeichen, "-" = Pause, Akkorde mit "." (z. B. "C4.E4.G4"). */
    private static int[][] parse(String text) {
        String[] tok = text.trim().split("\\s+");
        int[][] out = new int[tok.length][];
        for (int i = 0; i < tok.length; i++) {
            if (tok[i].equals("-")) continue;
            String[] parts = tok[i].split("\\.");
            out[i] = new int[parts.length];
            for (int j = 0; j < parts.length; j++) out[i][j] = note(parts[j]);
        }
        return out;
    }

    /** Begleitung aus Akkorden: je Takt ein Akkord (Töne aufsteigend), Muster = Indizes in den Akkord, -1 = Pause. */
    private static int[][] accompany(String[][] chords, int[] pattern) {
        int[][] out = new int[chords.length * pattern.length][];
        for (int b = 0; b < chords.length; b++)
            for (int i = 0; i < pattern.length; i++) {
                int k = pattern[i];
                if (k < 0) continue;
                out[b * pattern.length + i] = new int[]{note(chords[b][Math.min(k, chords[b].length - 1)])};
            }
        return out;
    }

    private static int[][] pulse(int bars, int[] pattern) {
        int[][] out = new int[bars * pattern.length][];
        for (int b = 0; b < bars; b++)
            for (int i = 0; i < pattern.length; i++) if (pattern[i] > 0) out[b * pattern.length + i] = new int[]{12};
        return out;
    }

    private void add(String id, String display, String mood, Material icon, int tps, Track... tracks) {
        int len = 0;
        for (Track t : tracks) len = Math.max(len, t.steps().length);
        classics.add(new Classic(id, display, mood, icon, tps, List.of(tracks), len));
    }

    private void buildClassics() {
        // C, Am, F, G, C, Em, F, G
        String[] c = {"C4", "E4", "G4", "C5", "E5"}, am = {"A3", "C4", "E4", "A4", "C5"}, f = {"F4", "A4", "C5", "F5"},
                g = {"G3", "B3", "D4", "G4", "B4"}, em = {"E4", "G4", "B4", "E5"}, dm = {"D4", "F4", "A4", "D5"},
                bb = {"A#3", "D4", "F4", "A#4", "D5"}, d = {"D4", "F#4", "A4", "D5", "F#5"};

        // 1) Sternenwalzer – ruhiger Walzer, Harfe + Glocke
        String[][] p1 = {c, am, f, g, c, em, f, g};
        add("sternenwalzer", "Sternenwalzer", "Ruhiger Walzer unter den Sternen", Material.NETHER_STAR, 5,
                new Track(Sound.BLOCK_NOTE_BLOCK_HARP, 0.28f, accompany(p1, new int[]{0, 2, 3, 4, 3, 2})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.35f, accompany(p1, new int[]{0, -1, -1, -1, -1, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BELL, 0.30f, parse(
                        "E5 - D5 - C5 -   C5 - - - A4 -   A4 - C5 - F5 -   D5 - - - B4 -   "
                      + "E5 - G4 - C5 -   B4 - - - G4 -   A4 - C5 - A4 -   D5 - - - - -")));

        // 2) Kupferglocken – verspielt, Glockenspiel + Xylophon
        String[][] p2 = {am, f, c, g, am, f, c, g};
        add("kupferglocken", "Kupferglocken", "Verspieltes Glockenspiel", Material.BELL, 4,
                new Track(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 0.22f, accompany(p2, new int[]{0, 1, 2, 1, 3, 2, 1, 2})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.32f, accompany(p2, new int[]{0, -1, -1, -1, 0, -1, -1, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.30f, parse(
                        "A4 - C5 - E5 - D5 C5   A4 - - - F4 - G4 A4   G4 - E4 - G4 - C5 -   B4 - - - D5 - - -   "
                      + "E5 - D5 - C5 - A4 -   C5 - A4 - F4 - A4 -   G4 - C5 - E5 - D5 -   D5 - B4 - G4 - - -")));

        // 3) Nachtwind – langsam und verträumt, Flöte + Gitarre
        String[][] p3 = {dm, bb, f, c, dm, bb, c, c};
        add("nachtwind", "Nachtwind", "Langsam und verträumt", Material.FEATHER, 6,
                new Track(Sound.BLOCK_NOTE_BLOCK_GUITAR, 0.30f, accompany(p3, new int[]{0, 1, 2, 1, 3, 2, 1, 2})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.30f, accompany(p3, new int[]{0, -1, -1, -1, -1, -1, -1, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.32f, parse(
                        "D5 - - - - - C5 -   A#4 - - - A4 - F4 -   A4 - - - - - - -   G4 - - - E4 - - -   "
                      + "F4 - A4 - D5 - - -   D5 - C5 - A#4 - - -   C5 - - - E5 - D5 -   C5 - - - - - - -")));

        // 4) Arena-Groove – treibend, Bass + Schlagzeug + Chiptune
        String[][] p4 = {em, c, g, d, em, c, g, d};
        add("arena-groove", "Arena-Groove", "Treibender Kampf-Beat", Material.NETHERITE_SWORD, 3,
                new Track(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.32f, pulse(8, new int[]{1, 0, 0, 0, 1, 0, 1, 0})),
                new Track(Sound.BLOCK_NOTE_BLOCK_SNARE, 0.22f, pulse(8, new int[]{0, 0, 1, 0, 0, 0, 1, 0})),
                new Track(Sound.BLOCK_NOTE_BLOCK_HAT, 0.14f, pulse(8, new int[]{0, 1, 0, 1, 0, 1, 0, 1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.38f, accompany(p4, new int[]{0, -1, -1, 0, 0, -1, 0, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BIT, 0.22f, parse(
                        "E4 - G4 - B4 - G4 E4   C5 - - - G4 - E4 -   D5 - B4 - G4 - B4 D5   F#4 - A4 - D5 - - -   "
                      + "B4 - A4 - G4 - E4 -   G4 - E4 - C5 - - -   D5 - D5 - B4 - G4 -   A4 - F#4 - D4 - - -")));

        // 5) Pixelparty – schnelles Chiptune-Arpeggio
        String[][] p5 = {am, f, c, g, am, f, c, g};
        add("pixelparty", "Pixelparty", "Schnelles Chiptune", Material.SLIME_BALL, 3,
                new Track(Sound.BLOCK_NOTE_BLOCK_BIT, 0.18f, accompany(p5, new int[]{0, 1, 2, 3, 2, 1, 0, 1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.34f, accompany(p5, new int[]{0, -1, 0, -1, 0, -1, 0, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_HAT, 0.12f, pulse(8, new int[]{1, 0, 1, 0, 1, 0, 1, 0})),
                new Track(Sound.BLOCK_NOTE_BLOCK_PLING, 0.24f, parse(
                        "A4 - - C5 - - E5 -   F5 - E5 - C5 - A4 -   G4 - - C5 - - E5 -   D5 - - - B4 - G4 -   "
                      + "A4 - - C5 - - E5 -   F5 - E5 - C5 - A4 -   G4 - C5 - E5 - G4 -   B4 - D5 - - - - -")));
    }

    // ------------------------------------------------------------------ Menü

    void open(Player p, Runnable back) { new MusicMenu(p, back).open(); }

    private final class MusicMenu extends Menu {
        private static final int[] SONG_SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
        private static final int[] CLASSIC_SLOTS = {38, 39, 40, 41, 42};
        private static final int RADIO_SLOT = 3, SKIP = 4, OFF_SLOT = 5, BACK = 49;
        private final Runnable back;

        MusicMenu(Player viewer, Runnable back) { super(viewer, 6, Text.mm("<dark_gray>Lobby-Musik")); this.back = back; }

        @Override
        public void render() {
            for (int s = 0; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
            String c = choice(viewer);
            boolean pack = Screen.pack(viewer);
            Playing st = playing.get(viewer.getUniqueId());
            String now = st == null || c.equals(OFF) ? null : title(st);
            boolean radio = c.equals(RADIO);
            inventory.setItem(RADIO_SLOT, Items.of(Material.JUKEBOX).name((radio ? "<green><bold>" : "<yellow>") + "Radio")
                    .lore("<gray>Alle Lieder gemischt hintereinander").lore(radio ? "<green>✔ An" : "<yellow>Klick: einschalten").glow(radio).hideAll().build());
            inventory.setItem(SKIP, Items.of(Material.SPECTRAL_ARROW).name("<yellow>Nächstes Lied")
                    .lore(now == null ? "<gray>Gerade läuft nichts" : "<gray>Läuft: <white>" + now)
                    .lore("<gray>Lautstärke: Optionen → Musik & Geräusche → <white>Musikblöcke").hideAll().build());
            boolean off = c.equals(OFF);
            inventory.setItem(OFF_SLOT, Items.of(Material.NOTE_BLOCK).name((off ? "<green><bold>" : "<gray>") + "Musik aus")
                    .lore(off ? "<green>✔ Aus" : "<yellow>Klick: ausschalten").glow(off).hideAll().build());
            for (int i = 0; i < songs.size() && i < SONG_SLOTS.length; i++) {
                Song s = songs.get(i);
                long sec = s.millis() / 1000;
                put(SONG_SLOTS[i], s.icon(), s.id(), s.display(), "<aqua>" + s.genre() + " <dark_gray>• <gray>" + sec / 60 + ":" + String.format("%02d", sec % 60),
                        s.mood(), c, pack, !off && st != null && st.song == s);
            }
            for (int i = 0; i < classics.size() && i < CLASSIC_SLOTS.length; i++) {
                Classic s = classics.get(i);
                put(CLASSIC_SLOTS[i], s.icon(), s.id(), s.display(), "<dark_gray>Klassiker", s.mood(), c, true, !off && st != null && st.classic == s);
            }
            inventory.setItem(BACK, Items.of(Material.ARROW).name("<yellow>Zurück").build());
        }

        private void put(int slot, Material icon, String id, String name, String line, String mood, String choice, boolean ok, boolean runs) {
            boolean loop = choice.equals(id);
            Items it = Items.of(icon).name((runs ? "<green><bold>♪ " : ok ? "<yellow>♪ " : "<dark_gray>♪ ") + name).lore(line).lore("<gray>" + mood);
            if (!ok) it.lore("<red>Braucht das Resource Pack <gray>(/arena pack)");
            else {
                if (runs) it.lore("<green>✔ Läuft" + (loop ? " in Dauerschleife" : ""));
                it.lore("<yellow>Linksklick: <gray>abspielen, danach Radio");
                it.lore("<yellow>Rechtsklick: <gray>Dauerschleife");
            }
            inventory.setItem(slot, it.glow(runs).hideAll().build());
        }

        @Override
        public void click(int slot, ClickType type) {
            switch (slot) {
                case BACK -> { back.run(); return; }
                case RADIO_SLOT -> { choose(viewer, RADIO); if (!playing.containsKey(viewer.getUniqueId())) tick(viewer); }
                case SKIP -> { choose(viewer, RADIO); skip(viewer); }
                case OFF_SLOT -> off(viewer);
                default -> {
                    Song s = null;
                    Classic c = null;
                    for (int i = 0; i < SONG_SLOTS.length && i < songs.size(); i++) if (SONG_SLOTS[i] == slot) s = songs.get(i);
                    for (int i = 0; i < CLASSIC_SLOTS.length && i < classics.size(); i++) if (CLASSIC_SLOTS[i] == slot) c = classics.get(i);
                    if (s == null && c == null || s != null && !Screen.pack(viewer)) return;
                    choose(viewer, type.isRightClick() ? s != null ? s.id() : c.id() : RADIO);
                    // läuft es schon, nur den Modus wechseln statt von vorn zu beginnen
                    Playing st = playing.get(viewer.getUniqueId());
                    if (!type.isRightClick() || st == null || s != null && st.song != s || c != null && st.classic != c) playNow(viewer, s, c);
                }
            }
            render();
        }
    }
}
