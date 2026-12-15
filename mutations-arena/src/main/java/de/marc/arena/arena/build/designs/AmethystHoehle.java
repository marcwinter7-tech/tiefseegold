package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

/** Amethyst-Höhle: riesige Geode unter der Erde, Kristallsäulen, Tropfsteine und ein leuchtender Teich. */
public final class AmethystHoehle extends ArenaDesign {

    @Override public String id() { return "amethyst_hoehle"; }
    @Override public String displayName() { return "Amethyst-Höhle"; }
    @Override public String description() { return "Eine leuchtende Geode tief im Fels – Kristalle singen, Tropfsteine fallen."; }
    @Override public String icon() { return "AMETHYST_CLUSTER"; }
    @Override public int playRadius() { return 25; }
    @Override public int spawnRadius() { return 22; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "lush_caves"; }
    @Override public int[] skyColors() { return new int[]{0x140B24, 0x3A2357}; }
    @Override public int minY() { return -2; }
    @Override public int maxY() { return 10; }
    @Override public String renderHints() { return "roof"; }

    private static final Pal FLOOR = Pal.of("calcite", 3, "smooth_basalt", 2, "tuff", 3, "deepslate", 2, "cobbled_deepslate", 1,
            "amethyst_block", 1, "polished_deepslate", 1);

    /** Natürliche Bodenflecken statt Schachbrett: Bereiche nach Rauschen, Ränder leicht gemischt. */
    private static String floorAt(int x, int z, long seed) {
        double n = Noise.f2(x, z, 6, seed + 1) + (Noise.rand(x, 0, z, seed) - 0.5) * 0.08;
        double g = Noise.n2(x, z, 3, seed + 2);
        if (n < 0.36) return g < 0.5 ? "deepslate" : "cobbled_deepslate";
        if (n < 0.47) return "tuff";
        if (n < 0.56) return g < 0.6 ? "smooth_basalt" : "polished_deepslate";
        if (n < 0.66) return "calcite";
        return g < 0.7 ? "amethyst_block" : "calcite";
    }

    /** Höhe der Höhlendecke über dem Boden je Abstand zur Mitte. */
    static double ceiling(double d) { return 4 + 14 * Math.sqrt(Math.max(0, 1 - (d / 30.0) * (d / 30.0))); }

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Boden + Geodenschale (Glattbasalt außen, Calcit, Amethyst innen)
        for (int x = -33; x <= 33; x++)
            for (int z = -33; z <= 33; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 33) continue;
                int floorY = -1 + (d > 26 ? (int) Math.round((d - 26) * 0.8) : 0);
                if (d <= 29.5) {
                    c.set(x, floorY, z, d < 26.5 ? floorAt(x, z, seed) : "tuff");
                    c.set(x, floorY - 1, z, "deepslate");
                    c.set(x, floorY - 2, z, "smooth_basalt");
                }
                double ce = ceiling(Math.min(d, 29.9)) + Noise.n2(x, z, 4, seed) * 2;
                int top = (int) Math.round(ce);
                if (d > 29.5) { top = floorY + 2; }
                // Schale: drei Schichten über der Decke
                for (int k = 0; k < 3; k++) {
                    String s = k == 0 ? (Noise.rand(x, top, z, 6) < 0.15 ? "budding_amethyst" : "amethyst_block") : k == 1 ? "calcite" : "smooth_basalt";
                    c.set(x, top + 1 + k, z, s);
                }
                // Wände: Säulen vom Boden bis zur Decke am Rand
                if (d > 27.5) for (int y = floorY; y <= top + 1; y++) c.set(x, y, z, d > 29 ? "smooth_basalt" : d > 28.3 ? "calcite" : "amethyst_block");
            }
        // Felsmantel außen (Kulisse, damit es nicht in der Leere hängt)
        Kit.underside(c, 34, -4, 26, Pal.of("deepslate", 4, "tuff", 3, "stone", 2, "smooth_basalt", 1, "calcite", 1), seed + 5);
        for (int x = -34; x <= 34; x++)
            for (int z = -34; z <= 34; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 34) continue;
                int t = c.top(x, z, -3, 40);
                if (t == Integer.MIN_VALUE) continue;
                double n = Noise.f2(x, z, 6, seed + 9);
                int add = (int) Math.round(1 + n * 4);
                for (int y = t + 1; y <= t + add; y++) c.set(x, y, z, Noise.rand(x, y, z, 1) < 0.6 ? "stone" : "tuff");
                c.set(x, t + add + 1, z, Noise.rand(x, 0, z, 2) < 0.7 ? "grass_block" : "moss_block");
            }
        crystals(c);
        pool(c);
        c.rot4(() -> stalagmites(c));
        // Tropfsteine an der Decke, Leuchtflechten, Licht
        for (int x = -28; x <= 28; x++)
            for (int z = -28; z <= 28; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 27) continue;
                int top = c.top(x, z, -1, 30);
                // Unterseite der Decke finden
                int under = Integer.MIN_VALUE;
                for (int y = 3; y <= 24; y++) if (!c.isEmpty(x, y, z) && c.isEmpty(x, y - 1, z)) { under = y; break; }
                if (under == Integer.MIN_VALUE) continue;
                double r = Noise.rand(x, 5, z, seed);
                if (r < 0.06 && under > 7) {
                    int len = 1 + (int) (Noise.rand(x, 6, z, 1) * 3);
                    for (int i = 1; i <= len; i++)
                        c.set(x, under - i, z, "pointed_dripstone[vertical_direction=down,thickness=" + (i == len ? "tip" : i == len - 1 ? "frustum" : "middle") + "]");
                } else if (r < 0.14) c.set(x, under - 1, z, "amethyst_cluster[facing=down]");
                else if (r < 0.2) c.set(x, under - 1, z, "glow_lichen[up=true]");
                if ((Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0) && under > 6) c.set(x, under - 3, z, "light[level=13]");
            }
        Kit.scatter(c, -27, -27, 27, 27, -2, 0, n -> n.equals("calcite") || n.equals("tuff") || n.equals("amethyst_block"), 0.06,
                Pal.of("small_amethyst_bud[facing=up]", 2, "medium_amethyst_bud[facing=up]", 2, "glow_lichen[down=true]", 1));
    }

    private void crystal(Canvas c, int x, int z, int h, int lean) {
        for (int y = 0; y < h; y++) {
            int ox = (y * lean) / 4;
            c.set(x + ox, y, z, y == h - 1 ? "budding_amethyst" : "amethyst_block");
            if (y < h / 2) { c.set(x + ox + 1, y, z, "amethyst_block"); c.set(x + ox, y, z + 1, "amethyst_block"); }
            c.mark("crystal", x + ox, y, z);
        }
        c.set(x + (h * lean) / 4, h, z, "amethyst_cluster[facing=up]");
        c.set(x - 1, 0, z, "large_amethyst_bud[facing=up]");
        c.set(x + 2, 0, z + 1, "amethyst_cluster[facing=up]");
    }

    private void crystals(Canvas c) {
        c.rot4(() -> {
            crystal(c, 10, 10, 6, 1);
            crystal(c, 18, -6, 4, 0);
            crystal(c, 6, -16, 3, -1);
        });
        // Kristall-Altar in der Mitte (flach)
        c.disc(0, -1, 0, 3.3, Pal.of("amethyst_block", 3, "calcite", 1));
        c.set(0, -1, 0, "crying_obsidian");
        c.rot4(() -> c.set(3, 0, 0, "amethyst_cluster[facing=up]"));
    }

    private void pool(Canvas c) {
        // leuchtender Teich auf der Diagonale (Deckung/Umweg), flach – nicht tödlich
        c.rot2(() -> {
            for (int x = -16; x <= -9; x++)
                for (int z = 9; z <= 16; z++) {
                    double d = Math.sqrt((x + 12.5) * (x + 12.5) + (z - 12.5) * (z - 12.5));
                    if (d > 3.6) continue;
                    c.set(x, -1, z, "water");
                    c.set(x, -2, z, d < 1.5 ? "sea_lantern" : "clay");
                    if (Noise.rand(x, 0, z, 4) < 0.2) c.set(x, -1, z, "sea_pickle[pickles=2,waterlogged=true]");
                }
            c.set(-12, 0, 12, "lily_pad");
        });
    }

    private void stalagmites(Canvas c) {
        int[][] s = {{15, 3, 3}, {4, 20, 2}, {21, 13, 3}};
        for (int[] p : s) {
            c.set(p[0], 0, p[1], "dripstone_block");
            for (int i = 1; i <= p[2]; i++)
                c.set(p[0], i, p[1], "pointed_dripstone[vertical_direction=up,thickness=" + (i == p[2] ? "tip" : i == p[2] - 1 ? "frustum" : "middle") + "]");
            c.set(p[0] + 1, 0, p[1], "pointed_dripstone[vertical_direction=up,thickness=tip]");
        }
    }
}
