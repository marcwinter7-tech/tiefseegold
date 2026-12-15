package de.marc.arena.game.match;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/** Alles, was pro Runde entsteht und am Rundenende verschwinden muss. */
public final class RoundResources {

    private final Plugin plugin;
    private final List<BukkitTask> tasks = new ArrayList<>();
    /** Beschwörung (Entity-UUID) -> Besitzer (Spieler-UUID). */
    private final Map<UUID, UUID> summonOwners = new HashMap<>();
    private final Map<UUID, Entity> summons = new HashMap<>();
    private final List<Entity> temporaries = new ArrayList<>();
    private final Set<Location> placedBlocks = new LinkedHashSet<>();

    public RoundResources(Plugin plugin) { this.plugin = plugin; }

    public BukkitTask schedule(Runnable task, long delay, long period) {
        Runnable safe = () -> {
            try {
                task.run();
            } catch (Throwable t) {
                plugin.getLogger().log(Level.WARNING, "Fehler in geplanter Mutations-Aufgabe", t);
            }
        };
        BukkitTask bt = period > 0
                ? plugin.getServer().getScheduler().runTaskTimer(plugin, safe, Math.max(0, delay), period)
                : plugin.getServer().getScheduler().runTaskLater(plugin, safe, Math.max(0, delay));
        tasks.add(bt);
        if (tasks.size() > 256) tasks.removeIf(BukkitTask::isCancelled);
        return bt;
    }

    public void registerSummon(Entity entity, UUID owner) {
        if (entity == null || owner == null) return;
        summonOwners.put(entity.getUniqueId(), owner);
        summons.put(entity.getUniqueId(), entity);
    }

    public void registerTemporary(Entity entity) {
        if (entity != null) temporaries.add(entity);
    }

    public UUID ownerOf(Entity entity) {
        return entity == null ? null : summonOwners.get(entity.getUniqueId());
    }

    public List<Entity> summons() {
        List<Entity> list = new ArrayList<>();
        Iterator<Map.Entry<UUID, Entity>> it = summons.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Entity> e = it.next();
            if (e.getValue().isValid()) list.add(e.getValue());
            else if (e.getValue().isDead()) { it.remove(); summonOwners.remove(e.getKey()); }
        }
        return list;
    }

    public void forgetSummon(Entity entity) {
        summonOwners.remove(entity.getUniqueId());
        summons.remove(entity.getUniqueId());
    }

    public void trackPlacedBlock(Block block) { placedBlocks.add(block.getLocation()); }

    public boolean isPlacedBlock(Block block) { return placedBlocks.contains(block.getLocation()); }

    public void untrackBlock(Block block) { placedBlocks.remove(block.getLocation()); }

    /** Bricht Aufgaben ab, entfernt Beschwörungen, temporäre Entities und Spieler-Blöcke. */
    public void cleanup() {
        for (BukkitTask t : tasks) {
            try { t.cancel(); } catch (Exception ignored) {}
        }
        tasks.clear();
        for (Entity e : summons.values()) safeRemove(e);
        summons.clear();
        summonOwners.clear();
        for (Entity e : temporaries) safeRemove(e);
        temporaries.clear();
        for (Location loc : placedBlocks) {
            try {
                if (loc.getWorld() != null) loc.getBlock().setType(Material.AIR, false);
            } catch (Exception ignored) {}
        }
        placedBlocks.clear();
    }

    private static void safeRemove(Entity e) {
        try { if (e != null && !(e instanceof org.bukkit.entity.Player)) e.remove(); } catch (Exception ignored) {}
    }
}
