package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import static de.marc.arena.arena.build.Kit.stairs;

/** Säulenhalle: verfallener Marmortempel bei Sonnenuntergang auf einem Plateau über einem Flusstal. */
public final class Saeulenhalle extends ArenaDesign {

    @Override public String id() { return "saeulenhalle"; }
    @Override public String displayName() { return "Säulenhalle"; }
    @Override public String description() { return "Ein verfallener Marmortempel – Säulenreihen geben Deckung für den Nahkampf."; }
    @Override public String icon() { return "QUARTZ_PILLAR"; }
    @Override public int playRadius() { return 27; }
    @Override public int spawnRadius() { return 23; }
    @Override public long time() { return 12250; }
    @Override public String biome() { return "plains"; }
    @Override public int[] skyColors() { return new int[]{0x3D4E8C, 0xF2A15E}; }
    @Override public int minY() { return -4; }
    @Override public int maxY() { return 12; }

    private static final Pal MARBLE = Pal.of("smooth_quartz", 6, "quartz_bricks", 3, "calcite", 3, "polished_diorite", 2,
            "diorite", 1);
    private static final Pal TILE_DARK = Pal.of("polished_andesite", 5, "andesite", 1, "polished_tuff", 2);
    private static final Pal RUBBLE = Pal.of("cobblestone", 3, "mossy_cobblestone", 3, "andesite", 2, "gravel", 1,
            "moss_block", 1);

    @Override
    protected void build(Canvas c) {
        terrain(c);
        platform(c);
        colonnades(c);
        center(c);
        garden(c);
        statues(c);
        backdrop(c);
        // Felsiger Unterbau: läuft nach unten unregelmäßig spitz zu, mit Erzadern, Moos und Wurzeln
        Kit.underside(c, 40, -6, 44, Pal.of("stone", 6, "andesite", 3, "tuff", 2, "granite", 2, "cobblestone", 1,
                "mossy_cobblestone", 1, "dirt", 2, "copper_ore", 1, "coal_ore", 1, "iron_ore", 1), seed() + 99);
        Kit.danglers(c, -40, -40, 40, 40, -36, -6, 0.12, "roots");
        Kit.danglers(c, -40, -40, 40, 40, -36, -10, 0.05, "drip");
        Kit.danglers(c, -40, -40, 40, 40, -36, -6, 0.04, "vines");
    }

    // ------------------------------------------------------------------ Gelände

    private void terrain(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 40, (x, z) -> {
            double d = Math.sqrt(x * x + z * z);
            double a = Math.atan2(z, x);
            if (d <= 27.5) return -2;
            if (d < 31.5) {
                double t = (d - 27.5) / 4.0;
                return (int) Math.round(-2 - 8 * Math.sqrt(t) + Noise.n2(x, z, 3, seed) * 1.5);
            }
            double n = Noise.f2(Math.cos(a) * 30 + 50, Math.sin(a) * 30 + 50, 9, seed + 1);
            double rise = Math.min(1, (d - 31.5) / 3.5);
            double fall = Math.max(0, Math.min(1, (39.5 - d) / 5.0));
            double peak = Noise.n2(a * 7, 0, 1, seed + 2);
            return (int) Math.round(-10 + rise * Math.pow(fall, 0.7) * (6 + n * 18 + peak * 14));
        }, 4, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 27.5) return depth == 0 ? null : depth < 3 ? "dirt" : "stone";
            if (top <= -9 && d < 32) return depth == 0 ? "gravel" : "stone";
            if (depth == 0) {
                if (top > 14) return Noise.rand(x, y, z, 3) < 0.5 ? "stone" : "andesite";
                double n = Noise.rand(x, y, z, 4);
                return n < 0.6 ? "grass_block" : n < 0.8 ? "coarse_dirt" : "moss_block";
            }
            if (depth < 2 && top <= 14) return "dirt";
            int band = Math.floorMod(y, 7);
            return band < 2 ? "granite" : band < 4 ? "stone" : band < 5 ? "andesite" : band < 6 ? "tuff" : "stone";
        });
        // Fluss im Tal
        for (int x = -40; x <= 40; x++)
            for (int z = -40; z <= 40; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 29.0 && d < 31.8) {
                    int t = c.top(x, z, -14, -6);
                    if (t != Integer.MIN_VALUE && t <= -9) {
                        for (int y = t; y <= -9; y++) c.set(x, y, z, "water");
                        c.set(x, t - 1, z, Noise.rand(x, 0, z, 9) < 0.5 ? "sand" : "gravel");
                    }
                }
            }
    }

    // ------------------------------------------------------------------ Plattform (Stylobat)

    private void platform(Canvas c) {
        int h = 19;
        // Boden: Marmorfliesen im 2x2-Muster mit dunkler Bordüre
        for (int x = -h; x <= h; x++)
            for (int z = -h; z <= h; z++) {
                int ax = Math.abs(x), az = Math.abs(z);
                String s;
                if (ax == h || az == h) s = "polished_andesite";
                else if (ax == h - 1 || az == h - 1) s = "chiseled_quartz_block";
                else if (((x + 40) / 2 + (z + 40) / 2) % 2 == 0) s = MARBLE.pick(c.rnd);
                else s = TILE_DARK.pick(c.rnd);
                c.set(x, -1, z, s);
                c.set(x, -2, z, "stone_bricks");
            }
        // Stufen rundum hinunter in den Garten
        c.rot4(() -> {
            for (int t = -h - 1; t <= h + 1; t++) {
                c.set(h + 1, -1, t, stairs("quartz_stairs", "west", false));
                c.set(h + 1, -2, t, "smooth_quartz");
            }
        });
        // Verwitterung: Risse, Moos, Gras zwischen den Platten (punktsymmetrisch egal – rein optisch)
        for (int i = 0; i < 160; i++) {
            int x = c.rnd.nextInt(2 * h - 1) - h + 1, z = c.rnd.nextInt(2 * h - 1) - h + 1;
            double r = c.rnd.nextDouble();
            if (r < 0.35) c.set(x, -1, z, "cracked_stone_bricks");
            else if (r < 0.55) c.set(x, -1, z, "mossy_cobblestone");
            else if (r < 0.8) { c.set(x, -1, z, "moss_block"); c.setIfEmpty(x, 0, z, "moss_carpet"); }
            else { c.set(x, -1, z, "moss_block"); c.setIfEmpty(x, 0, z, "short_grass"); }
        }
    }

    // ------------------------------------------------------------------ Säulen

    private void column(Canvas c, int x, int z, int height) {
        Kit.column(c, x, 0, z, height, true, "quartz_pillar[axis=y]", "smooth_quartz", "polished_diorite",
                "polished_diorite_stairs", "chiseled_quartz_block", "quartz_stairs");
        // Kannelierung mit Calcit-Einlagen und Moos am Fuß
        for (int y = 1; y < height; y += 3) c.set(x, y, z - 1, "calcite");
        c.set(x + 1, 1, z, "mossy_stone_bricks");
    }

    private void brokenColumn(Canvas c, int x, int z, int height) {
        Kit.column(c, x, 0, z, height, true, "quartz_pillar[axis=y]", "smooth_quartz", "polished_diorite",
                "polished_diorite_stairs", "chiseled_quartz_block", "quartz_stairs");
        // Kapitell weg, gezackter Bruch
        c.clearBox(x - 2, height, z - 2, x + 2, height, z + 2);
        c.clear(x + 1, height - 1, z);
        c.clear(x, height - 1, z + 1);
        c.set(x - 1, height - 1, z, stairs("quartz_stairs", "east", false));
        c.set(x, height - 1, z, "cracked_stone_bricks");
        c.setIfEmpty(x, height, z, "moss_carpet");
    }

    private void colonnades(Canvas c) {
        int hH = 9;  // Höhe der Säulen
        // Äußere Säulenreihe (Peristyl) bei ±16; Bruchstellen fest vorgegeben (für alle Seiten gleich)
        int[] zs = {-16, -11, -5, 5, 11, 16};
        boolean[] broken = {false, true, false, false, true, false};
        c.rot4(() -> {
            for (int i = 0; i < zs.length; i++) {
                if (broken[i]) brokenColumn(c, 16, zs[i], 4 + (i % 3));
                else column(c, 16, zs[i], hH);
            }
        });
        // Architrav (Gebälk) über den äußeren Säulen, teilweise eingestürzt
        c.rot4(() -> {
            for (int z = -17; z <= 17; z++) {
                boolean gap = (z >= -12 && z <= -9) || (z >= 9 && z <= 12);
                if (gap) continue;
                c.set(16, hH + 1, z, "smooth_quartz");
                c.set(15, hH + 1, z, "smooth_quartz");
                c.set(17, hH + 1, z, "smooth_quartz");
                c.set(16, hH + 2, z, (z % 2 == 0) ? "chiseled_quartz_block" : "quartz_bricks");
                c.set(17, hH + 2, z, stairs("quartz_stairs", "west", false));
                c.set(15, hH + 2, z, stairs("quartz_stairs", "east", false));
                c.set(18, hH + 1, z, stairs("smooth_quartz_stairs", "west", true));
                c.set(14, hH + 1, z, stairs("smooth_quartz_stairs", "east", true));
                if (z % 4 == 0 && Math.abs(z) < 16) Kit.hangLantern(c, 14, hH, z, 2, false);
            }
            // herabgefallene Gebälkstücke unter den Lücken
            c.set(13, 0, -11, stairs("quartz_stairs", "north", false));
            c.set(13, 0, -10, "smooth_quartz_slab[type=bottom]");
            c.set(12, 0, -10, "quartz_bricks");
            c.set(12, 1, -10, stairs("quartz_stairs", "south", false));
            c.set(12, 0, 10, "smooth_quartz");
            c.set(13, 0, 11, stairs("quartz_stairs", "west", false));
            // rote Banner am Gebälk (nach außen)
            c.set(19, hH + 1, -6, "red_wall_banner[facing=east]");
            c.set(19, hH + 1, 6, "red_wall_banner[facing=east]");
            c.set(13, hH + 1, -3, "red_wall_banner[facing=west]");
            c.set(13, hH + 1, 3, "red_wall_banner[facing=west]");
        });
        // Dachfragmente über den Ecken (schräges Dach aus Ziegel-/Granittreppen)
        c.rot4(() -> {
            for (int k = 0; k < 5; k++) {
                for (int t = 13; t <= 18; t++) {
                    c.set(18 - k, hH + 3 + k, t, stairs("granite_stairs", "west", false));
                    c.set(t, hH + 3 + k, 18 - k, stairs("granite_stairs", "north", false));
                }
            }
            c.fill(14, hH + 3, 14, 17, hH + 6, 17, Pal.of("polished_granite", 3, "granite", 1));
            c.set(13, hH + 8, 13, "polished_granite");
        });

        // Innere Säulen (Cella) bei ±8, mit Brüstungsmauern dazwischen als Deckung
        c.rot4(() -> {
            column(c, 8, -8, hH - 2);
            column(c, 8, -2, hH - 2);
            column(c, 8, 4, hH - 2);
            // Halbhohe Brüstung (2 hoch) mit Lücken
            for (int z = -6; z <= -4; z++) { c.set(8, 0, z, "smooth_quartz"); c.set(8, 1, z, "smooth_quartz_slab[type=bottom]"); }
            for (int z = 0; z <= 1; z++) { c.set(8, 0, z, "quartz_bricks"); c.set(8, 1, z, "quartz_slab[type=bottom]"); }
            // Architrav innen
            for (int z = -9; z <= 9; z++) {
                if (z >= -1 && z <= 2) continue;
                c.set(8, hH - 1, z, "smooth_quartz");
                c.set(9, hH - 1, z, stairs("quartz_stairs", "west", true));
                c.set(7, hH - 1, z, stairs("quartz_stairs", "east", true));
                c.set(8, hH, z, z % 3 == 0 ? "chiseled_quartz_block" : "quartz_slab[type=bottom]");
            }
            // Ketten mit Seelaternen von innen
            Kit.hangLantern(c, 6, hH - 2, -6, 3, true);
        });
    }

    // ------------------------------------------------------------------ Mitte

    private void center(Canvas c) {
        // Mosaik-Sonne
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 5.4) continue;
                String s;
                if (d < 1.2) s = "gold_block";
                else if (d < 2.3) s = "orange_glazed_terracotta";
                else if (d < 3.4) s = (Math.abs(x) == Math.abs(z) || x == 0 || z == 0) ? "yellow_terracotta" : "smooth_quartz";
                else if (d < 4.4) s = "cut_copper";
                else s = "polished_deepslate";
                c.set(x, -1, z, s);
            }
        // Vier Feuerschalen auf niedrigen Sockeln (Deckung am Ende)
        c.rot4(() -> {
            c.set(4, 0, 4, "chiseled_stone_bricks");
            c.set(4, 1, 4, "andesite_wall");
            c.set(4, 2, 4, "lantern[hanging=false]");
            c.set(4, 0, 3, stairs("stone_brick_stairs", "north", false));
            c.set(3, 0, 4, stairs("stone_brick_stairs", "west", false));
            // kleine Mauerstücke als Deckung
            c.set(6, 0, 0, "polished_diorite");
            c.set(6, 0, 1, stairs("polished_diorite_stairs", "north", false));
            c.set(6, 0, -1, stairs("polished_diorite_stairs", "south", false));
        });
        // Umgestürzte Säulentrommeln (Deckung zwischen den Reihen)
        c.rot2(() -> {
            for (int x = -2; x <= 1; x++) c.set(x, 0, 11, "quartz_pillar[axis=x]");
            c.set(2, 0, 11, "chiseled_quartz_block");
            c.set(-3, 0, 11, stairs("quartz_stairs", "east", false));
            c.set(0, 0, 12, "moss_carpet");
            for (int z = -1; z <= 2; z++) c.set(11, 0, z, "quartz_pillar[axis=z]");
            c.set(11, 1, 0, "quartz_slab[type=bottom]");
        });
    }

    // ------------------------------------------------------------------ Garten außerhalb der Plattform

    private void garden(Canvas c) {
        for (int x = -28; x <= 28; x++)
            for (int z = -28; z <= 28; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 27.5 || (Math.abs(x) <= 20 && Math.abs(z) <= 20)) continue;
                double n = Noise.n2(x, z, 4, 11);
                String s = n < 0.55 ? "grass_block" : n < 0.7 ? "coarse_dirt" : n < 0.8 ? "podzol" : "moss_block";
                if (Math.abs(Math.abs(x) - Math.abs(z)) < 2 && d < 26) s = Pal.of("gravel", "cobblestone", "dirt_path").pick(c.rnd);
                c.set(x, -2, z, s);
            }
        // Wege von den Startpunkten zum Tempel (Steinplatten)
        c.rot4(() -> {
            for (int x = 20; x <= 27; x++)
                for (int z = -1; z <= 1; z++) c.set(x, -2, z, Pal.of("stone_bricks", 3, "mossy_stone_bricks", 2, "cracked_stone_bricks", 1).pick(c.rnd));
        });
        // Olivenbäume und Zypressen, Ruinenmauern
        c.rot4(() -> {
            Kit.bigTree(c, 23, -1, 9, 4, "oak_log", "oak_wood", "azalea_leaves", c.rnd, 2.6);
            Kit.cypress(c, 21, -1, -14, 8, c.rnd);
            Kit.cypress(c, 25, -1, -6, 7, c.rnd);
            // Ruinenmauer mit Bogenrest
            for (int z = 13; z <= 16; z++) {
                int hh = z == 13 ? 3 : z == 16 ? 1 : 2;
                for (int y = -1; y < -1 + hh; y++) c.set(23, y, z, Pal.of("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks").pick(c.rnd));
            }
            c.set(23, 2, 13, stairs("stone_brick_stairs", "south", false));
            Kit.bush(c, 22, -1, 18, "flowering_azalea_leaves", c.rnd);
        });
        Kit.scatter(c, -28, -28, 28, 28, -3, -2, n -> n.equals("grass_block") || n.equals("moss_block"), 0.35,
                Pal.of("short_grass", 10, "poppy", 2, "cornflower", 2, "allium", 1, "oxeye_daisy", 2, "tall:tall_grass", 2,
                        "tall:rose_bush", 1, "fern", 2, "azure_bluet", 1));
    }

    // ------------------------------------------------------------------ Statuen in den Ecken

    private void statues(Canvas c) {
        c.rot4(() -> {
            int sx = 23, sz = 23;
            int by = c.top(sx, sz, -12, 30);
            if (by == Integer.MIN_VALUE) by = -2;
            int y0 = Math.max(by, -2);
            // Sockel
            c.fill(sx - 2, y0 - 3, sz - 2, sx + 2, y0, sz + 2, Pal.of("stone_bricks", 3, "mossy_stone_bricks", 2));
            c.fill(sx - 1, y0 + 1, sz - 1, sx + 1, y0 + 2, sz + 1, "chiseled_stone_bricks");
            for (int i = 0; i < 4; i++) {
                int dx = Kit.DIR[i][0], dz = Kit.DIR[i][1];
                for (int t = -1; t <= 1; t++)
                    c.setIfEmpty(sx + dx * 2 + (dz != 0 ? t : 0), y0 + 1, sz + dz * 2 + (dx != 0 ? t : 0),
                            stairs("stone_brick_stairs", Kit.opposite(Kit.FACES[i]), false));
            }
            int y = y0 + 3;
            // Beine
            for (int k = 0; k < 3; k++) { c.set(sx - 1, y + k, sz, "calcite"); c.set(sx + 1, y + k, sz, "calcite"); }
            // Rock / Torso
            c.fill(sx - 1, y + 3, sz, sx + 1, y + 6, sz, "smooth_quartz");
            c.set(sx, y + 2, sz, stairs("quartz_stairs", "north", true));
            c.set(sx, y + 4, sz, "chiseled_quartz_block");
            // Arme: einer hält den Speer, einer den Schild
            c.set(sx - 2, y + 6, sz, "smooth_quartz");
            c.set(sx - 2, y + 5, sz, "quartz_pillar[axis=y]");
            c.set(sx - 2, y + 4, sz, "smooth_quartz");
            for (int k = -1; k <= 6; k++) c.set(sx - 2, y + 2 + k, sz - 1, "lightning_rod[facing=up]");
            c.set(sx - 2, y + 9, sz - 1, "end_rod[facing=up]");
            c.set(sx + 2, y + 6, sz, "smooth_quartz");
            c.fill(sx + 2, y + 3, sz + 1, sx + 2, y + 5, sz + 1, "gold_block");
            c.set(sx + 2, y + 4, sz + 1, "orange_glazed_terracotta");
            // Kopf mit Helmbusch
            c.set(sx, y + 7, sz, "chiseled_quartz_block");
            c.set(sx, y + 8, sz, "red_wool");
            c.set(sx, y + 8, sz + 1, "red_carpet");
            c.set(sx, y + 7, sz - 1, stairs("smooth_quartz_stairs", "south", true));
            // Moos und Ranken an der Statue
            c.set(sx + 1, y, sz, "mossy_stone_bricks");
            c.setIfEmpty(sx + 1, y + 3, sz - 1, "vine[south=true]");
            // Feuerschalen vor dem Sockel
            c.set(sx - 3, y0 + 1, sz - 3, "campfire[lit=true]");
            c.set(sx - 3, y0, sz - 3, "stone_bricks");
        });
    }

    // ------------------------------------------------------------------ Kulisse

    private void backdrop(Canvas c) {
        // Wasserfälle von den Bergen ins Tal
        int[][] falls = {{-4, 37}, {36, -9}, {-34, -17}};
        for (int[] f : falls) {
            int t = c.top(f[0], f[1], -20, 40);
            if (t == Integer.MIN_VALUE) continue;
            int bottom = -10;
            for (int w = 0; w < 2; w++) {
                double a = Math.atan2(f[1], f[0]);
                int px = f[0] + (int) Math.round(-Math.sin(a) * w), pz = f[1] + (int) Math.round(Math.cos(a) * w);
                for (int y = t; y >= bottom; y--) {
                    // vor den Fels (zur Mitte hin) versetzt, damit der Fall sichtbar ist
                    double r = Math.sqrt(px * px + pz * pz);
                    int step = (int) Math.round((t - y) * 0.12);
                    int qx = (int) Math.round(px * (r - 1 - step) / r), qz = (int) Math.round(pz * (r - 1 - step) / r);
                    if (c.isEmpty(qx, y, qz)) c.set(qx, y, qz, y == t ? "water" : "water[level=8]");
                }
            }
        }
        // Zypressen und Pinien auf den Hängen
        for (int i = 0; i < 70; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2;
            double r = 33 + c.rnd.nextDouble() * 6;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -12, 40);
            if (t == Integer.MIN_VALUE || t > 16) continue;
            String g = de.marc.arena.arena.build.Blocks.name(c.get(x, t, z));
            if (!g.equals("grass_block") && !g.equals("coarse_dirt") && !g.equals("moss_block")) continue;
            if (c.rnd.nextInt(3) == 0) Kit.oak(c, x, t + 1, z, 4 + c.rnd.nextInt(2), "oak_log", "oak_leaves", c.rnd);
            else Kit.cypress(c, x, t + 1, z, 6 + c.rnd.nextInt(5), c.rnd);
        }
        Kit.scatter(c, -40, -40, 40, 40, -12, 20, n -> n.equals("grass_block"), 0.25,
                Pal.of("short_grass", 8, "fern", 2, "poppy", 1, "tall:tall_grass", 2, "dandelion", 1));
    }
}
