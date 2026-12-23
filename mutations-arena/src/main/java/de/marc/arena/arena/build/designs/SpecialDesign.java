package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Blocks;
import de.marc.arena.arena.build.Canvas;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * Special-Arena: seltene Arena mit eigenem Intro und Rundum-Kulisse. Die Blöcke stammen aus dem abgenommenen Entwurf
 * (tools/spezial, src/main/resources/spezial/&lt;id&gt;.bin); bewegte Teile und Himmel setzt SpecialScene.
 */
public final class SpecialDesign extends ArenaDesign {

    private final String id, name, text, icon, biome;
    private final long time;
    private final int radius, spawnRadius, voidDepth, minY, maxY;
    private final double spawnAngle, ringMin;

    private SpecialDesign(String id, String name, String text, String icon, String biome, long time, int radius, int spawnRadius,
                          double spawnAngle, int voidDepth, int minY, int maxY, double ringMin) {
        this.id = id; this.name = name; this.text = text; this.icon = icon; this.biome = biome; this.time = time;
        this.radius = radius; this.spawnRadius = spawnRadius; this.spawnAngle = spawnAngle; this.voidDepth = voidDepth;
        this.minY = minY; this.maxY = maxY; this.ringMin = ringMin;
    }

    public static List<ArenaDesign> all() {
        return List.of(
                new SpecialDesign("ereignishorizont", "Ereignishorizont", "Sternen-Ruine am Rand eines Schwarzen Lochs – der Rand bricht Stück für Stück weg",
                        "ENDER_EYE", "the_void", 18000, 26, 20, 90, 12, -3, 12, 4),
                new SpecialDesign("himmelswal", "Himmelswal", "Kampf auf dem Rücken eines gewaltigen Wals über dem Wolkenmeer",
                        "HEART_OF_THE_SEA", "cherry_grove", 12400, 26, 20, 90, 7, -3, 12, 4),
                new SpecialDesign("mitternachtsexpress", "Mitternachtsexpress", "Zwei Dampfzüge rasen durch die Nacht – kämpft auf den Dächern",
                        "MINECART", "snowy_plains", 18000, 27, 21, 73, 7, -5, 8, 10),
                new SpecialDesign("blutmond-kathedrale", "Blutmond-Kathedrale", "Zerfallene Kathedrale unter einem riesigen roten Mond",
                        "BELL", "crimson_forest", 18000, 28, 21, 90, 12, -3, 12, 4),
                new SpecialDesign("haende-des-titanen", "Hände des Titanen", "Ein Steinriese trägt euch in seinen Händen und schaut zu",
                        "PRISMARINE_CRYSTALS", "lush_caves", 12300, 26, 13, 0, 12, -3, 14, 4),
                new SpecialDesign("krakensturm", "Krakensturm", "Ein Riesenkrake hält ein Kriegsschiff über dem Strudel fest",
                        "NAUTILUS_SHELL", "deep_ocean", 18000, 32, 13, 0, 9, -3, 16, 8),
                new SpecialDesign("phoenixhorst", "Phönixhorst", "Ein Feuervogel bewacht sein Nest im Lavakrater – die Lava steigt über den Rand",
                        "BLAZE_POWDER", "basalt_deltas", 12600, 44, 19, 90, 7, -3, 12, 11),
                new SpecialDesign("weltenbaum", "Weltenbaum", "Baumscheibe in der Krone der Welt – der Rand verdorrt und bricht ab",
                        "CHERRY_SAPLING", "flower_forest", 13000, 33, 13, 11, 9, -3, 12, 10),
                new SpecialDesign("neonfall", "Neonfall", "Landeplattform vor dem Samurai-Titan",
                        "NETHER_STAR", "deep_dark", 18000, 32, 9, 0, 12, -9, 24, 8));
    }

    @Override public String id() { return id; }
    @Override public String displayName() { return name; }
    @Override public String description() { return text; }
    @Override public String icon() { return icon; }
    @Override public int playRadius() { return radius; }
    @Override public int spawnRadius() { return spawnRadius; }
    @Override public double spawnAngle() { return spawnAngle; }
    @Override public int voidDepth() { return voidDepth; }
    @Override public int minY() { return minY; }
    @Override public int maxY() { return maxY; }
    @Override public long time() { return time; }
    @Override public String biome() { return biome; }
    @Override public double ringMin() { return ringMin; }
    @Override public boolean special() { return true; }
    @Override public int spawnY() { return id.equals("phoenixhorst") || id.equals("weltenbaum") ? 1 : 0; }
    @Override public int baseY() { return 0; }
    @Override public int reach() { return 112; }

    @Override
    protected void build(Canvas c) {
        try (InputStream raw = SpecialDesign.class.getResourceAsStream("/spezial/" + id + ".bin")) {
            if (raw == null) throw new IOException("Bauplan fehlt: " + id);
            DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new GZIPInputStream(raw)));
            String[] pal = new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8).split("\n");
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
                int x = in.readShort(), y = in.readShort(), z = in.readShort();
                String s = pal[in.readShort()];
                c.set(x, y, z, s);
                // im Intro gehen die Lichter nacheinander an
                if ("true".equals(Blocks.prop(s, "lit"))) c.mark("licht", x, y, z);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        if (id.equals("ereignishorizont") || id.equals("mitternachtsexpress") || id.equals("blutmond-kathedrale")) fill(c);
        if (id.equals("krakensturm")) shipLight(c);
        if (id.equals("phoenixhorst")) nestLight(c);
        if (id.equals("weltenbaum")) treeLight(c);
        if (id.equals("neonfall")) neonLight(c);
    }

    /** Unsichtbares Licht über der Baumscheibe, am Stamm und an den Seitenästen. */
    private void treeLight(Canvas c) {
        for (int x = -75; x <= 75; x += 5)
            for (int z = -80; z <= 40; z += 5)
                for (int y = -12; y <= 48; y += 6)
                    if (c.isEmpty(x, y, z)) c.set(x, y, z, "light[level=" + (x * x + z * z < 36 * 36 && y < 12 ? 14 : 13) + "]");
    }

    /** Unsichtbares Licht im Nest, an den Brücken und an den Basaltnadeln. */
    private void nestLight(Canvas c) {
        for (int x = -65; x <= 65; x += 5)
            for (int z = -65; z <= 65; z += 5) {
                if (x * x + z * z > 66 * 66) continue;
                for (int y : new int[]{-3, 3, 9, 15}) if (c.isEmpty(x, y, z)) c.set(x, y, z, "light[level=" + (x * x + z * z < 34 * 34 ? 14 : 12) + "]");
            }
    }

    /** Unsichtbares Licht um das Schiff: auf den Decks, am Rumpf und an den Masten. */
    private void shipLight(Canvas c) {
        for (int x = -45; x <= 45; x += 5)
            for (int z = -30; z <= 30; z += 5)
                for (int y : new int[]{-10, -4, 2, 8, 14}) glow(c, x, y, z);
        for (int x : new int[]{-29, -21, -6, 2, 16, 24})
            for (int z : new int[]{-10, -4, 4, 10})
                for (int y = 20; y <= 44; y += 6) glow(c, x, y, z);
    }

    /** Unsichtbares Licht über der Landeplattform: überall gut zu sehen, unter Dächern etwas dunkler. */
    private void neonLight(Canvas c) {
        for (int x = -31; x <= 31; x += 4)
            for (int z = -25; z <= 25; z += 4)
                for (int y : new int[]{-5, 1, 6, 11}) if (c.isEmpty(x, y, z)) c.set(x, y, z, "light[level=" + (y < 0 ? 11 : 15) + "]");
    }

    private static void glow(Canvas c, int x, int y, int z) {
        if (c.isEmpty(x, y, z)) c.set(x, y, z, "light[level=15]");
    }

    /** Unsichtbares Fülllicht über dem Spielfeld, damit nachts alle etwas sehen. */
    private void fill(Canvas c) {
        int level = id.equals("ereignishorizont") ? 9 : id.equals("mitternachtsexpress") ? 9 : 12;
        for (int x = -24; x <= 24; x += 6)
            for (int z = -48; z <= 48; z += 6) {
                if (id.equals("ereignishorizont") && x * x + z * z > 27 * 27) continue;
                int y = 3;
                if (c.isEmpty(x, y, z)) { c.set(x, y, z, "light[level=" + level + "]"); c.mark("licht", x, y, z); }
            }
    }
}
