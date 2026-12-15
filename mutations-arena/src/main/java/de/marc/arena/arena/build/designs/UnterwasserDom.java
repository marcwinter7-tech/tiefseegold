package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

/** Unterwasser-Dom: Glaskuppel mit Prismarin-Rippen am Meeresgrund, Wasserkanäle innen, Korallenriff außen. */
public final class UnterwasserDom extends ArenaDesign {

    @Override public String id() { return "unterwasser_dom"; }
    @Override public String displayName() { return "Unterwasser-Dom"; }
    @Override public String description() { return "Eine Glaskuppel am Meeresgrund – Wasserkanäle, Strömungen und Platz für den Dreizack."; }
    @Override public String icon() { return "PRISMARINE"; }
    @Override public int playRadius() { return 25; }
    @Override public int spawnRadius() { return 22; }
    @Override public long time() { return 6000; }
    @Override public String biome() { return "warm_ocean"; }
    @Override public int[] skyColors() { return new int[]{0x1B4F7A, 0x48A6C9}; }
    @Override public int minY() { return -3; }
    @Override public String renderHints() { return "xray"; }
    @Override public int maxY() { return 10; }

    static final int R = 27, SEA_TOP = 29;
    private static final Pal FLOOR = Pal.of("prismarine_bricks", 6, "prismarine", 3, "dark_prismarine", 1);
    private static final Pal SAND = Pal.of("sand", 6, "gravel", 2, "clay", 1, "suspicious_sand", 0 + 1);
    private static final String[] CORALS = {"tube", "brain", "bubble", "fire", "horn"};

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Meeresboden
        Kit.terrain(c, 0, 40, (x, z) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= R + 0.5) return -2;
            double a = Math.atan2(z, x);
            double n = Noise.f2(x, z, 7, seed);
            double wallR = 34.5 + 3 * Noise.n2(Math.cos(a) * 4 + 3, Math.sin(a) * 4 + 3, 1.3, seed + 7);
            if (d < wallR) return (int) Math.round(-3 + n * 4 + (Noise.n2(x, z, 3, seed + 1) > 0.8 ? 3 : 0));
            // unregelmäßige Riffwand, die das Meeresbecken umschließt (Grate und Felsnasen)
            double rise = Math.min(1, (d - wallR) / 2.5);
            double crag = Noise.f2(Math.cos(a) * 20, Math.sin(a) * 20 + d, 4, seed + 2);
            return (int) Math.round(-3 + rise * (SEA_TOP + 1 + crag * 10));
        }, 3, (x, y, z, depth, top) -> {
            if (top <= 2) return depth == 0 ? SAND.pick(c.rnd) : depth < 3 ? "sandstone" : "stone";
            double v = Noise.n3(x, y, z, 3.5, 13);
            if (depth == 0 && top > SEA_TOP) return v < 0.5 ? "mossy_cobblestone" : "stone";
            if (v > 0.8) return CORALS[Math.floorMod(x + z, 5)] + "_coral_block";
            if (v > 0.7) return "prismarine";
            int band = Math.floorMod(y + (int) (Noise.n2(x, z, 5, 3) * 3), 7);
            return band < 2 ? "sandstone" : band < 4 ? "stone" : band < 5 ? "tuff" : band < 6 ? "andesite" : "dark_prismarine";
        });
        dome(c);
        floor(c);
        c.rot4(() -> interior(c));
        sea(c, seed);
        Kit.underside(c, 40, -6, 36, Pal.of("stone", 4, "sandstone", 3, "prismarine", 1, "andesite", 2, "gravel", 1, "clay", 1), seed + 4);
        Kit.danglers(c, -40, -40, 40, 40, -45, -6, 0.06, "roots");
    }

    private void dome(Canvas c) {
        for (int x = -R - 1; x <= R + 1; x++)
            for (int z = -R - 1; z <= R + 1; z++)
                for (int y = -1; y <= R; y++) {
                    double d = Math.sqrt(x * x + z * z + y * y);
                    if (Math.abs(d - R) > 0.55) continue;
                    double deg = Math.toDegrees(Math.atan2(z, x));
                    double lat = Math.toDegrees(Math.asin(Math.min(1, y / (double) R)));
                    boolean rib = false;
                    for (int k = -8; k <= 8; k++) if (Math.abs(deg - k * 45) < Math.toDegrees(0.7 / Math.max(1, Math.sqrt(x * x + z * z)))) rib = true;
                    boolean ringLat = Math.abs(lat - 25) < 1.6 || Math.abs(lat - 55) < 1.8 || y <= 0;
                    String s;
                    if (y <= 0) s = "dark_prismarine";
                    else if (rib && ringLat) s = "sea_lantern";
                    else if (rib) s = "prismarine_bricks";
                    else if (ringLat) s = "dark_prismarine";
                    else s = ((x + y + z) & 3) == 0 ? "light_blue_stained_glass" : "glass";
                    c.set(x, y, z, s);
                }
        // Krone oben
        c.disc(0, R, 0, 2.2, Pal.of("dark_prismarine"));
        c.set(0, R + 1, 0, "conduit");
    }

    private void floor(Canvas c) {
        for (int x = -R; x <= R; x++)
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > R - 0.5) continue;
                double deg = Math.toDegrees(Math.atan2(z, x));
                String s = Math.abs(d - 8) < 0.5 || Math.abs(d - 21) < 0.5 ? "dark_prismarine"
                        : (Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0) ? "sea_lantern" : FLOOR.pick(c.rnd);
                c.set(x, -1, z, s);
                c.set(x, -2, z, "prismarine_bricks");
                // Kanäle: Ring bei r≈15 (Lücken auf den Achsen) und vier Diagonalen
                boolean ring = Math.abs(d - 15) < 1.0 && !nearAxis(deg, Math.toDegrees(2.0 / 15));
                boolean diag = d > 9 && d < 24 && nearDiag(deg, Math.toDegrees(1.0 / d));
                if (ring || diag) {
                    c.set(x, -1, z, "water");
                    c.set(x, -2, z, "water");
                    c.set(x, -3, z, Noise.rand(x, 0, z, 3) < 0.15 ? "sea_lantern" : "prismarine");
                    c.mark("channel", x, -1, z);
                    if (Noise.rand(x, 1, z, 3) < 0.12) c.set(x, -2, z, "seagrass");
                    else if (Noise.rand(x, 1, z, 4) < 0.06) c.set(x, -2, z, "sea_pickle[pickles=3,waterlogged=true]");
                }
            }
        for (int q = 0; q < 4; q++) {
            double a = Math.toRadians(45 + q * 90);
            c.mark("geyser", (int) Math.round(Math.cos(a) * 12), -1, (int) Math.round(Math.sin(a) * 12));
        }
    }

    private static boolean nearAxis(double deg, double half) {
        for (int q = -4; q <= 4; q++) if (Math.abs(deg - q * 90) <= half) return true;
        return false;
    }

    private static boolean nearDiag(double deg, double half) {
        for (int q = -4; q <= 4; q++) if (Math.abs(deg - (45 + q * 90)) <= half) return true;
        return false;
    }

    private void aquarium(Canvas c, int x, int z, int h, int coral) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                c.set(x + dx, 0, z + dz, "dark_prismarine");
                for (int y = 1; y < h; y++) c.set(x + dx, y, z + dz, edge ? (Math.abs(dx) + Math.abs(dz) == 2 ? "prismarine_bricks" : "glass") : "water");
                c.set(x + dx, h, z + dz, edge ? "prismarine_brick_slab[type=bottom]" : "sea_lantern");
            }
        String col = CORALS[coral % CORALS.length];
        c.set(x, 1, z, col + "_coral_block");
        c.set(x, 2, z, col + "_coral[waterlogged=true]");
        c.set(x, 3, z, "sea_pickle[pickles=2,waterlogged=true]");
    }

    private void interior(Canvas c) {
        // Aquarium-Säulen als Deckung
        aquarium(c, 12, 5, 5, 0);
        aquarium(c, 5, -12 + 0, 4, 2);
        // Bänke aus Prismarin und kleine Mauern
        c.set(19, 0, 9, "prismarine_brick_stairs[facing=west,half=bottom]");
        c.set(19, 0, 10, "prismarine_brick_stairs[facing=west,half=bottom]");
        c.set(7, 0, 2, "prismarine_wall");
        c.set(7, 1, 2, "sea_lantern");
        c.set(2, 0, 7, "prismarine_wall");
        // Statue eines Wächters (Dreizack)
        c.set(20, 0, -6, "dark_prismarine");
        c.set(20, 1, -6, "prismarine_wall");
        c.set(20, 2, -6, "prismarine_bricks");
        c.set(20, 3, -6, "sea_lantern");
        for (int y = 0; y <= 4; y++) c.set(21, y, -6, y == 4 ? "lightning_rod[facing=up]" : "end_rod[facing=up]");
        // Kelp-Becken an der Kuppelwand
        for (int x = 23; x <= 24; x++)
            for (int z = 12; z <= 13; z++) {
                c.set(x, -1, z, "water");
                c.set(x, -2, z, "sand");
                c.set(x, 0, z, "prismarine_wall");
            }
        // Mittelplateau mit Konduit
        c.set(1, -1, 0, "dark_prismarine");
        c.set(2, 0, 2, "prismarine_brick_slab[type=bottom]");
        c.set(0, 0, 0, "dark_prismarine");
    }

    private void sea(Canvas c, long seed) {
        // Wasser außerhalb der Kuppel bis zur Oberfläche
        for (int x = -40; x <= 40; x++)
            for (int z = -40; z <= 40; z++) {
                double h = Math.sqrt(x * x + z * z);
                if (h > 39.5) continue;
                int floor = c.top(x, z, -8, SEA_TOP + 20);
                if (floor >= SEA_TOP) continue;
                for (int y = Math.max(floor + 1, -6); y <= SEA_TOP; y++) {
                    double d = Math.sqrt(x * x + z * z + y * y);
                    if (y >= -1 && d < R + 0.6) continue;
                    if (c.isEmpty(x, y, z)) c.set(x, y, z, "water");
                }
            }
        // Riff: Korallen, Seegras, Kelp, Seegurken
        for (int x = -40; x <= 40; x++)
            for (int z = -40; z <= 40; z++) {
                double h = Math.sqrt(x * x + z * z);
                if (h < R + 1.5 || h > 39.5) continue;
                String surf = c.get(x, SEA_TOP, z);
                if (surf == null || !surf.startsWith("water")) continue;
                int t = c.top(x, z, -8, SEA_TOP);
                while (t > -8 && c.get(x, t, z) != null && c.get(x, t, z).startsWith("water")) t--;
                if (t == Integer.MIN_VALUE || t >= SEA_TOP - 3) continue;
                double r = Noise.rand(x, 7, z, seed);
                String col = CORALS[(int) (Noise.n2(x, z, 5, seed + 9) * 5) % 5];
                if (r < 0.10) {
                    c.set(x, t + 1, z, col + "_coral_block");
                    if (Noise.rand(x, 8, z, 1) < 0.5) c.set(x, t + 2, z, col + "_coral_fan[waterlogged=true]");
                } else if (r < 0.2) c.set(x, t + 1, z, col + "_coral[waterlogged=true]");
                else if (r < 0.24) {
                    int len = 4 + (int) (Noise.rand(x, 9, z, 2) * 14);
                    for (int k = 1; k < len; k++) c.set(x, t + k, z, "kelp_plant");
                    c.set(x, t + len, z, "kelp[age=20]");
                } else if (r < 0.4) c.set(x, t + 1, z, "seagrass");
                else if (r < 0.43) {
                    c.set(x, t + 1, z, "tall_seagrass[half=lower]");
                    c.set(x, t + 2, z, "tall_seagrass[half=upper]");
                } else if (r < 0.45) c.set(x, t + 1, z, "sea_pickle[pickles=4,waterlogged=true]");
                if (Noise.rand(x, 3, z, 11) < 0.02 && h > 30) c.mark("sea", x, t + 3 + (int) (Noise.rand(x, 4, z, 1) * 14), z);
            }
        // Ruinen am Meeresgrund
        int[][] ruins = {{29, 11}, {-12, 29}, {-30, -6}, {6, -30}};
        for (int[] r : ruins) {
            int t = c.top(r[0], r[1], -8, SEA_TOP);
            while (t > -8 && c.get(r[0], t, r[1]) != null && c.get(r[0], t, r[1]).startsWith("water")) t--;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                    int hh = 1 + (int) (Noise.rand(r[0] + dx, 0, r[1] + dz, 5) * 4);
                    for (int y = 1; y <= hh; y++) c.set(r[0] + dx, t + y, r[1] + dz, Pal.of("stone_bricks", 2, "mossy_stone_bricks", 3, "cracked_stone_bricks", 1, "prismarine_bricks", 1).pick(c.rnd));
                }
            c.set(r[0], t + 1, r[1], "chest[facing=south,waterlogged=true]");
            c.set(r[0] + 1, t + 1, r[1], "magma_block");
            for (int y = t + 2; y <= SEA_TOP - 1; y++) c.set(r[0] + 1, y, r[1], "bubble_column[drag=true]");
        }
        // Blasensäulen aus Seelensand (nach oben)
        for (int q = 0; q < 6; q++) {
            double a = Math.toRadians(q * 60 + 10);
            int x = (int) Math.round(Math.cos(a) * 31), z = (int) Math.round(Math.sin(a) * 31);
            int t = c.top(x, z, -8, SEA_TOP);
            while (t > -8 && c.get(x, t, z) != null && c.get(x, t, z).startsWith("water")) t--;
            c.set(x, t, z, "soul_sand");
            for (int y = t + 1; y <= SEA_TOP - 1; y++) c.set(x, y, z, "bubble_column[drag=false]");
        }
        // Wrack eines Holzschiffs
        int sx = -25, sz = -21;
        for (int k = 0; k < 9; k++) {
            int x = sx + k, z = sz + k / 3;
            int t = c.top(x, z, -8, SEA_TOP);
            while (t > -8 && c.get(x, t, z) != null && c.get(x, t, z).startsWith("water")) t--;
            c.set(x, t + 1, z, "spruce_planks");
            c.set(x, t + 2, z, k % 3 == 0 ? "spruce_fence[waterlogged=true]" : "dark_oak_planks");
            c.set(x, t + 1, z + 1, "spruce_slab[type=bottom,waterlogged=true]");
            if (k == 4) for (int y = t + 3; y <= t + 9; y++) c.set(x, y, z, "spruce_log[axis=y]");
        }
    }
}
