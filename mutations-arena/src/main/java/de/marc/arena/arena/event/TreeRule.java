package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Der Rand der Baumscheibe verdorrt Stück für Stück und bricht drei Sekunden später ab: die Fläche wird immer kleiner. */
final class TreeRule implements MapRule {
    /** Verdorrtes Holz – daran erkennt man, was gleich abbricht (und der Jahreszeitenwechsel lässt es in Ruhe). */
    static final Set<Material> DEAD = Set.of(Material.PALE_OAK_WOOD, Material.MUD, Material.GRAY_TERRACOTTA);
    private static final Set<Material> CAP = Set.of(Material.RED_MUSHROOM_BLOCK, Material.SHROOMLIGHT, Material.WHITE_TERRACOTTA, Material.ORANGE_TERRACOTTA);
    private static final int PARTS = 14, START = 25 * 20, EVERY = 28, WARN = 60;
    private static final double[] RINGS = {99, 28.5, 25.5, 22.5, 19.5};
    private final SlotInstance arena;
    private final List<BlockDisplay> falling = new ArrayList<>();
    private final int[] order = new int[PARTS];

    TreeRule(SlotInstance arena) {
        this.arena = arena;
        int s = arena.random.nextInt(PARTS);
        for (int i = 0; i < PARTS; i++) order[i] = (s + i * 5) % PARTS;
    }

    @Override
    public void tick(int age) {
        int t = age - START, n = Math.floorDiv(t, EVERY), all = PARTS * (RINGS.length - 1);
        if (t >= 0 && t % EVERY == 0 && n < all) wither(n);
        int f = t - WARN;
        if (f >= 0 && f % EVERY == 0 && f / EVERY < all) drop(f / EVERY);
        if (t >= 0 && t % 4 == 0) for (int i = Math.max(0, n - 2); i <= Math.min(all - 1, n); i++) {
            double a = (order[i % PARTS] + .5) / PARTS * Math.PI * 2, r = RINGS[i / PARTS + 1] + 1.6;
            if (!holds(Math.sin(a) * r, Math.cos(a) * r)) arena.particle(Particle.BLOCK, arena.rel(Math.sin(a) * r, 1.1, Math.cos(a) * r), 8, 2.4, .1, 2.4, 0, Material.PALE_OAK_WOOD.createBlockData());
        }
    }

    /** Zum Stamm hin bleibt der Boden fest. */
    private static boolean holds(double x, double z) { return z < -17; }

    private interface Column { void at(int x, int z); }

    private void each(int n, Column c) {
        each(n, RINGS[n / PARTS + 1], RINGS[n / PARTS], c);
    }

    private void each(int n, double in, double out, Column c) {
        int part = order[n % PARTS];
        for (int x = -38; x <= 38; x++) for (int z = -17; z <= 38; z++) {
            double r = Math.hypot(x, z);
            int p = Math.floorMod((int) Math.floor(Math.atan2(x, z) / (Math.PI * 2) * PARTS), PARTS);
            if (p == part && r >= in && r < out) c.at(x, z);
        }
    }

    private void wither(int n) {
        each(n, (x, z) -> {
            for (int y = 3; y >= 0; y--) {
                Block b = arena.relBlock(x, y, z);
                if (!b.getType().isOccluding()) continue;
                int h = (x * 7 + z * 13 & 15);
                arena.setTemp(b, (h < 9 ? Material.PALE_OAK_WOOD : h < 13 ? Material.GRAY_TERRACOTTA : Material.MUD).createBlockData());
                break;
            }
        });
        Location l = mid(n);
        for (Player p : arena.fighters()) if (p.getLocation().distanceSquared(l) < 400) p.playSound(l, Sound.BLOCK_WOOD_BREAK, 1f, .5f);
    }

    private Location mid(int n) {
        double a = (order[n % PARTS] + .5) / PARTS * Math.PI * 2, r = RINGS[n / PARTS + 1] + 1.6;
        return arena.rel(Math.sin(a) * r, 1, Math.cos(a) * r);
    }

    private void drop(int n) {
        falling.removeIf(d -> { d.remove(); return true; });
        int[] k = {0};
        each(n, (x, z) -> {
            for (int y = 16; y >= -45; y--) {
                Block b = arena.relBlock(x, y, z);
                if (b.getType().isAir() || b.getType() == Material.LIGHT) continue;
                BlockData d = b.getBlockData();
                arena.setTemp(b, Material.AIR.createBlockData());
                if (y >= -2 && d.getMaterial().isOccluding() && k[0]++ % 5 == 0 && falling.size() < 26) fall(b, d);
            }
        });
        // der große Pilz steht auf dem letzten Ring, sein Hut ragt nach innen: er fällt mit
        if (n / PARTS == RINGS.length - 2) each(n, 12, RINGS[RINGS.length - 1], (x, z) -> {
            for (int y = 4; y <= 16; y++) {
                Block b = arena.relBlock(x, y, z);
                if (CAP.contains(b.getType())) arena.setTemp(b, Material.AIR.createBlockData());
            }
        });
        Location l = mid(n);
        arena.particle(Particle.BLOCK, l, 50, 2.6, .6, 2.6, 0, Material.PALE_OAK_WOOD.createBlockData());
        for (Player p : arena.fighters()) if (p.getLocation().distanceSquared(l) < 900) p.playSound(l, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, .7f, .5f);
    }

    /** Brocken, der kippend in die Tiefe stürzt. */
    private void fall(Block b, BlockData data) {
        BlockDisplay d = arena.world().spawn(b.getLocation(), BlockDisplay.class, e -> { e.setBlock(data); e.setPersistent(false); e.setViewRange(3); });
        arena.trackEntity(d);
        falling.add(d);
        double a = arena.random.nextDouble() * 1.6 - .8, c = arena.random.nextDouble() * 1.6 - .8;
        org.bukkit.Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(24);
            d.setTransformation(new Transformation(new Vector3f((float) a * 2, -38, (float) c * 2), new Quaternionf().rotateXYZ((float) a * 2, 0, (float) c * 2), new Vector3f(1), new Quaternionf()));
        }, 2);
    }
}
