package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Uhrwerk-Fabrik: Werkhalle aus Ziegel, Kupfer und Eisen im Abendlicht. In der Mitte ein riesiges Zifferblatt
 * als Kampfplattform, an den Wänden große Zahnräder, Kupferrohre mit Ventilen, Förderbänder, Kolbenreihen,
 * ein Kesselraum und Laufstege. Durch die hohen Fenster sieht man eine rauchende Stadt.
 */
public final class UhrwerkFabrik extends ArenaDesign {

    @Override public String id() { return "uhrwerk"; }
    @Override public String displayName() { return "Uhrwerk-Fabrik"; }
    @Override public String description() { return "Eine Werkhalle voller Zahnräder – Funken sprühen, Kolben stoßen, Dampf zischt."; }
    @Override public String icon() { return "CLOCK"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 12800; }
    @Override public String biome() { return "plains"; }
    @Override public int[] skyColors() { return new int[]{0x2E2236, 0xE0884E}; }
    @Override public int minY() { return -2; }
    @Override public int maxY() { return 14; }

    static final int WALL_R = 37, WALL_H = 15;
    private static final Pal FLOOR = Pal.of("polished_andesite", 5, "smooth_stone", 3, "stone_bricks", 2, "polished_tuff", 1);
    private static final Pal COPPER = Pal.of("waxed_cut_copper", 3, "waxed_exposed_cut_copper", 3, "waxed_weathered_cut_copper", 2, "waxed_copper_block", 1);
    private static final Pal BRICK = Pal.of("bricks", 6, "mud_bricks", 1, "granite", 1, "polished_granite", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> -1, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (depth > 0) return "stone";
            if (d > WALL_R) return Noise.rand(x, y, z, 2) < 0.6 ? "cobblestone" : "gravel";
            // Kupferplatten-Raster im Boden
            if (Math.floorMod(x, 8) == 0 || Math.floorMod(z, 8) == 0) return "waxed_exposed_cut_copper";
            return FLOOR.pick(c.rnd);
        });
        walls(c);
        clock(c);
        c.rot4(() -> wallGear(c));
        c.rot4(() -> pipes(c));
        c.rot2(() -> catwalk(c));
        c.rot2(() -> conveyor(c));
        c.rot4(() -> pistons(c));
        boiler(c);
        workshop(c);
        roof(c);
        city(c, seed);
        Kit.underside(c, 52, -4, 40, Pal.of("stone", 5, "cobblestone", 2, "andesite", 2, "iron_ore", 1, "coal_ore", 1), seed + 2);
    }

    // ------------------------------------------------------------------ Halle

    private void walls(Canvas c) {
        for (int x = -WALL_R - 1; x <= WALL_R + 1; x++)
            for (int z = -WALL_R - 1; z <= WALL_R + 1; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (Math.abs(d - WALL_R) > 0.6) continue;
                double deg = Math.toDegrees(Math.atan2(z, x));
                boolean pillar = ((int) Math.round((deg + 360) / 15)) % 2 == 0 && Math.abs(((deg + 360) % 15) - 7.5) > 5.5;
                for (int y = 0; y <= WALL_H; y++) {
                    boolean window = !pillar && y >= 4 && y <= 11;
                    String s;
                    if (pillar) s = y == WALL_H ? "chiseled_stone_bricks" : "stone_bricks";
                    else if (window) s = (y == 7 || y == 4) ? "iron_bars" : "glass_pane";
                    else s = y == 3 || y == 12 ? "polished_andesite" : BRICK.pick(c.rnd);
                    c.set(x, y, z, s);
                }
                if (pillar && Math.floorMod((int) Math.round(deg), 30) < 8) c.set((int) Math.round(x * 0.97), 9, (int) Math.round(z * 0.97), "redstone_lamp[lit=true]");
            }
    }

    /** Riesiges Zifferblatt (eine Stufe erhöht): Ziffern-Marken, zwei Zeiger, goldene Nabe. */
    private void clock(Canvas c) {
        for (int x = -10; x <= 10; x++)
            for (int z = -10; z <= 10; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 10.3) continue;
                String s;
                if (d > 9.4) s = "waxed_copper_block";
                else if (d > 8.6) s = "polished_deepslate";
                else s = "smooth_quartz";
                c.set(x, 0, z, s);
            }
        for (int h = 0; h < 12; h++) {
            double a = Math.PI * 2 * h / 12;
            int x = (int) Math.round(Math.cos(a) * 7.4), z = (int) Math.round(Math.sin(a) * 7.4);
            c.set(x, 0, z, h % 3 == 0 ? "black_concrete" : "polished_blackstone");
            if (h % 3 == 0) c.set((int) Math.round(Math.cos(a) * 6.4), 0, (int) Math.round(Math.sin(a) * 6.4), "black_concrete");
        }
        // Zeiger: Stunde (kurz) und Minute (lang)
        hand(c, Math.toRadians(-60), 4.5, "black_concrete");
        hand(c, Math.toRadians(70), 7.0, "polished_blackstone_bricks");
        c.set(0, 0, 0, "gold_block");
        // Treppenkante rundum
        c.rot4(() -> {
            for (int t = -3; t <= 3; t++) c.set(11, 0, t, stairs("polished_andesite_stairs", "west", false));
        });
    }

    private void hand(Canvas c, double a, double len, String block) {
        for (double r = 1; r <= len; r += 0.3) c.set((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r), block);
    }

    /** Großes Zahnrad senkrecht an der Wand (+x), zur Mitte zeigend. */
    private void wallGear(Canvas c) {
        int gx = WALL_R - 2, gy = 8, gz = 12;
        double R = 5.2;
        for (int y = gy - 7; y <= gy + 7; y++)
            for (int z = gz - 7; z <= gz + 7; z++) {
                double d = Math.sqrt((y - gy) * (y - gy) + (z - gz) * (z - gz));
                double ang = Math.atan2(y - gy, z - gz);
                boolean tooth = d > R && d < R + 1.6 && Math.cos(ang * 10) > 0.3;
                boolean rim = d > R - 1.3 && d <= R;
                boolean spoke = d < R - 1.3 && (Math.abs(Math.sin(ang * 3)) < 0.22);
                boolean hub = d < 1.6;
                if (y < 0) continue;
                if (tooth || rim) c.set(gx, y, z, "waxed_copper_block");
                else if (spoke) c.set(gx, y, z, "waxed_exposed_copper");
                else if (hub) c.set(gx, y, z, d < 0.8 ? "gold_block" : "waxed_weathered_copper");
            }
        // kleines Zahnrad daneben (versetzt eingreifend)
        int sz = gz - 9, sy = 4;
        for (int y = sy - 4; y <= sy + 4; y++)
            for (int z = sz - 4; z <= sz + 4; z++) {
                double d = Math.sqrt((y - sy) * (y - sy) + (z - sz) * (z - sz));
                double ang = Math.atan2(y - sy, z - sz);
                if (y < 0) continue;
                if ((d > 2.4 && d < 3.4 && Math.cos(ang * 7) > 0.2) || (d > 1.6 && d <= 2.4)) c.set(gx, y, z, "iron_block");
                else if (d < 0.8) c.set(gx, y, z, "copper_bulb[lit=true,powered=false]");
            }
    }

    /** Kupferrohre: an der Wand entlang, senkrecht herunter mit Ventilrad (Marker) und quer über die Halle. */
    private void pipes(Canvas c) {
        for (int z = -20; z <= -6; z++) c.set(WALL_R - 2, 2, z, "waxed_cut_copper");
        for (int y = 0; y <= 2; y++) c.set(WALL_R - 2, y, -6, "waxed_copper_grate");
        c.set(WALL_R - 3, 1, -6, "waxed_exposed_copper_trapdoor[facing=west,half=bottom,open=true]");
        c.mark("ventil", WALL_R - 4, 0, -6);
        // Rohr quer über die Halle (y=10), getragen von Ketten
        for (int x = -WALL_R + 2; x <= WALL_R - 2; x++) {
            if (Math.abs(x) < 3) { c.set(x, 10, 20, "waxed_copper_grate"); continue; }
            c.set(x, 10, 20, x % 6 == 0 ? "waxed_copper_block" : "waxed_exposed_cut_copper");
            if (x % 10 == 0) for (int y = 11; y <= 13; y++) c.set(x, y, 20, "iron_chain[axis=y]");
        }
        // senkrechtes Rohr mit Ventil auf der Fläche (Marker)
        for (int y = 0; y <= 9; y++) c.set(16, y, 20, y == 3 ? "waxed_copper_grate" : "waxed_cut_copper");
        c.set(16, 2, 19, "waxed_copper_trapdoor[facing=north,half=bottom,open=true]");
        c.mark("ventil", 16, 0, 18);
        c.set(17, 0, 20, "lightning_rod[facing=up]");
    }

    /** Laufsteg auf 2 Blöcken Höhe mit Gittergeländer entlang der Seite +z, Treppe an einem Ende. */
    private void catwalk(Canvas c) {
        int z0 = 27;
        for (int x = -12; x <= 12; x++) {
            for (int z = z0; z <= z0 + 2; z++) c.set(x, 2, z, z == z0 + 1 ? "waxed_cut_copper" : "polished_blackstone_bricks");
            c.set(x, 3, z0 - 1, "iron_bars");
            if (x % 4 == 0) { c.set(x, 0, z0 + 1, "iron_bars"); c.set(x, 1, z0 + 1, "iron_bars"); }
            c.set(x, 2, z0 - 1, "polished_blackstone_brick_slab[type=top]");
        }
        // Treppe hinauf
        c.set(-13, 0, z0 + 1, stairs("polished_blackstone_brick_stairs", "east", false));
        c.set(-14, 0, z0 + 1, "air");
        c.set(-12, 1, z0 + 1, stairs("polished_blackstone_brick_stairs", "east", false));
        c.set(-13, 0, z0 + 2, stairs("polished_blackstone_brick_stairs", "east", false));
        c.set(-12, 1, z0 + 2, stairs("polished_blackstone_brick_stairs", "east", false));
        c.clear(-12, 3, z0 - 1);
        c.set(0, 3, z0 + 2, "redstone_lamp[lit=true]");
        c.set(6, 3, z0 + 2, "lantern[hanging=false]");
        c.set(-6, 3, z0 + 2, "lantern[hanging=false]");
    }

    /** Förderband mit Kisten (Schienen auf dunklem Band) auf der Seite -x. */
    private void conveyor(Canvas c) {
        int x0 = -26;
        for (int z = -10; z <= 10; z++) {
            c.set(x0, 0, z, "black_terracotta");
            c.set(x0 + 1, 0, z, "black_terracotta");
            c.set(x0 - 1, 0, z, "yellow_concrete");
            c.set(x0 + 2, 0, z, "yellow_concrete");
            if (z % 5 == 0) c.set(x0, 1, z, "barrel[facing=up]");
            if (z % 5 == 2) c.set(x0 + 1, 1, z, "waxed_copper_bulb[lit=true,powered=false]");
        }
        c.set(x0, 0, -11, "observer[facing=south,powered=false]");
        c.set(x0 + 1, 0, 11, "crafter[crafting=false,orientation=up_north,triggered=false]");
    }

    /** Kolbenreihe im Boden mit Warnstreifen. */
    private void pistons(Canvas c) {
        int x = 20, z = 6;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 1;
                c.set(x + dx, -1, z + dz, edge ? (((dx + dz) & 1) == 0 ? "yellow_concrete" : "black_concrete") : "piston[extended=false,facing=up]");
            }
        c.set(x + 3, 0, z, "lever[face=floor,facing=east,powered=false]");
    }

    /** Kesselraum: großer Kessel aus Kupfer und Eisen mit Feuer darunter und Schornstein durchs Dach. */
    private void boiler(Canvas c) {
        int cx = -18, cz = -22;
        for (int x = cx - 3; x <= cx + 3; x++)
            for (int z = cz - 3; z <= cz + 3; z++)
                for (int y = 0; y <= 6; y++) {
                    double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                    if (d > 3.3) continue;
                    if (y == 0) { c.set(x, 0, z, d < 2.2 ? "magma_block" : "bricks"); continue; }
                    if (y == 1 && d < 2.2) { c.set(x, 1, z, "fire"); continue; }
                    if (y == 1) { c.set(x, 1, z, "blast_furnace[facing=north,lit=true]"); continue; }
                    c.set(x, y, z, d > 2.4 ? (y % 2 == 0 ? "iron_block" : "waxed_copper_block") : "waxed_copper_block");
                }
        for (int y = 7; y <= WALL_H + 6; y++) c.set(cx, y, cz, y % 4 == 0 ? "polished_blackstone" : "bricks");
        c.set(cx, WALL_H + 7, cz, "campfire[lit=true,signal_fire=true]");
        c.mark("ventil", cx + 4, 0, cz);
        c.set(cx + 4, 0, cz + 1, "lightning_rod[facing=up]");
    }

    private void workshop(Canvas c) {
        int x = 24, z = -18;
        c.set(x, 0, z, "crafting_table");
        c.set(x + 1, 0, z, "smithing_table");
        c.set(x + 2, 0, z, "anvil[facing=west]");
        c.set(x, 0, z - 1, "grindstone[face=floor,facing=north]");
        c.set(x + 1, 0, z - 1, "stonecutter[facing=north]");
        c.set(x + 2, 0, z - 1, "chest[facing=west]");
        c.set(x, 1, z, "lantern[hanging=false]");
        for (int k = 0; k < 3; k++) c.set(x - 2, k, z + 2, (k == 2 ? "redstone_lamp[lit=true]" : "polished_andesite"));
        c.set(x - 3, 0, z + 2, "lightning_rod[facing=up]");
    }

    /** Dachgerüst: Stahlträger aus Blackstone mit Ketten und Lampen, dazwischen offen. */
    private void roof(Canvas c) {
        for (int k = -3; k <= 3; k++) {
            int z = k * 10;
            for (int x = -WALL_R; x <= WALL_R; x++) {
                if (x * x + z * z > WALL_R * WALL_R) continue;
                c.set(x, WALL_H + 1, z, Math.abs(x) % 6 == 0 ? "polished_blackstone" : "polished_blackstone_brick_slab[type=top]");
            }
            for (int x = -30; x <= 30; x += 15) {
                if (x * x + z * z > 34 * 34) continue;
                for (int y = WALL_H - 2; y <= WALL_H; y++) c.set(x, y, z, "iron_chain[axis=y]");
                c.set(x, WALL_H - 3, z, "redstone_lamp[lit=true]");
            }
        }
    }

    /** Rauchende Stadt draußen: Backsteintürme, Schornsteine mit Rauch. */
    private void city(Canvas c, long seed) {
        for (int i = 0; i < 26; i++) {
            double a = Math.PI * 2 * i / 26 + 0.1, r = 42 + (i % 3) * 3;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int h = 8 + (int) (Noise.rand(i, 0, 0, seed) * 14);
            int w = 2 + i % 2;
            for (int dx = -w; dx <= w; dx++)
                for (int dz = -w; dz <= w; dz++)
                    for (int y = 0; y <= h; y++) {
                        boolean win = y % 3 == 1 && (Math.abs(dx) == w || Math.abs(dz) == w) && Noise.rand(x + dx, y, z + dz, 3) < 0.25;
                        c.set(x + dx, y, z + dz, win ? "glowstone" : y == h ? "polished_deepslate" : i % 2 == 0 ? "bricks" : "deepslate_bricks");
                    }
            if (i % 2 == 0) {
                for (int y = h + 1; y <= h + 5; y++) c.set(x + 1, y, z, "bricks");
                c.set(x + 1, h + 6, z, "campfire[lit=true,signal_fire=true]");
            }
        }
    }
}
