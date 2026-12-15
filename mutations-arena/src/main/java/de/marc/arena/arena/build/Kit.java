package de.marc.arena.arena.build;

import java.util.Random;

/** Wiederverwendbare Bauteile: Treppen-Strings, Säulen, Bäume, Felsen, Inseln, Berge, Laternen … */
public final class Kit {
    private Kit() {}

    public static final String[] FACES = {"north", "east", "south", "west"};
    /** Richtungsvektoren passend zu FACES. */
    public static final int[][] DIR = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    public static String opposite(String f) {
        return switch (f) { case "north" -> "south"; case "south" -> "north"; case "east" -> "west"; default -> "east"; };
    }

    // ------------------------------------------------------------------ Zustands-Strings

    public static String stairs(String block, String facing, boolean top) {
        return block + "[facing=" + facing + ",half=" + (top ? "top" : "bottom") + "]";
    }

    public static String slab(String block, boolean top) { return block + "[type=" + (top ? "top" : "bottom") + "]"; }

    public static String axis(String block, char axis) { return block + "[axis=" + axis + "]"; }

    public static String facing(String block, String f) { return block + "[facing=" + f + "]"; }

    public static String leaves(String block) { return block + "[persistent=true]"; }

    public static String hangingLantern(boolean soul) { return (soul ? "soul_lantern" : "lantern") + "[hanging=true]"; }

    public static String candle(String color, int count) {
        return (color == null ? "candle" : color + "_candle") + "[candles=" + count + ",lit=true]";
    }

    // ------------------------------------------------------------------ Säulen und Bögen

    /**
     * Klassische Säule (Basis, runder Schaft aus 5er-Kreuz oder 1er-Schaft, Kapitell).
     * @param thick true = Schaft im Plus-Querschnitt (3 breit), sonst 1 breit
     */
    public static void column(Canvas c, int x, int y, int z, int height, boolean thick,
                              String shaft, String shaftEdge, String base, String baseStairs, String capital,
                              String capStairs) {
        // Basis: 3x3 Block + Treppen rundum
        c.fill(x - 1, y, z - 1, x + 1, y, z + 1, base);
        for (int i = 0; i < 4; i++) {
            int dx = DIR[i][0], dz = DIR[i][1];
            String face = opposite(FACES[i]);
            for (int t = -1; t <= 1; t++) {
                int px = x + dx * 2 + (dz != 0 ? t : 0), pz = z + dz * 2 + (dx != 0 ? t : 0);
                c.setIfEmpty(px, y, pz, stairs(baseStairs, face, false));
            }
        }
        int top = y + height;
        for (int yy = y + 1; yy < top; yy++) {
            c.set(x, yy, z, shaft);
            if (thick) for (int[] d : DIR) c.set(x + d[0], yy, z + d[1], shaftEdge);
        }
        // Kapitell
        c.fill(x - 1, top, z - 1, x + 1, top, z + 1, capital);
        for (int i = 0; i < 4; i++) {
            int dx = DIR[i][0], dz = DIR[i][1];
            String face = opposite(FACES[i]);
            for (int t = -1; t <= 1; t++) {
                int px = x + dx * 2 + (dz != 0 ? t : 0), pz = z + dz * 2 + (dx != 0 ? t : 0);
                c.setIfEmpty(px, top, pz, stairs(capStairs, face, true));
            }
        }
        if (thick) for (int[] d : DIR) c.set(x + d[0], top - 1, z + d[1], capital);
    }

    /** Halbkreisbogen in der x-Ebene (dir = 'x') oder z-Ebene zwischen zwei Pfeilern. */
    public static void arch(Canvas c, int x, int y, int z, int halfWidth, int pillarH, char dir, int depth, Pal p, String stairsBlock) {
        for (int d = 0; d < depth; d++) {
            for (int s = -halfWidth; s <= halfWidth; s++) {
                double h = Math.sqrt(Math.max(0, halfWidth * halfWidth - s * s));
                int yy = y + pillarH + (int) Math.round(h);
                int top = y + pillarH + halfWidth + 1;
                for (int k = yy; k <= top; k++) {
                    int px = dir == 'x' ? x + s : x + d, pz = dir == 'x' ? z + d : z + s;
                    c.set(px, k, pz, p);
                }
            }
            for (int s : new int[]{-halfWidth - 1, halfWidth + 1})
                for (int k = y; k <= y + pillarH + halfWidth + 1; k++) {
                    int px = dir == 'x' ? x + s : x + d, pz = dir == 'x' ? z + d : z + s;
                    c.set(px, k, pz, p);
                }
        }
    }

    // ------------------------------------------------------------------ Licht

    /** Laternenpfahl: Zaun/Mauer-Pfosten, oben Laterne oder ein Arm mit hängender Laterne. */
    public static void lampPost(Canvas c, int x, int y, int z, int h, String post, boolean soul) {
        for (int i = 0; i < h; i++) c.set(x, y + i, z, post);
        c.set(x, y + h, z, (soul ? "soul_lantern" : "lantern") + "[hanging=false]");
    }

    /** Hängende Laterne an einer Kette der Länge len unter (x,y,z). */
    public static void hangLantern(Canvas c, int x, int y, int z, int len, boolean soul) {
        for (int i = 0; i < len; i++) c.set(x, y - i, z, "iron_chain[axis=y]");
        c.set(x, y - len, z, hangingLantern(soul));
    }

    // ------------------------------------------------------------------ Vegetation

    public static void oak(Canvas c, int x, int y, int z, int h, String log, String leaf, Random r) {
        for (int i = 0; i < h; i++) c.set(x, y + i, z, axis(log, 'y'));
        int ly = y + h - 2;
        for (int dy = -1; dy <= 2; dy++) {
            double rad = dy <= 0 ? 2.6 : dy == 1 ? 1.8 : 1.1;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    if (dx * dx + dz * dz > rad * rad + 0.5) continue;
                    if (Math.abs(dx) == ir && Math.abs(dz) == ir && r.nextInt(3) > 0) continue;
                    c.setIfEmpty(x + dx, ly + dy, z + dz, leaves(leaf));
                }
        }
        c.set(x, y + h, z, leaves(leaf));
    }

    /** Große, breite Krone mit Ästen (Eiche/Dunkeleiche/Kirsche). */
    public static void bigTree(Canvas c, int x, int y, int z, int h, String log, String wood, String leaf, Random r, double crown) {
        for (int i = 0; i < h; i++) c.set(x, y + i, z, axis(log, 'y'));
        if (crown > 3) for (int[] d : DIR) { c.set(x + d[0], y, z + d[1], wood); }
        int branches = 3 + r.nextInt(3);
        for (int b = 0; b < branches; b++) {
            double a = r.nextDouble() * Math.PI * 2;
            int len = 2 + r.nextInt(3);
            int by = y + h - 3 + r.nextInt(2);
            int ex = x, ez = z, ey = by;
            for (int i = 1; i <= len; i++) {
                ex = x + (int) Math.round(Math.cos(a) * i);
                ez = z + (int) Math.round(Math.sin(a) * i);
                ey = by + i / 2;
                c.set(ex, ey, ez, wood);
            }
            blob(c, ex, ey + 1, ez, crown * 0.75, crown * 0.5, leaves(leaf), r, 0.15);
        }
        blob(c, x, y + h, z, crown, crown * 0.6, leaves(leaf), r, 0.12);
    }

    /** Unregelmäßiger Blätter-/Material-Klumpen; holes = Anteil zufälliger Lücken am Rand. */
    public static void blob(Canvas c, int cx, int cy, int cz, double rh, double rv, String s, Random r, double holes) {
        int ah = (int) Math.ceil(rh), av = (int) Math.ceil(rv);
        for (int dx = -ah; dx <= ah; dx++)
            for (int dy = -av; dy <= av; dy++)
                for (int dz = -ah; dz <= ah; dz++) {
                    double d = (dx * dx + dz * dz) / (rh * rh) + (dy * dy) / (rv * rv);
                    if (d > 1.0) continue;
                    if (d > 0.6 && r.nextDouble() < holes) continue;
                    c.setIfEmpty(cx + dx, cy + dy, cz + dz, s);
                }
    }

    public static void spruce(Canvas c, int x, int y, int z, int h, String leaf, Random r, boolean snowy) {
        String log = "spruce_log[axis=y]";
        for (int i = 0; i < h; i++) c.set(x, y + i, z, log);
        int start = y + 2;
        for (int yy = start; yy <= y + h; yy++) {
            int fromTop = y + h - yy;
            double rad = ((fromTop % 2 == 0) ? 1.0 : 0.4) + fromTop * 0.33;
            rad = Math.min(rad, 3.2);
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    if (dx * dx + dz * dz > rad * rad + 0.3) continue;
                    if (dx == 0 && dz == 0 && yy < y + h) continue;
                    c.setIfEmpty(x + dx, yy, z + dz, leaves(leaf));
                }
        }
        c.set(x, y + h + 1, z, leaves(leaf));
        if (snowy) {
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) {
                    int t = c.top(x + dx, z + dz, y, y + h + 2);
                    if (t != Integer.MIN_VALUE && Blocks.name(c.get(x + dx, t, z + dz)).endsWith("_leaves") && r.nextInt(4) > 0)
                        c.setIfEmpty(x + dx, t + 1, z + dz, "snow[layers=" + (1 + r.nextInt(2)) + "]");
                }
        }
    }

    /** Schlanke Zypresse (mediterran). */
    public static void cypress(Canvas c, int x, int y, int z, int h, Random r) {
        for (int i = 0; i < h - 1; i++) c.set(x, y + i, z, "spruce_log[axis=y]");
        for (int yy = y + 1; yy <= y + h + 1; yy++) {
            double t = (double) (yy - y) / (h + 1);
            double rad = t < 0.75 ? 1.2 : t < 0.9 ? 0.8 : 0.0;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++)
                    if (dx * dx + dz * dz <= rad * rad + 0.2 && (r.nextInt(6) > 0 || dx == 0 && dz == 0))
                        c.setIfEmpty(x + dx, yy, z + dz, leaves("spruce_leaves"));
        }
    }

    public static void bush(Canvas c, int x, int y, int z, String leaf, Random r) {
        c.setIfEmpty(x, y, z, leaves(leaf));
        for (int[] d : DIR) if (r.nextInt(3) > 0) c.setIfEmpty(x + d[0], y, z + d[1], leaves(leaf));
        if (r.nextBoolean()) c.setIfEmpty(x, y + 1, z, leaves(leaf));
    }

    /** Pflanzen und Kleinkram auf alle freien Oberseiten im Bereich, deren Block die Bedingung erfüllt. */
    public static void scatter(Canvas c, int x1, int z1, int x2, int z2, int yMin, int yMax,
                               java.util.function.Predicate<String> onTopOf, double chance, Pal plants) {
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++) {
                for (int y = yMax; y >= yMin; y--) {
                    String s = c.get(x, y, z);
                    if (s == null || Blocks.isAir(s)) continue;
                    if (onTopOf.test(Blocks.name(s)) && c.isEmpty(x, y + 1, z) && c.rnd.nextDouble() < chance) {
                        String p = plants.pick(c.rnd);
                        if (p.startsWith("tall:")) {
                            String n = p.substring(5);
                            if (c.isEmpty(x, y + 2, z)) {
                                c.set(x, y + 1, z, n + "[half=lower]");
                                c.set(x, y + 2, z, n + "[half=upper]");
                            }
                        } else c.set(x, y + 1, z, p);
                    }
                    break;
                }
            }
    }

    // ------------------------------------------------------------------ Gelände

    /**
     * Felsige, schwebende Insel: flache Oberseite (top/sub), darunter ein verrauschter, nach unten
     * spitz zulaufender Fels.
     */
    public static void floatingIsland(Canvas c, int cx, int topY, int cz, double radius, double depth,
                                      Pal top, Pal sub, Pal rock, long seed) {
        int ir = (int) Math.ceil(radius) + 2;
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++) {
                double ang = Math.atan2(dz, dx);
                double edge = radius * (0.85 + 0.3 * Noise.n2(Math.cos(ang) * 3 + cx, Math.sin(ang) * 3 + cz, 1.3, seed));
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > edge) continue;
                double t = d / edge;
                int below = (int) Math.round(depth * Math.pow(1 - t, 1.4) * (0.75 + 0.5 * Noise.n2(cx + dx, cz + dz, 3.0, seed + 5))) + 1;
                for (int k = 0; k <= below; k++) {
                    int y = topY - k;
                    Pal p = k == 0 ? top : k <= 2 ? sub : rock;
                    c.set(cx + dx, y, cz + dz, p);
                }
            }
    }

    /**
     * Ring aus Bergen (Kulisse) zwischen rIn und rOut. Höhe nach Rauschen; layers bestimmt das
     * Material je nach Tiefe unter der Oberfläche und Höhe.
     */
    public static void mountainRing(Canvas c, double rIn, double rOut, int baseY, int bottomY, double minH, double maxH,
                                    long seed, Surface layers) {
        int ir = (int) Math.ceil(rOut);
        for (int x = -ir; x <= ir; x++)
            for (int z = -ir; z <= ir; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < rIn || d > rOut) continue;
                double ang = Math.atan2(z, x);
                double ramp = Math.min(1, (d - rIn) / 4.0);
                double fall = Math.min(1, (rOut - d) / 3.0);
                double n = Noise.f2(Math.cos(ang) * 40, Math.sin(ang) * 40 + d * 0.6, 14, seed);
                double ridge = 1 - Math.abs(Noise.n2(ang * 9, d * 0.3, 1.0, seed + 3) * 2 - 1);
                double h = minH + (maxH - minH) * (0.55 * n + 0.45 * ridge);
                h *= Math.pow(ramp, 0.6) * (0.4 + 0.6 * fall);
                int top = baseY + (int) Math.round(h);
                for (int y = bottomY; y <= top; y++) c.set(x, y, z, layers.at(x, y, z, top - y, top));
            }
    }

    /** Liefert das Material eines Gelände-Blocks: depth = Abstand zur Oberfläche, top = Oberflächenhöhe. */
    @FunctionalInterface
    public interface Surface {
        String at(int x, int y, int z, int depth, int top);
    }

    /** Verrauschter Felsbrocken. */
    public static void boulder(Canvas c, int cx, int cy, int cz, double r, Pal p, long seed) {
        int ir = (int) Math.ceil(r) + 1;
        for (int dx = -ir; dx <= ir; dx++)
            for (int dy = -ir; dy <= ir; dy++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.3 + dz * dz);
                    double n = Noise.n3(cx + dx, cy + dy, cz + dz, 2.5, seed);
                    if (d <= r * (0.75 + 0.5 * n)) c.set(cx + dx, cy + dy, cz + dz, p);
                }
    }

    /** Statischer Wasserfall (fallendes Wasser), von y1 abwärts bis y2. */
    public static void waterfall(Canvas c, int x, int y1, int y2, int z, int width, char along) {
        for (int w = 0; w < width; w++) {
            int px = along == 'x' ? x + w : x, pz = along == 'x' ? z : z + w;
            c.set(px, y1, pz, "water");
            for (int y = y1 - 1; y >= y2; y--) c.set(px, y, pz, "water[level=8]");
        }
    }

    /** Hängende Ranken/Wurzeln unter allen Unterseiten im Bereich. */
    public static void danglers(Canvas c, int x1, int z1, int x2, int z2, int yMin, int yMax, double chance, String kind) {
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                for (int y = yMin; y <= yMax; y++) {
                    if (c.isEmpty(x, y, z) || !c.isEmpty(x, y - 1, z)) continue;
                    String n = Blocks.name(c.get(x, y, z));
                    if (!(n.contains("dirt") || n.contains("stone") || n.equals("moss_block") || n.equals("tuff")
                            || n.equals("andesite") || n.contains("deepslate") || n.equals("calcite") || n.equals("granite")
                            || n.equals("grass_block") || n.equals("podzol") || n.equals("mud"))) continue;
                    if (c.rnd.nextDouble() > chance) continue;
                    switch (kind) {
                        case "roots" -> c.set(x, y - 1, z, "hanging_roots");
                        case "vines" -> {
                            int len = 1 + c.rnd.nextInt(4);
                            for (int i = 1; i <= len && c.isEmpty(x, y - i, z); i++)
                                c.set(x, y - i, z, i == len ? "cave_vines[age=0,berries=" + c.rnd.nextBoolean() + "]" : "cave_vines_plant[berries=" + (c.rnd.nextInt(3) == 0) + "]");
                        }
                        case "drip" -> {
                            int len = 1 + c.rnd.nextInt(3);
                            for (int i = 1; i <= len; i++) {
                                String th = i == len ? "tip" : i == len - 1 ? "frustum" : "middle";
                                if (len == 1) th = "tip";
                                c.set(x, y - i, z, "pointed_dripstone[vertical_direction=down,thickness=" + th + "]");
                            }
                        }
                        default -> {}
                    }
                }
    }

    /** Höhenfunktion für Gelände: liefert die Oberflächenhöhe oder Integer.MIN_VALUE (kein Gelände). */
    @FunctionalInterface
    public interface Height {
        int at(int x, int z);
    }

    /**
     * Füllt ein Gelände nach Höhenkarte im Radius. Es werden nur sichtbare Schichten gesetzt:
     * je Säule die obersten {@code skin} Blöcke, an Kanten bis zur Höhe des tiefsten Nachbarn.
     */
    public static void terrain(Canvas c, double rMin, double rMax, Height h, int skin, Surface layers) {
        int ir = (int) Math.ceil(rMax) + 1;
        int size = ir * 2 + 3;
        int[] hm = new int[size * size];
        java.util.Arrays.fill(hm, Integer.MIN_VALUE);
        for (int x = -ir - 1; x <= ir + 1; x++)
            for (int z = -ir - 1; z <= ir + 1; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < rMin || d > rMax) continue;
                hm[(x + ir + 1) * size + (z + ir + 1)] = h.at(x, z);
            }
        for (int x = -ir; x <= ir; x++)
            for (int z = -ir; z <= ir; z++) {
                int top = hm[(x + ir + 1) * size + (z + ir + 1)];
                if (top == Integer.MIN_VALUE) continue;
                int low = top - skin;
                for (int[] d : DIR) {
                    int n = hm[(x + d[0] + ir + 1) * size + (z + d[1] + ir + 1)];
                    if (n == Integer.MIN_VALUE) n = top - skin - 3;
                    low = Math.min(low, n - 1);
                }
                for (int y = low; y <= top; y++) c.set(x, y, z, layers.at(x, y, z, top - y, top));
            }
    }

    /**
     * Felsiger Unterbau unter einer Fläche (schwebende Insel): füllt unter dem tiefsten vorhandenen
     * Block jeder Säule bis zu einer verrauschten, zur Mitte hin tiefer werdenden Spitze.
     */
    public static void underside(Canvas c, double rMax, int refY, double depth, Pal rock, long seed) {
        int ir = (int) Math.ceil(rMax);
        for (int x = -ir; x <= ir; x++)
            for (int z = -ir; z <= ir; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > rMax) continue;
                int low = Integer.MIN_VALUE;
                for (int y = refY - 70; y <= refY + 60; y++) if (!c.isEmpty(x, y, z)) { low = y; break; }
                if (low == Integer.MIN_VALUE) continue;
                double ang = Math.atan2(z, x);
                double edge = rMax * (0.78 + 0.22 * Noise.n2(Math.cos(ang) * 4 + 9, Math.sin(ang) * 4 + 9, 1.4, seed));
                double t = Math.min(1, d / edge);
                double n = Noise.f2(x, z, 5, seed);
                double spikes = Noise.n2(x, z, 2.2, seed + 7);
                int bottom = (int) Math.round(Math.min(low, refY) - depth * Math.pow(1 - t, 0.9) * (0.55 + 0.6 * n) - (spikes > 0.8 ? (spikes - 0.8) * 30 * (1 - t) : 0));
                for (int y = bottom; y < low; y++) c.set(x, y, z, rock);
            }
    }
}
