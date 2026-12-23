package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ein Arena-Ereignis: wird angekündigt (Warnphase mit Partikeln/Ton), wirkt dann kurz und räumt
 * am Ende selbst auf. {@link #restore()} muss alle veränderten Blöcke sofort zurücksetzen.
 *
 * <p>Präsentation (abgenommenes Design „Arena-Events – Minecraft-Fassung“): Title mit Event-Plakette
 * (Pack-Glyphe), Eventname groß in Eventfarbe, Untertitel, Vanilla-Bossbar mit Kerben-Countdown in der
 * Warnphase, Chatzeile mit Symbol. Das Spielmodul setzt dafür {@link #host}.
 */
public abstract class ArenaEvent {

    /** Beschreibung eines Events (gleiche Daten wie tools/pack-src/eventart.py). */
    public record Meta(String id, String name, String sub, TextColor color, BossBar.Color bar, boolean laune) {}

    public static final Map<String, Meta> META = new LinkedHashMap<>();

    private static void meta(String id, String name, String sub, String hex, BossBar.Color bar, boolean laune) {
        META.put(id, new Meta(id, name, sub, TextColor.fromHexString(hex), bar, laune));
    }

    static {
        meta("blitz", "Zorn der Götter", "Blitze schlagen in den Funkenkreisen ein!", "#9FC8FF", BossBar.Color.BLUE, false);
        meta("sturm", "Sturmfront", "Starker Wind – schleich dich fest!", "#E8F6FF", BossBar.Color.WHITE, false);
        meta("vulkan", "Vulkanausbruch", "Lavafontänen schießen aus dem Boden!", "#FF8A3A", BossBar.Color.YELLOW, false);
        meta("nacht", "Nachtschatten", "Das Licht erlischt – nur Glühwürmchen leuchten", "#C8FF40", BossBar.Color.GREEN, false);
        meta("blizzard", "Blizzard", "Schneesturm! Eiszapfen fallen in die Kreise", "#BFE6FF", BossBar.Color.WHITE, false);
        meta("mahlstrom", "Mahlstrom", "Ein Strudel zieht alle zur Mitte!", "#7FE6FF", BossBar.Color.BLUE, false);
        meta("pilze", "Sprungpilze", "Die Pilzkappen werden zu Trampolinen!", "#FF6B6B", BossBar.Color.PINK, false);
        meta("resonanz", "Kristallresonanz", "Die Kristalle singen – alle leuchten durch Wände", "#C88CFF", BossBar.Color.PURPLE, false);
        meta("goldregen", "Goldregen", "Goldnuggets regnen – jedes +10 Gold!", "#FFD15C", BossBar.Color.YELLOW, true);
        meta("blutmond", "Blutmond", "+25 % Schaden · Treffer heilen 15 %", "#FF4D5E", BossBar.Color.PINK, true);
        meta("meteor", "Meteoritenschauer", "Achtet auf die Schatten am Boden!", "#FF9A3A", BossBar.Color.YELLOW, true);
        meta("schwerelos", "Schwerelosigkeit", "Die Schwerkraft fällt aus!", "#CFE6FF", BossBar.Color.WHITE, true);
        meta("kopfgeld", "Kopfgeld", "Ein Spieler ist markiert – sein Kill bringt Gold!", "#FFD15C", BossBar.Color.YELLOW, true);
        meta("bruecke", "Brückenbruch", "Die Planken knirschen – runter von der Brücke!", "#D9B38C", BossBar.Color.WHITE, false);
        meta("hecken", "Wandernde Hecken", "Das Labyrinth verändert sich …", "#9BE36B", BossBar.Color.GREEN, false);
        meta("sporen", "Sporenwolken", "Giftige Sporen – haltet Abstand!", "#C58BFF", BossBar.Color.PURPLE, false);
        meta("tropfstein", "Höhlenbeben", "Tropfsteine fallen – raus aus den Kreisen!", "#D3A6FF", BossBar.Color.PURPLE, false);
        meta("sandsturm", "Sandsturm", "Sand nimmt die Sicht – der Wind schiebt euch!", "#E8C27A", BossBar.Color.YELLOW, false);
        meta("fluch", "Fluch des Pharaos", "Die Sarkophage erwachen – alle werden langsamer", "#7FE3C8", BossBar.Color.GREEN, false);
        meta("kanonen", "Kanonenfeuer", "Kanonenkugeln schlagen in den Kreisen ein!", "#FF7A3A", BossBar.Color.RED, false);
        meta("flut", "Flut", "Das Wasser steigt – unten wird man langsam", "#5EC8FF", BossBar.Color.BLUE, false);
        meta("goldader", "Goldader", "Eine Ader glitzert – wer zuerst dort ist, kriegt 150 Gold!", "#FFD15C", BossBar.Color.YELLOW, false);
        meta("grubengas", "Grubengas", "Giftiger Rauch – raus aus den Wolken!", "#B5C27A", BossBar.Color.GREEN, false);
        meta("giesskanne", "Gießkanne", "Ein Wasserschwall spült alle zur Seite!", "#7FD3FF", BossBar.Color.BLUE, false);
        meta("rasenmaeher", "Rasenmäher", "Weg vom gelben Streifen – die Klinge kommt!", "#FF5A4A", BossBar.Color.RED, false);
        meta("pollen", "Pollenflug", "Gelber Staub – Niesen und schwere Beine", "#FFE15A", BossBar.Color.YELLOW, false);
        meta("ueberlastung", "Überlastung", "Funken sprühen – Blitze schlagen in die Kreise!", "#FF5050", BossBar.Color.RED, false);
        meta("kolben", "Kolbenfalle", "Markierte Platten schleudern euch hoch!", "#C8A060", BossBar.Color.YELLOW, false);
        meta("dampf", "Dampfventile", "Ventile zischen – heißer Dampf stößt weg!", "#E8E8E8", BossBar.Color.WHITE, false);
        meta("regenbogen", "Regenbogensegen", "Ein Regenbogen – alle werden schneller und springen höher!", "#FF9AD5", BossBar.Color.PINK, false);
        meta("sternschnuppen", "Sternschnuppen", "Fang die Sterne – Gold und Heilung!", "#FFF1B8", BossBar.Color.YELLOW, false);
        meta("baerenfalle", "Fallen scharf", "Fallen schnappen zu – raus aus den Kreisen!", "#C0C0C0", BossBar.Color.WHITE, false);
        meta("giftgas", "Das Spiel beginnt", "Giftgas strömt ein – rettet euch in die Mitte!", "#7FFF3A", BossBar.Color.GREEN, false);
        meta("fontaene", "Blasenfontänen", "Die Fontänen schleudern nach oben!", "#7FE3FF", BossBar.Color.BLUE, false);
    }

    static {
        meta("sog", "Sog", "Das Schwarze Loch zieht – ihr springt doppelt so hoch!", "#FFAB52", BossBar.Color.YELLOW, false);
        meta("blasloch", "Fontäne", "Der Wal bläst – das Blasloch schleudert euch hoch!", "#8FE9FF", BossBar.Color.BLUE, false);
        meta("tunnel", "Tunnel", "Schleicht, sonst trifft euch der Balken!", "#FFC861", BossBar.Color.YELLOW, false);
        meta("glockenschlag", "Glockenschlag", "Im Mondlicht: mehr Schaden, aber auch mehr einstecken", "#FF6A5C", BossBar.Color.RED, false);
        meta("zorn", "Zorn des Titanen", "Sein Blick markiert den Boden – raus aus dem Kreis!", "#86ECC9", BossBar.Color.GREEN, false);
        meta("griff", "Krakengriff", "Raus aus dem Schatten – der Arm schlägt ein!", "#5FE0E6", BossBar.Color.BLUE, false);
        meta("klinge", "Klingenschnitt", "Weg von der roten Linie – ONI-9 zerteilt die Plattform!", "#35F2FF", BossBar.Color.RED, false);
        meta("hack", "Systemabsturz", "Alles wird Code: hoch springen, raus aus den roten Feldern!", "#FF2F8E", BossBar.Color.PINK, false);
        meta("jagd", "Verfolgungsjagd", "Schnapp dir die Goldkisten – raus aus dem Scheinwerfer!", "#FFE14A", BossBar.Color.YELLOW, false);
        meta("monsterwelle", "Monsterwelle", "An den Mast oder unter Deck, sonst spült es euch weg!", "#8FD8FF", BossBar.Color.BLUE, false);
        meta("jahreszeiten", "Jahreszeitenwechsel", "Blüten heilen, Sommer macht schnell, Herbstwind schiebt, Winter wird glatt!", "#FFB45E", BossBar.Color.YELLOW, false);
        meta("wurzeln", "Wurzelgriff", "Weg von den Rissen – gleich brechen Wurzeln hervor!", "#C98A4B", BossBar.Color.YELLOW, false);
        meta("sturzflug", "Feuersturz", "Raus aus dem glühenden Streifen – der Phönix kommt!", "#FFB347", BossBar.Color.YELLOW, false);
        meta("wiedergeburt", "Wiedergeburt", "Der Phönix holt den ersten Gefallenen aus der Asche zurück!", "#FFD98A", BossBar.Color.YELLOW, false);
        meta("kippen", "Kippen", "Die Schwerkraft dreht sich um – ihr fallt in die Stadt über euch!", "#8FB4FF", BossBar.Color.BLUE, false);
        meta("strassenbahn", "Letzte Bahn", "Eine Straßenbahn rast über den Platz – weg vom Gleis oder aufspringen!", "#FFC46B", BossBar.Color.YELLOW, false);
        meta("glueckrad", "Das Glücksrad", "Ein Feld gilt für alle: Herz, Gold, Schuh, Feder, Kürbis oder Totenkopf", "#FFC24D", BossBar.Color.YELLOW, false);
        meta("geisterbahn", "Entgleist", "Der Zug rast über den Platz – ausweichen oder aufspringen!", "#FF4F9A", BossBar.Color.PINK, false);
    }

    /** Darstellung (Title/Chat/Sound) – vom Spielmodul gesetzt, sonst nur Actionbar. */
    public interface Host {
        void announce(SlotInstance arena, Meta meta, List<Player> viewers);

        /** Kleine Meldung für Spieler mit Pack. @param secs Countdown (0 = läuft), @param left Rest der Zeitleiste 0..1 */
        default Component panel(Meta meta, boolean big, int secs, float left) { return Component.text(meta.name(), meta.color()); }
        void warnSecond(SlotInstance arena, Meta meta, List<Player> viewers, int secondsLeft);
        void activate(SlotInstance arena, Meta meta, List<Player> viewers);
        void end(SlotInstance arena, Meta meta, List<Player> viewers);
        /** Farbiger Lichtblitz über dem ganzen Bild. @param strength 0..1 */
        default void flash(Player p, int rgb, double strength) {}
        /** Schwarzblende (Ticks). */
        default void black(Player p, int in, int stay, int out) {}
        /** Gold gutschreiben (Goldregen). @return tatsächlich gutgeschrieben */
        default int giveGold(Player p, int amount, String reason) { return 0; }
    }

    public static Host host = new Host() {
        @Override public void announce(SlotInstance a, Meta m, List<Player> v) {
            for (Player p : v) p.sendActionBar(Component.text(m.name() + "! ", m.color(), TextDecoration.BOLD)
                    .append(Component.text(m.sub(), NamedTextColor.GRAY).decoration(TextDecoration.BOLD, false)));
        }
        @Override public void warnSecond(SlotInstance a, Meta m, List<Player> v, int s) {}
        @Override public void activate(SlotInstance a, Meta m, List<Player> v) {}
        @Override public void end(SlotInstance a, Meta m, List<Player> v) {}
    };

    /** Ob ein Spieler das Resource Pack geladen hat (für Pack-Modelle) – vom Spielmodul gesetzt. */
    public static java.util.function.Predicate<Player> packActive = p -> false;

    protected final SlotInstance arena;
    protected int t;
    private Meta meta;
    private int warn, act;
    /** So lange bleibt die große Meldung mindestens stehen, auch wenn die Warnphase kürzer ist. */
    private static final int BIG_TICKS = 70;
    private BossBar bar;
    /** Mit Pack: unsichtbare Leiste, deren Name die Meldung ist; darunter ein leerer Platzhalter für ihre zweite Hälfte. */
    private BossBar packBar, spacer;
    private boolean big = true;
    private final Set<UUID> packViewers = new HashSet<>();
    private final Set<UUID> barViewers = new HashSet<>();
    private boolean activated, finished;

    protected ArenaEvent(SlotInstance arena) { this.arena = arena; }

    /**
     * Einheitliche Ankündigung oben unter dem Feuerring: Countdown in der Warnphase, dann Wirkdauer; dazu Ton und Chat.
     * @param warnTicks Dauer der Warnphase, @param actTicks Dauer der Wirkung (für die Bossbar)
     */
    protected void present(String id, int warnTicks, int actTicks) {
        meta = META.get(id);
        if (meta == null) return;
        warn = Math.max(1, warnTicks);
        act = Math.max(1, actTicks);
        bar = BossBar.bossBar(barName(true, (warn + 19) / 20), 1f, BossBar.Color.RED == meta.bar() ? BossBar.Color.PINK : meta.bar(),
                BossBar.Overlay.NOTCHED_10);
        packBar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        spacer = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        updatePackBar();
        List<Player> v = arena.viewers();
        syncBar(v);
        try { host.announce(arena, meta, v); } catch (Throwable ignored) {}
    }

    public Meta meta() { return meta; }

    private Component barName(boolean warning, int secs) {
        if (meta == null) return Component.empty();
        if (warning) return Component.text("⚠ ", NamedTextColor.WHITE).append(Component.text(meta.name(), meta.color()))
                .append(Component.text(" in " + secs + " s", NamedTextColor.WHITE));
        return Component.text(meta.name(), meta.color()).append(Component.text(" – aktiv", NamedTextColor.WHITE));
    }

    private void syncBar(List<Player> v) {
        if (bar == null) return;
        Set<UUID> now = new HashSet<>();
        for (Player p : v) {
            now.add(p.getUniqueId());
            if (!barViewers.add(p.getUniqueId())) continue;
            if (packActive.test(p)) {
                packViewers.add(p.getUniqueId());
                p.showBossBar(packBar);
                if (big) p.showBossBar(spacer);
            } else p.showBossBar(bar);
        }
        for (UUID id : new ArrayList<>(barViewers)) {
            if (!now.contains(id)) {
                Player p = org.bukkit.Bukkit.getPlayer(id);
                if (p != null) hideBars(p);
                barViewers.remove(id);
                packViewers.remove(id);
            }
        }
    }

    private void hideBar() {
        if (bar == null) return;
        for (UUID id : barViewers) {
            Player p = org.bukkit.Bukkit.getPlayer(id);
            if (p != null) hideBars(p);
        }
        barViewers.clear();
        packViewers.clear();
    }

    private void hideBars(Player p) {
        p.hideBossBar(bar);
        p.hideBossBar(packBar);
        p.hideBossBar(spacer);
    }

    private void updatePackBar() {
        boolean warning = t < warn;
        boolean nowBig = t < Math.max(warn, BIG_TICKS);
        if (big && !nowBig) {
            for (UUID id : packViewers) {
                Player p = org.bukkit.Bukkit.getPlayer(id);
                if (p != null) p.hideBossBar(spacer);
            }
        }
        big = nowBig;
        float left = warning ? 1f - t / (float) warn : 1f - (t - warn) / (float) act;
        // gleicher Inhalt wird von Adventure nicht noch einmal gesendet
        packBar.name(host.panel(meta, big, warning ? (warn - t + 19) / 20 : 0, Math.max(0f, Math.min(1f, left))));
    }

    /** Ein Takt. @return false, wenn das Ereignis vorbei ist. */
    public final boolean tick() {
        if (meta != null && !finished) {
            updatePackBar();
            if (t % 10 == 0) syncBar(arena.viewers());
            if (t < warn) {
                bar.progress(Math.max(0f, 1f - t / (float) warn));
                if ((warn - t) % 20 == 0) {
                    int s = (warn - t) / 20;
                    bar.name(barName(true, s));
                    try { host.warnSecond(arena, meta, arena.viewers(), s); } catch (Throwable ignored) {}
                }
            } else {
                if (!activated) {
                    activated = true;
                    bar.name(barName(false, 0));
                    bar.overlay(BossBar.Overlay.PROGRESS);
                    try { host.activate(arena, meta, arena.viewers()); } catch (Throwable ignored) {}
                }
                bar.progress(Math.max(0f, Math.min(1f, 1f - (t - warn) / (float) act)));
            }
        }
        boolean go = step(t++);
        if (!go) finish();
        return go;
    }

    private void finish() {
        if (finished) return;
        finished = true;
        hideBar();
        if (meta != null) try { host.end(arena, meta, arena.viewers()); } catch (Throwable ignored) {}
    }

    protected abstract boolean step(int t);

    /** Sofort aufräumen (Blöcke wiederherstellen, Entities entfernen). */
    public void restore() {}

    /** Abbruch von außen (Rundenende): Bossbar weg, dann aufräumen. */
    public final void dispose() {
        finished = true;
        hideBar();
        restore();
    }

    // ------------------------------------------------------------------ Hilfen

    /** Zufällige Zielpunkte: in der Nähe von Kämpfern (fair: jeder bekommt gleich viele) plus zufällige im Ring. */
    protected List<Location> targets(int perFighter, int extra, double jitter) {
        List<Location> out = new ArrayList<>();
        for (Player p : arena.fighters()) {
            for (int i = 0; i < perFighter; i++) {
                Location l = p.getLocation().clone();
                l.add((arena.random.nextDouble() * 2 - 1) * jitter, 0, (arena.random.nextDouble() * 2 - 1) * jitter);
                if (arena.insideRing(l)) out.add(ground(l));
            }
        }
        for (int i = 0; i < extra; i++) out.add(arena.randomPointInRing());
        return out;
    }

    /** Senkt einen Punkt auf den Boden ab (höchstens 8 Blöcke). */
    protected Location ground(Location l) {
        Location g = l.clone();
        g.setY(Math.floor(g.getY()));
        for (int i = 0; i < 8 && g.getBlock().isPassable() && g.getBlockY() > arena.voidY(); i++) g.subtract(0, 1, 0);
        if (!g.getBlock().isPassable()) g.add(0, 1, 0);
        return g;
    }

    protected static boolean near(Player p, Location c, double radius, double below, double above) {
        Location l = p.getLocation();
        double dx = l.getX() - c.getX(), dz = l.getZ() - c.getZ();
        double dy = l.getY() - c.getY();
        return dx * dx + dz * dz <= radius * radius && dy >= -below && dy <= above;
    }

    protected static void knock(Player p, Location from, double horizontal, double up) {
        Vector v = p.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (v.lengthSquared() < 1e-4) v = new Vector(0.01, 0, 0);
        v.normalize().multiply(horizontal).setY(up);
        p.setVelocity(p.getVelocity().add(v));
    }

    /** Partikel-Kreis am Boden (Warnmarkierung). */
    protected void ring(Location c, double r, org.bukkit.Particle particle, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points + t * 0.07;
            arena.particle(particle, c.clone().add(Math.cos(a) * r, 0.15, Math.sin(a) * r), 1, 0, 0, 0, 0);
        }
    }

    /** Partikel-Kreis mit Daten (z. B. farbiger Staub). */
    protected <D> void ring(Location c, double r, org.bukkit.Particle particle, int points, D data) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points + t * 0.07;
            arena.particle(particle, c.clone().add(Math.cos(a) * r, 0.15, Math.sin(a) * r), 1, 0, 0, 0, 0, data);
        }
    }
}
