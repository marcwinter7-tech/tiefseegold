package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Friedhof: verlassener Friedhof bei Nacht und Regen. Grabhügel mit Grabsteinen, offene Gräber, Kapellenruinen,
 * Grüfte, tote Bleich-Eichen und eine bröckelnde Friedhofsmauer. Zombie-Figuren (Marker "zombie") stellt das
 * Plugin beim Rundenstart als Rüstungsständer auf.
 */
public final class Friedhof extends ArenaDesign {

    @Override public String id() { return "friedhof"; }
    @Override public String displayName() { return "Friedhof"; }
    @Override public String description() { return "Ein verlassener Friedhof im Regen – zwischen den Gräbern stehen sie und warten."; }
    @Override public String icon() { return "ZOMBIE_HEAD"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String weather() { return "downfall"; }
    @Override public String biome() { return "pale_garden"; }
    @Override public int[] skyColors() { return new int[]{0x07080B, 0x2A2F36}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    private static final Pal GROUND = Pal.of("grass_block", 5, "podzol", 3, "coarse_dirt", 3, "pale_moss_block", 2, "mud", 1, "rooted_dirt", 1);
    private static final Pal STONE = Pal.of("stone_bricks", 4, "mossy_stone_bricks", 3, "cracked_stone_bricks", 2, "cobblestone", 1,
            "mossy_cobblestone", 1);
    private static final String MOSS = "pale_moss_carpet[bottom=true,east=none,north=none,south=none,west=none]";

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1;
            double n = Noise.f2(Math.cos(a) * 30 + 6, Math.sin(a) * 30 + 6, 8, seed);
            double rise = Math.min(1, (d - 36) / 5.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (3 + n * 12));
        }, 3, (x, y, z, depth, top) -> {
            if (depth == 0) return GROUND.pick(c.rnd);
            if (depth < 3) return "dirt";
            double v = Noise.n3(x, y, z, 4, 29);
            return v > 0.75 ? "tuff" : v < 0.2 ? "andesite" : "stone";
        });
        paths(c);
        center(c);
        c.rot4(() -> graves(c));
        c.rot2(() -> chapel(c));
        c.rot2(() -> crypt(c));
        c.rot4(() -> deadTrees(c));
        boundary(c);
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 46, Pal.of("stone", 5, "dirt", 3, "tuff", 2, "andesite", 1, "mud", 1, "bone_block", 0 + 1), seed + 7);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.14, "roots");
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("grass_block") || n.equals("podzol") || n.equals("pale_moss_block"), 0.2,
                Pal.of("short_dry_grass", 4, "dead_bush", 2, "fern", 2, MOSS, 3, "brown_mushroom", 1, "tall_dry_grass", 1,
                        "wither_rose", 1, "cobweb", 1));
    }

    // ------------------------------------------------------------------ Wege und Mitte

    private void paths(Canvas c) {
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 35 || d < 7) continue;
                boolean axis = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                boolean ring = Math.abs(d - 19) < 1.0;
                if (axis || ring) c.set(x, -1, z, Pal.of("gravel", 4, "coarse_dirt", 2, "cobblestone", 1, "mossy_cobblestone", 1).pick(c.rnd));
            }
    }

    /** Erhöhter Platz mit vier Säulen, Seelenlaternen und einer Grabplatte in der Mitte. */
    private void center(Canvas c) {
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 7.2) continue;
                String s = d > 6.3 ? "mossy_stone_brick_slab[type=bottom]" : d < 1.6 ? "chiseled_stone_bricks" : STONE.pick(c.rnd);
                c.set(x, 0, z, s);
                c.set(x, -1, z, "stone_bricks");
            }
        c.rot4(() -> {
            // abgebrochene Säule mit Seelenlaterne
            for (int y = 1; y <= 3; y++) c.set(4, y, 4, y == 3 ? "chiseled_stone_bricks" : "mossy_stone_bricks");
            Kit.hangLantern(c, 3, 4, 4, 0, true);
            c.set(4, 4, 4, "mossy_stone_brick_slab[type=bottom]");
            c.set(3, 4, 4, "mossy_stone_brick_slab[type=bottom]");
            c.set(5, 1, 3, "candle[candles=3,lit=true]");
            c.set(5, 1, 0, "cobweb");
            c.setIfEmpty(4, 1, 5, "skeleton_skull[rotation=10]");
        });
    }

    // ------------------------------------------------------------------ Gräber

    /** Ein Grab: Erdhügel (eine Stufe höher), Grabstein am Kopfende; dirX/dirZ = Richtung Kopfende. */
    private void grave(Canvas c, int x, int z, boolean alongX, int kind) {
        int dx = alongX ? 1 : 0, dz = alongX ? 0 : 1;
        if (kind == 3) {
            // offenes Grab: Grube mit Seelenerde, Zombiekopf ragt heraus
            for (int k = 0; k < 2; k++) {
                c.set(x + dx * k, -1, z + dz * k, "air");
                c.set(x + dx * k, -2, z + dz * k, "soul_soil");
            }
            c.set(x, -1, z, "zombie_head[rotation=" + (alongX ? 4 : 0) + "]");
            c.set(x - dz, 0, z - dx, "coarse_dirt");
            c.set(x + dx * 2 - dz, 0, z + dz * 2 - dx, "rooted_dirt");
        } else {
            for (int k = 0; k < 2; k++) c.set(x + dx * k, 0, z + dz * k, k == 0 ? "coarse_dirt" : "podzol");
            if (kind == 1) c.set(x + dx, 1, z + dz, "dead_bush");
            if (kind == 2) c.set(x, 1, z, "wither_rose");
        }
        // Grabstein
        int hx = x + dx * 2, hz = z + dz * 2;
        switch (kind) {
            case 0 -> { c.set(hx, 0, hz, "mossy_stone_brick_wall"); c.set(hx, 1, hz, "stone_brick_slab[type=bottom]"); }
            case 1 -> { c.set(hx, 0, hz, "cobblestone_wall"); c.set(hx, 1, hz, "cobblestone_wall"); c.set(hx, 2, hz, "stone_button[face=floor,facing=north]"); }
            case 2 -> { c.set(hx, 0, hz, "chiseled_stone_bricks"); c.set(hx, 1, hz, "candle[candles=1,lit=true]"); }
            default -> c.set(hx, 0, hz, alongX ? stairs("andesite_stairs", "west", false) : stairs("andesite_stairs", "north", false));
        }
    }

    private void graves(Canvas c) {
        // zwei Reihen im Quadranten (+x,+z), zwischen Ring und Mitte bzw. außerhalb des Rings
        int k = 0;
        for (int gx = 10; gx <= 16; gx += 3)
            for (int gz = 4; gz <= 14; gz += 4) {
                if (gx * gx + gz * gz > 17.5 * 17.5) continue;
                grave(c, gx, gz, false, (k++ + gx) % 4);
            }
        for (int gx = 22; gx <= 30; gx += 4)
            for (int gz = 4; gz <= 18; gz += 3) {
                if ((gx + 2) * (gx + 2) + gz * gz > 33.5 * 33.5) continue;
                grave(c, gx, gz, true, (k++ * 3 + gz) % 4);
            }
        // kleine Familiengrabstätte mit Zaun
        for (int x = 6; x <= 10; x++)
            for (int z = 23; z <= 27; z++) {
                boolean edge = x == 6 || x == 10 || z == 23 || z == 27;
                if (edge && !(x == 8 && z == 23)) c.set(x, 0, z, "dark_oak_fence");
            }
        grave(c, 7, 24, false, 0);
        grave(c, 9, 24, false, 2);
        c.set(8, 0, 26, "jack_o_lantern[facing=north]");
        // Zombie-Figuren (Rüstungsständer, vom Plugin aufgestellt)
        c.mark("zombie", 13, 0, 18);
        c.mark("zombie", 25, 0, 1);
        c.mark("zombie", 18, 0, 26);
        // Kürbisse, Spinnweben, Knochen
        c.set(19, 0, 9, "carved_pumpkin[facing=west]");
        c.set(26, 0, 22, "bone_block[axis=x]");
        c.set(27, 0, 22, "bone_block[axis=x]");
        c.set(15, 0, 20, "cobweb");
    }

    // ------------------------------------------------------------------ Gebäude

    /** Kapellenruine im Quadranten (+x,-z): Mauern mit Lücken, Spitzbogenfenster, eingestürztes Dach. */
    private void chapel(Canvas c) {
        int x0 = 14, z0 = -27, w = 7, d = 10, h = 6;
        for (int x = x0; x < x0 + w; x++)
            for (int z = z0; z < z0 + d; z++) {
                boolean wall = x == x0 || x == x0 + w - 1 || z == z0 || z == z0 + d - 1;
                c.set(x, 0, z, wall ? "stone_bricks" : Pal.of("cobblestone", 2, "mossy_cobblestone", 2, "gravel", 1).pick(c.rnd));
                if (!wall) continue;
                int hh = h - (int) (Noise.rand(x, 3, z, 7) * 3);
                if (x == x0 + w / 2 && z == z0 + d - 1) hh = 0; // Eingang zur Mitte
                for (int y = 1; y <= hh; y++) c.set(x, y, z, STONE.pick(c.rnd));
            }
        // Eingang (Richtung Mitte) und Fenster
        for (int y = 1; y <= 3; y++) c.clear(x0 + w / 2, y, z0 + d - 1);
        c.set(x0 + w / 2, 4, z0 + d - 1, stairs("stone_brick_stairs", "south", true));
        for (int z = z0 + 2; z < z0 + d - 2; z += 3) {
            c.set(x0, 3, z, "red_stained_glass_pane[north=true,south=true]");
            c.set(x0 + w - 1, 3, z, "iron_bars[north=true,south=true]");
        }
        // Dachreste (Treppen) und Glockenturm-Stumpf
        for (int z = z0; z < z0 + 4; z++) {
            c.set(x0 + 1, h + 1, z, stairs("deepslate_tile_stairs", "west", false));
            c.set(x0 + 2, h + 2, z, stairs("deepslate_tile_stairs", "west", false));
        }
        for (int y = 1; y <= h + 3; y++) c.set(x0 + w / 2, y, z0, y > h ? "mossy_stone_bricks" : "stone_bricks");
        c.set(x0 + w / 2, h + 3, z0 + 1, "bell[attachment=single_wall,facing=south]");
        // Inneres: Altar, Kerzen, umgestürzte Bänke
        c.set(x0 + w / 2, 1, z0 + 1, "chiseled_stone_bricks");
        c.set(x0 + w / 2, 2, z0 + 1, "candle[candles=4,lit=true]");
        c.set(x0 + 2, 1, z0 + 4, stairs("dark_oak_stairs", "north", false));
        c.set(x0 + 4, 1, z0 + 4, stairs("dark_oak_stairs", "north", false));
        c.set(x0 + 2, 1, z0 + 6, "dark_oak_slab[type=bottom]");
        c.set(x0 + 4, 1, z0 + 7, stairs("dark_oak_stairs", "east", false));
        c.set(x0 + 1, 1, z0 + 8, "cobweb");
        c.set(x0 + 5, 4, z0 + 2, "cobweb");
        c.mark("zombie", x0 + 3, 1, z0 + 6);
    }

    /** Gruft auf der Diagonale (-x,+z): Säulenvorbau, verschlossene Eisentür, Schädel. */
    private void crypt(Canvas c) {
        int cx = -24, cz = 20;
        for (int x = cx - 3; x <= cx + 3; x++)
            for (int z = cz - 2; z <= cz + 4; z++) {
                boolean edge = Math.abs(x - cx) == 3 || z == cz + 4;
                c.set(x, 0, z, "polished_andesite");
                if (edge) for (int y = 1; y <= 4; y++) c.set(x, y, z, Pal.of("polished_deepslate", 3, "deepslate_bricks", 2, "cracked_deepslate_bricks", 1).pick(c.rnd));
                c.set(x, 5, z, "deepslate_tile_slab[type=bottom]");
            }
        // Vorbau mit zwei Säulen und Giebel
        for (int x : new int[]{cx - 2, cx + 2}) for (int y = 1; y <= 4; y++) c.set(x, y, cz - 2, "polished_basalt[axis=y]");
        for (int x = cx - 3; x <= cx + 3; x++) c.set(x, 5, cz - 2, "deepslate_tile_stairs[facing=south,half=bottom]");
        c.set(cx, 6, cz - 1, "chiseled_deepslate");
        for (int y = 1; y <= 4; y++) for (int x = cx - 1; x <= cx + 1; x++) c.set(x, y, cz + 2, "deepslate_bricks");
        c.set(cx, 1, cz + 1, "iron_door[facing=north,half=lower,hinge=left,open=false,powered=false]");
        c.set(cx, 2, cz + 1, "iron_door[facing=north,half=upper,hinge=left,open=false,powered=false]");
        c.set(cx - 1, 1, cz - 1, "skeleton_skull[rotation=8]");
        c.set(cx + 1, 1, cz - 1, "soul_lantern[hanging=false]");
        c.set(cx, 3, cz - 1, "wither_skeleton_wall_skull[facing=north]");
        c.set(cx - 2, 1, cz - 3, "candle[candles=2,lit=true]");
    }

    /** Tote Bleich-Eichen mit hängendem Moos. */
    private void deadTrees(Canvas c) {
        deadTree(c, 18, 13, 6);
        deadTree(c, 31, -9, 7);
        deadTree(c, 6, -15, 5);
    }

    private void deadTree(Canvas c, int x, int z, int h) {
        for (int y = 0; y < h; y++) c.set(x, y, z, "pale_oak_log[axis=y]");
        int[][] br = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int i = 0; i < br.length; i++) {
            int by = h - 2 - (i % 2);
            int len = 2 + (i % 2);
            for (int k = 1; k <= len; k++) {
                int px = x + br[i][0] * k, pz = z + br[i][1] * k, py = by + k / 2;
                c.set(px, py, pz, "pale_oak_log[axis=" + (br[i][0] != 0 ? "x" : "z") + "]");
                if (k == len) {
                    c.setIfEmpty(px, py + 1, pz, "pale_oak_leaves[persistent=true]");
                    c.setIfEmpty(px, py - 1, pz, "pale_hanging_moss[tip=false]");
                    c.setIfEmpty(px, py - 2, pz, "pale_hanging_moss[tip=true]");
                }
            }
        }
        c.set(x + 1, 0, z, "pale_moss_block");
        c.setIfEmpty(x - 1, 0, z + 1, MOSS);
    }

    private void boundary(Canvas c) {
        // bröckelnde Friedhofsmauer mit Eisengitter, Tore auf den Achsen
        for (int x = -37; x <= 37; x++)
            for (int z = -37; z <= 37; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - 35.2) > 0.55) continue;
                if (Math.abs(x) <= 2 || Math.abs(z) <= 2) continue;
                int h = 1 + (int) (Noise.rand(x, 0, z, 13) * 2.2);
                for (int y = 0; y < h; y++) c.set(x, y, z, STONE.pick(c.rnd));
                if (h == 1 && Noise.rand(x, 1, z, 13) < 0.6) c.set(x, 1, z, "iron_bars");
            }
        c.rot4(() -> {
            for (int z : new int[]{-3, 3}) {
                for (int y = 0; y <= 3; y++) c.set(35, y, z, y == 3 ? "chiseled_stone_bricks" : "stone_bricks");
                c.set(35, 4, z, "soul_lantern[hanging=false]");
            }
            c.set(35, 3, -2, "iron_bars");
            c.set(35, 3, 2, "iron_bars");
        });
    }

    private void backdrop(Canvas c, long seed) {
        for (int i = 0; i < 60; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 39 + c.rnd.nextDouble() * 11;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) {
                // große Bleich-Eiche, kahl
                int h = 8 + c.rnd.nextInt(5);
                for (int y = 1; y <= h; y++) c.set(x, t + y, z, "pale_oak_log[axis=y]");
                for (int[] d : Kit.DIR) {
                    for (int k = 1; k <= 3; k++) c.set(x + d[0] * k, t + h - 2 + k / 2, z + d[1] * k, "pale_oak_log[axis=" + (d[0] != 0 ? "x" : "z") + "]");
                    c.setIfEmpty(x + d[0] * 3, t + h - 2, z + d[1] * 3, "pale_hanging_moss[tip=true]");
                }
                c.disc(x, t + h + 1, z, 2.2, Pal.of("pale_oak_leaves[persistent=true]", 3, "air", 2));
            } else if (i % 3 == 1) {
                c.set(x, t + 1, z, "mossy_cobblestone_wall");
                c.set(x, t + 2, z, "stone_brick_slab[type=bottom]");
            } else c.set(x, t + 1, z, i % 2 == 0 ? "jack_o_lantern[facing=south]" : "dead_bush");
        }
        Kit.scatter(c, -52, -52, 52, 52, -2, 30, n -> n.equals("grass_block") || n.equals("podzol"), 0.25,
                Pal.of("short_dry_grass", 4, "dead_bush", 2, MOSS, 2, "tall_dry_grass", 1));
    }
}
