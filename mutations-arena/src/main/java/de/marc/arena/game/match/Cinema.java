package de.marc.arena.game.match;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.ui.Screen;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import net.kyori.adventure.title.TitlePart;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vollbild-Abläufe nach den abgenommenen Designs: Runden-Start (start.dc.html), Rundenende (ende.dc.html)
 * und Siegerehrung (matchende.dc.html). Spieler ohne Resource Pack sehen weiterhin die einfachen Vanilla-Titel.
 */
final class Cinema {

    private static final Map<String, String> ARENA_COL = Map.ofEntries(
            Map.entry("saeulenhalle", "#F2E3B3"), Map.entry("schwebende_inseln", "#8FE3FF"), Map.entry("lavagrube", "#FF7A2A"),
            Map.entry("labyrinth", "#7BEA88"), Map.entry("eisfeld", "#B9E6FF"), Map.entry("unterwasser_dom", "#5EE8C8"),
            Map.entry("pilzwald", "#FF6B8A"), Map.entry("amethyst_hoehle", "#C58BFF"), Map.entry("netherfestung", "#FF5A4A"),
            Map.entry("kirschgarten", "#FFB7D5"), Map.entry("tiefe_stadt", "#3FD8E0"),
            Map.entry("endinsel", "#D58BFF"), Map.entry("friedhof", "#9FB4A0"), Map.entry("elderwald", "#7FE08A"),
            Map.entry("pharaonengrab", "#F2C46A"), Map.entry("piratenbucht", "#5EC8FF"), Map.entry("zwergenmine", "#E0A050"),
            Map.entry("riesengarten", "#9BE36B"), Map.entry("uhrwerk", "#E8945A"), Map.entry("einhornwiese", "#FF9AD5"), Map.entry("fallenkeller", "#B0B0A0"),
            Map.entry("ereignishorizont", "#FFAB52"), Map.entry("himmelswal", "#8FE9FF"), Map.entry("mitternachtsexpress", "#FFC24A"),
            Map.entry("blutmond-kathedrale", "#FF3B30"), Map.entry("haende-des-titanen", "#6FE3C4"));
    private static final Map<String, String> ARENA_HINT = Map.ofEntries(
            Map.entry("saeulenhalle", "Zorn der Götter – Blitze schlagen in Funkenkreise ein"),
            Map.entry("schwebende_inseln", "Sturmfront und bröckelnde Brücken"),
            Map.entry("lavagrube", "Vulkanausbruch – Lavafontänen schießen hoch"),
            Map.entry("labyrinth", "Wandernde Hecken und Nachtschatten"),
            Map.entry("eisfeld", "Blizzard – Schneesturm und fallende Eiszapfen"),
            Map.entry("unterwasser_dom", "Mahlstrom und Blasenfontänen"),
            Map.entry("pilzwald", "Sprungpilze und Sporenwolken"),
            Map.entry("amethyst_hoehle", "Kristallresonanz und Höhlenbeben"),
            Map.entry("netherfestung", "Lavafontänen und einstürzende Brücken"),
            Map.entry("kirschgarten", "Frühlingssturm und morsche Brücken"),
            Map.entry("tiefe_stadt", "Das Licht erlischt – und die Decke bröckelt"),
            Map.entry("endinsel", "Schwerelosigkeit und Drachenfeuer vom Himmel"),
            Map.entry("friedhof", "Nachtschatten und der Blutmond"),
            Map.entry("elderwald", "Dunkelheit und Sporenwolken"),
            Map.entry("pharaonengrab", "Sandsturm und der Fluch des Pharaos"),
            Map.entry("piratenbucht", "Kanonenfeuer, Flut und morsche Planken"),
            Map.entry("zwergenmine", "Goldadern, Grubengas und Einsturz"),
            Map.entry("riesengarten", "Gießkanne, Rasenmäher und Pollenflug"),
            Map.entry("uhrwerk", "Überlastung, Kolbenfallen und Dampf"),
            Map.entry("einhornwiese", "Regenbogensegen und Sternschnuppen"),
            Map.entry("fallenkeller", "Die Fallen schnappen zu – und dann kommt das Gas"),
            Map.entry("ereignishorizont", "Sog zum Schwarzen Loch – und der Rand bricht weg"),
            Map.entry("himmelswal", "Das Blasloch schleudert euch in die Luft"),
            Map.entry("mitternachtsexpress", "Im Tunnel schleichen, sonst trifft euch der Balken"),
            Map.entry("blutmond-kathedrale", "Im Mondlicht teilt ihr mehr aus und steckt mehr ein"),
            Map.entry("haende-des-titanen", "Der Blick des Titanen brennt sich in den Boden"));

    private final Match m;
    private final Map<UUID, int[]> roundStart = new HashMap<>();   // kills, deaths für Rundenstatistik
    private final Map<UUID, Double> roundDamage = new HashMap<>();
    private int combatStartTick;

    Cinema(Match match) { this.m = match; }

    private static boolean pack(Player p) { return Screen.pack(p); }

    private TextColor arenaColor() {
        ArenaInfo a = m.arena();
        return TextColor.fromHexString(ARENA_COL.getOrDefault(a == null ? "" : a.id(), "#FFD15C"));
    }

    private String arenaId() { return m.arena() == null ? "" : m.arena().id(); }

    private List<Player> online() {
        List<Player> out = new ArrayList<>();
        for (ArenaPlayer ap : m.players()) {
            Player p = ap.player();
            if (p != null && p.isOnline()) out.add(p);
        }
        return out;
    }

    // ================================================================== Runden-Start

    private int startTotal;
    /** Nach dem Intro einer Special-Arena kennt jeder die Arena schon: kein Emblem, gleich zu VS und 3-2-1. */
    private boolean afterIntro;

    void startRound(int totalTicks, boolean afterIntro) {
        this.afterIntro = afterIntro;
        startTotal = totalTicks;
        roundStart.clear();
        roundDamage.clear();
        for (ArenaPlayer ap : m.players()) {
            roundStart.put(ap.uuid(), new int[]{ap.kills(), ap.deaths()});
            roundDamage.put(ap.uuid(), ap.damageDealt());
        }
        for (Player p : online()) {
            if (!pack(p) || afterIntro) continue;   // nach einem Intro steht das Schwarzbild schon
            // Einblendung aus Schwarz
            Screen.title(p, Screen.overlay("fs_black", null), Component.empty(), 0, 6, 14);
            Screen.sound(p, "start.whoosh", 1f, 1f);
        }
    }

    /** Schwarzbild, hinter dem die Kamera des Intros aufgebaut wird. */
    void introBlack(Player p, int ticks) {
        if (pack(p)) Screen.title(p, Screen.overlay("fs_black", null), Component.empty(), 0, ticks, 6);
    }

    /** @return true, wenn die Pack-Spieler versorgt sind (Vanilla-Countdown nur für die übrigen) */
    void announceTick(int elapsed) {
        int vsAt = startTotal - 100, c3 = startTotal - 60;
        for (Player p : online()) {
            if (!pack(p)) continue;
            ArenaPlayer ap = m.player(p);
            if (elapsed == 12 && afterIntro) {
                String hint = ARENA_HINT.get(arenaId());
                if (hint != null) de.marc.arena.game.util.Chat.send(p, Text.mm("<" + arenaColor().asHexString() + ">✦ Besonderheit: <gray>" + hint));
            } else if (elapsed == 12) {
                Screen.title(p, Screen.glyph("start_emblem_" + arenaId(), null), arenaSub(), 6, c3 - 12 - 6, 6);
                Screen.sound(p, "start.title." + arenaId(), 1f, 1f);
                String hint = ARENA_HINT.get(arenaId());
                if (hint != null) de.marc.arena.game.util.Chat.send(p, Text.mm("<" + arenaColor().asHexString() + ">✦ Besonderheit: <gray>" + hint));
            }
            if (ap != null && ap.bout() != null && elapsed == vsAt) {
                // kompaktes Mittel-Panel: links das eigene Team, rechts der Gegner, Mitte VS; darunter die Köpfe
                Screen.title(p, compact(ap, ap.bout(), "vs", 0, 0, false), headsLine(ap), 4, c3 - vsAt - 2, 4);
                Screen.sound(p, "start.vs", 1f, 1f);
            }
            if (ap != null && ap.bout() == null && m.resting() != null && ap.side() == m.resting() && elapsed == vsAt)
                Screen.title(p, Component.empty(), Text.mm("<aqua><bold>Du setzt aus</bold> <gray>· gleich kämpfst du wieder"), 4, c3 - vsAt - 2, 4);
            int[] counts = {c3, c3 + 20, c3 + 40};
            for (int i = 0; i < 3; i++) {
                if (elapsed != counts[i]) continue;
                int n = 3 - i;
                Screen.title(p, Screen.overlay("count_" + n, null), Component.empty(), 0, 22, 2);
                Screen.sound(p, "start.count." + n, 1f, 1f);
            }
        }
    }

    private Component arenaTitle(int frame) {
        ArenaInfo a = m.arena();
        String name = a == null ? "Arena" : a.displayName();
        TextColor col = arenaColor();
        Component text = Component.text(name.toUpperCase(Locale.GERMAN), col, TextDecoration.BOLD);
        String rays = "start_rays_" + "abcd".charAt(Math.floorMod(frame, 4));
        return Screen.behind(text, Screen.overlay("title_band", null), Screen.overlay(rays, col),
                Screen.overlay("start_emblem_" + arenaId(), null), Screen.overlay("title_glow", col));
    }

    private Component arenaSub() {
        ArenaInfo a = m.arena();
        String name = a == null ? "Arena" : a.displayName();
        return Component.text().append(Component.text(name.toUpperCase(Locale.GERMAN), arenaColor(), TextDecoration.BOLD))
                .append(Component.text("  ·  Runde " + m.round(), NamedTextColor.GRAY)).build();
    }

    static Component head(ArenaPlayer ap) {
        Player p = ap.player();
        PlayerHeadObjectContents.Builder b = ObjectContents.playerHead().id(ap.uuid()).name(ap.name()).hat(true);
        if (p != null) {
            for (var prop : p.getPlayerProfile().getProperties()) {
                if (!"textures".equals(prop.getName())) continue;
                b.profileProperty(prop.getSignature() == null ? PlayerHeadObjectContents.property(prop.getName(), prop.getValue())
                        : PlayerHeadObjectContents.property(prop.getName(), prop.getValue(), prop.getSignature()));
            }
        }
        return Component.object(b.build());
    }

    private Component vsLine(ArenaPlayer me) {
        Bout b = me.bout();
        List<Side> sides = b == null ? m.sides() : b.sides();
        TextComponent.Builder out = Component.text();
        for (int i = 0; i < sides.size(); i++) {
            Side s = sides.get(i);
            TextColor c = s.color().text;
            TextComponent.Builder part = Component.text();
            Component name = Component.text(s.plainName().toUpperCase(Locale.GERMAN), c, TextDecoration.BOLD);
            Component lives = Component.text(" ❤" + s.lives() + " ", NamedTextColor.RED);
            Component heads = Component.empty();
            for (ArenaPlayer ap : s.members()) heads = heads.append(head(ap)).append(Component.text(" "));
            if (i == 0) part.append(name).append(Component.text(" ")).append(heads).append(lives);
            else part.append(lives).append(heads).append(name);
            out.append(part.build());
            if (i < sides.size() - 1) out.append(Component.text("   VS   ", TextColor.color(0xFFD15C), TextDecoration.BOLD));
        }
        return out.build();
    }

    void fight(Player p) {
        combatStartTick = m.ticksNow();
        Screen.title(p, Screen.glyph("fight", null), Component.empty(), 0, 20, 6);
        Screen.sound(p, "start.fight", 1f, 1f);
    }

    // ================================================================== Rundenende

    private static final Pattern INCOME = Pattern.compile("\\+(\\d+) (.+)");
    private int endTotal;
    private final Map<UUID, List<String[]>> goldLines = new HashMap<>();
    private final Map<UUID, Integer> goldBefore = new HashMap<>();
    private int loss;
    private final Map<Side, Integer> livesBefore = new HashMap<>();

    /** Aufruf zu Beginn von endRound(), bevor Leben abgezogen werden. */
    void beforeRoundEnd() {
        livesBefore.clear();
        for (Side s : m.sides()) livesBefore.put(s, s.lives());
        goldBefore.clear();
        for (ArenaPlayer ap : m.players()) goldBefore.put(ap.uuid(), ap.gold());
    }

    void roundEnd(int totalTicks, int lossLives, Map<ArenaPlayer, List<String>> income) {
        endTotal = totalTicks;
        loss = lossLives;
        goldLines.clear();
        for (Map.Entry<ArenaPlayer, List<String>> e : income.entrySet()) {
            List<String[]> lines = new ArrayList<>();
            for (String s : e.getValue()) {
                Matcher mt = INCOME.matcher(Text.plain(s));
                if (mt.find()) lines.add(new String[]{mt.group(2), mt.group(1)});
            }
            goldLines.put(e.getKey().uuid(), lines);
        }
        for (Player p : online()) {
            if (!pack(p)) continue;
            Screen.sound(p, "end.freeze", 1f, 1f);
        }
    }

    private Side loserOf(Bout b) {
        if (b == null) return null;
        for (Side s : b.sides()) if (s != b.winner()) return s;
        return null;
    }

    void roundEndTick(int elapsed) {
        for (Player p : online()) {
            ArenaPlayer ap = m.player(p);
            if (ap == null || ap.bout() == null || !pack(p)) continue;
            Bout b = ap.bout();
            boolean won = b.winner() == ap.side();
            Side loser = loserOf(b);
            if (elapsed == 18) {
                Screen.title(p, compact(ap, b, b.winner() == null ? "remis" : won ? "sieg" : "niederlage", 0, 0, true), Component.empty(), 4, endTotal, 10);
                Screen.sound(p, won ? "end.win" : "end.lose", 1f, 1f);
            }
            if (won && elapsed >= 18 && elapsed < 70 && elapsed % 3 == 0) confetti(p, ap.side());
            if (won && elapsed == 22 && de.marc.arena.game.cosmetic.CosmeticService.get() != null) de.marc.arena.game.cosmetic.CosmeticService.get().victoryEffect(p, false);
            // Leben mit Vanilla-Herzen; beim Verlierer zerbrechen sie einzeln
            int lifeStart = 46;
            int steps = Math.max(1, loss);
            if (elapsed >= lifeStart && elapsed <= lifeStart + steps * 6 + 4 && (elapsed - lifeStart) % 2 == 0) {
                int broken = Math.min(steps, (elapsed - lifeStart) / 6);
                p.sendTitlePart(TitlePart.TITLE, compact(ap, b, b.winner() == null ? "remis" : won ? "sieg" : "niederlage", broken, (elapsed - lifeStart) % 6, true));
                if ((elapsed - lifeStart) % 6 == 0 && broken > 0 && broken <= steps) Screen.sound(p, "end.crack", 0.9f, 1f);
            }
            int specialAt = lifeStart + steps * 6 + 10;
            if (elapsed == specialAt && loser != null) {
                int next = m.lossIn(m.round() + 1);
                if (loser.lives() <= 0) {
                    p.sendTitlePart(TitlePart.SUBTITLE, Component.text().append(Component.text("AUSGESCHIEDEN: ", TextColor.color(0xFF4D5E), TextDecoration.BOLD))
                            .append(Component.text(loser.plainName(), loser.color().text, TextDecoration.BOLD)).build());
                    Screen.sound(p, "end.eliminated", 1f, 1f);
                } else if (loser.lives() <= next) {
                    p.sendTitlePart(TitlePart.SUBTITLE, Component.text().append(Component.text("MATCHBALL! ", TextColor.color(0xFF4D3A), TextDecoration.BOLD))
                            .append(Component.text(loser.plainName() + " hat nur noch " + loser.lives() + " ❤", NamedTextColor.WHITE)).build());
                    Screen.sound(p, "end.matchball", 1f, 1f);
                }
            }
            // Gold-Abrechnung
            List<String[]> lines = goldLines.getOrDefault(ap.uuid(), List.of());
            int goldAt = specialAt + 14;
            for (int i = 0; i < lines.size(); i++) {
                if (elapsed != goldAt + i * 8) continue;
                de.marc.arena.game.util.Chat.send(p, Component.text().append(Screen.glyph("chat_coin", null)).append(Component.text(" +" + lines.get(i)[1] + " ", TextColor.color(0xFFD15C)))
                        .append(Component.text(lines.get(i)[0], NamedTextColor.GRAY)).build());
                Screen.sound(p, "end.coin", 0.8f, 1f);
            }
            int sumAt = goldAt + lines.size() * 8 + 4;
            if (elapsed >= sumAt && elapsed <= sumAt + 16 && elapsed % 2 == 0) {
                int from = goldBefore.getOrDefault(ap.uuid(), ap.gold());
                int shown = from + (int) Math.round((ap.gold() - from) * Math.min(1, (elapsed - sumAt) / 16.0));
                m.context().actionBar(p, "<gray>Dein Gold: <gold><bold>" + shown);
                if (elapsed == sumAt + 16) Screen.sound(p, "hud.gold", 1f, 1f);
            }
            // Statistik + Ausblick
            int statsAt = Math.min(endTotal - 30, sumAt + 24);
            if (elapsed == statsAt) {
                int[] st = roundStart.getOrDefault(ap.uuid(), new int[]{0, 0});
                double dmg = ap.damageDealt() - roundDamage.getOrDefault(ap.uuid(), 0.0);
                int secs = Math.max(0, (m.ticksNow() - combatStartTick) / 20);
                m.context().actionBar(p, "<gray>Schaden <white>" + Text.num(dmg) + " <dark_gray>· <gray>Kills <white>" + (ap.kills() - st[0])
                        + " <dark_gray>· <gray>Tode <white>" + (ap.deaths() - st[1]) + " <dark_gray>· <gray>Rundenzeit <white>" + secs / 60 + ":" + String.format("%02d", secs % 60));
            }
            if (elapsed == statsAt + 18) {
                boolean draftNext = m.config().draftRounds.contains(m.round() + 1);
                m.context().actionBar(p, "<gray>Zurück in die Lobby <dark_gray>· <gold>Nächste Runde" + (draftNext ? ": <bold>DRAFT</bold>" : " " + (m.round() + 1)));
            }
            if (elapsed == endTotal - 12) {
                Screen.title(p, Screen.overlay("fs_black", null), Component.empty(), 10, 30, 10);
                Screen.sound(p, "end.whoosh", 1f, 1f);
            }
        }
    }

    private static String teamKey(Side s) {
        if (s.isAi()) return "gray";
        return switch (s.color()) {
            case RED -> "red"; case BLUE -> "blue"; case GREEN -> "green"; case YELLOW -> "yellow"; default -> "gray";
        };
    }

    /**
     * Kompaktes Mittel-Panel (Pack-Glyphen, pixelgenau): links eigenes Team, rechts Gegner, je Herz + Leben,
     * Mitte VS / SIEG / NIEDERLAGE. Beim Verlierer zählen die Leben um {@code broken} herunter.
     */
    private Component compact(ArenaPlayer me, Bout b, String center, int broken, int phase, boolean end) {
        Side mine = me.side();
        Side other = null;
        for (Side s : b.sides()) if (s != mine) { other = s; break; }
        TextComponent.Builder t = Component.text().append(Screen.overlay("cp_panel", null));
        Side[] order = {mine, other};
        for (int i = 0; i < 2; i++) {
            Side s = order[i];
            if (s == null) continue;
            String side = i == 0 ? "l" : "r";
            boolean loser = end && b.winner() != null && s != b.winner();
            int before = end ? livesBefore.getOrDefault(s, s.lives()) : s.lives();
            int now = loser ? Math.max(0, before - broken) : before;
            String heart = loser && broken > 0 && broken < Math.max(1, loss) ? (phase < 3 ? "heart_break_1" : "heart_break_2")
                    : now <= 0 ? "heart_empty" : "heart_full";
            t.append(Screen.overlay("cp_team_" + teamKey(s) + "_" + side, null))
                    .append(Screen.overlay("cp_" + heart + "_" + side, null))
                    .append(Screen.overlay("cp_num_" + Math.min(40, now) + "_" + side, null));
            if (loser && broken > 0) t.append(Screen.overlay("cp_minus_" + Math.min(15, broken) + "_" + side, null));
        }
        t.append(Screen.overlay("cp_" + center, null));
        return t.build();
    }

    private Component headsLine(ArenaPlayer me) {
        Bout b = me.bout();
        TextComponent.Builder out = Component.text();
        List<Side> sides = new ArrayList<>(b.sides());
        sides.remove(me.side());
        sides.add(0, me.side());
        for (int i = 0; i < sides.size() && i < 2; i++) {
            for (ArenaPlayer ap : sides.get(i).members()) out.append(head(ap)).append(Component.text(" "));
            if (i == 0) out.append(Component.text("        "));
        }
        return out.build();
    }

    private Component resultLine(Bout b, boolean won) {
        Component head = won ? Component.text("GEWONNEN", TextColor.color(0xFFD15C), TextDecoration.BOLD)
                : Component.text("VERLOREN", TextColor.color(0xB9B2CC), TextDecoration.BOLD);
        Side w = b.winner();
        Side l = loserOf(b);
        if (w == null || l == null) return head;
        return Component.text().append(head).append(Component.text("  ·  ", NamedTextColor.DARK_GRAY))
                .append(Component.text(w.plainName(), w.color().text)).append(Component.text(" besiegt ", NamedTextColor.GRAY))
                .append(Component.text(l.plainName(), l.color().text)).build();
    }

    private Component resultSub(Bout b) {
        Side w = b.winner();
        Side l = loserOf(b);
        if (w == null) return Component.text("Unentschieden", NamedTextColor.GRAY);
        TextComponent.Builder t = Component.text().append(Component.text(w.plainName(), w.color().text, TextDecoration.BOLD))
                .append(Component.text(" besiegt ", NamedTextColor.WHITE));
        if (l != null) t.append(Component.text(l.plainName(), l.color().text, TextDecoration.BOLD));
        return t.append(Component.text("  ·  Runde " + m.round(), NamedTextColor.GRAY)).build();
    }

    /** Zwei Herzleisten nebeneinander (je Herz 2 Leben, wie Vanilla); beim Verlierer brechen `broken` Leben weg. */
    private Component livesLine(Bout b, int broken, int phase) {
        TextComponent.Builder out = Component.text();
        List<Side> sides = b.sides();
        for (int i = 0; i < sides.size(); i++) {
            Side s = sides.get(i);
            boolean loser = s != b.winner();
            int before = livesBefore.getOrDefault(s, s.lives());
            int now = loser ? Math.max(0, before - broken) : before;
            out.append(Component.text(s.plainName() + " ", s.color().text, TextDecoration.BOLD));
            int hearts = Math.max(1, (Math.max(before, m.config().lives(m.mode(), m.isTraining())) + 1) / 2);
            for (int h = 0; h < hearts; h++) {
                int lifeIdx = h * 2;
                String g;
                if (now >= lifeIdx + 2) g = "heart_full";
                else if (now == lifeIdx + 1) g = "heart_half";
                else if (loser && before > lifeIdx && phase < 4 && now <= lifeIdx && now + 2 > lifeIdx) g = phase < 2 ? "heart_break_1" : "heart_break_2";
                else g = "heart_empty";
                out.append(Screen.glyph(g + "_s", null));
            }
            out.append(Component.text(" " + now + (loser && broken > 0 ? "  −" + broken : ""), loser ? TextColor.color(0xFF6B6B) : NamedTextColor.WHITE));
            if (i < sides.size() - 1) out.append(Component.text("     "));
        }
        return out.build();
    }

    private void confetti(Player p, Side side) {
        Location eye = p.getEyeLocation();
        org.bukkit.util.Vector dir = eye.getDirection().normalize();
        Location front = eye.clone().add(dir.multiply(3)).add(0, 1.5, 0);
        Color[] cols = {Color.fromRGB(side.color().text.value()), Color.fromRGB(255, 209, 92), Color.WHITE};
        for (Color c : cols) p.spawnParticle(Particle.DUST, front, 6, 1.6, 0.4, 1.6, 0, new Particle.DustOptions(c, 1.3f));
    }

    // ================================================================== Siegerehrung

    private int matchTotal;
    private Side winner;
    private final List<ArenaPlayer> podium = new ArrayList<>();
    private final List<TextDisplay> tags = new ArrayList<>();
    private Location podiumBase, trashSpot;
    private ArenaPlayer trash;
    private final List<String[]> awards = new ArrayList<>();
    private String lastKill = "";

    void noteKill(String text) { lastKill = text == null ? "" : text; }

    private static double score(ArenaPlayer ap) {
        return ap.kills() * 300 + ap.assists() * 120 + ap.damageDealt() * 8 + ap.goldEarned() / 20.0 - ap.deaths() * 60;
    }

    /** Seltenheit für „Mythen-Glück“: Göttlich und Secret oben, Glitch/Evolution/Verflucht unter Mythisch. */
    private static double rank(Rarity r) {
        return switch (r) { case SECRET -> 9; case DIVINE -> 8; case CURSED -> 4.4; case GLITCH -> 4.3; case EVOLUTION -> 4.2; default -> r.ordinal(); };
    }

    void matchEnd(Side win, int totalTicks) {
        winner = win;
        matchTotal = totalTicks;
        podium.clear();
        awards.clear();
        removeTags();
        // Rangliste: Sieger zuerst, dann wer länger überlebt hat; bei Gleichstand Leben vor dem Aus, Rundensiege, Punkte
        List<Side> order = new ArrayList<>(m.sides());
        order.sort(Comparator.comparing((Side s) -> s != win).thenComparing(s -> -s.survivedRounds())
                .thenComparing(s -> -s.finalLives()).thenComparing(s -> -s.roundsWon())
                .thenComparing(s -> -s.members().stream().mapToDouble(Cinema::score).max().orElse(0)));
        List<ArenaPlayer> ranked = new ArrayList<>();
        for (Side s : order) {
            List<ArenaPlayer> mem = new ArrayList<>(s.members());
            mem.sort(Comparator.comparingDouble(Cinema::score).reversed());
            ranked.addAll(mem);
        }
        // 2 gegen 2: Gold = MVP Sieger, Eisen = Mitspieler, Kupfer = bester Gegner
        boolean teams = order.size() > 0 && order.get(0).members().size() > 1;
        if (teams) {
            List<ArenaPlayer> w = new ArrayList<>(order.get(0).members());
            w.sort(Comparator.comparingDouble(Cinema::score).reversed());
            podium.addAll(w.subList(0, Math.min(2, w.size())));
            if (order.size() > 1 && !order.get(1).members().isEmpty()) {
                List<ArenaPlayer> l = new ArrayList<>(order.get(1).members());
                l.sort(Comparator.comparingDouble(Cinema::score).reversed());
                podium.add(l.get(0));
            }
        } else {
            podium.addAll(ranked.subList(0, Math.min(3, ranked.size())));
        }
        try {
            List<Location> pm = m.arenasService().lobbyMarkers("podium");
            podiumBase = pm.isEmpty() ? m.arenasService().lobbySpawn().clone().add(-26, 0, -10) : pm.get(0);
            List<Location> fm = m.arenasService().lobbyMarkers("podium_face");
            faceX = 1; faceZ = 0;
            if (!fm.isEmpty() && podiumBase != null && fm.get(0).distanceSquared(podiumBase) < 60 * 60) {
                double fx = fm.get(0).getX() - podiumBase.getX(), fz = fm.get(0).getZ() - podiumBase.getZ();
                if (Math.abs(fx) >= Math.abs(fz)) { faceX = (int) Math.signum(fx); faceZ = 0; } else { faceX = 0; faceZ = (int) Math.signum(fz); }
            }
            List<Location> tm = m.arenasService().lobbyMarkers("podium_trash");
            trashSpot = tm.isEmpty() ? null : tm.get(0);
        } catch (Exception e) {
            podiumBase = null;
        }
        // Platz 4 (nur wenn genau einer übrig bleibt): ab in die Tonne
        trash = null;
        for (int i = ranked.size() - 1; i >= 0; i--) if (!podium.contains(ranked.get(i))) { trash = ranked.get(i); break; }
        if (ranked.size() != 4) trash = null;
        // Auszeichnungen
        List<ArenaPlayer> all = new ArrayList<>(m.players());
        if (!all.isEmpty()) {
            ArenaPlayer mvp = all.stream().max(Comparator.comparingDouble(Cinema::score)).get();
            awards.add(new String[]{"MVP", mvp.name(), String.format(Locale.GERMAN, "%,d Punkte", Math.round(score(mvp))), "#FFD15C", "chat_crown"});
            ArenaPlayer killer = all.stream().max(Comparator.comparingInt(ArenaPlayer::kills)).get();
            awards.add(new String[]{"MEISTE KILLS", killer.name(), killer.kills() + " Kills", "#FF6B6B", "chat_sword"});
            ArenaPlayer rich = all.stream().max(Comparator.comparingInt(ArenaPlayer::goldEarned)).get();
            awards.add(new String[]{"GOLDESEL", rich.name(), String.format(Locale.GERMAN, "%,d Gold verdient", rich.goldEarned()), "#FFB13B", "chat_coin"});
            ArenaPlayer lucky = null;
            Mutation best = null;
            for (ArenaPlayer ap : all) for (Mutation mu : ap.mutations()) {
                if (best == null || rank(mu.rarity()) > rank(best.rarity())) { best = mu; lucky = ap; }
            }
            if (lucky != null) awards.add(new String[]{"MYTHEN-GLÜCK", lucky.name(), "zog „" + best.name() + "“ (" + best.rarity().displayName() + ")",
                    best.rarity().ordinal() >= Rarity.MYTHIC.ordinal() ? "#FF5C82" : "#FFB13B", "chat_star"});
        }
        for (Player p : online()) {
            if (!pack(p)) continue;
            Screen.title(p, Screen.overlay("fs_black", null), Component.text("MATCH VORBEI", NamedTextColor.WHITE, TextDecoration.BOLD), 0, 40, 0);
            if (!lastKill.isEmpty()) m.context().actionBar(p, Component.text(lastKill, TextColor.color(0xFF6B6B)));
            Screen.sound(p, "match.boom", 1f, 1f);
        }
    }

    /** Spieler auf das Podest bzw. davor stellen (nach PlayerStates.lobby). */
    private int faceX = 1, faceZ = 0;

    /** Fester Platz je Spieler während der Siegerehrung (Podest, Tonne). */
    private final Map<java.util.UUID, Location> stands = new java.util.HashMap<>();

    void placeForCeremony() {
        stands.clear();
        if (podiumBase == null) return;
        int sx = -faceZ, sz = faceX;   // Seitenrichtung (bei Blick nach Osten: +z)
        float yaw = (float) Math.toDegrees(Math.atan2(-faceX, faceZ));
        Location[] spots = {
                podiumBase.clone().add(0, 3, 0), podiumBase.clone().add(-3 * sx, 2, -3 * sz), podiumBase.clone().add(3 * sx, 1, 3 * sz)};
        for (int i = 0; i < podium.size() && i < 3; i++) {
            Player p = podium.get(i).player();
            if (p == null) continue;
            Location l = spots[i].clone();
            l.setYaw(yaw);
            l.setPitch(0);
            stand(p, l);
        }
        if (trash != null && trashSpot != null && trash.player() != null) {
            Player p = trash.player();
            Location l = trashSpot.clone().add(0, 0.3, 0);
            l.setYaw(yaw);
            l.setPitch(0);
            stand(p, l);
        }
        int k = 0;
        for (ArenaPlayer ap : m.players()) {
            if (podium.contains(ap) || ap == trash) continue;
            Player p = ap.player();
            if (p == null) continue;
            double off = -2.5 + (k++ % 6) * 1.2;
            Location l = podiumBase.clone().add(8.5 * faceX + off * sx, 0, 8.5 * faceZ + off * sz);
            l.setYaw(yaw + 180f);
            l.setPitch(-6);
            p.teleport(l);
        }
    }

    /** Spieler auf seinen Platz stellen: vorher alles lösen, was einen Teleport verhindert oder ihn wieder wegzieht. */
    private void stand(Player p, Location l) {
        stands.put(p.getUniqueId(), l);
        if (p.isDead()) return;   // holdStands() stellt ihn nach dem Respawn hin
        if (p.getGameMode() == org.bukkit.GameMode.SPECTATOR) p.setSpectatorTarget(null);
        if (p.getGameMode() != org.bukkit.GameMode.ADVENTURE) p.setGameMode(org.bukkit.GameMode.ADVENTURE);
        p.leaveVehicle();
        p.eject();
        p.setFlying(false);
        p.setAllowFlight(false);
        p.setFallDistance(0);
        p.teleport(l);
        p.setVelocity(new org.bukkit.util.Vector());
        m.freezeForCeremony(p.getUniqueId(), true);
    }

    /** Alle paar Ticks prüfen, ob jeder noch auf seinem Platz steht (Wiederverbindung, Respawn, Schubser, Kamera). */
    private void holdStands() {
        for (var e : stands.entrySet()) {
            Player p = m.plugin().getServer().getPlayer(e.getKey());
            if (p == null || p.isDead()) continue;
            Location at = p.getLocation(), l = e.getValue();
            if (at.getWorld() == l.getWorld() && p.getGameMode() == org.bukkit.GameMode.ADVENTURE && !p.isInsideVehicle()
                    && Math.abs(at.getX() - l.getX()) < 0.4 && Math.abs(at.getZ() - l.getZ()) < 0.4 && Math.abs(at.getY() - l.getY()) < 0.7) continue;
            Location back = l.clone();
            if (at.getWorld() == l.getWorld()) { back.setYaw(at.getYaw()); back.setPitch(at.getPitch()); }
            stand(p, back);
            stands.put(e.getKey(), l);
        }
    }

    void matchTick(int elapsed) {
        if (elapsed == 2) placeForCeremony();
        else if (elapsed > 2 && elapsed < matchTotal - 2 && elapsed % 5 == 0) holdStands();
        List<Player> online = online();
        TextColor wc = winner == null ? NamedTextColor.WHITE : winner.color().text;
        for (Player p : online) {
            if (!pack(p)) continue;
            if (elapsed == 14) Screen.sound(p, "match.rise", 1f, 1f);
            if (elapsed == 38) {
                Component name = Component.text(winner == null ? "UNENTSCHIEDEN" : winner.plainName() + " gewinnt!", wc, TextDecoration.BOLD);
                Screen.title(p, Screen.glyph("match_trophy", null), name, 10, 400, 20);
                Screen.sound(p, "match.anthem", 1f, 1f);
            }
            if (elapsed >= 40 && elapsed < 150 && elapsed % 30 == 10) m.context().actionBar(p, scoreLine());
            for (int i = 0; i < awards.size(); i++) {
                if (elapsed != 150 + i * 30) continue;
                String[] a = awards.get(i);
                TextColor c = TextColor.fromHexString(a[3]);
                Component award = Component.text().append(Component.text(a[0] + " · ", c, TextDecoration.BOLD))
                        .append(Component.text(a[1], NamedTextColor.WHITE, TextDecoration.BOLD)).append(Component.text("  " + a[2], NamedTextColor.GRAY)).build();
                m.context().actionBar(p, award);
                de.marc.arena.game.util.Chat.send(p, Component.text().append(Screen.glyph(a[4], null)).append(Component.text(" " + a[0] + " ", c, TextDecoration.BOLD))
                        .append(Component.text(a[1], NamedTextColor.WHITE)).append(Component.text(" · " + a[2], NamedTextColor.GRAY)).build());
                Screen.sound(p, "match.award", 1f, 1f);
            }
            if (elapsed == 290) statsTable(p);
            if (elapsed >= matchTotal - 15 * 20 && (matchTotal - elapsed) % 20 == 0 && elapsed < matchTotal) {
                int s = (matchTotal - elapsed) / 20;
                m.context().actionBar(p, "<white>Zurück in die Lobby in <gold>" + s + " s");
                Screen.sound(p, "match.tick", 0.6f, 1f);
            }
        }
        // Namensschilder über dem Podest (Platz 3, 2, 1)
        if (trash != null && trashSpot != null) trashTick(elapsed, online);
        int[] tagAt = {120, 105, 90};
        for (int i = 0; i < podium.size() && i < 3; i++) {
            if (elapsed != tagAt[i]) continue;
            spawnTag(i);
            for (Player p : online) {
                if (pack(p)) Screen.sound(p, "match.place." + (i + 1), 1f, 1f);
                if (i == 0) p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1f);
            }
        }
        // Feuerwerk über der Ruhmeshalle
        if (podiumBase != null && elapsed >= 38 && elapsed < 260 && elapsed % 12 == 0) firework(elapsed);
        if (podiumBase != null && elapsed == 44 && de.marc.arena.game.cosmetic.CosmeticService.get() != null)
            for (ArenaPlayer w : podium) if (w.side() == winner && w.player() != null) de.marc.arena.game.cosmetic.CosmeticService.get().victoryEffect(w.player(), true);
        if (elapsed == matchTotal - 2) removeTags();
        // Spieler ohne Pack: einfache Titel
        if (elapsed == 38) for (Player p : online) if (!pack(p)) {
            Screen.title(p, Component.text(winner == null ? "Unentschieden" : winner.plainName() + " gewinnt!", wc, TextDecoration.BOLD), scoreLine(), 10, 100, 20);
        }
    }

    private Component scoreLine() {
        List<String> parts = new ArrayList<>();
        for (Side s : m.sides()) parts.add(s.lives() + " ❤");
        int secs = Math.max(0, m.ticksNow() / 20);
        return Component.text("Endstand " + String.join(" : ", parts) + " · " + m.round() + " Runden · " + secs / 60 + ":" + String.format("%02d", secs % 60) + " Min.",
                NamedTextColor.WHITE);
    }

    /** Platz 4 steht in der Mülltonne: Schild, Fliegen (Rauch), Mitleids-Sound. */
    private void trashTick(int elapsed, List<Player> online) {
        Location at = trashSpot.clone().add(0, 1.1, 0);
        if (elapsed == 135) {
            TextDisplay d = at.getWorld().spawn(at.clone().add(0, 1.6, 0), TextDisplay.class, e -> {
                e.setPersistent(false);
                e.setBillboard(Display.Billboard.CENTER);
                e.setShadowed(true);
                e.text(Component.text().append(Component.text("4. PLATZ", TextColor.color(0x8FA36B), TextDecoration.BOLD)).append(Component.newline())
                        .append(Component.text(trash.name(), NamedTextColor.WHITE)).append(Component.newline())
                        .append(Component.text("ab in die Tonne", NamedTextColor.GRAY)).build());
            });
            tags.add(d);
            for (Player p : online) {
                p.playSound(at, org.bukkit.Sound.ENTITY_VILLAGER_NO, 1f, 0.8f);
                p.playSound(at, org.bukkit.Sound.BLOCK_COMPOSTER_FILL_SUCCESS, 1f, 0.6f);
            }
            Player tp = trash.player();
            if (tp != null) Screen.title(tp, Component.empty(), Component.text("Platz 4 – willkommen in der Tonne", TextColor.color(0x8FA36B)), 5, 60, 15);
        }
        if (elapsed >= 135 && elapsed < matchTotal - 20 && elapsed % 6 == 0) {
            at.getWorld().spawnParticle(org.bukkit.Particle.SMOKE, at, 3, 0.25, 0.3, 0.25, 0.005);
            if (elapsed % 18 == 0) at.getWorld().spawnParticle(org.bukkit.Particle.SPORE_BLOSSOM_AIR, at.clone().add(0, 0.6, 0), 2, 0.4, 0.3, 0.4, 0);
            if (elapsed % 48 == 0) at.getWorld().playSound(at, org.bukkit.Sound.ENTITY_BEE_LOOP, 0.4f, 1.8f);
        }
    }

    private void spawnTag(int place) {
        if (podiumBase == null) return;
        ArenaPlayer ap = podium.get(place);
        boolean teams = m.sides().size() == 2 && m.sides().get(0).members().size() > 1;
        String label = teams ? (place == 0 ? "★ MVP ★" : place == 1 ? "SIEGER" : "BESTER GEGNER") : (place + 1) + ". PLATZ";
        TextColor[] pc = {TextColor.color(0xFFD15C), TextColor.color(0xD8DEE6), TextColor.color(0xE08A4F)};
        double[] y = {3 + 2.45, 2 + 2.45, 1 + 2.45};
        double[] z = {0, -3, 3};
        Location at = podiumBase.clone().add(-faceZ * z[place], y[place], faceX * z[place]);
        TextDisplay d = at.getWorld().spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setShadowed(true);
            e.text(Component.text().append(Component.text(label, pc[place], TextDecoration.BOLD)).append(Component.newline())
                    .append(Component.text(ap.name(), ap.side().color().text)).build());
            e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.1f, 0.1f, 0.1f), new AxisAngle4f()));
        });
        tags.add(d);
        m.plugin().getServer().getScheduler().runTaskLater(m.plugin(), () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(6);
            float s = place == 0 ? 1.6f : 1.25f;
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
        }, 2L);
    }

    private void removeTags() {
        for (TextDisplay d : tags) if (d.isValid()) d.remove();
        tags.clear();
    }

    private void firework(int elapsed) {
        Color c = winner == null ? Color.WHITE : Color.fromRGB(winner.color().text.value());
        double fwd = 3 + m.random().nextDouble() * 6, side = -6 + m.random().nextDouble() * 12;
        Location l = podiumBase.clone().add(fwd * faceX - side * faceZ, 7 + m.random().nextInt(4), fwd * faceZ + side * faceX);
        try {
            Firework fw = l.getWorld().spawn(l, Firework.class, f -> {
                FireworkMeta meta = f.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder().with(elapsed % 24 == 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR)
                        .withColor(c, Color.fromRGB(255, 209, 92)).withFade(Color.WHITE).trail(true).flicker(true).build());
                meta.setPower(0);
                f.setFireworkMeta(meta);
            });
            fw.setTicksToDetonate(8 + m.random().nextInt(10));
        } catch (Exception ignored) {}
    }

    private void statsTable(Player p) {
        de.marc.arena.game.util.Chat.send(p, Component.text("━━━━━━━━━━ MATCH-STATISTIK ━━━━━━━━━━", TextColor.color(0xFFD15C), TextDecoration.BOLD));
        List<ArenaPlayer> all = new ArrayList<>(m.players());
        all.sort(Comparator.comparing((ArenaPlayer a) -> a.side() != winner).thenComparing(Comparator.comparingDouble(Cinema::score).reversed()));
        int rank = 1;
        for (ArenaPlayer ap : all) {
            TextComponent.Builder line = Component.text()
                    .append(Component.text(rank++ + ". ", NamedTextColor.GRAY))
                    .append(Component.text(ap.name(), ap.side().color().text, TextDecoration.BOLD))
                    .append(Component.text("  " + ap.kills() + " K · " + ap.deaths() + " T · " + ap.assists() + " A · " + Text.num(ap.damageDealt()) + " Schaden · ", NamedTextColor.WHITE))
                    .append(Component.text(String.format(Locale.GERMAN, "%,d Gold", ap.goldEarned()), TextColor.color(0xFFD15C)));
            de.marc.arena.game.util.Chat.send(p, line.build());
            if (!ap.mutations().isEmpty()) {
                TextComponent.Builder ml = Component.text().append(Component.text("    ", NamedTextColor.GRAY));
                boolean first = true;
                for (Mutation mu : ap.mutations()) {
                    if (!first) ml.append(Component.text(", ", NamedTextColor.DARK_GRAY));
                    ml.append(Text.mm(Text.color(mu.rarity()) + mu.name()));
                    first = false;
                }
                de.marc.arena.game.util.Chat.send(p, ml.build());
            }
            Screen.sound(p, "match.row", 0.6f, 1f);
        }
    }

    void cleanup() {
        removeTags();
        for (java.util.UUID id : stands.keySet()) m.freezeForCeremony(id, false);
        stands.clear();
    }

    @SuppressWarnings("unused")
    private static Component glyphs(String s) { return PackItems.glyphs(s); }

    static Map<String, Integer> unused() { return new LinkedHashMap<>(); }
}
