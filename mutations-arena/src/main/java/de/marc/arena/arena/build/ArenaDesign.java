package de.marc.arena.arena.build;

/**
 * Bauplan einer Arena (oder der Lobby). Rein, ohne Bukkit – wird im Spiel und im Offline-Renderer
 * (tools/arena-render) gleichermaßen benutzt.
 */
public abstract class ArenaDesign {

    public abstract String id();
    public abstract String displayName();
    public abstract String description();
    /** Material-Name des Menü-Symbols, z. B. "QUARTZ_PILLAR". */
    public abstract String icon();

    /** Radius des Spielfelds = Startradius des Feuerrings. */
    public int playRadius() { return 26; }
    /** Abstand der Startpunkte von der Mitte. */
    public int spawnRadius() { return playRadius() - 3; }
    /** Winkel (Grad, 0 = +x, gegen den Uhrzeigersinn von oben in Richtung +z) der Seite 0. */
    public double spawnAngle() { return 0; }
    /** Unterhalb center.y − voidDepth gilt ein Spieler als rausgefallen. */
    public int voidDepth() { return 25; }
    /** Relativer Höhenbereich, in dem gekämpft wird (für Erreichbarkeit, Ringpartikel). */
    public int minY() { return -6; }
    public int maxY() { return 12; }
    /** Bevorzugte Höhe der Startpunkte. */
    public int spawnY() { return 0; }

    /** Kleinster Radius des Feuerrings. */
    public double ringMin() { return 4.0; }
    /** Special-Arena: selten, mit eigenem Intro, nie in der Rotation oder Arena-Wahl. */
    public boolean special() { return false; }
    /** Welthöhe von y = 0. Special-Arenen liegen tiefer, damit ihr Himmel unter der Wolkenschicht bleibt. */
    public int baseY() { return 100; }
    /** So weit reicht der Bau von der Mitte (für geladene Chunks, Biom, Aufräumen). */
    public int reach() { return 58; }

    /** Spielerzeit (Ticks, 0..24000). */
    public long time() { return 6000; }
    /** "clear" oder "downfall". */
    public String weather() { return "clear"; }
    /** Biom (Schlüssel ohne Namensraum) für Himmel, Nebel, Gras- und Wasserfarbe. */
    public String biome() { return "plains"; }
    /** Himmelsfarben für die Vorschaubilder (oben, unten). */
    public int[] skyColors() { return new int[]{0x6E9FE6, 0xC9DDF2}; }

    /** Hinweise für den Offline-Renderer (z. B. "xray" = Wasser ausblenden). */
    public String renderHints() { return ""; }

    /** Seed für alle Zufallsentscheidungen – Arenen sind damit bei jedem Bau identisch. */
    public long seed() { return id().hashCode() * 31L + 17; }

    /** Zeichnet die Arena auf die Leinwand. */
    protected abstract void build(Canvas c);

    /** Baut den Plan vollständig (inkl. Abschluss-Durchgang und Erreichbarkeits-Analyse). */
    public final BuiltArena create() {
        Canvas c = new Canvas(seed());
        build(c);
        c.finish();
        return BuiltArena.of(this, c);
    }
}
