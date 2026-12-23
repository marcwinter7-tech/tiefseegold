package de.marc.arena.arena.spezial;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Aufgezeichnete Bewegungen einer Special-Arena (erzeugt von tools/spezial2/karte.js aus dem Entwurf): je Abschnitt
 * (Intro, Ruhe, Ereignisse) für jedes Teil Läufe mit Stützstellen in Ticks und eine Helligkeitsspur.
 */
public final class Film {

    /** Ein durchgehendes Stück Bewegung; zwischen zwei Läufen ist das Teil unsichtbar oder springt. */
    static final class Run {
        final int from, to, every;
        final boolean loop;
        /** je Stützstelle: Ort 3, Drehung 4, Größe 3 */
        final float[] v;

        Run(DataInputStream in, boolean columns) throws IOException {
            from = in.readInt(); to = in.readInt(); every = in.readUnsignedByte(); loop = in.readUnsignedByte() == 1;
            int n = in.readUnsignedShort();
            v = new float[n * 10];
            if (columns) {
                // spaltenweise Differenzen, Bytes nach Wertigkeit sortiert (tools/spezial2/spalten.js)
                byte[] d = in.readNBytes(n * 40);
                for (int k = 0, e = 0; k < 10; k++) for (int j = 0, sum = 0; j < n; j++, e++) {
                    int z = (d[e] & 255) << 24 | (d[e + n * 10] & 255) << 16 | (d[e + n * 20] & 255) << 8 | d[e + n * 30] & 255;
                    sum += z >>> 1 ^ -(z & 1);
                    v[j * 10 + k] = sum / (k < 3 ? 1024f : k < 7 ? 32767f : 4096f);
                }
                return;
            }
            for (int i = 0; i < v.length; i++) { int k = i % 10; v[i] = k > 2 && k < 7 ? in.readShort() / 32767f : in.readFloat(); }
        }

        void at(double t, Vector3f pos, Quaternionf rot, Vector3f scale) {
            int n = v.length / 10;
            if (loop) t = from + (t - from) % (to - from);
            double u = every == 0 ? 0 : Math.max(0, Math.min(to - from, t - from)) / every;
            int a = Math.min(n - 1, (int) u), b = Math.min(n - 1, a + 1);
            // das letzte Stück kann kürzer sein
            int len = b == n - 1 && every > 0 ? Math.max(1, to - from - a * every) : Math.max(1, every);
            float f = (float) Math.max(0, Math.min(1, (u - a) * every / len));
            int p = a * 10, q = b * 10;
            pos.set(mix(p, q, f), mix(p + 1, q + 1, f), mix(p + 2, q + 2, f));
            rot.set(mix(p + 3, q + 3, f), mix(p + 4, q + 4, f), mix(p + 5, q + 5, f), mix(p + 6, q + 6, f)).normalize();
            scale.set(mix(p + 7, q + 7, f), mix(p + 8, q + 8, f), mix(p + 9, q + 9, f));
        }

        private float mix(int a, int b, float f) { return v[a] + (v[b] - v[a]) * f; }
    }

    static final class Track {
        final Run[] runs;
        final int[] lightAt, light;

        Track(DataInputStream in, int runs, boolean columns) throws IOException {
            int nl = in.readUnsignedShort();
            this.runs = new Run[runs];
            for (int i = 0; i < runs; i++) this.runs[i] = new Run(in, columns);
            lightAt = new int[nl]; light = new int[nl];
            for (int i = 0; i < nl; i++) { lightAt[i] = in.readInt(); light[i] = in.readUnsignedByte(); }
        }

        Run at(int t) {
            for (Run r : runs) if (t >= r.from && t <= r.to) return r;
            return null;
        }

        int light(int t) {
            int l = light.length == 0 ? 15 : light[0];
            for (int i = 0; i < light.length && lightAt[i] <= t; i++) l = light[i];
            return l;
        }
    }

    /** @param tracks je Teil; null = in diesem Abschnitt nicht enthalten (läuft in der Ruhe-Bewegung weiter) */
    record Section(String name, int ticks, Track[] tracks) {}
    record Model(String name, float scale, char side) {}

    final String id, key;
    final Model[][] parts;
    /** Teile, deren Ereignis-Spur auf die laufende Ruhe-Bewegung aufgesetzt wird (z. B. Meer, das sich beim Kippen weiterdreht). */
    final boolean[] onTop;
    /** Zweite Bühne (Kippstadt): 0 = zieht beim Kippen mit um, 1 = nur unten, 2 = steht immer gedreht oben; dazu Höhe der Bühne und Abstand der Städte. */
    final int[] stage;
    final double stageUp, stageGap;
    final Map<String, Section> sections = new LinkedHashMap<>();
    final JsonObject head;
    /** Intro je Tick: Kamera x y z, Blickziel x y z, Wackeln, Weltdrehung (Quaternion) */
    final double[][] cam;
    /** Intro je Tick: 1 = normal, 0 = schwarz */
    final double[] dim;
    final double skyRadius;
    /** Bis zu dieser Sekunde zeigt das Intro einen zweiten Himmel (Abend), 0 = keiner. */
    final double evening;
    /** Das Intro läuft samt Kamera verkleinert ab: gleiches Bild, aber auch Fernes liegt in Sichtweite. */
    final float mass;
    final Map<String, int[][]> skyLight = new HashMap<>();
    /** Je Abschnitt: ab Tick → Name des Himmels ("" = der normale). */
    private final Map<String, java.util.TreeMap<Integer, String>> skyNames = new HashMap<>();

    private Film(String id) throws IOException {
        this.id = id;
        try (InputStream raw = Film.class.getResourceAsStream("/spezial/" + id + ".film")) {
            DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw), 1 << 16));
            head = new Gson().fromJson(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8), JsonObject.class);
            key = head.get("key").getAsString();
            JsonArray t = head.getAsJsonArray("teile");
            parts = new Model[t.size()][];
            for (int i = 0; i < parts.length; i++) {
                JsonArray m = t.get(i).getAsJsonArray();
                parts[i] = new Model[m.size()];
                for (int j = 0; j < parts[i].length; j++) {
                    JsonArray e = m.get(j).getAsJsonArray();
                    parts[i][j] = new Model(e.get(0).getAsString(), e.get(1).getAsFloat(), e.get(2).getAsString().charAt(0));
                }
            }
            onTop = new boolean[parts.length];
            for (int i = 0; i < parts.length; i++) onTop[i] = head.getAsJsonArray("auf").get(i).getAsInt() == 1;
            stage = new int[parts.length];
            if (head.has("buehne")) for (int i = 0; i < parts.length; i++) stage[i] = head.getAsJsonArray("buehne").get(i).getAsInt();
            stageUp = head.has("hoch") ? head.get("hoch").getAsDouble() : 0;
            stageGap = head.has("hgt") ? head.get("hgt").getAsDouble() : 0;
            for (JsonElement e : head.getAsJsonArray("abschnitte")) {
                Track[] tr = new Track[parts.length];
                for (int i = 0; i < tr.length; i++) { int n = in.readUnsignedShort(); tr[i] = n == 0xFFFF ? null : new Track(in, n, head.has("spalten")); }
                String name = e.getAsJsonObject().get("name").getAsString();
                // Spielart eines Ereignisses: nur die abweichenden Teile sind gespeichert
                if (e.getAsJsonObject().has("basis")) { Track[] b = sections.get(e.getAsJsonObject().get("basis").getAsString()).tracks(); for (int i = 0; i < tr.length; i++) if (tr[i] == null) tr[i] = b[i]; }
                sections.put(name, new Section(name, e.getAsJsonObject().get("ticks").getAsInt(), tr));
            }
        }
        JsonObject f = head.getAsJsonObject("fahrt");
        cam = SceneData.table(f.getAsJsonArray("cam"));
        dim = new double[f.getAsJsonArray("dim").size()];
        for (int i = 0; i < dim.length; i++) dim[i] = f.getAsJsonArray("dim").get(i).getAsDouble();
        JsonObject h = head.getAsJsonObject("himmel");
        skyRadius = h.get("rad").getAsDouble();
        evening = h.has("abend") ? h.get("abend").getAsDouble() : 0;
        mass = head.has("mass") ? head.get("mass").getAsFloat() : .45f;
        for (Map.Entry<String, JsonElement> e : h.getAsJsonObject("licht").entrySet()) {
            double[][] d = SceneData.table(e.getValue().getAsJsonArray());
            int[][] l = new int[d.length][];
            for (int i = 0; i < l.length; i++) l[i] = new int[]{(int) d[i][0], (int) d[i][1]};
            skyLight.put(e.getKey(), l);
        }
        if (h.has("wechsel")) for (Map.Entry<String, JsonElement> e : h.getAsJsonObject("wechsel").entrySet()) {
            java.util.TreeMap<Integer, String> m = new java.util.TreeMap<>();
            for (JsonElement q : e.getValue().getAsJsonArray()) m.put((int) Math.round(q.getAsJsonArray().get(0).getAsDouble() * 20), q.getAsJsonArray().get(1).getAsString());
            skyNames.put(e.getKey(), m);
        }
    }

    private static final Map<String, Film> CACHE = new HashMap<>();

    /** null, wenn die Arena nicht als Film vorliegt (die ersten fünf Special-Arenen). */
    static synchronized Film of(String id) {
        if (CACHE.containsKey(id)) return CACHE.get(id);
        Film f = null;
        if (exists(id)) try { f = new Film(id); } catch (IOException e) { throw new IllegalStateException(e); }
        CACHE.put(id, f);
        return f;
    }

    public static boolean exists(String id) { return Film.class.getResource("/spezial/" + id + ".film") != null; }

    /** Name des Himmels zu dieser Zeit (z. B. eine Jahreszeit). */
    String skyName(String section, int t) {
        java.util.TreeMap<Integer, String> m = skyNames.get(section);
        Map.Entry<Integer, String> e = m == null ? null : m.floorEntry(t);
        return e == null ? "" : e.getValue();
    }

    int skyLight(String section, int t) {
        int[][] l = skyLight.get(section);
        int v = 15;
        if (l != null) for (int[] e : l) if (e[0] <= t) v = e[1];
        return v;
    }

    /** Kamera zur Zeit t (Ticks). */
    double[] camera(double t) {
        t = Math.max(0, Math.min(cam.length - 1, t));
        int a = (int) t, b = Math.min(cam.length - 1, a + 1);
        double[] o = new double[cam[a].length];
        for (int i = 0; i < o.length; i++) o[i] = (cam[a][i] + (cam[b][i] - cam[a][i]) * (t - a)) * (i < 7 ? mass : 1);
        return o;
    }

    // ---- Seitenflächen mit voller Helligkeit: um 22,5° gekippte Deckflächen, die eine Scherung wieder aufrichtet ----

    /** Zerlegung der Scherung in Drehung · Größe · Drehung (nur in der y-z-Ebene). */
    private static final float PHI, THETA, S1, S2;
    static {
        double s = Math.sin(Math.PI / 8), c = Math.cos(Math.PI / 8), a = 1 / s, b = 0, cc = c / s, d = 1;
        double e = (a + d) / 2, f = (a - d) / 2, g = (cc + b) / 2, h = (cc - b) / 2, q = Math.hypot(e, h), r = Math.hypot(f, g);
        double a1 = Math.atan2(g, f), a2 = Math.atan2(h, e);
        S1 = (float) (q + r); S2 = (float) (q - r);
        THETA = (float) ((a2 - a1) / 2); PHI = (float) ((a2 + a1) / 2);
    }
    private static final Quaternionf HALF = new Quaternionf().rotateY((float) Math.PI);

    static Quaternionf left(Quaternionf rot, char side) {
        Quaternionf q = new Quaternionf(rot);
        if (side == 'a') return q;
        q.rotateY(switch (side) { case 'n' -> (float) Math.PI; case 'o' -> (float) (Math.PI / 2); case 'w' -> (float) (-Math.PI / 2); default -> 0f; });
        return q.rotateX(PHI);
    }

    static Vector3f size(Vector3f s, float k, char side) {
        return side == 'a' ? new Vector3f(s).mul(k) : new Vector3f((side == 'o' || side == 'w' ? s.z : s.x) * k, s.y * k * S1, s.y * k * S2);
    }

    static Quaternionf right(char side) { return side == 'a' ? new Quaternionf(HALF) : new Quaternionf().rotateX(THETA).mul(HALF); }
}
