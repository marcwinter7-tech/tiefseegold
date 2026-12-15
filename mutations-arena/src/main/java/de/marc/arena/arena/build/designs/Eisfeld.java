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
    @Override public int playRadius() { return 26; }
    @Override public int spawnRadius() { return 23; }
    @Override public long time() { return 5000; }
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
        Kit.terrain(c, 0, 40, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 27.5) return -1;
            double n = Noise.f2(Math.cos(a) * 30 + 7, Math.sin(a) * 30 + 7, 8, seed);
            double peak = Noise.n2(a * 7, 0, 1, seed + 3);
            double rise = Math.min(1, (d - 27.5) / 4.0);
            double fall = Math.max(0, Math.min(1, (39.5 - d) / 4.5));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (4 + n * 14 + (peak > 0.55 ? (peak - 0.55) * 40 : 0)));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 27.5) return depth == 0 ? ICE.pick(c.rnd) : depth == 1 ? "packed_ice" : "stone";
            if (depth == 0) return top > 14 ? "snow_block" : Noise.rand(x, y, z, 5) < 0.7 ? "snow_block" : "grass_block";
            if (depth < 2 && Noise.rand(x, y, z, 6) < 0.5) return "snow_block";
            double v = Noise.n3(x, y, z, 4, 21);
            return v > 0.72 ? "packed_ice" : v < 0.2 ? "calcite" : SNOWROCK.pick(c.rnd);
        });
        cracks(c);
        c.rot4(() -> features(c));
        center(c);
        shore(c);
        backdrop(c, seed);
        Kit.underside(c, 40, -4, 38, Pal.of("stone", 5, "andesite", 2, "packed_ice", 2, "tuff", 1, "calcite", 1, "diorite", 1), seed + 8);
        // Eiszapfen unter der Insel
        Kit.danglers(c, -40, -40, 40, 40, -45, -4, 0.07, "drip");
    }

    private void cracks(Canvas c) {
        // Ring-Riss mit vier Übergängen, radiale Risse auf den Diagonalen – offenes Wasser
        for (int x = -27; x <= 27; x++)
            for (int z = -27; z <= 27; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                double wob = Noise.n2(x, z, 3, 41) * 1.2;
                boolean ring = Math.abs(d - 14 - wob) < 0.75 && !nearAxis(deg, 9);
                boolean radial = d > 6 && d < 21 && diag(deg, Math.toDegrees(0.9 / d));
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
        spike(c, 10, 10, 7, 1.8);
        spike(c, 12, 7, 3, 0.9);
        spike(c, 19, 15, 5, 1.3);
        // Schneewehen (Deckung, 1–2 hoch mit Schneeschichten)
        int[][] drifts = {{19, -5}, {7, -18}};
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
        for (int[] f : new int[][]{{13, -10, 3, 2}, {4, 20, 2, 3}}) {
            for (int dx = -f[2]; dx <= f[2]; dx++)
                for (int dz = -f[3]; dz <= f[3]; dz++) {
                    boolean edge = Math.abs(dx) == f[2] || Math.abs(dz) == f[3];
                    if (edge && (dx + dz & 1) == 0) continue;
                    c.set(f[0] + dx, 0, f[1] + dz, edge ? "packed_ice" : Pal.of("packed_ice", 3, "blue_ice", 1).pick(c.rnd));
                    if (!edge && c.rnd.nextInt(3) == 0) c.set(f[0] + dx, 1, f[1] + dz, "snow[layers=1]");
                }
        }
        // verschneiter Felsen mit Fichte
        Kit.boulder(c, 22, 0, -13, 1.8, SNOWROCK, 5);
        c.set(22, 2, -13, "snow[layers=2]");
        c.set(21, 1, -13, "snow[layers=3]");
        // eingefrorenes Boot (Wrack) aus Fichtenholz
        for (int x = 15; x <= 18; x++) {
            c.set(x, 0, 2, x == 15 || x == 18 ? "spruce_slab[type=bottom]" : "spruce_planks");
            c.set(x, 0, 4, x == 15 || x == 18 ? "spruce_slab[type=bottom]" : "spruce_planks");
        }
        c.set(16, 0, 3, "spruce_trapdoor[facing=north,half=bottom,open=false]");
        c.set(17, 0, 3, "barrel[facing=up]");
        c.set(17, 1, 3, "snow[layers=1]");
        c.set(16, 1, 2, "spruce_fence");
        c.set(16, 2, 2, "lantern[hanging=false]");
        // Schnee-Flecken
        for (int i = 0; i < 10; i++) {
            int x = 5 + c.rnd.nextInt(20), z = -2 + c.rnd.nextInt(20);
            if (x * x + z * z > 25 * 25 || !c.isEmpty(x, 0, z) || Blocks.name(c.get(x, -1, z)).equals("water")) continue;
            c.set(x, -1, z, "snow_block");
            c.set(x, 0, z, "snow[layers=1]");
        }
    }

    private void center(Canvas c) {
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 5.3) continue;
                boolean star = Math.abs(x) == Math.abs(z) || x == 0 || z == 0;
                c.set(x, -1, z, d < 1.2 ? "sea_lantern" : star ? "blue_ice" : d > 4.4 ? "snow_block" : "packed_ice");
            }
        c.rot4(() -> {
            c.set(5, 0, 5, "polished_diorite");
            c.set(5, 1, 5, "spruce_fence");
            c.set(5, 2, 5, "lantern[hanging=false]");
            c.set(4, 0, 5, "snow[layers=2]");
        });
    }

    private void shore(Canvas c) {
        // Ufer: verschneite Steine, Schilf aus Zuckerrohr-Ersatz (Farn), Fichten
        for (int i = 0; i < 40; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2;
            int x = (int) Math.round(Math.cos(a) * 28.5), z = (int) Math.round(Math.sin(a) * 28.5);
            int t = c.top(x, z, -3, 20);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) Kit.boulder(c, x, t, z, 1.3, SNOWROCK, i);
            else c.setIfEmpty(x, t + 1, z, "snow[layers=" + (1 + c.rnd.nextInt(3)) + "]");
        }
    }

    private void backdrop(Canvas c, long seed) {
        // Fichtenwald auf den Hängen
        for (int i = 0; i < 60; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 30 + c.rnd.nextDouble() * 8;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE || t > 16) continue;
            Kit.spruce(c, x, t + 1, z, 6 + c.rnd.nextInt(5), "spruce_leaves", c.rnd, true);
        }
        // gefrorener Wasserfall
        for (double a : new double[]{Math.toRadians(-60), Math.toRadians(150)}) {
            int x = (int) Math.round(Math.cos(a) * 32), z = (int) Math.round(Math.sin(a) * 32);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            for (int w = -1; w <= 1; w++)
                for (int y = t; y >= -1; y--) {
                    double r = 32 - (t - y) * 0.15 - 1;
                    int qx = (int) Math.round(Math.cos(a) * r - Math.sin(a) * w), qz = (int) Math.round(Math.sin(a) * r + Math.cos(a) * w);
                    c.set(qx, y, qz, Noise.rand(qx, y, qz, 4) < 0.5 ? "blue_ice" : "packed_ice");
                    if (y % 3 == 0 && Noise.rand(qx, y, qz, 5) < 0.3)
                        c.setIfEmpty((int) Math.round(Math.cos(a) * (r - 1)), y - 1, (int) Math.round(Math.sin(a) * (r - 1)),
                                "pointed_dripstone[vertical_direction=down,thickness=tip]");
                }
        }
        // Schneeschichten auf allen Felsen
        for (int x = -40; x <= 40; x++)
            for (int z = -40; z <= 40; z++) {
                if (x * x + z * z < 28 * 28) continue;
                int t = c.top(x, z, -3, 45);
                if (t == Integer.MIN_VALUE) continue;
                String n = Blocks.name(c.get(x, t, z));
                if (n.equals("snow_block") || n.equals("stone") || n.equals("andesite") || n.equals("grass_block") || n.equals("calcite"))
                    c.setIfEmpty(x, t + 1, z, "snow[layers=" + (1 + (int) (Noise.rand(x, 0, z, 9) * 3)) + "]");
            }
    }
}
