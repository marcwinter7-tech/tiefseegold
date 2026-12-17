package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Riesengarten: Die Spieler sind geschrumpft. Riesige Grashalme, Blumen mit begehbaren Blüten, ein
 * Gartenschlauch als Tunnel, ein umgekippter Blumentopf als Höhle, Kieselsteine, Marienkäfer und Schnecke,
 * in der Mitte ein Riesenpilz. Am Rand ein riesiger Holzzaun, dahinter Gießkanne und Gartenhaus.
 */
public final class Riesengarten extends ArenaDesign {

    @Override public String id() { return "riesengarten"; }
    @Override public String displayName() { return "Riesengarten"; }
    @Override public String description() { return "Ihr seid geschrumpft! Kämpft zwischen Riesenblumen – Achtung, der Rasenmäher!"; }
    @Override public String icon() { return "DANDELION"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 6000; }
    @Override public String biome() { return "meadow"; }
    @Override public int[] skyColors() { return new int[]{0x6DB4F2, 0xE6F6FF}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 14; }

    private static final Pal SOIL = Pal.of("grass_block", 8, "moss_block", 1, "coarse_dirt", 1, "rooted_dirt", 1);
    private static final Pal BLADE = Pal.of("green_concrete", 3, "lime_terracotta", 2, "green_terracotta", 1, "moss_block", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 36) return -1 + (Noise.n2(x, z, 7, seed + 2) > 0.8 && d > 10 && d < 33 ? 1 : 0);
            return -1;
        }, 3, (x, y, z, depth, top) -> depth == 0 ? SOIL.pick(c.rnd) : depth < 3 ? "dirt" : "stone");
        mushroom(c);
        c.rot4(() -> flowers(c));
        hose(c);
        flowerPot(c);
        c.rot4(() -> pebbles(c));
        ladybug(c, 10, -19);
        snail(c, -16, -9);
        c.rot4(() -> grassBlades(c, seed));
        fence(c);
        backdrop(c);
        Kit.underside(c, 52, -4, 46, Pal.of("dirt", 6, "stone", 3, "rooted_dirt", 2, "coarse_dirt", 1), seed + 6);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.2, "roots");
    }

    // ------------------------------------------------------------------ Mitte

    /** Riesenpilz: roter Hut mit weißen Punkten, man steht darunter (Goldhaufen) oder klettert über Lamellen-Stufen hinauf. */
    private void mushroom(Canvas c) {
        int capY = 7;
        for (int y = 0; y < capY; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    if (Math.abs(x) + Math.abs(z) == 2 && y < capY - 1) c.set(x, y, z, "mushroom_stem");
        for (int dx = -7; dx <= 7; dx++)
            for (int dz = -7; dz <= 7; dz++)
                for (int dy = 0; dy <= 3; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 3.5);
                    if (d > 7.2 || d < 5.8) continue;
                    boolean dot = Noise.rand(dx, dy, dz, 41) < 0.14;
                    c.set(dx, capY + dy, dz, dot ? "white_concrete" : "red_mushroom_block");
                }
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++)
                if (dx * dx + dz * dz <= 36) c.setIfEmpty(dx, capY, dz, "mushroom_stem");
        // Unterseite mit Leuchtpilzen
        c.rot4(() -> c.set(3, capY - 1, 2, "shroomlight"));
        // Pilzringe am Boden
        c.rot4(() -> {
            c.set(5, 0, 0, "red_mushroom");
            c.set(4, 0, 3, "brown_mushroom");
            c.set(9, 0, 1, "moss_carpet");
        });
    }

    // ------------------------------------------------------------------ Blumen

    private void flowers(Canvas c) {
        flower(c, 13, 9, 4, "yellow_wool", "orange_concrete", 3.2, true);
        flower(c, 22, 17, 9, "red_wool", "black_concrete", 3.6, false);
        flower(c, 8, 25, 6, "white_wool", "yellow_concrete", 3.0, true);
        flower(c, 27, -2, 12, "light_blue_wool", "yellow_concrete", 2.6, false);
    }

    /** Riesenblume: grüner Stiel mit Blättern; bei steps=true führen Blätter als Stufen zur begehbaren Blüte. */
    private void flower(Canvas c, int x, int z, int h, String petal, String core, double r, boolean steps) {
        for (int y = 0; y < h; y++) {
            c.set(x, y, z, "lime_concrete");
            if (y > 1 && y % 3 == 1) {
                int s = (y / 3) % 2 == 0 ? 1 : -1;
                c.set(x + s, y, z, "green_concrete");
                c.set(x + 2 * s, y + 1, z, "lime_terracotta");
                c.set(x + 3 * s, y + 1, z, "green_terracotta");
            }
        }
        int ir = (int) Math.ceil(r);
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double ang = Math.atan2(dz, dx);
                double petalR = r * (0.75 + 0.25 * Math.abs(Math.cos(ang * 3)));
                if (d > petalR) continue;
                c.set(x + dx, h, z + dz, d < 1.3 ? core : petal);
                if (d > petalR - 1 && d > 2) c.set(x + dx, h + 1, z + dz, petal);
            }
        if (steps) {
            // Blatt-Stufen spiralförmig hinauf (je 1 Block höher)
            for (int k = 0; k < h; k++) {
                double a = k * 1.1;
                int sx = x + (int) Math.round(Math.cos(a) * 2.2), sz = z + (int) Math.round(Math.sin(a) * 2.2);
                c.set(sx, k, sz, k % 2 == 0 ? "green_concrete" : "lime_terracotta");
                c.clear(sx, k + 1, sz);
                c.clear(sx, k + 2, sz);
            }
        }
    }

    // ------------------------------------------------------------------ Schlauch, Topf, Kiesel, Tiere

    /** Gartenschlauch: hohle Röhre (innen 3 hoch begehbar) in einer Schlangenlinie durch zwei Viertel. */
    private void hose(Canvas c) {
        double r = 2.4;
        java.util.Set<Long> inside = new java.util.HashSet<>();
        for (double t = 0; t <= 1; t += 0.004) {
            double x = -30 + t * 44, z = 14 + Math.sin(t * Math.PI * 2) * 7;
            for (int dx = -3; dx <= 3; dx++)
                for (int dy = -3; dy <= 3; dy++)
                    for (int dz = -3; dz <= 3; dz++) {
                        int px = (int) Math.round(x) + dx, py = 1 + dy, pz = (int) Math.round(z) + dz;
                        double dd = Math.sqrt(dy * dy + (pz - z) * (pz - z));
                        if (Math.abs(px - x) > 0.6) continue;
                        if (dd < r - 0.9 && py >= 0) inside.add(Canvas.key(px, py, pz));
                        else if (dd <= r + 0.3 && py >= -1) c.set(px, py, pz, Math.abs(pz - z) < 0.6 && dy > 1 ? "lime_concrete" : "green_concrete");
                    }
        }
        for (long k : inside) c.clear(Canvas.kx(k), Canvas.ky(k), Canvas.kz(k));
    }

    /** Umgekippter Terrakotta-Blumentopf als Höhle, Erde quillt heraus. */
    private void flowerPot(Canvas c) {
        int cx = 18, cz = -20;
        for (int x = cx - 5; x <= cx + 5; x++)
            for (int y = -1; y <= 9; y++)
                for (int z = cz - 5; z <= cz + 5; z++) {
                    double rr = 3.5 + (x - (cx - 5)) * 0.15;            // leicht konisch
                    double d = Math.sqrt((y - 3.5) * (y - 3.5) + (z - cz) * (z - cz));
                    if (d > rr + 0.5) continue;
                    if (d > rr - 0.7 || x == cx + 5) {
                        if (y < 0) continue;
                        c.set(x, y, z, x == cx + 5 && d < rr - 0.7 ? "terracotta" : d > rr - 0.2 && (x == cx - 5 || x == cx - 4) ? "orange_terracotta" : "terracotta");
                    } else if (y >= 0) c.clear(x, y, z);
                }
        // Erde quillt aus der Öffnung (zur Mitte, -x)
        for (int x = cx - 9; x <= cx - 4; x++)
            for (int z = cz - 3; z <= cz + 3; z++) {
                int h = (int) Math.round(Math.max(0, 1.6 - Math.abs(z - cz) * 0.4 - (cx - 4 - x) * 0.25));
                for (int y = 0; y < h; y++) c.set(x, y, z, "rooted_dirt");
            }
        c.set(cx + 2, 0, cz, "dead_bush");
        c.set(cx + 3, 0, cz + 1, "brown_mushroom");
    }

    private void pebbles(Canvas c) {
        Kit.boulder(c, 25, 0, 8, 2.4, Pal.of("smooth_stone", 2, "diorite", 2, "polished_diorite", 1), 3);
        Kit.boulder(c, 16, 0, -4, 1.8, Pal.of("andesite", 2, "polished_andesite", 1, "stone", 1), 4);
        Kit.boulder(c, 30, 0, -13, 1.6, Pal.of("granite", 2, "polished_granite", 1), 5);
    }

    private void ladybug(Canvas c, int x, int z) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int dy = 0; dy <= 2; dy++) {
                    double e = dx * dx / 9.0 + dz * dz / 5.0 + dy * dy / 5.0;
                    if (e > 1) continue;
                    boolean spot = (Math.abs(dx) == 1 && Math.abs(dz) == 1 && dy == 2) || (dx == 2 && dz == 0 && dy == 1) || (dx == -2 && dy == 2);
                    c.set(x + dx, dy, z + dz, dz == 0 && dy == 2 ? "black_concrete" : spot ? "black_concrete" : "red_concrete");
                }
        c.fill(x + 3, 0, z - 1, x + 4, 1, z + 1, Pal.of("black_concrete"));
        c.set(x + 4, 1, z - 1, "white_concrete");
        c.set(x + 4, 1, z + 1, "white_concrete");
        c.set(x + 5, 2, z - 1, "black_stained_glass_pane");
        c.set(x + 5, 2, z + 1, "black_stained_glass_pane");
    }

    private void snail(Canvas c, int x, int z) {
        // Körper
        for (int dx = -4; dx <= 3; dx++) c.set(x + dx, 0, z, "white_terracotta");
        for (int dx = -4; dx <= 3; dx++) c.set(x + dx, 0, z + 1, "white_terracotta");
        c.set(x + 3, 1, z, "white_terracotta");
        c.set(x + 3, 2, z, "end_rod[facing=up]");
        c.set(x + 3, 2, z + 1, "end_rod[facing=up]");
        // Spiralhaus
        for (int dy = 0; dy <= 5; dy++)
            for (int dx = -3; dx <= 2; dx++) {
                double d = Math.sqrt((dx + 0.5) * (dx + 0.5) + (dy - 2.8) * (dy - 2.8));
                if (d > 3.1) continue;
                double ang = Math.atan2(dy - 2.8, dx + 0.5);
                boolean stripe = Math.abs(((d - ang * 0.6) % 1.6 + 1.6) % 1.6 - 0.8) < 0.3;
                for (int dz = 0; dz <= 1; dz++) c.set(x + dx, 1 + dy, z + dz, stripe ? "brown_terracotta" : "orange_terracotta");
            }
    }

    /** Riesige Grashalme als Deckung, in Büscheln. */
    private void grassBlades(Canvas c, long seed) {
        int[][] tufts = {{20, 8}, {11, -14}, {27, 19}, {7, 29}};
        for (int[] t : tufts)
            for (int i = 0; i < 6; i++) {
                int x = t[0] + (int) Math.round(Math.cos(i * 1.3) * 1.8), z = t[1] + (int) Math.round(Math.sin(i * 1.3) * 1.8);
                int h = 5 + (int) (Noise.rand(x, 0, z, seed) * 8);
                int lx = 0, lz = 0;
                for (int y = 0; y < h; y++) {
                    if (y > h * 0.6 && y % 2 == 0) { lx += i % 2 == 0 ? 1 : 0; lz += i % 3 == 0 ? 1 : 0; }
                    c.set(x + lx, y, z + lz, BLADE.pick(c.rnd));
                }
            }
    }

    // ------------------------------------------------------------------ Rand

    private void fence(Canvas c) {
        // Riesenzaun: Latten 3 breit, 22 hoch, mit Querbrett
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64;
            for (double w = -1; w <= 1; w += 0.5) {
                int x = (int) Math.round(Math.cos(a) * 40 - Math.sin(a) * w), z = (int) Math.round(Math.sin(a) * 40 + Math.cos(a) * w);
                int h = 20 + (i % 2) * 2;
                for (int y = -1; y <= h; y++) c.set(x, y, z, y == h ? "oak_slab[type=bottom]" : "oak_planks");
                c.set(x, 6, z, "stripped_oak_log[axis=y]");
                c.set(x, 15, z, "stripped_oak_log[axis=y]");
            }
        }
    }

    private void backdrop(Canvas c) {
        // Gießkanne (riesig) hinter dem Zaun bei -x, Wasserstrahl aus dem Ausguss
        int cx = -46, cz = 0;
        for (int x = cx - 5; x <= cx + 5; x++)
            for (int z = cz - 5; z <= cz + 5; z++)
                for (int y = 0; y <= 12; y++) {
                    double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                    if (Math.abs(d - 5) < 0.8) c.set(x, y, z, y % 6 == 5 ? "light_gray_concrete" : "cyan_terracotta");
                }
        for (int k = 0; k <= 10; k++) c.set(cx + 5 + k, 3 + k, cz, "cyan_terracotta");
        for (int y = 0; y <= 13; y++) c.setIfEmpty(cx + 16, y, cz, y == 13 ? "water" : "water[level=8]");
        // Gartenhaus (riesig) in der Ferne
        int hx = 20, hz = 50;
        for (int x = hx - 10; x <= hx + 10; x++)
            for (int z = hz - 4; z <= hz + 4; z++)
                for (int y = 0; y <= 20; y++) {
                    boolean wall = Math.abs(x - hx) == 10 || Math.abs(z - hz) == 4;
                    if (!wall) continue;
                    c.set(x, y, z, y > 16 ? "dark_oak_planks" : (x + y) % 7 == 0 ? "stripped_spruce_log[axis=y]" : "spruce_planks");
                }
    }
}
