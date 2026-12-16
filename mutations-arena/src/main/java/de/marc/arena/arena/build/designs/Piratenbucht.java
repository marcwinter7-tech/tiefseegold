package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Piratenbucht: türkise Lagune mit weißem Sandstrand. Auf einer Sandbank liegen zwei Piratenschiffe Bug an Bug,
 * verbunden über eine Planke. Begehbare Decks, Masten mit Ausguck, Kapitänskajüte, Kanonen, Stege, eine
 * Totenkopf-Felsinsel mit Schatzhöhle und Palmen.
 */
public final class Piratenbucht extends ArenaDesign {

    @Override public String id() { return "piratenbucht"; }
    @Override public String displayName() { return "Piratenbucht"; }
    @Override public String description() { return "Zwei Piratenschiffe in der Lagune – Kanonen donnern, die Flut kommt."; }
    @Override public String icon() { return "OAK_BOAT"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public double spawnAngle() { return 45; }
    @Override public long time() { return 5500; }
    @Override public String biome() { return "warm_ocean"; }
    @Override public int[] skyColors() { return new int[]{0x4F9DEB, 0xD5F0FF}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 14; }

    private static final Pal HULL = Pal.of("dark_oak_planks", 5, "spruce_planks", 2, "stripped_dark_oak_log[axis=x]", 1);
    private static final Pal DECK = Pal.of("spruce_planks", 6, "oak_planks", 2, "stripped_spruce_log[axis=x]", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return lagoon(x, z, d) ? -2 : -1;
            double n = Noise.f2(Math.cos(a) * 30 + 7, Math.sin(a) * 30 + 7, 7, seed);
            double rise = Math.min(1, (d - 36) / 5.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 5.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.6) * (3 + n * 14));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (depth == 0) {
                if (d > 36 && top > 3) return Noise.rand(x, y, z, 2) < 0.75 ? "grass_block" : "coarse_dirt";
                return "sand";
            }
            if (depth < 3) return d > 36 && top > 3 ? "dirt" : "sand";
            return Noise.rand(x, y, z, 3) < 0.6 ? "sandstone" : "stone";
        });
        // Wasser der Lagune (1 tief, man kann waten)
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 36 || !lagoon(x, z, d)) continue;
                c.set(x, -1, z, "water");
                double r = Noise.rand(x, 0, z, 5);
                if (r < 0.06) c.set(x, -2, z, "sand");
                if (r < 0.04) c.set(x, -1, z, "seagrass");
                else if (r < 0.05) c.set(x, -1, z, "sea_pickle[pickles=2,waterlogged=true]");
            }
        c.rot2(() -> ship(c));
        centerPlank(c);
        c.rot2(() -> skullRock(c));
        c.rot4(() -> pier(c));
        c.rot4(() -> beach(c));
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 46, Pal.of("sandstone", 5, "stone", 3, "sand", 2, "clay", 1), seed + 4);
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("sand"), 0.02, Pal.of("dead_bush", 1, "short_grass", 2));
    }

    /** Lagune: alles innerhalb r 25, außer der Sandbank unter den Schiffen (|z| klein) und der Mitte. */
    private static boolean lagoon(int x, int z, double d) {
        if (d > 25 + Noise.n2(x, z, 4, 3) * 2) return false;
        double bank = 6.5 + Noise.n2(x, z, 3, 8) * 1.5;
        return Math.abs(z) > bank;
    }

    // ------------------------------------------------------------------ Schiff (Bug bei x=5, Heck bei x=24)

    private int halfWidth(int xx) {
        int xp = xx - 5;
        return xp < 4 ? 1 + xp / 2 : 3;
    }

    private void ship(Canvas c) {
        int idx = c.rotation() / 2;
        for (int xx = 5; xx <= 24; xx++) {
            int w = halfWidth(xx);
            for (int z = -w; z <= w; z++)
                for (int y = -1; y <= 2; y++) {
                    boolean edge = Math.abs(z) == w || xx == 24;
                    if (y < 1 && Math.abs(z) == w && w > 1) { c.set(xx, y, z, HULL.pick(c.rnd)); continue; }
                    if (y == 2) c.set(xx, y, z, edge ? "stripped_dark_oak_log[axis=x]" : DECK.pick(c.rnd));
                    else c.set(xx, y, z, edge ? HULL.pick(c.rnd) : "spruce_planks");
                }
            // Reling
            if (xx < 16) for (int z : new int[]{-w, w}) c.set(xx, 3, z, xx % 3 == 0 ? "stripped_dark_oak_log[axis=y]" : "dark_oak_fence");
            // Kanonenpforten
            if (xx == 9 || xx == 13 || xx == 17) for (int z : new int[]{-w, w}) c.set(xx, 1, z, "dispenser[facing=" + (z < 0 ? "north" : "south") + "]");
        }
        // Kanonen an Deck
        for (int xx : new int[]{9, 13})
            for (int z : new int[]{-2, 2}) {
                c.set(xx, 3, z, "polished_blackstone");
                c.set(xx + (z < 0 ? 0 : 0), 3, z + (z < 0 ? -1 : 1), "polished_blackstone_wall");
            }
        // Bugspriet und Galionsfigur
        for (int k = 1; k <= 4; k++) c.set(5 - k, 2 + k / 2, 0, "spruce_fence");
        c.set(4, 2, 0, "chiseled_quartz_block");
        c.set(4, 3, 0, "skeleton_skull[rotation=4]");
        // Mast mit Rah-Segeln und Ausguck
        int mx = 12;
        for (int y = 3; y <= 15; y++) c.set(mx, y, 0, "spruce_log[axis=y]");
        for (int y = 3; y <= 10; y++) c.set(mx, y, 1, "ladder[facing=south]");
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                c.set(mx + dx, 11, dz, "spruce_planks");
                c.set(mx + dx, 12, dz, Math.abs(dx) + Math.abs(dz) == 2 ? "spruce_fence" : "spruce_fence");
            }
        c.clear(mx, 12, 1);
        c.set(mx, 11, 1, "spruce_trapdoor[facing=south,half=top,open=false]");
        c.set(mx + 1, 13, 0, "lantern[hanging=false]");
        for (int z = -5; z <= 5; z++)
            for (int y = 5; y <= 10; y++) {
                int bulge = Math.abs(z) <= 2 && y >= 6 && y <= 9 ? 1 : 0;
                boolean skull = (y == 8 && (z == -1 || z == 1)) || (y == 7 && z == 0) || (y == 6 && Math.abs(z) == 1);
                c.set(mx - 1 - bulge, y, z, skull ? "black_wool" : "white_wool");
            }
        for (int z = -6; z <= 6; z++) c.set(mx - 1, 11, z, "spruce_log[axis=z]");
        for (int z = -6; z <= 6; z++) c.set(mx - 1, 4, z, "stripped_spruce_log[axis=z]");
        // Piratenflagge oben
        c.set(mx, 16, 0, "spruce_fence");
        c.set(mx - 1, 16, 0, "black_wall_banner[facing=west]");
        // Kapitänskajüte am Heck (Dach = Achterdeck, erhöht)
        for (int xx = 19; xx <= 24; xx++)
            for (int z = -3; z <= 3; z++) {
                boolean wall = xx == 19 || xx == 24 || Math.abs(z) == 3;
                for (int y = 3; y <= 4; y++) {
                    if (!wall) { c.clear(xx, y, z); continue; }
                    boolean window = y == 4 && (xx == 24 || (Math.abs(z) == 3 && (xx == 21 || xx == 23)));
                    c.set(xx, y, z, window ? "glass_pane" : "dark_oak_planks");
                }
                c.set(xx, 5, z, wall ? "stripped_dark_oak_log[axis=x]" : DECK.pick(c.rnd));
                if (wall) c.set(xx, 6, z, (xx + z) % 2 == 0 ? "dark_oak_fence" : "stripped_dark_oak_log[axis=y]");
            }
        c.set(19, 3, 0, "dark_oak_door[facing=west,half=lower,hinge=left,open=true,powered=false]");
        c.set(19, 4, 0, "dark_oak_door[facing=west,half=upper,hinge=left,open=true,powered=false]");
        c.set(22, 3, 1, "chest[facing=west]");
        c.set(23, 3, -1, "cartography_table");
        c.set(21, 4, -2, "lantern[hanging=true]");
        c.set(20, 3, -2, "barrel[facing=up]");
        // Treppen hinauf zum Achterdeck
        for (int z : new int[]{-2, 2}) {
            c.set(16, 3, z, stairs("spruce_stairs", "east", false));
            c.set(17, 3, z, "spruce_planks");
            c.set(17, 4, z, stairs("spruce_stairs", "east", false));
            c.set(18, 4, z, "spruce_planks");
            c.set(18, 5, z, stairs("spruce_stairs", "east", false));
        }
        c.clear(18, 6, -2); c.clear(18, 6, 2); c.clear(19, 6, -2); c.clear(19, 6, 2);
        // Steuerrad und Laterne am Heck
        c.set(22, 6, 0, "spruce_fence");
        c.set(22, 7, 0, "spruce_trapdoor[facing=west,half=bottom,open=true]");
        c.set(24, 7, 3, "lantern[hanging=false]");
        c.set(24, 7, -3, "lantern[hanging=false]");
        // Fracht an Deck
        c.set(15, 3, -2, "barrel[facing=up]");
        c.set(15, 3, -1, "barrel[facing=north]");
        c.set(7, 3, 1, "chest[facing=east]");
        c.set(14, 3, 2, "barrel[facing=up]");
        // Laufplanke an der Seite hinunter auf die Sandbank (Brückengruppe)
        for (int z : new int[]{-1, 1}) {
            int s = z < 0 ? -1 : 1;
            c.set(14, 2, 4 * s, "spruce_planks");
            c.set(14, 1, 5 * s, stairs("spruce_stairs", s < 0 ? "south" : "north", false));
            c.set(14, 0, 6 * s, stairs("spruce_stairs", s < 0 ? "south" : "north", false));
            c.mark("bridge" + (1 + idx), 14, 2, 4 * s);
            c.clear(14, 3, 3 * s);
        }
    }

    private void centerPlank(Canvas c) {
        for (int x = -4; x <= 4; x++)
            for (int z = -1; z <= 1; z++) {
                c.set(x, 2, z, z == 0 ? "stripped_spruce_log[axis=x]" : "spruce_planks");
                c.mark("bridge0", x, 2, z);
            }
        for (int x = -4; x <= 4; x += 2) for (int z : new int[]{-2, 2}) { c.set(x, 2, z, "spruce_fence"); c.set(x, 1, z, "spruce_fence"); }
        // Pfosten in der Sandbank darunter
        for (int x : new int[]{-3, 0, 3}) for (int y = -1; y <= 1; y++) c.set(x, y, 0, "spruce_log[axis=y]");
        c.set(0, -1, 2, "barrel[facing=up]");
        c.set(-1, -1, -2, "gold_block");
    }

    // ------------------------------------------------------------------ Umgebung

    /** Totenkopf-Felsinsel mit Schatzhöhle (Gesicht zur Mitte, bei +z). */
    private void skullRock(Canvas c) {
        int cx = 0, cz = 21;
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -5; dz <= 5; dz++)
                for (int y = -2; y <= 7; y++) {
                    double e = dx * dx / 36.0 + dz * dz / 25.0 + (y - 1) * (y - 1) / 42.0;
                    if (e > 1 + (Noise.n3(cx + dx, y, cz + dz, 2.5, 7) - 0.5) * 0.3) continue;
                    c.set(cx + dx, y, cz + dz, Pal.of("stone", 4, "andesite", 3, "diorite", 2, "mossy_cobblestone", 1).pick(c.rnd));
                }
        // Gesicht zur Mitte (-z-Seite): Augenhöhlen und Maulhöhle
        for (int[] e : new int[][]{{-2, 4}, {-3, 4}, {-2, 5}, {-3, 5}, {2, 4}, {3, 4}, {2, 5}, {3, 5}})
            for (int dz = -5; dz <= -2; dz++) if (!c.isEmpty(cx + e[0], e[1], cz + dz)) { c.set(cx + e[0], e[1], cz + dz, "black_concrete"); break; }
        for (int dx = -1; dx <= 1; dx++)
            for (int y = 0; y <= 2; y++)
                for (int dz = -6; dz <= 1; dz++) c.clear(cx + dx, y, cz + dz);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -6; dz <= 1; dz++) c.set(cx + dx, -1, cz + dz, "sand");
        // Zähne
        c.set(cx - 1, 2, cz - 5, "pointed_dripstone[vertical_direction=down,thickness=tip]");
        c.set(cx + 1, 2, cz - 5, "pointed_dripstone[vertical_direction=down,thickness=tip]");
        // Schatz
        c.set(cx, 0, cz + 1, "chest[facing=north]");
        c.set(cx - 1, 0, cz + 1, "gold_block");
        c.set(cx + 1, 0, cz + 1, "raw_gold_block");
        c.set(cx + 1, 1, cz + 1, "gold_block");
        c.set(cx - 1, 0, cz, "lantern[hanging=false]");
        c.set(cx + 1, 0, cz - 2, "skeleton_skull[rotation=8]");
        Kit.bush(c, cx + 2, 8, cz + 1, "jungle_leaves", c.rnd);
    }

    /** Holzsteg auf Pfählen auf der Diagonale in die Lagune, mit Laterne und Ruderboot. */
    private void pier(Canvas c) {
        for (int k = 0; k <= 8; k++) {
            int x = 18 + k, z = 18 + k;
            for (int[] d : new int[][]{{0, 0}, {1, 0}, {0, -1}}) {
                c.set(x + d[0], -1 + 1, z + d[1], "spruce_slab[type=bottom]");
            }
            if (k % 3 == 0) { c.set(x, -1, z, "spruce_log[axis=y]"); c.set(x, -2, z, "spruce_log[axis=y]"); }
        }
        c.set(18, 1, 17, "spruce_fence");
        c.set(18, 2, 17, "lantern[hanging=false]");
        // Ruderboot (Blöcke) am Steg
        for (int k = 0; k < 4; k++) {
            c.set(15 + k, -1, 21 + k, k == 0 || k == 3 ? "spruce_slab[type=bottom]" : "spruce_planks");
            c.set(14 + k, -1, 21 + k, "spruce_slab[type=top]");
        }
    }

    private void beach(Canvas c) {
        palm(c, 30, 8, 7, -1);
        palm(c, 27, -16, 6, -1);
        palm(c, 10, -30, 8, 1);
        // Strandlager: Fässer, Kisten, Fackeln, Lagerfeuer
        c.set(28, 0, -4, "barrel[facing=up]");
        c.set(29, 0, -4, "barrel[facing=up]");
        c.set(28, 1, -4, "barrel[facing=up]");
        c.set(26, 0, 13, "campfire[lit=true]");
        c.set(25, 0, 13, "stripped_oak_log[axis=z]");
        c.set(24, 0, -21, "chest[facing=west]");
        c.set(24, 0, -22, "gold_block");
        Kit.lampPost(c, 26, 0, 3, 2, "bamboo_fence", false);
        Kit.lampPost(c, 26, 0, -3, 2, "bamboo_fence", false);
    }

    private void palm(Canvas c, int x, int z, int h, int lean) {
        int px = x, py = 0;
        for (int y = 0; y < h; y++) {
            if (y > h / 2 && y % 2 == 0) px += lean;
            c.set(px, y, z, "jungle_log[axis=y]");
            py = y;
        }
        int ty = py + 1;
        c.set(px, ty, z, "jungle_leaves[persistent=true]");
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}})
            for (int k = 1; k <= 3; k++) c.set(px + d[0] * k, ty - (k == 3 ? 1 : 0), z + d[1] * k, "jungle_leaves[persistent=true]");
        c.set(px + 1, ty - 1, z, "cocoa[age=2,facing=west]");
    }

    private void backdrop(Canvas c, long seed) {
        for (int i = 0; i < 60; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 38 + c.rnd.nextDouble() * 12;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) palm(c, x, z, 6 + c.rnd.nextInt(4), c.rnd.nextBoolean() ? 1 : -1);
            else if (i % 3 == 1) Kit.bush(c, x, t + 1, z, "jungle_leaves", c.rnd);
        }
        // Leuchtturm auf der Klippe
        int lx = 40, lz = -26, t = c.top(lx, lz, -3, 40);
        if (t != Integer.MIN_VALUE) {
            for (int y = 1; y <= 16; y++)
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) c.set(lx + dx, t + y, lz + dz, (y / 3) % 2 == 0 ? "white_concrete" : "red_concrete");
            c.set(lx, t + 17, lz, "sea_lantern");
            c.fill(lx - 1, t + 18, lz - 1, lx + 1, t + 18, lz + 1, Pal.of("red_concrete"));
        }
        Kit.scatter(c, -52, -52, 52, 52, -2, 30, n -> n.equals("grass_block"), 0.3, Pal.of("short_grass", 5, "fern", 2, "tall:tall_grass", 1));
    }
}
