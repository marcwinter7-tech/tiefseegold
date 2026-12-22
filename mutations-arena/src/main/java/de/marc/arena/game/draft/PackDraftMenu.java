package de.marc.arena.game.draft;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.pack.GlyphString;
import de.marc.arena.game.pack.Glyphs;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.ui.Menu;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draft in der Pack-Optik (Variante A „Kartentisch“, docs/design/DRAFT-DESIGN.md):
 * Hintergrund, Karten, Texte und Timer sind Bild-Glyphen im Menütitel, animiert über
 * {@code InventoryView#setTitle(String)} ohne Neuöffnen. Klickflächen sind unsichtbare Items ohne Tooltip.
 * Karte k belegt die Spalten 3k..3k+2 in den Reihen 0..4, Reihe 5 ist die Leiste. Darunter steht im breiten Feld
 * zu jeder Karte ihr Text. Er ist bewusst nicht anklickbar: die Slots des Spielerinventars liegen versetzt zu den Zeilen.
 */
public final class PackDraftMenu extends Menu implements DraftView {

    private static final int[] QUAKE = {-3, 2, -2, 3, -1, 1};
    private static final String[] ANIM = {"_a", "_b", "_c", "_d"};
    private static final int BACK = 0, CHARGE = 1, OPEN = 2;

    private record Step(int at, Runnable action) {}

    private final ArenaPlayer ap;
    private final DraftService draft;
    private final Match match;
    private final Glyphs g;

    private final List<Step> steps = new ArrayList<>();
    private final int[] phase = new int[3];
    private final int[] chargeFrom = new int[3];
    private List<String> shownIds = List.of();
    private boolean quake, ready;
    /** Vollbild-Szene: Seltenheit (5 Mythisch … 10 Evolution, 0 = keine), Karte, Start-Tick. */
    private static final int[] PRISM = {0xFF6BD5, 0xFFE14D, 0x7CFF8A, 0x4DFFF3, 0x8B7BFF};
    private int fxKind, fxPos, fxStart;
    private boolean fxAfter;
    private String lastFx = "";
    private int lastFxSent;
    private int picked = -1;
    private int age;
    private int lastTickSecond = -1;
    private String lastTitle;
    private BukkitTask task;

    public PackDraftMenu(Player viewer, ArenaPlayer ap, DraftService draft, Match match) {
        super(viewer, 6, PackItems.title("§f"));
        this.ap = ap;
        this.draft = draft;
        this.match = match;
        this.g = PackService.glyphs();
    }

    /** Öffnet mit gleich passendem Titel (Rückseiten bzw. bereits aufgedeckte Karten). */
    @Override
    public void open() {
        setupTimeline();
        render();
        viewer.openInventory(inventory);
        lastTitle = null;
        pushTitle();
        task = Bukkit.getScheduler().runTaskTimer(match.plugin(), this::tick, 1L, 1L);
    }

    // ------------------------------------------------------------------ Ablauf

    private List<Mutation> cards() {
        DraftOffer o = ap.draft();
        return o == null ? List.of() : o.cards();
    }

    private static List<String> ids(List<Mutation> cards) {
        List<String> l = new ArrayList<>();
        for (Mutation m : cards) l.add(m.id());
        return l;
    }

    /** Aufdeck-Ablauf wie im Prototyp (Zeiten in ms → Ticks): seltenste zuletzt, ab Episch Aufladen. */
    private void setupTimeline() {
        stashItems();   // Hotbar-Symbole lägen sonst unter den Karten im Bild; zurück beim Schließen
        steps.clear();
        age = 0;
        picked = -1;
        quake = false;
        List<Mutation> cards = cards();
        shownIds = ids(cards);
        DraftOffer offer = ap.draft();
        for (int k = 0; k < 3; k++) { phase[k] = BACK; }
        if (offer != null && offer.revealed()) {
            for (int k = 0; k < 3; k++) phase[k] = OPEN;
            ready = true;
            return;
        }
        ready = false;
        List<Integer> order = new ArrayList<>();
        for (int k = 0; k < cards.size() && k < 3; k++) order.add(k);
        order.sort(Comparator.comparingInt(k -> cards.get(k).rarity().ordinal()));
        // die Mitte (Mythisch/Verflucht/Secret) wird immer zuletzt aufgedeckt
        if (cards.size() >= 2 && DraftService.showRank(cards.get(1).rarity()) > 0) { order.remove(Integer.valueOf(1)); order.add(1); }
        int t = 10; // 500 ms
        for (int pos : order) {
            int tier = cards.get(pos).rarity().ordinal();
            if (tier >= 3) {
                final int ct = t;
                at(t, () -> {
                    phase[pos] = CHARGE;
                    chargeFrom[pos] = ct;
                    if (tier < 5) sfx("draft.charge." + tier, 1f);
                });
                if (tier >= 5) {
                    // Vollbild-Szene (Secret 8 s, die anderen rund 7 s) – danach liegt die Karte offen
                    at(t, () -> startFx(pos, tier));
                    t += fxLength(tier);
                } else {
                    t += tier == 4 ? 22 : 14;
                }
            }
            final int ot = t;
            at(t, () -> {
                phase[pos] = OPEN;
                sfx("draft.flip", 1f);
                if (tier < 5) sfx("draft.reveal." + tier, 1f);
                render();
            });
            t += 10; // 520 ms
        }
        at(t, () -> {
            ready = true;
            DraftOffer o = ap.draft();
            if (o != null) o.setRevealed(true);
            render();
        });
    }

    private void at(int tick, Runnable r) { steps.add(new Step(tick, r)); }

    // ------------------------------------------------------------------ große Animationen

    /** Ticks bis zum Aufdecken (Ende der Szene). */
    private int fxLength(int tier) { return g.layoutInt("cine_" + tier + "_len", 40); }

    /** Ticks bis zum Ende der Nachwirkung (Strahlen, Flammen, Federn …) nach dem Start. */
    private int fxEnd(int tier) { return fxLength(tier) + 130; }

    /** Alle Sonder-Seltenheiten: durchgehende Vollbild-Szene mit einem durchkomponierten Klang. */
    private void startFx(int pos, int tier) {
        fxKind = tier;
        fxAfter = false;
        fxPos = pos;
        fxStart = age;
        sfx("draft.scene." + tier, 1f);
        viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.SUBTITLE, Component.empty());
        lastFx = "";
    }

    private void fxTick() {
        int e = age - fxStart;
        int D = fxLength(fxKind);
        // ab hier gehört der Bildschirm der Szene: Symbole aus Menü und Inventar würden darüber liegen
        if ((e == 6 && D > 40) || e == D) render();
        fxParticles(e, D);
        pushFx(fxLayers(e, D));
        if (e >= fxEnd(fxKind)) {
            // Nachwirkung vorbei: Vollbild aus, der Heiligenschein bleibt bis zur Wahl
            fxAfter = true;
            clearFxTitle();
        }
    }

    /** Vollbild-Ebenen hinter dem Menü (Title), von hinten nach vorn. */
    private List<String> fxLayers(int e, int D) {
        List<String> l = new ArrayList<>();
        if (e >= 4 && e < D + 6) l.add("fx_cine_black");
        else if (e >= D + 6) {
            if (fxKind == 6) l.add("fx_cfog_1");
            l.add("title_rays_" + fxKind + ANIM[(e / 3) % 4]);
            if (fxKind == 5) l.add("fx_mflame_1_" + (e % 12));
            if (fxKind == 8) l.add("fx_feathers_" + ((e / 3) % 8));
        }
        return l;
    }

    private void menuGlyph(GlyphString t, String name, int dx) {
        Glyphs.Glyph gl = g.glyph(name);
        if (gl == null) return;
        t.glyph(name, (gl.hasX() ? gl.x() : 0) + dx);
    }

    private void pushFx(List<String> names) {
        String key = String.join(",", names);
        if (key.equals(lastFx) && age - lastFxSent < 30) return;
        if (names.isEmpty()) {
            if (!lastFx.isEmpty()) clearFxTitle();
            return;
        }
        if (lastFx.isEmpty()) {
            viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.TIMES,
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ZERO, java.time.Duration.ofSeconds(3), java.time.Duration.ofMillis(400)));
        }
        net.kyori.adventure.text.TextComponent.Builder b = Component.text();
        for (String n : names) b.append(de.marc.arena.game.ui.Screen.overlay(n, null));
        viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.TITLE, b.build());
        lastFx = key;
        lastFxSent = age;
    }

    private void clearFxTitle() {
        if (lastFx.isEmpty()) return;
        viewer.clearTitle();
        lastFx = "";
    }

    /** Partikel im Blickfeld hinter dem Menü (nur für den Spieler sichtbar). */
    private void fxParticles(int e, int D) {
        java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
        switch (fxKind) {
            case 8 -> { if (e > D && e % 5 == 0) view(org.bukkit.Particle.END_ROD, r.nextDouble(-3.5, 3.5), 2.2, 1, 0.01); }
            case 9 -> {
                if (e > D && e % 4 == 0) viewDust(r.nextBoolean() ? 0x35F2FF : 0xFF3EC8, r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 2), 1.6f);
            }
            case 10 -> {
                if (e > D && e % 4 == 0) view(org.bukkit.Particle.CHERRY_LEAVES, r.nextDouble(-3.5, 3.5), 2.2, 1, 0.01);
            }
            case 7 -> {
                if (e > D && e % 3 == 0) viewDust(PRISM[r.nextInt(PRISM.length)], r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 2), 1.4f);
                if (e > D && e % 6 == 0) view(org.bukkit.Particle.END_ROD, r.nextDouble(-3.5, 3.5), r.nextDouble(-1.8, 1.8), 1, 0.01);
            }
            case 5 -> { if (e > D && e % 3 == 0) view(org.bukkit.Particle.SMALL_FLAME, r.nextDouble(-3.5, 3.5), -2.2, 2, 0.04); }
            default -> { if (e > D && e % 6 == 0) view(org.bukkit.Particle.SOUL, r.nextDouble(-3.5, 3.5), -1.8, 1, 0.03); }
        }
    }

    private org.bukkit.Location viewAt(double right, double up) {
        org.bukkit.Location eye = viewer.getEyeLocation();
        org.bukkit.util.Vector f = eye.getDirection().normalize();
        org.bukkit.util.Vector rgt = f.clone().crossProduct(new org.bukkit.util.Vector(0, 1, 0));
        if (rgt.lengthSquared() < 1e-6) rgt = new org.bukkit.util.Vector(1, 0, 0);
        rgt.normalize();
        org.bukkit.util.Vector u = rgt.clone().crossProduct(f).normalize();
        return eye.add(f.multiply(4.5)).add(rgt.multiply(right)).add(u.multiply(up));
    }

    private void view(org.bukkit.Particle part, double right, double up, int count, double speed) {
        try { viewer.spawnParticle(part, viewAt(right, up), count, 0.2, 0.2, 0.2, speed); } catch (Throwable ignored) {}
    }

    private void viewDust(int rgb, double right, double up, float size) {
        try {
            viewer.spawnParticle(org.bukkit.Particle.DUST, viewAt(right, up), 1, 0.3, 0.3, 0.3, 0,
                    new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(rgb), size));
        } catch (Throwable ignored) {}
    }

    private void tick() {
        if (!isOpen()) { cancel(); return; }
        age++;
        // Nach der Wahl vergibt das Match das Inventar neu: bis zum Schließen weglegen, sonst liegt es über den Texten
        if (picked >= 0 && !viewer.getInventory().isEmpty()) { stash = null; stashItems(); }
        for (Step s : new ArrayList<>(steps)) {
            if (s.at() <= age) {
                steps.remove(s);
                s.action().run();
            }
        }
        // Ticken in den letzten 10 Sekunden
        if (picked < 0 && match.phase() == Phase.PREPARATION && !match.waitingForReady()) {
            int secs = match.phaseSecondsLeft();
            if (secs != lastTickSecond) {
                lastTickSecond = secs;
                if (secs <= 10 && secs > 0) sfx("draft.tick", 0.8f);
                renderBar();
            }
        }
        if (fxKind != 0 && !fxAfter) fxTick();
        boolean animating = quake || fxKind != 0 || fxAfter || !steps.isEmpty();
        if (animating || age % 2 == 0) pushTitle();
    }

    private void cancel() {
        if (task != null) { task.cancel(); task = null; }
    }

    @Override
    public void onClose() {
        cancel();
        unstashItems();
        if (fxKind != 0 && age - fxStart < fxLength(fxKind))
            viewer.stopSound(net.kyori.adventure.sound.SoundStop.named(net.kyori.adventure.key.Key.key("mutationsarena", "draft.scene." + fxKind)));
        if (fxKind != 0 && picked < 0) clearFxTitle();
        fxKind = 0;
    }

    private void sfx(String key, float volume) { PackService.sound(viewer, key, volume, 1f); }

    // ------------------------------------------------------------------ Titel (Glyphen)

    private int cardX(int k) { return g.layoutListInt("card_x", k, 9 + k * 54); }

    private int cardW() { return g.layoutInt("card_w", 50); }

    private int cardCx(int k) { return g.layoutListInt("card_center_x", k, cardX(k) + cardW() / 2); }

    /** Animierte Variante (Name_a … _d), sonst der Grundname. */
    private String anim(String base, int speed) {
        String a = base + ANIM[(age / speed) % 4];
        return g.has(a) ? a : base;
    }

    /**
     * Karten-Glyph: das x der Glyphen-Tabelle ist relativ zum linken Kartenrand (card_x),
     * ohne x wird der Glyph auf der Kartenmitte zentriert.
     */
    private void cardGlyph(GlyphString t, String name, int k, int dx) {
        Glyphs.Glyph gl = g.glyph(name);
        if (gl == null) return;
        if (gl.hasX()) t.glyph(name, cardX(k) + gl.x() + dx);
        else t.glyphCentered(name, cardCx(k) + dx);
    }

    // ------------------------------------------------------------------ Vollbild-Szenen (Mythisch bis Evolution)

    /** Nummer des Szenenbilds zum Zeitpunkt e (Ticks seit Start) oder -1. */
    private int cineFrame(int e) {
        if (fxKind == 0 || e < 0) return -1;
        int n = g.layoutInt("cine_" + fxKind + "_n", 0), at = -1;
        if (n == 0 || e >= g.layoutListInt("cine_" + fxKind + "_at", n, 0)) return -1;   // letzter Eintrag = Ende
        for (int i = 0; i < n && g.layoutListInt("cine_" + fxKind + "_at", i, 0) <= e; i++) at = i;
        return at;
    }

    private static String nnn(int i) { return i < 10 ? "00" + i : i < 100 ? "0" + i : "" + i; }

    /** Szenenbild samt Kartenaufschrift über alles legen. */
    private void cinePaint(GlyphString t, int e) {
        int f = cineFrame(e);
        List<Mutation> cards = cards();
        if (f < 0 || fxPos >= cards.size()) return;
        String id = cards.get(fxPos).id();
        menuGlyph(t, "cine_" + fxKind + "_" + nnn(f), 0);
        if (fxKind == 10) menuGlyph(t, "cine_evo_" + id + "_" + nnn(f), 0);
        int from = g.layoutInt("cine_" + fxKind + "_card", 9999);
        if (e >= from && e < fxLength(fxKind)) {
            // Glitch: Aufschrift springt kurz; Evolution: Symbol zeigt nacheinander alle drei Stufen
            int v = fxKind == 9 ? ((e / 3) % 9 == 0 ? 1 : 0) : fxKind == 10 ? ((e - from) / 14) % 3 : 0;
            menuGlyph(t, "cine_card_" + id + "_" + v, 0);
        }
    }

    private boolean scenePlaying() { return fxKind != 0 && age - fxStart < fxLength(fxKind); }

    private org.bukkit.inventory.ItemStack[] stash;

    /** Hotbar während der Szene leeren (die Symbole lägen sonst über dem Bild) … */
    private void stashItems() {
        if (stash != null) return;
        stash = viewer.getInventory().getContents();
        viewer.getInventory().clear();
    }

    /** … und danach unverändert zurückgeben, außer das Match hat inzwischen ein neues Inventar vergeben. */
    private void unstashItems() {
        if (stash == null) return;
        if (viewer.getInventory().isEmpty()) viewer.getInventory().setContents(stash);
        stash = null;
    }

    private String buildTitle() {
        GlyphString t = GlyphString.menuTitle(g);
        int ce = fxKind != 0 ? age - fxStart : -1;
        if (ce >= 6 && ce < fxLength(fxKind) && cineFrame(ce) >= 0) {   // Szene deckt das ganze Menü ab
            cinePaint(t, ce);
            return t.build();
        }
        int qx = quake ? QUAKE[age % QUAKE.length] : 0;
        List<Mutation> cards = cards();
        DraftOffer offer = ap.draft();

        t.glyph("draft_bg", g.pos("draft_bg", "draft_bg_x", -10) + qx);
        // sanftes Leuchten hinter der besten offenen Karte (ab Legendär)
        int best = bestCard(cards);
        if (best >= 0) cardGlyph(t, "card_glow_" + cards.get(best).rarity().ordinal(), best, qx);
        // Kopfzeile + Restzeit
        if (offer != null) {
            t.color("§f");
            t.text("draft_head", "Draft " + offer.number() + "/" + match.config().draftRounds.size(), 5 + qx);
            int right = g.layoutInt("timer_text_right", 171) + 1 + qx;   // letzter Buchstabenabstand zählt nicht mit
            if (match.waitingForReady()) {
                int[] rc = match.readyCount();
                t.color("§a");
                t.textRight("draft_head", "Bereit " + rc[0] + "/" + rc[1], right);
            } else if (match.phase() == Phase.PREPARATION) {
                int secs = match.phaseSecondsLeft();
                t.color(secs <= 10 ? "§c" : "§6");
                t.textRight("draft_head", secs + " s", right);
            }
            t.white();
        }

        for (int k = 0; k < 3 && k < cards.size(); k++) {
            Mutation m = cards.get(k);
            int tier = m.rarity().ordinal();
            if (phase[k] != OPEN) {
                String back = "card_back";
                int jitter = 0;
                if (phase[k] == CHARGE) {
                    back = g.first("card_back_charge_" + tier, "card_back");
                    jitter = ((age - chargeFrom[k]) % 2 == 0) ? 1 : -1;
                    if (tier >= 5) jitter = 0;   // die Szene beginnt mit einer ruhigen, gewöhnlichen Karte
                }
                cardGlyph(t, back, k, qx + jitter);
                continue;
            }
            cardGlyph(t, tier >= 4 ? anim("card_frame_" + tier, 3) : "card_frame_" + tier, k, qx);
            cardGlyph(t, "pips_" + m.rarity().tier(), k, qx);
            cardName(t, m, cardCx(k) + qx);
            t.color(hex(COLORS[tier]));
            t.textCentered("card_kind", kind(m), cardCx(k) + qx);
            t.white();
            if (picked >= 0) cardGlyph(t, picked == k ? "card_selected" : "card_dim", k, qx);
        }

        for (int k = 0; k < 3 && k < cards.size(); k++) if (phase[k] == OPEN) cardText(t, cards.get(k), k, qx);

        // Leiste: Timer + Reroll + Status
        String timer = "timer_" + timerStage();
        t.glyph(timer, g.pos(timer, "timer_x", 3) + qx);
        String reroll = canReroll() ? "reroll_on" : "reroll_off";
        t.glyph(reroll, g.pos(reroll, "reroll_x", 7) + qx);
        Glyphs.Line st = g.line("draft_status");
        if (st != null) {
            String status = picked >= 0 ? "Gewählt!" : !ready ? "Aufdecken …" : "Karte anklicken";
            int sx = g.layoutInt("draft_status_x", 86);
            status = fit(st, status, g.layoutInt("draft_status_right", 170) - sx);
            t.color(picked >= 0 ? "§a" : "§7");
            t.text("draft_status", status, sx + qx);
            t.white();
        }

        if (fxKind == 8 && ce >= fxLength(8) + 6 && picked < 0) menuGlyph(t, "sx_halo_" + ((ce / 6) % 4), qx);
        if (ce >= 0) cinePaint(t, ce);
        return t.build();
    }

    /** Seltenheitsfarben wie im Pack (style.RAR_COL). */
    private static final int[] COLORS = {0xC9CED6, 0x5BD16B, 0x4F8DFF, 0xB067FF, 0xFFB13B, 0xFF3B6B, 0x8BFF3A, 0x4DFFF3,
            0xFFE9A8, 0xFF62D4, 0x4FE0AE};
    private static final int TEXT = 0xC4BED6, NUMBER = 0xFFFFFF, MUTED = 0x8E86A6, OFF = 0x4A4458;

    /** Legacy-Farbcode für eine beliebige Farbe (§x§r§r§g§g§b§b). */
    private static String hex(int rgb) {
        StringBuilder sb = new StringBuilder("§x");
        for (char c : String.format("%06x", rgb).toCharArray()) sb.append('§').append(c);
        return sb.toString();
    }

    private static String kind(Mutation m) {
        return m.kind() == MutationKind.ACTIVE ? "Aktiv · " + m.cooldownSeconds() + " s" : "Passiv";
    }

    /** Zeile im breiten Feld: Name, Seltenheit und Art, darunter die Beschreibung (Zahlen weiß). */
    private void cardText(GlyphString t, Mutation m, int k, int dx) {
        boolean off = picked >= 0 && picked != k;
        String color = hex(off ? OFF : COLORS[m.rarity().ordinal()]);
        int x = g.layoutInt("draft_text_x", -52) + dx, w = g.layoutInt("draft_text_w", 282);
        t.color(color);
        menuGlyph(t, "draft_bar_" + k, dx);
        t.text("draft_n" + k, m.name(), x);
        t.color(hex(off ? OFF : MUTED));
        t.textRight("draft_n" + k, (m.requiresAlly() ? "Team · " : "") + m.rarity().displayName() + " · " + kind(m), x + w);
        List<String> lines = wrap(TEXTS.getOrDefault(m.name(), m.description().replaceAll("<[^>]*>", "")), g.line("draft_t" + k + "_0"), w);
        for (int i = 0; i < lines.size() && i < 2; i++) {
            String line = "draft_t" + k + "_" + i;
            int cx = x;
            for (String[] part : numbers(lines.get(i))) {
                t.color(hex(off ? OFF : part[1] == null ? TEXT : NUMBER));
                cx += t.text(line, part[0].replace('\u00a0', ' '), cx);
            }
        }
        t.white();
    }

    /** Umbruch an Leerzeichen (gleiche Regel wie tools/pack-src/draft_texts.py, das die Länge prüft). */
    private static List<String> wrap(String text, Glyphs.Line line, int max) {
        List<String> out = new ArrayList<>();
        String cur = "";
        // Zahl und Einheit („20 %“, „3 s“) bleiben zusammen
        for (String word : text.replaceAll("(?<=\\d) (?=(%|s)(\\W|$))", "\u00a0").split(" ")) {
            String next = cur.isEmpty() ? word : cur + " " + word;
            if (!cur.isEmpty() && line != null && line.width(next.replace('\u00a0', ' ')) > max) {
                out.add(cur);
                cur = word;
            } else cur = next;
        }
        out.add(cur);
        return out;
    }

    /** Zerlegt eine Zeile in Stücke {Text, Marke}; Marke ist null, außer das Stück ist ein Wort mit Zahl. */
    private static List<String[]> numbers(String line) {
        List<String[]> out = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        for (String word : line.split("(?<= )")) {
            if (word.chars().noneMatch(Character::isDigit)) { plain.append(word); continue; }
            if (!plain.isEmpty()) { out.add(new String[]{plain.toString(), null}); plain.setLength(0); }
            out.add(new String[]{word, "zahl"});
        }
        if (!plain.isEmpty()) out.add(new String[]{plain.toString(), null});
        return out;
    }

    /** Name → Kurzfassung für die langen Beschreibungen (draft-texts.txt). */
    private static final java.util.Map<String, String> TEXTS = loadTexts();

    private static java.util.Map<String, String> loadTexts() {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        for (String line : resource("draft-texts.txt")) {
            int i = line.indexOf('|');
            if (i > 0 && line.charAt(0) != '#') map.put(line.substring(0, i), line.substring(i + 1).trim());
        }
        return map;
    }

    private static String[] resource(String name) {
        try (java.io.InputStream in = PackDraftMenu.class.getClassLoader().getResourceAsStream(name)) {
            return in == null ? new String[0] : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R");
        } catch (java.io.IOException e) {
            return new String[0];
        }
    }

    /** Name auf der Karte: eine Zeile, sonst zwei Zeilen, sonst klein (ein/zwei Zeilen), sonst gekürzt. */
    private void cardName(GlyphString t, Mutation m, int cx) {
        String name = m.name();
        int max = g.layoutInt("card_name_max_width", cardW() - 4) + 1;   // letzter Buchstabenabstand zählt nicht mit
        t.color("§f");
        try {
            // 1) normale Größe, eine Zeile
            if (fits("card_name", name, max)) { t.textCentered("card_name_mid", name, cx); return; }
            // 2) festgelegte Trennstelle (Wortfuge, card-name-breaks.txt): normal, sonst klein
            String[] fixed = BREAKS.get(name);
            if (fixed != null) {
                if (g.line("card_name_2") != null && fits("card_name", fixed[0], max) && fits("card_name_2", fixed[1], max)) {
                    t.textCentered("card_name", fixed[0], cx);
                    t.textCentered("card_name_2", fixed[1], cx);
                    return;
                }
                // passt nur der Trennstrich nicht mehr, entfällt er (der ganze Name steht unten im Text)
                String bare = fixed[0].endsWith("-") ? fixed[0].substring(0, fixed[0].length() - 1) : fixed[0];
                if (fits("card_name", bare, max) && fits("card_name_2", fixed[1], max)) {
                    t.textCentered("card_name", bare, cx);
                    t.textCentered("card_name_2", fixed[1], cx);
                    return;
                }
                if (g.line("card_name_small_2") != null && fits("card_name_small", fixed[0], max) && fits("card_name_small_2", fixed[1], max)) {
                    t.textCentered("card_name_small", fixed[0], cx);
                    t.textCentered("card_name_small_2", fixed[1], cx);
                    return;
                }
            }
            // 3) automatisch zwei Zeilen (an Leerzeichen, sonst mit Trennstrich)
            if (g.line("card_name_2") != null) {
                String[] two = wrapTwo(name, "card_name", "card_name_2", max);
                if (two != null) {
                    t.textCentered("card_name", two[0], cx);
                    t.textCentered("card_name_2", two[1], cx);
                    return;
                }
            }
            // 3) kleine Schrift, eine oder zwei Zeilen
            if (fits("card_name_small", name, max)) { t.textCentered("card_name_small", name, cx); return; }
            if (g.line("card_name_small_2") != null && g.line("card_name_small") != null) {
                String[] two = wrapTwo(name, "card_name_small", "card_name_small_2", max);
                if (two != null) {
                    t.textCentered("card_name_small", two[0], cx);
                    t.textCentered("card_name_small_2", two[1], cx);
                    return;
                }
            }
            Glyphs.Line line = g.line("card_name");
            if (line != null) t.textCentered("card_name", fit(line, name, max), cx);
        } finally {
            t.white();
        }
    }

    /**
     * Teilt einen Namen auf zwei Zeilen: zuerst an Leerzeichen (möglichst ausgewogen), sonst wird das
     * längste Wort mit Trennstrich geteilt. null, wenn es nicht passt.
     */
    private String[] wrapTwo(String name, String l1, String l2, int max) {
        String[] best = null;
        int bestScore = Integer.MAX_VALUE;
        // an Leerzeichen
        for (int i = name.indexOf(' '); i > 0; i = name.indexOf(' ', i + 1)) {
            String a = name.substring(0, i), b = name.substring(i + 1);
            if (fits(l1, a, max) && fits(l2, b, max)) {
                int score = Math.abs(a.length() - b.length());
                if (score < bestScore) { bestScore = score; best = new String[]{a, b}; }
            }
        }
        if (best != null) return best;
        // mit Trennstrich (mindestens 3 Buchstaben je Teil, nicht nach Leerzeichen trennen)
        for (int i = 3; i <= name.length() - 3; i++) {
            char before = name.charAt(i - 1), after = name.charAt(i);
            if (before == ' ' || after == ' ' || before == '-') continue;
            String a = name.substring(0, i) + "-", b = name.substring(i);
            if (a.contains(" ") && b.contains(" ")) continue;
            if (fits(l1, a, max) && fits(l2, b, max)) {
                int score = Math.abs(a.length() - b.length()) * 2 + (isVowel(before) && !isVowel(after) ? 0 : 1);
                if (score < bestScore) { bestScore = score; best = new String[]{a, b}; }
            }
        }
        return best;
    }

    private static boolean isVowel(char c) { return "aeiouäöüyAEIOUÄÖÜY".indexOf(c) >= 0; }

    /** Name → {Zeile 1 (mit Trennstrich, außer bei Leerzeichen), Zeile 2} aus card-name-breaks.txt. */
    private static final java.util.Map<String, String[]> BREAKS = loadBreaks();

    private static java.util.Map<String, String[]> loadBreaks() {
        java.util.Map<String, String[]> map = new java.util.HashMap<>();
        for (String line : resource("card-name-breaks.txt")) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] p = line.split("\\|");
            if (p.length != 3) continue;
            boolean atSpace = p[0].length() > p[1].length() && p[0].charAt(p[1].length()) == ' ';
            map.put(p[0], new String[]{atSpace ? p[1] : p[1] + "-", p[2]});
        }
        return map;
    }

    private boolean fits(String line, String text, int max) {
        Glyphs.Line l = g.line(line);
        return l != null && l.width(text) <= max;
    }

    private static String fit(Glyphs.Line line, String text, int max) {
        if (line.width(text) <= max) return text;
        String s = text;
        while (s.length() > 1 && line.width(s + ".") > max) s = s.substring(0, s.length() - 1);
        return s.trim() + ".";
    }

    private int bestCard(List<Mutation> cards) {
        int best = -1;
        for (int k = 0; k < 3 && k < cards.size(); k++) {
            int tier = cards.get(k).rarity().ordinal();
            if (tier < 4 || phase[k] != OPEN) continue;
            if (picked >= 0 && picked != k) continue;
            if (best < 0 || tier > cards.get(best).rarity().ordinal()) best = k;
        }
        return best;
    }

    private int timerStage() {
        int n = g.layoutInt("timer_steps", 34);
        if (match.phase() != Phase.PREPARATION) return n;
        return Math.max(0, Math.min(n, Math.round(match.phaseProgress() * n)));
    }

    private boolean canReroll() {
        DraftOffer o = ap.draft();
        return o != null && !o.chosen() && ready && picked < 0 && (o.freeRerolls() > 0 || ap.rerollTokens() > 0);
    }

    private void pushTitle() {
        if (!isOpen()) return;
        String title = buildTitle();
        if (title.equals(lastTitle)) return;
        lastTitle = title;
        try {
            de.marc.arena.game.pack.MenuTitles.set(viewer, title);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Items (Klickflächen + Tooltips)

    @Override
    public void render() {
        inventory.clear();
        if (scenePlaying()) return;   // sonst lägen Kartentexte über der Vollbild-Szene
        List<Mutation> cards = cards();
        for (int k = 0; k < 3; k++) {
            int col = k * 3;
            if (k >= cards.size()) continue;
            Mutation m = cards.get(k);
            ItemStack face = quiet(PackItems.leer(Component.empty(), List.of(), null));   // der Text steht unten im Fenster
            for (int row = 0; row < 5; row++) for (int c = 0; c < 3; c++) inventory.setItem(row * 9 + col + c, face);
            if (phase[k] == OPEN) {
                inventory.setItem(9 + col + 1, quiet(Items.of(m.icon())
                        .glow(m.rarity().ordinal() >= Rarity.EPIC.ordinal()).hideAll().build()));
            }
        }
        renderBar();
    }

    private static ItemStack quiet(ItemStack item) {
        item.editMeta(meta -> meta.setHideTooltip(true));
        return item;
    }

    private void renderBar() {
        DraftOffer offer = ap.draft();
        if (offer == null || scenePlaying()) return;
        // Reroll (Spalten 0–2)
        boolean free = offer.freeRerolls() > 0;
        List<Component> rl = new ArrayList<>();
        rl.add(Text.lore(free ? "<green>1 freier Reroll verfügbar" : "<gray>Freier Reroll verbraucht"));
        rl.add(Text.lore("<gray>Reroll-Tokens: <white>" + ap.rerollTokens() + " <dark_gray>(Shop, " + match.config().rerollTokenPrice + " Gold)"));
        rl.add(Text.lore(canReroll() ? "<aqua>Klick: drei neue Karten" : !ready ? "<gray>Warte, bis alle Karten offen sind" : "<red>Kein Reroll mehr"));
        ItemStack reroll = PackItems.leer(Text.name(canReroll() ? "<aqua><bold>Neu würfeln" : "<gray>Neu würfeln"), rl, null);
        for (int s = 45; s <= 48; s++) inventory.setItem(s, reroll);
        // Timer (Spalten 3–5)
        List<Component> tl = new ArrayList<>();
        tl.add(Text.lore("<gray>Restzeit: <white>" + Text.time(match.phaseSecondsLeft())));
        tl.add(Text.lore("<gray>Wer nicht wählt, bekommt eine zufällige Karte."));
        ItemStack timer = PackItems.leer(Text.name("<#FFB13B>Draft " + offer.number() + "/" + match.config().draftRounds.size()), tl, null);
        // Mitte der Leiste ohne Tooltip: dort steht der Mauszeiger beim Öffnen und würde die Karten verdecken
        inventory.setItem(49, quiet(timer.clone()));
        inventory.setItem(50, timer);
        // Status + eigene Mutationen (Spalten 6–7)
        List<Component> sl = new ArrayList<>();
        sl.add(Text.lore(picked >= 0 ? "<green>Gewählt – zurück in die Lobby" : !ready ? "<gray>Karten werden aufgedeckt …" : "<gray>Klick auf eine Karte"));
        sl.add(Component.empty());
        sl.add(Text.lore("<white>Deine Mutationen <gray>(" + ap.mutations().size() + ")"));
        if (ap.mutations().isEmpty()) sl.add(Text.lore("<dark_gray>Noch keine"));
        for (Mutation m : ap.mutations()) sl.add(Text.lore("<gray>• " + Text.color(m.rarity()) + m.name()));
        ItemStack status = PackItems.leer(Text.name("<white>Status"), sl, null);
        inventory.setItem(51, status);
        inventory.setItem(52, status);
        // Partner (2v2) in Spalte 8, sonst Status
        ArenaPlayer partner = null;
        if (ap.side() != null && ap.side().isTeam()) {
            for (ArenaPlayer o : ap.side().members()) if (o != ap) { partner = o; break; }
        }
        if (partner != null && partner.draft() != null) {
            DraftOffer po = partner.draft();
            Items head = Items.of(org.bukkit.Material.PLAYER_HEAD).skull(Bukkit.getOfflinePlayer(partner.uuid()))
                    .name("<light_purple>Karten von " + partner.name())
                    .lore(po.chosen() ? "<green>Hat gewählt" : "<yellow>Wählt noch …").blank();
            for (Mutation pm : po.cards()) {
                boolean pk = pm.id().equals(po.chosenId());
                head.lore((pk ? "<green>✔ " : "<gray>• ") + Text.color(pm.rarity()) + pm.name() + " <dark_gray>(" + pm.rarity().displayName() + ")");
            }
            head.blank().lore("<gray>Sprecht euch für Kombos ab!");
            inventory.setItem(53, head.build());
        } else {
            inventory.setItem(53, status);
        }
    }

    // ------------------------------------------------------------------ DraftView / Klicks

    @Override
    public void refresh() {
        if (picked >= 0) return;
        List<String> now = ids(cards());
        if (!now.equals(shownIds)) {
            DraftOffer o = ap.draft();
            if (o != null) o.setRevealed(false);
            setupTimeline();
            lastTitle = null;
        }
        render();
        pushTitle();
    }

    @Override
    public boolean onChosen(int index) {
        if (!isOpen()) return false;
        picked = index;
        steps.clear();
        fxKind = 0;
        fxAfter = false;
        quake = false;
        for (int k = 0; k < 3; k++) phase[k] = OPEN;
        ready = true;
        List<Mutation> cards = cards();
        int tier = index >= 0 && index < cards.size() ? cards.get(index).rarity().ordinal() : 0;
        // Legendär/Mythisch: großer Klang (draft.pick.4/5 = Pick + erneuter Aufdeck-Klang)
        sfx(tier >= 4 ? "draft.pick." + tier : "draft.pick", 1f);
        at(age + 26, () -> { if (isOpen()) viewer.closeInventory(); });
        render();
        pushTitle();
        return true;
    }

    @Override
    public boolean closing() { return picked >= 0; }

    @Override
    public void click(int slot, ClickType type) {
        if (picked >= 0 || !ready) return;
        if (slot < 45) {
            int k = (slot % 9) / 3;
            if (k < cards().size()) draft.choose(ap, viewer, k);
            return;
        }
        if (slot >= 45 && slot <= 48) {
            if (!canReroll()) { sfx("shop.error", 0.7f); return; }
            draft.reroll(ap, viewer);
        }
    }
}
