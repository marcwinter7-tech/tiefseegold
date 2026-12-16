package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Netherfestung: erhöhter Festungshof aus Netherziegeln, umgeben von einem Lavagraben mit vier Brücken,
 * draußen Karmesinwald, Netherwarzen-Beete und Basaltsäulen. Im Hintergrund glühende Netherfelsen.
 */
public final class Netherfestung extends ArenaDesign {

    @Override public String id() { return "netherfestung"; }
    @Override public String displayName() { return "Netherfestung"; }
    @Override public String description() { return "Ein Festungshof über dem Lavagraben – haltet die Brücken, bevor sie einstürzen."; }
    @Override public String icon() { return "NETHER_BRICKS"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "nether_wastes"; }
    @Override public int[] skyColors() { return new int[]{0x2A0707, 0x8C2416}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    /** Halbe Kantenlänge des Festungshofs (erhöht, y = 0). */
    static final int H = 14;
    /** Lavagraben zwischen H+1 und H+3. */
    static final int M0 = H + 1, M1 = H + 3;

    private static final Pal GROUND = Pal.of("netherrack", 6, "crimson_nylium", 4, "soul_soil", 1, "nether_wart_block", 1, "blackstone", 1);
    private static final Pal BRICK = Pal.of("nether_bricks", 8, "cracked_nether_bricks", 2, "chiseled_nether_bricks", 1);
    private static final Pal ROCK = Pal.of("netherrack", 6, "blackstone", 2, "basalt[axis=y]", 1, "magma_block", 1, "nether_quartz_ore", 1,
            "nether_gold_ore", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1 + (Noise.n2(x, z, 5, seed + 2) > 0.82 && d > 24 && d < 33 ? 1 : 0);
            double n = Noise.f2(Math.cos(a) * 30 + 5, Math.sin(a) * 30 + 5, 8, seed);
            double peak = Noise.n2(a * 6, 0, 1, seed + 4);
            double rise = Math.min(1, (d - 36) / 4.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.7) * (4 + n * 14 + (peak > 0.6 ? (peak - 0.6) * 40 : 0)));
        }, 3, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (depth == 0) {
                if (d <= 36) return GROUND.pick(c.rnd);
                double v = Noise.rand(x, y, z, 3);
                return top > 14 ? (v < 0.5 ? "blackstone" : "basalt[axis=y]") : v < 0.55 ? "crimson_nylium" : v < 0.7 ? "warped_nylium" : "netherrack";
            }
            double v = Noise.n3(x, y, z, 3.0, 17);
            if (v > 0.8) return "magma_block";
            if (v < 0.1) return "nether_quartz_ore";
            int band = Math.floorMod(y + (int) (Noise.n2(x, z, 6, 2) * 3), 7);
            return band < 4 ? "netherrack" : band < 5 ? "blackstone" : band < 6 ? "basalt[axis=y]" : "netherrack";
        });
        moat(c);
        courtyard(c);
        c.rot4(() -> bridge(c));
        c.rot4(() -> towers(c));
        c.rot4(() -> walls(c));
        center(c);
        outside(c);
        backdrop(c, seed);
        Kit.underside(c, 52, -4, 48, ROCK, seed + 9);
        // Trauerranken und Glowstone unter der Insel
        for (int x = -50; x <= 50; x++)
            for (int z = -50; z <= 50; z++) {
                int low = Integer.MIN_VALUE;
                for (int y = -60; y <= -3; y++) if (!c.isEmpty(x, y, z)) { low = y; break; }
                if (low == Integer.MIN_VALUE) continue;
                double r = Noise.rand(x, 0, z, seed + 21);
                if (r < 0.07) {
                    int len = 1 + (int) (Noise.rand(x, 1, z, seed) * 5);
                    for (int k = 1; k <= len; k++) c.set(x, low - k, z, k == len ? "weeping_vines" : "weeping_vines_plant");
                } else if (r < 0.085) c.set(x, low - 1, z, "glowstone");
            }
    }

    // ------------------------------------------------------------------ Graben und Hof

    private void moat(Canvas c) {
        for (int x = -M1; x <= M1; x++)
            for (int z = -M1; z <= M1; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m < M0 || m > M1) continue;
                c.set(x, -1, z, "air");
                c.set(x, -2, z, "lava");
                c.set(x, -3, z, Noise.rand(x, 0, z, 5) < 0.3 ? "magma_block" : "blackstone");
                // Grabenwand außen: Netherziegel
                if (m == M1) c.set(x, -1, z, "nether_brick_slab[type=top]");
            }
        // Außenkante des Grabens
        for (int x = -M1 - 1; x <= M1 + 1; x++)
            for (int z = -M1 - 1; z <= M1 + 1; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != M1 + 1) continue;
                c.set(x, -1, z, "polished_blackstone_bricks");
                c.set(x, -2, z, "nether_bricks");
            }
        // Ecken: Glutblöcke für den Vulkan-Ausbruch
        c.rot4(() -> c.mark("geyser", M0 + 1, -1, M0 + 1));
    }

    private void courtyard(Canvas c) {
        for (int x = -H; x <= H; x++)
            for (int z = -H; z <= H; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                String s;
                if (m == H) s = "red_nether_bricks";
                else if (m == H - 1) s = "chiseled_nether_bricks";
                else if (Math.abs(x) <= 1 || Math.abs(z) <= 1) s = "polished_blackstone_bricks";
                else s = ((x + 40) / 2 + (z + 40) / 2) % 2 == 0 ? BRICK.pick(c.rnd) : "red_nether_bricks";
                c.set(x, 0, z, s);
                c.set(x, -1, z, "nether_bricks");
                c.set(x, -2, z, "nether_bricks");
            }
        // Risse und Glut zwischen den Platten
        for (int i = 0; i < 70; i++) {
            int x = c.rnd.nextInt(2 * H - 3) - H + 2, z = c.rnd.nextInt(2 * H - 3) - H + 2;
            if (Math.abs(x) <= 3 && Math.abs(z) <= 3) continue;
            c.set(x, 0, z, c.rnd.nextInt(4) == 0 ? "magma_block" : "cracked_nether_bricks");
        }
    }

    /** Brücke über den Graben auf der +x-Achse, drei breit, mit Zaungeländer. Bricht beim Ereignis ein. */
    private void bridge(Canvas c) {
        int idx = c.rotation();
        for (int x = M0; x <= M1; x++)
            for (int z = -1; z <= 1; z++) {
                c.set(x, -1, z, z == 0 ? "polished_blackstone_bricks" : "nether_bricks");
                c.mark("bridge" + idx, x, -1, z);
            }
        // Stufe hinauf zum Hof
        for (int z = -1; z <= 1; z++) c.set(H + 1, -1, z, "nether_bricks");
        for (int z = -1; z <= 1; z++) c.set(H, 0, z, stairs("nether_brick_stairs", "west", false));
        for (int z : new int[]{-2, 2}) {
            for (int x = M0; x <= M1; x++) {
                c.set(x, -1, z, "nether_bricks");
                c.set(x, 0, z, "nether_brick_fence");
            }
            c.set(M1 + 1, 0, z, "chiseled_nether_bricks");
            c.set(M1 + 1, 1, z, "soul_lantern[hanging=false]");
        }
        // Torbogen über dem Brückenkopf
        for (int z : new int[]{-3, 3})
            for (int y = 1; y <= 5; y++) c.set(H, y, z, y == 5 ? "chiseled_nether_bricks" : "nether_bricks");
        for (int z = -3; z <= 3; z++) c.set(H, 6, z, z % 2 == 0 ? "red_nether_brick_slab[type=bottom]" : "nether_bricks");
        c.set(H, 5, -2, stairs("nether_brick_stairs", "south", true));
        c.set(H, 5, 2, stairs("nether_brick_stairs", "north", true));
        c.set(H, 5, 0, "nether_bricks");
        Kit.hangLantern(c, H, 4, 0, 1, true);
        c.set(H + 1, 4, -3, "red_wall_banner[facing=east]");
        c.set(H + 1, 4, 3, "red_wall_banner[facing=east]");
    }

    /** Ecktürme der Festung: hohl, mit Zinnen, Leiter innen zur Wehrplattform. */
    private void towers(Canvas c) {
        int cx = H - 2, cz = H - 2, top = 8;
        for (int x = cx - 2; x <= cx + 2; x++)
            for (int z = cz - 2; z <= cz + 2; z++) {
                boolean edge = Math.abs(x - cx) == 2 || Math.abs(z - cz) == 2;
                for (int y = 1; y <= top; y++) {
                    if (!edge && y < top) { c.clear(x, y, z); continue; }
                    c.set(x, y, z, y == top ? "nether_bricks" : (y == 4 && edge && (x == cx || z == cz)) ? "nether_brick_fence" : BRICK.pick(c.rnd));
                }
                if (edge) {
                    boolean merlon = ((x + z) & 1) == 0;
                    c.set(x, top + 1, z, merlon ? "nether_bricks" : "nether_brick_fence");
                    if (merlon) c.set(x, top + 2, z, "nether_brick_slab[type=bottom]");
                }
            }
        // Eingang zur Hofmitte und Leiter innen
        c.clear(cx - 2, 1, cz);
        c.clear(cx - 2, 2, cz);
        for (int y = 1; y < top; y++) c.set(cx + 1, y, cz, "ladder[facing=west]");
        c.clear(cx + 1, top, cz);
        c.set(cx, top + 1, cz, "soul_campfire[lit=true]");
        c.set(cx, 1, cz - 1, "chest[facing=west]");
        c.set(cx - 3, 3, cz, "soul_wall_torch[facing=west]");
        c.set(cx + 3, 6, cz - 1, "red_wall_banner[facing=east]");
    }

    /** Halbhohe Mauerstücke mit Zaunfenstern zwischen Turm und Tor – Deckung am Hofrand. */
    private void walls(Canvas c) {
        for (int z = -9; z <= -5; z++) {
            c.set(H - 1, 1, z, BRICK.pick(c.rnd));
            c.set(H - 1, 2, z, z == -7 ? "nether_brick_fence" : "nether_brick_slab[type=bottom]");
        }
        for (int z = 5; z <= 8; z++) c.set(H - 1, 1, z, z == 6 ? "nether_brick_fence" : "nether_brick_slab[type=bottom]");
        // Feuerschalen im Hof
        c.set(8, 1, 8, "chiseled_nether_bricks");
        c.set(8, 2, 8, "soul_campfire[lit=true]");
        c.set(9, 1, 8, stairs("nether_brick_stairs", "west", false));
        c.set(8, 1, 9, stairs("nether_brick_stairs", "north", false));
        // Säulen mit Ketten und Seelenlaternen
        for (int y = 1; y <= 4; y++) c.set(6, y, -10, y == 4 ? "chiseled_nether_bricks" : "nether_brick_wall");
        Kit.hangLantern(c, 6, 3, -9, 1, true);
        c.set(5, 1, -10, "wither_skeleton_skull[rotation=4]");
        // kleines Netherwarzen-Beet im Hof
        for (int z = 3; z <= 5; z++) {
            c.set(10, 0, z, "soul_sand");
            c.set(10, 1, z, "nether_wart[age=3]");
        }
        c.set(11, 1, 4, "nether_brick_fence");
    }

    private void center(Canvas c) {
        // Erhöhtes Podest (eine weitere Stufe) mit Seelenfeuer-Ring – die Mitte bleibt begehbar
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 4.3) continue;
                c.set(x, 1, z, d > 3.4 ? "red_nether_brick_slab[type=bottom]" : d < 1.2 ? "gilded_blackstone" : "polished_blackstone");
            }
        c.set(0, 1, 0, "chiseled_polished_blackstone");
        c.rot4(() -> {
            c.set(3, 1, 0, "polished_blackstone");
            c.set(3, 2, 0, "soul_lantern[hanging=false]");
            c.set(5, 1, 5, "nether_brick_fence");
            c.set(5, 2, 5, "nether_brick_fence");
            c.set(5, 3, 5, "lantern[hanging=false]");
        });
    }

    // ------------------------------------------------------------------ Außenbereich

    private void outside(Canvas c) {
        c.rot4(() -> {
            hugeFungus(c, 26, 14, 7, "crimson_stem", "nether_wart_block");
            hugeFungus(c, 21, -24, 6, "warped_stem", "warped_wart_block");
            // Basaltorgel als Deckung
            int[][] cols = {{27, -6, 3}, {28, -5, 2}, {27, -4, 1}, {22, 22, 2}};
            for (int[] p : cols)
                for (int y = 0; y < p[2]; y++) c.set(p[0], y, p[1], y == p[2] - 1 ? "polished_basalt[axis=y]" : "basalt[axis=y]");
            // Netherwarzen-Feld mit Zaun
            for (int x = 30; x <= 32; x++)
                for (int z = 6; z <= 10; z++) {
                    if (x * x + z * z > 34 * 34) continue;
                    c.set(x, -1, z, "soul_sand");
                    c.set(x, 0, z, "nether_wart[age=" + (1 + (int) (Noise.rand(x, 0, z, 3) * 2.9)) + "]");
                }
            // Lavatümpel (flach) mit Magmarand – Geysir-Punkt
            for (int[] q : new int[][]{{24, 4}, {25, 4}, {24, 5}}) { c.set(q[0], -1, q[1], "lava"); c.set(q[0], -2, q[1], "magma_block"); }
            c.mark("geyser", 25, 0, 5);
            c.set(25, -1, 5, "magma_block");
            // Weg vom Startpunkt zur Brücke
            for (int x = M1 + 2; x <= 33; x++)
                for (int z = -1; z <= 1; z++) c.set(x, -1, z, Pal.of("soul_soil", 2, "blackstone", 2, "polished_blackstone_bricks", 1).pick(c.rnd));
            Kit.lampPost(c, 23, 0, 2, 2, "nether_brick_fence", true);
            Kit.lampPost(c, 23, 0, -2, 2, "nether_brick_fence", true);
        });
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("crimson_nylium") || n.equals("warped_nylium"), 0.25,
                Pal.of("crimson_roots", 4, "crimson_fungus", 2, "warped_roots", 2, "warped_fungus", 1, "nether_sprouts", 2));
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("soul_soil"), 0.025, Pal.of("soul_fire", 1));
    }

    /** Riesenpilz aus Stängeln mit Warzenhut, Leuchtpilzen und Trauerranken. */
    private void hugeFungus(Canvas c, int x, int z, int h, String stem, String wart) {
        for (int y = 0; y < h; y++) c.set(x, y, z, stem + "[axis=y]");
        for (int[] d : Kit.DIR) c.set(x + d[0], 0, z + d[1], stem + "[axis=y]");
        for (int dy = 0; dy <= 2; dy++) {
            double r = dy == 0 ? 3.2 : dy == 1 ? 2.4 : 1.4;
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    if (dx * dx + dz * dz > r * r + 0.4) continue;
                    c.set(x + dx, h + dy, z + dz, Noise.rand(x + dx, h + dy, z + dz, 7) < 0.08 ? "shroomlight" : wart);
                    if (dy == 0 && dx * dx + dz * dz > (r - 1) * (r - 1) && Noise.rand(x + dx, 1, z + dz, 2) < 0.4) {
                        int len = 1 + (int) (Noise.rand(x + dx, 2, z + dz, 2) * 3);
                        String vine = stem.startsWith("warped") ? "twisting_vines" : "weeping_vines";
                        if (!stem.startsWith("warped"))
                            for (int k = 1; k <= len; k++) c.setIfEmpty(x + dx, h - k, z + dz, k == len ? vine : vine + "_plant");
                    }
                }
        }
    }

    private void backdrop(Canvas c, long seed) {
        // Lavafälle von den Felsen
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 25);
            int t = c.top((int) Math.round(Math.cos(a) * 41), (int) Math.round(Math.sin(a) * 41), -10, 60);
            if (t == Integer.MIN_VALUE || t < 4) continue;
            for (int y = t; y >= -1; y--) {
                double r = 41 - (t - y) * 0.07;
                int qx = (int) Math.round(Math.cos(a) * r), qz = (int) Math.round(Math.sin(a) * r);
                if (c.isEmpty(qx, y, qz)) c.set(qx, y, qz, y == t ? "lava" : "lava[level=8]");
            }
        }
        // Riesenpilze, Glowstone-Trauben und Basaltspitzen auf den Hängen
        for (int i = 0; i < 70; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, r = 39 + c.rnd.nextDouble() * 11;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -10, 60);
            if (t == Integer.MIN_VALUE) continue;
            switch (i % 4) {
                case 0 -> { c.set(x, t + 1, z, "glowstone"); c.setIfEmpty(x, t + 2, z, "glowstone"); }
                case 1 -> { for (int y = 1; y <= 2 + c.rnd.nextInt(5); y++) c.set(x, t + y, z, "basalt[axis=y]"); }
                case 2 -> c.set(x, t + 1, z, "glowstone");
                default -> c.set(x, t + 1, z, c.rnd.nextBoolean() ? "crimson_fungus" : "fire");
            }
        }
        // Riesenpilze stehen auf dem Gelände (Höhe nachträglich korrigieren)
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10 + 0.3, r = 42 + (i % 3) * 3;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -10, 60);
            if (t == Integer.MIN_VALUE) continue;
            int h = 8 + (i % 4) * 2;
            for (int y = 1; y <= h; y++) c.set(x, t + y, z, (i % 2 == 0 ? "crimson_stem" : "warped_stem") + "[axis=y]");
            c.disc(x, t + h + 1, z, 3.8, Pal.of(i % 2 == 0 ? "nether_wart_block" : "warped_wart_block", 8, "shroomlight", 1));
            c.disc(x, t + h + 2, z, 2.4, Pal.of(i % 2 == 0 ? "nether_wart_block" : "warped_wart_block"));
        }
    }
}
