package de.marc.arena.arena;

import de.marc.arena.arena.build.BuiltArena;
import de.marc.arena.arena.build.Canvas;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.logging.Level;

/**
 * Setzt Blöcke verteilt über mehrere Ticks (Zeitbudget pro Tick), ohne Physik:
 * kein Wasser-/Lavafluss, keine Nachbar-Updates. Aufträge laufen nacheinander ab.
 */
final class BlockPlacer {

    /** Zeitbudget pro Tick in Nanosekunden (der Rest des Ticks bleibt dem Server). */
    private static final long BUDGET_NS = 22_000_000L;
    private static final BlockData AIR = Bukkit.createBlockData(Material.AIR);

    private final JavaPlugin plugin;
    private final ArrayDeque<Job> queue = new ArrayDeque<>();
    private BukkitTask task;

    BlockPlacer(JavaPlugin plugin) { this.plugin = plugin; }

    /** Ein Bauauftrag: erst alte Positionen leeren (die nicht neu belegt werden), dann neu setzen. */
    static final class Job {
        final World world;
        final int ox, oy, oz;
        final long[] clear;       // sortiert, darf null sein
        final BuiltArena build;   // darf null sein (nur leeren)
        final Runnable done;
        BlockData[] data;
        int phase = 0, i = 0;

        Job(World world, int ox, int oy, int oz, long[] clear, BuiltArena build, Runnable done) {
            this.world = world; this.ox = ox; this.oy = oy; this.oz = oz;
            this.clear = clear; this.build = build; this.done = done;
        }
    }

    void submit(Job job) {
        queue.add(job);
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    boolean busy() { return !queue.isEmpty(); }

    void stop() {
        if (task != null) task.cancel();
        task = null;
        queue.clear();
    }

    private void tick() {
        long start = System.nanoTime();
        while (!queue.isEmpty()) {
            Job j = queue.peek();
            if (!work(j, start)) return;  // Budget aufgebraucht
            queue.poll();
            try { if (j.done != null) j.done.run(); }
            catch (Throwable t) { plugin.getLogger().log(Level.SEVERE, "Fehler nach dem Arena-Bau", t); }
            if (System.nanoTime() - start > BUDGET_NS) return;
        }
        if (task != null) { task.cancel(); task = null; }
    }

    /** @return true, wenn der Auftrag fertig ist */
    private boolean work(Job j, long start) {
        int n = 0;
        if (j.phase == 0) {
            if (j.clear != null) {
                long[] keep = j.build != null ? j.build.keys : new long[0];
                while (j.i < j.clear.length) {
                    long k = j.clear[j.i++];
                    if (Arrays.binarySearch(keep, k) >= 0) continue;
                    j.world.getBlockAt(j.ox + Canvas.kx(k), j.oy + Canvas.ky(k), j.oz + Canvas.kz(k)).setBlockData(AIR, false);
                    if ((++n & 255) == 0 && System.nanoTime() - start > BUDGET_NS) return false;
                }
            }
            j.phase = 1;
            j.i = 0;
        }
        if (j.phase == 1 && j.build != null) {
            if (j.data == null) {
                j.data = new BlockData[j.build.palette.length];
                for (int p = 0; p < j.data.length; p++) {
                    try { j.data[p] = Bukkit.createBlockData(j.build.palette[p]); }
                    catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Ungültiger Blockzustand in Arena " + j.build.design.id() + ": " + j.build.palette[p]);
                        j.data[p] = Bukkit.createBlockData(Material.STONE);
                    }
                }
            }
            long[] keys = j.build.keys;
            int[] st = j.build.states;
            while (j.i < keys.length) {
                long k = keys[j.i];
                j.world.getBlockAt(j.ox + Canvas.kx(k), j.oy + Canvas.ky(k), j.oz + Canvas.kz(k)).setBlockData(j.data[st[j.i]], false);
                j.i++;
                if ((++n & 255) == 0 && System.nanoTime() - start > BUDGET_NS) return false;
            }
            j.phase = 2;
        }
        if (j.phase == 2 && j.build != null) {
            // Biom setzen (4x4x4-Zellen), damit Himmel, Nebel, Wasser- und Grasfarbe passen
            Biome biome = Registry.BIOME.get(NamespacedKey.minecraft(j.build.design.biome()));
            if (biome != null) {
                int r = Math.max(64, j.build.design.reach());
                for (int x = -r; x <= r; x += 4)
                    for (int z = -r; z <= r; z += 4)
                        for (int y = -40; y <= 72; y += 4) j.world.setBiome(j.ox + x, j.oy + y, j.oz + z, biome);
                for (int cx = (j.ox - r) >> 4; cx <= (j.ox + r) >> 4; cx++)
                    for (int cz = (j.oz - r) >> 4; cz <= (j.oz + r) >> 4; cz++)
                        if (j.world.isChunkLoaded(cx, cz)) j.world.refreshChunk(cx, cz);
            }
            j.phase = 3;
        }
        return true;
    }
}
