package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Blocks;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;
import java.util.ArrayList;
import java.util.List;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Lobby „Sternwarte über den Wolken“: eine Felsinsel über dem Wolkenmeer in ewiger Nacht.
 * Mitte: Sternenplatz mit Sternkarte und Planetenmodell. Norden: Observatorium mit Kupferkuppel und
 * Riesenteleskop (Altar der Mutationen). Osten: Sternenbasar unter der Mondsichel (Händler). Westen:
 * Halle der Sternbilder (Ruhmeshalle). Süden: Sternentor zu den Arenen. Nordosten: Sternenarchiv
 * mit der Treppe ins Mutations-Museum. Planeten, Monde, Wolken und Polarlicht hängen als Display-Entities
 * an den Markierungen „sky_*“ (siehe LobbyCosmos).
 */
public final class Lobby extends ArenaDesign {

    @Override public String id() { return "lobby"; }
    @Override public String displayName() { return "Sternwarte"; }
    @Override public String description() { return "Sternwarte über den Wolken – Händler, Altar der Mutationen, Halle der Sternbilder, Sternentor."; }
    @Override public String icon() { return "SPYGLASS"; }
    @Override public int playRadius() { return 40; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "meadow"; }
    @Override public int[] skyColors() { return new int[]{0x05061A, 0x23204A}; }

    // ------------------------------------------------------------------ Paletten

    static final Pal ROCK = Pal.of("deepslate", 5, "tuff", 3, "cobbled_deepslate", 2, "blackstone", 2, "calcite", 1,
            "smooth_basalt", 2, "deepslate_copper_ore", 1, "amethyst_block", 1, "tuff_bricks", 1);
    static final Pal PATH = Pal.of("calcite", 5, "polished_diorite", 3, "smooth_quartz", 1, "diorite", 1);
    static final Pal DARK = Pal.of("polished_deepslate", 5, "deepslate_tiles", 3, "polished_blackstone", 2, "deepslate_bricks", 1);
    static final Pal NIGHT = Pal.of("black_concrete", 4, "polished_blackstone", 3, "blackstone", 1, "deepslate_tiles", 2);
    static final String BRASS = "waxed_cut_copper";
    static final String BRASS_SLAB = "waxed_cut_copper_slab";
    static final String BRASS_STAIRS = "waxed_cut_copper_stairs";
    static final String VERDI = "waxed_oxidized_copper";
    static final String VERDI_CUT = "waxed_oxidized_cut_copper";
    static final String LANTERN = "waxed_copper_lantern[hanging=false]";
    static final String LANTERN_H = "waxed_copper_lantern[hanging=true]";
    static final String BULB = "waxed_copper_bulb[lit=true,powered=false]";
    static final String BULB_V = "waxed_oxidized_copper_bulb[lit=true,powered=false]";

    // ------------------------------------------------------------------ Lage der Stationen

    /** Observatorium (Norden). */
    static final int OX = 0, OZ = -28, OR = 10;
    /** Drehpunkt des Teleskops und Ziel (der große Ringplanet). */
    static final int PY = 11;
    static final int[] GIANT = {-12, 64, -62};
    /** Basar (Osten), Halle (Westen), Tor (Süden). */
    static final int BX = 25, HX = -25, GZ = 25;

    @Override
    protected void build(Canvas c) {
        island(c);
        plaza(c);
        orrery(c);
        paths(c);
        observatory(c);
        bazaar(c);
        constellationHall(c);
        starGate(c);
        gardens(c);
        lookouts(c);
        perimeter(c);
        underside(c);
        satellites(c);
        museum(c);
        sky(c);
        trophyRoom(c);
        parkour(c);
        c.mark("spawn", 0, 0, 10);
    }

    // ------------------------------------------------------------------ Hilfen

    static double dist(double x, double z) { return Math.sqrt(x * x + z * z); }

    /** Himmelsrichtung, in die (dx,dz) überwiegend zeigt. */
    static String dirOf(double dx, double dz) {
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? "east" : "west";
        return dz >= 0 ? "south" : "north";
    }

    /** Inselkante in Richtung des Winkels (Norden ausgebuchtet für das Observatorium). */
    double edge(double x, double z) {
        double a = Math.atan2(z, x), d = dist(x, z);
        double north = d < 0.01 ? 0 : Math.max(0, -z / d);
        double south = d < 0.01 ? 0 : Math.max(0, z / d);
        return 33.0 + 2.6 * Noise.n2(Math.cos(a) * 3 + 11, Math.sin(a) * 3 + 11, 1.1, seed())
                + 9.0 * Math.pow(north, 5) + 1.5 * Math.pow(south, 8);
    }

    // ------------------------------------------------------------------ Insel

    private void island(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 44, (x, z) -> dist(x, z) > edge(x, z) ? Integer.MIN_VALUE : -1, 3, (x, y, z, depth, top) -> {
            if (depth == 0) {
                double n = Noise.n2(x, z, 5, seed + 3);
                double m = Noise.rand(x, 0, z, seed + 4);
                if (n > 0.72) return "pale_moss_block";
                if (n < 0.22) return m < 0.5 ? "moss_block" : "grass_block";
                return m < 0.06 ? "podzol" : "grass_block";
            }
            if (edge(x, z) - dist(x, z) < 2.5) return Pal.of("tuff", 3, "cobbled_deepslate", 3, "deepslate", 2, "mossy_cobblestone", 1, "calcite", 1).pick(c.rnd);
            return depth < 3 ? (Noise.rand(x, y, z, seed) < 0.8 ? "dirt" : "rooted_dirt") : "deepslate";
        });
        // Felskante: oberste Lage am Rand als Stein, damit die Insel wie ein Felsen wirkt
        for (int x = -45; x <= 45; x++)
            for (int z = -45; z <= 45; z++) {
                if (c.isEmpty(x, -1, z)) continue;
                double e = edge(x, z) - dist(x, z);
                if (e < 1.3 && Noise.rand(x, 1, z, seed) < 0.7) c.set(x, -1, z, Pal.of("mossy_cobblestone", 2, "tuff", 2, "cobbled_deepslate", 2, "moss_block", 1).pick(c.rnd));
            }
    }

    private void underside(Canvas c) {
        long seed = seed();
        Kit.underside(c, 44, -3, 44, ROCK, seed + 5);
        // Amethyst-Drusen und Kristalle an der Unterseite, glühende Beeren, Wurzeln, bleiches Moos
        for (int x = -44; x <= 44; x++)
            for (int z = -44; z <= 44; z++) {
                int low = Integer.MIN_VALUE;
                for (int y = -60; y <= -3; y++) if (!c.isEmpty(x, y, z)) { low = y; break; }
                if (low == Integer.MIN_VALUE || !c.isEmpty(x, low - 1, z)) continue;
                double g = Noise.n2(x, z, 6, seed + 21);
                double r = Noise.rand(x, low, z, seed + 22);
                if (g > 0.74) {
                    c.set(x, low, z, r < 0.3 ? "budding_amethyst" : "amethyst_block");
                    if (r < 0.45) c.set(x, low - 1, z, r < 0.2 ? "amethyst_cluster[facing=down]" : "large_amethyst_bud[facing=down]");
                } else if (r < 0.06) {
                    int len = 1 + c.rnd.nextInt(5);
                    for (int i = 1; i <= len; i++)
                        c.set(x, low - i, z, i == len ? "cave_vines[age=25,berries=true]" : "cave_vines_plant[berries=" + (c.rnd.nextInt(3) == 0) + "]");
                } else if (r < 0.10) {
                    c.set(x, low - 1, z, "hanging_roots");
                } else if (r < 0.13) {
                    int len = 1 + c.rnd.nextInt(3);
                    for (int i = 1; i <= len; i++) c.set(x, low - i, z, "pale_hanging_moss[tip=" + (i == len) + "]");
                } else if (r < 0.145) {
                    c.set(x, low, z, "crying_obsidian");
                } else if (r < 0.16) {
                    c.set(x, low, z, "glowstone");
                }
            }
        // Laternen an langen Ketten unter dem Inselrand
        for (int k = 0; k < 14; k++) {
            double a = k / 14.0 * Math.PI * 2 + 0.2;
            double r = 26 + (k % 3) * 2.5;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            int low = Integer.MIN_VALUE;
            for (int y = -60; y <= -2; y++) if (!c.isEmpty(x, y, z)) { low = y; break; }
            if (low == Integer.MIN_VALUE) continue;
            int len = 3 + (k * 7) % 6;
            for (int i = 1; i < len; i++) c.set(x, low - i, z, "waxed_copper_chain[axis=y]");
            c.set(x, low - len, z, k % 2 == 0 ? LANTERN_H : "soul_lantern[hanging=true]");
        }
        // Wasserfall aus dem Teich über die Westkante ins Wolkenmeer
        int fx = -33, fz = 15;
        for (int w = 0; w < 2; w++) {
            for (int x = -21; x >= fx - 4; x--) {
                if (c.isEmpty(x, -1, fz + w) && dist(x, fz + w) > edge(x, fz + w)) {
                    c.set(x, -1, fz + w, "water");
                    for (int y = -2; y >= -46; y--) if (c.isEmpty(x, y, fz + w)) c.set(x, y, fz + w, "water[level=8]");
                    break;
                }
                c.set(x, -1, fz + w, "water");
                c.set(x, -2, fz + w, "gravel");
                c.clear(x, 0, fz + w);
            }
        }
    }

    // ------------------------------------------------------------------ Sternenplatz

    /** Sterne der Bodenkarte (x, z) und Linien zwischen ihnen (Index-Paare). */
    static final int[][] FLOOR_STARS = {
            {-6, -3}, {-4, -5}, {-2, -6}, {-5, -1}, {-7, 1},            // „Der Drache“
            {3, -6}, {5, -5}, {6, -3}, {7, -5},                         // „Die Waage“
            {4, 3}, {6, 2}, {7, 4}, {5, 6}, {3, 6},                     // „Der Kelch“
            {-3, 4}, {-5, 5}, {-4, 7}, {-2, 7}                          // „Der Pfeil“
    };
    static final int[][] FLOOR_LINES = {{0, 1}, {1, 2}, {0, 3}, {3, 4}, {5, 6}, {6, 7}, {6, 8}, {9, 10}, {10, 11}, {11, 12}, {12, 13}, {13, 9},
            {14, 15}, {15, 16}, {16, 17}, {17, 14}};

    private void plaza(Canvas c) {
        for (int x = -14; x <= 14; x++)
            for (int z = -14; z <= 14; z++) {
                double d = dist(x, z);
                if (d > 13.5) continue;
                double a = Math.atan2(z, x);
                String s;
                if (d > 12.7) s = "polished_blackstone_bricks";
                else if (d > 12.0) s = BRASS;
                else if (d > 9.2) {
                    // Tierkreis-Band: zwölf Felder abwechselnd, mit Zeichen-Steinen in der Mitte
                    int sector = (int) Math.floor((a + Math.PI) / (Math.PI * 2) * 12) % 12;
                    double mid = -Math.PI + (sector + 0.5) * Math.PI * 2 / 12;
                    double mx = Math.cos(mid) * 10.6, mz = Math.sin(mid) * 10.6;
                    boolean sign = Math.abs(x - mx) < 0.75 && Math.abs(z - mz) < 0.75;
                    double border = Math.abs(Math.sin((a + Math.PI) * 6)) ;
                    if (sign) s = sector % 3 == 0 ? "waxed_chiseled_copper" : sector % 3 == 1 ? "chiseled_tuff_bricks" : "chiseled_resin_bricks";
                    else if (border < 0.09) s = BRASS;
                    else s = sector % 2 == 0 ? "polished_deepslate" : "deepslate_tiles";
                } else if (d > 8.6) s = "smooth_quartz";
                else s = NIGHT.pick(c.rnd);
                c.set(x, -1, z, s);
            }
        // Windrose: vier lange und vier kurze Strahlen aus Quarz, Spitzen leuchten
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double len = i % 2 == 0 ? 8.4 : 6.6;
            for (double t = 4.6; t <= len; t += 0.25) {
                double w = 1.25 * (1 - (t - 4.6) / (len - 4.6 + 0.4));
                for (double s = -w; s <= w; s += 0.25) {
                    int x = (int) Math.round(Math.cos(a) * t - Math.sin(a) * s), z = (int) Math.round(Math.sin(a) * t + Math.cos(a) * s);
                    c.set(x, -1, z, s < 0 ? "smooth_quartz" : "polished_diorite");
                }
            }
            c.set((int) Math.round(Math.cos(a) * (len + 0.4)), -1, (int) Math.round(Math.sin(a) * (len + 0.4)), "pearlescent_froglight");
        }
        // Sternkarte: Sternbilder mit Linien und leuchtenden Sternen
        for (int[] l : FLOOR_LINES) {
            int[] p = FLOOR_STARS[l[0]], q = FLOOR_STARS[l[1]];
            int n = Math.max(Math.abs(q[0] - p[0]), Math.abs(q[1] - p[1])) * 2;
            for (int i = 0; i <= n; i++) {
                int x = (int) Math.round(p[0] + (q[0] - p[0]) * i / (double) n), z = (int) Math.round(p[1] + (q[1] - p[1]) * i / (double) n);
                if (dist(x, z) < 4.6) continue;
                String cur = Blocks.name(c.get(x, -1, z));
                if (cur.equals("smooth_quartz") || cur.equals("polished_diorite")) continue;
                c.set(x, -1, z, "light_gray_glazed_terracotta".equals(cur) ? cur : "calcite");
            }
        }
        for (int i = 0; i < FLOOR_STARS.length; i++) {
            int[] p = FLOOR_STARS[i];
            if (dist(p[0], p[1]) < 4.6) continue;
            c.set(p[0], -1, p[1], i % 4 == 0 ? "ochre_froglight" : i % 4 == 2 ? "verdant_froglight" : "sea_lantern");
        }
        // Funkelnde Einzelsterne (Endstäbe als Lichtpunkte im Boden wären Stolperfallen – daher Glas über Licht)
        for (int k = 0; k < 26; k++) {
            int x = (int) Math.round((Noise.rand(k, 1, 0, seed()) * 2 - 1) * 8), z = (int) Math.round((Noise.rand(k, 2, 0, seed()) * 2 - 1) * 8);
            if (dist(x, z) < 4.8 || dist(x, z) > 8.4) continue;
            String cur = Blocks.name(c.get(x, -1, z));
            if (!(cur.equals("black_concrete") || cur.equals("polished_blackstone") || cur.equals("blackstone") || cur.equals("deepslate_tiles"))) continue;
            c.set(x, -1, z, "glowstone");
        }
        // Bänke, Laternen und Blumenkübel am Platzrand, in den Lücken zwischen den Wegen
        for (int k = 0; k < 8; k++) {
            double a = (k + 0.5) * Math.PI / 4;
            if (k == 5 || k == 6) continue; // Nordosten/Norden frei für Archiv und Portikus
            double cx = Math.cos(a), cz = Math.sin(a);
            int lx = (int) Math.round(cx * 13.0), lz = (int) Math.round(cz * 13.0);
            c.set(lx, 0, lz, "polished_blackstone_wall");
            c.set(lx, 1, lz, "polished_blackstone_wall");
            c.set(lx, 2, lz, "waxed_copper_chain[axis=y]");
            c.set(lx, 3, lz, BULB);
            // Bank: zwei Treppen tangential, Lehne nach außen
            String back = dirOf(cx, cz);
            for (double s : new double[]{-1.6, -0.6}) {
                int bx = (int) Math.round(cx * 11.6 - cz * s), bz = (int) Math.round(cz * 11.6 + cx * s);
                c.set(bx, 0, bz, stairs("pale_oak_stairs", back, false));
            }
            for (double s : new double[]{0.8, 1.8}) {
                int bx = (int) Math.round(cx * 11.6 - cz * s), bz = (int) Math.round(cz * 11.6 + cx * s);
                c.set(bx, 0, bz, k % 2 == 0 ? "potted_open_eyeblossom" : "potted_flowering_azalea_bush");
            }
        }
    }

    // ------------------------------------------------------------------ Planetenmodell (Orrery)

    private void orrery(Canvas c) {
        // Dreistufiges, rundes Podest
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = dist(x, z);
                if (d <= 4.6) c.set(x, -1, z, d > 4.0 ? "polished_blackstone_bricks" : "chiseled_polished_blackstone");
                if (d <= 4.4 && d > 3.4) c.set(x, 0, z, "polished_blackstone_brick_slab[type=bottom]");
                if (d <= 3.4) c.set(x, 0, z, d > 2.6 ? "polished_deepslate" : "deepslate_tiles");
                if (d <= 2.6 && d > 1.6) c.set(x, 1, z, BRASS_SLAB + "[type=bottom]");
                if (d <= 1.6) c.set(x, 1, z, "waxed_copper_block");
            }
        // Messing-Geländer mit Ketten zwischen kleinen Pfosten auf der mittleren Stufe
        // symmetrisch: 12 Pfosten auf dem Ring (±1,±3), (±3,±1), (±2,±2) – N/O/S/W bleiben offen
        for (int[] q : new int[][]{{1, 3}, {3, 1}, {2, 2}})
            for (int sx : new int[]{-1, 1})
                for (int sz : new int[]{-1, 1}) c.set(q[0] * sx, 1, q[1] * sz, "waxed_copper_bars");
        // Mittelsäule mit Zahnrädern; oben sitzt die Sonne (Display, Markierung)
        for (int y = 2; y <= 4; y++) c.set(0, y, 0, y == 3 ? "waxed_chiseled_copper" : "waxed_copper_grate");
        for (int[] d : Kit.DIR) {
            c.set(d[0], 2, d[1], stairs(BRASS_STAIRS, Kit.opposite(dirOf(d[0], d[1])), false));
            c.set(d[0], 4, d[1], "waxed_copper_trapdoor[facing=" + dirOf(d[0], d[1]) + ",half=top,open=false]");
        }
        c.set(0, 5, 0, "lightning_rod[facing=up]");
        c.mark("sky_orrery", 0, 7, 0);
        // vier kleine Leuchtsteine an den Stufen
        for (int[] p : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) c.set(p[0], -1, p[1], "pearlescent_froglight");
    }

    // ------------------------------------------------------------------ Wege

    private void path(Canvas c, int x1, int z1, int x2, int z2, int halfWidth, boolean lamps) {
        double len = dist(x2 - x1, z2 - z1);
        double ux = (x2 - x1) / len, uz = (z2 - z1) / len;
        for (double t = 0; t <= len; t += 0.4)
            for (double s = -halfWidth - 1; s <= halfWidth + 1; s += 0.4) {
                int x = (int) Math.round(x1 + ux * t - uz * s), z = (int) Math.round(z1 + uz * t + ux * s);
                if (c.isEmpty(x, -1, z)) continue;
                String cur = Blocks.name(c.get(x, -1, z));
                if (!(cur.equals("grass_block") || cur.equals("moss_block") || cur.equals("pale_moss_block") || cur.equals("podzol")
                        || cur.equals("mossy_cobblestone") || cur.equals("tuff") || cur.equals("cobbled_deepslate") || cur.equals("polished_deepslate")
                        || cur.equals("calcite") || cur.equals("polished_diorite") || cur.equals("smooth_quartz") || cur.equals("diorite"))) continue;
                boolean rim = Math.abs(s) > halfWidth + 0.3;
                c.set(x, -1, z, rim ? "polished_deepslate" : PATH.pick(c.rnd));
            }
        // Messing-Sterne im Weg und Laternen am Rand
        for (double t = 3; t < len - 1; t += 5) {
            int x = (int) Math.round(x1 + ux * t), z = (int) Math.round(z1 + uz * t);
            c.set(x, -1, z, "sea_lantern");
            if (!lamps) continue;
            for (int side : new int[]{-1, 1}) {
                double s = side * (halfWidth + 1.6);
                int lx = (int) Math.round(x1 + ux * t - uz * s), lz = (int) Math.round(z1 + uz * t + ux * s);
                if (!c.isEmpty(lx, 0, lz)) continue;
                c.set(lx, 0, lz, "pale_oak_fence");
                c.set(lx, 1, lz, "pale_oak_fence");
                c.set(lx, 2, lz, LANTERN);
            }
        }
    }

    private void paths(Canvas c) {
        path(c, 13, 0, 19, 0, 1, true);      // Basar
        path(c, -13, 0, -18, 0, 1, true);    // Halle
        path(c, 0, 13, 0, 19, 1, true);      // Sternentor
        path(c, 0, -13, 0, -17, 2, false);   // Observatorium
        path(c, 9, -9, 12, -12, 1, false);   // Archiv
        // Gartenpfade (schmal, ohne Laternen)
        path(c, 9, 9, 20, 20, 0, false);
        path(c, -9, 9, -19, 17, 0, false);
        path(c, -9, -9, -20, -19, 0, false);
    }

    // ------------------------------------------------------------------ Observatorium (Norden)

    private void observatory(Canvas c) {
        double R = OR;
        // Grundplatte und Sockel
        for (int x = -OR - 3; x <= OR + 3; x++)
            for (int z = -OR - 3; z <= OR + 3; z++) {
                double d = dist(x, z);
                int wx = OX + x, wz = OZ + z;
                if (d > R + 2.3) continue;
                for (int y = -6; y <= -2; y++) c.set(wx, y, wz, ROCK.pick(c.rnd));
                if (d > R + 0.6) { c.set(wx, -1, wz, "polished_blackstone_bricks"); if (d > R + 1.5) c.set(wx, 0, wz, "polished_blackstone_brick_slab[type=bottom]"); continue; }
                // Innenboden: Ringe aus Fliesen, Messinglinie, große Stern-Intarsie
                double a = Math.atan2(z, x);
                String f;
                if (Math.abs(d - 6.5) < 0.5) f = BRASS;
                else if (d < 6.0) {
                    double star = Math.abs(Math.cos(a * 4)) * 4.6 + 1.0;
                    f = d < star ? (d < 2.2 ? "polished_deepslate" : "smooth_quartz") : "deepslate_tiles";
                } else f = ((int) Math.floor(a / (Math.PI / 12)) & 1) == 0 ? "polished_deepslate" : "deepslate_tiles";
                c.set(wx, -1, wz, f);
            }
        // Außenwand: 12 Pfeiler, hohe Bogenfenster, Gesims
        for (int x = -OR - 1; x <= OR + 1; x++)
            for (int z = -OR - 1; z <= OR + 1; z++) {
                double d = dist(x, z);
                if (d > R + 0.5 || d <= R - 0.6) continue;
                double a = Math.atan2(z, x);
                double seg = (a + Math.PI) / (Math.PI * 2) * 12;
                double f = seg - Math.floor(seg);
                boolean pier = f < 0.16 || f > 0.84;
                for (int y = 0; y <= 9; y++) {
                    String s;
                    if (pier) s = y == 0 ? "polished_deepslate" : y == 9 ? "chiseled_quartz_block" : "quartz_pillar[axis=y]";
                    else if (y == 0) s = "polished_deepslate";
                    else if (y == 4) s = "chiseled_quartz_block";
                    else if (y >= 1 && y <= 7 && Math.abs(f - 0.5) < 0.2 && y != 4) s = y == 7 ? "quartz_bricks" : "light_blue_stained_glass_pane";
                    else s = (y == 8 || y == 9) ? "smooth_quartz" : "quartz_bricks";
                    c.set(OX + x, y, OZ + z, s);
                }
            }
        // Gesims (umgedrehte Treppen nach außen) und Messingband als Kuppelfuß
        for (int x = -OR - 2; x <= OR + 2; x++)
            for (int z = -OR - 2; z <= OR + 2; z++) {
                double d = dist(x, z);
                if (d > R + 0.5 && d <= R + 1.5) c.set(OX + x, 9, OZ + z, stairs("quartz_stairs", dirOf(-x, -z), true));
                if (d > R - 0.6 && d <= R + 0.5) c.set(OX + x, 10, OZ + z, BRASS);
            }
        // Kuppel: Halbkugel aus Grünspan-Kupfer mit Rippen, Bändern und Schlitz zum Teleskop
        double tdx = GIANT[0] - OX, tdy = GIANT[1] - PY, tdz = GIANT[2] - OZ;
        double tl = Math.sqrt(tdx * tdx + tdy * tdy + tdz * tdz);
        double ux = tdx / tl, uy = tdy / tl, uz = tdz / tl;
        double hl = dist(ux, uz), hx = ux / hl, hz = uz / hl;  // Azimut des Teleskops
        for (int x = -OR - 1; x <= OR + 1; x++)
            for (int z = -OR - 1; z <= OR + 1; z++)
                for (int y = 11; y <= 11 + OR + 1; y++) {
                    double d = Math.sqrt(x * x + (y - 10.5) * (y - 10.5) + z * z);
                    if (d > R + 0.5 || d <= R - 0.6) continue;
                    double side = x * -hz + z * hx;   // Abstand zur Schlitzebene
                    double front = x * hx + z * hz;
                    if (Math.abs(side) < 2.4 && (front > -2.5 || y > 17)) {
                        if (Math.abs(side) > 1.7) c.set(OX + x, y, OZ + z, "waxed_copper_grate");
                        continue;
                    }
                    double a = Math.atan2(z, x);
                    double rib = Math.abs(Math.sin(a * 6));
                    String s = rib < 0.13 ? "waxed_weathered_cut_copper" : (y == 14 || y == 18) ? VERDI_CUT : VERDI;
                    c.set(OX + x, y, OZ + z, s);
                }
        // Kuppelspitze mit Laterne und Blitzableiter (neben dem Schlitz)
        int sx = (int) Math.round(OX + hz * 3), sz = (int) Math.round(OZ - hx * 3);
        c.set(sx, 21, sz, "waxed_copper_block");
        c.set(sx, 22, sz, "lightning_rod[facing=up]");
        // Innen: Säule (Montierung), Gabel, Teleskop
        telescope(c, ux, uy, uz, hx, hz);
        observatoryInside(c, hx, hz);
        // Portikus mit Säulen, Giebel und Tür
        portico(c);
        c.mark("text_altar", 0, 6, -15);
    }

    private void telescope(Canvas c, double ux, double uy, double uz, double hx, double hz) {
        // Pfeiler
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                double d = dist(x, z);
                if (d > 2.3) continue;
                for (int y = 0; y <= 6; y++) {
                    if (d > 1.6 && y > 1) continue;
                    String s = y == 0 ? "polished_deepslate" : y == 1 ? (d > 1.6 ? stairs("polished_deepslate_stairs", dirOf(-x, -z), false) : "deepslate_tiles")
                            : (y == 3 || y == 6) ? BRASS : "polished_deepslate";
                    c.set(OX + x, y, OZ + z, s);
                }
            }
        // Gabel: zwei Messingarme rechts und links des Rohrs bis zum Drehpunkt
        double px = -hz, pz = hx;   // senkrecht zum Azimut
        for (int side : new int[]{-1, 1})
            for (int y = 7; y <= PY; y++) {
                int x = (int) Math.round(OX + px * 2.6 * side), z = (int) Math.round(OZ + pz * 2.6 * side);
                c.set(x, y, z, y == PY ? "waxed_chiseled_copper" : BRASS);
            }
        for (double s = -2.6; s <= 2.6; s += 0.5) c.set((int) Math.round(OX + px * s), 7, (int) Math.round(OZ + pz * s), "waxed_copper_block");
        // Rohr: Voxel-Zylinder entlang der Zielrichtung; vorne breiter, Messingringe, Linse, Okular hinten
        double t0 = -6.5, t1 = 23.5;
        int ext = 25;
        for (int x = -ext; x <= ext; x++)
            for (int y = -9; y <= ext; y++)
                for (int z = -ext; z <= ext; z++) {
                    double t = x * ux + y * uy + z * uz;
                    if (t < t0 || t > t1) continue;
                    double qx = x - ux * t, qy = y - uy * t, qz = z - uz * t;
                    double r = Math.sqrt(qx * qx + qy * qy + qz * qz);
                    double rad = t > 14 ? 2.3 : t > 4 ? 1.9 : t > -2 ? 1.5 : 1.25;
                    if (r > rad) continue;
                    String s;
                    double band = t - Math.floor(t / 3.2) * 3.2;
                    if (t > t1 - 0.8) s = r < rad - 0.7 ? "light_blue_stained_glass" : "waxed_copper_block";
                    else if (t < t0 + 0.8) s = r < 0.7 ? "black_concrete" : "waxed_copper_block";
                    else if (band < 0.7) s = BRASS;
                    else s = r < rad - 0.9 ? "black_concrete" : "blue_terracotta";
                    c.set(OX + x, PY + y, OZ + z, s);
                }
        // Sucherfernrohr (klein, parallel versetzt)
        double ox = -hz * 2.3, oz = hx * 2.3;
        for (double t = 3; t <= 9; t += 0.4) {
            int x = (int) Math.round(OX + ox + ux * t), y = (int) Math.round(PY + 1.2 + uy * t), z = (int) Math.round(OZ + oz + uz * t);
            c.set(x, y, z, t > 8.5 ? "light_blue_stained_glass" : t < 3.5 ? BRASS : "waxed_copper_block");
        }
        c.mark("sky_lens", (int) Math.round(OX + ux * (t1 + 1)), (int) Math.round(PY + uy * (t1 + 1)), (int) Math.round(OZ + uz * (t1 + 1)));
    }

    private void observatoryInside(Canvas c, double hx, double hz) {
        // Galerie auf Höhe 6 entlang der Wand, Kupfergitter als Geländer
        for (int x = -OR; x <= OR; x++)
            for (int z = -OR; z <= OR; z++) {
                double d = dist(x, z);
                if (d > OR - 0.6 || d < OR - 3.0) continue;
                c.set(OX + x, 5, OZ + z, "dark_oak_slab[type=top]");
                if (d < OR - 2.2) c.set(OX + x, 6, OZ + z, "waxed_copper_bars");
            }
        // Wendel an der Wand hinauf zur Galerie (Westseite), halbe Stufen
        double a0 = Math.PI * 0.95;
        for (int k = 0; k <= 11; k++) {
            double a = a0 + k * 0.13;
            double h = k * 0.5;
            int y = (int) Math.floor(h);
            boolean slab = h - y > 0.25;
            for (double r = OR - 2.6; r <= OR - 0.8; r += 0.6) {
                int x = (int) Math.round(OX + Math.cos(a) * r), z = (int) Math.round(OZ + Math.sin(a) * r);
                for (int yy = Math.max(0, y); yy <= 4; yy++) c.clear(x, yy, z);
                if (k >= 6 && k <= 10) c.clear(x, 5, z);
                if (slab) { c.set(x, y, z, "dark_oak_slab[type=bottom]"); if (y >= 1) c.set(x, y - 1, z, "dark_oak_planks"); }
                else if (y >= 1) c.set(x, y - 1, z, "dark_oak_planks");
            }
        }
        for (double a = a0; a < a0 + 1.6; a += 0.1) {
            int x = (int) Math.round(OX + Math.cos(a) * (OR - 2.4)), z = (int) Math.round(OZ + Math.sin(a) * (OR - 2.4));
            c.clear(x, 6, z);
        }
        // Erdgeschoss: Regale, Pulte, Karten zwischen den Fenstern; Leuchten unter der Galerie
        for (int k = 0; k < 24; k++) {
            double a = (k + 0.5) * Math.PI / 12;
            double cx = Math.cos(a), cz = Math.sin(a);
            if (cz > 0.82) continue;                           // Tür (Süden)
            if (a > a0 - 0.1 && a < a0 + 1.7) continue;        // Treppe
            int x = (int) Math.round(OX + cx * (OR - 1.0)), z = (int) Math.round(OZ + cz * (OR - 1.0));
            String face = dirOf(-cx, -cz);
            switch (k % 6) {
                case 0, 3 -> { c.set(x, 0, z, "bookshelf"); c.set(x, 1, z, "chiseled_bookshelf[facing=" + face + ",slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=false,slot_3_occupied=true,slot_4_occupied=false,slot_5_occupied=true]"); c.set(x, 2, z, "bookshelf"); }
                case 1 -> { c.set(x, 0, z, "lectern[facing=" + face + ",has_book=true]"); }
                case 2 -> { c.set(x, 0, z, "cartography_table"); c.set(x, 1, z, Kit.candle("white", 2)); }
                case 4 -> { c.set(x, 0, z, "dark_oak_shelf[facing=" + face + "]"); c.set(x, 1, z, "dark_oak_shelf[facing=" + face + "]"); }
                default -> { c.set(x, 0, z, "barrel[facing=up]"); c.set(x, 1, z, "potted_torchflower"); }
            }
            if (k % 3 == 0) c.set(OX + (int) Math.round(cx * (OR - 2.0)), 4, OZ + (int) Math.round(cz * (OR - 2.0)), LANTERN_H);
        }
        // Lichter oben in der Kuppel
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + 0.3;
            int x = (int) Math.round(OX + Math.cos(a) * (OR - 1.5)), z = (int) Math.round(OZ + Math.sin(a) * (OR - 1.5));
            c.set(x, 9, z, BULB_V);
        }
        // Altar der Mutationen vor dem Pfeiler (Richtung Tür)
        int ax = OX, az = OZ + 6;
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = dist(x, z);
                if (d > 2.9) continue;
                c.set(ax + x, -1, az + z, d > 2.2 ? "amethyst_block" : d > 1.2 ? "purpur_block" : "crying_obsidian");
            }
        c.set(ax, 0, az, "enchanting_table");
        c.mark("item_altar", ax, 1, az);
        for (int[] p : new int[][]{{2, 2}, {-2, 2}, {2, -2}, {-2, -2}}) {
            c.set(ax + p[0], 0, az + p[1], "amethyst_cluster[facing=up]");
        }
        c.set(ax + 2, 0, az, Kit.candle("purple", 3));
        c.set(ax - 2, 0, az, Kit.candle("magenta", 4));
        c.set(ax, 0, az + 2, Kit.candle("white", 2));
    }

    private void portico(Canvas c) {
        int zf = OZ + OR;      // Außenkante der Wand (Süden)
        // Türöffnung mit Rundbogen
        for (int x = -2; x <= 2; x++)
            for (int y = 0; y <= 4; y++) {
                if (y == 4 && Math.abs(x) == 2) continue;
                for (int z = zf - 1; z <= zf + 1; z++) c.clear(x, y, z);
            }
        for (int x = -2; x <= 2; x++) c.set(x, 5, zf, "chiseled_quartz_block");
        c.set(0, 6, zf, "waxed_chiseled_copper");
        // Vorhalle: Boden, zwei Säulenpaare, Gebälk und flacher Giebel
        for (int x = -5; x <= 5; x++)
            for (int z = zf + 1; z <= zf + 4; z++) c.set(x, -1, z, (x + z & 1) == 0 ? "polished_deepslate" : "smooth_quartz");
        for (int x : new int[]{-4, 4})
            for (int z : new int[]{zf + 3}) {
                c.set(x, 0, z, "quartz_bricks");
                for (int y = 1; y <= 6; y++) c.set(x, y, z, "quartz_pillar[axis=y]");
                c.set(x, 7, z, "chiseled_quartz_block");
            }
        for (int x = -5; x <= 5; x++)
            for (int z = zf + 1; z <= zf + 4; z++) {
                c.set(x, 8, z, "smooth_quartz");
                int h = 5 - Math.abs(x);
                if (z == zf + 4) {
                    c.set(x, 8, z, stairs("quartz_stairs", "north", true));
                    for (int y = 9; y <= 9 + h / 2; y++) c.set(x, y, z, y == 9 + h / 2 ? stairs("quartz_stairs", x < 0 ? "east" : x > 0 ? "west" : "north", false) : "quartz_bricks");
                }
            }
        c.set(0, 12, zf + 4, "waxed_chiseled_copper");
        c.set(0, 13, zf + 4, "lightning_rod[facing=up]");
        // Laternen am Gebälk, Banner an den Säulen
        Kit.hangLantern(c, -2, 7, zf + 2, 1, false);
        Kit.hangLantern(c, 2, 7, zf + 2, 1, false);
        for (int x : new int[]{-4, 4}) c.set(x, 5, zf + 4, "blue_wall_banner[facing=south]");
        // Feuerschalen neben der Treppe
        for (int x : new int[]{-6, 6}) {
            c.set(x, 0, zf + 4, "polished_blackstone_bricks");
            c.set(x, 1, zf + 4, "soul_campfire[lit=true,signal_fire=false]");
        }
    }

    // ------------------------------------------------------------------ Sternenbasar (Osten)

    private void bazaar(Canvas c) {
        int x0 = BX;
        // Plattform aus Holz mit Teppich
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = dist(x, z);
                if (d > 6.8) continue;
                c.set(x0 + x, -1, z, d > 6.0 ? "stripped_dark_oak_wood[axis=y]" : ((x + z) & 1) == 0 ? "dark_oak_planks" : "spruce_planks");
                if (d < 3.5 && x < 1) c.set(x0 + x, 0, z, Math.abs(z) % 2 == 0 ? "purple_carpet" : "blue_carpet");
            }
        // Pfosten und gestreiftes Zeltdach (Blau/Lila mit Messingkante), nach vorne (Westen) abfallend
        for (int[] p : new int[][]{{-4, -5}, {-4, 5}, {3, -5}, {3, 5}})
            for (int y = 0; y <= 4; y++) c.set(x0 + p[0], y, p[1], "dark_oak_log[axis=y]");
        for (int z = -6; z <= 6; z++) {
            String wool = (Math.floorMod(z, 2) == 0) ? "blue_wool" : "purple_wool";
            for (int x = -5; x <= 4; x++) {
                int y = x < -2 ? 4 : x < 1 ? 5 : 6;
                c.set(x0 + x, y, z, wool);
            }
            c.set(x0 - 6, 4, z, Math.abs(z) % 2 == 0 ? "yellow_carpet" : "orange_carpet");
            c.set(x0 + 5, 6, z, BRASS_SLAB + "[type=bottom]");
        }
        for (int x = -5; x <= 5; x++) for (int z : new int[]{-7, 7}) c.set(x0 + x, x < -2 ? 4 : x < 1 ? 5 : 6, z, BRASS_SLAB + "[type=bottom]");
        // Theke mit Waren
        for (int z = -3; z <= 3; z++) {
            c.set(x0 - 2, 0, z, z == 0 ? "waxed_chiseled_copper" : "barrel[facing=west]");
            c.set(x0 - 2, 1, z, "dark_oak_slab[type=bottom]");
        }
        c.set(x0 - 2, 2, -3, "decorated_pot");
        c.set(x0 - 2, 2, 3, "potted_open_eyeblossom");
        c.set(x0 - 2, 2, -1, LANTERN);
        c.set(x0 - 2, 2, 2, "amethyst_cluster[facing=up]");
        c.set(x0 - 2, 2, 1, "emerald_block");
        c.mark("item_shop", x0 - 2, 2, 0);
        c.mark("text_shop", x0 - 2, 8, 0);
        // Rückwand mit Regalen, Truhen und Fernrohren
        for (int z = -4; z <= 4; z++) {
            c.set(x0 + 2, 0, z, z % 2 == 0 ? "chest[facing=west]" : "barrel[facing=up]");
            c.set(x0 + 3, 0, z, "dark_oak_planks");
            c.set(x0 + 3, 1, z, "dark_oak_shelf[facing=west]");
            c.set(x0 + 3, 2, z, (z & 1) == 0 ? "chiseled_bookshelf[facing=west,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=false]" : "dark_oak_shelf[facing=west]");
            c.set(x0 + 3, 3, z, "dark_oak_planks");
            c.set(x0 + 3, 4, z, "dark_oak_planks");
        }
        c.set(x0 + 2, 1, -2, "brewing_stand");
        c.set(x0 + 2, 1, 2, "waxed_copper_lantern[hanging=false]");
        c.set(x0 + 1, 0, 4, "cauldron");
        c.set(x0 + 1, 0, -4, "fletching_table");
        Kit.hangLantern(c, x0 - 1, 4, -3, 0, false);
        Kit.hangLantern(c, x0 - 1, 4, 3, 0, true);
        // Mondsichel über dem Stand (leuchtend), in der y-z-Ebene hinter der Rückwand
        for (int y = 0; y <= 12; y++)
            for (int z = -7; z <= 7; z++) {
                double dy = y - 6.0, dz = z;
                boolean outer = dy * dy + dz * dz <= 5.6 * 5.6;
                boolean cut = (dy - 1.6) * (dy - 1.6) + (dz + 2.4) * (dz + 2.4) <= 4.8 * 4.8;
                if (!outer || cut) continue;
                double rim = Math.sqrt(dy * dy + dz * dz);
                c.set(x0 + 5, 7 + y - 3, z, rim > 4.8 ? "ochre_froglight" : "shroomlight");
            }
        c.set(x0 + 5, 6, 0, "dark_oak_log[axis=y]");
        // Seitlich: kleines Zelt mit Kisten, Fässern und einem Fernrohr auf Dreibein
        c.set(x0 - 4, 0, -6, "barrel[facing=up]");
        c.set(x0 - 4, 1, -6, "potted_flowering_azalea_bush");
        c.set(x0 - 5, 0, 6, "hay_block[axis=x]");
        c.set(x0 - 5, 1, 6, "decorated_pot");
        c.set(x0 + 5, 0, -6, "barrel[facing=up]");
        c.set(x0 + 5, 0, 6, "chest[facing=west]");
        miniScope(c, x0 - 5, 0, -3, "west");
        miniScope(c, x0 - 5, 0, 3, "west");
    }

    /** Kleines Fernrohr auf einem Ständer: Zaunpfosten, darauf ein liegender Blitzableiter. */
    private void miniScope(Canvas c, int x, int y, int z, String face) {
        c.set(x, y, z, "dark_oak_fence");
        c.set(x, y + 1, z, "lightning_rod[facing=" + face + "]");
    }

    // ------------------------------------------------------------------ Halle der Sternbilder (Westen)

    private void constellationHall(Canvas c) {
        int x0 = HX;
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) {
                double d = dist(x, z);
                if (d > 7.8) continue;
                double a = Math.atan2(z, x);
                String s;
                if (d > 7.0) s = "polished_blackstone_bricks";
                else if (d > 6.4) s = BRASS;
                else if (Math.abs(d - 3.6) < 0.45) s = "gold_block";
                else s = ((int) Math.floor((a + Math.PI) / (Math.PI / 8)) & 1) == 0 ? "smooth_quartz" : "calcite";
                c.set(x0 + x, -1, z, s);
            }
        // Halbkreis aus sieben Säulen (Westseite), verbunden durch einen Bogenring
        for (int k = 0; k < 7; k++) {
            double a = Math.PI / 2 + k * Math.PI / 6;     // 90°..270° → Westhälfte
            int x = (int) Math.round(x0 + Math.cos(a) * 6.6), z = (int) Math.round(Math.sin(a) * 6.6);
            c.set(x, 0, z, "chiseled_quartz_block");
            for (int y = 1; y <= 7; y++) c.set(x, y, z, "quartz_pillar[axis=y]");
            c.set(x, 8, z, "chiseled_quartz_block");
            c.set(x, 9, z, BRASS_SLAB + "[type=bottom]");
            if (k % 2 == 1) {
                String in = dirOf(-Math.cos(a), -Math.sin(a));
                int bx = in.equals("east") ? 1 : in.equals("west") ? -1 : 0, bz = in.equals("south") ? 1 : in.equals("north") ? -1 : 0;
                c.set(x + bx, 6, z + bz, "light_blue_wall_banner[facing=" + in + "]");
            }
            c.set(x + (int) Math.round(-Math.cos(a)), 0, z + (int) Math.round(-Math.sin(a)), "waxed_copper_lantern[hanging=false]");
        }
        for (double a = Math.PI / 2; a <= Math.PI * 1.5 + 0.01; a += 0.05) {
            int x = (int) Math.round(x0 + Math.cos(a) * 6.6), z = (int) Math.round(Math.sin(a) * 6.6);
            c.set(x, 8, z, "chiseled_quartz_block");
            int ox = (int) Math.round(x0 + Math.cos(a) * 7.6), oz = (int) Math.round(Math.sin(a) * 7.6);
            c.setIfEmpty(ox, 8, oz, stairs("quartz_stairs", dirOf(-Math.cos(a), -Math.sin(a)), true));
        }
        // Siegerpodest 2-1-3 (nach Osten blickend) mit Kupfergolem-Statuen
        c.fill(x0 - 2, 0, -1, x0, 2, 1, "gold_block");
        c.fill(x0 - 2, 0, -4, x0, 1, -2, "iron_block");
        c.fill(x0 - 2, 0, 2, x0, 0, 4, "waxed_copper_block");
        for (int z = -4; z <= 4; z++) c.set(x0 + 1, 0, z, Math.abs(z) <= 1 ? stairs("quartz_stairs", "west", false) : stairs("polished_blackstone_brick_stairs", "west", false));
        // Podest-Plätze bleiben frei (Siegerehrung); Statuen stehen auf den Sockeln daneben
        c.mark("podium", x0 - 1, 0, 0);
        c.mark("podium_face", x0 + 12, 0, 0);   // Blick nach Osten – fehlt sie, gilt die der anderen Lobby
        // Platz 4: eine Mülltonne vor dem Podest (Kessel mit Deckel, Fliegen-Deko)
        c.set(x0 + 3, 0, 3, "cauldron");
        c.set(x0 + 3, -1, 3, "polished_blackstone");
        c.set(x0 + 4, 0, 3, "iron_trapdoor[facing=east,half=bottom,open=true]");
        c.set(x0 + 3, 0, 5, "dead_bush");
        c.set(x0 + 2, 0, 4, "composter[level=7]");
        c.mark("podium_trash", x0 + 3, 0, 3);
        // Ranglistentafel über dem Durchgang zum Trophäenraum (Westbogen)
        c.mark("leaderboard", x0 - 5, 5, 1);
        c.mark("sky_constellation", x0 - 1, 13, 0);
        // Sockel mit Kristallen vor dem Podest
        for (int z : new int[]{-6, 6}) {
            c.set(x0 + 3, 0, z, "polished_blackstone_bricks");
            c.set(x0 + 3, 1, z, "amethyst_block");
            c.set(x0 + 3, 2, z, z < 0 ? "waxed_copper_golem_statue[copper_golem_pose=star,facing=east]"
                    : "waxed_exposed_copper_golem_statue[copper_golem_pose=running,facing=east]");
        }
    }

    // ------------------------------------------------------------------ Trophäenraum (hinter der Ruhmeshalle)

    /**
     * Rechteckiger Pavillon westlich der Ruhmeshalle, über eine kurze Brücke erreichbar. Innen zwei Regal-Ebenen an
     * Nord-, West- und Südwand (Markierungen "trophy", in Reihenfolge der Belegung) und ein Podest in der Mitte.
     */
    private void trophyRoom(Canvas c) {
        int xa = -51, xb = -37, za = -4, zb = 7;          // Außenwände
        Kit.floatingIsland(c, -44, -1, 1, 8.5, 13, Pal.of("moss_block", 2, "pale_moss_block", 1), Pal.of("tuff", 2, "deepslate", 1),
                Pal.of("deepslate", 4, "amethyst_block", 1, "calcite", 1, "blackstone", 1), seed() + 77);
        for (int x = xa - 1; x <= xb + 1; x++)
            for (int z = za - 1; z <= zb + 1; z++)
                for (int y = 0; y <= 9; y++) c.clear(x, y, z);
        // Boden: Schachbrett aus Kalzit/Tiefenschiefer, goldene Mittelbahn
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++) {
                boolean edge = x == xa || x == xb || z == za || z == zb;
                String f = edge ? "polished_blackstone_bricks" : (z == 1 || z == 2) && x > xa + 4 ? "waxed_cut_copper"
                        : ((x + z) & 1) == 0 ? "calcite" : "polished_deepslate";
                c.set(x, -1, z, f);
                c.set(x, -2, z, "polished_blackstone");
            }
        // Wände mit Pfeilern und Fensterband
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++) {
                boolean wallX = x == xa || x == xb, wallZ = z == za || z == zb;
                if (!wallX && !wallZ) continue;
                boolean corner = wallX && wallZ;
                int along = wallX ? z : x;
                boolean pillar = corner || Math.floorMod(along, 3) == 0;
                for (int y = 0; y <= 5; y++) {
                    String b;
                    if (pillar) b = y == 0 || y == 5 ? "chiseled_quartz_block" : "quartz_pillar[axis=y]";
                    else if (y == 0) b = "polished_blackstone_bricks";
                    else if (y == 4) b = "purple_stained_glass";
                    else b = "polished_deepslate";
                    c.set(x, y, z, b);
                }
                c.set(x, 6, z, "waxed_cut_copper");
            }
        // Dach: Glas mit Kupferstreben und Leuchten
        for (int x = xa + 1; x < xb; x++)
            for (int z = za + 1; z < zb; z++) {
                boolean beam = Math.floorMod(x, 3) == 0 || Math.floorMod(z, 4) == 0;
                c.set(x, 6, z, beam ? "waxed_cut_copper" : "tinted_glass");
                if (Math.floorMod(x, 3) == 0 && Math.floorMod(z, 4) == 0) {
                    c.set(x, 6, z, "pearlescent_froglight");
                    c.set(x, 5, z, "end_rod[facing=down]");
                }
            }
        // Eingang (Ostwand) mit Bogen
        for (int z = 1; z <= 2; z++) for (int y = 0; y <= 2; y++) c.clear(xb, y, z);
        c.set(xb, 3, 1, "polished_blackstone_brick_stairs[facing=south,half=top]");
        c.set(xb, 3, 2, "polished_blackstone_brick_stairs[facing=north,half=top]");
        c.set(xb + 1, 3, 0, LANTERN);
        c.set(xb + 1, 3, 3, LANTERN);
        c.mark("text_trophy_room", xb + 1, 4, 1);
        // Brücke zur Ruhmeshalle
        for (int x = xb + 1; x <= -32; x++) {
            for (int z = 0; z <= 3; z++) {
                for (int y = 0; y <= 3; y++) if (z == 1 || z == 2 || x <= -34) c.clear(x, y, z);
                if (z == 1 || z == 2) { c.set(x, -1, z, (x & 1) == 0 ? "calcite" : "waxed_cut_copper"); c.set(x, -2, z, "polished_blackstone"); }
            }
            if (x <= -34) {
                c.set(x, -1, 0, "polished_blackstone_bricks");
                c.set(x, -1, 3, "polished_blackstone_bricks");
                c.set(x, 0, 0, "polished_blackstone_wall");
                c.set(x, 0, 3, "polished_blackstone_wall");
            }
        }
        // Regale: Ebene 1 auf Sockeln (y 0), Ebene 2 auf einem Sims (Stufe oben, y 2); Leuchten dahinter in der Wand
        List<int[]> slots = new ArrayList<>();      // x, z, Wand-dx, Wand-dz
        for (int x : new int[]{-49, -47, -45, -43, -41, -39}) slots.add(new int[]{x, za + 1, 0, -1});
        for (int z : new int[]{-2, 0, 3, 5}) slots.add(new int[]{xa + 1, z, -1, 0});
        for (int x : new int[]{-49, -47, -45, -43, -41, -39}) slots.add(new int[]{x, zb - 1, 0, 1});
        for (int x = xa + 1; x < xb; x++) {           // durchgehende Theken an Nord- und Südwand
            for (int z : new int[]{za + 1, zb - 1}) {
                c.set(x, 0, z, "polished_blackstone_brick_slab[type=bottom]");
                c.set(x, 2, z, "polished_blackstone_brick_slab[type=top]");
            }
        }
        for (int z = za + 1; z < zb; z++) {
            c.set(xa + 1, 0, z, "polished_blackstone_brick_slab[type=bottom]");
            c.set(xa + 1, 2, z, "polished_blackstone_brick_slab[type=top]");
        }
        for (int tier = 0; tier < 2; tier++)
            for (int[] sl : slots) {
                int y = tier == 0 ? 1 : 3;
                if (tier == 0) c.set(sl[0], 0, sl[1], "polished_blackstone_bricks");
                c.set(sl[0] + sl[2], y, sl[1] + sl[3], "ochre_froglight");
                c.mark("trophy", sl[0], y, sl[1]);
            }
        // Mittelpodest mit großem Pokal
        c.fill(-45, 0, 0, -43, 0, 3, "polished_blackstone_bricks");
        for (int z = 0; z <= 3; z++) { c.set(-46, 0, z, "polished_blackstone_brick_stairs[facing=east]"); c.set(-42, 0, z, "polished_blackstone_brick_stairs[facing=west]"); }
        c.set(-44, 0, 1, "gold_block");
        c.set(-44, 0, 2, "gold_block");
        c.mark("trophy_center", -44, 1, 1);
        c.mark("text_trophies", -44, 5, 1);
        // Banner und Laternen innen
        for (int x : new int[]{-48, -40}) {
            c.set(x, 5, za + 1, "yellow_wall_banner[facing=south]");
            c.set(x, 5, zb - 1, "yellow_wall_banner[facing=north]");
        }
        c.set(xa + 1, 5, 1, "purple_wall_banner[facing=east]");
        c.set(xa + 1, 5, 2, "purple_wall_banner[facing=east]");
    }

    // ------------------------------------------------------------------ Sternentor (Süden)

    private void starGate(Canvas c) {
        int z0 = GZ, cy = 5;
        double rin = 5.6, rout = 7.6;
        for (int x = -9; x <= 9; x++)
            for (int y = -3; y <= 14; y++) {
                double d = Math.sqrt(x * x + (y - cy) * (y - cy));
                if (d > rout + 0.3 || d <= rin) continue;
                double a = Math.atan2(y - cy, x);
                double ray = Math.abs(Math.sin(a * 6));
                String s;
                if (d < rin + 0.8) s = ray < 0.2 ? "waxed_cut_copper" : "chiseled_polished_blackstone";
                else if (d > rout - 0.5) s = ray < 0.2 ? "gilded_blackstone" : "polished_blackstone_bricks";
                else s = ray < 0.2 ? "waxed_chiseled_copper" : "polished_blackstone";
                for (int z = z0; z <= z0 + 1; z++) if (y >= 0 || d > rin + 1.5) c.set(x, y, z, s);
            }
        // Strahlen außen (Endstäbe) und Sockel-Pfeiler
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * (rout + 1.2)), y = (int) Math.round(cy + Math.sin(a) * (rout + 1.2));
            if (y < 1) continue;
            String f = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? "east" : "west") : (Math.sin(a) > 0 ? "up" : "down");
            c.set(x, y, z0, "end_rod[facing=" + f + "]");
        }
        for (int x : new int[]{-8, 8}) {
            c.fill(x - 1, 0, z0 - 1, x + 1, 1, z0 + 2, "polished_blackstone_bricks");
            c.set(x, 2, z0, "soul_campfire[lit=true,signal_fire=false]");
            c.set(x, 2, z0 + 1, "polished_blackstone_brick_slab[type=bottom]");
        }
        // Boden unter dem Tor: Ring aus Messing und Leuchtstein
        for (int x = -6; x <= 6; x++)
            for (int z = z0 - 3; z <= z0 + 4; z++) c.set(x, -1, z, Math.abs(x) == 6 || z == z0 - 3 ? "polished_blackstone_bricks" : (x + z & 1) == 0 ? "polished_deepslate" : "deepslate_tiles");
        for (int x = -5; x <= 5; x++) c.set(x, -1, z0 - 2, x % 2 == 0 ? "sea_lantern" : BRASS);
        c.mark("sky_vortex", 0, cy, z0);
        c.mark("text_arena", 0, 15, z0);
        // Aussichtsbalkon hinter dem Tor, über das Wolkenmeer
        for (int x = -6; x <= 6; x++)
            for (int z = z0 + 2; z <= z0 + 14; z++) {
                double d = dist(x, z - (z0 + 6));
                if (d > 6.6 && z > z0 + 6) continue;
                c.set(x, -1, z, d < 2.2 ? "waxed_chiseled_copper" : ((x + z) & 1) == 0 ? "polished_blackstone_bricks" : "polished_deepslate");
                c.set(x, -2, z, "polished_blackstone");
            }
        for (int x = -7; x <= 7; x++)
            for (int z = z0 + 2; z <= z0 + 15; z++) {
                double d = dist(x, z - (z0 + 6));
                boolean in = !(d > 6.6 && z > z0 + 6) && Math.abs(x) <= 6;
                if (in) continue;
                boolean nb = false;
                for (int[] dd : Kit.DIR) {
                    int nx = x + dd[0], nz = z + dd[1];
                    double nd = dist(nx, nz - (z0 + 6));
                    if (!(nd > 6.6 && nz > z0 + 6) && Math.abs(nx) <= 6 && nz >= z0 + 2 && nz <= z0 + 14) nb = true;
                }
                if (nb && c.isEmpty(x, -1, z)) { c.set(x, -1, z, "polished_blackstone"); c.set(x, 0, z, "waxed_copper_bars"); }
            }
        for (int x = -4; x <= 4; x += 4)
            for (int k = 0; k < 5; k++) c.set(x, -3 - k, z0 + 4 + k * 2, "polished_blackstone_bricks");
        c.set(-6, 1, z0 + 10, LANTERN);
        c.set(6, 1, z0 + 10, LANTERN);
        miniScope(c, -3, 0, z0 + 11, "south");
        miniScope(c, 3, 0, z0 + 11, "south");
    }

    /** Freier Platz für einen Baum: Gras ringsum, darüber nichts Gebautes, nicht am Rand, nicht auf Wegen. */
    private boolean treeSpot(Canvas c, int x, int z) {
        if (Math.abs(x) <= 3 || Math.abs(z) <= 3) return false;
        if (dist(x, z) < 15 || dist(x, z) > edge(x, z) - 4) return false;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                String g = c.get(x + dx, -1, z + dz);
                if (g == null) return false;
                String n = Blocks.name(g);
                if (!(n.equals("grass_block") || n.equals("moss_block") || n.equals("pale_moss_block") || n.equals("podzol"))) return false;
                for (int y = 0; y <= 6; y++) if (!c.isEmpty(x + dx, y, z + dz)) return false;
            }
        return true;
    }

    // ------------------------------------------------------------------ Nachtgarten

    private void gardens(Canvas c) {
        // Bäume: feste Plätze plus alle freien Gartenflächen (Abstand ≥ 7), Kirsche und bleiche Eiche gemischt
        java.util.List<int[]> placed = new java.util.ArrayList<>();
        int[][] fixed = {{17, 13}, {-16, -12}, {-14, 22}, {22, 24}, {-27, 9}, {27, -15}, {-14, -25}};
        java.util.List<int[]> cand = new java.util.ArrayList<>(java.util.Arrays.asList(fixed));
        for (int k = 0; k < 220; k++) {
            double a = Noise.rand(k, 5, 0, seed()) * Math.PI * 2, r = 15 + Noise.rand(k, 6, 0, seed()) * 18;
            cand.add(new int[]{(int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r)});
        }
        int planted = 0;
        for (int[] t : cand) {
            if (!treeSpot(c, t[0], t[1])) continue;
            boolean near = false;
            for (int[] q : placed) if (dist(q[0] - t[0], q[1] - t[1]) < 7) near = true;
            if (near) continue;
            placed.add(t);
            int kind = planted++ % 3;
            if (kind == 2) {
                // kleiner blühender Azaleenbaum
                Kit.oak(c, t[0], 0, t[1], 3 + c.rnd.nextInt(2), "oak_log", c.rnd.nextBoolean() ? "flowering_azalea_leaves" : "azalea_leaves", c.rnd);
            } else {
                boolean cherry = kind == 0;
                Kit.bigTree(c, t[0], 0, t[1], 4 + c.rnd.nextInt(3), cherry ? "cherry_log" : "pale_oak_log", cherry ? "cherry_wood" : "pale_oak_wood",
                        cherry ? "cherry_leaves" : "pale_oak_leaves", c.rnd, 2.0 + c.rnd.nextDouble() * 0.6);
            }
            if (placed.size() >= 26) break;
        }
        // Moos unter Blättern hängen lassen, Glühflechten an Blattunterseiten
        for (int x = -44; x <= 44; x++)
            for (int z = -44; z <= 44; z++)
                for (int y = 3; y <= 12; y++) {
                    String s = c.get(x, y, z);
                    if (s == null || !Blocks.name(s).equals("pale_oak_leaves") || !c.isEmpty(x, y - 1, z)) continue;
                    double r = Noise.rand(x, y, z, seed() + 9);
                    if (r < 0.28) {
                        int len = 1 + (int) (r * 10) % 3;
                        for (int i = 1; i <= len && c.isEmpty(x, y - i, z) && y - i > 0; i++) c.set(x, y - i, z, "pale_hanging_moss[tip=" + (i == len) + "]");
                    }
                }
        // Teich (Südwesten) mit Seerosen und Seegurken, Ufer aus Kies und Moos
        for (int x = -22; x <= -12; x++)
            for (int z = 10; z <= 20; z++) {
                double d = Math.sqrt((x + 17) * (x + 17) + (z - 15) * (z - 15) * 1.3);
                if (d > 4.6) continue;
                if (d > 3.6) { c.set(x, -1, z, Noise.rand(x, 0, z, 3) < 0.5 ? "gravel" : "moss_block"); continue; }
                c.set(x, -1, z, "water");
                c.set(x, -2, z, d < 2 ? "water" : "clay");
                c.set(x, -3, z, "clay");
                c.clear(x, 0, z);
                double r = Noise.rand(x, 1, z, 4);
                if (r < 0.22) c.set(x, 0, z, "lily_pad");
                else if (r < 0.32) c.set(x, d < 2 ? -2 : -1, z, "sea_pickle[pickles=4,waterlogged=true]");
            }
        // Felsnadeln mit Amethyst und Glühflechten
        int[][] rocks = {{-29, 3}, {28, 9}, {-7, 21}, {-18, -27}};
        for (int[] r : rocks) {
            if (!c.isEmpty(r[0], 0, r[1])) continue;
            Kit.boulder(c, r[0], 0, r[1], 1.8, Pal.of("tuff", 3, "deepslate", 2, "calcite", 1, "smooth_basalt", 2), seed() + r[0]);
            c.set(r[0], 2, r[1], "amethyst_block");
            c.set(r[0], 3, r[1], "amethyst_cluster[facing=up]");
            for (int[] d : Kit.DIR) c.setIfEmpty(r[0] + d[0] * 2, 0, r[1] + d[1] * 2, "glow_lichen[down=true,east=false,north=false,south=false,up=false,west=false,waterlogged=false]");
        }
        // Blumen, Glühwürmchen-Büsche, Augenblüten, Fackellilien, Laub
        Kit.scatter(c, -44, -44, 44, 44, -2, -1, n -> n.equals("grass_block") || n.equals("moss_block") || n.equals("pale_moss_block") || n.equals("podzol"), 0.42,
                Pal.of("short_grass", 10, "fern", 3, "open_eyeblossom", 3, "firefly_bush", 3, "torchflower", 1, "allium", 1, "lily_of_the_valley", 2,
                        "azure_bluet", 2, "pale_moss_carpet", 3, "wildflowers[facing=north,flower_amount=3]", 2, "wildflowers[facing=east,flower_amount=4]", 2,
                        "leaf_litter[facing=south,segment_amount=2]", 2, "bush", 2, "tall:tall_grass", 2, "tall:large_fern", 1, "cornflower", 1,
                        "glow_lichen[down=true,east=false,north=false,south=false,up=false,west=false,waterlogged=false]", 2));
        // Azaleen-Büsche verstreut
        int[][] bushes = {{14, 7}, {-14, -6}, {7, 16}, {-7, -16}, {19, 3}, {-19, -3}, {24, -12}, {-24, 13}};
        for (int[] b : bushes) if (c.isEmpty(b[0], 0, b[1])) Kit.bush(c, b[0], 0, b[1], c.rnd.nextBoolean() ? "flowering_azalea_leaves" : "azalea_leaves", c.rnd);
    }

    // ------------------------------------------------------------------ Aussichtspunkte am Rand

    private void lookouts(Canvas c) {
        double[] angles = {0.62, 2.30, 3.85, 5.55};
        for (double a : angles) {
            double cx = Math.cos(a), cz = Math.sin(a);
            double r = edge(cx * 30, cz * 30) - 3.5;
            int x0 = (int) Math.round(cx * r), z0 = (int) Math.round(cz * r);
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++) {
                    double d = dist(x, z);
                    if (d > 2.9) continue;
                    c.set(x0 + x, -1, z0 + z, d > 2.2 ? "polished_deepslate" : d < 0.6 ? "waxed_chiseled_copper" : "smooth_quartz");
                    c.clear(x0 + x, 0, z0 + z);
                    c.clear(x0 + x, 1, z0 + z);
                }
            String out = dirOf(cx, cz);
            // Fernrohr nach außen, Bank dahinter
            int sx = (int) Math.round(x0 + cx * 1.5), sz = (int) Math.round(z0 + cz * 1.5);
            c.set(sx, 0, sz, "dark_oak_fence");
            c.set(sx, 1, sz, "lightning_rod[facing=" + out + "]");
            for (double s : new double[]{-1, 0, 1}) {
                int bx = (int) Math.round(x0 - cx * 1.5 - cz * s), bz = (int) Math.round(z0 - cz * 1.5 + cx * s);
                c.set(bx, 0, bz, stairs("pale_oak_stairs", Kit.opposite(out), false));
            }
            int lx = (int) Math.round(x0 - cz * 2.6), lz = (int) Math.round(z0 + cx * 2.6);
            c.set(lx, 0, lz, "pale_oak_fence");
            c.set(lx, 1, lz, LANTERN);
        }
    }

    // ------------------------------------------------------------------ Rand

    private void perimeter(Canvas c) {
        for (int x = -46; x <= 46; x++)
            for (int z = -46; z <= 46; z++) {
                if (z > GZ + 1 && Math.abs(x) <= 7) continue;   // Balkon hat ein eigenes Geländer
                if (c.isEmpty(x, -1, z)) continue;
                String top = Blocks.name(c.get(x, -1, z));
                if (top.equals("water")) continue;
                boolean edge = false;
                for (int[] d : Kit.DIR) if (c.top(x + d[0], z + d[1], -3, -1) == Integer.MIN_VALUE) edge = true;
                if (!edge) continue;
                if (!c.isEmpty(x, 0, z) && !Blocks.name(c.get(x, 0, z)).matches(".*(grass|fern|flower|bush|eyeblossom|moss_carpet|lichen|litter|bluet|allium|valley|cornflower|torchflower)")) continue;
                if (Math.floorMod(x * 7 + z * 13, 13) == 0) {
                    c.set(x, 0, z, "polished_blackstone_bricks");
                    c.set(x, 1, z, LANTERN);
                    c.clear(x, 2, z);
                } else {
                    c.set(x, 0, z, Pal.of("deepslate_brick_wall", 3, "polished_blackstone_wall", 2, "cobbled_deepslate_wall", 1).pick(c.rnd));
                    c.clear(x, 1, z);
                }
            }
    }

    // ------------------------------------------------------------------ Schwebende Felsen ringsum

    private void satellites(Canvas c) {
        // x, Höhe, z, Radius, Thema (0 Garten, 1 Kristall, 2 Ruine, 3 Laternen, 4 Teich)
        int[][] isl = {{50, 6, -20, 6, 0}, {-47, 12, 26, 7, 2}, {14, -10, 52, 5, 4}, {-38, -4, -44, 6, 1}, {40, 16, 36, 4, 3},
                {30, 22, -48, 4, 0}, {-20, 20, 50, 4, 3}, {54, -6, 12, 3, 1}, {-8, 28, -54, 4, 2}};
        for (int[] i : isl) {
            int x0 = i[0], y0 = i[1], z0 = i[2], r = i[3];
            Kit.floatingIsland(c, x0, y0, z0, r, r * 2.4, Pal.of("grass_block", 3, "pale_moss_block", 1, "moss_block", 1),
                    Pal.of("dirt", 3, "rooted_dirt", 1), Pal.of("deepslate", 4, "tuff", 2, "calcite", 1, "amethyst_block", 1, "blackstone", 1), seed() + x0);
            switch (i[4]) {
                case 0 -> {   // Garten: Baum, Büsche, Bank mit Laterne
                    Kit.bigTree(c, x0, y0 + 1, z0, 4, "cherry_log", "cherry_wood", "cherry_leaves", c.rnd, 2.4);
                    Kit.bush(c, x0 + 2, y0 + 1, z0 - 2, "flowering_azalea_leaves", c.rnd);
                    Kit.bush(c, x0 - 2, y0 + 1, z0 + 2, "azalea_leaves", c.rnd);
                    c.set(x0 - 2, y0 + 1, z0 - 2, stairs("pale_oak_stairs", "north", false));
                    c.set(x0 - 3, y0 + 1, z0 - 2, "pale_oak_fence");
                    c.set(x0 - 3, y0 + 2, z0 - 2, LANTERN);
                }
                case 1 -> {   // Kristall: Amethyst-Nadeln in verschiedenen Höhen
                    int[][] sp = {{0, 0, 5}, {2, 1, 3}, {-1, 2, 2}, {-2, -1, 3}, {1, -2, 2}};
                    for (int[] q : sp) {
                        if (dist(q[0], q[1]) > r - 1) continue;
                        for (int y = 1; y <= q[2]; y++) c.set(x0 + q[0], y0 + y, z0 + q[1], y == q[2] ? "budding_amethyst" : "amethyst_block");
                        c.set(x0 + q[0], y0 + q[2] + 1, z0 + q[1], "amethyst_cluster[facing=up]");
                    }
                    c.set(x0 + 1, y0 + 1, z0 + 1, "large_amethyst_bud[facing=up]");
                    c.set(x0 - 1, y0 + 1, z0 - 2, "medium_amethyst_bud[facing=up]");
                    c.set(x0 + 2, y0 + 1, z0 - 1, "soul_lantern[hanging=false]");
                }
                case 2 -> {   // Ruine: zerbrochene Säulen, Bogenrest, umgekipptes Fernrohr
                    int[][] col = {{-2, -2, 4}, {2, -2, 2}, {-2, 2, 1}, {2, 2, 3}};
                    for (int[] q : col) {
                        for (int y = 1; y <= q[2]; y++) c.set(x0 + q[0], y0 + y, z0 + q[1], y == q[2] ? "chiseled_quartz_block" : "quartz_pillar[axis=y]");
                    }
                    c.set(x0 - 1, y0 + 4, z0 - 2, "smooth_quartz_slab[type=bottom]");
                    c.set(x0, y0 + 1, z0, "polished_deepslate");
                    c.set(x0, y0 + 2, z0, "lightning_rod[facing=east]");
                    c.set(x0 + 1, y0 + 1, z0, "waxed_cut_copper_slab[type=bottom]");
                    c.set(x0 - 1, y0 + 1, z0 + 1, "decorated_pot");
                    c.set(x0 + 1, y0 + 1, z0 - 1, Kit.candle("white", 3));
                    c.set(x0, y0 + 1, z0 + 2, "mossy_stone_brick_slab[type=bottom]");
                }
                case 3 -> {   // Laternen: kleiner Pavillon mit hängenden Laternen
                    for (int[] q : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}})
                        for (int y = 1; y <= 3; y++) c.set(x0 + q[0], y0 + y, z0 + q[1], "pale_oak_fence");
                    for (int dx = -2; dx <= 2; dx++)
                        for (int dz = -2; dz <= 2; dz++) c.set(x0 + dx, y0 + 4, z0 + dz, Math.abs(dx) == 2 || Math.abs(dz) == 2 ? "waxed_oxidized_cut_copper_slab[type=bottom]" : VERDI_CUT);
                    Kit.hangLantern(c, x0, y0 + 3, z0, 0, false);
                    c.set(x0 + 2, y0 + 3, z0, LANTERN_H);
                    c.set(x0 - 2, y0 + 3, z0, "soul_lantern[hanging=true]");
                    c.set(x0, y0 + 1, z0 + 1, stairs("pale_oak_stairs", "south", false));
                }
                default -> {  // Teich mit Seerosen, Seegurken und Glühwürmchen
                    for (int dx = -2; dx <= 2; dx++)
                        for (int dz = -2; dz <= 2; dz++) {
                            if (dist(dx, dz) > 1.8) continue;
                            c.set(x0 + dx, y0, z0 + dz, "water");
                            c.set(x0 + dx, y0 - 1, z0 + dz, "clay");
                        }
                    c.set(x0, y0 + 1, z0, "lily_pad");
                    c.set(x0 + 1, y0, z0 - 1, "sea_pickle[pickles=3,waterlogged=true]");
                    c.set(x0 + 3, y0 + 1, z0, "firefly_bush");
                    c.set(x0 - 3, y0 + 1, z0 + 1, "firefly_bush");
                    c.set(x0, y0 + 1, z0 + 3, "tall_grass[half=lower]");
                    c.set(x0, y0 + 2, z0 + 3, "tall_grass[half=upper]");
                    Kit.bush(c, x0 - 2, y0 + 1, z0 - 3, "flowering_azalea_leaves", c.rnd);
                }
            }
            // Blumen und Kleinkram auf der ganzen Insel
            Kit.scatter(c, x0 - r - 2, z0 - r - 2, x0 + r + 2, z0 + r + 2, y0 - 1, y0, n -> n.equals("grass_block") || n.equals("moss_block") || n.equals("pale_moss_block"), 0.55,
                    Pal.of("short_grass", 6, "fern", 2, "open_eyeblossom", 2, "firefly_bush", 1, "pale_moss_carpet", 2, "wildflowers[facing=north,flower_amount=4]", 2,
                            "allium", 1, "lily_of_the_valley", 1, "azure_bluet", 1, "torchflower", 1, "bush", 1));
            // Unterseite: Kristall und Laterne an einer Kette
            int low = Integer.MIN_VALUE;
            for (int y = y0 - 30; y <= y0; y++) if (!c.isEmpty(x0, y, z0)) { low = y; break; }
            if (low != Integer.MIN_VALUE) c.set(x0, low - 1, z0, "amethyst_cluster[facing=down]");
            int lx = x0 + 1, lz = z0 + 1, ll = Integer.MIN_VALUE;
            for (int y = y0 - 30; y <= y0; y++) if (!c.isEmpty(lx, y, lz)) { ll = y; break; }
            if (ll != Integer.MIN_VALUE) {
                for (int k = 1; k <= 3; k++) c.set(lx, ll - k, lz, "waxed_copper_chain[axis=y]");
                c.set(lx, ll - 4, lz, LANTERN_H);
            }
        }
        Kit.danglers(c, -62, -62, 62, 62, -14, 30, 0.12, "vines");
    }

    // ------------------------------------------------------------------ Sternenpfad (Jump & Run)

    /**
     * Sternenpfad in sieben Abschnitten: Start an der Ostkante → Kristallinsel → Gartenfels → hoher Gartenfels →
     * Ruine → Himmelsleiter (Leitern an einer Säule) → Planetenring (Steine im Bogen um den Kristallplaneten) →
     * Sternschnuppe (Sturzflug-Sprünge hinab) → Ziel auf der großen Ruineninsel. Jeder Sprung wird beim Bau
     * so gesetzt, dass er machbar ist (≤ +1 Höhe, Abstände ≤ 3 Blöcke, Kopffreiheit); Markierungen pk_node
     * erlauben eine Nachprüfung (tools: PkCheck).
     */
    private void parkour(Canvas c) {
        int[] start = {35, -1, -14};
        // Startbalkon über die Kante, Durchgang in der Randmauer
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = dist(x, z);
                if (d > 3.2) continue;
                int wx = start[0] + x, wz = start[2] + z;
                c.set(wx, -1, wz, d > 2.4 ? "polished_deepslate" : d < 0.7 ? "waxed_chiseled_copper" : (x + z & 1) == 0 ? "calcite" : "smooth_quartz");
                c.set(wx, -2, wz, "polished_blackstone");
                for (int y = 0; y <= 2; y++) c.clear(wx, y, wz);
            }
        for (int x = start[0] - 6; x <= start[0] - 3; x++)
            for (int z = start[2] - 2; z <= start[2] + 2; z++) for (int y = 0; y <= 2; y++) c.clear(x, y, z);
        c.set(start[0], 0, start[2], "heavy_weighted_pressure_plate");
        c.mark("parkour_start", start[0], 0, start[2]);
        c.mark("text_parkour", start[0], 3, start[2]);
        for (int[] q : new int[][]{{-2, -2}, {-2, 2}}) {
            c.set(start[0] + q[0], 0, start[2] + q[1], "polished_blackstone_wall");
            c.set(start[0] + q[0], 1, start[2] + q[1], LANTERN);
        }
        int[] cur = {start[0] + 2, -1, start[2] - 1};
        c.mark("pk_node", cur[0], cur[1], cur[2]);
        int step = 0;
        // 1–4: über die Nebeninseln (x, Oberkante, z, Radius)
        int[][] isl = {{54, -6, 12, 3}, {50, 6, -20, 6}, {30, 22, -48, 4}, {-8, 28, -54, 4}};
        int[][] next = {{50, 6, -20}, {30, 22, -48}, {-8, 28, -54}, {-30, 26, -63}};
        for (int n = 0; n < isl.length; n++) {
            int[] t = isl[n];
            double dx = t[0] - cur[0], dz = t[2] - cur[2], len = dist(dx, dz);
            int[] land = pin(c, (int) Math.round(t[0] - dx / len * (t[3] - 1.2)), t[1], (int) Math.round(t[2] - dz / len * (t[3] - 1.2)));
            step = stones(c, cur, land, step, true);
            c.mark("pk_node", land[0], land[1], land[2]);
            c.mark("pk_walk", land[0], land[1], land[2]);
            // Kontrollpunkt auf dem Landeblock
            c.set(land[0], t[1] + 1, land[2], "light_weighted_pressure_plate");
            c.set(land[0], t[1], land[2], "waxed_chiseled_copper");
            c.mark("parkour_cp", land[0], t[1] + 1, land[2]);
            c.mark("text_parkour_cp", land[0], t[1] + 3, land[2]);
            // Absprung auf der Seite zum nächsten Ziel; Fußweg außen um die Inselmitte (Baumstamm) herum
            double ex = next[n][0] - t[0], ez = next[n][2] - t[2], el = dist(ex, ez);
            int[] dep = pin(c, (int) Math.round(t[0] + ex / el * (t[3] - 1.2)), t[1], (int) Math.round(t[2] + ez / el * (t[3] - 1.2)));
            double sx = (land[0] + dep[0]) / 2.0 - t[0], sz = (land[2] + dep[2]) / 2.0 - t[2], sl = dist(sx, sz);
            if (sl < 0.5) { sx = -ez / el; sz = ex / el; sl = 1; }
            int[] side = pin(c, (int) Math.round(t[0] + sx / sl * Math.max(1.5, t[3] - 2.2)), t[1], (int) Math.round(t[2] + sz / sl * Math.max(1.5, t[3] - 2.2)));
            walk(c, land, side);
            walk(c, side, dep);
            c.mark("pk_node", dep[0], dep[1], dep[2]);
            cur = dep;
        }
        // 5: Himmelsleiter – Sockel, Säule mit Leiter, Plattform oben
        int px = -33, pz = -64, base = 26, top = 40;
        islet(c, px + 3, base, pz, 2.6);
        int[] near = pin(c, px + 4, base, pz);
        step = stones(c, cur, near, step, true);
        c.mark("pk_node", near[0], near[1], near[2]);
        c.mark("pk_walk", near[0], near[1], near[2]);
        int[] foot = pin(c, px + 2, base, pz);
        walk(c, near, foot);
        c.mark("pk_node", foot[0], foot[1], foot[2]);
        for (int y = base - 3; y <= top + 2; y++)
            c.set(px, y, pz, y % 4 == 0 ? "chiseled_polished_blackstone" : y == top + 2 ? "waxed_chiseled_copper" : "polished_blackstone_bricks");
        for (int y = base + 1; y <= top + 1; y++) c.set(px + 1, y, pz, "ladder[facing=east]");
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (x == 0 && z == 0 || x == 1 && z == 0) continue;
                if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                c.set(px + x, top, pz + z, Math.abs(x) == 2 || Math.abs(z) == 2 ? "polished_deepslate" : "calcite");
                c.set(px + x, top - 1, pz + z, "polished_blackstone");
            }
        c.set(px, top + 3, pz, LANTERN);
        c.set(px - 1, top + 1, pz - 1, "waxed_copper_lantern[hanging=false]");
        int[] ladderTop = {px - 1, top, pz + 1};
        c.set(ladderTop[0], top, ladderTop[2], "waxed_chiseled_copper");
        c.set(ladderTop[0], top + 1, ladderTop[2], "light_weighted_pressure_plate");
        c.mark("parkour_cp", ladderTop[0], top + 1, ladderTop[2]);
        c.mark("text_parkour_cp", ladderTop[0], top + 3, ladderTop[2]);
        c.mark("pk_ladder", foot[0], foot[1], foot[2]);
        c.mark("pk_node", ladderTop[0], ladderTop[1], ladderTop[2]);
        // 6: Planetenring – Steine im Bogen um den Kristallplaneten (-42 | -40), sanft auf und ab
        double rcx = -42, rcz = -40, rr = 18;
        int[] exit = pin(c, px - 2, top, pz + 2);
        c.mark("pk_node", exit[0], exit[1], exit[2]);
        cur = exit;
        double a0 = Math.atan2(cur[2] - rcz, cur[0] - rcx), arc = Math.toRadians(205);
        int ringN = (int) Math.ceil(rr * arc / 2.7);
        int[] ring0 = {(int) Math.round(rcx + Math.cos(a0) * rr), top, (int) Math.round(rcz + Math.sin(a0) * rr)};
        step = stones(c, cur, ring0, step, false);
        c.set(ring0[0], top, ring0[2], "pearlescent_froglight");
        for (int yy = top + 1; yy <= top + 3; yy++) c.clear(ring0[0], yy, ring0[2]);
        c.mark("pk_node", ring0[0], top, ring0[2]);
        cur = ring0;
        for (int k = 1; k <= ringN; k++) {
            double a = a0 - arc * k / ringN;
            int x = (int) Math.round(rcx + Math.cos(a) * rr), z = (int) Math.round(rcz + Math.sin(a) * rr);
            int y = top + (int) Math.round(2.6 * Math.sin(Math.PI * k / ringN));
            if (y > cur[1] + 1) y = cur[1] + 1;
            String m = k % 5 == 0 ? "pearlescent_froglight" : k % 2 == 0 ? "smooth_quartz" : "waxed_cut_copper";
            c.set(x, y, z, m);
            for (int yy = y + 1; yy <= y + 4; yy++) c.clear(x, yy, z);
            if (k % 3 == 0) c.set(x, y - 1, z, "end_rod[facing=down]");
            c.mark("pk_node", x, y, z);
            cur = new int[]{x, y, z};
        }
        // Rastinsel am Ringende
        double ra = a0 - arc - 0.18;
        int[] rest = {(int) Math.round(rcx + Math.cos(ra) * (rr + 1.5)), cur[1], (int) Math.round(rcz + Math.sin(ra) * (rr + 1.5))};
        islet(c, rest[0], rest[1], rest[2], 2.8);
        rest = pin(c, rest[0], rest[1], rest[2]);
        step = stones(c, cur, rest, step, false);
        c.mark("pk_node", rest[0], rest[1], rest[2]);
        c.set(rest[0], rest[1], rest[2], "waxed_chiseled_copper");
        c.set(rest[0], rest[1] + 1, rest[2], "light_weighted_pressure_plate");
        c.mark("parkour_cp", rest[0], rest[1] + 1, rest[2]);
        c.mark("text_parkour_cp", rest[0], rest[1] + 3, rest[2]);
        cur = rest;
        // 7: Sternschnuppe – Sturzflug hinab zur großen Ruineninsel (-47 | 12 | 26)
        int[] fin = pin(c, -47 + 2, 12, 26 - 6);
        step = stones(c, cur, fin, step, false);
        c.mark("pk_node", fin[0], fin[1], fin[2]);
        c.set(fin[0], fin[1], fin[2], "gold_block");
        for (int y = fin[1] + 1; y <= fin[1] + 3; y++) c.clear(fin[0], y, fin[2]);
        c.set(fin[0], fin[1] + 1, fin[2], "heavy_weighted_pressure_plate");
        c.mark("parkour_end", fin[0], fin[1] + 1, fin[2]);
        c.mark("text_parkour_end", fin[0], fin[1] + 3, fin[2]);
        for (int[] q : new int[][]{{1, 1}, {-1, 1}}) { c.set(fin[0] + q[0], fin[1] + 1, fin[2] + q[1], "end_rod[facing=up]"); }
    }

    /** Fester Stand-Block (falls die Insel dort ausfranst) mit Luft darüber. */
    private int[] pin(Canvas c, int x, int y, int z) {
        if (c.isEmpty(x, y, z) || Blocks.isPassable(c.get(x, y, z))) c.set(x, y, z, "moss_block");
        for (int yy = y + 1; yy <= y + 4; yy++) {
            String b = c.get(x, yy, z);
            if (b != null && !Blocks.isAir(b)) c.clear(x, yy, z);
        }
        return new int[]{x, y, z};
    }

    /** Fußweg über eine Insel: Boden setzen, Kopfraum (3) frei, Stämme ausgenommen. */
    private void walk(Canvas c, int[] a, int[] b) {
        double d = dist(b[0] - a[0], b[2] - a[2]);
        for (double s = 0; s <= 1.0001; s += 0.5 / Math.max(1, d)) {
            int x = (int) Math.round(a[0] + (b[0] - a[0]) * s), z = (int) Math.round(a[2] + (b[2] - a[2]) * s);
            if (c.isEmpty(x, a[1], z) || Blocks.isPassable(c.get(x, a[1], z))) c.set(x, a[1], z, "moss_block");
            for (int y = a[1] + 1; y <= a[1] + 3; y++) {
                String bl = c.get(x, y, z);
                if (bl != null && !Blocks.isAir(bl)) c.clear(x, y, z);
            }
        }
    }

    /** Kleine schwebende Felsscholle als Rastplatz. */
    private void islet(Canvas c, int x, int y, int z, double r) {
        Kit.floatingIsland(c, x, y, z, r, r * 2.0, Pal.of("moss_block", 2, "calcite", 1, "pale_moss_block", 1),
                Pal.of("tuff", 2, "deepslate", 1), Pal.of("deepslate", 3, "amethyst_block", 1, "calcite", 1), seed() + x * 31 + z);
        c.set(x + 1, y + 1, z + 1, "firefly_bush");
        c.set(x - 1, y - 1 - (int) r, z, "amethyst_cluster[facing=down]");
    }

    /**
     * Trittsteine von a nach b (Oberkanten): je Sprung höchstens +1, waagrecht 1,8–3 Blöcke Mittenabstand,
     * runter darf es 2 auf einmal gehen. Steigt es steiler als die Strecke erlaubt, läuft der Pfad in Kurven
     * (Serpentine). Gibt die laufende Nummer zurück.
     */
    private int stones(Canvas c, int[] a, int[] b, int step, boolean decorate) {
        double dx = b[0] - a[0], dz = b[2] - a[2], h = dist(dx, dz);
        int dy = b[1] - a[1];
        int n = Math.max(2, (int) Math.ceil(h / 2.8));
        if (dy > 0) n = Math.max(n, dy + 1);
        if (dy < 0) n = Math.max(n, (int) Math.ceil(-dy / 2.0) + 1);
        // Serpentine: reicht die gerade Strecke nicht für n Sprünge à ≥ 1,9, seitlich ausholen
        double need = n * 2.1, amp = need > h ? Math.sqrt(Math.max(0, need * need - h * h)) / 4.0 : 0;
        String[] mat = {"calcite", "amethyst_block", VERDI_CUT, "polished_blackstone", "smooth_quartz", "waxed_cut_copper"};
        int[] prev = a.clone();
        for (int k = 1; k < n; k++) {
            double t = k / (double) n;
            double lat = Math.sin(t * Math.PI * 2) * (amp + 1.0);
            int x = (int) Math.round(a[0] + dx * t - dz / Math.max(h, 0.01) * lat), z = (int) Math.round(a[2] + dz * t + dx / Math.max(h, 0.01) * lat);
            int y = a[1] + (int) Math.round(dy * t);
            if (y > prev[1] + 1) y = prev[1] + 1;
            // nie direkt über/unter dem vorigen Stein und nie zu weit
            double d = dist(x - prev[0], z - prev[2]);
            if (d < 1.4) { x = prev[0] + (int) Math.signum(dx == 0 ? 1 : dx) * 2; d = dist(x - prev[0], z - prev[2]); }
            step++;
            c.mark("pk_node", x, y, z);
            c.set(x, y, z, step % 4 == 0 ? "pearlescent_froglight" : mat[step % mat.length]);
            for (int yy = y + 1; yy <= y + 4; yy++) c.clear(x, yy, z);
            if (decorate) {
                if (step % 3 == 0) c.set(x, y - 1, z, "amethyst_cluster[facing=down]");
                else if (step % 7 == 0) { c.set(x, y - 1, z, "waxed_copper_chain[axis=y]"); c.set(x, y - 2, z, LANTERN_H); }
            } else if (step % 2 == 0) c.set(x, y - 1, z, "end_rod[facing=down]");
            prev = new int[]{x, y, z};
        }
        return step;
    }

    // ------------------------------------------------------------------ Himmel (Ankerpunkte für die Display-Entities)

    private void sky(Canvas c) {
        c.mark("sky_giant", GIANT[0], GIANT[1], GIANT[2]);
        c.mark("sky_lava", 58, 30, 22);
        c.mark("sky_ice", -54, 44, 30);
        c.mark("sky_ocean", 38, 58, -30);
        c.mark("sky_crystal", -42, 26, -40);
        c.mark("sky_moon", 6, 80, 42);
        c.mark("sky_center", 0, 0, 0);
    }

    // ------------------------------------------------------------------ Mutations-Museum (im Inselkern)

    static final int MX = 18, MZ = 11, FLOOR = -15, CEIL = -6;
    static final int SX = 13, SZ = -16;   // Wendeltreppe (Nordost)

    private void museum(Canvas c) {
        // Halle aushöhlen + Hülle (zwei Blöcke dick, außen Fels-Optik)
        for (int x = -MX - 2; x <= MX + 2; x++)
            for (int z = -MZ - 2; z <= MZ + 2; z++)
                for (int y = FLOOR - 1; y <= CEIL + 1; y++) {
                    boolean inside = Math.abs(x) < MX && Math.abs(z) < MZ && y > FLOOR && y < CEIL;
                    if (inside) { c.clear(x, y, z); continue; }
                    boolean wall = Math.abs(x) == MX || Math.abs(z) == MZ || y == FLOOR || y == CEIL;
                    if (wall) c.set(x, y, z, Pal.of("polished_deepslate", 3, "deepslate_bricks", 2, "deepslate_tiles", 1).pick(c.rnd));
                    else if (c.isEmpty(x, y, z)) c.set(x, y, z, Pal.of("deepslate", 3, "tuff", 2, "stone", 2).pick(c.rnd));
                }
        // Boden: Fliesen mit Goldlinie, roter Läufer in der Mitte
        for (int x = -MX + 1; x < MX; x++)
            for (int z = -MZ + 1; z < MZ; z++) {
                String f = ((x + z) & 1) == 0 ? "polished_deepslate" : "deepslate_tiles";
                if (Math.abs(z) == 1 || Math.abs(x) == 11 && Math.abs(z) < 4) f = "polished_blackstone_bricks";
                if (z == 0 && Math.abs(x) >= 7) f = "red_terracotta";
                c.set(x, FLOOR, z, f);
            }
        // Wände: Calcit-Paneele, Quarzpfeiler, Decke mit Lichtraster
        for (int x = -MX + 1; x < MX; x++)
            for (int y = FLOOR + 1; y < CEIL; y++) {
                boolean pillar = Math.floorMod(x, 6) == 0;
                for (int z : new int[]{-MZ, MZ}) c.set(x, y, z, pillar ? "quartz_pillar[axis=y]" : (y == FLOOR + 1 || y == CEIL - 1) ? "polished_deepslate" : "calcite");
            }
        for (int z = -MZ + 1; z < MZ; z++)
            for (int y = FLOOR + 1; y < CEIL; y++) {
                boolean pillar = Math.floorMod(z, 6) == 0;
                for (int x : new int[]{-MX, MX}) c.set(x, y, z, pillar ? "quartz_pillar[axis=y]" : (y == FLOOR + 1 || y == CEIL - 1) ? "polished_deepslate" : "calcite");
            }
        for (int x = -MX + 1; x < MX; x++)
            for (int z = -MZ + 1; z < MZ; z++)
                c.set(x, CEIL, z, Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 ? "sea_lantern" : "smooth_quartz");
        // Mitte: erhöhte Schaubühne für Secret (Glasvitrinen) und Verflucht (Käfige)
        for (int x = -6; x <= 6; x++)
            for (int z = -3; z <= 3; z++) c.set(x, FLOOR + 1, z, Math.abs(x) == 6 || Math.abs(z) == 3 ? "polished_blackstone_brick_slab[type=bottom]" : "chiseled_polished_blackstone");
        for (int x = -3; x <= 3; x += 2) {
            c.set(x, FLOOR + 2, -2, "quartz_bricks");
            for (int[] d : Kit.DIR) c.set(x + d[0], FLOOR + 3, -2 + d[1], "glass_pane");
            c.set(x, FLOOR + 4, -2, "glass");
            c.mark("museum_secret", x, FLOOR + 3, -2);
        }
        for (int x = -5; x <= 5; x += 2) {
            c.set(x, FLOOR + 2, 2, "polished_blackstone");
            for (int[] d : Kit.DIR) c.set(x + d[0], FLOOR + 3, 2 + d[1], "iron_bars");
            c.set(x, FLOOR + 4, 2, "polished_blackstone_slab[type=bottom]");
            c.mark("museum_cursed", x, FLOOR + 3, 2);
        }
        // Göttlich und Glitch auf den Läufern links und rechts der Bühne, Evolution in der Bühnenmitte
        for (int i = 0; i < 4; i++) {
            int xd = -9 - 2 * i, xg = 9 + 2 * i, xe = -3 + 2 * i;
            c.set(xd, FLOOR + 1, 0, "gold_block");
            c.set(xd, FLOOR + 2, 0, "quartz_pillar[axis=y]");
            c.mark("museum_divine", xd, FLOOR + 3, 0);
            c.set(xg, FLOOR + 1, 0, i % 2 == 0 ? "magenta_glazed_terracotta" : "cyan_glazed_terracotta");
            c.set(xg, FLOOR + 2, 0, i % 2 == 0 ? "cyan_stained_glass" : "magenta_stained_glass");
            c.mark("museum_glitch", xg, FLOOR + 3, 0);
            c.set(xe, FLOOR + 2, 0, "moss_block");
            c.mark("museum_evolution", xe, FLOOR + 3, 0);
        }
        c.mark("text_museum_divine", -12, FLOOR + 6, 0);
        c.mark("text_museum_glitch", 12, FLOOR + 6, 0);
        c.mark("text_museum_evolution", 0, FLOOR + 5, 0);
        c.mark("text_museum_secret", 0, FLOOR + 6, -2);
        c.mark("text_museum_cursed", 0, FLOOR + 6, 2);
        // Ausstellungsreihen (Sockel), von innen nach außen: z = ±2 (außerhalb der Bühne), ±5, ±8
        int[][] rows = {{2, 8}, {-2, 8}, {5, -14}, {-5, -14}, {7, -14}, {-7, -14}, {9, -14}, {-9, -14}};
        for (int[] r : rows) {
            int z = r[0];
            for (int x = -16; x <= 16; x += 2) {
                if (z < -8 && x >= 10) continue;   // Durchgang zur Tür
                if (Math.abs(x) < Math.abs(r[1]) && r[1] > 0) continue;
                c.set(x, FLOOR + 1, z, "smooth_quartz_slab[type=bottom]");
                c.mark("museum_slot", x, FLOOR + 2, z);
            }
        }
        // Wandregale: Stirnseiten (x = ±MX) und Längsseiten (z = ±MZ), je zwei Ebenen
        for (int level : new int[]{FLOOR + 3, FLOOR + 5, FLOOR + 7})
            for (int sx : new int[]{-1, 1}) {
                for (int z = -9; z <= 9; z += 2) {
                    c.set(sx * (MX - 1), level - 1, z, "dark_oak_slab[type=top]");
                    c.mark("museum_slot", sx * (MX - 1), level, z);
                }
            }
        for (int level : new int[]{FLOOR + 3, FLOOR + 5, FLOOR + 7})
            for (int sz : new int[]{-1, 1})
                for (int x = -15; x <= 15; x += 2) {
                    if (sz < 0 && x >= 11 && level < FLOOR + 7) continue;   // Tür zur Wendeltreppe
                    c.set(x, level - 1, sz * (MZ - 1), "dark_oak_slab[type=top]");
                    c.mark("museum_slot", x, level, sz * (MZ - 1));
                }
        // Laternen an Ketten, Banner in Seltenheitsfarben
        for (int x = -12; x <= 12; x += 6)
            for (int z : new int[]{-6, 6}) Kit.hangLantern(c, x, CEIL - 1, z, 1, false);
        String[] banners = {"white", "lime", "blue", "purple", "orange", "red", "green", "light_blue", "yellow", "magenta", "cyan"};
        for (int i = 0; i < banners.length; i++) {
            int x = -15 + i * 3;
            c.set(x, CEIL - 1, MZ - 1, banners[i] + "_wall_banner[facing=north]");
        }
        c.mark("text_museum_hall", 0, FLOOR + 8, 7);
        // Tür in der Nordwand zur Wendeltreppe
        for (int x = 11; x <= 14; x++)
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) c.clear(x, y, -MZ);
        for (int x = 11; x <= 14; x++) c.set(x, FLOOR + 4, -MZ, "chiseled_deepslate");
        // Gang von der Tür zur Wendeltreppe (mit Laternen)
        for (int x = 10; x <= 15; x++)
            for (int z = -MZ - 3; z <= -MZ; z++)
                for (int y = FLOOR; y <= FLOOR + 4; y++) {
                    boolean shell = x == 10 || x == 15 || y == FLOOR || y == FLOOR + 4;
                    if (z == -MZ && !shell) continue;
                    c.set(x, y, z, shell ? (y == FLOOR ? "polished_deepslate" : "deepslate_bricks") : "air");
                }
        c.set(13, FLOOR + 4, -MZ - 2, "deepslate_bricks");
        c.set(13, FLOOR + 3, -MZ - 2, "lantern[hanging=true]");
        spiral(c);
        archive(c);
    }

    /** Wendeltreppe aus halben Stufen um eine Mittelsäule, von der Oberfläche bis zum Gang. */
    private void spiral(Canvas c) {
        // Schacht aushöhlen
        for (int x = SX - 3; x <= SX + 3; x++)
            for (int z = SZ - 3; z <= SZ + 3; z++) {
                double d = Math.sqrt((x - SX) * (x - SX) + (z - SZ) * (z - SZ));
                for (int y = FLOOR; y <= 3; y++) {
                    if (d <= 2.6) { if (y >= FLOOR + 1) c.clear(x, y, z); }
                    else if (d <= 3.6 && y < -1) c.set(x, y, z, Pal.of("deepslate_bricks", 3, "polished_deepslate", 1).pick(c.rnd));
                }
            }
        for (int y = FLOOR; y <= -1; y++) c.set(SX, y, SZ, y % 4 == 0 ? "sea_lantern" : "quartz_pillar[axis=y]");
        // Ring der Stufenpositionen (8 Plätze um die Säule)
        int[][] ring = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
        int[][] outer = {{2, 0}, {2, 1}, {1, 2}, {0, 2}, {-1, 2}, {-2, 1}, {-2, 0}, {-2, -1}, {-1, -2}, {0, -2}, {1, -2}, {2, -1}};
        // Oberkante -1 (Boden oben) bis FLOOR (Gangboden): je Schritt eine halbe Stufe tiefer, zwei Felder breit
        int steps = (-1 - FLOOR) * 2;
        for (int k = 0; k <= steps; k++) {
            double h = -1 - k * 0.5;
            int y = (int) Math.floor(h);
            boolean slab = h - y > 0.25;
            int[] a = ring[k % 8], b = outer[(k * 12 / 8) % 12];
            for (int[] p : new int[][]{a, b}) {
                int x = SX + p[0], z = SZ + p[1];
                c.set(x, y, z, "polished_deepslate");
                if (slab) c.set(x, y + 1, z, "polished_deepslate_slab[type=bottom]");
                for (int yy = y + (slab ? 2 : 1); yy <= y + 3; yy++) if (!(x == SX && z == SZ)) c.clear(x, yy, z);
            }
        }
        // Treppenfuß öffnet zum Gang (Süden, Richtung Halle)
        for (int x = SX - 2; x <= SX + 2; x++)
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) c.clear(x, y, SZ + 3);
        for (int x = SX - 2; x <= SX + 2; x++) c.set(x, FLOOR, SZ + 3, "polished_deepslate");
        // Fackeln im Schacht
        for (int y = -4; y >= FLOOR + 2; y -= 4) c.set(SX + 3, y, SZ, "soul_lantern[hanging=false]");
    }

    /** Sternenarchiv: kleine Rotunde mit Kupferkuppel über der Wendeltreppe ins Museum. */
    private void archive(Canvas c) {
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = dist(x, z);
                if (d > 4.9 || d <= 2.6) continue;
                c.set(SX + x, -1, SZ + z, d > 4.2 ? "polished_deepslate" : ((x + z) & 1) == 0 ? "smooth_quartz" : "calcite");
                for (int y = 0; y <= 3; y++) c.clear(SX + x, y, SZ + z);
            }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(SX + Math.cos(a) * 3.7), z = (int) Math.round(SZ + Math.sin(a) * 3.7);
            c.set(x, 0, z, "quartz_bricks");
            for (int y = 1; y <= 3; y++) c.set(x, y, z, "quartz_pillar[axis=y]");
            c.set(x, 4, z, "chiseled_quartz_block");
        }
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                double d = dist(x, z);
                if (d <= 4.6 && d > 2.8) c.set(SX + x, 4, SZ + z, d > 4.0 ? stairs("quartz_stairs", dirOf(-x, -z), true) : "smooth_quartz");
                for (int y = 5; y <= 9; y++) {
                    double s = Math.sqrt(x * x + (y - 4.5) * (y - 4.5) + z * z);
                    if (s <= 4.3 && s > 3.3) c.set(SX + x, y, SZ + z, Math.abs(Math.sin(Math.atan2(z, x) * 4)) < 0.2 ? "waxed_weathered_cut_copper" : VERDI);
                }
            }
        c.set(SX, 9, SZ, "waxed_copper_block");
        c.set(SX, 10, SZ, "lightning_rod[facing=up]");
        Kit.hangLantern(c, SX, 7, SZ, 2, true);
        c.mark("text_museum", SX, 12, SZ);
    }
}
