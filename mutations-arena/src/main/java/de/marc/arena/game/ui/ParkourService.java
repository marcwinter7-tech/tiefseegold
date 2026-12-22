package de.marc.arena.game.ui;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sternenpfad: Jump &amp; Run über die Nebeninseln der Lobby. Start-, Kontrollpunkt- und Ziel-Platten kommen
 * aus dem Bauplan (Markierungen parkour_start/_cp/_end). Wer fällt, landet am letzten Kontrollpunkt;
 * Bestzeiten liegen in parkour.yml.
 */
public final class ParkourService {

    /** Strecke einer Lobby (0 Sternenpfad, 1 Drachenspirale). */
    private record Course(int id, String name, Location start, Location end, List<Location> cps) {}
    /** since = Zeitpunkt des letzten Kontrollpunkts (bzw. Starts): danach läuft die Verfallsfrist. */
    private record Run(Course course, long start, int cp, long since) {}
    /** Ohne nächsten Kontrollpunkt verfällt der Lauf nach dieser Zeit. */
    private static final long EXPIRE_MS = 90_000;
    private static ParkourService instance;

    private final GameManager manager;
    private final Map<UUID, Run> runs = new HashMap<>();
    private final List<Map<UUID, Long>> best = List.of(new HashMap<>(), new HashMap<>());
    private final File file;
    private final List<Course> courses = new java.util.ArrayList<>();
    private BukkitTask task;

    public ParkourService(GameManager manager) {
        this.manager = manager;
        instance = this;
        this.file = new File(manager.plugin().getDataFolder(), "parkour.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String k : y.getKeys(false)) {
            try { best.get(0).put(UUID.fromString(k), y.getLong(k)); } catch (IllegalArgumentException ignored) {}
        }
        var z = y.getConfigurationSection("drachenspirale");
        if (z != null) for (String k : z.getKeys(false)) {
            try { best.get(1).put(UUID.fromString(k), z.getLong(k)); } catch (IllegalArgumentException ignored) {}
        }
    }

    public void start() {
        courses.clear();
        runs.clear();
        var am = (de.marc.arena.arena.ArenaManager) manager.arenas();
        for (int li = 0; li < 2; li++) {
            List<Location> s = am.lobbyMarkers(li, "parkour_start"), e = am.lobbyMarkers(li, "parkour_end");
            if (!s.isEmpty() && !e.isEmpty())
                courses.add(new Course(li, li == 1 ? "Drachenspirale" : "Sternenpfad", s.get(0), e.get(0), am.lobbyMarkers(li, "parkour_cp")));
        }
        if (courses.isEmpty()) return;
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 20L, 2L);
    }

    /** Bestzeiten (ms) aller Spieler. */
    public Map<UUID, Long> bestTimes(int lobby) { return java.util.Collections.unmodifiableMap(best.get(lobby)); }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    private static boolean on(Location p, Location plate) {
        if (!p.getWorld().equals(plate.getWorld())) return false;
        double dx = p.getX() - plate.getX(), dz = p.getZ() - plate.getZ(), dy = p.getY() - plate.getY();
        return dx * dx + dz * dz < 0.8 * 0.8 && dy > -0.6 && dy < 1.2;
    }

    private void tick() {
        if (courses.isEmpty()) return;
        for (Player p : courses.get(0).start().getWorld().getPlayers()) {
            Location l = p.getLocation();
            UUID id = p.getUniqueId();
            Run r = runs.get(id);
            boolean inLobby = manager.arenas().isInLobby(l);
            if (!inLobby) { if (r != null) end(p); continue; }
            Course at = null;
            for (Course c : courses) if (on(l, c.start())) at = c;
            if (at != null) {
                if (r == null || System.currentTimeMillis() - r.start() > 1500) {
                    runs.put(id, new Run(at, System.currentTimeMillis(), 0, System.currentTimeMillis()));
                    p.playSound(l, Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.6f);
                    p.sendActionBar(Text.mm("<gradient:#C58BFF:#4DFFF3><bold>" + at.name() + "</bold></gradient> <gray>gestartet – viel Glück!"));
                }
                continue;
            }
            if (r == null) continue;
            Course c = r.course();
            Location start = c.start(), end = c.end();
            List<Location> cps = c.cps();
            long t = System.currentTimeMillis() - r.start();
            long left = EXPIRE_MS - (System.currentTimeMillis() - r.since());
            if (left <= 0) {
                end(p);
                p.playSound(l, Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.4f);
                p.sendActionBar(Text.mm("<gray>Zeit um – deine Kontrollpunkte sind <red>verfallen<gray>."));
                continue;
            }
            giveItem(p);
            // Kontrollpunkte der Reihe nach
            if (r.cp() < cps.size() && on(l, cps.get(r.cp()))) {
                r = new Run(c, r.start(), r.cp() + 1, System.currentTimeMillis());
                runs.put(id, r);
                p.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
                p.sendActionBar(Text.mm("<aqua>Kontrollpunkt " + r.cp() + "/" + cps.size() + " <dark_gray>· <white>" + fmt(t)));
                continue;
            }
            if (on(l, end)) {
                end(p);
                if (r.cp() < cps.size()) {
                    p.sendActionBar(Text.mm("<red>Du hast einen Kontrollpunkt ausgelassen."));
                    continue;
                }
                finish(p, c, t);
                continue;
            }
            // heruntergefallen: zurück zum letzten Kontrollpunkt (bzw. Start)
            Location back = r.cp() == 0 ? start : cps.get(r.cp() - 1);
            Location ahead = r.cp() < cps.size() ? cps.get(r.cp()) : end;
            if (l.getY() < Math.min(back.getY(), ahead.getY()) - 10) {
                if (p.isSneaking() || r.cp() == 0) {   // Schleichen = aufhören; ohne Kontrollpunkt endet der Lauf einfach
                    end(p);
                    p.sendActionBar(Text.mm("<gray>" + c.name() + " abgebrochen."));
                    continue;
                }
                Location to = back.clone().add(0, 0.2, 0);
                to.setYaw(l.getYaw());
                to.setPitch(l.getPitch());
                p.teleport(to);
                p.setFallDistance(0);
                p.playSound(to, Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 1.4f);
                continue;
            }
            // zurück auf der Hauptinsel (weit weg vom Start) = Lauf abgebrochen
            if (c.id() == 0 && l.getY() > start.getY() - 3 && l.getY() < start.getY() + 6 && horiz(l) < 30 && horiz(l, start) > 6) {
                end(p);
                p.sendActionBar(Text.mm("<gray>Sternenpfad abgebrochen."));
                continue;
            }
            if (manager.match() == null || !manager.match().isCombatPhase()) {
                p.sendActionBar(Text.mm("<gradient:#C58BFF:#4DFFF3>" + c.name() + "</gradient> <white>" + fmt(t)
                        + " <dark_gray>· <gray>Kontrollpunkt " + r.cp() + "/" + cps.size()
                        + " <dark_gray>· " + (left < 20_000 ? "<red>" : "<gray>") + "verfällt in " + (left + 999) / 1000 + " s"));
            }
        }
    }

    /** Lauf beenden, Kontrollpunkte vergessen, Item wegnehmen. */
    private void end(Player p) {
        runs.remove(p.getUniqueId());
        var inv = p.getInventory();
        if (LobbyItems.PARKOUR.equals(de.marc.arena.game.util.Items.tag(inv.getItem(LobbyItems.PARKOUR_SLOT), de.marc.arena.game.Keys.LOBBY_ITEM)))
            inv.setItem(LobbyItems.PARKOUR_SLOT, null);
    }

    private void giveItem(Player p) {
        var inv = p.getInventory();
        var cur = inv.getItem(LobbyItems.PARKOUR_SLOT);
        if (cur == null || cur.getType().isAir()) inv.setItem(LobbyItems.PARKOUR_SLOT, LobbyItems.parkour());
    }

    /** Rechtsklick auf „Parkour beenden“. */
    public static void cancel(Player p) {
        if (instance == null) return;
        Run r = instance.runs.get(p.getUniqueId());
        instance.end(p);
        if (r == null) return;
        p.setFallDistance(0);
        p.teleport(instance.manager.arenas().lobbySpawn());
        p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 1.2f);
        p.sendActionBar(Text.mm("<gray>" + r.course().name() + " beendet – Kontrollpunkte aufgelöst."));
    }

    private double horiz(Location l) {
        double dx = l.getX() - 0.5, dz = l.getZ() - 0.5;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private double horiz(Location a, Location b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void finish(Player p, Course c, long t) {
        Map<UUID, Long> best = this.best.get(c.id());
        Long old = best.get(p.getUniqueId());
        boolean record = old == null || t < old;
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
        p.showTitle(net.kyori.adventure.title.Title.title(Text.mm("<gradient:#FFE14D:#FF6BD5:#4DFFF3><bold>Geschafft!"),
                Text.mm("<white>" + fmt(t) + (record ? " <gold>· neue Bestzeit!" : " <gray>· Bestzeit " + fmt(old))),
                net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(150), java.time.Duration.ofMillis(2500), java.time.Duration.ofMillis(500))));
        if (record) {
            best.put(p.getUniqueId(), t);
            save();
            for (Player o : c.start().getWorld().getPlayers())
                if (manager.arenas().isInLobby(o.getLocation()))
                    o.sendMessage(Text.msg("<gradient:#C58BFF:#4DFFF3>" + c.name() + ":</gradient> <white>" + p.getName() + " <gray>schafft eine neue Bestzeit: <gold>" + fmt(t)));
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        best.get(0).forEach((k, v) -> y.set(k.toString(), v));
        best.get(1).forEach((k, v) -> y.set("drachenspirale." + k, v));
        try { y.save(file); } catch (IOException e) { manager.plugin().getLogger().warning("parkour.yml: " + e); }
    }

    static String fmt(long ms) {
        long m = ms / 60000, s = ms / 1000 % 60, d = ms / 100 % 10;
        return (m > 0 ? m + ":" + (s < 10 ? "0" : "") : "") + s + "," + d + " s";
    }
}
