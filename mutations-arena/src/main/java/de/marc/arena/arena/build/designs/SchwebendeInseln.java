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
    @Override public int playRadius() { return 35; }
    @Override public int spawnRadius() { return 26; }
    @Override public long time() { return 6000; }
    @Override public String biome() { return "meadow"; }
    @Override public int[] skyColors() { return new int[]{0x4F86E8, 0xD6ECFF}; }
    @Override public int minY() { return -4; }
    @Override public int maxY() { return 8; }
    @Override public int voidDepth() { return 22; }

    static final int OUTER_R = 26;
    private static final Pal TOP = Pal.of("grass_block", 8, "moss_block", 2, "coarse_dirt", 1, "podzol", 1);
    private static final Pal SUB = Pal.of("dirt", 4, "coarse_dirt", 1, "rooted_dirt", 1);
    private static final Pal ROCK = Pal.of("stone", 5, "andesite", 3, "tuff", 2, "cobblestone", 1, "mossy_cobblestone", 1,
            "diorite", 1, "copper_ore", 1, "coal_ore", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        // Zentrale Schrein-Insel
        Kit.floatingIsland(c, 0, -1, 0, 11.0, 20, TOP, SUB, ROCK, seed);
        shrine(c);
        // Sechs äußere Inseln + Brücken
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60);
            int ix = (int) Math.round(Math.cos(a) * OUTER_R), iz = (int) Math.round(Math.sin(a) * OUTER_R);
            Kit.floatingIsland(c, ix, -1, iz, 6.8, 14, TOP, SUB, ROCK, seed + 10 + i);
            hill(c, ix, iz, a, i);
            outerDeco(c, ix, iz, a, i);
            bridge(c, a, 11, OUTER_R - 6, i);
        }
        // Trittsteine zwischen benachbarten Inseln
        for (int i = 0; i < 6; i++) {
            double a0 = Math.toRadians(i * 60 + 14), a1 = Math.toRadians(i * 60 + 46);
            for (int k = 0; k <= 6; k++) {
                double a = a0 + (a1 - a0) * k / 6.0;
                int x = (int) Math.round(Math.cos(a) * (OUTER_R + 0.5)), z = (int) Math.round(Math.sin(a) * (OUTER_R + 0.5));
                int y = -1 + (k == 3 ? 1 : 0);
                c.set(x, y, z, k == 3 ? "mossy_stone_bricks" : "moss_block");
                c.set(x, y - 1, z, "stone");
                c.set(x, y - 2, z, k % 2 == 0 ? "cobblestone_wall" : "hanging_roots");
                if (k == 3) c.set(x, y + 1, z, "moss_carpet");
            }
        }
        // Hängende Wurzeln und Ranken unter allen Inseln
        Kit.danglers(c, -40, -40, 40, 40, -24, -2, 0.18, "roots");
        Kit.danglers(c, -40, -40, 40, 40, -24, -2, 0.06, "vines");
        backdrop(c, seed);
        Kit.scatter(c, -37, -37, 37, 37, -2, 1, n -> n.equals("grass_block") || n.equals("moss_block"), 0.4,
                Pal.of("short_grass", 10, "dandelion", 2, "poppy", 1, "azure_bluet", 2, "oxeye_daisy", 2, "tall:tall_grass", 2,
                        "fern", 2, "cornflower", 1, "pink_petals[facing=south,flower_amount=2]", 1));
    }

    private void shrine(Canvas c) {
        // Gestufte Plattform
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 7.0) c.set(x, -1, z, d > 6.1 ? "stone_bricks" : Pal.of("polished_andesite", 2, "andesite", 1, "mossy_stone_bricks", 1).pick(c.rnd));
                if (d <= 3.3) c.set(x, 0, z, d > 2.3 ? "stone_brick_slab[type=bottom]" : "chiseled_stone_bricks");
            }
        // Schwebender Kristall über der Mitte
        c.set(0, 1, 0, "lodestone");
        c.set(0, 5, 0, "amethyst_block");
        c.set(0, 6, 0, "amethyst_cluster[facing=up]");
        c.set(0, 4, 0, "amethyst_cluster[facing=down]");
        // Ruinen-Säulen im Ring (Deckung), 6-fach
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 30);
            int x = (int) Math.round(Math.cos(a) * 8), z = (int) Math.round(Math.sin(a) * 8);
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

    /** Kleiner Hügel (1 Block) auf der Außenseite jeder Insel, mit Stufen aus Moos und Steinplatten. */
    private void hill(Canvas c, int ix, int iz, double a, int i) {
        int hx = ix + (int) Math.round(Math.cos(a) * 2), hz = iz + (int) Math.round(Math.sin(a) * 2);
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 2.9 + Noise.n2(hx + dx, hz + dz, 2, 77) * 0.8) continue;
                if (c.isEmpty(hx + dx, -1, hz + dz)) continue;
                c.set(hx + dx, -1, hz + dz, "dirt");
                c.set(hx + dx, 0, hz + dz, TOP.pick(c.rnd));
            }
        // Steinstufe hinauf (zur Mitte zeigend)
        int sx = ix + (int) Math.round(Math.cos(a) * -1), sz = iz + (int) Math.round(Math.sin(a) * -1);
        c.setIfEmpty(sx, 0, sz, "mossy_cobblestone_slab[type=bottom]");
        // Blumenwiese und Bienenstock
        if (i % 2 == 0) {
            double side = a - Math.PI / 2;
            int bx = ix + (int) Math.round(Math.cos(side) * 3.5), bz = iz + (int) Math.round(Math.sin(side) * 3.5);
            if (!c.isEmpty(bx, -1, bz)) {
                c.set(bx, 0, bz, "bee_nest[facing=south]");
                c.setIfEmpty(bx, 1, bz, "pink_petals[facing=north,flower_amount=3]");
            }
        }
    }

    private void outerDeco(Canvas c, int ix, int iz, double a, int i) {
        // Kleiner Baum auf der Außenseite, Ruine und Laterne
        int tx = ix + (int) Math.round(Math.cos(a) * 3.5), tz = iz + (int) Math.round(Math.sin(a) * 3.5);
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
        int bx = ix - (int) Math.round(Math.cos(a) * 4), bz = iz - (int) Math.round(Math.sin(a) * 4);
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
        int[][] rocks = {{43, 6, 18, 6}, {-39, 12, 26, 7}, {10, 16, -45, 6}, {-29, -6, -39, 5}, {34, -10, -31, 5}, {-8, 2, 47, 5},
                {47, 20, -8, 4}, {-48, 0, -8, 4}, {24, 22, 40, 3}, {-44, 18, -30, 3}};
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
        for (int i = 0; i < 12; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2, d = 16 + c.rnd.nextDouble() * 30;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            int y = -30 - c.rnd.nextInt(6);
            double rx = 3 + c.rnd.nextDouble() * 3, rz = 2 + c.rnd.nextDouble() * 2.5;
            for (int dx = (int) -rx; dx <= rx; dx++)
                for (int dz = (int) -rz; dz <= rz; dz++) {
                    double e = dx * dx / (rx * rx) + dz * dz / (rz * rz);
                    if (e > 1 || x * x + z * z > 50 * 50) continue;
                    int th = e < 0.3 ? 2 : 1;
                    for (int k = 0; k < th; k++) c.setIfEmpty(x + dx, y + k, z + dz, e < 0.5 ? "white_wool" : "white_concrete_powder");
                }
        }
    }
}
