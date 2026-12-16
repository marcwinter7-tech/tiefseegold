package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Kirschgarten: Tempelgarten im Kirschblütental. Erhöhte Steinbühne in der Mitte, ein Bachring mit vier
 * Bogenbrücken, rote Torbögen, Koiteiche, Bambushaine und blühende Kirschbäume.
 */
public final class Kirschgarten extends ArenaDesign {

    @Override public String id() { return "kirschgarten"; }
    @Override public String displayName() { return "Kirschgarten"; }
    @Override public String description() { return "Ein Tempelgarten voller Kirschblüten – Brücken über den Bach, Bambus als Deckung."; }
    @Override public String icon() { return "CHERRY_LEAVES"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 1500; }
    @Override public String biome() { return "cherry_grove"; }
    @Override public int[] skyColors() { return new int[]{0x78A8EC, 0xFFD9E6}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    static final double STREAM = 18.5;
    private static final Pal GRASS = Pal.of("grass_block", 9, "moss_block", 1, "podzol", 1);
    private static final Pal STONE = Pal.of("stone_bricks", 5, "mossy_stone_bricks", 2, "cracked_stone_bricks", 1, "polished_andesite", 2);
    private static final String LEAF = "cherry_leaves[persistent=true]";

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) {
                // sanfte Grasterrassen zwischen Bach und Rand
                boolean bump = d > 22 && d < 33 && Noise.n2(x, z, 6, seed + 3) > 0.78;
                return -1 + (bump ? 1 : 0);
            }
            double n = Noise.f2(Math.cos(a) * 30 + 2, Math.sin(a) * 30 + 2, 8, seed);
            double rise = Math.min(1, (d - 36) / 5.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (3 + n * 13));
        }, 3, (x, y, z, depth, top) -> {
            if (depth == 0) return top > 12 && Noise.rand(x, y, z, 2) < 0.5 ? "calcite" : GRASS.pick(c.rnd);
            if (depth < 3) return "dirt";
            double v = Noise.n3(x, y, z, 4, 23);
            return v > 0.75 ? "calcite" : v < 0.2 ? "andesite" : "stone";
        });
        stream(c);
        stage(c);
        c.rot4(() -> bridge(c));
        c.rot4(() -> torii(c));
        c.rot4(() -> garden(c));
        c.rot2(() -> koiPond(c));
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 46, Pal.of("stone", 5, "dirt", 3, "andesite", 2, "calcite", 1, "rooted_dirt", 1, "coal_ore", 1), seed + 5);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.14, "roots");
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.05, "vines");
        Kit.scatter(c, -37, -37, 37, 37, -2, 1, n -> n.equals("grass_block") || n.equals("moss_block"), 0.42,
                Pal.of("pink_petals[facing=north,flower_amount=4]", 6, "pink_petals[facing=east,flower_amount=2]", 4, "short_grass", 8,
                        "fern", 2, "pink_tulip", 1, "allium", 1, "azure_bluet", 1, "tall:peony", 1, "tall:lilac", 1));
    }

    // ------------------------------------------------------------------ Bach und Bühne

    private void stream(Canvas c) {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) {
                double d = Math.sqrt(x * x + z * z);
                double wob = Noise.n2(x, z, 4, 31) * 0.8;
                if (Math.abs(d - STREAM - wob) < 1.2) {
                    c.set(x, -1, z, "water");
                    c.set(x, -2, z, Noise.rand(x, 0, z, 4) < 0.35 ? "gravel" : "sand");
                    if (Noise.rand(x, 1, z, 4) < 0.08) c.set(x, -1, z, "seagrass");
                    else if (Noise.rand(x, 2, z, 4) < 0.05) c.set(x, 0, z, "lily_pad");
                    c.mark("channel", x, -1, z);
                } else if (Math.abs(d - STREAM - wob) < 2.0 && Noise.rand(x, 3, z, 4) < 0.5) {
                    c.set(x, -1, z, Pal.of("mossy_cobblestone", 2, "gravel", 1, "moss_block", 1).pick(c.rnd));
                }
            }
    }

    private void stage(Canvas c) {
        // Bühne eine Stufe höher (y = 0), Rand aus Treppen, Mitte mit Steinmosaik
        for (int x = -9; x <= 9; x++)
            for (int z = -9; z <= 9; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 9.3) continue;
                String s;
                if (d > 8.4) s = "polished_andesite";
                else if (d < 1.5) s = "chiseled_stone_bricks";
                else if (Math.abs(d - 4.5) < 0.6) s = "mossy_stone_bricks";
                else s = (Math.abs(x) == Math.abs(z) || x == 0 || z == 0) && d < 7 ? "polished_andesite" : STONE.pick(c.rnd);
                c.set(x, 0, z, s);
                c.set(x, -1, z, "stone_bricks");
            }
        c.rot4(() -> {
            for (int t = -2; t <= 2; t++) c.set(10, 0, t, stairs("stone_brick_stairs", "west", false));
            // Steinlaternen (Tōrō) an den Diagonalen
            lantern(c, 6, 1, 6);
            // Kirschblüten-Kübel
            c.set(8, 1, 3, "flower_pot");
            c.set(3, 1, 8, "potted_cherry_sapling");
        });
        c.set(0, 0, 0, "chiseled_stone_bricks");
    }

    private void lantern(Canvas c, int x, int y, int z) {
        c.set(x, y, z, "polished_andesite");
        c.set(x, y + 1, z, "andesite_wall");
        c.set(x, y + 2, z, "lantern[hanging=false]");
        c.set(x, y + 3, z, "stone_brick_slab[type=bottom]");
    }

    /** Hölzerne Bogenbrücke über den Bach (+x-Achse), mit Geländer. Bricht beim Ereignis ein. */
    private void bridge(Canvas c) {
        int idx = c.rotation();
        int x0 = (int) Math.floor(STREAM - 3), x1 = (int) Math.ceil(STREAM + 3);
        int mid = (x0 + x1) / 2;
        for (int x = x0; x <= x1; x++) {
            boolean top = Math.abs(x - mid) <= 1 && x != x0 && x != x1;
            for (int z = -1; z <= 1; z++) {
                c.set(x, -1, z, "cherry_planks");
                if (x == x0) c.set(x, 0, z, stairs("cherry_stairs", "east", false));
                else if (x == x1) c.set(x, 0, z, stairs("cherry_stairs", "west", false));
                else c.set(x, 0, z, "cherry_planks");
                if (top) c.set(x, 1, z, "cherry_slab[type=bottom]");
                c.mark("bridge" + idx, x, 0, z);
                if (top) c.mark("bridge" + idx, x, 1, z);
            }
            for (int z : new int[]{-2, 2}) {
                c.set(x, 0, z, "cherry_planks");
                c.set(x, 1, z, "cherry_fence");
                if (top) c.set(x, 2, z, "cherry_fence");
                if (x == x0 || x == x1) { c.set(x, 2, z, "cherry_fence"); c.set(x, 3, z, "lantern[hanging=false]"); }
            }
        }
    }

    /** Roter Torbogen auf der +x-Achse zwischen Bach und Startpunkt. */
    private void torii(Canvas c) {
        int x = 25;
        for (int z : new int[]{-3, 3}) {
            c.set(x, -1, z, "stone_bricks");
            c.set(x, 0, z, "polished_andesite");
            for (int y = 1; y <= 5; y++) c.set(x, y, z, "stripped_mangrove_log[axis=y]");
        }
        for (int z = -4; z <= 4; z++) {
            c.set(x, 4, z, Math.abs(z) <= 2 ? "mangrove_planks" : "stripped_mangrove_log[axis=z]");
            String top = z == -4 ? stairs("dark_oak_stairs", "north", false) : z == 4 ? stairs("dark_oak_stairs", "south", false) : "dark_oak_planks";
            c.set(x, 6, z, top);
        }
        for (int z = -5; z <= 5; z += 10) c.set(x, 6, z, stairs("dark_oak_stairs", z < 0 ? "south" : "north", true));
        c.set(x, 5, 0, "dark_oak_planks");
        c.set(x + 1, 5, 0, "red_wall_banner[facing=east]".replace("red", "white"));
        Kit.hangLantern(c, x, 3, 0, 0, false);
        c.set(x, 3, 0, "iron_chain[axis=y]");
        c.set(x, 2, 0, "lantern[hanging=true]");
        // Kieselweg zum Startpunkt
        for (int px = 21; px <= 33; px++)
            for (int z = -1; z <= 1; z++) c.set(px, -1, z, Pal.of("gravel", 3, "cobblestone", 1, "mossy_cobblestone", 1, "dirt_path", 2).pick(c.rnd));
        lantern(c, 30, 0, 3);
        lantern(c, 30, 0, -3);
    }

    // ------------------------------------------------------------------ Garten

    private void garden(Canvas c) {
        cherryTree(c, 14, 8, 6, 4.2);
        cherryTree(c, 28, 17, 5, 3.4);
        cherryTree(c, 7, -27, 6, 3.8);
        bamboo(c, 26, -12);
        // Felsen mit Moos und Steinbank am Bach
        Kit.boulder(c, 22, 0, 8, 1.3, Pal.of("mossy_cobblestone", 2, "stone", 2, "andesite", 1), 13);
        c.set(13, 0, -13, stairs("spruce_stairs", "north", false));
        c.set(14, 0, -13, stairs("spruce_stairs", "north", false));
        // Zen-Kiesbeet mit Steinen (eine Stufe tiefer gibt es nicht – flache Deckung)
        for (int x = 20; x <= 24; x++)
            for (int z = -24; z <= -20; z++) c.set(x, -1, z, "gravel");
        c.set(22, 0, -22, "mossy_cobblestone");
        c.set(23, 0, -21, "cobblestone_slab[type=bottom]");
        lantern(c, 19, 0, -19);
    }

    private void cherryTree(Canvas c, int x, int z, int h, double crown) {
        int y0 = c.top(x, z, -3, 4) + 1;
        if (y0 == Integer.MIN_VALUE + 1) y0 = 0;
        // leicht geneigter Stamm mit Ast
        for (int y = 0; y < h; y++) c.set(x + (y > h - 2 ? 1 : 0), y0 + y, z, "cherry_log[axis=y]");
        c.set(x - 1, y0 + h - 2, z, "cherry_log[axis=x]");
        c.set(x - 2, y0 + h - 1, z, "cherry_log[axis=y]");
        int ir = (int) Math.ceil(crown);
        for (int[] cc : new int[][]{{x + 1, y0 + h, z}, {x - 2, y0 + h + 0, z}}) {
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++)
                    for (int dy = -1; dy <= 2; dy++) {
                        double r = crown * (dy <= 0 ? 1.0 : dy == 1 ? 0.75 : 0.45);
                        if (dx * dx + dz * dz > r * r) continue;
                        if (Noise.rand(cc[0] + dx, cc[1] + dy, cc[2] + dz, 3) < 0.1) continue;
                        c.setIfEmpty(cc[0] + dx, cc[1] + dy, cc[2] + dz, LEAF);
                    }
        }
        // herabhängende Blüten
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++)
                if (Noise.rand(x + dx, 9, z + dz, 3) < 0.12) c.setIfEmpty(x + dx, y0 + h - 2, z + dz, LEAF);
    }

    private void bamboo(Canvas c, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5 || Noise.rand(cx + dx, 0, cz + dz, 9) < 0.35) continue;
                int x = cx + dx, z = cz + dz;
                c.set(x, -1, z, "podzol");
                int h = 5 + (int) (Noise.rand(x, 1, z, 9) * 5);
                for (int y = 0; y < h; y++)
                    c.set(x, y, z, "bamboo[age=1,leaves=" + (y >= h - 2 ? "large" : "small") + ",stage=0]");
            }
    }

    private void koiPond(Canvas c) {
        int cx = -13, cz = 13;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + Noise.n2(cx + dx, cz + dz, 2, 5) * 0.8;
                int x = cx + dx, z = cz + dz;
                if (d > 4.2) continue;
                if (d > 3.4) { c.set(x, -1, z, Pal.of("mossy_cobblestone", 2, "stone", 1).pick(c.rnd)); continue; }
                c.set(x, -1, z, "water");
                c.set(x, -2, z, d < 1.5 ? "water" : "clay");
                c.set(x, -3, z, "clay");
                if (Noise.rand(x, 0, z, 5) < 0.12) c.set(x, 0, z, "lily_pad");
            }
        // Trittsteine über den Teich
        c.set(cx - 1, -1, cz, "mossy_stone_bricks");
        c.set(cx + 1, -1, cz + 1, "stone_bricks");
        lantern(c, cx + 4, 0, cz - 3);
        c.set(cx - 4, 0, cz + 3, "flowering_azalea");
    }

    // ------------------------------------------------------------------ Kulisse

    private void backdrop(Canvas c, long seed) {
        for (int i = 0; i < 70; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 39 + c.rnd.nextDouble() * 11;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 5 == 0) {
                for (int y = 1; y <= 2; y++) c.set(x, t + y, z, "calcite");
                c.set(x, t + 3, z, "lantern[hanging=false]");
            } else bigCherry(c, x, t + 1, z, 5 + c.rnd.nextInt(4), 3.5 + c.rnd.nextDouble() * 1.5);
        }
        // kleine Pagode am Hang
        for (double a : new double[]{Math.toRadians(135), Math.toRadians(-45)}) {
            int x = (int) Math.round(Math.cos(a) * 43), z = (int) Math.round(Math.sin(a) * 43);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            pagoda(c, x, t + 1, z);
        }
        // Wasserfall ins Tal
        double a = Math.toRadians(70);
        int t = c.top((int) Math.round(Math.cos(a) * 44), (int) Math.round(Math.sin(a) * 44), -3, 40);
        if (t != Integer.MIN_VALUE)
            for (int w = -1; w <= 1; w++)
                for (int y = t; y >= -1; y--) {
                    double r = 44 - (t - y) * 0.12;
                    int qx = (int) Math.round(Math.cos(a) * r - Math.sin(a) * w), qz = (int) Math.round(Math.sin(a) * r + Math.cos(a) * w);
                    if (c.isEmpty(qx, y, qz)) c.set(qx, y, qz, y == t ? "water" : "water[level=8]");
                }
        Kit.scatter(c, -52, -52, 52, 52, -2, 30, n -> n.equals("grass_block"), 0.35,
                Pal.of("pink_petals[facing=south,flower_amount=4]", 5, "short_grass", 6, "tall:tall_grass", 1, "pink_tulip", 1));
    }

    private void bigCherry(Canvas c, int x, int y, int z, int h, double crown) {
        for (int k = 0; k < h; k++) c.set(x, y + k, z, "cherry_log[axis=y]");
        int ir = (int) Math.ceil(crown);
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++)
                for (int dy = -1; dy <= 2; dy++) {
                    double r = crown * (dy <= 0 ? 1.0 : dy == 1 ? 0.7 : 0.4);
                    if (dx * dx + dz * dz > r * r || Noise.rand(x + dx, y + dy, z + dz, 4) < 0.08) continue;
                    c.setIfEmpty(x + dx, y + h + dy, z + dz, LEAF);
                }
    }

    private void pagoda(Canvas c, int x, int y, int z) {
        for (int level = 0; level < 3; level++) {
            int r = 3 - level, by = y + level * 4;
            for (int dx = -r + 1; dx <= r - 1; dx++)
                for (int dz = -r + 1; dz <= r - 1; dz++)
                    for (int k = 0; k < 3; k++) {
                        boolean edge = Math.abs(dx) == r - 1 || Math.abs(dz) == r - 1;
                        if (edge) c.set(x + dx, by + k, z + dz, (Math.abs(dx) == r - 1 && Math.abs(dz) == r - 1) ? "stripped_mangrove_log[axis=y]" : "white_terracotta");
                    }
            for (int dx = -r - 1; dx <= r + 1; dx++)
                for (int dz = -r - 1; dz <= r + 1; dz++) {
                    boolean rim = Math.abs(dx) == r + 1 || Math.abs(dz) == r + 1;
                    c.set(x + dx, by + 3, z + dz, rim ? "dark_oak_slab[type=bottom]" : "dark_oak_planks");
                }
            c.set(x + r, by + 1, z, "lantern[hanging=false]");
        }
        c.set(x, y + 12, z, "lightning_rod[facing=up]");
    }
}
