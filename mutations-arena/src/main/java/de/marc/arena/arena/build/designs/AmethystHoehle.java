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
    @Override public int playRadius() { return 33; }
    @Override public int spawnRadius() { return 29; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "lush_caves"; }
    @Override public int[] skyColors() { return new int[]{0x140B24, 0x3A2357}; }
    @Override public int minY() { return -2; }
    @Override public int maxY() { return 13; }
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
    static double ceiling(double d) { return 5 + 17 * Math.sqrt(Math.max(0, 1 - (d / 39.0) * (d / 39.0))); }

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Boden + Geodenschale (Glattbasalt außen, Calcit, Amethyst innen)
        for (int x = -43; x <= 43; x++)
            for (int z = -43; z <= 43; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 43) continue;
                int floorY = -1 + (d > 34 ? (int) Math.round((d - 34) * 0.8) : 0);
                if (d <= 38.5) {
                    c.set(x, floorY, z, d < 34.5 ? floorAt(x, z, seed) : "tuff");
                    c.set(x, floorY - 1, z, "deepslate");
                    c.set(x, floorY - 2, z, "smooth_basalt");
                }
                double ce = ceiling(Math.min(d, 38.9)) + Noise.n2(x, z, 4, seed) * 2;
                int top = (int) Math.round(ce);
                if (d > 38.5) { top = floorY + 2; }
                // Schale: drei Schichten über der Decke
                for (int k = 0; k < 3; k++) {
                    String s = k == 0 ? (Noise.rand(x, top, z, 6) < 0.15 ? "budding_amethyst" : "amethyst_block") : k == 1 ? "calcite" : "smooth_basalt";
                    c.set(x, top + 1 + k, z, s);
                }
                // Wände: Säulen vom Boden bis zur Decke am Rand
                if (d > 36) for (int y = floorY; y <= top + 1; y++) c.set(x, y, z, d > 37.6 ? "smooth_basalt" : d > 36.8 ? "calcite" : "amethyst_block");
            }
        // Felsmantel außen (Kulisse, damit es nicht in der Leere hängt)
        Kit.underside(c, 44, -4, 34, Pal.of("deepslate", 4, "tuff", 3, "stone", 2, "smooth_basalt", 1, "calcite", 1), seed + 5);
        for (int x = -44; x <= 44; x++)
            for (int z = -44; z <= 44; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 44) continue;
                int t = c.top(x, z, -3, 50);
                if (t == Integer.MIN_VALUE) continue;
                double n = Noise.f2(x, z, 6, seed + 9);
                int add = (int) Math.round(1 + n * 4);
                for (int y = t + 1; y <= t + add; y++) c.set(x, y, z, Noise.rand(x, y, z, 1) < 0.6 ? "stone" : "tuff");
                c.set(x, t + add + 1, z, Noise.rand(x, 0, z, 2) < 0.7 ? "grass_block" : "moss_block");
            }
        crystals(c);
        pool(c);
        c.rot4(() -> stalagmites(c));
        c.rot4(() -> ledge(c));
        c.rot4(() -> lush(c));
        // Tropfsteine an der Decke, Leuchtflechten, Licht
        for (int x = -37; x <= 37; x++)
            for (int z = -37; z <= 37; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 35.5) continue;
                int top = c.top(x, z, -1, 40);
                // Unterseite der Decke finden
                int under = Integer.MIN_VALUE;
                for (int y = 3; y <= 30; y++) if (!c.isEmpty(x, y, z) && c.isEmpty(x, y - 1, z)) { under = y; break; }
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
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("calcite") || n.equals("tuff") || n.equals("amethyst_block"), 0.06,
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
            crystal(c, 13, 13, 8, 1);
            crystal(c, 23, -8, 5, 0);
            crystal(c, 8, -21, 4, -1);
            crystal(c, 20, 5, 3, 1);
        });
        // Kristall-Altar in der Mitte (flach)
        c.disc(0, -1, 0, 4.3, Pal.of("amethyst_block", 3, "calcite", 1));
        // erhöhter Altarring (eine Stufe) aus Tiefenschiefer
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 3.3) c.set(x, 0, z, d > 2.4 ? "polished_deepslate_slab[type=bottom]" : d < 1 ? "crying_obsidian" : "polished_deepslate");
            }
        c.rot4(() -> {
            c.set(4, 0, 0, "amethyst_cluster[facing=up]");
            c.set(3, 0, 3, "candle[candles=2,lit=true]");
        });
    }

    private void pool(Canvas c) {
        // leuchtender Teich auf der Diagonale (Deckung/Umweg), flach – nicht tödlich
        c.rot2(() -> {
            for (int x = -22; x <= -11; x++)
                for (int z = 11; z <= 22; z++) {
                    double d = Math.sqrt((x + 16.5) * (x + 16.5) + (z - 16.5) * (z - 16.5));
                    if (d > 4.6) continue;
                    c.set(x, -1, z, "water");
                    c.set(x, -2, z, d < 1.5 ? "sea_lantern" : "clay");
                    if (Noise.rand(x, 0, z, 4) < 0.2) c.set(x, -1, z, "sea_pickle[pickles=2,waterlogged=true]");
                }
            c.set(-16, 0, 16, "lily_pad");
            c.set(-18, 0, 15, "lily_pad");
        });
    }

    private void stalagmites(Canvas c) {
        int[][] s = {{20, 4, 3}, {5, 26, 2}, {27, 17, 3}, {13, 25, 2}};
        for (int[] p : s) {
            c.set(p[0], 0, p[1], "dripstone_block");
            for (int i = 1; i <= p[2]; i++)
                c.set(p[0], i, p[1], "pointed_dripstone[vertical_direction=up,thickness=" + (i == p[2] ? "tip" : i == p[2] - 1 ? "frustum" : "middle") + "]");
            c.set(p[0] + 1, 0, p[1], "pointed_dripstone[vertical_direction=up,thickness=tip]");
        }
    }

    /** Felsterrasse an der Wand (eine Stufe höher), mit Treppenkante zur Mitte. */
    private void ledge(Canvas c) {
        for (int x = -12; x <= 12; x++)
            for (int z = 28; z <= 35; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                if (d < 29.5 || d > 35.5 || Math.abs(deg - 90) > 18) continue;
                c.set(x, 0, z, d < 30.5 ? "polished_deepslate_stairs[facing=south,half=bottom]" : Pal.of("tuff", 3, "calcite", 2, "polished_tuff", 1).pick(c.rnd));
            }
        c.set(0, 1, 33, "amethyst_cluster[facing=up]");
        c.set(-6, 1, 33, "large_amethyst_bud[facing=up]");
        c.set(6, 1, 32, "candle[candles=3,lit=true]");
    }

    /** Üppige Höhlenflecken: Moos, Azaleen, Leuchtbeeren und Sporenblüten. */
    private void lush(Canvas c) {
        int[][] spots = {{24, 20}, {-4, 28}};
        for (int[] p : spots) {
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz > 9 + Noise.rand(p[0] + dx, 0, p[1] + dz, 3) * 4) continue;
                    int x = p[0] + dx, z = p[1] + dz;
                    if (x * x + z * z > 34 * 34 || !c.isEmpty(x, 0, z)) continue;
                    c.set(x, -1, z, "moss_block");
                    double r = Noise.rand(x, 1, z, 7);
                    if (r < 0.25) c.set(x, 0, z, "moss_carpet");
                    else if (r < 0.35) c.set(x, 0, z, "flowering_azalea");
                    else if (r < 0.5) c.set(x, 0, z, "short_grass");
                }
            int under = Integer.MIN_VALUE;
            for (int y = 3; y <= 30; y++) if (!c.isEmpty(p[0], y, p[1]) && c.isEmpty(p[0], y - 1, p[1])) { under = y; break; }
            if (under != Integer.MIN_VALUE) {
                c.set(p[0], under - 1, p[1], "spore_blossom");
                for (int k = 1; k <= 4; k++) c.set(p[0] + 1, under - k, p[1], k == 4 ? "cave_vines[berries=true]" : "cave_vines_plant[berries=" + (k % 2 == 0) + "]");
            }
        }
    }
}
