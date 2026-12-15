package de.marc.arena.arena.build;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;

/**
 * Zeichenfläche für Arenen: sammelt Blockzustände (Strings) in relativen Koordinaten
 * (0,0,0 = Mittelpunkt; Spieler stehen auf y = 0, der Boden liegt also bei y = -1).
 * Läuft vollständig ohne Server, damit Vorschaubilder offline gerendert werden können.
 * <p>
 * Mit {@link #rot4(Runnable)} / {@link #rot2(Runnable)} wird der Bau-Code 4- bzw. 2-mal
 * gedreht ausgeführt (Facing/Axis/Rotation der Zustände werden mitgedreht) – so sind Arenen
 * für alle Seiten fair.
 */
public final class Canvas {

    private final HashMap<Long, String> blocks = new HashMap<>(1 << 18);
    private final Map<String, List<int[]>> markers = new LinkedHashMap<>();
    public final Random rnd;
    private final long seed;
    private int rot = 0;

    public Canvas(long seed) {
        this.seed = seed;
        this.rnd = new Random(seed);
    }

    public long seed() { return seed; }

    // ------------------------------------------------------------------ Koordinaten

    public static long key(int x, int y, int z) {
        return ((long) (x + 2048) << 24) | ((long) (z + 2048) << 12) | (long) (y + 2048);
    }

    public static int kx(long k) { return (int) ((k >> 24) & 0xFFF) - 2048; }
    public static int kz(long k) { return (int) ((k >> 12) & 0xFFF) - 2048; }
    public static int ky(long k) { return (int) (k & 0xFFF) - 2048; }

    private int rx(int x, int z) {
        return switch (rot) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; };
    }

    private int rz(int x, int z) {
        return switch (rot) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; };
    }

    /** Führt den Code 4-mal aus, jeweils um 90° gedreht. */
    public void rot4(Runnable r) {
        int old = rot;
        for (int i = 0; i < 4; i++) { rot = (old + i) & 3; r.run(); }
        rot = old;
    }

    /** Führt den Code 2-mal aus (0° und 180°) – Punktsymmetrie für zwei Seiten. */
    public void rot2(Runnable r) {
        int old = rot;
        rot = old; r.run();
        rot = (old + 2) & 3; r.run();
        rot = old;
    }

    public int rotation() { return rot; }

    // ------------------------------------------------------------------ Zustände drehen

    private static final String[] DIRS = {"north", "east", "south", "west"};

    private static int dirIndex(String d) {
        for (int i = 0; i < 4; i++) if (DIRS[i].equals(d)) return i;
        return -1;
    }

    /** Dreht einen Zustand um rot·90° im Uhrzeigersinn (von oben gesehen). */
    public static String rotateState(String s, int rot) {
        if (rot == 0 || s.indexOf('[') < 0) return s;
        int i = s.indexOf('[');
        String head = s.substring(0, i);
        String[] kvs = s.substring(i + 1, s.length() - 1).split(",");
        StringBuilder sb = new StringBuilder(head).append('[');
        for (int j = 0; j < kvs.length; j++) {
            String kv = kvs[j];
            int e = kv.indexOf('=');
            String k = kv.substring(0, e), v = kv.substring(e + 1);
            if (k.equals("facing") || k.equals("horizontal_facing")) {
                int d = dirIndex(v);
                if (d >= 0) v = DIRS[(d + rot) & 3];
            } else if (k.equals("axis") && (rot & 1) == 1) {
                if (v.equals("x")) v = "z"; else if (v.equals("z")) v = "x";
            } else if (k.equals("rotation")) {
                v = String.valueOf((Integer.parseInt(v) + 4 * rot) & 15);
            } else {
                int d = dirIndex(k);
                if (d >= 0) k = DIRS[(d + rot) & 3];
            }
            if (j > 0) sb.append(',');
            sb.append(k).append('=').append(v);
        }
        return sb.append(']').toString();
    }

    // ------------------------------------------------------------------ Grundoperationen

    public void set(int x, int y, int z, String state) {
        if (state == null) return;
        if (x < -2000 || x > 2000 || z < -2000 || z > 2000 || y < -2000 || y > 2000) return;  // außerhalb des Schlüsselbereichs
        int wx = rx(x, z), wz = rz(x, z);
        blocks.put(key(wx, y, wz), rot == 0 ? state : rotateState(state, rot));
    }

    public void set(int x, int y, int z, Pal p) { set(x, y, z, p.pick(rnd)); }

    /** Setzt nur, wenn dort noch nichts (oder Luft) ist. */
    public void setIfEmpty(int x, int y, int z, String state) {
        if (isEmpty(x, y, z)) set(x, y, z, state);
    }

    public void setIfEmpty(int x, int y, int z, Pal p) { if (isEmpty(x, y, z)) set(x, y, z, p.pick(rnd)); }

    /** Ersetzt nur vorhandene (nicht leere) Blöcke. */
    public void replace(int x, int y, int z, String state) { if (!isEmpty(x, y, z)) set(x, y, z, state); }

    /** Entfernt einen Block (merkt Luft vor, damit spätere Formen ausgeschnitten werden können). */
    public void clear(int x, int y, int z) { set(x, y, z, "air"); }

    public String get(int x, int y, int z) {
        return blocks.get(key(rx(x, z), y, rz(x, z)));
    }

    public boolean isEmpty(int x, int y, int z) {
        String s = get(x, y, z);
        return s == null || Blocks.isAir(s);
    }

    public boolean isSolid(int x, int y, int z) { return Blocks.isFullCube(get(x, y, z)); }

    public void mark(String name, int x, int y, int z) {
        markers.computeIfAbsent(name, k -> new ArrayList<>()).add(new int[]{rx(x, z), y, rz(x, z)});
    }

    public Map<String, List<int[]>> markers() { return markers; }

    /** Alle gesetzten Blöcke (Weltkoordinaten relativ zur Mitte, ungedreht). */
    public void forEach(BiConsumer<Long, String> c) { blocks.forEach(c); }

    public int size() { return blocks.size(); }

    HashMap<Long, String> raw() { return blocks; }

    // ------------------------------------------------------------------ Formen

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, Pal p) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, p);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, String s) {
        fill(x1, y1, z1, x2, y2, z2, Pal.of(s));
    }

    public void clearBox(int x1, int y1, int z1, int x2, int y2, int z2) { fill(x1, y1, z1, x2, y2, z2, "air"); }

    /** Liegt (dx,dz) in einer Kreisscheibe mit Radius r (etwas runder als dx²+dz² ≤ r²)? */
    public static boolean inDisc(double dx, double dz, double r) { return dx * dx + dz * dz <= r * r + r * 0.6; }

    public void disc(int cx, int y, int cz, double r, Pal p) {
        int ir = (int) Math.ceil(r) + 1;
        for (int x = -ir; x <= ir; x++) for (int z = -ir; z <= ir; z++) if (inDisc(x, z, r)) set(cx + x, y, cz + z, p);
    }

    public void disc(int cx, int y, int cz, double r, String s) { disc(cx, y, cz, r, Pal.of(s)); }

    public void cylinder(int cx, int cz, double r, int y1, int y2, Pal p) {
        for (int y = y1; y <= y2; y++) disc(cx, y, cz, r, p);
    }

    /** Kreisring zwischen rIn (exklusiv) und rOut (inklusiv). */
    public void ring(int cx, int y, int cz, double rIn, double rOut, Pal p) {
        int ir = (int) Math.ceil(rOut) + 1;
        for (int x = -ir; x <= ir; x++)
            for (int z = -ir; z <= ir; z++)
                if (inDisc(x, z, rOut) && !inDisc(x, z, rIn)) set(cx + x, y, cz + z, p);
    }

    public void ellipsoid(int cx, int cy, int cz, double rx, double ry, double rz, Pal p) {
        int ax = (int) Math.ceil(rx), ay = (int) Math.ceil(ry), az = (int) Math.ceil(rz);
        for (int x = -ax; x <= ax; x++)
            for (int y = -ay; y <= ay; y++)
                for (int z = -az; z <= az; z++) {
                    double d = (x * x) / (rx * rx) + (y * y) / (ry * ry) + (z * z) / (rz * rz);
                    if (d <= 1.0) set(cx + x, cy + y, cz + z, p);
                }
    }

    /** Linie (3D-DDA). */
    public void line(int x1, int y1, int z1, int x2, int y2, int z2, Pal p) {
        int n = Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1)));
        for (int i = 0; i <= n; i++) {
            double t = n == 0 ? 0 : (double) i / n;
            set((int) Math.round(x1 + (x2 - x1) * t), (int) Math.round(y1 + (y2 - y1) * t),
                    (int) Math.round(z1 + (z2 - z1) * t), p);
        }
    }

    public void line(int x1, int y1, int z1, int x2, int y2, int z2, String s) { line(x1, y1, z1, x2, y2, z2, Pal.of(s)); }

    /** Höchster nicht leerer Block in der Säule zwischen yMin und yMax, sonst Integer.MIN_VALUE. */
    public int top(int x, int z, int yMin, int yMax) {
        for (int y = yMax; y >= yMin; y--) if (!isEmpty(x, y, z)) return y;
        return Integer.MIN_VALUE;
    }

    // ------------------------------------------------------------------ Abschluss

    /**
     * Abschluss-Durchgang: Zaun-/Mauer-/Scheibenverbindungen berechnen (beim Setzen ohne Physik
     * passiert das nicht von selbst), verschneites Gras, Luft-Markierungen entfernen.
     */
    public void finish() {
        int oldRot = rot;
        rot = 0;
        blocks.values().removeIf(Blocks::isAir);
        Map<Long, String> updates = new HashMap<>();
        for (Map.Entry<Long, String> e : blocks.entrySet()) {
            long k = e.getKey();
            String s = e.getValue();
            String n = Blocks.name(s);
            int x = kx(k), y = ky(k), z = kz(k);
            String out = s;
            if (n.equals("grass_block") || n.equals("podzol") || n.equals("mycelium")) {
                String above = blocks.get(key(x, y + 1, z));
                if (above != null && (Blocks.name(above).equals("snow") || Blocks.name(above).equals("snow_block")))
                    out = Blocks.withProp(s, "snowy", "true");
            } else if (isFence(n) || isPane(n)) {
                out = connect(s, x, y, z, false);
            } else if (isWall(n)) {
                out = connect(s, x, y, z, true);
            }
            if (!out.equals(s)) updates.put(k, out);
        }
        blocks.putAll(updates);
        rot = oldRot;
    }

    static boolean isFence(String n) { return n.endsWith("_fence"); }
    static boolean isPane(String n) { return n.endsWith("_pane") || n.equals("iron_bars"); }
    static boolean isWall(String n) {
        return n.endsWith("_wall") && !n.endsWith("_wall_banner") && !n.endsWith("_wall_sign") && !n.endsWith("_wall_torch")
                && !n.endsWith("_wall_fan") && !n.endsWith("_wall_head") && !n.endsWith("_wall_skull")
                && !n.endsWith("_wall_hanging_sign");
    }

    private boolean connectsTo(String self, String other, boolean wall) {
        if (other == null || Blocks.isAir(other)) return false;
        String sn = Blocks.name(self), on = Blocks.name(other);
        if (isFence(sn)) {
            if (isFence(on)) return sn.equals("nether_brick_fence") == on.equals("nether_brick_fence");
            return on.endsWith("_fence_gate") || Blocks.isFullCube(other) && !on.endsWith("_leaves");
        }
        if (isPane(sn)) return isPane(on) || isWall(on) || Blocks.isFullCube(other) && !on.endsWith("_leaves");
        // Mauer
        return isWall(on) || isPane(on) || on.endsWith("_fence_gate") || Blocks.isFullCube(other) && !on.endsWith("_leaves");
    }

    private String connect(String s, int x, int y, int z, boolean wall) {
        int[][] d = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        boolean[] c = new boolean[4];
        String base = s;
        for (int i = 0; i < 4; i++) {
            String o = blocks.get(key(x + d[i][0], y, z + d[i][1]));
            c[i] = connectsTo(s, o, wall);
        }
        String aboveS = blocks.get(key(x, y + 1, z));
        for (int i = 0; i < 4; i++) {
            String v;
            if (wall) {
                if (!c[i]) v = "none";
                else {
                    String ao = blocks.get(key(x + d[i][0], y + 1, z + d[i][1]));
                    boolean tall = aboveS != null && (Blocks.isFullCube(aboveS) || isWall(Blocks.name(aboveS)))
                            && ao != null && (Blocks.isFullCube(ao) || isWall(Blocks.name(ao)));
                    v = tall ? "tall" : "low";
                }
            } else v = c[i] ? "true" : "false";
            base = Blocks.withProp(base, DIRS[i], v);
        }
        if (wall) {
            boolean straight = (c[0] && c[2] && !c[1] && !c[3]) || (c[1] && c[3] && !c[0] && !c[2]);
            boolean postAbove = aboveS != null && !Blocks.isAir(aboveS)
                    && !(isWall(Blocks.name(aboveS)) && straight) && !Blocks.isFullCube(aboveS);
            base = Blocks.withProp(base, "up", String.valueOf(!straight || postAbove));
        }
        return base;
    }
}
