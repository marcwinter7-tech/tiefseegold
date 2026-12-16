package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Fallenkeller: verdreckter Industriekeller bei Nacht. In der Mitte ein gekacheltes Badezimmer mit Ketten an
 * rostigen Rohren und einem Abfluss, rundherum Fallenräume (Sägeblätter, Stachelgrube, Käfige, Monitorwand),
 * Rohre und Träger unter der Decke, flackernde Lampen und eine Ausgangstür, die sich nie öffnet.
 */
public final class Fallenkeller extends ArenaDesign {

    @Override public String id() { return "fallenkeller"; }
    @Override public String displayName() { return "Fallenkeller"; }
    @Override public String description() { return "Ein verlassener Keller voller Fallen – willst du ein Spiel spielen?"; }
    @Override public String icon() { return "IRON_BARS"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "deep_dark"; }
    @Override public int[] skyColors() { return new int[]{0x050505, 0x1C1B16}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    private static final Pal FLOOR = Pal.of("polished_andesite", 6, "smooth_stone", 4, "andesite", 2, "cracked_stone_bricks", 1, "packed_mud", 1);
    private static final Pal DIRTY = Pal.of("light_gray_concrete", 4, "white_terracotta", 2, "diorite", 2, "light_gray_terracotta", 2,
            "cracked_stone_bricks", 1, "mossy_stone_bricks", 1);
    private static final Pal WALL = Pal.of("stone_bricks", 4, "cracked_stone_bricks", 2, "gray_concrete", 2, "mud_bricks", 1,
            "andesite", 1, "mossy_stone_bricks", 1);
    private static final Pal RUST = Pal.of("weathered_cut_copper", 3, "oxidized_cut_copper", 1, "exposed_cut_copper", 2, "iron_block", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 37) return -1;
            // Kellerwände ringsum: steil und hoch
            double rise = Math.min(1, (d - 37) / 2.0);
            return (int) Math.round(-1 + rise * (13 + Noise.n2(x, z, 4, seed) * 3));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 37) {
                if (depth > 0) return "stone";
                return Noise.rand(x, 0, z, 4) < 0.012 ? "red_terracotta" : Noise.f2(x, z, 5, 77) > 0.72 ? "mud" : FLOOR.pick(c.rnd);
            }
            return y % 5 == 0 ? "polished_andesite" : WALL.pick(c.rnd);
        });
        bathroom(c);
        c.rot4(() -> rooms(c));
        c.rot4(() -> corridorDecor(c));
        ceiling(c, seed);
        exitDoor(c);
        Kit.underside(c, 52, -4, 40, Pal.of("stone", 5, "deepslate", 3, "cobblestone", 2, "mud", 1), seed + 3);
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("packed_mud") || n.equals("mud") || n.equals("cracked_stone_bricks"), 0.05,
                Pal.of("cobweb", 2, "redstone_wire", 2, "skeleton_skull[rotation=3]", 1,
                        "rail", 1));
    }

    // ------------------------------------------------------------------ Badezimmer (Mitte)

    private void bathroom(Canvas c) {
        int H = 7, wallH = 4;
        for (int x = -H; x <= H; x++)
            for (int z = -H; z <= H; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                // gekachelter Boden eine Stufe höher (Schachbrett, verdreckt)
                c.set(x, 0, z, Noise.rand(x, 1, z, 5) < 0.12 ? "brown_terracotta" : ((x + z) & 1) == 0 ? "white_terracotta" : "light_gray_terracotta");
                if (m == H) {
                    boolean door = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                    for (int y = 1; y <= wallH; y++) {
                        if (door && y <= 3) { c.clear(x, y, z); continue; }
                        c.set(x, y, z, y == wallH ? "smooth_quartz_slab[type=bottom]" : DIRTY.pick(c.rnd));
                    }
                }
            }
        c.rot4(() -> {
            for (int t = -1; t <= 1; t++) c.set(H + 1, 0, t, stairs("polished_andesite_stairs", "west", false));
            // Türsturz
            c.set(H, 4, -1, "iron_bars");
            c.set(H, 4, 1, "iron_bars");
        });
        // Abfluss in der Mitte
        c.set(0, 0, 0, "iron_trapdoor[facing=north,half=top,open=false]");
        c.set(0, -1, 0, "air");
        c.set(0, -2, 0, "mud");
        // zwei rostige Rohre in gegenüberliegenden Ecken mit Ketten zum Boden (Fußfesseln)
        for (int s : new int[]{-1, 1}) {
            int px = s * (H - 1), pz = s * (H - 1);
            for (int y = 1; y <= wallH; y++) c.set(px, y, pz, y == 2 ? "weathered_copper_grate" : "weathered_cut_copper");
            for (int k = 1; k <= 3; k++) c.set(px - s * k, 1, pz, "iron_chain[axis=x]");
            c.set(px - s * 4, 1, pz, "iron_trapdoor[facing=north,half=bottom,open=false]");
        }
        // Badewanne, Waschbecken, Spiegel, Uhr, Rekorder
        c.set(-5, 1, 5, "cauldron");
        c.set(-4, 1, 5, "cauldron");
        c.set(-3, 1, 5, "smooth_quartz_slab[type=bottom]");
        c.set(5, 1, -5, "cauldron");
        c.set(5, 2, -6, "glass_pane");
        c.set(-6, 2, -3, "black_concrete");
        c.set(-6, 2, -2, "redstone_lamp[lit=true]");
        c.set(-6, 2, -4, "redstone_lamp[lit=true]");
        c.set(3, 1, 3, "jukebox");
        c.set(-2, 1, -3, "red_terracotta");
        c.set(2, 1, -1, "cobweb");
        Kit.hangLantern(c, 0, 6, 3, 2, false);
    }

    // ------------------------------------------------------------------ Fallenräume (je Viertel ein anderes Thema)

    private void rooms(Canvas c) {
        int q = c.rotation();
        // Raumwände: Ring bei r=20 (Türen auf Achsen und bei 45°), Trennwand auf der Diagonale
        for (int x = 0; x <= 36; x++)
            for (int z = 0; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                double deg = Math.toDegrees(Math.atan2(z, x));
                boolean ring = Math.abs(d - 20) < 0.6 && !(deg < 8 || deg > 82 || Math.abs(deg - 45) < 5);
                boolean diag = Math.abs(x - z) == 0 && d > 10 && d < 34 && Math.abs(d - 27) > 2;
                if (!ring && !diag) continue;
                for (int y = 0; y <= 4; y++) c.set(x, y, z, y == 4 ? (Noise.rand(x, y, z, 2) < 0.5 ? "stone_brick_slab[type=bottom]" : "air") : WALL.pick(c.rnd));
                if (ring && Noise.rand(x, 9, z, 2) < 0.08) c.set(x, 2, z, "iron_bars");
            }
        switch (q) {
            case 0 -> sawRoom(c);
            case 1 -> spikeRoom(c);
            case 2 -> cageRoom(c);
            default -> monitorRoom(c);
        }
        // äußerer Raum: Fässer, Kisten und eine Bärenfalle (Deko)
        c.set(26, 0, 12, "barrel[facing=up]");
        c.set(27, 0, 12, "barrel[facing=up]");
        c.set(26, 1, 12, "barrel[facing=north]");
        c.set(24, 0, 20, "iron_trapdoor[facing=east,half=bottom,open=false]");
        c.set(25, 0, 20, "iron_chain[axis=x]");
    }

    /** Sägeblatt-Raum: Steinsägen auf Werkbänken, Schleifsteine wie Sägeräder an der Wand. */
    private void sawRoom(Canvas c) {
        for (int x = 11; x <= 16; x++) {
            c.set(x, 0, 6, "stripped_dark_oak_log[axis=x]");
            if (x % 2 == 1) c.set(x, 1, 6, "stonecutter[facing=north]");
        }
        for (int z = 8; z <= 13; z += 2) c.set(10, 1, z, "grindstone[face=wall,facing=east]");
        c.set(14, 0, 10, "stonecutter[facing=east]");
        c.set(15, 0, 10, "stonecutter[facing=east]");
        c.set(13, 0, 13, "red_terracotta");
        c.set(12, 0, 4, "anvil[facing=north]");
    }

    /** Stachelgrube mit Gitterrand und einem schmalen Steg darüber. */
    private void spikeRoom(Canvas c) {
        for (int x = 11; x <= 15; x++)
            for (int z = 6; z <= 12; z++) {
                boolean edge = x == 11 || x == 15 || z == 6 || z == 12;
                if (edge) { if ((x + z) % 2 == 0) c.set(x, 0, z, "iron_bars"); continue; }
                c.set(x, -1, z, "pointed_dripstone[vertical_direction=up,thickness=tip]");
                c.set(x, -2, z, "dripstone_block");
            }
        for (int z = 6; z <= 12; z++) c.set(13, 0, z, "dark_oak_slab[type=bottom]");
        c.set(13, 0, 9, "air");
        c.set(13, -1, 9, "pointed_dripstone[vertical_direction=up,thickness=tip]");
    }

    /** Käfigraum: drei Gitterkäfige mit Schädeln, Ketten von der Decke. */
    private void cageRoom(Canvas c) {
        for (int[] p : new int[][]{{12, 6}, {16, 9}, {12, 13}}) {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    for (int y = 0; y <= 2; y++) {
                        boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                        if (edge) c.set(p[0] + dx, y, p[1] + dz, y == 2 ? "iron_block" : "iron_bars");
                    }
            c.set(p[0], 0, p[1], "skeleton_skull[rotation=2]");
            c.set(p[0], 3, p[1], "iron_chain[axis=y]");
            c.set(p[0], 4, p[1], "iron_chain[axis=y]");
        }
    }

    /** Monitorwand: dunkle Bildschirme, ein flimmernder, ein Stuhl davor. */
    private void monitorRoom(Canvas c) {
        for (int z = 5; z <= 13; z++)
            for (int y = 0; y <= 3; y++) {
                boolean frame = y == 0 || y == 3 || (z - 5) % 3 == 0;
                c.set(17, y, z, frame ? "black_concrete" : (z == 10 && y == 2 ? "light_gray_stained_glass" : "tinted_glass"));
            }
        c.set(18, 2, 10, "sea_lantern");
        c.set(14, 0, 9, stairs("dark_oak_stairs", "west", false));
        c.set(15, 0, 10, "lever[face=floor,facing=east,powered=false]");
        c.set(15, 0, 8, "jukebox");
    }

    private void corridorDecor(Canvas c) {
        // Rohre an der Außenwand, tropfende Leitungen, flackernde Lampen
        for (int z = -6; z <= 6; z++) c.set(34, 3, z, RUST.pick(c.rnd));
        c.set(34, 2, -6, "weathered_copper_grate");
        c.set(34, 1, -6, "weathered_copper_grate");
        c.set(33, 0, -6, "iron_trapdoor[facing=east,half=bottom,open=true]");
        c.set(33, 3, 4, "redstone_lamp[lit=false]");
        c.set(33, 3, -2, "redstone_lamp[lit=true]");
        // Blutspur und Schleifspuren im Gang
        c.set(24, -1, 1, "red_terracotta");
        c.set(23, -1, 1, "brown_terracotta");
        c.set(22, -1, 0, "red_terracotta");
        c.set(28, 0, -3, "cobweb");
    }

    /** Deckenträger mit Rohren, Ketten und Lampen (nach oben offen, Nachthimmel). */
    private void ceiling(Canvas c, long seed) {
        for (int k = -3; k <= 3; k++) {
            int z = k * 10;
            for (int x = -37; x <= 37; x++) {
                if (x * x + z * z > 37 * 37) continue;
                c.set(x, 9, z, Math.abs(x) % 5 == 0 ? "polished_blackstone" : "polished_blackstone_brick_slab[type=top]");
                c.set(x, 8, z + 1, (x & 3) == 0 ? "weathered_cut_copper" : "exposed_cut_copper");
            }
            for (int x = -30; x <= 30; x += 10) {
                if (x * x + z * z > 34 * 34) continue;
                for (int y = 6; y <= 8; y++) c.set(x, y, z, "iron_chain[axis=y]");
                c.set(x, 5, z, Noise.rand(x, 0, z, seed) < 0.5 ? "lantern[hanging=true]" : "redstone_lamp[lit=false]");
            }
        }
    }

    /** Ausgangstür mit roter Lampe – verschlossen. */
    private void exitDoor(Canvas c) {
        int x = -37;
        for (int z = -2; z <= 2; z++) for (int y = 0; y <= 4; y++) c.set(x, y, z, Math.abs(z) == 2 || y == 4 ? "polished_blackstone_bricks" : "air");
        c.set(x, 0, 0, "iron_door[facing=east,half=lower,hinge=left,open=false,powered=false]");
        c.set(x, 1, 0, "iron_door[facing=east,half=upper,hinge=left,open=false,powered=false]");
        c.set(x, 0, -1, "iron_bars");
        c.set(x, 1, -1, "iron_bars");
        c.set(x, 0, 1, "iron_bars");
        c.set(x, 1, 1, "iron_bars");
        c.set(x + 1, 3, 0, "redstone_lamp[lit=true]");
        c.set(x + 1, 3, -1, "red_wall_banner[facing=east]");
        c.set(x + 1, 3, 1, "red_wall_banner[facing=east]");
    }
}
