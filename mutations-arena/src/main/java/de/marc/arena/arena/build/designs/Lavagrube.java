package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/** Lavagrube: Vulkankrater mit Lavasee, schmalen Bogenbrücken, Basaltinseln und Lava-Geysiren. */
public final class Lavagrube extends ArenaDesign {

    @Override public String id() { return "lavagrube"; }
    @Override public String displayName() { return "Lavagrube"; }
    @Override public String description() { return "Ein Vulkankrater: Brücken über glühender Lava – und die Geysire brodeln."; }
    @Override public String icon() { return "MAGMA_BLOCK"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "basalt_deltas"; }
    @Override public int[] skyColors() { return new int[]{0x2A0F12, 0x8C3A1E}; }
    @Override public int minY() { return -4; }
    @Override public int maxY() { return 8; }

    private static final Pal ROCK = Pal.of("blackstone", 5, "basalt[axis=y]", 3, "smooth_basalt", 2, "tuff", 1, "polished_blackstone", 1);
    private static final Pal FLOOR = Pal.of("polished_blackstone_bricks", 6, "cracked_polished_blackstone_bricks", 3,
            "polished_blackstone", 2, "blackstone", 1, "gilded_blackstone", 1);
    private static final Pal RIM = Pal.of("blackstone", 4, "basalt[axis=y]", 3, "smooth_basalt", 2, "polished_blackstone", 2,
            "cracked_polished_blackstone_bricks", 1, "polished_blackstone_bricks", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Gelände: Krater (Lavasee), Rand-Ring, Vulkanberge
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d < 28.0) return -5;
            if (d <= 34.5) return -1 + (Noise.n2(x, z, 4, seed + 6) > 0.84 && d > 30 ? 1 : 0);
            double n = Noise.f2(Math.cos(a) * 30 + 9, Math.sin(a) * 30 + 9, 8, seed);
            double rise = Math.min(1, (d - 34.5) / 4.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            double peak = Noise.n2(a * 6, 0, 1, seed + 4);
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (2 + n * 12 + (peak > 0.6 ? (peak - 0.6) * 38 : 0)));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d < 28.0) return depth == 0 ? "basalt[axis=y]" : "blackstone";
            if (d <= 34.5 && depth == 0) return RIM.pick(c.rnd);
            if (top > 15 && depth == 0) return Noise.rand(x, y, z, 2) < 0.5 ? "smooth_basalt" : "tuff";
            double vein = Noise.n3(x, y, z, 3.0, 55);
            if (vein > 0.78) return "magma_block";
            if (vein < 0.12 && depth > 0) return "lava";
            int band = Math.floorMod(y + (int) (Noise.n2(x, z, 6, 3) * 4), 6);
            return band < 2 ? "basalt[axis=y]" : band < 4 ? "blackstone" : band < 5 ? "tuff" : "smooth_basalt";
        });
        // Lavasee
        for (int x = -29; x <= 29; x++)
            for (int z = -29; z <= 29; z++) if (Math.sqrt(x * x + z * z) < 28.0) {
                c.set(x, -4, z, "lava");
                if (Noise.rand(x, 0, z, 77) < 0.06) c.set(x, -4, z, "magma_block");
            }
        // Innenwand des Kraters zum See: Basaltsäulen-Kante
        for (int x = -30; x <= 30; x++)
            for (int z = -30; z <= 30; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d >= 28.0 && d < 29.0) {
                    for (int y = -4; y <= -2; y++) c.set(x, y, z, Noise.rand(x, y, z, 4) < 0.6 ? "basalt[axis=y]" : "blackstone");
                    if (Noise.rand(x, 9, z, 4) < 0.25) c.set(x, -5 + 3, z, "magma_block");
                }
            }
        center(c);
        c.rot4(() -> bridge(c));
        c.rot4(() -> islandAndSteps(c));
        rimDeco(c);
        backdrop(c, seed);
        Kit.underside(c, 52, -6, 50, Pal.of("blackstone", 5, "basalt[axis=y]", 3, "tuff", 2, "magma_block", 1, "smooth_basalt", 2,
                "nether_gold_ore", 1, "gilded_blackstone", 1), seed + 31);
        Kit.danglers(c, -52, -52, 52, 52, -56, -8, 0.05, "drip");
    }

    private void center(Canvas c) {
        for (int x = -9; x <= 9; x++)
            for (int z = -9; z <= 9; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 9.3) continue;
                c.set(x, -1, z, d > 8.4 ? "polished_blackstone" : d < 1.5 ? "crying_obsidian" : d < 2.5 ? "gold_block" : FLOOR.pick(c.rnd));
                for (int y = -4; y <= -2; y++) c.set(x, y, z, d > 8.4 ? "polished_blackstone_bricks" : "blackstone");
                if (d > 8.4) c.set(x, -5, z, "polished_blackstone_bricks");
            }
        c.set(0, -1, 0, "obsidian");
        c.rot4(() -> {
            // Kante mit umgedrehten Treppen über der Lava
            for (int t = -8; t <= 8; t++) {
                if (Math.abs(t) <= 1) continue;
                int x = (int) Math.round(Math.sqrt(Math.max(0, 9.6 * 9.6 - t * t)));
                c.setIfEmpty(x, -2, t, stairs("polished_blackstone_brick_stairs", "west", true));
            }
            // Basaltsäulen als Deckung, mit Seelaternen
            c.set(6, 0, 6, "polished_basalt[axis=y]");
            c.set(6, 1, 6, "polished_basalt[axis=y]");
            c.set(6, 2, 6, "chiseled_polished_blackstone");
            c.set(6, 3, 6, "soul_lantern[hanging=false]");
            c.set(7, 0, 6, stairs("polished_blackstone_stairs", "west", false));
            c.set(6, 0, 7, stairs("polished_blackstone_stairs", "north", false));
            c.set(7, 0, 2, "blackstone_wall");
            c.set(7, 0, 3, "polished_blackstone_brick_slab[type=bottom]");
            // erhöhtes Podest in der Mitte (eine Stufe)
            for (int t = -3; t <= 3; t++) c.set(4, 0, t, stairs("polished_blackstone_brick_stairs", "west", false));
            c.set(4, 0, 4, "polished_blackstone_brick_slab[type=bottom]");
            c.set(5, 0, 0, "candle[candles=3,lit=true]");
        });
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) c.set(x, 0, z, Math.abs(x) == 3 || Math.abs(z) == 3 ? "polished_blackstone_bricks"
                    : Math.abs(x) + Math.abs(z) <= 1 ? "gilded_blackstone" : "chiseled_polished_blackstone");
        c.set(0, 0, 0, "crying_obsidian");
        c.mark("geyser", 0, 0, 6);
    }

    private void bridge(Canvas c) {
        // entlang +x von r=7 bis r=20, 3 breit, Bögen in die Lava
        for (int x = 9; x <= 29; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean broken = Math.abs(z) == 1 && (x == 14 || x == 15 || x == 21);
                if (broken) { c.set(x, -2, z, stairs("polished_blackstone_brick_stairs", z < 0 ? "south" : "north", true)); continue; }
                c.set(x, -1, z, z == 0 ? FLOOR.pick(c.rnd) : Pal.of("polished_blackstone_bricks", 3, "cracked_polished_blackstone_bricks", 2).pick(c.rnd));
                c.set(x, -2, z, "polished_blackstone_bricks");
            }
            // Brüstung mit Ketten an den Rändern (kurze Stücke)
            if (x % 4 == 1) {
                c.set(x, 0, -2, "polished_blackstone_wall");
                c.set(x, 0, 2, "polished_blackstone_wall");
                c.set(x, -1, -2, "polished_blackstone_bricks");
                c.set(x, -1, 2, "polished_blackstone_bricks");
                c.set(x, 1, -2, "soul_lantern[hanging=false]");
                c.set(x, 1, 2, "soul_lantern[hanging=false]");
            }
        }
        // Bögen: Pfeiler in die Lava
        for (int px : new int[]{13, 19, 25}) {
            for (int y = -5; y <= -3; y++)
                for (int z = -1; z <= 1; z++) c.set(px, y, z, "polished_blackstone_bricks");
            c.set(px - 1, -3, 0, stairs("polished_blackstone_brick_stairs", "east", true));
            c.set(px + 1, -3, 0, stairs("polished_blackstone_brick_stairs", "west", true));
            c.set(px, -3, -2, "magma_block");
        }
        c.set(17, -1, 0, "magma_block");
        c.mark("geyser", 17, 0, 0);
    }

    private void islandAndSteps(Canvas c) {
        // Basaltinsel auf der Diagonale
        int ix = 16, iz = 16;
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 3.8) continue;
                for (int y = -5; y <= -1; y++) c.set(ix + x, y, iz + z, y == -1 ? (d < 1 ? "magma_block" : RIM.pick(c.rnd)) : ROCK.pick(c.rnd));
                if (d > 3.0) c.set(ix + x, -4, iz + z, "basalt[axis=y]");
                if (d < 2.2 && d >= 1) c.set(ix + x, 0, iz + z, "blackstone_slab[type=bottom]");
            }
        c.mark("geyser", ix, 0, iz);
        c.set(ix + 3, 0, iz + 1, "basalt[axis=y]");
        c.set(ix + 3, 1, iz + 1, "basalt[axis=y]");
        c.set(ix + 3, 2, iz + 1, "basalt[axis=y]");
        c.set(ix + 1, 0, iz + 3, "basalt[axis=y]");
        // Trittsteine von beiden Brücken aus
        int[][] steps = {{16, 4}, {16, 7}, {16, 10}, {4, 16}, {7, 16}, {10, 16}};
        for (int[] s : steps) {
            for (int y = -5; y <= -1; y++) c.set(s[0], y, s[1], y == -1 ? "polished_basalt[axis=y]" : "basalt[axis=y]");
        }
    }

    private void rimDeco(Canvas c) {
        c.rot4(() -> {
            // Torpfosten am Brückenkopf
            for (int z : new int[]{-4, 4}) {
                for (int y = 0; y <= 3; y++) c.set(28, y, z, y == 3 ? "chiseled_polished_blackstone" : "polished_blackstone_bricks");
                c.set(28, 4, z, "campfire[lit=true]");
                c.set(27, 2, z, "red_wall_banner[facing=west]");
            }
            // Rand-Geysir auf dem Ring
            c.mark("geyser", 29, 0, 12);
            c.set(29, -1, 12, "magma_block");
            // Käfig mit Skelettschädel und Ketten
            c.set(31, 0, -16, "polished_blackstone_bricks");
            c.set(31, 1, -16, "iron_bars");
            c.set(31, 2, -16, "iron_bars");
            c.set(31, 3, -16, "polished_blackstone_slab[type=bottom]");
            c.set(30, 0, -16, "wither_skeleton_skull[rotation=12]");
            // Obsidian-Obelisk mit Ketten und kleiner Erhöhung
            c.fill(31, -1, 20, 33, -1, 22, "polished_blackstone_bricks");
            c.fill(31, 0, 20, 33, 0, 22, "polished_blackstone_brick_slab[type=bottom]");
            for (int y = 0; y <= 4; y++) c.set(32, y, 21, y == 4 ? "crying_obsidian" : "obsidian");
            c.set(32, 5, 21, "fire");
            c.set(30, 0, 18, "basalt[axis=y]");
            c.set(30, 1, 18, "basalt[axis=y]");
            // niedrige Mauerreste an der Innenkante
            for (int[] p : new int[][]{{25, 8}, {25, 9}, {24, 13}, {21, 17}, {21, 18}})
                c.set(p[0] + 1, 0, p[1], "blackstone_wall");
            Kit.hangLantern(c, 28, 3, -3, 0, true);
        });
        Kit.scatter(c, -35, -35, 35, 35, -2, 0, n -> n.equals("blackstone") || n.equals("smooth_basalt"), 0.05,
                Pal.of("crimson_roots", 2, "nether_sprouts", 1, "crimson_fungus", 1, "fire", 1));
    }

    private void backdrop(Canvas c, long seed) {
        // Lavafälle von den Bergen in Becken am Fuß
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 17);
            int x = (int) Math.round(Math.cos(a) * 40), z = (int) Math.round(Math.sin(a) * 40);
            int t = c.top(x, z, -10, 50);
            if (t == Integer.MIN_VALUE || t < 4) continue;
            int bx = (int) Math.round(Math.cos(a) * 38.5), bz = (int) Math.round(Math.sin(a) * 38.5);
            for (int y = t; y >= -1; y--) {
                double r = 40 - (t - y) * 0.06;
                int qx = (int) Math.round(Math.cos(a) * r), qz = (int) Math.round(Math.sin(a) * r);
                if (c.isEmpty(qx, y, qz)) c.set(qx, y, qz, y == t ? "lava" : "lava[level=8]");
            }
            c.set(bx, -1, bz, "lava");
            c.set(bx, -2, bz, "magma_block");
        }
        // Lavaströme die Hänge hinunter bis in Becken am Kraterrand
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 + 22.5 + (i % 2) * 9);
            double wob = c.rnd.nextDouble() * 3;
            for (double r = 51; r >= 34.8; r -= 0.3) {
                double aa = a + Math.sin(r * 0.5 + wob) * 0.05;
                int x = (int) Math.round(Math.cos(aa) * r), z = (int) Math.round(Math.sin(aa) * r);
                int t = c.top(x, z, -12, 52);
                if (t == Integer.MIN_VALUE) continue;
                c.set(x, t, z, "lava");
                c.set(x, t - 1, z, "magma_block");
                for (int[] d : Kit.DIR) {
                    int nt = c.top(x + d[0], z + d[1], -12, 52);
                    if (nt != Integer.MIN_VALUE && nt <= t && Noise.rand(x + d[0], nt, z + d[1], 8) < 0.5)
                        c.set(x + d[0], nt, z + d[1], "magma_block");
                }
            }
        }
        // Basaltorgeln an der Außenseite der Kraterwand
        for (int i = 0; i < 70; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 35.5 + c.rnd.nextDouble() * 13;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -12, 52);
            if (t == Integer.MIN_VALUE) continue;
            int h = 1 + c.rnd.nextInt(4);
            for (int y = 1; y <= h; y++) c.set(x, t + y, z, y == h && c.rnd.nextBoolean() ? "polished_basalt[axis=y]" : "basalt[axis=y]");
        }
        // Rauchende Schlote (Lagerfeuer auf Gipfeln) und Gesteinsspitzen
        for (int i = 0; i < 44; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 39 + c.rnd.nextDouble() * 11;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -10, 52);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) c.set(x, t + 1, z, "campfire[lit=true,signal_fire=true]");
            else {
                int h = 2 + c.rnd.nextInt(5);
                for (int y = 1; y <= h; y++) c.set(x, t + y, z, y == h ? "pointed_dripstone[vertical_direction=up,thickness=tip]" : "basalt[axis=y]");
            }
        }
    }
}
