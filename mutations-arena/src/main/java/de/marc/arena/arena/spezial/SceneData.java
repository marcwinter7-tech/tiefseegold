package de.marc.arena.arena.spezial;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Zeiten, Kamerafahrt, Schriftzug und Modell-Maßstäbe der Special-Arenen (erzeugt von tools/spezial/bake.js). */
final class SceneData {

    private static JsonObject scenes, models;
    private static final Map<String, SceneData> CACHE = new HashMap<>();

    final String mode;
    final int c0, c1;
    final double dur, titleAt;
    /** Zeit, Stärke, r, g, b */
    final double[][] flash;
    /** Zeit, Ort x y z, Blickziel x y z, Bildwinkel */
    final double[][] cam;
    final String[] title;

    private SceneData(String id) {
        JsonObject s = scenes.getAsJsonObject("szenen").getAsJsonObject(id);
        mode = s.get("mode").getAsString();
        c0 = Integer.parseInt(s.getAsJsonArray("col").get(0).getAsString().substring(1), 16);
        c1 = Integer.parseInt(s.getAsJsonArray("col").get(1).getAsString().substring(1), 16);
        dur = s.get("dur").getAsDouble();
        titleAt = s.get("titleAt").getAsDouble();
        flash = table(s.getAsJsonArray("flash"));
        cam = table(s.getAsJsonArray("cam"));
        title = lines(id);
    }

    static synchronized SceneData of(String id) {
        load();
        return CACHE.computeIfAbsent(id, SceneData::new);
    }

    static synchronized float scale(String model) {
        load();
        return models.has(model) ? models.get(model).getAsFloat() : 1f;
    }

    static String[] label() { return lines("label"); }

    private static String[] lines(String id) {
        JsonArray a = scenes.getAsJsonObject("titel").getAsJsonArray(id);
        String[] out = new String[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsString();
        return out;
    }

    private static double[][] table(JsonArray a) {
        double[][] out = new double[a.size()][];
        for (int i = 0; i < out.length; i++) {
            JsonArray r = a.get(i).getAsJsonArray();
            out[i] = new double[r.size()];
            for (int j = 0; j < out[i].length; j++) out[i][j] = r.get(j).getAsDouble();
        }
        return out;
    }

    private static void load() {
        if (scenes != null) return;
        scenes = read("szenen");
        models = read("modelle");
    }

    private static JsonObject read(String name) {
        try (InputStream in = SceneData.class.getResourceAsStream("/spezial/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Kamera zur Zeit t: {x, y, z, Blickziel x, y, z}; der Bildwinkel wird über den Abstand ausgeglichen (Spieler haben ihr eigenes FOV). */
    double[] path(double t) {
        double[] v = new double[8];
        int i = 0;
        while (i < cam.length - 2 && t > cam[i + 1][0]) i++;
        double[] a = cam[Math.max(0, i - 1)], b = cam[i], c = cam[i + 1], d = cam[Math.min(cam.length - 1, i + 2)];
        double dt = c[0] - b[0], u = Math.max(0, Math.min(1, (t - b[0]) / dt)), u2 = u * u, u3 = u2 * u;
        for (int k = 1; k < 8; k++) {
            double m1 = a == b ? 0 : (c[k] - a[k]) / (c[0] - a[0]) * dt, m2 = c == d ? 0 : (d[k] - b[k]) / (d[0] - b[0]) * dt;
            v[k] = (2 * u3 - 3 * u2 + 1) * b[k] + (u3 - 2 * u2 + u) * m1 + (-2 * u3 + 3 * u2) * c[k] + (u3 - u2) * m2;
        }
        double f = Math.min(1.08, Math.tan(Math.toRadians(v[7] / 2)) / Math.tan(Math.toRadians(35)));
        return new double[]{v[4] + (v[1] - v[4]) * f, v[5] + (v[2] - v[5]) * f, v[6] + (v[3] - v[6]) * f, v[4], v[5], v[6]};
    }
}
