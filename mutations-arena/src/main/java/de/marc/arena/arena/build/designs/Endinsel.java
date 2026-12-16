package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import java.util.HashSet;
import java.util.Set;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Das Ende: Endstein-Insel mit Ausgangsportal-Podest, Chorus-Hainen, Obsidiansäulen und Endstadt-Türmen.
 * Über der Arena schwebt ein aus Blöcken gebauter Enderdrache mit ausgebreiteten Flügeln.
 */
public final class Endinsel extends ArenaDesign {

    @Override public String id() { return "endinsel"; }
    @Override public String displayName() { return "Das Ende"; }
    @Override public String description() { return "Die Insel des Enderdrachen – er kreist über euch, die Schwerkraft spielt verrückt."; }
    @Override public String icon() { return "DRAGON_EGG"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 18000; }
    @Override public String biome() { return "the_end"; }
    @Override public int[] skyColors() { return new int[]{0x07040D, 0x2B1A40}; }
    @Override public int minY() { return -3; }
    @Override public int maxY() { return 12; }

    private static final Pal END = Pal.of("end_stone", 12, "end_stone_bricks", 1);
    private static final Pal PURPUR = Pal.of("purpur_block", 5, "purpur_pillar[axis=y]", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 50, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1 + (Noise.n2(x, z, 6, seed + 1) > 0.8 && d > 9 && d < 33 ? 1 : 0);
            double n = Noise.f2(Math.cos(a) * 30 + 4, Math.sin(a) * 30 + 4, 7, seed);
            double rise = Math.min(1, (d - 36) / 4.0);
            double fall = Math.max(0, Math.min(1, (49.5 - d) / 5.0));
            return (int) Math.round(-1 + rise * Math.pow(fall, 0.6) * (2 + n * 9));
        }, 3, (x, y, z, depth, top) -> depth == 0 ? END.pick(c.rnd) : "end_stone");
        paths(c);
        center(c);
        c.rot4(() -> midRing(c));
        c.rot4(() -> tower(c));
        spikes(c, seed);
        islets(c, seed);
        dragon(c);
        Kit.underside(c, 50, -4, 44, Pal.of("end_stone", 10, "obsidian", 1), seed + 6);
        Kit.scatter(c, -36, -36, 36, 36, -2, 1, n -> n.equals("end_stone"), 0.015, Pal.of("end_rod[facing=up]", 1));
    }

    // ------------------------------------------------------------------ Boden

    private void paths(Canvas c) {
        for (int x = -36; x <= 36; x++)
            for (int z = -36; z <= 36; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 34 || d < 6) continue;
                boolean axis = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                boolean ring = Math.abs(d - 17) < 0.9;
                if (axis || ring) c.set(x, -1, z, Noise.rand(x, 0, z, 4) < 0.2 ? "end_stone" : "end_stone_bricks");
            }
    }

    /** Podest nach Art des Ausgangsportals: Grundgesteinsring eine Stufe höher, Obsidian-Mitte. */
    private void center(Canvas c) {
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 6.2) continue;
                if (d > 5.2) c.set(x, 0, z, "end_stone_brick_slab[type=bottom]");
                else if (d > 3.5) c.set(x, 0, z, "bedrock");
                else c.set(x, 0, z, d < 1.2 ? "crying_obsidian" : "obsidian");
            }
        c.rot4(() -> {
            c.set(4, 1, 0, "bedrock");
            c.set(4, 2, 0, "end_rod[facing=up]");
            c.set(4, 1, 3, "purple_candle[candles=3,lit=true]");
        });
    }

    /** Mittlerer Ring: Chorus-Haine, kleine Obsidiansäulen und Mauerreste als Deckung. */
    private void midRing(Canvas c) {
        chorus(c, 11, 8, 5);
        chorus(c, 21, -9, 6);
        chorus(c, 7, 22, 4);
        // kleine Obsidiansäule (2x2) mit Gitter-Käfig
        for (int y = 0; y <= 3; y++)
            for (int[] p : new int[][]{{12, 12}, {13, 12}, {12, 13}, {13, 13}}) c.set(p[0], y, p[1], y == 3 ? "crying_obsidian" : "obsidian");
        c.set(12, 4, 12, "iron_bars");
        c.set(13, 4, 13, "iron_bars");
        // Endsteinziegel-Mauerreste
        for (int z = -6; z <= -3; z++) {
            int h = z == -5 ? 2 : 1;
            for (int y = 0; y < h; y++) c.set(25, y, z, "end_stone_bricks");
        }
        c.set(25, 0, -2, "end_stone_brick_stairs[facing=north,half=bottom]");
        c.set(26, 0, -6, "end_stone_brick_wall");
    }

    /** Chorus-Pflanze mit Ästen; Verbindungen werden aus den Nachbarn berechnet. */
    private void chorus(Canvas c, int x, int z, int h) {
        Set<Long> pts = new HashSet<>();
        Set<Long> flowers = new HashSet<>();
        for (int y = 0; y < h; y++) pts.add(Canvas.key(x, y, z));
        int by = h / 2;
        int[][] br = {{1, 0}, {-1, 0}, {0, 1}};
        for (int i = 0; i < br.length; i++) {
            int bx = x + br[i][0], bz = z + br[i][1];
            int top = by + 1 + i % 2;
            for (int y = by; y <= top; y++) pts.add(Canvas.key(bx, y, bz));
            flowers.add(Canvas.key(bx, top + 1, bz));
        }
        flowers.add(Canvas.key(x, h, z));
        for (long k : pts) {
            int px = Canvas.kx(k), py = Canvas.ky(k), pz = Canvas.kz(k);
            boolean up = pts.contains(Canvas.key(px, py + 1, pz)) || flowers.contains(Canvas.key(px, py + 1, pz));
            boolean down = pts.contains(Canvas.key(px, py - 1, pz)) || py == 0;
            String s = "chorus_plant[down=" + down + ",up=" + up
                    + ",north=" + pts.contains(Canvas.key(px, py, pz - 1)) + ",south=" + pts.contains(Canvas.key(px, py, pz + 1))
                    + ",east=" + pts.contains(Canvas.key(px + 1, py, pz)) + ",west=" + pts.contains(Canvas.key(px - 1, py, pz)) + "]";
            c.set(px, py, pz, s);
        }
        for (long k : flowers) c.set(Canvas.kx(k), Canvas.ky(k), Canvas.kz(k), "chorus_flower[age=5]");
    }

    /** Endstadt-Turm auf der Diagonale mit erhöhter Purpur-Terrasse. */
    private void tower(Canvas c) {
        int cx = 22, cz = 22;
        // Terrasse eine Stufe höher
        for (int x = cx - 5; x <= cx + 5; x++)
            for (int z = cz - 5; z <= cz + 5; z++) {
                int m = Math.max(Math.abs(x - cx), Math.abs(z - cz));
                if (x * x + z * z > 34.5 * 34.5) continue;
                c.set(x, 0, z, m == 5 ? "purpur_slab[type=bottom]" : "end_stone_bricks");
            }
        int top = 9;
        for (int x = cx - 2; x <= cx + 2; x++)
            for (int z = cz - 2; z <= cz + 2; z++) {
                boolean edge = Math.abs(x - cx) == 2 || Math.abs(z - cz) == 2;
                boolean corner = Math.abs(x - cx) == 2 && Math.abs(z - cz) == 2;
                for (int y = 1; y <= top; y++) {
                    if (!edge) { c.clear(x, y, z); continue; }
                    String s = corner ? "purpur_pillar[axis=y]" : (y % 4 == 3 && !corner) ? "magenta_stained_glass" : PURPUR.pick(c.rnd);
                    c.set(x, y, z, s);
                }
            }
        // Dach: Purpurtreppen nach innen, Endstäbe an den Ecken
        for (int k = 0; k < 3; k++)
            for (int t = -3 + k; t <= 3 - k; t++) {
                c.set(cx + 3 - k, top + 1 + k, cz + t, stairs("purpur_stairs", "west", false));
                c.set(cx - 3 + k, top + 1 + k, cz + t, stairs("purpur_stairs", "east", false));
                c.set(cx + t, top + 1 + k, cz + 3 - k, stairs("purpur_stairs", "north", false));
                c.set(cx + t, top + 1 + k, cz - 3 + k, stairs("purpur_stairs", "south", false));
            }
        c.set(cx, top + 4, cz, "purpur_block");
        c.set(cx, top + 5, cz, "end_rod[facing=up]");
        for (int[] d : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) c.set(cx + d[0], top + 1, cz + d[1], "end_rod[facing=up]");
        // Eingang zur Mitte, Banner-Wimpel, Truhe und Drachenkopf
        c.clear(cx - 2, 1, cz);
        c.clear(cx - 2, 2, cz);
        c.set(cx - 2, 3, cz, stairs("purpur_stairs", "west", true));
        c.set(cx, 1, cz, "ender_chest[facing=west]");
        c.set(cx - 3, 4, cz - 2, "magenta_wall_banner[facing=west]");
        c.set(cx - 3, 4, cz + 2, "magenta_wall_banner[facing=west]");
        c.set(cx + 1, 1, cz + 1, "shulker_box");
        c.set(cx - 4, 1, cz - 4, "end_rod[facing=up]");
        c.set(cx - 4, 1, cz + 4, "dragon_head[rotation=4]");
    }

    // ------------------------------------------------------------------ Kulisse

    /** Obsidiansäulen (End-Spitzen) im Kreis, einige mit Gitterkäfig, oben ein leuchtender Kristall. */
    private void spikes(Canvas c, long seed) {
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10 + 0.31;
            int x = (int) Math.round(Math.cos(a) * 43), z = (int) Math.round(Math.sin(a) * 43);
            int t = c.top(x, z, -5, 30);
            if (t == Integer.MIN_VALUE) t = -1;
            double r = 2.2 + (i % 3) * 0.6;
            int h = 18 + (i * 7) % 20;
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    if (dx * dx + dz * dz > r * r + 0.5) continue;
                    for (int y = t - 4; y <= t + h; y++) c.set(x + dx, y, z + dz, Noise.rand(x + dx, y, z + dz, 3) < 0.06 ? "crying_obsidian" : "obsidian");
                }
            c.set(x, t + h + 1, z, "bedrock");
            c.set(x, t + h + 2, z, "beacon");
            c.set(x, t + h + 3, z, "fire");
            if (i % 3 == 0)
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++)
                        for (int y = 1; y <= 4; y++) {
                            boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                            if (edge && (y < 4 || true)) c.setIfEmpty(x + dx, t + h + y, z + dz, y == 4 ? "iron_bars" : edge ? "iron_bars" : "air");
                        }
        }
    }

    /** Kleine schwebende Endstein-Inseln rundum. */
    private void islets(Canvas c, long seed) {
        int[][] isl = {{40, 10, 22, 4}, {-30, 16, 36, 3}, {-46, 4, -14, 4}, {18, 20, -44, 3}, {-20, -8, -42, 3}, {46, -6, -18, 3}};
        for (int[] p : isl) {
            Kit.floatingIsland(c, p[0], p[1], p[2], p[3], p[3] * 2.4, Pal.of("end_stone"), Pal.of("end_stone"), Pal.of("end_stone", 6, "obsidian", 1), seed + p[0]);
            c.set(p[0], p[1] + 1, p[2], "chorus_flower[age=5]");
            c.set(p[0] + 1, p[1] + 1, p[2] - 1, "end_rod[facing=up]");
        }
    }

    // ------------------------------------------------------------------ Der Drache

    private static final String SKIN = "black_concrete", SKIN2 = "black_wool", SCALE = "blackstone", MEMBRANE = "gray_wool",
            BONE = "polished_blackstone", SPIKE = "gray_concrete", EYE = "magenta_stained_glass";

    /** Enderdrache aus Blöcken, schwebt über der Arena (Kopf in +x-Richtung, Flügel ausgebreitet). */
    private void dragon(Canvas c) {
        int Y = 25;
        // Rumpf
        c.ellipsoid(0, Y, 0, 7, 2.6, 3.2, Pal.of(SKIN, 6, SKIN2, 3, SCALE, 1));
        c.ellipsoid(-6, Y - 0.5 > 0 ? Y : Y, 0, 3, 2, 2.4, Pal.of(SKIN, 6, SKIN2, 3));
        // Hals (steigt zum Kopf an)
        for (double t = 0; t <= 1; t += 0.05) {
            double x = 6 + t * 7, y = Y + 0.6 + t * 2.4;
            double r = 1.9 - t * 0.5;
            blob(c, x, y, 0, r, Pal.of(SKIN, 3, SKIN2, 1));
        }
        head(c, 14, Y + 3);
        // Schwanz in einer Schlangenlinie
        for (double t = 0; t <= 1; t += 0.02) {
            double x = -8 - t * 20, z = Math.sin(t * Math.PI * 1.6) * 4, y = Y - t * 2.5;
            blob(c, x, y, z, 1.6 * (1 - t) + 0.5, Pal.of(SKIN, 3, SKIN2, 1));
            if (((int) Math.round(t * 50)) % 3 == 0) c.set((int) Math.round(x), (int) Math.round(y + 1.6 * (1 - t) + 1), (int) Math.round(z), SPIKE);
        }
        // Rückenstacheln
        for (int x = -7; x <= 12; x += 2) {
            double y = x > 6 ? Y + 0.6 + (x - 6) / 7.0 * 2.4 + 2 : Y + 3;
            c.set(x, (int) Math.round(y), 0, SPIKE);
            c.set(x, (int) Math.round(y) + 1, 0, "gray_concrete_powder".replace("_powder", ""));
        }
        // Beine mit Krallen
        for (int[] l : new int[][]{{4, -2}, {4, 2}, {-4, -2}, {-4, 2}}) {
            for (int y = Y - 4; y <= Y - 2; y++) c.set(l[0], y, l[1], SKIN);
            c.set(l[0] + 1, Y - 5, l[1], SCALE);
            c.set(l[0], Y - 5, l[1], SCALE);
        }
        wing(c, Y, 1);
        wing(c, Y, -1);
    }

    private void blob(Canvas c, double cx, double cy, double cz, double r, Pal p) {
        int ir = (int) Math.ceil(r);
        for (int dx = -ir; dx <= ir; dx++)
            for (int dy = -ir; dy <= ir; dy++)
                for (int dz = -ir; dz <= ir; dz++) {
                    int x = (int) Math.round(cx) + dx, y = (int) Math.round(cy) + dy, z = (int) Math.round(cz) + dz;
                    double ddx = x - cx, ddy = y - cy, ddz = z - cz;
                    if (ddx * ddx + ddy * ddy + ddz * ddz <= r * r + 0.3) c.set(x, y, z, p);
                }
    }

    private void head(Canvas c, int hx, int hy) {
        // Schädel
        c.fill(hx, hy - 1, -2, hx + 4, hy + 2, 2, Pal.of(SKIN, 5, SKIN2, 2));
        // Schnauze mit Nüstern
        c.fill(hx + 5, hy - 1, -1, hx + 8, hy + 0, 1, Pal.of(SKIN));
        c.set(hx + 8, hy + 1, -1, SCALE);
        c.set(hx + 8, hy + 1, 1, SCALE);
        // Unterkiefer leicht geöffnet
        c.fill(hx + 2, hy - 3, -1, hx + 8, hy - 3, 1, Pal.of(SKIN2));
        c.fill(hx + 6, hy - 2, -1, hx + 8, hy - 2, 1, Pal.of("air"));
        c.set(hx + 7, hy - 2, -1, "white_concrete");
        c.set(hx + 7, hy - 2, 1, "white_concrete");
        // leuchtende Augen
        c.set(hx + 3, hy + 1, -3, EYE);
        c.set(hx + 3, hy + 1, 3, EYE);
        c.set(hx + 4, hy + 1, -3, "purple_concrete");
        c.set(hx + 4, hy + 1, 3, "purple_concrete");
        c.set(hx + 3, hy + 1, -2, "crying_obsidian");
        c.set(hx + 3, hy + 1, 2, "crying_obsidian");
        // Hörner
        for (int z : new int[]{-1, 1}) {
            c.set(hx + 1, hy + 3, z, SPIKE);
            c.set(hx, hy + 4, z, SPIKE);
            c.set(hx - 1, hy + 4, z, "light_gray_concrete");
        }
        // Stacheln auf der Schnauze
        c.set(hx + 6, hy + 1, 0, SPIKE);
    }

    /** Flügel zur Seite side (+1 = +z, -1 = -z): Knochen (Vorderkante + Finger), Membran dazwischen. */
    private void wing(Canvas c, int Y, int side) {
        // Punkte in (x, |z|): Schulter, Ellbogen, Spitze, Hinterkante
        double[][] edge = {{3, 3}, {2, 11}, {-1, 20}};
        double[][] trail = {{-1, 20}, {-9, 17}, {-8, 11}, {-10, 7}, {-5, 3}};
        // Membran: Polygon füllen
        double[][] poly = {{3, 3}, {2, 11}, {-1, 20}, {-9, 17}, {-8, 11}, {-10, 7}, {-5, 3}};
        for (int x = -11; x <= 4; x++)
            for (int a = 3; a <= 21; a++) {
                if (!inside(poly, x + 0.5, a + 0.5)) continue;
                int y = Y + 1 + (int) Math.round((a - 3) * 0.25 - Math.max(0, -x - 4) * 0.15);
                c.set(x, y, a * side, MEMBRANE);
            }
        // Knochen: Vorderkante
        line(c, edge[0], edge[1], Y, side);
        line(c, edge[1], edge[2], Y, side);
        // Finger vom Ellbogen zur Hinterkante
        for (int i = 1; i < trail.length - 1; i++) line(c, edge[1], trail[i], Y, side);
        // Klaue an der Flügelspitze
        int ty = Y + 1 + (int) Math.round((20 - 3) * 0.25);
        c.set(-1, ty + 1, 20 * side, SPIKE);
        c.set(0, ty + 1, 21 * side, SPIKE);
    }

    private void line(Canvas c, double[] p, double[] q, int Y, int side) {
        int n = (int) Math.ceil(Math.max(Math.abs(p[0] - q[0]), Math.abs(p[1] - q[1]))) * 2;
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double x = p[0] + (q[0] - p[0]) * t, a = p[1] + (q[1] - p[1]) * t;
            int y = Y + 1 + (int) Math.round((a - 3) * 0.25 - Math.max(0, -x - 4) * 0.15);
            c.set((int) Math.floor(x), y, (int) Math.floor(a) * side, BONE);
            c.set((int) Math.floor(x), y + 1, (int) Math.floor(a) * side, BONE);
        }
    }

    private static boolean inside(double[][] poly, double x, double y) {
        boolean in = false;
        for (int i = 0, j = poly.length - 1; i < poly.length; j = i++) {
            if ((poly[i][1] > y) != (poly[j][1] > y)
                    && x < (poly[j][0] - poly[i][0]) * (y - poly[i][1]) / (poly[j][1] - poly[i][1]) + poly[i][0]) in = !in;
        }
        return in;
    }
}
