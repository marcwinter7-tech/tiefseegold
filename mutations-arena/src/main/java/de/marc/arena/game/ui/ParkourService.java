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
    private record Run(Course course, long start, int cp) {}

    private final GameManager manager;
    private final Map<UUID, Run> runs = new HashMap<>();
    private final List<Map<UUID, Long>> best = List.of(new HashMap<>(), new HashMap<>());
    private final File file;
    private final List<Course> courses = new java.util.ArrayList<>();
    private BukkitTask task;

    public ParkourService(GameManager manager) {
        this.manager = manager;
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
            if (!inLobby) { if (r != null) runs.remove(id); continue; }
            Course at = null;
            for (Course c : courses) if (on(l, c.start())) at = c;
            if (at != null) {
                if (r == null || System.currentTimeMillis() - r.start() > 1500) {
                    runs.put(id, new Run(at, System.currentTimeMillis(), 0));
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
            // Kontrollpunkte der Reihe nach
            if (r.cp() < cps.size() && on(l, cps.get(r.cp()))) {
                r = new Run(c, r.start(), r.cp() + 1);
                runs.put(id, r);
                p.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
                p.sendActionBar(Text.mm("<aqua>Kontrollpunkt " + r.cp() + "/" + cps.size() + " <dark_gray>· <white>" + fmt(t)));
                continue;
            }
            if (on(l, end)) {
                runs.remove(id);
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
                if (c.id() == 1 && p.isSneaking()) {   // Spirale steht im Burghof: Schleichen = aufhören
                    runs.remove(id);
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
                runs.remove(id);
                p.sendActionBar(Text.mm("<gray>Sternenpfad abgebrochen."));
                continue;
            }
            if (manager.match() == null || !manager.match().isCombatPhase()) {
                p.sendActionBar(Text.mm("<gradient:#C58BFF:#4DFFF3>" + c.name() + "</gradient> <white>" + fmt(t)
                        + " <dark_gray>· <gray>Kontrollpunkt " + r.cp() + "/" + cps.size()
                        + (c.id() == 1 && r.cp() > 0 ? " <dark_gray>· <gray>Schleichen beim Fallen: aufhören" : "")));
            }
        }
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
