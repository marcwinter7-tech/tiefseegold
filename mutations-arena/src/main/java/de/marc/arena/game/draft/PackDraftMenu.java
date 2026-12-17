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
import net.kyori.adventure.text.format.NamedTextColor;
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
 * Hintergrund, Karten, Strahlen und Timer sind Bild-Glyphen im Menütitel, animiert über
 * {@code InventoryView#setTitle(String)} ohne Neuöffnen. Klickflächen sind unsichtbare Items mit Tooltip.
 * Karte k belegt die Spalten 3k..3k+2 in den Reihen 0..4, Reihe 5 ist die Leiste.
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
    private final int[] burstUntil = new int[3];
    private final int[] chargeFrom = new int[3];
    private List<String> shownIds = List.of();
    private boolean quake, mythIntro, ready;
    /** Verflucht: Adern-Vignette + Banner. Secret: Abdunkeln, Blitz (0/1), Banner mit Funkenregen, starkes Beben. */
    private boolean curseIntro, secretBlack, secretIntro, quakeStrong;
    private int secretFlash = -1;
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
        steps.clear();
        age = 0;
        picked = -1;
        quake = mythIntro = false;
        curseIntro = secretBlack = secretIntro = quakeStrong = false;
        secretFlash = -1;
        List<Mutation> cards = cards();
        shownIds = ids(cards);
        DraftOffer offer = ap.draft();
        for (int k = 0; k < 3; k++) { phase[k] = BACK; burstUntil[k] = -1; }
        if (offer != null && offer.revealed()) {
            for (int k = 0; k < 3; k++) phase[k] = OPEN;
            ready = true;
            return;
        }
        ready = false;
        List<Integer> order = new ArrayList<>();
        for (int k = 0; k < cards.size() && k < 3; k++) order.add(k);
        order.sort(Comparator.comparingInt(k -> cards.get(k).rarity().ordinal()));
        int t = 10; // 500 ms
        for (int pos : order) {
            int tier = cards.get(pos).rarity().ordinal();
            if (tier >= 3) {
                final int ct = t;
                at(t, () -> {
                    phase[pos] = CHARGE;
                    chargeFrom[pos] = ct;
                    sfx("draft.charge." + tier, 1f);
                });
                if (tier == 7) {
                    // SECRET: langes Aufladen mit Beben → Dunkelheit + Herzschlag → greller Prisma-Blitz → Banner, Funkenregen
                    at(t + 8, () -> quake = true);
                    at(t + 22, () -> { quakeStrong = true; sfx("draft.secret.rise", 1f); });
                    at(t + 34, () -> {
                        quake = false; quakeStrong = false; secretBlack = true; sfx("draft.secret.dark", 1f);
                        // ganzer Bildschirm hinter dem Menü wird schwarz
                        de.marc.arena.game.ui.Screen.title(viewer, de.marc.arena.game.ui.Screen.overlay("fs_black", null), Component.empty(), 4, 30, 0);
                    });
                    at(t + 56, () -> {
                        secretBlack = false; secretFlash = 0; quake = true; quakeStrong = true; sfx("draft.secret.boom", 1f);
                        de.marc.arena.game.ui.Screen.title(viewer, de.marc.arena.game.ui.Screen.overlay("fs_white", null), Component.empty(), 0, 3, 4);
                    });
                    at(t + 58, () -> secretFlash = 1);
                    at(t + 61, () -> { secretFlash = -1; secretIntro = true; secretRays(); });
                    at(t + 80, () -> { quake = false; quakeStrong = false; });
                    at(t + 120, () -> secretIntro = false);
                    t += 61;
                } else if (tier == 6) {
                    // VERFLUCHT: Adern kriechen herein, Banner tropft – unheimlich, aber kürzer als Mythisch
                    at(t + 4, () -> { curseIntro = true; sfx("draft.curse", 1f); });
                    t += 30;
                    at(t + 8, () -> curseIntro = false);
                } else if (tier == 5) {
                    at(t + 6, () -> quake = true);
                    at(t + 18, () -> { mythIntro = true; sfx("draft.thunder", 1f); });
                    t += 42;
                    at(t, () -> { quake = false; mythIntro = false; });
                } else {
                    t += tier == 4 ? 22 : 14;
                }
            }
            final int ot = t;
            at(t, () -> {
                phase[pos] = OPEN;
                if (tier >= 2) burstUntil[pos] = ot + 19;
                sfx("draft.flip", 1f);
                sfx("draft.reveal." + tier, 1f);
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

    /** Secret: kreisende Prisma-Strahlen als Vollbild-Title hinter dem Menü (title_rays_7, 4 Drehstufen). */
    private void secretRays() {
        if (!g.has("title_rays_7_a")) return;
        String[] fr = {"_a", "_b", "_c", "_d"};
        final int[] k = {0};
        de.marc.arena.game.ui.Screen.title(viewer, PackItems.glyphs(g.glyph("title_rays_7_a").chars()), Component.empty(), 0, 70, 12);
        Bukkit.getScheduler().runTaskTimer(match.plugin(), task -> {
            k[0]++;
            if (k[0] > 22 || !viewer.isOnline()) { task.cancel(); return; }
            var gl = g.glyph("title_rays_7" + fr[k[0] % 4]);
            if (gl != null) viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.TITLE, PackItems.glyphs(gl.chars()));
        }, 3L, 3L);
    }

    private void tick() {
        if (!isOpen()) { cancel(); return; }
        age++;
        for (Step s : new ArrayList<>(steps)) {
            if (s.at() <= age) {
                steps.remove(s);
                s.action().run();
            }
        }
        // Ticken in den letzten 10 Sekunden
        if (picked < 0 && match.phase() == Phase.PREPARATION) {
            int secs = match.phaseSecondsLeft();
            if (secs != lastTickSecond) {
                lastTickSecond = secs;
                if (secs <= 10 && secs > 0) sfx("draft.tick", 0.8f);
                renderBar();
            }
        }
        boolean animating = quake || mythIntro || curseIntro || secretBlack || secretIntro || secretFlash >= 0 || !steps.isEmpty();
        if (animating || age % 2 == 0) pushTitle();
    }

    private void cancel() {
        if (task != null) { task.cancel(); task = null; }
    }

    @Override
    public void onClose() { cancel(); }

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

    private String buildTitle() {
        GlyphString t = GlyphString.menuTitle(g);
        int qx = quake ? QUAKE[age % QUAKE.length] * (quakeStrong ? 2 : 1) : 0;
        List<Mutation> cards = cards();
        DraftOffer offer = ap.draft();

        t.glyph("draft_bg", g.pos("draft_bg", "draft_bg_x", -10) + qx);

        // Lichtstrahlen hinter allen Karten (Legendär/Mythisch offen)
        int rk = raysCard(cards);
        if (rk >= 0) cardGlyph(t, anim("rays_" + cards.get(rk).rarity().ordinal(), cards.get(rk).rarity().ordinal() == 6 ? 5 : 3), rk, qx);
        // Secret: alles außer den Karten versinkt im Dunkel
        if (secretBlack) t.glyph("secret_black", g.pos("secret_black", "secret_black_x", -10));

        // Kopfzeile + Restzeit (Vanilla-Zeile des Menütitels)
        if (offer != null && g.line("title") != null) {
            t.color("§7");
            t.text("title", "Draft " + offer.number() + "/" + match.config().draftRounds.size(), 8 + qx);
            if (match.phase() == Phase.PREPARATION) {
                int secs = match.phaseSecondsLeft();
                t.color(secs <= 10 ? "§c" : "§6");
                t.textRight("title", secs + " s", g.layoutInt("timer_text_right", 117) + qx);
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
                    if (tier == 5 || tier == 7) jitter *= 2;
                }
                cardGlyph(t, back, k, qx + jitter);
                continue;
            }
            cardGlyph(t, tier >= 4 ? anim("card_frame_" + tier, 3) : "card_frame_" + tier, k, qx);
            cardGlyph(t, m.kind() == MutationKind.ACTIVE ? "badge_active" : "badge_passive", k, qx);
            cardGlyph(t, "pips_" + m.rarity().tier(), k, qx);
            cardName(t, m, cardCx(k) + qx);
            if (burstUntil[k] >= age && tier >= 2) cardGlyph(t, "card_burst_" + tier, k, qx);
            if (picked >= 0) cardGlyph(t, picked == k ? "card_selected" : "card_dim", k, qx);
        }

        // Leiste: Timer + Reroll + Status
        String timer = "timer_" + timerStage();
        t.glyph(timer, g.pos(timer, "timer_x", 120) + qx);
        String reroll = canReroll() ? "reroll_on" : "reroll_off";
        t.glyph(reroll, g.pos(reroll, "reroll_x", 7) + qx);
        Glyphs.Line st = g.line("draft_status");
        if (st != null) {
            String status = picked >= 0 ? "Gewählt!" : !ready ? "Aufdecken …" : "Karte wählen!";
            int sx = g.layoutInt("draft_status_x", 84);
            status = fit(st, status, g.layoutInt("draft_status_right", 170) - sx);
            t.color(picked >= 0 ? "§a" : "§7");
            t.text("draft_status", status, sx + qx);
            t.white();
        }

        // Verflucht: Adern kriechen (4 Stufen), Banner
        if (curseIntro) {
            t.glyph(anim("curse_flash", 4), g.pos("curse_flash_a", "curse_flash_x", -10));
            t.glyphCentered("curse_banner", 88 + qx / 2);
        }
        // Secret: Funkenregen + Prisma-Banner, darüber der Blitz
        if (secretIntro) {
            t.glyph(anim("secret_sparks", 2), g.pos("secret_sparks_a", "secret_sparks_x", -10));
            t.glyphCentered(anim("secret_banner", 3), 88 + qx);
        }
        if (secretFlash >= 0) t.glyph("secret_flash_" + secretFlash, g.pos("secret_flash_0", "secret_flash_x", -10));
        // Mythisch: Vignette flackert, Banner knallt
        if (mythIntro) {
            if ((age / 2) % 2 == 0) t.glyph("myth_flash", g.pos("myth_flash", "myth_flash_x", -10));
            int bx = g.pos("myth_banner", "myth_banner_x", Integer.MIN_VALUE);
            if (bx != Integer.MIN_VALUE) t.glyph("myth_banner", bx + qx);
            else t.glyphCentered("myth_banner", 88 + qx);
        }
        return t.build();
    }

    /** Name auf der Karte: eine Zeile, sonst zwei Zeilen, sonst klein (ein/zwei Zeilen), sonst gekürzt. */
    private void cardName(GlyphString t, Mutation m, int cx) {
        String name = m.name();
        int max = Math.max(g.layoutInt("card_name_max_width", g.layoutInt("card_name_max", cardW() - 8)), cardW() - 6);
        String color = PackItems.legacy(m.rarity());
        t.color(color);
        try {
            // 1) normale Größe, eine Zeile
            if (fits("card_name", name, max)) { t.textCentered("card_name", name, cx); return; }
            // 2) festgelegte Trennstelle (Wortfuge, card-name-breaks.txt): normal, sonst klein
            String[] fixed = BREAKS.get(name);
            if (fixed != null) {
                if (g.line("card_name_2") != null && fits("card_name", fixed[0], max) && fits("card_name_2", fixed[1], max)) {
                    t.textCentered("card_name", fixed[0], cx);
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
        try (java.io.InputStream in = PackDraftMenu.class.getClassLoader().getResourceAsStream("card-name-breaks.txt")) {
            if (in == null) return map;
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\\|");
                if (p.length != 3) continue;
                boolean atSpace = p[0].length() > p[1].length() && p[0].charAt(p[1].length()) == ' ';
                map.put(p[0], new String[]{atSpace ? p[1] : p[1] + "-", p[2]});
            }
        } catch (java.io.IOException ignored) {
        }
        return map;
    }

    private boolean fits(String line, String text, int max) {
        Glyphs.Line l = g.line(line);
        return l != null && l.width(text) <= max;
    }

    /** Teilt am Leerzeichen (oder Bindestrich) nahe der Mitte. */
    private static String[] split(String name) {
        int best = -1;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if ((c == ' ' || c == '-') && (best < 0 || Math.abs(i - name.length() / 2) < Math.abs(best - name.length() / 2))) best = i;
        }
        if (best <= 0) return null;
        boolean dash = name.charAt(best) == '-';
        return new String[]{name.substring(0, dash ? best + 1 : best).trim(), name.substring(best + 1).trim()};
    }

    private static String fit(Glyphs.Line line, String text, int max) {
        if (line.width(text) <= max) return text;
        String s = text;
        while (s.length() > 1 && line.width(s + ".") > max) s = s.substring(0, s.length() - 1);
        return s.trim() + ".";
    }

    private int raysCard(List<Mutation> cards) {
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
        if (match.phase() != Phase.PREPARATION) return 20;
        return Math.max(0, Math.min(20, Math.round(match.phaseProgress() * 20f)));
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
            viewer.getOpenInventory().setTitle(title);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Items (Klickflächen + Tooltips)

    @Override
    public void render() {
        inventory.clear();
        List<Mutation> cards = cards();
        for (int k = 0; k < 3; k++) {
            int col = k * 3;
            if (k >= cards.size()) continue;
            Mutation m = cards.get(k);
            ItemStack face;
            if (phase[k] != OPEN) {
                face = PackItems.leer(Text.name("<gray>Karte wird aufgedeckt …"), List.of(), null);
            } else {
                face = PackItems.leer(Text.name(CardRenderer.title(m)), lore(m, k), PackItems.rarityStyle(m.rarity()));
            }
            for (int row = 0; row < 5; row++) for (int c = 0; c < 3; c++) inventory.setItem(row * 9 + col + c, face);
            if (phase[k] == OPEN) {
                ItemStack icon = Items.of(m.icon()).name(CardRenderer.title(m)).lore(lore(m, k))
                        .glow(m.rarity().ordinal() >= Rarity.EPIC.ordinal()).hideAll().build();
                inventory.setItem(9 + col + 1, PackItems.styled(icon, PackItems.rarityStyle(m.rarity())));
            }
        }
        renderBar();
    }

    private List<Component> lore(Mutation m, int k) {
        List<Component> l = new ArrayList<>();
        Rarity r = m.rarity();
        l.add(Text.lore(Text.stars(r) + "  " + Text.color(r) + "<bold>" + r.displayName().toUpperCase(java.util.Locale.GERMANY)));
        if (m.kind() == MutationKind.ACTIVE) {
            l.add(Text.lore("<#F4F1FA><bold>⚡ AKTIV</bold> <dark_gray>· <gray>⌚ Abklingzeit <white><bold>" + m.cooldownSeconds() + " s"));
        } else {
            l.add(Text.lore("<#C9C2DC>∞ PASSIV <dark_gray>· <gray>wirkt immer"));
        }
        l.add(Component.empty());
        l.addAll(Text.wrap(PackItems.highlightNumbers(m.description()), 34, NamedTextColor.GRAY));
        if (m.requiresAlly()) l.add(Text.lore("<light_purple>Team-Mutation"));
        if (m.kind() == MutationKind.ACTIVE) l.add(Text.lore("<dark_gray>Fähigkeits-Item in der Hotbar (Rechtsklick)"));
        l.add(Component.empty());
        if (picked == k) l.add(Text.lore("<green><bold>✔ GEWÄHLT"));
        else if (picked >= 0) l.add(Text.lore("<dark_gray>Nicht gewählt"));
        else if (!ready) l.add(Text.lore("<gray>Karten werden aufgedeckt …"));
        else l.add(Text.lore(Text.color(r) + "<bold>» WÄHLEN «</bold> <gray>(Klick)"));
        return l;
    }

    private void renderBar() {
        DraftOffer offer = ap.draft();
        if (offer == null) return;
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
        inventory.setItem(49, timer);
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
        quake = mythIntro = false;
        curseIntro = secretBlack = secretIntro = quakeStrong = false;
        secretFlash = -1;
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
