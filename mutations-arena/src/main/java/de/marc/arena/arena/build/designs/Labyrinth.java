package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/** Labyrinth: kreisrunder Heckengarten in der Abenddämmerung, Wachtürme an den Ecken, Brunnenplatz in der Mitte. */
public final class Labyrinth extends ArenaDesign {

    @Override public String id() { return "labyrinth"; }
    @Override public String displayName() { return "Labyrinth"; }
    @Override public String description() { return "Enge Heckengänge, wenig Sicht – und das Labyrinth verändert sich."; }
    @Override public String icon() { return "AZALEA_LEAVES"; }
    @Override public int playRadius() { return 35; }
    @Override public int spawnRadius() { return 32; }
    @Override public long time() { return 12600; }
    @Override public String biome() { return "forest"; }
    @Override public int[] skyColors() { return new int[]{0x2B2F66, 0xE88F6B}; }
    @Override public int minY() { return -2; }
    @Override public int maxY() { return 11; }

    private static final Pal HEDGE = Pal.of("oak_leaves[persistent=true]", 6, "azalea_leaves[persistent=true]", 3,
            "flowering_azalea_leaves[persistent=true]", 1, "dark_oak_leaves[persistent=true]", 2);
    private static final Pal PATH = Pal.of("dirt_path", 5, "gravel", 2, "coarse_dirt", 2, "packed_mud", 1, "moss_block", 1);

    /** Ringmauern (Radius) und ihre Öffnungen (Winkel in Grad innerhalb eines Viertels, wiederholt alle 90°). */
    private static final double[] WALLS = {9, 14, 19, 24, 29};
    private static final double[][] GAPS = {{0}, {25, 65}, {0}, {15, 50, 75}, {45}};
    /** Sperren in den Gängen nach der Ringmauer mit gleichem Index (Gang zwischen WALLS[i] und WALLS[i+1]). */
    private static final double[][] BLOCKS = {{45}, {35, 55}, {20, 70}, {0, 62}, {}};

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Boden
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 41) return -1;
            double n = Noise.f2(Math.cos(a) * 25 + 3, Math.sin(a) * 25 + 3, 7, seed);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 5.0));
            return (int) Math.round(-1 + Math.min(1, (d - 41) / 4) * fall * (1 + n * 12));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (depth == 0) {
                if (d <= 8.5) return null;
                if (d <= 35) return PATH.pick(c.rnd);
                return Noise.rand(x, y, z, 2) < 0.8 ? "grass_block" : "moss_block";
            }
            return depth < 3 ? "dirt" : "stone";
        });
        plaza(c);
        hedges(c);
        c.rot4(() -> tower(c));
        c.rot4(() -> arches(c));
        boundary(c);
        backdrop(c);
        Kit.underside(c, 52, -4, 46, Pal.of("stone", 5, "andesite", 2, "dirt", 3, "tuff", 1, "mossy_cobblestone", 1,
                "coal_ore", 1, "rooted_dirt", 1), seed + 3);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.12, "roots");
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.04, "vines");
    }

    private static double angDist(double a, double b) {
        double d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    private static boolean nearAngle(double deg, double[] list, double halfWidthDeg) {
        for (double g : list) for (int q = 0; q < 4; q++) if (angDist(deg, g + q * 90) <= halfWidthDeg) return true;
        return false;
    }

    private void hedges(Canvas c) {
        for (int x = -35; x <= 35; x++)
            for (int z = -35; z <= 35; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                if (deg < 0) deg += 360;
                for (int i = 0; i < WALLS.length; i++) {
                    double R = WALLS[i];
                    if (Math.abs(d - R) < 0.55) {
                        double half = Math.toDegrees(1.7 / R);
                        if (!nearAngle(deg, GAPS[i], half)) hedge(c, x, z, d, deg, i, true);
                    }
                    if (i + 1 < WALLS.length && d > R + 0.5 && d < WALLS[i + 1] - 0.5) {
                        double half = Math.toDegrees(0.6 / d);
                        if (nearAngle(deg, BLOCKS[i], half)) hedge(c, x, z, d, deg, i, false);
                    }
                }
            }
        // Nischen mit Bänken und Blumen in den Gängen (gleich für alle Seiten)
        c.rot4(() -> {
            c.set(16, 0, 7, stairs("spruce_stairs", "east", false));
            c.set(16, 0, 8, stairs("spruce_stairs", "east", false));
            c.set(7, 0, 26, "potted_red_tulip");
            Kit.lampPost(c, 21, 0, 4, 2, "spruce_fence", false);
            Kit.lampPost(c, 4, 0, 26, 2, "spruce_fence", false);
            Kit.lampPost(c, 12, 0, 17, 2, "spruce_fence", false);
            c.set(11, 0, 5, "lantern[hanging=false]");
            c.set(26, 0, 11, "composter[level=0]");
            c.set(25, 0, 12, "barrel[facing=up]");
            // kleiner Blumenbrunnen in einer Nische
            c.set(20, 0, 12, "cauldron");
            c.set(20, -1, 11, "moss_block");
            c.set(20, 0, 11, "pink_tulip");
            c.set(21, 0, 12, "lily_of_the_valley");
        });
    }

    private void hedge(Canvas c, int x, int z, double d, double deg, int ring, boolean wall) {
        for (int y = 0; y <= 2; y++) c.set(x, y, z, HEDGE.pick(c.rnd));
        c.set(x, -1, z, "moss_block");
        // Gruppen für das Ereignis "Das Labyrinth verändert sich": Stücke von Ring 15/19 bei 45°+k·90°
        if (wall && (ring == 3 || ring == 2)) {
            for (int q = 0; q < 4; q++) {
                if (angDist(deg, 45 + q * 90) <= Math.toDegrees(1.6 / d))
                    for (int y = 0; y <= 2; y++) c.mark("gate" + q, x, y, z);
            }
        }
        if (Noise.rand(x, 3, z, 9) < 0.08) c.set(x, 3, z, "flowering_azalea_leaves[persistent=true]");
    }

    private void plaza(Canvas c) {
        for (int x = -9; x <= 9; x++)
            for (int z = -9; z <= 9; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 8.6) continue;
                String s = d < 1.5 ? "chiseled_stone_bricks" : Math.abs(d - 4.5) < 0.5 ? "polished_andesite"
                        : (x + z & 1) == 0 ? "stone_bricks" : Pal.of("mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks").pick(c.rnd);
                c.set(x, -1, z, s);
                // erhöhter Innenkreis (eine Stufe)
                if (d <= 3.6) c.set(x, 0, z, d < 1.5 ? "chiseled_stone_bricks" : d > 2.7 ? "stone_brick_slab[type=bottom]" : "polished_andesite");
            }
        c.set(0, 0, 0, "lodestone");
        c.rot4(() -> {
            // Beete mit Blumen zwischen den Eingängen
            c.set(5, 0, 5, "mossy_stone_brick_wall");
            c.set(5, 1, 5, "lantern[hanging=false]");
            // kleine Wasserbecken mit Seerosen
            for (int[] q : new int[][]{{6, 3}, {6, 4}, {7, 3}, {3, 6}, {4, 6}, {3, 7}}) c.set(q[0], -1, q[1], "water");
            c.set(6, 0, 3, "lily_pad");
            c.set(3, 0, 6, "lily_pad");
            c.set(7, 0, 4, stairs("stone_brick_stairs", "west", false));
            c.set(4, 0, 7, stairs("stone_brick_stairs", "north", false));
            c.set(6, -1, 6, "grass_block");
            c.set(6, 0, 6, "rose_bush[half=lower]");
            c.set(6, 1, 6, "rose_bush[half=upper]");
            c.set(7, 0, 6, "lily_of_the_valley");
            c.set(6, 0, 7, "allium");
        });
    }

    /** Wachturm auf der Diagonale (am Außenrand) mit Leiter und Zinnen. */
    private void tower(Canvas c) {
        int tx = 25, tz = 25, top = 7;
        for (int x = tx - 3; x <= tx + 3; x++)
            for (int z = tz - 3; z <= tz + 3; z++) {
                double d = Math.sqrt((x - tx) * (x - tx) + (z - tz) * (z - tz));
                if (d > 2.2) continue;
                for (int y = -1; y <= top; y++) {
                    String s = y == top ? "polished_andesite" : (y % 3 == 2 && d > 1.5) ? "chiseled_stone_bricks"
                            : Pal.of("stone_bricks", 5, "mossy_stone_bricks", 2, "cracked_stone_bricks", 1).pick(c.rnd);
                    c.set(x, y, z, s);
                }
                if (d > 1.5) {
                    boolean merlon = ((x + z) & 1) == 0;
                    c.set(x, top + 1, z, merlon ? "stone_bricks" : "stone_brick_wall");
                    if (merlon) c.set(x, top + 2, z, "stone_brick_slab[type=bottom]");
                } else c.clear(x, top + 1, z);
            }
        // Leiter zur Mitte hin
        for (int y = 0; y <= top + 1; y++) c.set(23, y, 24, "ladder[facing=west]");
        c.clear(23, top + 1, 25);
        c.clear(24, top + 1, 24);
        c.clear(24, top + 2, 24);
        c.set(25, top + 1, 25, "lantern[hanging=false]");
        c.set(26, top - 1, 23, "red_wall_banner[facing=north]");
        c.set(24, 4, 23, "red_wall_banner[facing=north]");
        c.set(27, 3, 26, "vine[west=true]");
        c.set(27, 5, 24, "vine[west=true]");
    }

    /** Steinbögen mit Laternen über den Eingängen des Platzes und den äußeren Öffnungen. */
    private void arches(Canvas c) {
        // Platz-Eingang bei 0° (Ring 7)
        for (int z : new int[]{-2, 2}) {
            for (int y = 0; y <= 3; y++) c.set(9, y, z, y == 3 ? "chiseled_stone_bricks" : "stone_bricks");
        }
        for (int z = -1; z <= 1; z++) c.set(9, 4, z, z == 0 ? "chiseled_stone_bricks" : "stone_brick_slab[type=bottom]");
        c.set(9, 3, -1, stairs("stone_brick_stairs", "south", true));
        c.set(9, 3, 1, stairs("stone_brick_stairs", "north", true));
        Kit.hangLantern(c, 9, 2, 0, 0, false);
        c.set(9, 3, 0, "stone_bricks");
        c.set(9, 5, 0, "flowering_azalea_leaves[persistent=true]");
        // Äußere Öffnung bei 45° (Ring 23): Säulen beidseits
        double a1 = Math.toRadians(45 - 6), a2 = Math.toRadians(45 + 6);
        for (double a : new double[]{a1, a2}) {
            int x = (int) Math.round(Math.cos(a) * 29), z = (int) Math.round(Math.sin(a) * 29);
            for (int y = 0; y <= 3; y++) c.set(x, y, z, y == 3 ? "chiseled_stone_bricks" : "mossy_stone_bricks");
            c.set(x, 4, z, "lantern[hanging=false]");
        }
    }

    private void boundary(Canvas c) {
        // Äußere Hecke (höher) mit Mauersockel
        for (int x = -37; x <= 37; x++)
            for (int z = -37; z <= 37; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - 34.5) < 0.6) {
                    if (!c.isEmpty(x, 3, z)) continue; // Turm
                    c.set(x, 0, z, Pal.of("stone_bricks", 3, "mossy_stone_bricks", 2).pick(c.rnd));
                    for (int y = 1; y <= 3; y++) c.set(x, y, z, HEDGE.pick(c.rnd));
                }
            }
    }

    private void backdrop(Canvas c) {
        // Schlossgarten: hohe Bäume, Ziermauer mit Laternen, Hügel
        for (int x = -52; x <= 52; x++)
            for (int z = -52; z <= 52; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - 38.5) < 0.55) {
                    int t = c.top(x, z, -3, 24);
                    for (int y = t + 1; y <= t + 2; y++) c.set(x, y, z, Pal.of("stone_bricks", 3, "mossy_stone_bricks", 2, "cracked_stone_bricks", 1).pick(c.rnd));
                    c.set(x, t + 3, z, ((x + z) & 3) == 0 ? "lantern[hanging=false]" : "stone_brick_slab[type=bottom]");
                }
            }
        for (int i = 0; i < 80; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 41 + c.rnd.nextDouble() * 9;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 24);
            if (t == Integer.MIN_VALUE) continue;
            switch (i % 4) {
                case 0 -> Kit.bigTree(c, x, t + 1, z, 6 + c.rnd.nextInt(3), "dark_oak_log", "dark_oak_wood", "dark_oak_leaves", c.rnd, 3.4);
                case 1 -> Kit.bigTree(c, x, t + 1, z, 5, "oak_log", "oak_wood", "oak_leaves", c.rnd, 3.0);
                case 2 -> Kit.spruce(c, x, t + 1, z, 9, "spruce_leaves", c.rnd, false);
                default -> Kit.oak(c, x, t + 1, z, 5, "birch_log", "birch_leaves", c.rnd);
            }
        }
        Kit.scatter(c, -52, -52, 52, 52, -2, 24, n -> n.equals("grass_block") || n.equals("moss_block"), 0.35,
                Pal.of("short_grass", 10, "fern", 3, "tall:large_fern", 1, "red_mushroom", 1, "brown_mushroom", 1,
                        "lily_of_the_valley", 1, "tall:tall_grass", 2, "firefly_bush", 1));
    }
}
