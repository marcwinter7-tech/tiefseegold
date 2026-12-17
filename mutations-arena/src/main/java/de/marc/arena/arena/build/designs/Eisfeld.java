package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Blocks;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

/** Eisfeld: zugefrorener Bergsee mit Eisschollen, Rissen, Eisspitzen und verschneiten Felsen. */
public final class Eisfeld extends ArenaDesign {

    @Override public String id() { return "eisfeld"; }
    @Override public String displayName() { return "Eisfeld"; }
    @Override public String description() { return "Ein zugefrorener Bergsee – rutschiges Eis, offene Risse und fallende Eiszapfen."; }
    @Override public String icon() { return "PACKED_ICE"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 6000; }
    @Override public String weather() { return "downfall"; }
    @Override public String biome() { return "snowy_taiga"; }
    @Override public int[] skyColors() { return new int[]{0x8FB3D9, 0xEEF4FA}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 8; }

    private static final Pal ICE = Pal.of("packed_ice", 7, "ice", 3, "blue_ice", 1);
    private static final Pal SNOWROCK = Pal.of("stone", 4, "andesite", 2, "cobblestone", 1, "tuff", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1;
            double n = Noise.f2(Math.cos(a) * 30 + 7, Math.sin(a) * 30 + 7, 8, seed);
            double peak = Noise.n2(a * 7, 0, 1, seed + 3);
            double rise = Math.min(1, (d - 36) / 5.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (4 + n * 17 + (peak > 0.55 ? (peak - 0.55) * 48 : 0)));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 36) return depth == 0 ? ICE.pick(c.rnd) : depth == 1 ? "packed_ice" : "stone";
            if (depth == 0) return top > 16 ? "snow_block" : Noise.rand(x, y, z, 5) < 0.7 ? "snow_block" : "grass_block";
            if (depth < 2 && Noise.rand(x, y, z, 6) < 0.5) return "snow_block";
            double v = Noise.n3(x, y, z, 4, 21);
            return v > 0.72 ? "packed_ice" : v < 0.2 ? "calcite" : SNOWROCK.pick(c.rnd);
        });
        cracks(c);
        c.rot4(() -> features(c));
        center(c);
        shore(c);
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 48, Pal.of("stone", 5, "andesite", 2, "packed_ice", 2, "tuff", 1, "calcite", 1, "diorite", 1), seed + 8);
        // Eiszapfen unter der Insel
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.07, "drip");
    }

    private void cracks(Canvas c) {
        // Ring-Riss mit vier Übergängen, radiale Risse auf den Diagonalen – offenes Wasser
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                double wob = Noise.n2(x, z, 3, 41) * 1.4;
                boolean ring = Math.abs(d - 18 - wob) < 0.75 && !nearAxis(deg, 8);
                boolean radial = d > 8 && d < 27 && diag(deg, Math.toDegrees(0.9 / d));
                if (ring || radial) water(c, x, z);
            }
    }

    private static boolean nearAxis(double deg, double half) {
        for (int q = -4; q <= 4; q++) if (Math.abs(deg - q * 90) <= half) return true;
        return false;
    }

    private static boolean diag(double deg, double half) {
        for (int q = -4; q <= 4; q++) if (Math.abs(deg - (45 + q * 90)) <= half) return true;
        return false;
    }

    private void water(Canvas c, int x, int z) {
        c.set(x, -1, z, "water");
        c.set(x, -2, z, "water");
        c.set(x, -3, z, Noise.rand(x, 0, z, 3) < 0.5 ? "gravel" : "packed_ice");
        c.clear(x, 0, z);
    }

    private void spike(Canvas c, int x, int z, int h, double r0) {
        for (int y = 0; y < h; y++) {
            double r = r0 * (1 - (double) y / h);
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++)
                    if (dx * dx + dz * dz <= r * r + 0.3) c.set(x + dx, y, z + dz, y > h * 0.6 && dx == 0 && dz == 0 ? "blue_ice" : "packed_ice");
        }
        c.set(x, h, z, "pointed_dripstone[vertical_direction=up,thickness=tip]");
    }

    private void features(Canvas c) {
        // große Eisspitze auf der Diagonale (Deckung) und kleine daneben
        spike(c, 13, 13, 9, 2.2);
        spike(c, 16, 9, 4, 1.0);
        spike(c, 9, 16, 3, 0.8);
        spike(c, 25, 19, 6, 1.5);
        spike(c, 27, 16, 3, 0.9);
        // Schneewehen (Deckung, 1–2 hoch mit Schneeschichten)
        int[][] drifts = {{25, -6}, {9, -23}, {21, -15}};
        for (int[] d : drifts) {
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int h = (Math.abs(dx) <= 1 && dz == 0) ? 2 : 1;
                    for (int y = 0; y < h; y++) c.set(d[0] + dx, y, d[1] + dz, "snow_block");
                    c.set(d[0] + dx, h, d[1] + dz, "snow[layers=" + (Math.abs(dx) == 2 ? 2 : 4) + "]");
                }
            c.set(d[0] + 3, 0, d[1], "snow[layers=3]");
            c.set(d[0] - 3, 0, d[1], "snow[layers=2]");
        }
        // angehobene Eisschollen (verkantet, 1 hoch) – Höhenunterschiede für Sprünge
        for (int[] f : new int[][]{{17, -13, 3, 2}, {5, 26, 2, 3}, {12, 22, 2, 2}}) {
            for (int dx = -f[2]; dx <= f[2]; dx++)
                for (int dz = -f[3]; dz <= f[3]; dz++) {
                    boolean edge = Math.abs(dx) == f[2] || Math.abs(dz) == f[3];
                    if (edge && (dx + dz & 1) == 0) continue;
                    c.set(f[0] + dx, 0, f[1] + dz, edge ? "packed_ice" : Pal.of("packed_ice", 3, "blue_ice", 1).pick(c.rnd));
                    if (!edge && c.rnd.nextInt(3) == 0) c.set(f[0] + dx, 1, f[1] + dz, "snow[layers=1]");
                }
        }
        // verschneiter Felsen mit Fichte
        Kit.boulder(c, 29, 0, -17, 2.2, SNOWROCK, 5);
        c.set(29, 2, -17, "snow[layers=2]");
        c.set(28, 1, -17, "snow[layers=3]");
        // Schneeterrasse am Ufer (eine Stufe höher) mit Eisfischer-Hütte
        for (int x = 27; x <= 33; x++)
            for (int z = 3; z <= 10; z++) {
                if (x * x + z * z > 35.5 * 35.5) continue;
                c.set(x, 0, z, x == 27 || z == 3 || z == 10 ? "snow_block" : Pal.of("snow_block", 3, "packed_ice", 1).pick(c.rnd));
            }
        for (int z = 4; z <= 9; z++) c.set(26, 0, z, "snow[layers=4]");
        for (int x = 30; x <= 32; x++)
            for (int z = 6; z <= 8; z++)
                for (int y = 1; y <= 2; y++)
                    if (x == 30 || x == 32 || z == 6 || z == 8) c.set(x, y, z, y == 2 && (x + z & 1) == 0 ? "spruce_planks" : "stripped_spruce_log[axis=y]");
        c.clear(30, 1, 7);
        c.clear(30, 2, 7);
        c.fill(29, 3, 5, 33, 3, 9, "spruce_slab[type=bottom]");
        c.fill(30, 4, 6, 32, 4, 8, "snow[layers=2]");
        c.set(31, 1, 7, "campfire[lit=true]");
        c.set(29, 1, 9, "barrel[facing=up]");
        c.set(29, 2, 9, "snow[layers=1]");
        // Schneemann
        c.set(28, 1, 4, "snow_block");
        c.set(28, 2, 4, "carved_pumpkin[facing=west]");
        // eingefrorenes Boot (Wrack) aus Fichtenholz
        for (int x = 20; x <= 23; x++) {
            c.set(x, 0, 2, x == 20 || x == 23 ? "spruce_slab[type=bottom]" : "spruce_planks");
            c.set(x, 0, 4, x == 20 || x == 23 ? "spruce_slab[type=bottom]" : "spruce_planks");
        }
        c.set(21, 0, 3, "spruce_trapdoor[facing=north,half=bottom,open=false]");
        c.set(22, 0, 3, "barrel[facing=up]");
        c.set(22, 1, 3, "snow[layers=1]");
        c.set(21, 1, 2, "spruce_fence");
        c.set(21, 2, 2, "lantern[hanging=false]");
        // Schnee-Flecken
        for (int i = 0; i < 16; i++) {
            int x = 6 + c.rnd.nextInt(26), z = -2 + c.rnd.nextInt(26);
            if (x * x + z * z > 33 * 33 || !c.isEmpty(x, 0, z) || Blocks.name(c.get(x, -1, z)).equals("water")) continue;
            c.set(x, -1, z, "snow_block");
            c.set(x, 0, z, "snow[layers=1]");
        }
    }

    private void center(Canvas c) {
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 7.2) continue;
                boolean star = Math.abs(x) == Math.abs(z) || x == 0 || z == 0;
                c.set(x, -1, z, d < 1.2 ? "sea_lantern" : star ? "blue_ice" : d > 6.3 ? "snow_block" : "packed_ice");
            }
        c.rot4(() -> {
            c.set(6, 0, 6, "polished_diorite");
            c.set(6, 1, 6, "spruce_fence");
            c.set(6, 2, 6, "lantern[hanging=false]");
            c.set(5, 0, 6, "snow[layers=2]");
            c.set(6, 0, 5, "snow[layers=1]");
        });
    }

    private void shore(Canvas c) {
        // Ufer: verschneite Steine, Schilf aus Zuckerrohr-Ersatz (Farn), Fichten
        for (int i = 0; i < 60; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2;
            int x = (int) Math.round(Math.cos(a) * 37), z = (int) Math.round(Math.sin(a) * 37);
            int t = c.top(x, z, -3, 20);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) Kit.boulder(c, x, t, z, 1.3, SNOWROCK, i);
            else c.setIfEmpty(x, t + 1, z, "snow[layers=" + (1 + c.rnd.nextInt(3)) + "]");
        }
    }

    private void backdrop(Canvas c, long seed) {
        // Fichtenwald auf den Hängen
        for (int i = 0; i < 110; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 39 + c.rnd.nextDouble() * 11;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 52);
            if (t == Integer.MIN_VALUE || t > 20) continue;
            Kit.spruce(c, x, t + 1, z, 6 + c.rnd.nextInt(5), "spruce_leaves", c.rnd, true);
        }
        // gefrorener Wasserfall
        for (double a : new double[]{Math.toRadians(-60), Math.toRadians(150)}) {
            int x = (int) Math.round(Math.cos(a) * 41), z = (int) Math.round(Math.sin(a) * 41);
            int t = c.top(x, z, -3, 52);
            if (t == Integer.MIN_VALUE) continue;
            for (int w = -1; w <= 1; w++)
                for (int y = t; y >= -1; y--) {
                    double r = 41 - (t - y) * 0.15 - 1;
                    int qx = (int) Math.round(Math.cos(a) * r - Math.sin(a) * w), qz = (int) Math.round(Math.sin(a) * r + Math.cos(a) * w);
                    c.set(qx, y, qz, Noise.rand(qx, y, qz, 4) < 0.5 ? "blue_ice" : "packed_ice");
                    if (y % 3 == 0 && Noise.rand(qx, y, qz, 5) < 0.3)
                        c.setIfEmpty((int) Math.round(Math.cos(a) * (r - 1)), y - 1, (int) Math.round(Math.sin(a) * (r - 1)),
                                "pointed_dripstone[vertical_direction=down,thickness=tip]");
                }
        }
        // Schneeschichten auf allen Felsen
        for (int x = -52; x <= 52; x++)
            for (int z = -52; z <= 52; z++) {
                if (x * x + z * z < 36 * 36) continue;
                int t = c.top(x, z, -3, 56);
                if (t == Integer.MIN_VALUE) continue;
                String n = Blocks.name(c.get(x, t, z));
                if (n.equals("snow_block") || n.equals("stone") || n.equals("andesite") || n.equals("grass_block") || n.equals("calcite"))
                    c.setIfEmpty(x, t + 1, z, "snow[layers=" + (1 + (int) (Noise.rand(x, 0, z, 9) * 3)) + "]");
            }
    }
}
