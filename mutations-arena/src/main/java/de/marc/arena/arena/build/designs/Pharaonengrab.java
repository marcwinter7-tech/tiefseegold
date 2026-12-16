package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Pharaonengrab: Wüstenschlucht bei Sonnenuntergang. In der Mitte eine besteigbare Stufenpyramide mit Altar,
 * rundherum umgestürzte Obelisken, halb versunkene Säulengänge, Sarkophage, zwei Katzen-Wächter und eine Oase.
 */
public final class Pharaonengrab extends ArenaDesign {

    @Override public String id() { return "pharaonengrab"; }
    @Override public String displayName() { return "Pharaonengrab"; }
    @Override public String description() { return "Eine Pyramide in der Wüstenschlucht – Sandstürme toben, die Sarkophage erwachen."; }
    @Override public String icon() { return "CHISELED_SANDSTONE"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 12300; }
    @Override public String biome() { return "desert"; }
    @Override public int[] skyColors() { return new int[]{0x3A2A5C, 0xF2A04E}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    private static final Pal SAND = Pal.of("sand", 10, "sandstone", 1, "suspicious_sand", 1);
    private static final Pal STONE = Pal.of("smooth_sandstone", 4, "cut_sandstone", 3, "sandstone", 3);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) {
                double dune = Noise.f2(x * 0.7, z * 0.7, 9, seed + 3);
                return -1 + (d > 13 && dune > 0.68 ? 1 : 0);
            }
            double n = Noise.f2(Math.cos(a) * 30 + 2, Math.sin(a) * 30 + 2, 7, seed);
            double rise = Math.min(1, (d - 36) / 3.5);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 5.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.5) * (8 + n * 18));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 36) return depth == 0 ? SAND.pick(c.rnd) : depth < 3 ? "sand" : "sandstone";
            if (depth == 0 && top < 6) return "sand";
            int band = Math.floorMod(y + (int) (Noise.n2(x, z, 8, 5) * 2), 9);
            return switch (band) {
                case 0, 1 -> "red_sandstone";
                case 2 -> "orange_terracotta";
                case 3, 4 -> "sandstone";
                case 5 -> "terracotta";
                case 6 -> "smooth_sandstone";
                case 7 -> "yellow_terracotta";
                default -> "cut_red_sandstone";
            };
        });
        pyramid(c);
        c.rot4(() -> obelisks(c));
        c.rot4(() -> colonnade(c));
        c.rot4(() -> sarcophagus(c));
        c.rot2(() -> catGuardian(c));
        oasis(c);
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 46, Pal.of("sandstone", 6, "smooth_sandstone", 2, "red_sandstone", 2, "terracotta", 1), seed + 9);
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("sand"), 0.03, Pal.of("dead_bush", 4, "short_dry_grass", 3, "tall_dry_grass", 1));
    }

    // ------------------------------------------------------------------ Pyramide

    private void pyramid(Canvas c) {
        int[] half = {12, 10, 8, 6, 5, 3};
        for (int k = 0; k < half.length; k++) {
            int h = half[k];
            for (int x = -h; x <= h; x++)
                for (int z = -h; z <= h; z++) {
                    int m = Math.max(Math.abs(x), Math.abs(z));
                    String s;
                    if (m == h) s = k % 2 == 0 ? "cut_sandstone" : "smooth_sandstone";
                    else if (k == half.length - 1) s = (Math.abs(x) + Math.abs(z)) % 2 == 0 ? "smooth_sandstone" : "cut_sandstone";
                    else s = STONE.pick(c.rnd);
                    c.set(x, k, z, s);
                    if (k == 0) c.set(x, -1, z, "sandstone");
                }
            // Zierband aus Terrakotta an jeder Stufenkante (außer an den Treppen)
            if (k < half.length - 1) for (int t = -h + 1; t < h; t++) {
                if (Math.abs(t) <= 2) continue;
                if ((t & 1) == 0) for (int[] e : new int[][]{{h, t}, {-h, t}, {t, h}, {t, -h}})
                    c.set(e[0], k, e[1], k % 2 == 0 ? "blue_terracotta" : "orange_terracotta");
            }
        }
        // Treppen auf allen vier Seiten (3 breit)
        c.rot4(() -> {
            for (int k = 0; k < half.length; k++) {
                int x = half[k] + 1;
                for (int z = -1; z <= 1; z++) c.set(x, k, z, stairs("sandstone_stairs", "west", false));
            }
            // Wächterfiguren neben der Treppe unten
            for (int z : new int[]{-3, 3}) {
                c.set(11, 0, z, "chiseled_sandstone");
                c.set(11, 1, z, "chiseled_red_sandstone");
                c.set(11, 2, z, "campfire[lit=true]");
            }
        });
        // Altar oben: Ring aus Stufen, Gold und Lapis
        int top = half.length;
        c.rot4(() -> {
            c.set(2, top, 2, "chiseled_sandstone");
            c.set(2, top + 1, 2, "lantern[hanging=false]");
            c.set(3, top, 0, "gold_block");
            c.set(3, top + 1, 0, "candle[candles=3,lit=true]");
        });
        c.set(0, top - 1, 0, "blue_glazed_terracotta");
        c.set(1, top - 1, 0, "gold_block");
        c.set(-1, top - 1, 0, "gold_block");
        c.set(0, top - 1, 1, "lapis_block");
        c.set(0, top - 1, -1, "lapis_block");
    }

    // ------------------------------------------------------------------ Umgebung

    /** Ein stehender und ein umgestürzter Obelisk je Viertel. */
    private void obelisks(Canvas c) {
        // stehend, mit Goldspitze
        int ox = 16, oz = 16;
        for (int y = 0; y <= 8; y++) c.set(ox, y, oz, y == 0 ? "cut_sandstone" : y % 3 == 0 ? "chiseled_sandstone" : "smooth_sandstone");
        c.set(ox, 9, oz, "gold_block");
        c.set(ox, 10, oz, "lightning_rod[facing=up]");
        for (int i = 0; i < 4; i++) c.set(ox + Kit.DIR[i][0], 0, oz + Kit.DIR[i][1], stairs("smooth_sandstone_stairs", Kit.opposite(Kit.FACES[i]), false));
        // umgestürzt, quer liegend als Deckung
        for (int x = 18; x <= 24; x++) c.set(x, 0, 6, x == 24 ? "gold_block" : x % 3 == 0 ? "chiseled_sandstone" : "smooth_sandstone");
        c.set(19, 0, 7, "smooth_sandstone_slab[type=bottom]");
        c.set(22, 0, 5, "sand");
        c.set(21, 1, 6, "sand");
    }

    /** Halb versunkener Säulengang mit blauem Muster. */
    private void colonnade(Canvas c) {
        int x = 24;
        for (int z = -14; z <= -4; z += 2) {
            int h = 2 + (Math.floorMod(z, 3)) + (z == -8 ? -1 : 0);
            for (int y = 0; y < h; y++) c.set(x, y, z, y == h - 1 ? "chiseled_sandstone" : y == 1 ? "cut_sandstone" : "smooth_sandstone");
            if (h >= 3) c.set(x, h, z, "smooth_sandstone_slab[type=bottom]");
        }
        for (int z = -14; z <= -10; z++) c.set(x, 3, z, z % 2 == 0 ? "cut_sandstone" : "blue_terracotta");
        c.set(x - 1, 0, -12, "sand");
        c.set(x + 1, 0, -6, "sand");
        c.set(x - 1, 0, -7, "decorated_pot[facing=west]");
    }

    /** Sarkophag mit Goldrand (Marker für den Fluch). */
    private void sarcophagus(Canvas c) {
        int x = 9, z = -20;
        c.set(x, 0, z, "chiseled_sandstone");
        c.set(x, 0, z + 1, "smooth_sandstone");
        c.set(x, 0, z + 2, "chiseled_sandstone");
        c.set(x, 1, z, "smooth_sandstone_slab[type=bottom]");
        c.set(x, 1, z + 1, "cut_sandstone_slab[type=bottom]");
        c.set(x, 1, z + 2, "skeleton_skull[rotation=8]");
        c.set(x - 1, 0, z + 1, "candle[candles=2,lit=true]");
        c.set(x + 1, 0, z + 1, "gold_block");
        c.mark("sarkophag", x, 1, z + 1);
    }

    /** Großer Katzen-Wächter (sitzend) am Rand bei +x. */
    private void catGuardian(Canvas c) {
        int cx = 30, cz = 12;
        // Sockel
        c.fill(cx - 2, 0, cz - 2, cx + 2, 0, cz + 2, Pal.of("cut_sandstone"));
        // Körper (sitzend): breiter Rumpf, Vorderbeine
        c.fill(cx - 1, 1, cz - 1, cx + 1, 4, cz + 1, Pal.of("sandstone", 3, "smooth_sandstone", 2));
        c.fill(cx - 2, 1, cz - 1, cx - 2, 2, cz + 1, Pal.of("smooth_sandstone"));
        c.set(cx - 2, 1, cz - 1, stairs("sandstone_stairs", "east", false));
        c.set(cx - 2, 1, cz + 1, stairs("sandstone_stairs", "east", false));
        // Hals mit Goldkragen, Kopf, Ohren, Lapis-Augen
        for (int z = cz - 1; z <= cz + 1; z++) c.set(cx - 1, 5, z, "gold_block");
        c.fill(cx - 2, 6, cz - 1, cx, 8, cz + 1, Pal.of("smooth_sandstone"));
        c.set(cx - 3, 7, cz, "sandstone");
        c.set(cx - 3, 6, cz, stairs("sandstone_stairs", "east", true));
        c.set(cx - 2, 7, cz - 1, "lapis_block");
        c.set(cx - 2, 7, cz + 1, "lapis_block");
        c.set(cx - 1, 9, cz - 1, stairs("smooth_sandstone_stairs", "east", false));
        c.set(cx - 1, 9, cz + 1, stairs("smooth_sandstone_stairs", "east", false));
        // Schwanz
        c.set(cx + 2, 1, cz + 1, "sandstone_wall");
        c.set(cx + 2, 2, cz + 2, "sandstone_wall");
    }

    private void oasis(Canvas c) {
        int cx = -22, cz = -20;
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx * 0.6 + dz * dz) + Noise.n2(cx + dx, cz + dz, 2, 4) * 0.8;
                int x = cx + dx, z = cz + dz;
                if (d > 4.6) continue;
                if (d > 3.6) { c.set(x, -1, z, "grass_block"); if (Noise.rand(x, 0, z, 3) < 0.4) c.set(x, 0, z, "short_grass"); continue; }
                c.set(x, -1, z, "water");
                c.set(x, -2, z, d < 2 ? "water" : "sand");
                c.set(x, -3, z, "sand");
                if (Noise.rand(x, 1, z, 3) < 0.12) c.set(x, 0, z, "lily_pad");
            }
        palm(c, cx + 5, cz - 3, 7, 1);
        palm(c, cx - 5, cz + 3, 6, -1);
        palm(c, cx + 2, cz + 5, 5, 1);
        for (int k = 0; k < 3; k++) { c.set(cx - 4, k, cz - 3, k == 0 ? "sugar_cane" : "sugar_cane"); }
        c.set(cx - 4, -1, cz - 3, "sand");
    }

    /** Palme: gebogener Dschungelstamm mit Wedeln. */
    private void palm(Canvas c, int x, int z, int h, int lean) {
        int px = x, py = 0;
        for (int y = 0; y < h; y++) {
            if (y > h / 2 && y % 2 == 0) px += lean;
            c.set(px, y, z, "jungle_log[axis=y]");
            py = y;
        }
        int ty = py + 1;
        c.set(px, ty, z, "jungle_leaves[persistent=true]");
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            for (int k = 1; k <= 3; k++) c.set(px + d[0] * k, ty - (k == 3 ? 1 : 0), z + d[1] * k, "jungle_leaves[persistent=true]");
        }
        c.set(px + 1, ty - 1, z, "cocoa[age=2,facing=west]");
    }

    private void backdrop(Canvas c, long seed) {
        // Felsnadeln und kleine Pyramiden-Ruinen auf den Schluchtrand
        for (int i = 0; i < 40; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 39 + c.rnd.nextDouble() * 11;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 50);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 4 == 0) for (int y = 1; y <= 2 + c.rnd.nextInt(3); y++) c.set(x, t + y, z, "cactus");
            else if (i % 4 == 1) c.set(x, t + 1, z, "dead_bush");
            else if (i % 4 == 2) { for (int y = 1; y <= 4; y++) c.set(x, t + y, z, y == 4 ? "chiseled_red_sandstone" : "red_sandstone"); }
            else c.set(x, t + 1, z, "cut_sandstone_slab[type=bottom]");
        }
        // große Pyramide in der Ferne
        int px = -44, pz = 14, t = c.top(px, pz, -3, 50);
        if (t != Integer.MIN_VALUE)
            for (int k = 0; k < 9; k++) {
                int h = 8 - k;
                for (int x = -h; x <= h; x++) for (int z = -h; z <= h; z++) c.set(px + x, t + 1 + k, pz + z, k % 3 == 2 ? "cut_sandstone" : "sandstone");
            }
        if (t != Integer.MIN_VALUE) c.set(px, t + 10, pz, "gold_block");
    }
}
