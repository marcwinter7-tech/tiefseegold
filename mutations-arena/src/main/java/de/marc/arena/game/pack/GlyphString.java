package de.marc.arena.game.pack;

/**
 * Baut einen Glyphen-String mit Cursor-Verfolgung (Menütitel, Actionbar, Title).
 * Alle x-Angaben sind absolut relativ zum Ursprung (Menü: linker GUI-Rand nach der −8-Verschiebung,
 * Actionbar/Title: Bildschirmmitte, wenn mit {@link #buildCentered()} abgeschlossen).
 * Fehlende Glyphen werden ohne Fehler übersprungen.
 */
public final class GlyphString {

    private final Glyphs g;
    private final StringBuilder sb = new StringBuilder();
    private int cursor;
    private int start;

    public GlyphString(Glyphs g) { this.g = g; }

    /** Menütitel: beginnt mit §f und verschiebt um −8 (Titel-Ursprung liegt bei GUI-x 8). */
    public static GlyphString menuTitle(Glyphs g) {
        GlyphString s = new GlyphString(g);
        s.sb.append("§f");
        s.cursor = 8;
        s.start = 8;
        s.moveTo(0);
        return s;
    }

    public int cursor() { return cursor; }

    public GlyphString moveTo(int x) {
        if (x != cursor) {
            sb.append(g.space(x - cursor));
            cursor = x;
        }
        return this;
    }

    public GlyphString shift(int dx) { return moveTo(cursor + dx); }

    /** Setzt einen Glyph mit linker Kante bei x. */
    public GlyphString glyph(String name, int x) {
        Glyphs.Glyph gl = g.glyph(name);
        if (gl == null) return this;
        moveTo(x);
        sb.append(gl.chars());
        cursor += gl.advance();
        return this;
    }

    /** Setzt einen Glyph mittig um cx. */
    public GlyphString glyphCentered(String name, int cx) {
        Glyphs.Glyph gl = g.glyph(name);
        if (gl == null) return this;
        return glyph(name, cx - gl.width() / 2);
    }

    /** Setzt einen Glyph an seine Standardposition (layout-Schlüssel, sonst x aus der Tabelle, sonst def). */
    public GlyphString glyphAt(String name, String layoutKey, int def) {
        return glyph(name, g.pos(name, layoutKey, def));
    }

    public int width(String name) {
        Glyphs.Glyph gl = g.glyph(name);
        return gl == null ? 0 : gl.width();
    }

    public int advance(String name) {
        Glyphs.Glyph gl = g.glyph(name);
        return gl == null ? 0 : gl.advance();
    }

    /** Beliebige Zeichen mit bekanntem Vorschub (z. B. Item-Symbol aus {@code icons}). */
    public GlyphString raw(String chars, int advance, int x) {
        if (chars == null || chars.isEmpty()) return this;
        moveTo(x);
        sb.append(chars);
        cursor += advance;
        return this;
    }

    /** Legacy-Farbcode (z. B. "§6"); danach wieder {@link #white()} vor Bild-Glyphen. */
    public GlyphString color(String legacy) {
        if (legacy != null) sb.append(legacy);
        return this;
    }

    public GlyphString white() { sb.append("§f"); return this; }

    /** Text auf einer versetzten Zeile, linksbündig bei x. Gibt die Breite zurück. */
    public int text(String lineName, String text, int x) {
        Glyphs.Line line = g.line(lineName);
        if (line == null || text == null || text.isEmpty()) return 0;
        String t = line.translate(text);
        int w = line.width(text);
        moveTo(x);
        // Leerzeichen sind in der Standardschrift 4 px breit – die Breitenrechnung nimmt das an.
        sb.append(t);
        cursor += w;
        return w;
    }

    /** Text auf einer versetzten Zeile, zentriert um cx. */
    public int textCentered(String lineName, String text, int cx) {
        Glyphs.Line line = g.line(lineName);
        if (line == null || text == null || text.isEmpty()) return 0;
        int w = line.width(text);
        return text(lineName, text, cx - w / 2);
    }

    /** Text rechtsbündig mit rechter Kante bei rx. */
    public int textRight(String lineName, String text, int rx) {
        Glyphs.Line line = g.line(lineName);
        if (line == null || text == null || text.isEmpty()) return 0;
        int w = line.width(text);
        return text(lineName, text, rx - w);
    }

    public String build() { return sb.toString(); }

    /**
     * Schließt mit Rückkehr zum Start ab (Netto-Vorschub 0). Zentriert dargestellter Text (Actionbar/Title)
     * beginnt dann genau in der Bildschirmmitte, d. h. alle x-Angaben sind relativ zur Mitte.
     */
    public String buildCentered() {
        moveTo(start);
        return sb.toString();
    }

    public boolean isEmpty() { return sb.length() <= 2; }
}
