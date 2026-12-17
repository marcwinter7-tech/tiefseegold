package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Blocks;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Lobby: schwebende Insel mit Brunnenplatz, Kirschgärten, Händlerstand, Altar der Mutationen,
 * Ruhmeshalle und einem Arenator mit Aussichtsbalkon.
 */
public final class Lobby extends ArenaDesign {

    @Override public String id() { return "lobby"; }
    @Override public String displayName() { return "Lobby"; }
    @Override public String description() { return "Schwebende Insel zwischen den Runden – Händler, Altar der Mutationen, Ruhmeshalle."; }
    @Override public String icon() { return "CHERRY_SAPLING"; }
    @Override public int playRadius() { return 30; }
    @Override public long time() { return 10500; }
    @Override public String biome() { return "cherry_grove"; }
    @Override public int[] skyColors() { return new int[]{0x5D8CE0, 0xF7C9B8}; }

    private static final Pal PAVE = Pal.of("stone_bricks", 6, "polished_andesite", 3, "mossy_stone_bricks", 2,
            "cracked_stone_bricks", 1, "andesite", 1);
    private static final Pal PATH = Pal.of("dirt_path", 5, "gravel", 1, "coarse_dirt", 1, "packed_mud", 1);

    @Override
    protected void build(Canvas c) {
        island(c);
        plaza(c);
        fountain(c);
        paths(c);
        shop(c);
        altar(c);
        hallOfFame(c);
        arenaGate(c);
        gardens(c);
        perimeter(c);
        islets(c);
        museum(c);
        c.mark("spawn", 0, 0, 8);
    }

    private void island(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 33, (x, z) -> {
            double a = Math.atan2(z, x), d = Math.sqrt(x * x + z * z);
            double edge = 30.5 + 2.5 * Noise.n2(Math.cos(a) * 3 + 5, Math.sin(a) * 3 + 5, 1.2, seed);
            if (d > edge) return Integer.MIN_VALUE;
            return -1;
        }, 3, (x, y, z, depth, top) -> depth == 0 ? (Noise.rand(x, 0, z, 3) < 0.85 ? "grass_block" : "moss_block")
                : depth < 3 ? "dirt" : "stone");
        Kit.underside(c, 33.5, -3, 38, Pal.of("stone", 6, "andesite", 3, "tuff", 2, "dirt", 3, "mossy_cobblestone", 1,
                "calcite", 1, "copper_ore", 1, "iron_ore", 1, "moss_block", 1), seed + 5);
        Kit.danglers(c, -34, -34, 34, 34, -45, -3, 0.12, "roots");
        Kit.danglers(c, -34, -34, 34, 34, -45, -4, 0.06, "vines");
        // Wasserfälle über die Inselkante
        int[][] falls = {{-27, 12}, {22, -19}};
        for (int[] f : falls) {
            double a = Math.atan2(f[1], f[0]);
            for (int w = -1; w <= 1; w++) {
                int px = f[0] + (int) Math.round(-Math.sin(a) * w), pz = f[1] + (int) Math.round(Math.cos(a) * w);
                // Bachlauf im Gras
                for (int k = 0; k < 6; k++) {
                    int qx = (int) Math.round(px - Math.cos(a) * k), qz = (int) Math.round(pz - Math.sin(a) * k);
                    c.set(qx, -1, qz, "water");
                    c.set(qx, -2, qz, "gravel");
                }
                // Fall außen an der Insel hinunter
                int ox = (int) Math.round(px + Math.cos(a) * 1), oz = (int) Math.round(pz + Math.sin(a) * 1);
                for (int k = 2; k < 14; k++) {
                    int qx = (int) Math.round(px + Math.cos(a) * k), qz = (int) Math.round(pz + Math.sin(a) * k);
                    if (c.top(qx, qz, -60, 0) == Integer.MIN_VALUE) { ox = qx; oz = qz; break; }
                }
                c.set(ox, -1, oz, "water");
                for (int y = -2; y >= -40; y--) c.set(ox, y, oz, "water[level=8]");
            }
        }
    }

    private void plaza(Canvas c) {
        for (int x = -11; x <= 11; x++)
            for (int z = -11; z <= 11; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 11.3) continue;
                String s;
                if (d > 10.4) s = "polished_andesite";
                else if (d > 9.5) s = "chiseled_stone_bricks";
                else if (Math.abs(d - 6.5) < 0.6) s = "polished_deepslate";
                else s = PAVE.pick(c.rnd);
                c.set(x, -1, z, s);
            }
        // Bänke und Laternen am Platzrand (zwischen den Wegen)
        c.rot4(() -> {
            for (int[] b : new int[][]{{8, 5}, {5, 8}}) {
                String f = b[0] > b[1] ? "west" : "north";
                c.set(b[0], 0, b[1], stairs("spruce_stairs", f, false));
                int ex = b[0] > b[1] ? 0 : 1, ez = b[0] > b[1] ? 1 : 0;
                c.set(b[0] + ex, 0, b[1] + ez, stairs("spruce_stairs", f, false));
                c.set(b[0] - ex, 0, b[1] - ez, "spruce_trapdoor[facing=" + (ex == 1 ? "west" : "north") + ",half=bottom,open=true]");
                c.set(b[0] + 2 * ex, 0, b[1] + 2 * ez, "spruce_trapdoor[facing=" + (ex == 1 ? "east" : "south") + ",half=bottom,open=true]");
            }
            Kit.lampPost(c, 9, 0, 9, 3, "spruce_fence", false);
            c.set(9, 0, 8, "potted_red_tulip");
            c.set(8, 0, 9, "potted_allium");
        });
    }

    private void fountain(Canvas c) {
        // Becken
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 4.4) continue;
                if (d > 3.5) { c.set(x, 0, z, "stone_bricks"); c.set(x, 1, z, "stone_brick_slab[type=bottom]"); c.set(x, -1, z, "stone_bricks"); }
                else { c.set(x, -2, z, "prismarine_bricks"); c.set(x, -1, z, "water"); c.set(x, 0, z, "water"); }
            }
        c.set(0, -2, 0, "sea_lantern");
        c.set(2, -2, 2, "sea_lantern"); c.set(-2, -2, -2, "sea_lantern");
        c.set(2, -2, -2, "sea_lantern"); c.set(-2, -2, 2, "sea_lantern");
        // Säule mit oberer Schale
        for (int y = -1; y <= 3; y++) c.set(0, y, 0, y == 1 ? "chiseled_stone_bricks" : "stone_brick_wall");
        c.set(0, 4, 0, "chiseled_stone_bricks");
        c.rot4(() -> {
            c.set(1, 4, 0, stairs("stone_brick_stairs", "west", true));
            c.set(1, 4, 1, stairs("stone_brick_stairs", "west", true));
            c.set(0, 5, 1, "stone_brick_slab[type=bottom]");
            c.set(1, 5, 1, "stone_brick_slab[type=bottom]");
            // Wasserstrahlen in das Becken
            c.set(2, 4, 0, "water");
            for (int y = 1; y <= 3; y++) c.set(2, y, 0, "water[level=8]");
            c.set(3, 1, 3, "lily_pad");
        });
        c.set(0, 5, 0, "water");
        c.set(0, 6, 0, "light_blue_stained_glass");
        c.set(1, 0, -3, "lily_pad"); c.set(-2, 0, 1, "lily_pad");
        c.set(-1, -1, 2, "sea_pickle[pickles=3,waterlogged=true]");
        c.set(2, -1, -1, "seagrass");
    }

    private void paths(Canvas c) {
        c.rot4(() -> {
            for (int x = 11; x <= 22; x++)
                for (int z = -1; z <= 1; z++) c.set(x, -1, z, PATH.pick(c.rnd));
            for (int x = 13; x <= 21; x += 4) {
                c.set(x, 0, 2, "spruce_fence");
                c.set(x, 1, 2, "lantern[hanging=false]");
            }
        });
    }

    // ------------------------------------------------------------------ Händlerstand (Norden)

    private void shop(Canvas c) {
        int z0 = -21;
        // Plattform
        c.fill(-6, -1, z0 - 3, 6, -1, z0 + 3, Pal.of("spruce_planks", 4, "stripped_spruce_wood", 1));
        // Pfosten
        for (int[] p : new int[][]{{-5, z0 - 2}, {5, z0 - 2}, {-5, z0 + 2}, {5, z0 + 2}})
            for (int y = 0; y <= 3; y++) c.set(p[0], y, p[1], "spruce_log[axis=y]");
        // Markise: rot-weiß gestreift, nach vorne abfallend
        for (int x = -6; x <= 6; x++) {
            String wool = (x & 1) == 0 ? "red_wool" : "white_wool";
            String carpet = (x & 1) == 0 ? "red_carpet" : "white_carpet";
            c.set(x, 4, z0 - 2, wool);
            c.set(x, 4, z0 - 1, wool);
            c.set(x, 4, z0, wool);
            c.set(x, 3, z0 + 1, wool);
            c.set(x, 3, z0 + 2, wool);
            c.set(x, 3, z0 + 3, carpet);
            c.set(x, 5, z0 - 2, "spruce_slab[type=bottom]");
        }
        // Theke mit Waren
        for (int x = -4; x <= 4; x++) {
            c.set(x, 0, z0 + 1, x == 0 ? "spruce_planks" : "barrel[facing=up]");
            c.set(x, 1, z0 + 1, "spruce_slab[type=bottom]");
        }
        c.set(-3, 2, z0 + 1, "potted_flowering_azalea_bush");
        c.set(3, 2, z0 + 1, "decorated_pot");
        c.set(-1, 2, z0 + 1, "lantern[hanging=false]");
        c.set(1, 2, z0 + 1, "emerald_block");
        c.mark("item_shop", 0, 2, z0 + 1);
        c.mark("text_shop", 0, 6, z0 + 1);
        // Rückwand mit Regalen und Fässern
        for (int x = -4; x <= 4; x++) {
            c.set(x, 0, z0 - 2, "chiseled_bookshelf[facing=south]");
            c.set(x, 1, z0 - 2, (x & 1) == 0 ? "barrel[facing=south]" : "bookshelf");
            c.set(x, 2, z0 - 2, "spruce_planks");
            c.set(x, 3, z0 - 2, "spruce_planks");
        }
        c.set(-2, 0, z0 - 1, "chest[facing=south]");
        c.set(2, 0, z0 - 1, "crafting_table");
        c.set(3, 0, z0 - 1, "smithing_table");
        c.set(-4, 0, z0 - 1, "anvil[facing=east]");
        Kit.hangLantern(c, -3, 3, z0, 1, false);
        Kit.hangLantern(c, 3, 3, z0, 1, false);
        c.set(-6, 0, z0 + 3, "hay_block[axis=x]");
        c.set(-6, 1, z0 + 3, "pumpkin");
        c.set(6, 0, z0 + 3, "composter[level=0]");
        c.set(6, 0, z0 + 2, "barrel[facing=up]");
        c.set(7, 0, z0, "melon");
        c.set(-7, 0, z0 - 1, "barrel[facing=up]");
        c.set(-7, 1, z0 - 1, "potted_poppy");
    }

    // ------------------------------------------------------------------ Altar der Mutationen (Osten)

    private void altar(Canvas c) {
        int x0 = 22;
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 5.4) continue;
                c.set(x0 + x, -1, z, d > 4.4 ? "polished_deepslate" : d > 3.4 ? "amethyst_block" : (x + z & 1) == 0 ? "purpur_block" : "calcite");
                if (d <= 3.4 && d > 2.4) c.set(x0 + x, 0, z, "smooth_quartz_slab[type=bottom]");
            }
        c.set(x0, 0, 0, "crying_obsidian");
        c.set(x0, 1, 0, "enchanting_table");
        c.mark("item_altar", x0, 2, 0);
        c.mark("text_altar", x0, 5, 0);
        // vier Kristallsäulen
        for (int[] p : new int[][]{{3, 3}, {3, -3}, {-3, 3}, {-3, -3}}) {
            int px = x0 + p[0], pz = p[1];
            c.set(px, 0, pz, "polished_blackstone_bricks");
            c.set(px, 1, pz, "amethyst_block");
            c.set(px, 2, pz, "budding_amethyst");
            c.set(px, 3, pz, "amethyst_cluster[facing=up]");
            c.set(px + Integer.signum(p[0]), 0, pz, "amethyst_cluster[facing=up]");
            c.set(px, 0, pz + Integer.signum(p[1]), "large_amethyst_bud[facing=up]");
        }
        c.set(x0 - 1, 0, 2, Kit.candle("purple", 3));
        c.set(x0 + 1, 0, -2, Kit.candle("magenta", 2));
        c.set(x0 + 2, 0, 1, Kit.candle("white", 4));
        c.set(x0 - 2, 0, -1, Kit.candle("purple", 1));
        // Bogen dahinter mit Bannern
        for (int z = -3; z <= 3; z++) {
            c.set(x0 + 6, 0, z, "polished_blackstone_bricks");
            if (Math.abs(z) == 3) for (int y = 1; y <= 5; y++) c.set(x0 + 6, y, z, "polished_blackstone_bricks");
        }
        for (int z = -3; z <= 3; z++) c.set(x0 + 6, 6, z, "chiseled_polished_blackstone");
        c.set(x0 + 6, 5, -2, stairs("polished_blackstone_brick_stairs", "south", true));
        c.set(x0 + 6, 5, 2, stairs("polished_blackstone_brick_stairs", "north", true));
        c.set(x0 + 5, 5, -1, "purple_wall_banner[facing=west]");
        c.set(x0 + 5, 5, 1, "purple_wall_banner[facing=west]");
        c.set(x0 + 6, 7, 0, "end_rod[facing=up]");
        c.set(x0 + 6, 5, 0, "purple_stained_glass");
        c.set(x0 + 6, 4, 0, "purple_stained_glass");
        Kit.hangLantern(c, x0 + 6, 5, 0, 0, true);
    }

    // ------------------------------------------------------------------ Ruhmeshalle (Westen)

    private void hallOfFame(Canvas c) {
        int x0 = -22;
        c.fill(x0 - 4, -1, -6, x0 + 4, -1, 6, Pal.of("polished_andesite", 3, "smooth_stone", 2, "stone_bricks", 1));
        // Siegerpodest 2-1-3
        c.fill(x0 - 1, 0, -1, x0 + 1, 2, 1, "gold_block");
        c.fill(x0 - 1, 0, -4, x0 + 1, 1, -2, "iron_block");
        c.fill(x0 - 1, 0, 2, x0 + 1, 0, 4, "copper_block");
        c.set(x0 + 2, 0, 0, stairs("quartz_stairs", "west", false));
        c.set(x0 + 2, 1, 0, "air");
        c.set(x0 - 1, 3, 0, "skeleton_skull[rotation=4]");
        c.set(x0 - 1, 2, -3, "skeleton_skull[rotation=4]");
        c.set(x0 - 1, 1, 3, "wither_skeleton_skull[rotation=4]");
        // Säulengang mit Bannern dahinter
        for (int z = -6; z <= 6; z += 3) {
            for (int y = 0; y <= 5; y++) c.set(x0 - 4, y, z, y == 0 || y == 5 ? "chiseled_quartz_block" : "quartz_pillar[axis=y]");
        }
        for (int z = -6; z <= 6; z++) {
            c.set(x0 - 4, 6, z, "smooth_quartz");
            c.set(x0 - 3, 6, z, stairs("quartz_stairs", "east", true));
            c.set(x0 - 5, 6, z, stairs("quartz_stairs", "west", true));
            if (z % 3 != 0) for (int y = 0; y <= 5; y++) c.set(x0 - 5, y, z, "white_terracotta");
        }
        String[] banners = {"yellow", "light_gray", "orange", "red"};
        int i = 0;
        for (int z = -5; z <= 5; z += 3) {
            c.set(x0 - 4, 5, z, banners[i++ % banners.length] + "_wall_banner[facing=east]");
            c.set(x0 - 4, 4, z + 1, "lantern[hanging=true]");
        }
        c.mark("text_ruhm", x0, 5, 0);
        // Lorbeer (Büsche) an den Seiten
        Kit.bush(c, x0 + 3, 0, -6, "azalea_leaves", c.rnd);
        Kit.bush(c, x0 + 3, 0, 6, "azalea_leaves", c.rnd);
    }

    // ------------------------------------------------------------------ Arenator (Süden) mit Aussichtsbalkon

    private void arenaGate(Canvas c) {
        int z0 = 22;
        // Torbogen aus Schwarzstein mit Feuerbecken
        for (int x : new int[]{-4, 4}) {
            c.fill(x - 1, 0, z0 - 1, x + 1, 0, z0 + 1, "polished_blackstone_bricks");
            for (int y = 1; y <= 6; y++) c.set(x, y, z0, y % 3 == 0 ? "chiseled_polished_blackstone" : "polished_blackstone_bricks");
            c.set(x, 7, z0, "polished_blackstone_bricks");
            c.set(x, 8, z0, "campfire[lit=true]");
            c.set(x, 1, z0 - 1, "red_wall_banner[facing=north]");
        }
        for (int x = -3; x <= 3; x++) {
            int y = 7 + (Math.abs(x) <= 1 ? 1 : 0);
            c.set(x, y, z0, "polished_blackstone_bricks");
            c.set(x, y - 1, z0, Math.abs(x) <= 1 ? "polished_blackstone_bricks" : stairs("polished_blackstone_brick_stairs", x < 0 ? "east" : "west", true));
        }
        c.set(0, 9, z0, "gilded_blackstone");
        c.set(0, 7, z0 - 1, "red_wall_banner[facing=north]");
        Kit.hangLantern(c, 0, 6, z0, 1, false);
        c.mark("text_arena", 0, 11, z0);
        // Balkon über der Kante
        for (int x = -5; x <= 5; x++)
            for (int z = z0 + 1; z <= z0 + 11; z++) {
                double d = Math.sqrt(x * x + (z - z0 - 4) * (z - z0 - 4));
                if (d > 6.3 && z > z0 + 4) continue;
                c.set(x, -1, z, ((x + z) & 1) == 0 ? "polished_blackstone_bricks" : "polished_basalt[axis=y]");
                c.set(x, -2, z, "polished_blackstone");
            }
        for (int x = -6; x <= 6; x++)
            for (int z = z0 + 1; z <= z0 + 12; z++) {
                double d = Math.sqrt(x * x + (z - z0 - 4) * (z - z0 - 4));
                boolean in = !(d > 6.3 && z > z0 + 4) && Math.abs(x) <= 5;
                if (in) continue;
                // Brüstung um den Balkon
                boolean neighbor = false;
                for (int[] dd : Kit.DIR) {
                    int nx = x + dd[0], nz = z + dd[1];
                    double nd = Math.sqrt(nx * nx + (nz - z0 - 4) * (nz - z0 - 4));
                    if (!(nd > 6.3 && nz > z0 + 4) && Math.abs(nx) <= 5 && nz >= z0 + 1 && nz <= z0 + 11) neighbor = true;
                }
                if (neighbor) { c.set(x, -1, z, "polished_blackstone"); c.set(x, 0, z, "blackstone_wall"); }
            }
        // Balkon-Konsolen
        for (int x = -4; x <= 4; x += 4)
            for (int k = 0; k < 4; k++) c.set(x, -3 - k, z0 + 2 + k * 2, "polished_blackstone_bricks");
        c.set(-5, 1, z0 + 10, "lantern[hanging=false]");
        c.set(5, 1, z0 + 10, "lantern[hanging=false]");
    }

    // ------------------------------------------------------------------ Gärten

    private void gardens(Canvas c) {
        // Kirschbäume in den vier Zwischenräumen
        int[][] trees = {{15, 13}, {-14, 15}, {-16, -13}, {19, -11}, {24, 10}, {-9, 25}, {-25, -6}, {9, -26}, {20, 20}, {-20, -21}};
        for (int[] t : trees) {
            if (Math.abs(t[0]) <= 2 || Math.abs(t[1]) <= 2) continue;
            Kit.bigTree(c, t[0], 0, t[1], 5 + c.rnd.nextInt(2), "cherry_log", "cherry_wood", "cherry_leaves", c.rnd, 3.2);
        }
        // Blumenbeete mit Einfassung
        c.rot4(() -> {
            for (int x = 13; x <= 17; x++)
                for (int z = 5; z <= 7; z++) {
                    boolean rim = x == 13 || x == 17 || z == 5 || z == 7;
                    c.set(x, 0, z, rim ? "mossy_stone_brick_slab[type=bottom]" : null);
                    if (!rim) { c.set(x, -1, z, "rooted_dirt"); }
                }
            c.set(14, 0, 6, "pink_tulip"); c.set(15, 0, 6, "allium"); c.set(16, 0, 6, "white_tulip");
        });
        Kit.scatter(c, -32, -32, 32, 32, -2, -1, n -> n.equals("grass_block") || n.equals("moss_block") || n.equals("rooted_dirt"), 0.45,
                Pal.of("short_grass", 10, "pink_petals[facing=north,flower_amount=3]", 4, "pink_petals[facing=east,flower_amount=4]", 3,
                        "allium", 2, "azure_bluet", 2, "oxeye_daisy", 2, "lily_of_the_valley", 2, "tall:lilac", 1, "tall:peony", 1,
                        "tall:tall_grass", 2, "fern", 1, "cornflower", 1));
        // Teich mit Seerosen (Südwesten)
        for (int x = -16; x <= -10; x++)
            for (int z = 8; z <= 13; z++) {
                double d = Math.sqrt((x + 13) * (x + 13) + (z - 10.5) * (z - 10.5) * 1.4);
                if (d > 3.2) continue;
                c.set(x, -1, z, "water");
                c.set(x, -2, z, "clay");
                c.clear(x, 0, z);
                if (c.rnd.nextInt(4) == 0) c.set(x, 0, z, "lily_pad");
            }
        c.set(-13, -1, 10, "water");
        c.set(-12, -2, 11, "sea_lantern");
    }

    private void perimeter(Canvas c) {
        // niedrige Mauer an der Inselkante, damit niemand herunterfällt
        for (int x = -34; x <= 34; x++)
            for (int z = -34; z <= 34; z++) {
                if (z > 21 && Math.abs(x) <= 6) continue;  // Balkon
                if (c.isEmpty(x, -1, z)) continue;
                boolean edge = false;
                for (int[] d : Kit.DIR) if (c.top(x + d[0], z + d[1], -3, -1) == Integer.MIN_VALUE) edge = true;
                if (!edge) continue;
                String n = Blocks.name(c.get(x, -1, z));
                if (n.equals("water")) { c.set(x, 0, z, "iron_bars"); continue; }
                c.set(x, 0, z, Pal.of("stone_brick_wall", 3, "mossy_stone_brick_wall", 2).pick(c.rnd));
                if (Math.floorMod(x * 7 + z * 13, 11) == 0) {
                    c.set(x, 0, z, "stone_bricks");
                    c.set(x, 1, z, "lantern[hanging=false]");
                }
                c.clear(x, 1, z);
                if (Math.floorMod(x * 7 + z * 13, 11) == 0) c.set(x, 1, z, "lantern[hanging=false]");
            }
    }

    private void islets(Canvas c) {
        int[][] isl = {{44, 8, -16, 6}, {-38, 14, 30, 5}, {10, -12, 46, 4}, {-30, -6, -40, 5}, {34, 18, 34, 3}};
        for (int[] i : isl) {
            Kit.floatingIsland(c, i[0], i[1], i[2], i[3], i[3] * 2.2, Pal.of("grass_block", 4, "moss_block", 1),
                    Pal.of("dirt", 3, "coarse_dirt", 1), Pal.of("stone", 4, "andesite", 2, "tuff", 1, "dirt", 1), seed() + i[0]);
            if (i[3] >= 4) Kit.bigTree(c, i[0], i[1] + 1, i[2], 4, "cherry_log", "cherry_wood", "cherry_leaves", c.rnd, 2.6);
            else Kit.bush(c, i[0], i[1] + 1, i[2], "flowering_azalea_leaves", c.rnd);
        }
        Kit.danglers(c, -60, -60, 60, 60, -30, 25, 0.15, "roots");
    }

    // ------------------------------------------------------------------ Mutations-Museum (im Inselkern)

    static final int MX = 15, MZ = 11, FLOOR = -15, CEIL = -6;
    static final int SX = 13, SZ = -16;   // Wendeltreppe (Nordost)

    private void museum(Canvas c) {
        // Halle aushöhlen + Hülle (zwei Blöcke dick, außen Fels-Optik)
        for (int x = -MX - 2; x <= MX + 2; x++)
            for (int z = -MZ - 2; z <= MZ + 2; z++)
                for (int y = FLOOR - 1; y <= CEIL + 1; y++) {
                    boolean inside = Math.abs(x) < MX && Math.abs(z) < MZ && y > FLOOR && y < CEIL;
                    if (inside) { c.clear(x, y, z); continue; }
                    boolean wall = Math.abs(x) == MX || Math.abs(z) == MZ || y == FLOOR || y == CEIL;
                    if (wall) c.set(x, y, z, Pal.of("polished_deepslate", 3, "deepslate_bricks", 2, "deepslate_tiles", 1).pick(c.rnd));
                    else if (c.isEmpty(x, y, z)) c.set(x, y, z, Pal.of("deepslate", 3, "tuff", 2, "stone", 2).pick(c.rnd));
                }
        // Boden: Fliesen mit Goldlinie, roter Läufer in der Mitte
        for (int x = -MX + 1; x < MX; x++)
            for (int z = -MZ + 1; z < MZ; z++) {
                String f = ((x + z) & 1) == 0 ? "polished_deepslate" : "deepslate_tiles";
                if (Math.abs(z) == 1 || Math.abs(x) == 11 && Math.abs(z) < 9) f = "polished_blackstone_bricks";
                if (z == 0 && Math.abs(x) >= 7) f = "red_terracotta";
                c.set(x, FLOOR, z, f);
            }
        // Wände: Calcit-Paneele, Quarzpfeiler, Decke mit Lichtraster
        for (int x = -MX + 1; x < MX; x++)
            for (int y = FLOOR + 1; y < CEIL; y++) {
                boolean pillar = Math.floorMod(x, 6) == 0;
                for (int z : new int[]{-MZ, MZ}) c.set(x, y, z, pillar ? "quartz_pillar[axis=y]" : (y == FLOOR + 1 || y == CEIL - 1) ? "polished_deepslate" : "calcite");
            }
        for (int z = -MZ + 1; z < MZ; z++)
            for (int y = FLOOR + 1; y < CEIL; y++) {
                boolean pillar = Math.floorMod(z, 6) == 0;
                for (int x : new int[]{-MX, MX}) c.set(x, y, z, pillar ? "quartz_pillar[axis=y]" : (y == FLOOR + 1 || y == CEIL - 1) ? "polished_deepslate" : "calcite");
            }
        for (int x = -MX + 1; x < MX; x++)
            for (int z = -MZ + 1; z < MZ; z++)
                c.set(x, CEIL, z, Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 ? "sea_lantern" : "smooth_quartz");
        // Mitte: erhöhte Schaubühne für Secret (Glasvitrinen) und Verflucht (Käfige)
        for (int x = -6; x <= 6; x++)
            for (int z = -3; z <= 3; z++) c.set(x, FLOOR + 1, z, Math.abs(x) == 6 || Math.abs(z) == 3 ? "polished_blackstone_brick_slab[type=bottom]" : "chiseled_polished_blackstone");
        for (int x = -3; x <= 3; x += 2) {
            c.set(x, FLOOR + 2, -2, "quartz_bricks");
            for (int[] d : Kit.DIR) c.set(x + d[0], FLOOR + 3, -2 + d[1], "glass_pane");
            c.set(x, FLOOR + 4, -2, "glass");
            c.mark("museum_secret", x, FLOOR + 3, -2);
        }
        for (int x = -5; x <= 5; x += 2) {
            c.set(x, FLOOR + 2, 2, "polished_blackstone");
            for (int[] d : Kit.DIR) c.set(x + d[0], FLOOR + 3, 2 + d[1], "iron_bars");
            c.set(x, FLOOR + 4, 2, "polished_blackstone_slab[type=bottom]");
            c.mark("museum_cursed", x, FLOOR + 3, 2);
        }
        c.mark("text_museum_secret", 0, FLOOR + 6, -2);
        c.mark("text_museum_cursed", 0, FLOOR + 6, 2);
        // Ausstellungsreihen (Sockel), von innen nach außen: z = ±2 (außerhalb der Bühne), ±5, ±8
        int[][] rows = {{2, 8}, {-2, 8}, {5, -14}, {-5, -14}, {8, -14}, {-8, -14}};
        for (int[] r : rows) {
            int z = r[0];
            for (int x = -14; x <= 14; x += 2) {
                if (Math.abs(x) < Math.abs(r[1]) && r[1] > 0) continue;
                c.set(x, FLOOR + 1, z, "smooth_quartz_slab[type=bottom]");
                c.mark("museum_slot", x, FLOOR + 2, z);
            }
        }
        // Wandregale: Stirnseiten (x = ±MX) und Längsseiten (z = ±MZ), je zwei Ebenen
        for (int level : new int[]{FLOOR + 4, FLOOR + 7})
            for (int sx : new int[]{-1, 1}) {
                for (int z = -9; z <= 9; z += 2) {
                    c.set(sx * (MX - 1), level - 1, z, "dark_oak_slab[type=top]");
                    c.mark("museum_slot", sx * (MX - 1), level, z);
                }
            }
        for (int level : new int[]{FLOOR + 4, FLOOR + 7})
            for (int sz : new int[]{-1, 1})
                for (int x = -13; x <= 13; x += 2) {
                    if (sz < 0 && x >= 11) continue;   // Tür zur Wendeltreppe
                    c.set(x, level - 1, sz * (MZ - 1), "dark_oak_slab[type=top]");
                    c.mark("museum_slot", x, level, sz * (MZ - 1));
                }
        // Laternen an Ketten, Banner in Seltenheitsfarben
        for (int x = -12; x <= 12; x += 6)
            for (int z : new int[]{-6, 6}) Kit.hangLantern(c, x, CEIL - 1, z, 1, false);
        String[] banners = {"white", "lime", "blue", "purple", "orange", "red", "green", "light_blue"};
        for (int i = 0; i < banners.length; i++) {
            int x = -14 + i * 4;
            c.set(x, CEIL - 2, MZ - 1, banners[i] + "_wall_banner[facing=north]");
        }
        c.mark("text_museum_hall", 0, FLOOR + 8, 7);
        // Tür in der Nordwand zur Wendeltreppe
        for (int x = 11; x <= 14; x++)
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) c.clear(x, y, -MZ);
        for (int x = 11; x <= 14; x++) c.set(x, FLOOR + 4, -MZ, "chiseled_deepslate");
        // Gang von der Tür zur Wendeltreppe (mit Laternen)
        for (int x = 10; x <= 15; x++)
            for (int z = -MZ - 3; z <= -MZ; z++)
                for (int y = FLOOR; y <= FLOOR + 4; y++) {
                    boolean shell = x == 10 || x == 15 || y == FLOOR || y == FLOOR + 4;
                    if (z == -MZ && !shell) continue;
                    c.set(x, y, z, shell ? (y == FLOOR ? "polished_deepslate" : "deepslate_bricks") : "air");
                }
        c.set(13, FLOOR + 4, -MZ - 2, "deepslate_bricks");
        c.set(13, FLOOR + 3, -MZ - 2, "lantern[hanging=true]");
        spiral(c);
        // Eingangs-Pavillon oben
        for (int[] p : new int[][]{{SX - 3, SZ - 3}, {SX + 3, SZ - 3}, {SX - 3, SZ + 3}, {SX + 3, SZ + 3}})
            for (int y = 0; y <= 3; y++) c.set(p[0], y, p[1], y == 3 ? "chiseled_quartz_block" : "quartz_pillar[axis=y]");
        for (int x = SX - 4; x <= SX + 4; x++)
            for (int z = SZ - 4; z <= SZ + 4; z++) {
                int m = Math.max(Math.abs(x - SX), Math.abs(z - SZ));
                if (m == 4) c.set(x, 4, z, "polished_deepslate_slab[type=bottom]");
                else if (m == 3) c.set(x, 4, z, "polished_deepslate");
                else if (m == 2) c.set(x, 5, z, "polished_deepslate_slab[type=bottom]");
            }
        c.set(SX, 5, SZ, "amethyst_block");
        c.set(SX, 6, SZ, "amethyst_cluster[facing=up]");
        Kit.hangLantern(c, SX, 3, SZ, 0, true);
        c.mark("text_museum", SX, 7, SZ);
    }

    /** Wendeltreppe aus halben Stufen um eine Mittelsäule, von der Oberfläche bis zum Gang. */
    private void spiral(Canvas c) {
        // Schacht aushöhlen
        for (int x = SX - 3; x <= SX + 3; x++)
            for (int z = SZ - 3; z <= SZ + 3; z++) {
                double d = Math.sqrt((x - SX) * (x - SX) + (z - SZ) * (z - SZ));
                for (int y = FLOOR; y <= 3; y++) {
                    if (d <= 2.6) { if (y >= FLOOR + 1) c.clear(x, y, z); }
                    else if (d <= 3.6 && y < -1) c.set(x, y, z, Pal.of("deepslate_bricks", 3, "polished_deepslate", 1).pick(c.rnd));
                }
            }
        for (int y = FLOOR; y <= -1; y++) c.set(SX, y, SZ, y % 4 == 0 ? "sea_lantern" : "quartz_pillar[axis=y]");
        // Ring der Stufenpositionen (8 Plätze um die Säule)
        int[][] ring = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
        int[][] outer = {{2, 0}, {2, 1}, {1, 2}, {0, 2}, {-1, 2}, {-2, 1}, {-2, 0}, {-2, -1}, {-1, -2}, {0, -2}, {1, -2}, {2, -1}};
        // Oberkante -1 (Boden oben) bis FLOOR (Gangboden): je Schritt eine halbe Stufe tiefer, zwei Felder breit
        int steps = (-1 - FLOOR) * 2;
        for (int k = 0; k <= steps; k++) {
            double h = -1 - k * 0.5;
            int y = (int) Math.floor(h);
            boolean slab = h - y > 0.25;
            int[] a = ring[k % 8], b = outer[(k * 12 / 8) % 12];
            for (int[] p : new int[][]{a, b}) {
                int x = SX + p[0], z = SZ + p[1];
                c.set(x, y, z, "polished_deepslate");
                if (slab) c.set(x, y + 1, z, "polished_deepslate_slab[type=bottom]");
                for (int yy = y + (slab ? 2 : 1); yy <= y + 3; yy++) if (!(x == SX && z == SZ)) c.clear(x, yy, z);
            }
        }
        // Treppenfuß öffnet zum Gang (Süden, Richtung Halle)
        for (int x = SX - 2; x <= SX + 2; x++)
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) c.clear(x, y, SZ + 3);
        for (int x = SX - 2; x <= SX + 2; x++) c.set(x, FLOOR, SZ + 3, "polished_deepslate");
        // Fackeln im Schacht
        for (int y = -4; y >= FLOOR + 2; y -= 4) c.set(SX + 3, y, SZ, "soul_lantern[hanging=false]");
    }
}
