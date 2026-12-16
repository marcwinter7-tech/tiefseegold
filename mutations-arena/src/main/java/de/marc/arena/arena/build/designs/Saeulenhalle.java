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
    @Override public int playRadius() { return 35; }
    @Override public int spawnRadius() { return 30; }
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
        Kit.underside(c, 52, -6, 52, Pal.of("stone", 6, "andesite", 3, "tuff", 2, "granite", 2, "cobblestone", 1,
                "mossy_cobblestone", 1, "dirt", 2, "copper_ore", 1, "coal_ore", 1, "iron_ore", 1), seed() + 99);
        Kit.danglers(c, -52, -52, 52, 52, -44, -6, 0.12, "roots");
        Kit.danglers(c, -52, -52, 52, 52, -44, -10, 0.05, "drip");
        Kit.danglers(c, -52, -52, 52, 52, -44, -6, 0.04, "vines");
    }

    // ------------------------------------------------------------------ Gelände

    private void terrain(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z);
            double a = Math.atan2(z, x);
            if (d <= 36.0) return -2 + (Noise.n2(x, z, 6, seed + 4) > 0.8 && d > 28 && d < 34 ? 1 : 0);
            if (d < 41.0) {
                double t = (d - 36.0) / 5.0;
                return (int) Math.round(-2 - 8 * Math.sqrt(t) + Noise.n2(x, z, 3, seed) * 1.5);
            }
            double n = Noise.f2(Math.cos(a) * 30 + 50, Math.sin(a) * 30 + 50, 9, seed + 1);
            double rise = Math.min(1, (d - 41.0) / 4.0);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 6.0));
            double peak = Noise.n2(a * 7, 0, 1, seed + 2);
            return (int) Math.round(-10 + rise * Math.pow(fall, 0.7) * (6 + n * 18 + peak * 14));
        }, 4, (x, y, z, depth, top) -> {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 36.0) return depth == 0 ? null : depth < 3 ? "dirt" : "stone";
            if (top <= -9 && d < 42) return depth == 0 ? "gravel" : "stone";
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
        for (int x = -52; x <= 52; x++)
            for (int z = -52; z <= 52; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 37.8 && d < 41.4) {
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
        int h = 25;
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
        int hH = 11;  // Höhe der Säulen
        // Äußere Säulenreihe (Peristyl) bei ±16; Bruchstellen fest vorgegeben (für alle Seiten gleich)
        int[] zs = {-21, -15, -8, 8, 15, 21};
        boolean[] broken = {false, true, false, false, true, false};
        c.rot4(() -> {
            for (int i = 0; i < zs.length; i++) {
                if (broken[i]) brokenColumn(c, 21, zs[i], 4 + (i % 3));
                else column(c, 21, zs[i], hH);
            }
        });
        // Architrav (Gebälk) über den äußeren Säulen, teilweise eingestürzt
        c.rot4(() -> {
            for (int z = -22; z <= 22; z++) {
                boolean gap = (z >= -17 && z <= -12) || (z >= 12 && z <= 16);
                if (gap) continue;
                c.set(21, hH + 1, z, "smooth_quartz");
                c.set(20, hH + 1, z, "smooth_quartz");
                c.set(22, hH + 1, z, "smooth_quartz");
                c.set(21, hH + 2, z, (z % 2 == 0) ? "chiseled_quartz_block" : "quartz_bricks");
                c.set(22, hH + 2, z, stairs("quartz_stairs", "west", false));
                c.set(20, hH + 2, z, stairs("quartz_stairs", "east", false));
                c.set(23, hH + 1, z, stairs("smooth_quartz_stairs", "west", true));
                c.set(19, hH + 1, z, stairs("smooth_quartz_stairs", "east", true));
                // Zahnschnitt (Fries) unter dem Gebälk
                if (z % 2 == 0) c.set(23, hH, z, "polished_diorite_slab[type=top]");
                if (z % 5 == 0 && Math.abs(z) < 21) Kit.hangLantern(c, 19, hH, z, 2, false);
            }
            // herabgefallene Gebälkstücke unter den Lücken
            c.set(18, 0, -15, stairs("quartz_stairs", "north", false));
            c.set(18, 0, -14, "smooth_quartz_slab[type=bottom]");
            c.set(17, 0, -14, "quartz_bricks");
            c.set(17, 1, -14, stairs("quartz_stairs", "south", false));
            c.set(16, 0, -13, "cracked_stone_bricks");
            c.set(17, 0, 13, "smooth_quartz");
            c.set(18, 0, 14, stairs("quartz_stairs", "west", false));
            c.set(17, 0, 15, "quartz_slab[type=bottom]");
            // rote Banner am Gebälk (nach außen und innen)
            for (int z : new int[]{-8, 0, 8}) c.set(24, hH + 1, z, "red_wall_banner[facing=east]");
            c.set(18, hH + 1, -4, "red_wall_banner[facing=west]");
            c.set(18, hH + 1, 4, "red_wall_banner[facing=west]");
        });
        // Dachfragmente über den Ecken (schräges Dach aus Granittreppen)
        c.rot4(() -> {
            for (int k = 0; k < 6; k++) {
                for (int t = 17; t <= 24; t++) {
                    c.set(24 - k, hH + 3 + k, t, stairs("granite_stairs", "west", false));
                    c.set(t, hH + 3 + k, 24 - k, stairs("granite_stairs", "north", false));
                }
            }
            c.fill(19, hH + 3, 19, 23, hH + 7, 23, Pal.of("polished_granite", 3, "granite", 1));
            c.set(18, hH + 9, 18, "polished_granite");
            c.set(18, hH + 10, 18, "lightning_rod[facing=up]");
            // Akroter (Giebelschmuck)
            c.set(24, hH + 3, 24, "chiseled_quartz_block");
            c.set(24, hH + 4, 24, "end_rod[facing=up]");
        });

        // Erhöhte Cella (eine Stufe höher): Boden y=0, Kante aus Treppen
        int ce = 13;
        for (int x = -ce; x <= ce; x++)
            for (int z = -ce; z <= ce; z++) {
                int ax = Math.abs(x), az = Math.abs(z);
                String st;
                if (ax == ce || az == ce) st = "smooth_quartz";
                else if (((x + 40) / 3 + (z + 40) / 3) % 2 == 0) st = MARBLE.pick(c.rnd);
                else st = "polished_diorite";
                c.set(x, 0, z, st);
            }
        c.rot4(() -> {
            for (int t = -ce; t <= ce; t++) c.set(ce + 1, 0, t, stairs("smooth_quartz_stairs", "west", false));
            c.set(ce + 1, 0, ce + 1, "smooth_quartz_slab[type=bottom]");
        });
        int iy = 1;  // Spielerhöhe auf der Cella
        // Innere Säulen (Cella) bei ±11, mit Brüstungsmauern dazwischen als Deckung
        c.rot4(() -> {
            innerColumn(c, 11, -11, iy, hH - 2);
            innerColumn(c, 11, -3, iy, hH - 2);
            innerColumn(c, 11, 5, iy, hH - 2);
            for (int z = -8; z <= -6; z++) { c.set(11, iy, z, "smooth_quartz"); c.set(11, iy + 1, z, "smooth_quartz_slab[type=bottom]"); }
            for (int z = 1; z <= 2; z++) { c.set(11, iy, z, "quartz_bricks"); c.set(11, iy + 1, z, "quartz_slab[type=bottom]"); }
            c.set(11, iy, 9, "chiseled_quartz_block");
            c.set(11, iy + 1, 9, "flower_pot");
            for (int z = -12; z <= 12; z++) {
                if (z >= 0 && z <= 3) continue;
                c.set(11, iy + hH - 1, z, "smooth_quartz");
                c.set(12, iy + hH - 1, z, stairs("quartz_stairs", "west", true));
                c.set(10, iy + hH - 1, z, stairs("quartz_stairs", "east", true));
                c.set(11, iy + hH, z, z % 3 == 0 ? "chiseled_quartz_block" : "quartz_slab[type=bottom]");
            }
            Kit.hangLantern(c, 9, iy + hH - 2, -8, 3, true);
            Kit.hangLantern(c, 9, iy + hH - 2, 8, 2, false);
        });
    }

    private void innerColumn(Canvas c, int x, int z, int y, int height) {
        Kit.column(c, x, y, z, height, true, "quartz_pillar[axis=y]", "smooth_quartz", "polished_diorite",
                "polished_diorite_stairs", "chiseled_quartz_block", "quartz_stairs");
        for (int k = y + 1; k < y + height; k += 3) c.set(x, k, z - 1, "calcite");
    }

    // ------------------------------------------------------------------ Mitte

    private void center(Canvas c) {
        int y = 0;   // Boden der Cella
        // Mosaik-Sonne
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 7.4) continue;
                String s;
                if (d < 1.2) s = "gold_block";
                else if (d < 2.4) s = "orange_glazed_terracotta";
                else if (d < 3.6) s = (Math.abs(x) == Math.abs(z) || x == 0 || z == 0) ? "yellow_terracotta" : "smooth_quartz";
                else if (d < 4.6) s = "cut_copper";
                else if (d < 5.6) s = (Math.abs(x) == Math.abs(z) || x == 0 || z == 0) ? "waxed_copper_block" : "polished_deepslate";
                else if (d < 6.5) s = "chiseled_quartz_block";
                else s = "polished_deepslate";
                c.set(x, y, z, s);
            }
        // Zentrales Altar-Podest (eine Stufe), auf dem der Goldhaufen gut sichtbar steht
        c.set(0, y, 0, "gold_block");
        // Vier Feuerschalen auf niedrigen Sockeln
        c.rot4(() -> {
            c.set(5, y + 1, 5, "chiseled_stone_bricks");
            c.set(5, y + 2, 5, "andesite_wall");
            c.set(5, y + 3, 5, "lantern[hanging=false]");
            c.set(5, y + 1, 4, stairs("stone_brick_stairs", "north", false));
            c.set(4, y + 1, 5, stairs("stone_brick_stairs", "west", false));
            c.set(6, y + 1, 5, "decorated_pot[facing=west]");
            // kleine Mauerstücke als Deckung
            c.set(8, y + 1, 0, "polished_diorite");
            c.set(8, y + 2, 0, "polished_diorite_slab[type=bottom]");
            c.set(8, y + 1, 1, stairs("polished_diorite_stairs", "north", false));
            c.set(8, y + 1, -1, stairs("polished_diorite_stairs", "south", false));
        });
        // Umgestürzte Säulentrommeln (Deckung zwischen den Reihen, auf dem Stylobat)
        c.rot2(() -> {
            for (int x = -3; x <= 1; x++) c.set(x, 0, 17, "quartz_pillar[axis=x]");
            c.set(2, 0, 17, "chiseled_quartz_block");
            c.set(-4, 0, 17, stairs("quartz_stairs", "east", false));
            c.set(0, 1, 17, "moss_carpet");
            for (int z = -2; z <= 2; z++) c.set(17, 0, z, "quartz_pillar[axis=z]");
            c.set(17, 1, 0, "quartz_slab[type=bottom]");
            c.set(16, 0, 3, "cobblestone_slab[type=bottom]");
        });
        // Wasserbecken mit Seerosen an zwei Seiten des Stylobats
        c.rot2(() -> {
            for (int x = -3; x <= 3; x++)
                for (int z = 19; z <= 21; z++) {
                    boolean rim = Math.abs(x) == 3 || z == 19 || z == 21;
                    c.set(x, -1, z, rim ? "smooth_quartz" : "water");
                    if (!rim) c.set(x, -2, z, "prismarine_bricks");
                }
            c.set(-1, 0, 20, "lily_pad");
            c.set(1, 0, 20, "lily_pad");
        });
    }

    // ------------------------------------------------------------------ Garten außerhalb der Plattform

    private void garden(Canvas c) {
        for (int x = -37; x <= 37; x++)
            for (int z = -37; z <= 37; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 36.0 || (Math.abs(x) <= 26 && Math.abs(z) <= 26)) continue;
                double n = Noise.n2(x, z, 4, 11);
                String s = n < 0.55 ? "grass_block" : n < 0.7 ? "coarse_dirt" : n < 0.8 ? "podzol" : "moss_block";
                if (Math.abs(Math.abs(x) - Math.abs(z)) < 2 && d < 34) s = Pal.of("gravel", "cobblestone", "dirt_path").pick(c.rnd);
                c.set(x, -2, z, s);
                // leichte Grashügel
                if (Noise.n2(x, z, 6, seed() + 4) > 0.8 && d > 28 && d < 34 && !s.equals("gravel") && !s.equals("cobblestone")
                        && !s.equals("dirt_path")) { c.set(x, -2, z, "dirt"); c.set(x, -1, z, s); }
            }
        // Wege von den Startpunkten zum Tempel (Steinplatten mit Rand)
        c.rot4(() -> {
            for (int x = 26; x <= 35; x++)
                for (int z = -2; z <= 2; z++) {
                    c.set(x, -2, z, Math.abs(z) == 2 ? "polished_andesite"
                            : Pal.of("stone_bricks", 3, "mossy_stone_bricks", 2, "cracked_stone_bricks", 1).pick(c.rnd));
                    c.clear(x, -1, z);
                }
            Kit.lampPost(c, 28, -1, 3, 2, "andesite_wall", false);
            Kit.lampPost(c, 28, -1, -3, 2, "andesite_wall", false);
            Kit.lampPost(c, 33, -1, 3, 2, "andesite_wall", false);
            Kit.lampPost(c, 33, -1, -3, 2, "andesite_wall", false);
        });
        // Olivenbäume und Zypressen, Ruinenmauern, Blumenbeete
        c.rot4(() -> {
            Kit.bigTree(c, 30, -1, 12, 5, "oak_log", "oak_wood", "azalea_leaves", c.rnd, 3.0);
            Kit.cypress(c, 28, -1, -18, 9, c.rnd);
            Kit.cypress(c, 33, -1, -8, 8, c.rnd);
            Kit.cypress(c, 31, -1, -13, 7, c.rnd);
            for (int z = 17; z <= 22; z++) {
                int hh = z == 17 ? 4 : z == 22 ? 1 : z == 18 ? 3 : 2;
                for (int y = -1; y < -1 + hh; y++) c.set(30, y, z, Pal.of("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks").pick(c.rnd));
            }
            c.set(30, 3, 17, stairs("stone_brick_stairs", "south", false));
            c.set(29, -1, 19, "mossy_cobblestone_slab[type=bottom]");
            Kit.bush(c, 29, -1, 24, "flowering_azalea_leaves", c.rnd);
            Kit.bush(c, 26, -1, 29, "azalea_leaves", c.rnd);
            // kleines Hochbeet
            for (int x = 22; x <= 24; x++) {
                c.set(x, -1, -29, "mud_bricks");
                c.set(x, 0, -29, x == 23 ? "rose_bush[half=lower]" : "flowering_azalea");
            }
            c.set(23, 1, -29, "rose_bush[half=upper]");
        });
        Kit.scatter(c, -37, -37, 37, 37, -3, -1, n -> n.equals("grass_block") || n.equals("moss_block"), 0.35,
                Pal.of("short_grass", 10, "poppy", 2, "cornflower", 2, "allium", 1, "oxeye_daisy", 2, "tall:tall_grass", 2,
                        "tall:rose_bush", 1, "fern", 2, "azure_bluet", 1, "tall:lilac", 1));
    }

    // ------------------------------------------------------------------ Statuen in den Ecken

    private void statues(Canvas c) {
        c.rot4(() -> {
            int sx = 30, sz = 30;
            int by = c.top(sx, sz, -12, 30);
            if (by == Integer.MIN_VALUE) by = -2;
            int y0 = Math.max(by, -2);
            c.fill(sx - 2, y0 - 3, sz - 2, sx + 2, y0, sz + 2, Pal.of("stone_bricks", 3, "mossy_stone_bricks", 2));
            c.fill(sx - 1, y0 + 1, sz - 1, sx + 1, y0 + 2, sz + 1, "chiseled_stone_bricks");
            for (int i = 0; i < 4; i++) {
                int dx = Kit.DIR[i][0], dz = Kit.DIR[i][1];
                for (int t = -1; t <= 1; t++)
                    c.setIfEmpty(sx + dx * 2 + (dz != 0 ? t : 0), y0 + 1, sz + dz * 2 + (dx != 0 ? t : 0),
                            stairs("stone_brick_stairs", Kit.opposite(Kit.FACES[i]), false));
            }
            int y = y0 + 3;
            for (int k = 0; k < 3; k++) { c.set(sx - 1, y + k, sz, "calcite"); c.set(sx + 1, y + k, sz, "calcite"); }
            c.fill(sx - 1, y + 3, sz, sx + 1, y + 6, sz, "smooth_quartz");
            c.set(sx, y + 2, sz, stairs("quartz_stairs", "north", true));
            c.set(sx, y + 4, sz, "chiseled_quartz_block");
            c.set(sx - 2, y + 6, sz, "smooth_quartz");
            c.set(sx - 2, y + 5, sz, "quartz_pillar[axis=y]");
            c.set(sx - 2, y + 4, sz, "smooth_quartz");
            for (int k = -1; k <= 6; k++) c.set(sx - 2, y + 2 + k, sz - 1, "lightning_rod[facing=up]");
            c.set(sx - 2, y + 9, sz - 1, "end_rod[facing=up]");
            c.set(sx + 2, y + 6, sz, "smooth_quartz");
            c.fill(sx + 2, y + 3, sz + 1, sx + 2, y + 5, sz + 1, "gold_block");
            c.set(sx + 2, y + 4, sz + 1, "orange_glazed_terracotta");
            c.set(sx, y + 7, sz, "chiseled_quartz_block");
            c.set(sx, y + 8, sz, "red_wool");
            c.set(sx, y + 8, sz + 1, "red_carpet");
            c.set(sx, y + 7, sz - 1, stairs("smooth_quartz_stairs", "south", true));
            c.set(sx + 1, y, sz, "mossy_stone_bricks");
            c.setIfEmpty(sx + 1, y + 3, sz - 1, "vine[south=true]");
            c.set(sx - 3, y0 + 1, sz - 3, "campfire[lit=true]");
            c.set(sx - 3, y0, sz - 3, "stone_bricks");
            c.set(sx + 3, y0 + 1, sz - 3, "campfire[lit=true]");
            c.set(sx + 3, y0, sz - 3, "stone_bricks");
        });
    }

    // ------------------------------------------------------------------ Kulisse

    private void backdrop(Canvas c) {
        // Wasserfälle von den Bergen ins Tal
        int[][] falls = {{-5, 48}, {47, -12}, {-44, -22}};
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
        for (int i = 0; i < 120; i++) {
            double a = c.rnd.nextDouble() * Math.PI * 2;
            double r = 43 + c.rnd.nextDouble() * 8;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int t = c.top(x, z, -12, 40);
            if (t == Integer.MIN_VALUE || t > 20) continue;
            String g = de.marc.arena.arena.build.Blocks.name(c.get(x, t, z));
            if (!g.equals("grass_block") && !g.equals("coarse_dirt") && !g.equals("moss_block")) continue;
            if (c.rnd.nextInt(3) == 0) Kit.oak(c, x, t + 1, z, 4 + c.rnd.nextInt(2), "oak_log", "oak_leaves", c.rnd);
            else Kit.cypress(c, x, t + 1, z, 6 + c.rnd.nextInt(5), c.rnd);
        }
        Kit.scatter(c, -52, -52, 52, 52, -12, 24, n -> n.equals("grass_block"), 0.25,
                Pal.of("short_grass", 8, "fern", 2, "poppy", 1, "tall:tall_grass", 2, "dandelion", 1));
    }
}
