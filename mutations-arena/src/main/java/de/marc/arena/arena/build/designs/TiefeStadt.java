package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Tiefe Stadt: uralte Stadt im Tiefendunkel. Erhöhter Platz mit Seelenfeuer, Ruinenhäuser aus Tiefenschiefer,
 * Sculk-Teppiche, Bogengänge und am Rand das gewaltige Tor der Wächter.
 */
public final class TiefeStadt extends ArenaDesign {

    @Override public String id() { return "tiefe_stadt"; }
    @Override public String displayName() { return "Tiefe Stadt"; }
    @Override public String description() { return "Eine uralte Stadt im Tiefendunkel – leise sein, das Licht erlischt."; }
    @Override public String icon() { return "SCULK_SHRIEKER"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "deep_dark"; }
    @Override public int[] skyColors() { return new int[]{0x05070C, 0x123038}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    private static final Pal TILES = Pal.of("deepslate_tiles", 5, "cracked_deepslate_tiles", 2, "deepslate_bricks", 3,
            "cracked_deepslate_bricks", 1, "polished_deepslate", 2);
    private static final Pal BRICKS = Pal.of("deepslate_bricks", 6, "cracked_deepslate_bricks", 2, "deepslate_tiles", 2, "chiseled_deepslate", 1);
    private static final Pal ROCK = Pal.of("deepslate", 6, "cobbled_deepslate", 2, "tuff", 1, "sculk", 1, "smooth_basalt", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1;
            // steile Höhlenwand rundum
            double n = Noise.f2(Math.cos(a) * 30 + 8, Math.sin(a) * 30 + 8, 7, seed);
            double rise = Math.min(1, (d - 36) / 3.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 4.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.5) * (14 + n * 16));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 36) {
                if (depth == 0) return sculkAt(x, z, seed) ? (Noise.rand(x, 0, z, 6) < 0.85 ? "sculk" : "sculk_catalyst") : ROCK.pick(c.rnd);
                return "deepslate";
            }
            if (depth == 0) return Noise.rand(x, y, z, 2) < 0.4 ? "sculk" : "deepslate";
            double v = Noise.n3(x, y, z, 3.5, 19);
            return v > 0.8 ? "sculk" : v < 0.15 ? "tuff" : v < 0.22 ? "smooth_basalt" : "deepslate";
        });
        streets(c);
        plaza(c);
        c.rot4(() -> houses(c));
        c.rot4(() -> arches(c));
        c.rot2(() -> terrace(c));
        gate(c);
        walls(c, seed);
        Kit.underside(c, 52, -4, 46, Pal.of("deepslate", 6, "tuff", 2, "cobbled_deepslate", 2, "sculk", 1, "deepslate_diamond_ore", 0 + 1), seed + 4);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.08, "drip");
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.04, "roots");
        Kit.scatter(c, -36, -36, 36, 36, -2, 2, n -> n.equals("sculk") || n.contains("deepslate"), 0.05,
                Pal.of("sculk_vein[down=true]", 3, "candle[candles=2,lit=true]", 1, "sculk_sensor", 1));
    }

    private static boolean sculkAt(int x, int z, long seed) { return Noise.f2(x, z, 7, seed + 11) > 0.6; }

    // ------------------------------------------------------------------ Straßen und Platz

    private void streets(Canvas c) {
        // Hauptstraßen auf den Achsen und ein Ringweg
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 35) continue;
                boolean axis = (Math.abs(x) <= 2 || Math.abs(z) <= 2) && d > 9;
                boolean ring = Math.abs(d - 22) < 1.6;
                if (axis || ring) {
                    boolean edge = (axis && (Math.abs(x) == 2 || Math.abs(z) == 2) && !ring);
                    c.set(x, -1, z, edge ? "polished_deepslate" : TILES.pick(c.rnd));
                }
            }
    }

    private void plaza(Canvas c) {
        // Platz eine Stufe höher, Rand aus Treppen; Seelenfeuer in vier Schalen
        for (int x = -9; x <= 9; x++)
            for (int z = -9; z <= 9; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 9.3) continue;
                String s = d > 8.4 ? "polished_deepslate" : d < 1.5 ? "chiseled_deepslate"
                        : Math.abs(d - 5) < 0.6 ? "light_blue_wool" : (Math.abs(x) == Math.abs(z)) ? "deepslate_tiles" : TILES.pick(c.rnd);
                c.set(x, 0, z, s);
                c.set(x, -1, z, "deepslate_bricks");
            }
        c.rot4(() -> {
            for (int t = -2; t <= 2; t++) c.set(10, 0, t, stairs("deepslate_tile_stairs", "west", false));
            // Seelenfeuer-Schale
            c.set(6, 1, 6, "chiseled_deepslate");
            c.set(6, 2, 6, "soul_campfire[lit=true]");
            c.set(7, 1, 6, stairs("deepslate_brick_stairs", "west", false));
            c.set(6, 1, 7, stairs("deepslate_brick_stairs", "north", false));
            // Sculk-Kreischer als Dekor (ruft nichts herbei)
            c.set(4, 1, 0, "sculk_shrieker[can_summon=false]");
            c.set(8, 1, 2, "candle[candles=3,lit=true]");
        });
        c.set(0, 0, 0, "reinforced_deepslate");
    }

    // ------------------------------------------------------------------ Gebäude

    /** Ruine eines Hauses im Quadranten (+x,+z): L-förmige Mauern, Wolldach-Reste, Truhe, Kerzen. */
    private void houses(Canvas c) {
        int x0 = 13, z0 = 10, w = 6, d = 5, h = 4;
        for (int x = x0; x < x0 + w; x++)
            for (int z = z0; z < z0 + d; z++) {
                boolean wall = (x == x0 + w - 1 || z == z0 + d - 1);
                c.set(x, -1, z, "deepslate_tiles");
                if (!wall) { if (Noise.rand(x, 0, z, 3) < 0.3) c.set(x, 0, z, "gray_carpet"); continue; }
                int hh = h - (int) (Noise.rand(x, 1, z, 3) * 2.2);
                for (int y = 0; y < hh; y++) c.set(x, y, z, y == 0 ? "polished_deepslate" : BRICKS.pick(c.rnd));
                if (hh == h) c.set(x, h, z, "deepslate_brick_slab[type=bottom]");
            }
        // Fensterlücke und Tür
        c.clear(x0 + w - 1, 1, z0 + 2);
        c.set(x0 + w - 1, 1, z0 + 2, "iron_bars");
        c.clear(x0 + 2, 0, z0 + d - 1);
        c.clear(x0 + 2, 1, z0 + d - 1);
        c.set(x0 + w - 2, 0, z0 + d - 2, "chest[facing=north]");
        c.set(x0 + 1, 0, z0 + d - 2, "candle[candles=4,lit=true]");
        c.set(x0 + w - 2, 0, z0, "soul_lantern[hanging=false]");
        c.set(x0, 0, z0, "skeleton_skull[rotation=6]");
        // Sculk-Ranken über die Mauer
        c.setIfEmpty(x0 + w - 2, 2, z0 + d - 2, "sculk_vein[south=true]");
        // zweite, kleinere Ruine weiter außen (Deckung)
        int x1 = 24, z1 = -14;
        for (int x = x1; x < x1 + 4; x++) {
            int hh = 1 + (x % 2 == 0 ? 2 : 1);
            for (int y = 0; y < hh; y++) c.set(x, y, z1, BRICKS.pick(c.rnd));
        }
        for (int z = z1; z < z1 + 3; z++) c.set(x1, 0, z, "deepslate_brick_wall");
        c.set(x1 + 1, 0, z1 + 1, "light_blue_carpet");
        c.set(x1 + 2, 0, z1 + 1, "soul_lantern[hanging=false]");
    }

    /** Bogengang über der Hauptstraße (+x) am Ringweg. */
    private void arches(Canvas c) {
        int x = 22;
        for (int z : new int[]{-4, 4})
            for (int y = 0; y <= 5; y++) c.set(x, y, z, y == 5 ? "chiseled_deepslate" : y == 0 ? "polished_deepslate" : "deepslate_bricks");
        for (int z = -4; z <= 4; z++) c.set(x, 6, z, Math.abs(z) % 2 == 0 ? "deepslate_tile_slab[type=bottom]" : "deepslate_tiles");
        for (int z = -3; z <= 3; z++) {
            if (Math.abs(z) == 3) c.set(x, 5, z, stairs("deepslate_brick_stairs", z < 0 ? "south" : "north", true));
            else c.set(x, 5, z, "deepslate_bricks");
        }
        c.set(x, 4, -2, stairs("deepslate_brick_stairs", "south", true));
        c.set(x, 4, 2, stairs("deepslate_brick_stairs", "north", true));
        Kit.hangLantern(c, x, 4, 0, 1, true);
        c.set(x + 1, 3, -4, "soul_wall_torch[facing=east]");
        c.set(x + 1, 3, 4, "soul_wall_torch[facing=east]");
        // Laternenpfosten am Weg
        Kit.lampPost(c, 15, 0, 3, 2, "deepslate_brick_wall", true);
        Kit.lampPost(c, 15, 0, -3, 2, "deepslate_brick_wall", true);
        Kit.lampPost(c, 29, 0, 3, 1, "deepslate_tile_wall", true);
    }

    /** Erhöhte Terrasse (eine Stufe) mit Säulen – Gegenstück auf der anderen Seite. */
    private void terrace(Canvas c) {
        for (int x = -6; x <= 6; x++)
            for (int z = 25; z <= 31; z++) {
                if (x * x + z * z > 34.5 * 34.5) continue;
                boolean edge = z == 25 || Math.abs(x) == 6;
                c.set(x, 0, z, edge ? stairs("deepslate_tile_stairs", z == 25 ? "north" : x < 0 ? "west" : "east", false) : TILES.pick(c.rnd));
            }
        for (int x : new int[]{-4, 4}) {
            for (int y = 1; y <= 4; y++) c.set(x, y, 28, y == 4 ? "chiseled_deepslate" : "polished_basalt[axis=y]");
            c.set(x, 5, 28, "soul_lantern[hanging=false]");
        }
        c.set(0, 1, 29, "sculk_catalyst");
        c.set(-1, 1, 30, "candle[candles=2,lit=true]");
        c.set(2, 1, 27, "light_blue_carpet");
        c.set(1, 1, 27, "light_blue_carpet");
    }

    // ------------------------------------------------------------------ Tor der Wächter und Höhlenwand

    /** Das große Tor (Kulisse) an der Höhlenwand bei -x, aus verstärktem Tiefenschiefer. */
    private void gate(Canvas c) {
        int gx = -40, w = 9, h = 14;
        int base = c.top(gx, 0, -3, 40);
        if (base == Integer.MIN_VALUE) base = -1;
        base = -1;
        for (int z = -w; z <= w; z++)
            for (int y = 0; y <= h; y++) {
                int az = Math.abs(z);
                boolean frame = az >= w - 1 || y >= h - 1 || (y >= h - 3 && az >= w - 3);
                boolean inner = az < w - 1 && y < h - 1;
                for (int x = gx - 2; x <= gx; x++) {
                    if (frame) c.set(x, base + y, z, (y % 4 == 0 || az == w) ? "reinforced_deepslate" : "deepslate_bricks");
                    else if (inner) c.set(x, base + y, z, x == gx - 2 ? "sculk" : "air");
                }
            }
        // Hörner/Stufen oben wie bei den Portalen der Alten Städte
        for (int k = 0; k < 3; k++)
            for (int z : new int[]{-(w - 1 - k * 2), w - 1 - k * 2}) c.set(gx, base + h + 1 + k, z, "reinforced_deepslate");
        for (int z = -3; z <= 3; z++) c.set(gx + 1, base, z, "deepslate_tile_stairs[facing=west,half=bottom]");
        c.set(gx + 1, base + 1, -w - 1, "soul_lantern[hanging=false]");
        c.set(gx + 1, base + 1, w + 1, "soul_lantern[hanging=false]");
    }

    private void walls(Canvas c, long seed) {
        // Sculk-Adern, Leuchtflechten, Tropfsteine und Seelenlaternen an der Höhlenwand
        for (int x = -52; x <= 52; x++)
            for (int z = -52; z <= 52; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < 37 || d > 51) continue;
                int t = c.top(x, z, -3, 60);
                if (t == Integer.MIN_VALUE) continue;
                double r = Noise.rand(x, 1, z, seed);
                if (r < 0.05) {
                    int len = 1 + (int) (Noise.rand(x, 2, z, seed) * 3);
                    for (int i = 1; i <= len; i++)
                        c.set(x, t + i, z, "pointed_dripstone[vertical_direction=up,thickness=" + (i == len ? "tip" : i == len - 1 ? "frustum" : "middle") + "]");
                } else if (r < 0.08) c.set(x, t + 1, z, "sculk_sensor");
                else if (r < 0.1) c.set(x, t + 1, z, "soul_lantern[hanging=false]");
                else if (r < 0.2) c.set(x, t + 1, z, "sculk_vein[down=true]");
            }
        // Leuchtende Pfähle (Ochsenaugen-Lampen) auf Felsnasen
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12 + 0.2;
            int x = (int) Math.round(Math.cos(a) * 39), z = (int) Math.round(Math.sin(a) * 39);
            int t = c.top(x, z, -3, 60);
            if (t == Integer.MIN_VALUE) continue;
            c.set(x, t + 1, z, "deepslate_brick_wall");
            c.set(x, t + 2, z, i % 2 == 0 ? "ochre_froglight" : "verdant_froglight");
        }
    }
}
