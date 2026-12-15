package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import java.util.HashSet;
import java.util.Set;

import static de.marc.arena.arena.build.Kit.stairs;

/** Schwebende Inseln: sechs Inseln im Kreis um eine Schrein-Insel, verbunden durch schmale Brücken über dem Nichts. */
public final class SchwebendeInseln extends ArenaDesign {

    @Override public String id() { return "schwebende_inseln"; }
    @Override public String displayName() { return "Schwebende Inseln"; }
    @Override public String description() { return "Inseln über dem Nichts, schmale Brücken – Rückstoß ist hier tödlich."; }
    @Override public String icon() { return "GRASS_BLOCK"; }
    @Override public int playRadius() { return 27; }
    @Override public int spawnRadius() { return 20; }
    @Override public long time() { return 4000; }
    @Override public String biome() { return "meadow"; }
    @Override public int[] skyColors() { return new int[]{0x4F86E8, 0xD6ECFF}; }
    @Override public int minY() { return -4; }
    @Override public int maxY() { return 8; }
    @Override public int voidDepth() { return 22; }

    static final int OUTER_R = 20;
    private static final Pal TOP = Pal.of("grass_block", 8, "moss_block", 2, "coarse_dirt", 1, "podzol", 1);
    private static final Pal SUB = Pal.of("dirt", 4, "coarse_dirt", 1, "rooted_dirt", 1);
    private static final Pal ROCK = Pal.of("stone", 5, "andesite", 3, "tuff", 2, "cobblestone", 1, "mossy_cobblestone", 1,
            "diorite", 1, "copper_ore", 1, "coal_ore", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Zentrale Schrein-Insel
        Kit.floatingIsland(c, 0, -1, 0, 8.5, 16, TOP, SUB, ROCK, seed);
        shrine(c);
        // Sechs äußere Inseln + Brücken
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60);
            int ix = (int) Math.round(Math.cos(a) * OUTER_R), iz = (int) Math.round(Math.sin(a) * OUTER_R);
            Kit.floatingIsland(c, ix, -1, iz, 5.2, 11, TOP, SUB, ROCK, seed + 10 + i);
            outerDeco(c, ix, iz, a, i);
            bridge(c, a, 8, OUTER_R - 4, i);
        }
        // Trittsteine zwischen benachbarten Inseln
        for (int i = 0; i < 6; i++) {
            double a0 = Math.toRadians(i * 60 + 14), a1 = Math.toRadians(i * 60 + 46);
            for (int k = 0; k <= 4; k++) {
                double a = a0 + (a1 - a0) * k / 4.0;
                int x = (int) Math.round(Math.cos(a) * (OUTER_R + 0.5)), z = (int) Math.round(Math.sin(a) * (OUTER_R + 0.5));
                int y = -1 + (k == 2 ? 1 : 0);
                c.set(x, y, z, k == 2 ? "mossy_stone_bricks" : "moss_block");
                c.set(x, y - 1, z, "stone");
                c.set(x, y - 2, z, k % 2 == 0 ? "cobblestone_wall" : "hanging_roots");
                if (k == 2) c.set(x, y + 1, z, "moss_carpet");
            }
        }
        // Hängende Wurzeln und Ranken unter allen Inseln
        Kit.danglers(c, -30, -30, 30, 30, -20, -2, 0.18, "roots");
        Kit.danglers(c, -30, -30, 30, 30, -20, -2, 0.06, "vines");
        backdrop(c, seed);
        Kit.scatter(c, -28, -28, 28, 28, -2, -1, n -> n.equals("grass_block") || n.equals("moss_block"), 0.4,
                Pal.of("short_grass", 10, "dandelion", 2, "poppy", 1, "azure_bluet", 2, "oxeye_daisy", 2, "tall:tall_grass", 2,
                        "fern", 2, "cornflower", 1, "pink_petals[facing=south,flower_amount=2]", 1));
    }

    private void shrine(Canvas c) {
        // Gestufte Plattform
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 5.3) c.set(x, -1, z, d > 4.4 ? "stone_bricks" : Pal.of("polished_andesite", 2, "andesite", 1, "mossy_stone_bricks", 1).pick(c.rnd));
                if (d <= 2.4) c.set(x, 0, z, d > 1.4 ? "stone_brick_slab[type=bottom]" : "chiseled_stone_bricks");
            }
        // Schwebender Kristall über der Mitte
        c.set(0, 1, 0, "lodestone");
        c.set(0, 5, 0, "amethyst_block");
        c.set(0, 6, 0, "amethyst_cluster[facing=up]");
        c.set(0, 4, 0, "amethyst_cluster[facing=down]");
        // Ruinen-Säulen im Ring (Deckung), 6-fach
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 30);
            int x = (int) Math.round(Math.cos(a) * 6), z = (int) Math.round(Math.sin(a) * 6);
            int h = i % 2 == 0 ? 4 : 2;
            for (int y = 0; y < h; y++) c.set(x, y, z, y == 0 ? "chiseled_stone_bricks" : Pal.of("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks").pick(c.rnd));
            if (h == 4) {
                c.set(x, 4, z, "stone_brick_slab[type=bottom]");
                Kit.hangLantern(c, x, 3, z, 0, false);
                c.set(x, 3, z, "chiseled_stone_bricks");
                c.set(x, 4, z, "lantern[hanging=false]");
            } else c.set(x, 2, z, "moss_carpet");
            c.setIfEmpty(x + 1, 0, z, "vine[west=true]");
        }
    }

    private void outerDeco(Canvas c, int ix, int iz, double a, int i) {
        // Kleiner Baum auf der Außenseite, Ruine und Laterne
        int tx = ix + (int) Math.round(Math.cos(a) * 2.5), tz = iz + (int) Math.round(Math.sin(a) * 2.5);
        double side = a + Math.PI / 2;
        int tx2 = tx + (int) Math.round(Math.cos(side) * 2), tz2 = tz + (int) Math.round(Math.sin(side) * 2);
        switch (i % 3) {
            case 0 -> Kit.oak(c, tx2, 0, tz2, 5, "birch_log", "birch_leaves", c.rnd);
            case 1 -> Kit.bigTree(c, tx2, 0, tz2, 4, "oak_log", "oak_wood", "oak_leaves", c.rnd, 2.4);
            default -> Kit.bigTree(c, tx2, 0, tz2, 3, "oak_log", "oak_wood", "flowering_azalea_leaves", c.rnd, 2.2);
        }
        int rx = tx - (int) Math.round(Math.cos(side) * 2), rz = tz - (int) Math.round(Math.sin(side) * 2);
        c.set(rx, 0, rz, "mossy_stone_bricks");
        c.set(rx, 1, rz, "cracked_stone_bricks");
        c.set(rx, 2, rz, "stone_brick_slab[type=bottom]");
        c.setIfEmpty(rx, 0, rz + 1, "mossy_stone_brick_slab[type=bottom]");
        // Laterne am Brückenkopf
        int bx = ix - (int) Math.round(Math.cos(a) * 3), bz = iz - (int) Math.round(Math.sin(a) * 3);
        int lx = bx + (int) Math.round(Math.cos(side) * 2), lz = bz + (int) Math.round(Math.sin(side) * 2);
        Kit.lampPost(c, lx, 0, lz, 2, "spruce_fence", false);
        c.set(lx, 0, lz, "spruce_log[axis=y]");
        // Banner der Seite (abwechselnd)
        c.setIfEmpty(lx, 1, lz, "spruce_fence");
    }

    /** Brücke vom Zentrum nach außen: 2 breit, Planken mit Lücke und Hängelaternen. */
    private void bridge(Canvas c, double a, int r0, int r1, int idx) {
        Set<Long> done = new HashSet<>();
        double cx = Math.cos(a), cz = Math.sin(a), px = -cz, pz = cx;
        for (double r = r0; r <= r1; r += 0.25) {
            for (double w : new double[]{-0.5, 0.5}) {
                int x = (int) Math.round(cx * r + px * w), z = (int) Math.round(cz * r + pz * w);
                if (!done.add(Canvas.key(x, 0, z))) continue;
                boolean gap = Math.abs(r - (r0 + r1) / 2.0) < 0.6;
                if (gap) continue;
                if (!c.isEmpty(x, -1, z)) continue;  // Insel selbst nicht überschreiben
                String plank = Noise.rand(x, 0, z, 5) < 0.25 ? "stripped_spruce_wood[axis=y]" : "spruce_planks";
                c.set(x, -1, z, plank);
                c.mark("bridge" + idx, x, -1, z);
                c.setIfEmpty(x, -2, z, Noise.rand(x, 1, z, 5) < 0.5 ? "spruce_slab[type=top]" : "air");
            }
        }
        // Seil-Pfosten an den Brückenenden
        for (int end : new int[]{r0 + 1, r1 - 1})
            for (double w : new double[]{-1.6, 1.6}) {
                int x = (int) Math.round(cx * end + px * w), z = (int) Math.round(cz * end + pz * w);
                c.set(x, -1, z, "spruce_log[axis=y]");
                c.set(x, 0, z, "spruce_fence");
                c.set(x, 1, z, "lantern[hanging=false]");
            }
    }

    private void backdrop(Canvas c, long seed) {
        // Große Felsinseln am Rand mit Wasserfällen
        int[][] rocks = {{33, 6, 14, 5}, {-30, 12, 20, 6}, {8, 16, -35, 5}, {-22, -6, -30, 4}, {26, -10, -24, 4}, {-6, 2, 36, 4},
                {36, 20, -6, 3}, {-37, 0, -6, 3}};
        for (int[] r : rocks) {
            Kit.floatingIsland(c, r[0], r[1], r[2], r[3], r[3] * 2.6, TOP, SUB, ROCK, seed + r[0] * 7L);
            if (r[3] >= 5) {
                Kit.spruce(c, r[0] + 1, r[1] + 1, r[2] - 1, 7, "spruce_leaves", c.rnd, false);
                // Wasserfall über die Kante
                double a = Math.atan2(-r[2], -r[0]);
                int wx = r[0] + (int) Math.round(Math.cos(a) * (r[3] + 0.5)), wz = r[2] + (int) Math.round(Math.sin(a) * (r[3] + 0.5));
                c.set(wx, r[1], wz, "water");
                for (int y = r[1] - 1; y >= r[1] - 26; y--) c.set(wx, y, wz, "water[level=8]");
            } else {
                Kit.bush(c, r[0], r[1] + 1, r[2], "azalea_leaves", c.rnd);
            }
        }
        // Wolkenbänke unter dem Spielfeld
        for (int i = 0; i < 8; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, d = 14 + c.rnd.nextDouble() * 22;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            int y = -30 - c.rnd.nextInt(6);
            double rx = 3 + c.rnd.nextDouble() * 3, rz = 2 + c.rnd.nextDouble() * 2.5;
            for (int dx = (int) -rx; dx <= rx; dx++)
                for (int dz = (int) -rz; dz <= rz; dz++) {
                    double e = dx * dx / (rx * rx) + dz * dz / (rz * rz);
                    if (e > 1 || x * x + z * z > 39 * 39) continue;
                    int th = e < 0.3 ? 2 : 1;
                    for (int k = 0; k < th; k++) c.setIfEmpty(x + dx, y + k, z + dz, e < 0.5 ? "white_wool" : "white_concrete_powder");
                }
        }
    }
}
