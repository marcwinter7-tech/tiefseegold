package de.marc.arena.arena.build;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Fertig gebaute, kompakte Arena: sortierte Positionen + Paletten-Index, Markierungen,
 * begehbare Felder und Erreichbarkeits-Analyse. Unveränderlich und thread-sicher lesbar.
 */
public final class BuiltArena {

    public final ArenaDesign design;
    /** Sortierte Positions-Schlüssel (siehe {@link Canvas#key}). */
    public final long[] keys;
    /** Paletten-Index je Position. */
    public final int[] states;
    public final String[] palette;
    public final Map<String, List<int[]>> markers;

    /** Fußfelder (Spieler kann dort stehen), die von der Mitte aus erreichbar sind und zurückführen. */
    private final List<int[]> goodFloor = new ArrayList<>();
    private final HashMap<Long, Integer> footIndex = new HashMap<>();
    private final List<int[]> footCells = new ArrayList<>();
    private boolean[] reachCenter = new boolean[0];
    private boolean[] fromCenter = new boolean[0];
    private int[] centerCell = {0, 0, 0};

    private BuiltArena(ArenaDesign design, long[] keys, int[] states, String[] palette, Map<String, List<int[]>> markers) {
        this.design = design;
        this.keys = keys;
        this.states = states;
        this.palette = palette;
        this.markers = markers;
    }

    static BuiltArena of(ArenaDesign design, Canvas c) {
        HashMap<Long, String> raw = c.raw();
        long[] keys = new long[raw.size()];
        int i = 0;
        for (Long k : raw.keySet()) keys[i++] = k;
        Arrays.sort(keys);
        LinkedHashMap<String, Integer> pal = new LinkedHashMap<>();
        int[] st = new int[keys.length];
        for (int j = 0; j < keys.length; j++) {
            String s = raw.get(keys[j]);
            if (!s.startsWith("minecraft:")) s = "minecraft:" + s;
            Integer idx = pal.get(s);
            if (idx == null) { idx = pal.size(); pal.put(s, idx); }
            st[j] = idx;
        }
        Map<String, List<int[]>> markers = new LinkedHashMap<>();
        c.markers().forEach((k, v) -> markers.put(k, List.copyOf(v)));
        BuiltArena b = new BuiltArena(design, keys, st, pal.keySet().toArray(new String[0]), markers);
        b.analyze();
        return b;
    }

    public int size() { return keys.length; }

    public String stateAt(long key) { return palette[states[keyIndex(key)]]; }

    public String get(int x, int y, int z) {
        int i = Arrays.binarySearch(keys, Canvas.key(x, y, z));
        return i < 0 ? null : palette[states[i]];
    }

    private int keyIndex(long key) { return Arrays.binarySearch(keys, key); }

    public List<int[]> marker(String name) { return markers.getOrDefault(name, List.of()); }

    // ------------------------------------------------------------------ Begehbarkeit

    private boolean passable(int x, int y, int z) {
        String s = get(x, y, z);
        if (s == null) return true;
        String n = Blocks.name(s);
        if (n.equals("lava") || n.equals("fire") || n.equals("soul_fire") || n.equals("powder_snow")) return false;
        return Blocks.isPassable(s) || n.equals("water") || n.equals("bubble_column");
    }

    private boolean water(int x, int y, int z) {
        String s = get(x, y, z);
        return s != null && Blocks.isWater(s) && Blocks.isPassable(s);
    }

    private boolean support(int x, int y, int z) {
        String s = get(x, y, z);
        if (s == null || Blocks.isPassable(s) || Blocks.isLiquid(s)) return false;
        String n = Blocks.name(s);
        // Zäune/Mauern sind 1,5 hoch – darauf springt man nicht zuverlässig.
        return !(n.endsWith("_fence") || Canvas.isWall(n) || n.equals("lava"));
    }

    private boolean foot(int x, int y, int z) {
        return passable(x, y, z) && passable(x, y + 1, z) && (support(x, y - 1, z) || water(x, y, z));
    }

    /** Fußfeld mit sicherem Untergrund (kein Wasser, keine Gefahr) – für Spawns und Goldhaufen. */
    private boolean safeFoot(int x, int y, int z) {
        if (!foot(x, y, z) || water(x, y, z)) return false;
        String below = get(x, y - 1, z);
        return Blocks.isStandable(below) && !water(x, y + 1, z);
    }

    private void analyze() {
        int r = design.playRadius() + 1;
        int yMin = design.minY(), yMax = design.maxY();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r) continue;
                for (int y = yMin; y <= yMax; y++) {
                    if (foot(x, y, z)) {
                        footIndex.put(Canvas.key(x, y, z), footCells.size());
                        footCells.add(new int[]{x, y, z});
                    }
                }
            }
        int n = footCells.size();
        List<int[]> fwd = new ArrayList<>(n);
        for (int i = 0; i < n; i++) fwd.add(moves(footCells.get(i)));
        // Rückwärtskanten
        int[] deg = new int[n];
        for (int[] m : fwd) for (int t : m) deg[t]++;
        int[][] rev = new int[n][];
        for (int i = 0; i < n; i++) rev[i] = new int[deg[i]];
        int[] fillc = new int[n];
        for (int i = 0; i < n; i++) for (int t : fwd.get(i)) rev[t][fillc[t]++] = i;

        // Mittelpunkt-Felder: sicher, Radius ≤ 3
        List<Integer> seeds = new ArrayList<>();
        double best = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            int[] c = footCells.get(i);
            if (c[0] * c[0] + c[2] * c[2] <= 9 && safeFoot(c[0], c[1], c[2])) {
                seeds.add(i);
                double d = c[0] * c[0] + c[2] * c[2] + Math.abs(c[1] - design.spawnY()) * 4;
                if (d < best) { best = d; centerCell = c; }
            }
        }
        reachCenter = bfs(seeds, rev, n);
        fromCenter = bfs(seeds, null, n, fwd);
        int pr = design.playRadius() - 2;
        for (int i = 0; i < n; i++) {
            int[] c = footCells.get(i);
            if (reachCenter[i] && fromCenter[i] && c[0] * c[0] + c[2] * c[2] <= pr * pr && safeFoot(c[0], c[1], c[2]))
                goodFloor.add(c);
        }
    }

    private boolean[] bfs(List<Integer> seeds, int[][] adj, int n) {
        boolean[] seen = new boolean[n];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int s : seeds) { seen[s] = true; q.add(s); }
        while (!q.isEmpty()) {
            int c = q.poll();
            for (int t : adj[c]) if (!seen[t]) { seen[t] = true; q.add(t); }
        }
        return seen;
    }

    private boolean[] bfs(List<Integer> seeds, int[][] unused, int n, List<int[]> adj) {
        boolean[] seen = new boolean[n];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int s : seeds) { seen[s] = true; q.add(s); }
        while (!q.isEmpty()) {
            int c = q.poll();
            for (int t : adj.get(c)) if (!seen[t]) { seen[t] = true; q.add(t); }
        }
        return seen;
    }

    private int[] moves(int[] c) {
        int x = c[0], y = c[1], z = c[2];
        int[] out = new int[16];
        int k = 0;
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        boolean headroom = passable(x, y + 2, z);
        boolean inWater = water(x, y, z);
        for (int[] dd : d) {
            int nx = x + dd[0], nz = z + dd[1];
            // gleich hoch oder 1 hoch (springen)
            for (int ny = y + 1; ny >= y - 6; ny--) {
                Integer t = footIndex.get(Canvas.key(nx, ny, nz));
                if (ny == y + 1) {
                    if (t != null && (headroom || inWater)) out[k++] = t;
                    continue;
                }
                if (ny == y) {
                    if (t != null) { out[k++] = t; break; }
                    if (!passable(nx, ny, nz) || !passable(nx, ny + 1, nz)) break;
                    continue;
                }
                // herunterfallen: Säule muss frei sein
                if (!passable(nx, ny + 1, nz)) break;
                if (t != null) { out[k++] = t; break; }
                if (!passable(nx, ny, nz)) break;
            }
            if (k > 12) break;
            // Sprung über eine Lücke (1–2 Blöcke breit) auf gleiche Höhe oder tiefer
            if (headroom && !inWater) {
                boolean clear = true;
                for (int s = 1; s <= 3 && clear; s++) {
                    int mx = x + dd[0] * s, mz = z + dd[1] * s;
                    if (s >= 2) {
                        for (int ny = y; ny >= y - 2; ny--) {
                            Integer t = footIndex.get(Canvas.key(mx, ny, mz));
                            if (t != null && k < 15) { out[k++] = t; clear = false; break; }
                        }
                        if (!clear) break;
                    }
                    if (!passable(mx, y, mz) || !passable(mx, y + 1, mz) || !passable(mx, y + 2, mz)) clear = false;
                }
            }
        }
        // im Wasser nach oben schwimmen
        if (inWater) {
            Integer t = footIndex.get(Canvas.key(x, y + 1, z));
            if (t != null) out[k++] = t;
        }
        // nach unten fallen/tauchen
        for (int ny = y - 1; ny >= y - 8; ny--) {
            Integer t = footIndex.get(Canvas.key(x, ny, z));
            if (t != null) { out[k++] = t; break; }
            if (!passable(x, ny, z)) break;
        }
        return Arrays.copyOf(out, k);
    }

    /** Anzahl Fußfelder im Spielfeld, von denen man nicht mehr zur Mitte zurückkommt (Fallen). */
    public List<int[]> trappedCells() {
        List<int[]> out = new ArrayList<>();
        int pr = design.playRadius();
        for (int i = 0; i < footCells.size(); i++) {
            int[] c = footCells.get(i);
            if (fromCenter[i] && !reachCenter[i] && c[0] * c[0] + c[2] * c[2] <= pr * pr) out.add(c);
        }
        return out;
    }

    public List<int[]> goodFloor() { return goodFloor; }

    public int[] centerCell() { return centerCell; }

    /** Zufälliges gutes Bodenfeld innerhalb des Radius (oder die Mitte). */
    public int[] randomFloor(Random r, double radius) {
        List<int[]> in = new ArrayList<>();
        double rr = radius * radius;
        for (int[] c : goodFloor) if (c[0] * c[0] + c[2] * c[2] <= rr) in.add(c);
        if (in.isEmpty()) return centerCell;
        return in.get(r.nextInt(in.size()));
    }

    // ------------------------------------------------------------------ Startpunkte

    /**
     * Startpunkte relativ zur Mitte: {x, y, z, yaw}. Seite side von sides (2 = gegenüber, 3 = 120°),
     * count Spieler nebeneinander (2,5 Blöcke Abstand), Blick zur Mitte.
     */
    public List<double[]> spawns(int side, int sides, int count) {
        sides = Math.max(1, sides);
        double ang = Math.toRadians(design.spawnAngle() + side * 360.0 / sides);
        double r = design.spawnRadius();
        double dx = Math.cos(ang), dz = Math.sin(ang);
        double tx = -dz, tz = dx;
        List<double[]> out = new ArrayList<>();
        List<int[]> used = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double off = (i - (count - 1) / 2.0) * 2.5;
            double px = dx * r + tx * off, pz = dz * r + tz * off;
            int[] cell = nearestSafe(px, pz, used);
            used.add(cell);
            double cx = cell[0] + 0.5, cz = cell[2] + 0.5;
            float yaw = (float) Math.toDegrees(Math.atan2(-(0.5 - cx), (0.5 - cz)));
            out.add(new double[]{cx, cell[1], cz, yaw});
        }
        return out;
    }

    private int[] nearestSafe(double px, double pz, List<int[]> used) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (int[] c : goodFloor) {
            double d = sq(c[0] + 0.5 - px) + sq(c[2] + 0.5 - pz);
            if (d > 64) continue;
            boolean taken = false;
            for (int[] u : used) if (sq(u[0] - c[0]) + sq(u[2] - c[2]) < 2) { taken = true; break; }
            if (taken) continue;
            // nicht unter freiem Fall von oben: Kopf frei ist schon geprüft; Bevorzugt Höhe spawnY
            d += Math.abs(c[1] - design.spawnY()) * 1.5;
            if (d < bd) { bd = d; best = c; }
        }
        return best != null ? best : centerCell;
    }

    private static double sq(double v) { return v * v; }
}
