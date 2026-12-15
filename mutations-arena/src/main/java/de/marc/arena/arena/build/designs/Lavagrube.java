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
    @Override public int playRadius() { return 26; }
    @Override public int spawnRadius() { return 23; }
    @Override public long time() { return 13600; }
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
        Kit.terrain(c, 0, 40, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d < 21.5) return -5;
            if (d <= 26.5) return -1;
            double n = Noise.f2(Math.cos(a) * 30 + 9, Math.sin(a) * 30 + 9, 8, seed);
            double rise = Math.min(1, (d - 26.5) / 3.0);
            double fall = Math.max(0, Math.min(1, (39.5 - d) / 4.5));
            double peak = Noise.n2(a * 6, 0, 1, seed + 4);
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (2 + n * 9 + (peak > 0.6 ? (peak - 0.6) * 30 : 0)));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d < 21.5) return depth == 0 ? "basalt[axis=y]" : "blackstone";
            if (d <= 26.5 && depth == 0) return RIM.pick(c.rnd);
            if (top > 12 && depth == 0) return Noise.rand(x, y, z, 2) < 0.5 ? "smooth_basalt" : "tuff";
            double vein = Noise.n3(x, y, z, 3.0, 55);
            if (vein > 0.78) return "magma_block";
            if (vein < 0.12 && depth > 0) return "lava";
            int band = Math.floorMod(y + (int) (Noise.n2(x, z, 6, 3) * 4), 6);
            return band < 2 ? "basalt[axis=y]" : band < 4 ? "blackstone" : band < 5 ? "tuff" : "smooth_basalt";
        });
        // Lavasee
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) if (Math.sqrt(x * x + z * z) < 21.5) {
                c.set(x, -4, z, "lava");
                if (Noise.rand(x, 0, z, 77) < 0.06) c.set(x, -4, z, "magma_block");
            }
        // Innenwand des Kraters zum See: Basaltsäulen-Kante
        for (int x = -23; x <= 23; x++)
            for (int z = -23; z <= 23; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d >= 21.5 && d < 22.5) {
                    for (int y = -4; y <= -2; y++) c.set(x, y, z, Noise.rand(x, y, z, 4) < 0.6 ? "basalt[axis=y]" : "blackstone");
                    if (Noise.rand(x, 9, z, 4) < 0.25) c.set(x, -5 + 3, z, "magma_block");
                }
            }
        center(c);
        c.rot4(() -> bridge(c));
        c.rot4(() -> islandAndSteps(c));
        rimDeco(c);
        backdrop(c, seed);
        Kit.underside(c, 40, -6, 40, Pal.of("blackstone", 5, "basalt[axis=y]", 3, "tuff", 2, "magma_block", 1, "smooth_basalt", 2,
                "nether_gold_ore", 1, "gilded_blackstone", 1), seed + 31);
        Kit.danglers(c, -40, -40, 40, 40, -48, -8, 0.05, "drip");
    }

    private void center(Canvas c) {
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 7.3) continue;
                c.set(x, -1, z, d > 6.4 ? "polished_blackstone" : d < 1.5 ? "crying_obsidian" : d < 2.5 ? "gold_block" : FLOOR.pick(c.rnd));
                for (int y = -4; y <= -2; y++) c.set(x, y, z, d > 6.4 ? "polished_blackstone_bricks" : "blackstone");
                if (d > 6.4) c.set(x, -5, z, "polished_blackstone_bricks");
            }
        c.set(0, -1, 0, "obsidian");
        c.rot4(() -> {
            // Kante mit umgedrehten Treppen über der Lava
            for (int t = -6; t <= 6; t++) {
                if (Math.abs(t) <= 1) continue;
                int x = (int) Math.round(Math.sqrt(Math.max(0, 7.6 * 7.6 - t * t)));
                c.setIfEmpty(x, -2, t, stairs("polished_blackstone_brick_stairs", "west", true));
            }
            // Basaltsäulen als Deckung, mit Seelaternen
            c.set(4, 0, 4, "polished_basalt[axis=y]");
            c.set(4, 1, 4, "polished_basalt[axis=y]");
            c.set(4, 2, 4, "chiseled_polished_blackstone");
            c.set(4, 3, 4, "soul_lantern[hanging=false]");
            c.set(5, 0, 4, stairs("polished_blackstone_stairs", "west", false));
            c.set(4, 0, 5, stairs("polished_blackstone_stairs", "north", false));
            c.set(3, 0, 1, "blackstone_wall");
            c.set(1, 0, 3, "blackstone_wall");
        });
        // Glut-Schale in der Mitte
        c.mark("geyser", 0, 0, 3);
    }

    private void bridge(Canvas c) {
        // entlang +x von r=7 bis r=20, 3 breit, Bögen in die Lava
        for (int x = 7; x <= 22; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean broken = Math.abs(z) == 1 && (x == 11 || x == 12 || x == 16);
                if (broken) { c.set(x, -2, z, stairs("polished_blackstone_brick_stairs", z < 0 ? "south" : "north", true)); continue; }
                c.set(x, -1, z, z == 0 ? FLOOR.pick(c.rnd) : Pal.of("polished_blackstone_bricks", 3, "cracked_polished_blackstone_bricks", 2).pick(c.rnd));
                c.set(x, -2, z, "polished_blackstone_bricks");
            }
            // Brüstung mit Ketten an den Rändern (kurze Stücke)
            if (x % 4 == 2) {
                c.set(x, 0, -2, "polished_blackstone_wall");
                c.set(x, 0, 2, "polished_blackstone_wall");
                c.set(x, -1, -2, "polished_blackstone_bricks");
                c.set(x, -1, 2, "polished_blackstone_bricks");
                c.set(x, 1, -2, "soul_lantern[hanging=false]");
                c.set(x, 1, 2, "soul_lantern[hanging=false]");
            }
        }
        // Bögen: Pfeiler in die Lava
        for (int px : new int[]{10, 15}) {
            for (int y = -5; y <= -3; y++)
                for (int z = -1; z <= 1; z++) c.set(px, y, z, "polished_blackstone_bricks");
            c.set(px - 1, -3, 0, stairs("polished_blackstone_brick_stairs", "east", true));
            c.set(px + 1, -3, 0, stairs("polished_blackstone_brick_stairs", "west", true));
            c.set(px, -3, -2, "magma_block");
        }
        c.set(13, -1, 0, "magma_block");
        c.mark("geyser", 13, 0, 0);
    }

    private void islandAndSteps(Canvas c) {
        // Basaltinsel auf der Diagonale
        int ix = 12, iz = 12;
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 2.9) continue;
                for (int y = -5; y <= -1; y++) c.set(ix + x, y, iz + z, y == -1 ? (d < 1 ? "magma_block" : RIM.pick(c.rnd)) : ROCK.pick(c.rnd));
                if (d > 2.2) c.set(ix + x, -4, iz + z, "basalt[axis=y]");
            }
        c.mark("geyser", ix, 0, iz);
        c.set(ix + 2, 0, iz + 1, "basalt[axis=y]");
        c.set(ix + 2, 1, iz + 1, "basalt[axis=y]");
        c.set(ix + 1, 0, iz + 2, "blackstone_slab[type=bottom]");
        // Trittsteine von beiden Brücken aus
        int[][] steps = {{12, 4}, {12, 7}, {4, 12}, {7, 12}};
        for (int[] s : steps) {
            for (int y = -5; y <= -1; y++) c.set(s[0], y, s[1], y == -1 ? "polished_basalt[axis=y]" : "basalt[axis=y]");
        }
    }

    private void rimDeco(Canvas c) {
        c.rot4(() -> {
            // Torpfosten am Brückenkopf
            for (int z : new int[]{-3, 3}) {
                for (int y = 0; y <= 3; y++) c.set(21, y, z, y == 3 ? "chiseled_polished_blackstone" : "polished_blackstone_bricks");
                c.set(21, 4, z, "campfire[lit=true]");
                c.set(20, 2, z, "red_wall_banner[facing=west]");
            }
            // Rand-Geysir auf dem Ring
            c.mark("geyser", 22, 0, 9);
            c.set(22, -1, 9, "magma_block");
            // Käfig mit Skelettschädel und Ketten
            c.set(24, 0, -12, "polished_blackstone_bricks");
            c.set(24, 1, -12, "iron_bars");
            c.set(24, 2, -12, "iron_bars");
            c.set(24, 3, -12, "polished_blackstone_slab[type=bottom]");
            c.set(23, 0, -12, "wither_skeleton_skull[rotation=12]");
            // niedrige Mauerreste an der Innenkante
            for (int[] p : new int[][]{{19, 6}, {19, 7}, {18, 10}, {16, 13}})
                c.set(p[0] + 1, 0, p[1], "blackstone_wall");
            Kit.hangLantern(c, 21, 3, -2, 0, true);
        });
        Kit.scatter(c, -27, -27, 27, 27, -2, -1, n -> n.equals("blackstone") || n.equals("smooth_basalt"), 0.05,
                Pal.of("crimson_roots", 2, "nether_sprouts", 1, "crimson_fungus", 1, "fire", 1));
    }

    private void backdrop(Canvas c, long seed) {
        // Lavafälle von den Bergen in Becken am Fuß
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 17);
            int x = (int) Math.round(Math.cos(a) * 31), z = (int) Math.round(Math.sin(a) * 31);
            int t = c.top(x, z, -10, 40);
            if (t == Integer.MIN_VALUE || t < 4) continue;
            int bx = (int) Math.round(Math.cos(a) * 29.5), bz = (int) Math.round(Math.sin(a) * 29.5);
            for (int y = t; y >= -1; y--) {
                double r = 31 - (t - y) * 0.06;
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
            for (double r = 39; r >= 26.8; r -= 0.3) {
                double aa = a + Math.sin(r * 0.5 + wob) * 0.05;
                int x = (int) Math.round(Math.cos(aa) * r), z = (int) Math.round(Math.sin(aa) * r);
                int t = c.top(x, z, -12, 40);
                if (t == Integer.MIN_VALUE) continue;
                c.set(x, t, z, "lava");
                c.set(x, t - 1, z, "magma_block");
                for (int[] d : Kit.DIR) {
                    int nt = c.top(x + d[0], z + d[1], -12, 40);
                    if (nt != Integer.MIN_VALUE && nt <= t && Noise.rand(x + d[0], nt, z + d[1], 8) < 0.5)
                        c.set(x + d[0], nt, z + d[1], "magma_block");
                }
            }
        }
        // Basaltorgeln an der Außenseite der Kraterwand
        for (int i = 0; i < 40; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 27.5 + c.rnd.nextDouble() * 10;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -12, 40);
            if (t == Integer.MIN_VALUE) continue;
            int h = 1 + c.rnd.nextInt(4);
            for (int y = 1; y <= h; y++) c.set(x, t + y, z, y == h && c.rnd.nextBoolean() ? "polished_basalt[axis=y]" : "basalt[axis=y]");
        }
        // Rauchende Schlote (Lagerfeuer auf Gipfeln) und Gesteinsspitzen
        for (int i = 0; i < 26; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 30 + c.rnd.nextDouble() * 8;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -10, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 3 == 0) c.set(x, t + 1, z, "campfire[lit=true,signal_fire=true]");
            else {
                int h = 2 + c.rnd.nextInt(5);
                for (int y = 1; y <= h; y++) c.set(x, t + y, z, y == h ? "pointed_dripstone[vertical_direction=up,thickness=tip]" : "basalt[axis=y]");
            }
        }
    }
}
