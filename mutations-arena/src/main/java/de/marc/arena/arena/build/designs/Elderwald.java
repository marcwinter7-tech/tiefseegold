package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

/**
 * Elderwald: mystischer, überwucherter Urwald. In der Mitte ein riesiger, hohler Elderbaum mit vier Torbögen,
 * begehbaren Wurzelrücken und einer leuchtenden Krone. Rundherum hohe 2x2-Bäume als Deckung, Steinkreis,
 * Ruinen, Teich und Glühwürmchen.
 */
public final class Elderwald extends ArenaDesign {

    @Override public String id() { return "elderwald"; }
    @Override public String displayName() { return "Elderwald"; }
    @Override public String description() { return "Ein uralter, überwucherter Wald – hohe Stämme verstecken dich, der Elderbaum wacht."; }
    @Override public String icon() { return "MOSS_BLOCK"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 13600; }
    @Override public String biome() { return "dark_forest"; }
    @Override public int[] skyColors() { return new int[]{0x0F1A33, 0x3D6B5C}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 14; }

    /** Elderbaum: Innenhalle bis IN, Stammwand bis OUT. */
    static final double IN = 5.2, OUT = 8.6;
    static final int TRUNK_H = 22;

    private static final Pal GROUND = Pal.of("moss_block", 6, "grass_block", 3, "podzol", 2, "rooted_dirt", 1, "coarse_dirt", 1);
    private static final Pal BARK = Pal.of("dark_oak_wood[axis=y]", 6, "oak_wood[axis=y]", 2, "moss_block", 1, "mangrove_wood[axis=y]", 1);
    private static final Pal CANOPY = Pal.of("oak_leaves[persistent=true]", 5, "azalea_leaves[persistent=true]", 3,
            "flowering_azalea_leaves[persistent=true]", 2, "dark_oak_leaves[persistent=true]", 3);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1 + (Noise.n2(x, z, 5, seed + 2) > 0.78 && d > 18 && d < 33 ? 1 : 0);
            double n = Noise.f2(Math.cos(a) * 30 + 3, Math.sin(a) * 30 + 3, 8, seed);
            double rise = Math.min(1, (d - 36) / 5.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (3 + n * 12));
        }, 3, (x, y, z, depth, top) -> {
            if (depth == 0) return GROUND.pick(c.rnd);
            if (depth < 3) return "dirt";
            double v = Noise.n3(x, y, z, 4, 31);
            return v > 0.78 ? "mossy_cobblestone" : v < 0.2 ? "tuff" : "stone";
        });
        paths(c);
        elder(c, seed);
        c.rot4(() -> grove(c));
        c.rot2(() -> stoneCircle(c));
        c.rot2(() -> ruins(c));
        pond(c);
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 46, Pal.of("stone", 4, "dirt", 3, "rooted_dirt", 2, "moss_block", 1, "tuff", 1, "mossy_cobblestone", 1), seed + 8);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.2, "roots");
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.08, "vines");
        Kit.scatter(c, -36, -36, 36, 36, -2, 3, n -> n.equals("moss_block") || n.equals("grass_block") || n.equals("podzol"), 0.45,
                Pal.of("fern", 6, "tall:large_fern", 3, "short_grass", 5, "moss_carpet", 4, "firefly_bush", 2, "brown_mushroom", 1,
                        "red_mushroom", 1, "lily_of_the_valley", 1, "azalea", 1, "flowering_azalea", 1, "bush", 2));
    }

    // ------------------------------------------------------------------ Wege

    private void paths(Canvas c) {
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 35 || d < OUT) continue;
                double wob = Noise.n2(x, z, 5, 3) * 2 - 1;
                boolean axis = Math.abs(x + (Math.abs(z) > Math.abs(x) ? wob : 0)) <= 1.2 || Math.abs(z + (Math.abs(x) > Math.abs(z) ? wob : 0)) <= 1.2;
                if (axis) c.set(x, -1, z, Pal.of("dirt_path", 4, "coarse_dirt", 2, "moss_block", 1, "mossy_cobblestone", 1).pick(c.rnd));
            }
    }

    // ------------------------------------------------------------------ Elderbaum

    private void elder(Canvas c, long seed) {
        // Stamm: Wand zwischen IN und OUT, über der Halle (y >= 7) massiv, nach oben verjüngt
        int ir = (int) Math.ceil(OUT) + 1;
        for (int x = -ir; x <= ir; x++)
            for (int z = -ir; z <= ir; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                for (int y = -1; y <= TRUNK_H; y++) {
                    double out = OUT - Math.max(0, y - 10) * 0.12 + Noise.n2(Math.atan2(z, x) * 3, y * 0.3, 1, seed) * 0.8;
                    if (d > out) continue;
                    boolean hall = d < IN && y >= 0 && y <= 6;
                    boolean door = d >= IN - 0.5 && y >= 0 && y <= 4 && nearAxis(deg, Math.toDegrees(2.6 / Math.max(1, d)));
                    if (y == -1) { c.set(x, y, z, d < IN ? "moss_block" : BARK.pick(c.rnd)); continue; }
                    if (hall || door) continue;
                    c.set(x, y, z, BARK.pick(c.rnd));
                }
            }
        // Halle: leuchtender Boden, Wurzeln, Laternen
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d >= IN) continue;
                if (Math.abs(d - 3.2) < 0.5) c.set(x, -1, z, "verdant_froglight");
                else if (d < 1.4) c.set(x, -1, z, "moss_block");
            }
        c.rot4(() -> {
            Kit.hangLantern(c, 3, 6, 2, 2, true);
            c.set(4, 0, -2, "glow_lichen[down=true]");
            c.set(2, 6, -3, "spore_blossom");
            // Torbogen-Rahmen aus Wurzelholz und Ranken
            for (int y = 0; y <= 5; y++) {
                c.setIfEmpty((int) OUT, y, -3, "mangrove_roots");
                c.setIfEmpty((int) OUT, y, 3, "mangrove_roots");
            }
            c.set((int) OUT + 1, 5, 0, "vine[west=true]");
            c.set((int) OUT + 1, 4, 0, "vine[west=true]");
        });
        // Wurzeln: begehbare Rücken (1–2 Blöcke hoch) zwischen den Toren
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(22.5 + k * 45 + (k % 2 == 0 ? 6 : -6));
            for (double r = OUT - 1; r <= 17 + (k % 3) * 1.5; r += 0.4) {
                double aa = a + Math.sin(r * 0.35 + k) * 0.06;
                int x = (int) Math.round(Math.cos(aa) * r), z = (int) Math.round(Math.sin(aa) * r);
                int h = r < 11 ? 2 : r < 14.5 ? 1 : 0;
                for (int y = -1; y <= h; y++) c.set(x, y, z, y == h && h >= 0 && Noise.rand(x, y, z, 5) < 0.3 ? "moss_block" : "dark_oak_wood[axis=y]");
                c.setIfEmpty(x, h + 1, z, Noise.rand(x, 9, z, 5) < 0.35 ? "moss_carpet" : "air");
                // seitlich etwas breiter
                int px = (int) Math.round(Math.cos(aa) * r - Math.sin(aa)), pz = (int) Math.round(Math.sin(aa) * r + Math.cos(aa));
                if (r < 13) for (int y = -1; y < h; y++) c.set(px, y, pz, "dark_oak_wood[axis=y]");
            }
        }
        // Äste und Krone
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(k * 60 + 15);
            for (double r = 3; r <= 14; r += 0.4) {
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r), y = TRUNK_H - 4 + (int) Math.round(r * 0.45);
                c.set(x, y, z, "dark_oak_wood[axis=y]");
                if (r < 9) c.set(x, y + 1, z, "dark_oak_wood[axis=y]");
            }
        }
        for (int x = -19; x <= 19; x++)
            for (int z = -19; z <= 19; z++)
                for (int y = TRUNK_H - 2; y <= TRUNK_H + 9; y++) {
                    double dy = (y - (TRUNK_H + 3)) / 6.0, d = Math.sqrt(x * x + z * z) / 18.0;
                    double e = d * d + dy * dy;
                    double n = Noise.n3(x, y, z, 4, seed + 4);
                    if (e > 1 + (n - 0.5) * 0.5 || e < 0.45 || n < 0.28) continue;
                    c.setIfEmpty(x, y, z, Noise.rand(x, y, z, 11) < 0.02 ? "shroomlight" : CANOPY.pick(c.rnd));
                }
        // Leuchtbeeren und Ranken hängen aus der Krone
        for (int x = -18; x <= 18; x++)
            for (int z = -18; z <= 18; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < OUT + 1 || d > 17) continue;
                double r = Noise.rand(x, 0, z, seed + 12);
                if (r > 0.1) continue;
                int under = Integer.MIN_VALUE;
                for (int y = TRUNK_H - 3; y <= TRUNK_H + 8; y++) if (!c.isEmpty(x, y, z)) { under = y; break; }
                if (under == Integer.MIN_VALUE) continue;
                int len = 3 + (int) (Noise.rand(x, 1, z, seed) * 9);
                boolean berries = r < 0.05;
                for (int k = 1; k <= len; k++) {
                    if (!c.isEmpty(x, under - k, z)) break;
                    String s = berries ? (k == len ? "cave_vines[berries=true]" : "cave_vines_plant[berries=" + (k % 3 == 0) + "]") : "vine[north=true]";
                    c.set(x, under - k, z, s);
                }
                if (r < 0.015) c.setIfEmpty(x, under - 1, z, "spore_blossom");
            }
    }

    private static boolean nearAxis(double deg, double half) {
        for (int q = -4; q <= 4; q++) if (Math.abs(deg - q * 90) <= half) return true;
        return false;
    }

    // ------------------------------------------------------------------ Hohe Bäume

    private void grove(Canvas c) {
        bigTree(c, 15, 7, 18, "spruce");
        bigTree(c, 24, 15, 21, "dark_oak");
        bigTree(c, 9, 21, 17, "spruce");
        bigTree(c, 27, -5, 16, "dark_oak");
        bigTree(c, 19, -16, 19, "spruce");
        // umgestürzter Stamm als Deckung (leicht erhöht)
        for (int x = 12; x <= 18; x++) c.set(x, 0, -6, x == 12 ? "mossy_cobblestone" : "spruce_log[axis=x]");
        c.set(14, 1, -6, "moss_carpet");
        c.set(16, 1, -6, "brown_mushroom");
        c.set(17, 1, -6, "moss_carpet");
        c.set(15, 0, -7, "fern");
    }

    /** 2x2-Baum mit hohem, kahlem Stamm (Versteck) und Krone weit oben. */
    private void bigTree(Canvas c, int x, int z, int h, String kind) {
        String log = kind + "_log[axis=y]";
        String leaf = kind + "_leaves[persistent=true]";
        for (int dx = 0; dx <= 1; dx++)
            for (int dz = 0; dz <= 1; dz++) {
                c.set(x + dx, -1, z + dz, "podzol");
                for (int y = 0; y < h; y++) c.set(x + dx, y, z + dz, Noise.rand(x + dx, y, z + dz, 6) < 0.12 ? "moss_block" : log);
            }
        // Wurzelfüße
        int[][] feet = {{-1, 0}, {2, 1}, {0, 2}, {1, -1}};
        for (int[] f : feet) { c.set(x + f[0], 0, z + f[1], log); c.setIfEmpty(x + f[0], 1, z + f[1], "moss_carpet"); }
        // Ranken am Stamm
        for (int y = 2; y < h - 4; y += 2) if (Noise.rand(x, y, z, 7) < 0.5) c.setIfEmpty(x - 1, y, z, "vine[east=true]");
        // Krone
        if (kind.equals("spruce")) {
            for (int y = h - 7; y <= h + 2; y++) {
                double r = Math.max(0.8, (h + 2 - y) * 0.55);
                if ((y - h) % 2 != 0) r *= 0.7;
                int ir = (int) Math.ceil(r);
                for (int dx = -ir; dx <= ir + 1; dx++)
                    for (int dz = -ir; dz <= ir + 1; dz++) {
                        double d = Math.sqrt((dx - 0.5) * (dx - 0.5) + (dz - 0.5) * (dz - 0.5));
                        if (d <= r) c.setIfEmpty(x + dx, y, z + dz, leaf);
                    }
            }
        } else {
            for (int y = h - 3; y <= h + 2; y++) {
                double r = y <= h ? 4.5 : y == h + 1 ? 3.5 : 2.2;
                int ir = (int) Math.ceil(r);
                for (int dx = -ir; dx <= ir + 1; dx++)
                    for (int dz = -ir; dz <= ir + 1; dz++) {
                        double d = Math.sqrt((dx - 0.5) * (dx - 0.5) + (dz - 0.5) * (dz - 0.5));
                        if (d <= r && Noise.rand(x + dx, y, z + dz, 8) > 0.08) c.setIfEmpty(x + dx, y, z + dz, leaf);
                    }
            }
            for (int[] d : Kit.DIR) for (int k = 1; k <= 3; k++) c.set(x + d[0] * k + (d[0] > 0 ? 1 : 0), h - 3 + k / 2, z + d[1] * k + (d[1] > 0 ? 1 : 0), "dark_oak_log[axis=" + (d[0] != 0 ? "x" : "z") + "]");
        }
    }

    // ------------------------------------------------------------------ Steinkreis, Ruinen, Teich

    /** Moosiger Steinkreis auf einem kleinen Hügel (eine Stufe höher) im Quadranten (-x,+z). */
    private void stoneCircle(Canvas c) {
        int cx = -21, cz = 9;
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 5.3) continue;
                c.set(cx + dx, 0, cz + dz, d > 4.4 ? "moss_block" : d < 1.2 ? "chiseled_stone_bricks" : Pal.of("moss_block", 3, "mossy_cobblestone", 1).pick(c.rnd));
            }
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 7;
            int x = cx + (int) Math.round(Math.cos(a) * 4), z = cz + (int) Math.round(Math.sin(a) * 4);
            int h = 2 + (i % 3);
            for (int y = 1; y <= h; y++) c.set(x, y, z, y == h ? "mossy_stone_bricks" : Pal.of("mossy_cobblestone", 2, "mossy_stone_bricks", 1, "cobblestone", 1).pick(c.rnd));
            c.setIfEmpty(x, h + 1, z, "moss_carpet");
            c.setIfEmpty(x + 1, 2, z, "vine[west=true]");
        }
        c.set(cx, 1, cz, "amethyst_cluster[facing=up]");
        c.set(cx + 1, 1, cz, "candle[candles=3,lit=true]");
    }

    /** Überwucherte Bogenruine im Quadranten (-x,-z). */
    private void ruins(Canvas c) {
        int x0 = -12, z0 = -22;
        for (int y = 0; y <= 5; y++) {
            c.set(x0, y, z0, Pal.of("mossy_stone_bricks", 3, "cracked_stone_bricks", 1).pick(c.rnd));
            c.set(x0 + 5, y, z0, y > 3 ? "air" : Pal.of("mossy_stone_bricks", 3, "cracked_stone_bricks", 1).pick(c.rnd));
        }
        for (int x = x0; x <= x0 + 3; x++) c.set(x, 6, z0, x == x0 + 3 ? "mossy_stone_brick_stairs[facing=west,half=bottom]" : "mossy_stone_bricks");
        c.set(x0 + 1, 5, z0, "mossy_stone_brick_stairs[facing=east,half=top]");
        for (int y = 1; y <= 5; y++) c.setIfEmpty(x0 + 1, y, z0 + 1, y == 1 ? "air" : "vine[north=true]");
        c.set(x0 + 3, 0, z0 + 1, "mossy_cobblestone_slab[type=bottom]");
        c.set(x0 + 6, 0, z0 - 1, "mossy_cobblestone");
        c.set(x0 + 2, 0, z0 - 2, "mossy_stone_brick_wall");
        c.set(x0 + 2, 1, z0 - 2, "lantern[hanging=false]");
    }

    private void pond(Canvas c) {
        int cx = 6, cz = -26;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.sqrt(dx * dx * 0.7 + dz * dz) + Noise.n2(cx + dx, cz + dz, 2, 9) * 0.7;
                if (d > 3.2) continue;
                int x = cx + dx, z = cz + dz;
                c.set(x, -1, z, "water");
                c.set(x, -2, z, "clay");
                if (Noise.rand(x, 0, z, 9) < 0.18) c.set(x, 0, z, "lily_pad");
            }
        c.set(cx + 4, 0, cz, "firefly_bush");
        c.set(cx - 4, 0, cz + 1, "sugar_cane");
        c.set(cx - 4, 1, cz + 1, "sugar_cane");
    }

    private void backdrop(Canvas c, long seed) {
        for (int i = 0; i < 70; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 38 + c.rnd.nextDouble() * 12;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 2 == 0) Kit.spruce(c, x, t + 1, z, 14 + c.rnd.nextInt(8), "spruce_leaves", c.rnd, false);
            else Kit.bigTree(c, x, t + 1, z, 7 + c.rnd.nextInt(4), "dark_oak_log", "dark_oak_wood", "dark_oak_leaves", c.rnd, 4.0);
        }
        Kit.scatter(c, -52, -52, 52, 52, -2, 30, n -> n.equals("moss_block") || n.equals("grass_block") || n.equals("podzol"), 0.4,
                Pal.of("fern", 5, "tall:large_fern", 3, "short_grass", 3, "firefly_bush", 1));
    }
}
