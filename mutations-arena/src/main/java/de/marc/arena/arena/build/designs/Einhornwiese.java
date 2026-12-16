package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Einhornwiese: verzauberte Blumenwiese über den Wolken bei Sonnenuntergang. In der Mitte ein Kristallbrunnen
 * unter einem Säulenpavillon, zwei begehbare Regenbogenbrücken, Wolkeninseln als Plattformen, Zauberbäume
 * und eine große Einhorn-Statue mit Regenbogenmähne. Auf den Hügeln grasen Einhörner (vom Plugin, Marker "einhorn").
 */
public final class Einhornwiese extends ArenaDesign {

    @Override public String id() { return "einhornwiese"; }
    @Override public String displayName() { return "Einhornwiese"; }
    @Override public String description() { return "Eine Zauberwiese über den Wolken – Regenbögen, Sternschnuppen und Einhörner."; }
    @Override public String icon() { return "PINK_PETALS"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 12200; }
    @Override public String biome() { return "cherry_grove"; }
    @Override public int[] skyColors() { return new int[]{0x8A7FE8, 0xFFC4E1}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 14; }

    static final String[] RAINBOW = {"red_concrete", "orange_concrete", "yellow_concrete", "lime_concrete", "light_blue_concrete", "purple_concrete"};
    static final String[] MANE = {"red_wool", "orange_wool", "yellow_wool", "lime_wool", "light_blue_wool", "magenta_wool"};
    private static final Pal GRASS = Pal.of("grass_block", 9, "moss_block", 1);
    private static final Pal CLOUD = Pal.of("white_wool", 5, "white_concrete_powder", 3, "snow_block", 2);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 50, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) {
                double hill = Noise.f2(x * 0.8, z * 0.8, 10, seed + 4);
                return -1 + (d > 12 && hill > 0.62 ? 1 : 0) + (d > 16 && hill > 0.78 ? 1 : 0);
            }
            double n = Noise.f2(Math.cos(a) * 30 + 3, Math.sin(a) * 30 + 3, 8, seed);
            double rise = Math.min(1, (d - 36) / 5.0);
            double fall = Math.max(0, Math.min(1, (49.5 - d) / 5.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (3 + n * 9));
        }, 3, (x, y, z, depth, top) -> depth == 0 ? GRASS.pick(c.rnd) : depth < 3 ? "dirt" : Noise.rand(x, y, z, 2) < 0.5 ? "calcite" : "stone");
        paths(c);
        pavilion(c);
        c.rot2(() -> rainbowBridge(c));
        c.rot4(() -> cloudPlatform(c));
        c.rot4(() -> magicTrees(c));
        unicornStatue(c, -25, 0, -6);
        c.rot2(() -> crystalRing(c));
        backdrop(c, seed);
        // Wolkenmeer unter der Insel statt Fels
        Kit.underside(c, 50, -4, 30, Pal.of("calcite", 4, "stone", 3, "dirt", 2, "amethyst_block", 1), seed + 5);
        underClouds(c, seed);
        Kit.danglers(c, -50, -50, 50, 50, -40, -4, 0.06, "vines");
        Kit.scatter(c, -36, -36, 36, 36, -2, 3, n -> n.equals("grass_block") || n.equals("moss_block"), 0.55,
                Pal.of("pink_petals[facing=north,flower_amount=4]", 8, "pink_petals[facing=east,flower_amount=3]", 4, "allium", 2, "azure_bluet", 2,
                        "oxeye_daisy", 2, "cornflower", 2, "pink_tulip", 2, "white_tulip", 1, "lily_of_the_valley", 2, "tall:lilac", 2,
                        "tall:peony", 2, "short_grass", 4, "torchflower", 1, "blue_orchid", 1));
    }

    // ------------------------------------------------------------------ Wege und Mitte

    private void paths(Canvas c) {
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 34 || d < 9) continue;
                double wob = Noise.n2(x, z, 6, 2) * 1.6 - 0.8;
                if (Math.abs(z + wob) <= 1 && Math.abs(x) > 9 || Math.abs(x + wob) <= 1 && Math.abs(z) > 9)
                    c.set(x, c.top(x, z, -3, 3), z, Pal.of("calcite", 3, "smooth_quartz", 1, "white_concrete_powder", 1).pick(c.rnd));
            }
    }

    /** Kristallbrunnen unter einem Säulenpavillon (eine Stufe höher); die Mitte bleibt begehbar. */
    private void pavilion(Canvas c) {
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 8.3) continue;
                c.set(x, -1, z, "smooth_quartz");
                if (d > 7.4) c.set(x, 0, z, "smooth_quartz_slab[type=bottom]");
                else if (d > 4.6) c.set(x, 0, z, (Math.abs(x) == Math.abs(z) || x == 0 || z == 0) ? "pink_glazed_terracotta" : "smooth_quartz");
                else if (d > 3.4) { c.set(x, 0, z, "water"); c.set(x, -1, z, "sea_lantern"); }
                else c.set(x, 0, z, d < 1.4 ? "amethyst_block" : "calcite");
            }
        // Wasserbecken-Rand und Seerosen
        c.rot4(() -> {
            c.set(4, 1, 0, "lily_pad");
            c.set(0, 1, 2, "amethyst_cluster[facing=up]");
        });
        // sechs schlanke Säulen mit goldenen Kapitellen und Bögen
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * 6.5), z = (int) Math.round(Math.sin(a) * 6.5);
            for (int y = 1; y <= 6; y++) c.set(x, y, z, y == 6 ? "gold_block" : "quartz_pillar[axis=y]");
            c.set(x, 7, z, "end_rod[facing=up]");
        }
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            int x = (int) Math.round(Math.cos(a) * 6.5), z = (int) Math.round(Math.sin(a) * 6.5);
            c.setIfEmpty(x, 7, z, "smooth_quartz_slab[type=bottom]");
        }
        // schwebende Krone aus rosa Glas über der Mitte
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            c.set((int) Math.round(Math.cos(a) * 4), 10, (int) Math.round(Math.sin(a) * 4), i % 2 == 0 ? "pink_stained_glass" : "magenta_stained_glass");
        }
        c.set(0, 11, 0, "amethyst_block");
        c.set(0, 12, 0, "amethyst_cluster[facing=up]");
        c.set(0, 10, 0, "amethyst_cluster[facing=down]");
    }

    /** Begehbare Regenbogenbrücke (Bogen in x-Richtung bei z ≈ 20), sechs Farbstreifen breit, Wolken an den Enden. */
    private void rainbowBridge(Canvas c) {
        int z0 = 17;
        for (int x = -20; x <= 20; x++) {
            int h = (int) Math.round(6 * (1 - (x / 20.0) * (x / 20.0)));
            for (int s = 0; s < 6; s++) {
                c.set(x, h, z0 + s, RAINBOW[s]);
            }
        }
        for (int[] e : new int[][]{{-21, 0}, {21, 0}})
            Kit.boulder(c, e[0], 0, z0 + 2, 2.6, CLOUD, e[0] * 3L);
    }

    /** Wolkeninsel als Plattform (2 hoch) mit Stufen aus kleineren Wolken. */
    private void cloudPlatform(Canvas c) {
        int cx = 22, cz = 4;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double e = dx * dx / 16.0 + dz * dz / 9.0;
                if (e > 1) continue;
                c.set(cx + dx, 2, cz + dz, CLOUD.pick(c.rnd));
                if (e < 0.5) c.set(cx + dx, 3, cz + dz, e < 0.2 ? "white_wool" : "white_carpet");
                if (e > 0.6) c.set(cx + dx, 1, cz + dz, "white_concrete_powder");
            }
        c.set(cx - 5, 0, cz, "white_wool");
        c.set(cx - 5, 1, cz + 1, "white_carpet");
        c.set(cx, 3, cz, "white_wool");
        c.set(cx, 4, cz, "amethyst_cluster[facing=up]");
        c.set(cx + 2, 3, cz + 1, "pink_petals[facing=south,flower_amount=4]");
    }

    /** Zauberbäume: weiße Birkenstämme mit Kirsch- und Azaleenkronen, hängende Lichter. */
    private void magicTrees(Canvas c) {
        magicTree(c, 13, 15, 7);
        magicTree(c, 28, -10, 6);
        magicTree(c, 8, -24, 8);
    }

    private void magicTree(Canvas c, int x, int z, int h) {
        int y0 = c.top(x, z, -3, 4) + 1;
        if (y0 < -3) y0 = 0;
        for (int y = 0; y < h; y++) c.set(x, y0 + y, z, "birch_log[axis=y]");
        for (int[] d : Kit.DIR) c.set(x + d[0], y0 + h - 2, z + d[1], "birch_log[axis=" + (d[0] != 0 ? "x" : "z") + "]");
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                for (int dy = -1; dy <= 3; dy++) {
                    double r = dy <= 0 ? 4 : dy == 1 ? 3.3 : dy == 2 ? 2.4 : 1.4;
                    if (dx * dx + dz * dz > r * r || Noise.rand(x + dx, dy, z + dz, 7) < 0.1) continue;
                    String leaf = Noise.rand(x + dx, dy + 5, z + dz, 7) < 0.6 ? "cherry_leaves[persistent=true]" : "flowering_azalea_leaves[persistent=true]";
                    c.setIfEmpty(x + dx, y0 + h + dy, z + dz, leaf);
                }
        for (int[] d : new int[][]{{3, 0}, {-3, 1}, {0, -3}, {1, 3}}) {
            c.setIfEmpty(x + d[0], y0 + h - 2, z + d[1], "iron_chain[axis=y]");
            c.setIfEmpty(x + d[0], y0 + h - 3, z + d[1], "end_rod[facing=down]");
        }
    }

    /** Ring aus Amethyst-Kristallen auf einem kleinen Hügel. */
    private void crystalRing(Canvas c) {
        int cx = 12, cz = -14;
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            int x = cx + (int) Math.round(Math.cos(a) * 3), z = cz + (int) Math.round(Math.sin(a) * 3);
            int t = c.top(x, z, -3, 4);
            int h = 2 + i % 3;
            for (int y = 1; y <= h; y++) c.set(x, t + y, z, y == h ? "budding_amethyst" : "amethyst_block");
            c.set(x, t + h + 1, z, "amethyst_cluster[facing=up]");
        }
        c.set(cx, c.top(cx, cz, -3, 4) + 1, cz, "pink_candle[candles=4,lit=true]");
    }

    // ------------------------------------------------------------------ Einhorn-Statue

    private static final String COAT = "white_concrete", COAT2 = "white_wool", HOOF = "gold_block", HORN = "gold_block";

    /** Sich aufbäumendes Einhorn (Blick in +x-Richtung) auf einem Wolkensockel. */
    private void unicornStatue(Canvas c, int bx, int by, int bz) {
        // Wolkensockel
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -4; dz <= 4; dz++)
                for (int dy = 0; dy <= 2; dy++) {
                    double e = dx * dx / 36.0 + dz * dz / 16.0 + dy * dy / 6.0;
                    if (e <= 1 + (Noise.rand(bx + dx, dy, bz + dz, 3) - 0.5) * 0.2) c.set(bx + dx, by + dy, bz + dz, CLOUD.pick(c.rnd));
                }
        int y0 = by + 3;
        // Hinterbeine (stehend)
        for (int[] l : new int[][]{{-3, -1}, {-3, 1}}) {
            for (int y = y0; y <= y0 + 3; y++) c.set(bx + l[0], y, bz + l[1], y == y0 ? HOOF : COAT);
        }
        // Rumpf schräg (aufbäumend): Ellipsoid entlang der Diagonale
        for (double t = 0; t <= 1; t += 0.05) {
            double x = bx - 3 + t * 6, y = y0 + 4 + t * 4;
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++)
                    for (int dz = -2; dz <= 2; dz++) {
                        double e = dx * dx / 4.0 + dy * dy / 4.0 + dz * dz / 3.2;
                        if (e <= 1) c.set((int) Math.round(x) + dx, (int) Math.round(y) + dy, bz + dz, Noise.rand(dx, dy, dz, 2) < 0.3 ? COAT2 : COAT);
                    }
        }
        // Vorderbeine angewinkelt in der Luft
        for (int z : new int[]{-1, 1}) {
            c.set(bx + 4, y0 + 7, bz + z, COAT);
            c.set(bx + 5, y0 + 7, bz + z, COAT);
            c.set(bx + 6, y0 + 6, bz + z, COAT);
            c.set(bx + 6, y0 + 5, bz + z, HOOF);
        }
        // Hals und Kopf
        for (int k = 0; k <= 3; k++) c.fill(bx + 3 + k / 2, y0 + 9 + k, bz - 1, bx + 4 + k / 2, y0 + 9 + k, bz + 1, Pal.of(COAT));
        int hx = bx + 5, hy = y0 + 13;
        c.fill(hx, hy, bz - 1, hx + 2, hy + 1, bz + 1, Pal.of(COAT));
        c.fill(hx + 3, hy, bz - 1, hx + 3, hy, bz + 1, Pal.of("pink_concrete"));   // Maul
        c.set(hx + 1, hy + 1, bz - 2, "black_concrete");   // Augen
        c.set(hx + 1, hy + 1, bz + 2, "black_concrete");
        c.set(hx, hy + 2, bz - 1, COAT);                     // Ohren
        c.set(hx, hy + 2, bz + 1, COAT);
        // Horn: golden, schräg nach vorn
        for (int k = 0; k < 4; k++) c.set(hx + 1 + k / 2, hy + 2 + k, bz, k == 3 ? "end_rod[facing=up]" : k == 2 ? "yellow_concrete" : HORN);
        // Regenbogenmähne den Hals hinunter
        for (int k = 0; k < 6; k++) {
            int mx = hx - 1 - k / 3, my = hy + 1 - k;
            c.set(mx, my, bz, MANE[k]);
            c.set(mx - 1, my, bz, MANE[k]);
            c.set(mx, my, bz + (k % 2 == 0 ? 1 : -1), MANE[k]);
        }
        // Regenbogenschweif
        for (int k = 0; k < 6; k++) {
            int tx = bx - 5 - k / 2, ty = y0 + 4 - k / 2 + 2;
            c.set(tx, ty, bz, MANE[k]);
            c.set(tx, ty - 1, bz + (k % 2 == 0 ? 1 : 0), MANE[k]);
        }
        // Funkeln am Sockel
        c.set(bx + 4, by + 3, bz + 3, "amethyst_cluster[facing=up]");
        c.set(bx - 4, by + 3, bz - 3, "end_rod[facing=up]");
        c.set(bx, by + 3, bz + 4, "pink_candle[candles=3,lit=true]");
    }

    // ------------------------------------------------------------------ Kulisse

    private void backdrop(Canvas c, long seed) {
        for (int i = 0; i < 46; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 38 + c.rnd.nextDouble() * 10;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) magicTree(c, x, z, 6 + c.rnd.nextInt(4));
            else if (i % 3 == 1) Kit.bush(c, x, t + 1, z, "flowering_azalea_leaves", c.rnd);
        }
        // Einhörner grasen auf den Hügeln (Marker; das Plugin stellt sie auf)
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + 0.4;
            int x = (int) Math.round(Math.cos(a) * 41), z = (int) Math.round(Math.sin(a) * 41);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            c.mark("einhorn", x, t + 1, z);
        }
        // Wasserfall mit Glitzer
        double a = Math.toRadians(200);
        int t = c.top((int) Math.round(Math.cos(a) * 42), (int) Math.round(Math.sin(a) * 42), -3, 40);
        if (t != Integer.MIN_VALUE)
            for (int w = -1; w <= 1; w++)
                for (int y = t; y >= -1; y--) {
                    double r = 42 - (t - y) * 0.1;
                    int qx = (int) Math.round(Math.cos(a) * r - Math.sin(a) * w), qz = (int) Math.round(Math.sin(a) * r + Math.cos(a) * w);
                    if (c.isEmpty(qx, y, qz)) c.set(qx, y, qz, y == t ? "water" : "water[level=8]");
                }
        Kit.scatter(c, -50, -50, 50, 50, -2, 30, n -> n.equals("grass_block"), 0.45,
                Pal.of("pink_petals[facing=west,flower_amount=4]", 5, "allium", 2, "azure_bluet", 2, "tall:lilac", 1, "short_grass", 3));
    }

    /** Wolkenbänke rund um und unter der Insel. */
    private void underClouds(Canvas c, long seed) {
        for (int i = 0; i < 18; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, d = 20 + c.rnd.nextDouble() * 30;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            int y = -16 - c.rnd.nextInt(14);
            double rx = 4 + c.rnd.nextDouble() * 4, rz = 3 + c.rnd.nextDouble() * 3;
            for (int dx = (int) -rx; dx <= rx; dx++)
                for (int dz = (int) -rz; dz <= rz; dz++) {
                    double e = dx * dx / (rx * rx) + dz * dz / (rz * rz);
                    if (e > 1) continue;
                    int th = e < 0.3 ? 3 : e < 0.6 ? 2 : 1;
                    for (int k = 0; k < th; k++) c.setIfEmpty(x + dx, y + k, z + dz, k == th - 1 ? "white_wool" : "white_concrete_powder");
                }
        }
    }
}
