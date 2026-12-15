package de.marc.arena.game.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

/**
 * Glyphen-Tabelle des Resource Packs ({@code pack-glyphs.json}, siehe docs/PACK-CONTRACT.md Abschnitt 3).
 * Fehlende Namen sind erlaubt: dann liefert die Tabelle leere Strings / Breite 0, und der Aufrufer lässt das
 * Element einfach weg.
 */
public final class Glyphs {

    /** Ein Bild-Glyph: Zeichen und Vorschub (Bildbreite + 1). */
    public record Glyph(String chars, int advance) {}

    /** Ein versetztes Alphabet (Text auf einer festen Zeile). */
    public static final class Line {
        final Map<Integer, String> map = new HashMap<>();
        final Map<Integer, Integer> width = new HashMap<>();
        int defaultWidth = 6;

        /** Übersetzt Text in die Zeichen dieser Zeile (unbekannte Zeichen fallen weg). */
        public String translate(String text) {
            StringBuilder sb = new StringBuilder();
            text.codePoints().forEach(cp -> {
                String c = map.get(cp);
                if (c == null && Character.isLetter(cp)) c = map.get(Character.toUpperCase(cp));
                if (c != null) sb.append(c);
                else if (cp == ' ') sb.append(' ');
            });
            return sb.toString();
        }

        /** Sichtbare Breite (Summe der Vorschübe) des übersetzten Texts. */
        public int width(String text) {
            int[] w = {0};
            text.codePoints().forEach(cp -> {
                if (map.containsKey(cp)) w[0] += width.getOrDefault(cp, defaultWidth);
                else if (Character.isLetter(cp) && map.containsKey(Character.toUpperCase(cp)))
                    w[0] += width.getOrDefault(Character.toUpperCase(cp), defaultWidth);
                else if (cp == ' ') w[0] += width.getOrDefault((int) ' ', 4);
            });
            return w[0];
        }

        public boolean supports(int codePoint) { return map.containsKey(codePoint); }
    }

    private static final Glyphs EMPTY = new Glyphs();

    private final TreeMap<Integer, String> space = new TreeMap<>();
    private final Map<String, Glyph> glyphs = new HashMap<>();
    private final Map<String, Line> lines = new HashMap<>();
    private final Map<String, String> icons = new HashMap<>();
    private final Map<String, JsonElement> layout = new HashMap<>();
    private boolean loaded;

    private Glyphs() {}

    public static Glyphs empty() { return EMPTY; }

    /** Liest die Tabelle aus einem Stream; bei Fehlern eine leere Tabelle. */
    public static Glyphs load(InputStream in, Logger log) {
        if (in == null) return EMPTY;
        try (InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            Glyphs g = new Glyphs();
            JsonObject sp = obj(root, "space");
            if (sp != null) for (var e : sp.entrySet()) {
                try { g.space.put(Integer.parseInt(e.getKey().trim()), e.getValue().getAsString()); } catch (Exception ignored) {}
            }
            JsonObject gl = obj(root, "glyphs");
            if (gl != null) for (var e : gl.entrySet()) {
                try {
                    JsonObject o = e.getValue().getAsJsonObject();
                    g.glyphs.put(e.getKey(), new Glyph(o.get("char").getAsString(), o.has("advance") ? o.get("advance").getAsInt() : 0));
                } catch (Exception ignored) {}
            }
            JsonObject li = obj(root, "lines");
            if (li != null) for (var e : li.entrySet()) {
                try {
                    JsonObject o = e.getValue().getAsJsonObject();
                    Line line = new Line();
                    JsonObject map = obj(o, "map");
                    if (map != null) for (var m : map.entrySet()) {
                        if (m.getKey().isEmpty()) continue;
                        line.map.put(m.getKey().codePointAt(0), m.getValue().getAsString());
                    }
                    JsonObject width = obj(o, "width");
                    if (width != null) for (var m : width.entrySet()) {
                        if (m.getKey().isEmpty()) continue;
                        line.width.put(m.getKey().codePointAt(0), m.getValue().getAsInt());
                    }
                    if (o.has("default_width")) line.defaultWidth = o.get("default_width").getAsInt();
                    g.lines.put(e.getKey(), line);
                } catch (Exception ignored) {}
            }
            JsonObject ic = obj(root, "icons");
            if (ic != null) for (var e : ic.entrySet()) {
                try {
                    JsonElement v = e.getValue();
                    String c = v.isJsonObject() ? v.getAsJsonObject().get("char").getAsString() : v.getAsString();
                    g.icons.put(e.getKey(), c);
                } catch (Exception ignored) {}
            }
            JsonObject la = obj(root, "layout");
            if (la != null) for (var e : la.entrySet()) g.layout.put(e.getKey(), e.getValue());
            g.loaded = !g.glyphs.isEmpty();
            return g;
        } catch (Exception e) {
            if (log != null) log.warning("pack-glyphs.json konnte nicht gelesen werden: " + e.getMessage());
            return EMPTY;
        }
    }

    private static JsonObject obj(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }

    public boolean loaded() { return loaded; }

    public int glyphCount() { return glyphs.size(); }

    // ------------------------------------------------------------------ Abfragen

    public boolean has(String name) { return name != null && glyphs.containsKey(name); }

    public Glyph glyph(String name) { return name == null ? null : glyphs.get(name); }

    /** Erster vorhandener Name aus der Liste (z. B. animierte Variante, sonst Standard). */
    public String first(String... names) {
        for (String n : names) if (has(n)) return n;
        return null;
    }

    public String icon(String material) { return material == null ? null : icons.get(material); }

    public Line line(String name) { return lines.get(name); }

    public int layoutInt(String key, int def) {
        JsonElement e = layout.get(key);
        try { return e != null && e.isJsonPrimitive() ? e.getAsInt() : def; } catch (Exception ex) { return def; }
    }

    public List<Integer> layoutList(String key) {
        JsonElement e = layout.get(key);
        if (e == null || !e.isJsonArray()) return Collections.emptyList();
        List<Integer> out = new ArrayList<>();
        JsonArray a = e.getAsJsonArray();
        for (JsonElement x : a) { try { out.add(x.getAsInt()); } catch (Exception ignored) {} }
        return out;
    }

    public int layoutListInt(String key, int index, int def) {
        List<Integer> l = layoutList(key);
        return index >= 0 && index < l.size() ? l.get(index) : def;
    }

    public boolean hasLayout(String key) { return layout.containsKey(key); }

    /** Abstand beliebiger Breite aus den vorhandenen Leerzeichen-Glyphen (Zweierpotenzen). */
    public String space(int px) {
        if (px == 0 || space.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int rest = px;
        int guard = 0;
        while (rest != 0 && guard++ < 64) {
            Integer key;
            if (rest > 0) {
                key = space.floorKey(rest);
                if (key == null || key <= 0) break;
            } else {
                key = space.ceilingKey(rest);
                if (key == null || key >= 0) break;
            }
            sb.append(space.get(key));
            rest -= key;
        }
        return sb.toString();
    }
}
