package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Zwergenmine: große unterirdische Halle. Holzgerüste auf mehreren Ebenen mit Rampen und Leitern, in der Mitte
 * ein Förderturm mit hängender Lore, Schienenring, leuchtende Erzadern, Schmiede, ein Lavafluss hinter Gittern
 * und eingestürzte Stollen.
 */
public final class Zwergenmine extends ArenaDesign {

    @Override public String id() { return "zwergenmine"; }
    @Override public String displayName() { return "Zwergenmine"; }
    @Override public String description() { return "Ein verlassenes Bergwerk – Gerüste, Goldadern und giftiges Grubengas."; }
    @Override public String icon() { return "IRON_PICKAXE"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "dripstone_caves"; }
    @Override public int[] skyColors() { return new int[]{0x120E0A, 0x3A2A1C}; }
    @Override public int minY() { return -2; }
    @Override public int maxY() { return 14; }
    @Override public String renderHints() { return "roof"; }

    private static final Pal FLOOR = Pal.of("stone", 4, "cobblestone", 2, "gravel", 2, "tuff", 2, "andesite", 2, "coarse_dirt", 1, "packed_mud", 1);
    private static final Pal WALL = Pal.of("stone", 6, "andesite", 2, "tuff", 2, "cobblestone", 1, "deepslate", 2);
    private static final Pal ORE = Pal.of("gold_ore", 3, "iron_ore", 3, "copper_ore", 2, "deepslate_diamond_ore", 1, "redstone_ore", 2,
            "deepslate_emerald_ore", 1, "coal_ore", 3, "deepslate_lapis_ore", 1);

    static double ceiling(double d) { return 6 + 13 * Math.sqrt(Math.max(0, 1 - (d / 41.0) * (d / 41.0))); }

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        for (int x = -44; x <= 44; x++)
            for (int z = -44; z <= 44; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 44) continue;
                int floorY = -1 + (d > 36 ? (int) Math.round((d - 36) * 0.9) : 0);
                if (d <= 40) {
                    c.set(x, floorY, z, d < 36.5 ? FLOOR.pick(c.rnd) : "stone");
                    c.set(x, floorY - 1, z, "stone");
                    c.set(x, floorY - 2, z, "deepslate");
                }
                int top = (int) Math.round(ceiling(Math.min(d, 40.9)) + Noise.n2(x, z, 5, seed) * 2);
                if (d > 40) top = floorY + 2;
                for (int k = 0; k < 3; k++) c.set(x, top + 1 + k, z, k == 0 ? (Noise.rand(x, top, z, 4) < 0.08 ? ORE.pick(c.rnd) : WALL.pick(c.rnd)) : "stone");
                if (d > 37) for (int y = floorY; y <= top + 1; y++)
                    c.set(x, y, z, Noise.n3(x, y, z, 3, seed + 2) > 0.8 ? ORE.pick(c.rnd) : WALL.pick(c.rnd));
            }
        Kit.underside(c, 45, -4, 34, Pal.of("stone", 5, "deepslate", 3, "tuff", 2, "andesite", 1), seed + 5);
        for (int x = -45; x <= 45; x++)
            for (int z = -45; z <= 45; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 45) continue;
                int t = c.top(x, z, -3, 50);
                if (t == Integer.MIN_VALUE) continue;
                int add = (int) Math.round(1 + Noise.f2(x, z, 6, seed + 9) * 4);
                for (int y = t + 1; y <= t + add; y++) c.set(x, y, z, Noise.rand(x, y, z, 1) < 0.6 ? "stone" : "andesite");
                c.set(x, t + add + 1, z, Noise.rand(x, 0, z, 2) < 0.7 ? "grass_block" : "coarse_dirt");
            }
        headframe(c);
        rails(c);
        c.rot4(() -> scaffold(c));
        c.rot4(() -> supports(c));
        c.rot2(() -> lavaRiver(c));
        c.rot2(() -> forge(c));
        c.rot4(() -> rubble(c));
        oreVeins(c);
        ceilingDeco(c, seed);
    }

    // ------------------------------------------------------------------ Mitte: Förderturm

    private void headframe(Canvas c) {
        // Plattform über dem Schacht (eine Stufe höher), Gitter in der Mitte
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                c.set(x, 0, z, m == 5 ? "spruce_slab[type=bottom]" : m <= 1 ? "iron_trapdoor[facing=north,half=top,open=false]" : "spruce_planks");
            }
        c.set(0, 0, 0, "spruce_planks");
        // vier Beine, oben Querbalken und Seilrad
        int top = 11;
        for (int[] l : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            for (int y = 1; y <= top; y++) {
                int ix = l[0] - Integer.signum(l[0]) * (y * 2 / top), iz = l[1] - Integer.signum(l[1]) * (y * 2 / top);
                c.set(ix, y, iz, "stripped_spruce_log[axis=y]");
            }
        }
        for (int t = -2; t <= 2; t++) {
            c.set(t, top + 1, -2, "spruce_log[axis=x]");
            c.set(t, top + 1, 2, "spruce_log[axis=x]");
            c.set(-2, top + 1, t, "spruce_log[axis=z]");
            c.set(2, top + 1, t, "spruce_log[axis=z]");
        }
        // Seilrad (Ring) senkrecht
        for (int a = 0; a < 16; a++) {
            double ang = Math.PI * 2 * a / 16;
            c.set((int) Math.round(Math.cos(ang) * 2.4), top + 3 + (int) Math.round(Math.sin(ang) * 2.4), 0, "polished_blackstone");
        }
        c.set(0, top + 3, 0, "iron_block");
        // Kette mit Erzlore
        for (int y = 6; y <= top; y++) c.set(0, y, 1, "iron_chain[axis=y]");
        c.fill(-1, 4, 0, 1, 5, 2, Pal.of("spruce_planks"));
        c.set(0, 5, 1, "raw_gold_block");
        c.set(-1, 6, 1, "raw_iron_block");
        c.set(1, 6, 1, "coal_block");
        c.set(0, 6, 1, "raw_copper_block");
        Kit.hangLantern(c, 3, top, 0, 3, false);
        Kit.hangLantern(c, -3, top, 0, 3, false);
        c.rot4(() -> {
            c.set(6, 0, 0, stairs("spruce_stairs", "west", false));
            c.set(6, 0, 1, stairs("spruce_stairs", "west", false));
            c.set(6, 0, -1, stairs("spruce_stairs", "west", false));
        });
    }

    /** Schienenring um den Förderturm. */
    private void rails(Canvas c) {
        for (int x = -15; x <= 15; x++)
            for (int z = -15; z <= 15; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - 13) > 0.5) continue;
                c.set(x, -1, z, "gravel");
                c.set(x, 0, z, (x + z) % 5 == 0 ? "powered_rail[powered=true,shape=north_south]".replace("north_south", Math.abs(x) > Math.abs(z) ? "north_south" : "east_west") : "rail");
            }
    }

    // ------------------------------------------------------------------ Gerüste

    /** Gerüst-Ebene im Viertel (+x,+z): Plattform auf Pfosten, Rampe und Leiter, Geländer. */
    private void scaffold(Canvas c) {
        int h = 2 + Math.floorMod(c.rotation(), 2);   // Ebene 2 oder 3 hoch
        for (int x = 17; x <= 30; x++)
            for (int z = 8; z <= 24; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                if (d < 22 || d > 32 || deg < 22 || deg > 62) continue;
                boolean rim = d < 23 || d > 31 || deg < 24 || deg > 60;
                c.set(x, h, z, "spruce_planks");
                if ((x + z) % 4 == 0) for (int y = 0; y < h; y++) c.set(x, y, z, "stripped_oak_log[axis=y]");
                if (rim && (x + z) % 2 == 0) c.set(x, h + 1, z, "oak_fence");
            }
        // Rampe hinauf (zur Mitte zeigend)
        int rx = 21, rz = 15;
        for (int k = 0; k < h; k++) {
            c.set(rx - k, k, rz, stairs("spruce_stairs", "east", false));
            c.set(rx - k, k, rz + 1, stairs("spruce_stairs", "east", false));
            if (k > 0) { c.set(rx - k, k - 1, rz, "spruce_planks"); c.set(rx - k, k - 1, rz + 1, "spruce_planks"); }
        }
        c.clear(rx + 1, h + 1, rz); c.clear(rx + 1, h + 1, rz + 1);
        // Leiter auf der anderen Seite
        for (int y = 0; y <= h; y++) c.set(28, y, 8 + 3, "ladder[facing=south]");
        // Werkzeug und Kisten oben
        c.set(26, h + 1, 18, "barrel[facing=up]");
        c.set(27, h + 1, 18, "chest[facing=west]");
        c.set(25, h + 1, 20, "lantern[hanging=false]");
        c.mark("erz", 30, h + 1, 16);
    }

    /** Stützbalken-Joch (Stollenausbau) entlang der Achse +x. */
    private void supports(Canvas c) {
        for (int x : new int[]{17, 22, 27}) {
            for (int y = 0; y <= 3; y++) { c.set(x, y, -3, "oak_log[axis=y]"); c.set(x, y, 3, "oak_log[axis=y]"); }
            for (int z = -3; z <= 3; z++) c.set(x, 4, z, "oak_log[axis=z]");
            c.set(x, 3, -2, "oak_fence");
            c.set(x, 3, 2, "oak_fence");
            Kit.hangLantern(c, x, 3, 0, 0, false);
        }
        // ein eingestürztes Joch
        c.set(27, 4, 0, "air");
        c.set(27, 0, 1, "oak_log[axis=x]");
        c.set(28, 0, 1, "oak_log[axis=x]");
        c.set(27, 0, -1, "gravel");
    }

    /** Lavafluss nahe der Wand hinter Eisengittern. */
    private void lavaRiver(Canvas c) {
        for (int x = -36; x <= 36; x++)
            for (int z = 26; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - 34.3) > 1.0 || Math.abs(x) > 14) continue;
                c.set(x, -1, z, "lava");
                c.set(x, -2, z, "magma_block");
            }
        for (int x = -14; x <= 14; x++) {
            int z = (int) Math.round(Math.sqrt(32.6 * 32.6 - x * x));
            c.set(x, 0, z, "iron_bars");
            c.set(x, 1, z, x % 3 == 0 ? "iron_bars" : "air");
            c.set(x, -1, z, "polished_andesite");
        }
    }

    /** Schmiede: Öfen, Amboss, Werkbank, Kisten, Fässer. */
    private void forge(Canvas c) {
        int x = -27, z = 8;
        c.fill(x - 2, -1, z - 3, x + 2, -1, z + 3, Pal.of("polished_andesite", 2, "stone_bricks", 1));
        c.set(x - 2, 0, z - 2, "blast_furnace[facing=east,lit=true]");
        c.set(x - 2, 0, z - 1, "furnace[facing=east,lit=true]");
        c.set(x - 2, 1, z - 2, "stone_bricks");
        c.set(x - 2, 1, z - 1, "stone_bricks");
        c.set(x - 2, 2, z - 2, "campfire[lit=true]");
        c.set(x, 0, z, "anvil[facing=north]");
        c.set(x - 2, 0, z + 1, "smithing_table");
        c.set(x - 2, 0, z + 2, "crafting_table");
        c.set(x + 1, 0, z + 3, "barrel[facing=up]");
        c.set(x + 2, 0, z + 3, "chest[facing=north]");
        c.set(x + 2, 0, z - 3, "grindstone[face=floor,facing=north]");
        c.set(x - 1, 0, z - 3, "lava_cauldron");
        Kit.lampPost(c, x + 2, 0, z, 2, "oak_fence", false);
    }

    /** Geröllhaufen und eingestürzte Stollenmündung als Deckung. */
    private void rubble(Canvas c) {
        Kit.boulder(c, 19, 0, -12, 1.6, Pal.of("gravel", 3, "cobblestone", 3, "stone", 2, "tuff", 1), 11);
        Kit.boulder(c, 9, 0, -22, 1.3, Pal.of("cobblestone", 2, "gravel", 2, "andesite", 1), 12);
        c.set(10, 0, -20, "oak_log[axis=z]");
        c.set(10, 0, -19, "oak_log[axis=z]");
        c.set(18, 0, -10, "rail");
        c.set(17, 0, -10, "chest");
    }

    private void oreVeins(Canvas c) {
        // glitzernde Goldadern in kleinen Felsen (Marker für das Ereignis "Goldader")
        int[][] v = {{-14, -24}, {24, -20}, {-30, -14}, {6, 28}, {-20, 24}, {14, 6}};
        for (int[] p : v) {
            Kit.boulder(c, p[0], 0, p[1], 1.1, Pal.of("stone", 2, "gold_ore", 2, "raw_gold_block", 1), p[0] * 31L + p[1]);
            c.setIfEmpty(p[0] + 1, 0, p[1], "glow_lichen[down=true]");
            c.mark("erz", p[0] + 2, 0, p[1]);
        }
    }

    private void ceilingDeco(Canvas c, long seed) {
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 35) continue;
                int under = Integer.MIN_VALUE;
                for (int y = 4; y <= 24; y++) if (!c.isEmpty(x, y, z) && c.isEmpty(x, y - 1, z)) { under = y; break; }
                if (under == Integer.MIN_VALUE || under < 13) continue;
                double r = Noise.rand(x, 5, z, seed);
                if (r < 0.05) {
                    int len = 1 + (int) (Noise.rand(x, 6, z, 1) * 3);
                    for (int i = 1; i <= len; i++)
                        c.set(x, under - i, z, "pointed_dripstone[vertical_direction=down,thickness=" + (i == len ? "tip" : i == len - 1 ? "frustum" : "middle") + "]");
                } else if (r < 0.07) c.set(x, under - 1, z, "glow_lichen[up=true]");
                if (Math.floorMod(x, 9) == 0 && Math.floorMod(z, 9) == 0 && d > 7) {
                    int len = Math.max(2, under - 8);
                    for (int i = 1; i <= len; i++) c.set(x, under - i, z, "iron_chain[axis=y]");
                    c.set(x, under - len - 1, z, "lantern[hanging=true]");
                }
            }
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("gravel") || n.equals("cobblestone") || n.equals("coarse_dirt"), 0.03,
                Pal.of("brown_mushroom", 2, "cobweb", 1, "pointed_dripstone[vertical_direction=up,thickness=tip]", 2));
    }
}
