package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Neon-Stadt: eine Cyberpunk-Metropole bei Nacht (Vorschau, noch nicht im Spiel). In der Mitte der
 * Holo-Kern (Turm, über dem ein holografischer Globus mit Ringen schwebt), rundherum Promenade, Hochbahn,
 * Nachtmarkt (Osten), Pixelpalast (Westen), Mega-Turm (Norden), Metro-Tor (Süden), ein Ring aus
 * Hochhäusern mit Himmelsbrücken und eine Skyline, die aus der Tiefe aufragt. Bewegte Effekte
 * (Fluggleiter, Bahn, Holo-Koi, Luftschiff, Suchscheinwerfer, Werbe-Hologramme) kommen über Markierungen.
 */
public final class NeonCity extends ArenaDesign {

    @Override public String id() { return "neonstadt"; }
    @Override public String displayName() { return "Neon-Stadt"; }
    @Override public String description() { return "Cyberpunk-Metropole bei Nacht – Holo-Kern, Hochbahn, Nachtmarkt, Pixelpalast."; }
    @Override public String icon() { return "SEA_LANTERN"; }
    @Override public int playRadius() { return 60; }
    @Override public long time() { return 18000; }
    @Override public String weather() { return "downfall"; }
    @Override public String biome() { return "plains"; }
    @Override public int[] skyColors() { return new int[]{0x05030F, 0x1A0B2E}; }

    static final int R_PLATFORM = 74, R_TRACK = 26, Y_TRACK = 12;

    /** Leucht-Farben (Neon) und passende Glasfarbe. */
    static final String[][] NEON = {
            {"sea_lantern", "cyan_stained_glass", "light_blue_stained_glass_pane"},
            {"pearlescent_froglight", "magenta_stained_glass", "magenta_stained_glass_pane"},
            {"verdant_froglight", "lime_stained_glass", "lime_stained_glass_pane"},
            {"ochre_froglight", "yellow_stained_glass", "yellow_stained_glass_pane"},
            {"shroomlight", "orange_stained_glass", "orange_stained_glass_pane"},
    };
    static final String[] FRAME = {"black_concrete", "gray_concrete", "polished_deepslate", "deepslate_tiles", "smooth_basalt", "polished_blackstone"};
    static final String[] DARK_GLASS = {"black_stained_glass", "gray_stained_glass", "blue_stained_glass", "tinted_glass", "purple_stained_glass"};

    private Random rnd;
    private final List<int[]> footprints = new ArrayList<>();   // x1,z1,x2,z2 belegter Flächen

    @Override
    protected void build(Canvas c) {
        rnd = new Random(seed());
        platform(c);
        plaza(c);
        holoCore(c);
        promenade(c);
        monorail(c);
        megaTower(c);
        nightMarket(c);
        arcade(c);
        metroGate(c);
        towerRing(c);
        skyline(c);
        c.mark("spawn", 0, 0, 13);
    }

    static double dist(double x, double z) { return Math.sqrt(x * x + z * z); }

    private boolean free(int x1, int z1, int x2, int z2) {
        for (int[] f : footprints)
            if (x1 <= f[2] + 2 && x2 >= f[0] - 2 && z1 <= f[3] + 2 && z2 >= f[1] - 2) return false;
        return true;
    }

    // ------------------------------------------------------------------ Plattform

    private void platform(Canvas c) {
        for (int x = -R_PLATFORM; x <= R_PLATFORM; x++)
            for (int z = -R_PLATFORM; z <= R_PLATFORM; z++) {
                double d = dist(x, z);
                if (d > R_PLATFORM + 0.4) continue;
                String top;
                if (d > R_PLATFORM - 1.2) top = "polished_blackstone_bricks";
                else if (d > 40) {   // Straßenebene: Asphalt mit Fahrbahnmarkierung
                    double a = Math.atan2(z, x);
                    boolean lane = Math.abs(d - 40.5) < 0.5 && ((int) Math.floor(a * 30) & 1) == 0;
                    top = lane ? "yellow_concrete" : ((x * 7 + z * 13) & 7) == 0 ? "black_concrete_powder" : "black_concrete";
                } else top = ((x + z) & 1) == 0 ? "polished_blackstone" : "polished_deepslate";
                c.set(x, 0 - 1, z, top);
                c.set(x, -2, z, "deepslate_tiles");
                if (d > R_PLATFORM - 4) for (int y = -6; y <= -3; y++) c.set(x, y, z, y == -4 && ((x + z) % 5 == 0) ? "sea_lantern" : "polished_deepslate");
            }
        // Geländer am Rand: Glas + Neonpfosten
        for (double a = 0; a < Math.PI * 2; a += 0.012) {
            int x = (int) Math.round(Math.cos(a) * (R_PLATFORM - 0.5)), z = (int) Math.round(Math.sin(a) * (R_PLATFORM - 0.5));
            c.set(x, 0, z, "black_stained_glass_pane");
        }
        for (int k = 0; k < 72; k++) {
            double a = k * Math.PI * 2 / 72;
            int x = (int) Math.round(Math.cos(a) * (R_PLATFORM - 0.5)), z = (int) Math.round(Math.sin(a) * (R_PLATFORM - 0.5));
            c.set(x, 0, z, "polished_blackstone_wall");
            c.set(x, 1, z, k % 2 == 0 ? "sea_lantern" : "pearlescent_froglight");
        }
        // Kabel und Lichter unter der Plattform
        for (int k = 0; k < 40; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 8 + rnd.nextDouble() * (R_PLATFORM - 12);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            int len = 2 + rnd.nextInt(6);
            for (int y = -3; y > -3 - len; y--) c.set(x, y, z, "iron_chain");
            c.set(x, -3 - len, z, rnd.nextBoolean() ? "sea_lantern" : "pearlescent_froglight");
        }
    }

    // ------------------------------------------------------------------ Platz

    private void plaza(Canvas c) {
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                double d = dist(x, z), a = Math.atan2(z, x);
                if (d > 22.4) continue;
                String f;
                if (Math.abs(d - 9) < 0.5 || Math.abs(d - 16) < 0.5) f = "sea_lantern";
                else if (Math.abs(d - 21.5) < 0.5) f = "pearlescent_froglight";
                else if (d > 9 && d < 21 && Math.abs(Math.sin(a * 4)) < 0.06) f = "pearlescent_froglight";
                else if (d > 16) f = ((int) Math.floor(a * 18 / Math.PI) & 1) == 0 ? "black_concrete" : "gray_concrete";
                else f = ((x + z) & 1) == 0 ? "black_concrete" : "polished_blackstone";
                c.set(x, -1, z, f);
            }
        // Bänke, Holo-Säulen, Automaten
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * 12.5), z = (int) Math.round(Math.sin(a) * 12.5);
            if (Math.abs(x) < 3 && z > 0) continue;   // Weg zum Spawn
            holoPillar(c, x, z, k);
        }
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 18.5), z = (int) Math.round(Math.sin(a) * 18.5);
            vending(c, x, z, k);
        }
    }

    /** Holo-Säule: schwarzer Sockel, leuchtender Kern, darüber schwebt ein Hologramm (Markierung). */
    private void holoPillar(Canvas c, int x, int z, int k) {
        String[] n = NEON[k % NEON.length];
        c.set(x, 0, z, "polished_blackstone_bricks");
        c.set(x, 1, z, n[0]);
        c.set(x, 2, z, n[1]);
        c.set(x, 3, z, "end_rod[facing=up]");
        c.mark("holo_small", x, 4, z);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) c.set(x + d[0], 0, z + d[1], stairs("polished_blackstone_brick_stairs", d[0] > 0 ? "west" : d[0] < 0 ? "east" : d[1] > 0 ? "north" : "south", false));
    }

    /** Getränkeautomat: Metallgehäuse mit leuchtender Scheibe. */
    private void vending(Canvas c, int x, int z, int k) {
        String[] n = NEON[(k + 2) % NEON.length];
        c.set(x, 0, z, "iron_block");
        c.set(x, 1, z, n[0]);
        c.set(x, 2, z, "smooth_stone_slab[type=bottom]");
        c.set(x + 1, 0, z, "cauldron");
        c.mark("vending", x, 1, z);
    }

    // ------------------------------------------------------------------ Holo-Kern (Mitte)

    private void holoCore(Canvas c) {
        // gestufter Sockel
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                double d = dist(x, z);
                if (d > 6.4) continue;
                c.set(x, 0, z, d > 5.5 ? "polished_blackstone_brick_slab[type=bottom]" : d > 4.6 ? "pearlescent_froglight" : "polished_blackstone_bricks");
                if (d <= 4.6) c.set(x, 1, z, d > 3.6 ? "polished_blackstone_brick_slab[type=bottom]" : d > 2.6 ? "sea_lantern" : "black_concrete");
            }
        // Glas-Säule mit Lichtringen
        for (int y = 2; y <= 26; y++) {
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) {
                    boolean core = x == 0 && z == 0;
                    c.set(x, y, z, core ? (y % 3 == 0 ? "sea_lantern" : "end_rod[facing=up]") : (Math.abs(x) + Math.abs(z) == 2 ? "black_concrete" : "cyan_stained_glass"));
                }
            if (y % 6 == 2) for (int[] d : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) c.set(d[0], y, d[1], "pearlescent_froglight");
        }
        // vier schräge Streben vom Sockel zur Krone
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4;
            for (int y = 1; y <= 22; y++) {
                double r = 5.2 - y * 0.16;
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                c.set(x, y, z, y % 5 == 0 ? "sea_lantern" : "polished_blackstone_wall");
            }
        }
        // Krone
        for (double a = 0; a < Math.PI * 2; a += 0.1) {
            int x = (int) Math.round(Math.cos(a) * 3), z = (int) Math.round(Math.sin(a) * 3);
            c.set(x, 27, z, "polished_blackstone_brick_slab[type=bottom]");
            c.set(x, 26, z, "pearlescent_froglight");
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            c.set((int) Math.round(Math.cos(a) * 3), 28, (int) Math.round(Math.sin(a) * 3), "end_rod[facing=up]");
        }
        c.mark("holo_core", 0, 36, 0);
    }

    // ------------------------------------------------------------------ Promenade

    private void promenade(Canvas c) {
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI * 2 / 24;
            int x = (int) Math.round(Math.cos(a) * 21), z = (int) Math.round(Math.sin(a) * 21);
            if (Math.abs(x) <= 2 && z > 0) continue;
            neonLamp(c, x, z, k);
        }
    }

    /** Straßenlaterne: dünner Mast, oben ein Neonband und ein Licht. */
    private void neonLamp(Canvas c, int x, int z, int k) {
        String[] n = NEON[k % 2 == 0 ? 0 : 1];
        for (int y = 0; y <= 4; y++) c.set(x, y, z, "polished_blackstone_wall");
        c.set(x, 5, z, n[0]);
        c.set(x, 6, z, "end_rod[facing=up]");
    }

    // ------------------------------------------------------------------ Hochbahn

    private void monorail(Canvas c) {
        for (double a = 0; a < Math.PI * 2; a += 0.004) {
            for (double r = R_TRACK - 1; r <= R_TRACK + 1; r += 0.5) {
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                boolean edge = r == R_TRACK - 1 || r == R_TRACK + 1;
                c.set(x, Y_TRACK, z, edge ? "polished_deepslate_slab[type=bottom]" : "smooth_stone");
                c.set(x, Y_TRACK - 1, z, edge && (int) (a * 200) % 9 == 0 ? (r < R_TRACK ? "sea_lantern" : "pearlescent_froglight") : "polished_deepslate");
            }
        }
        for (int k = 0; k < 18; k++) {
            double a = k * Math.PI * 2 / 18 + 0.09;
            int x = (int) Math.round(Math.cos(a) * R_TRACK), z = (int) Math.round(Math.sin(a) * R_TRACK);
            for (int y = 0; y < Y_TRACK - 1; y++)
                for (int dx = 0; dx <= 1; dx++)
                    for (int dz = 0; dz <= 1; dz++)
                        c.set(x + dx, y, z + dz, y % 4 == 1 && dx == 0 && dz == 0 ? "sea_lantern" : "gray_concrete");
            c.set(x, Y_TRACK - 2, z - 1, "polished_deepslate_stairs[facing=south,half=top]");
        }
        c.mark("train_ring", 0, Y_TRACK + 1, 0);
    }

    // ------------------------------------------------------------------ Hochhäuser

    /**
     * Hochhaus mit Fensterraster, Rücksprüngen, Neon-Kanten, Dachaufbauten. theme = Neonfarbe.
     * shell = nur Fassade (für die ferne Skyline).
     */
    private void tower(Canvas c, int cx, int cz, int w, int d, int base, int h, int theme, boolean shell) {
        String frame = FRAME[rnd.nextInt(FRAME.length)];
        String dark = DARK_GLASS[rnd.nextInt(DARK_GLASS.length)];
        String[] n = NEON[theme % NEON.length];
        String lit = rnd.nextBoolean() ? "ochre_froglight" : n[0];
        int s1 = h > 40 ? (int) (h * (0.5 + rnd.nextDouble() * 0.15)) : Integer.MAX_VALUE;
        int s2 = h > 70 ? (int) (h * 0.82) : Integer.MAX_VALUE;
        int hw = w / 2, hd = d / 2;
        int bandEvery = 3 + rnd.nextInt(3);
        for (int y = base; y <= h; y++) {
            int shrink = y >= s2 ? 4 : y >= s1 ? 2 : 0;
            int x1 = cx - hw + shrink, x2 = cx + hw - shrink, z1 = cz - hd + shrink, z2 = cz + hd - shrink;
            if (x2 - x1 < 3 || z2 - z1 < 3) break;
            boolean floorBand = (y - base) % 3 == 0;
            boolean neonBand = y > 2 && (y - base) % (bandEvery * 3) == 0;
            for (int x = x1; x <= x2; x++)
                for (int z = z1; z <= z2; z++) {
                    boolean edgeX = x == x1 || x == x2, edgeZ = z == z1 || z == z2;
                    if (!edgeX && !edgeZ) {
                        if (!shell && floorBand && (y == s1 || y == s2 || y == h)) c.set(x, y, z, frame);   // Decken an Rücksprüngen/Dach
                        continue;
                    }
                    String b;
                    if (edgeX && edgeZ) b = n[0];                                  // leuchtende Kante
                    else if (neonBand) b = n[1];
                    else if (floorBand) b = frame;
                    else {
                        int along = edgeX ? z : x;
                        if (Math.floorMod(along, 3) == 0) b = frame;               // Fenster-Pfosten
                        else b = rnd.nextDouble() < 0.28 ? lit : dark;
                    }
                    c.set(x, y, z, b);
                }
        }
        // Dach
        int shrinkTop = h >= s2 ? 4 : h >= s1 ? 2 : 0;
        int x1 = cx - hw + shrinkTop, x2 = cx + hw - shrinkTop, z1 = cz - hd + shrinkTop, z2 = cz + hd - shrinkTop;
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                c.set(x, h + 1, z, edge ? "polished_blackstone_wall" : "gray_concrete");
            }
        int roof = h + 2;
        if (!shell) {
            for (int k = 0; k < 2 + rnd.nextInt(3); k++) {   // Klimageräte
                int x = x1 + 1 + rnd.nextInt(Math.max(1, x2 - x1 - 2)), z = z1 + 1 + rnd.nextInt(Math.max(1, z2 - z1 - 2));
                c.set(x, roof - 1, z, "iron_block");
                c.set(x, roof, z, "iron_trapdoor[half=bottom]");
            }
        }
        int ax = (x1 + x2) / 2, az = (z1 + z2) / 2;
        int ant = 4 + rnd.nextInt(10);
        for (int y = roof - 1; y < roof - 1 + ant; y++) c.set(ax, y, az, y % 4 == 0 ? "iron_block" : "lightning_rod[facing=up]");
        c.set(ax, roof - 1 + ant, az, "end_rod[facing=up]");
        c.mark("beacon", ax, roof + ant, az);
        if (rnd.nextDouble() < 0.35) c.mark("searchlight", ax + 1, roof, az);
        // Werbefläche zur Mitte hin
        if (!shell && h > 24 && rnd.nextDouble() < 0.7) {
            double toC = Math.atan2(-cz, -cx);
            int fx, fz;
            String face;
            if (Math.abs(Math.cos(toC)) > Math.abs(Math.sin(toC))) {
                fx = Math.cos(toC) > 0 ? cx + hw + 1 : cx - hw - 1; fz = cz; face = Math.cos(toC) > 0 ? "e" : "w";
            } else {
                fz = Math.sin(toC) > 0 ? cz + hd + 1 : cz - hd - 1; fx = cx; face = Math.sin(toC) > 0 ? "s" : "n";
            }
            c.mark("ad_" + face, fx, Math.min(s1 - 6, h - 8) > 10 ? Math.min(s1 - 6, h - 8) : h / 2, fz);
        }
        footprints.add(new int[]{cx - hw, cz - hd, cx + hw, cz + hd});
    }

    /** Ladenfront zur Mitte hin: große Scheibe, Neonrahmen, Markise, Schild darüber. */
    private void storefront(Canvas c, int cx, int cz, int w, int d, int theme) {
        String[] n = NEON[(theme + 1) % NEON.length];
        double toC = Math.atan2(-cz, -cx);
        boolean alongX = Math.abs(Math.sin(toC)) > Math.abs(Math.cos(toC));   // Front liegt an einer z-Seite
        int hw = w / 2, hd = d / 2;
        int fz = Math.sin(toC) > 0 ? cz + hd : cz - hd, fx = Math.cos(toC) > 0 ? cx + hw : cx - hw;
        int out = alongX ? (Math.sin(toC) > 0 ? 1 : -1) : (Math.cos(toC) > 0 ? 1 : -1);
        for (int i = -hw + 1; i <= hw - 1 && alongX; i++) {
            for (int y = 0; y <= 2; y++) c.set(cx + i, y, fz, Math.abs(i) == hw - 1 ? n[0] : y == 2 ? n[1] : "light_blue_stained_glass");
            c.set(cx + i, 3, fz + out, n[0]);
            c.set(cx + i, 3, fz + 2 * out, i % 2 == 0 ? n[1] : "black_concrete");
        }
        for (int i = -hd + 1; i <= hd - 1 && !alongX; i++) {
            for (int y = 0; y <= 2; y++) c.set(fx, y, cz + i, Math.abs(i) == hd - 1 ? n[0] : y == 2 ? n[1] : "light_blue_stained_glass");
            c.set(fx + out, 3, cz + i, n[0]);
            c.set(fx + 2 * out, 3, cz + i, i % 2 == 0 ? n[1] : "black_concrete");
        }
        if (alongX) { c.clear(cx, 0, fz); c.clear(cx, 1, fz); c.mark("shopsign", cx, 5, fz + 2 * out); }
        else { c.clear(fx, 0, cz); c.clear(fx, 1, cz); c.mark("shopsign", fx + 2 * out, 5, cz); }
    }

    private void skyBridge(Canvas c, int x1, int z1, int x2, int z2, int y) {
        int steps = (int) Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / Math.max(1, steps), z = z1 + (z2 - z1) * i / Math.max(1, steps);
            for (int dy = 0; dy <= 3; dy++)
                for (int o = -1; o <= 1; o++) {
                    int px = Math.abs(x2 - x1) >= Math.abs(z2 - z1) ? x : x + o, pz = Math.abs(x2 - x1) >= Math.abs(z2 - z1) ? z + o : z;
                    boolean side = o != 0;
                    if (dy == 0) c.set(px, y, pz, side ? "sea_lantern" : "black_concrete");
                    else if (dy == 3) c.set(px, y + 3, pz, "light_blue_stained_glass");
                    else if (side) c.set(px, y + dy, pz, "light_blue_stained_glass");
                }
        }
    }

    private void megaTower(Canvas c) {
        tower(c, 0, -46, 18, 18, 0, 108, 1, false);
        // Eingangshalle zur Plaza: Glasvordach mit Neon
        for (int x = -8; x <= 8; x++)
            for (int z = -37; z <= -33; z++) {
                c.set(x, 6, z, Math.abs(x) == 8 || z == -33 ? "pearlescent_froglight" : "magenta_stained_glass");
                if ((x == -8 || x == 8) && z == -33) for (int y = 0; y < 6; y++) c.set(x, y, z, "polished_blackstone_wall");
            }
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 4; y++) c.clear(x, y, -37);
        c.mark("sign_mega", 0, 30, -36);
    }

    private void nightMarket(Canvas c) {
        int[][] stalls = {{30, -8}, {36, -8}, {30, 0}, {36, 0}, {30, 8}, {36, 8}, {42, -4}, {42, 4}};
        int i = 0;
        for (int[] s : stalls) {
            String[] n = NEON[i % NEON.length];
            String wool = new String[]{"magenta_wool", "cyan_wool", "yellow_wool", "lime_wool", "orange_wool"}[i % 5];
            int x = s[0], z = s[1];
            for (int dx = -1; dx <= 1; dx++) c.set(x + dx, 0, z - 1, "smooth_stone_slab[type=top]");
            c.set(x - 2, 0, z - 1, "campfire[lit=true,signal_fire=false]");
            for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 1}, {2, 1}}) for (int y = 0; y <= 2; y++) c.set(x + p[0], y, z + p[1], "dark_oak_fence");
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 1; dz++) c.set(x + dx, 3, z + dz, dz == -2 ? n[0] : wool);
            c.set(x, 2, z - 2, "lantern[hanging=true]");
            c.mark("stall", x, 4, z - 2);
            // Hocker
            c.set(x - 1, 0, z - 3, "dark_oak_slab[type=bottom]");
            c.set(x + 1, 0, z - 3, "dark_oak_slab[type=bottom]");
            i++;
        }
        // Lichterketten über dem Markt
        for (int z = -12; z <= 12; z += 6)
            for (int x = 28; x <= 44; x++) c.set(x, 6, z, x % 3 == 0 ? "pearlescent_froglight" : "iron_chain[axis=x]");
        for (int z = -12; z <= 12; z += 6) for (int y = 0; y <= 6; y++) { c.set(27, y, z, "polished_blackstone_wall"); c.set(45, y, z, "polished_blackstone_wall"); }
        c.mark("shop", 33, 0, -4);
        c.mark("sign_market", 36, 9, 0);
        footprints.add(new int[]{27, -13, 45, 13});
    }

    private void arcade(Canvas c) {
        int x1 = -46, x2 = -30, z1 = -9, z2 = 9, h = 16;
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                for (int y = 0; y <= h; y++) {
                    boolean wall = x == x1 || x == x2 || z == z1 || z == z2;
                    if (y == h) { c.set(x, y, z, "black_concrete"); continue; }
                    if (!wall) { if (y == 0) c.set(x, -1, z, ((x + z) & 1) == 0 ? "pearlescent_froglight" : "sea_lantern"); continue; }
                    boolean corner = (x == x1 || x == x2) && (z == z1 || z == z2);
                    String b = corner ? "pearlescent_froglight" : y % 5 == 0 ? "sea_lantern" : x == x2 ? (y < 12 ? "magenta_stained_glass" : "black_concrete") : "black_concrete";
                    c.set(x, y, z, b);
                }
        for (int z = -3; z <= 3; z++) for (int y = 0; y <= 5; y++) c.clear(x2, y, z);
        // Spielautomaten innen
        for (int z = z1 + 2; z <= z2 - 2; z += 2)
            for (int x : new int[]{x1 + 2, x1 + 6}) {
                c.set(x, 0, z, "black_concrete");
                c.set(x, 1, z, z % 4 == 0 ? "lime_stained_glass" : "light_blue_stained_glass");
                c.set(x - 1, 1, z, "sea_lantern");
                c.set(x, 2, z, "black_concrete");
            }
        c.mark("sign_arcade", x2 + 1, 12, 0);
        c.mark("ruhm", -38, 0, 0);
        footprints.add(new int[]{x1, z1, x2, z2});
    }

    private void metroGate(Canvas c) {
        int z = 36;
        for (int x = -9; x <= 9; x++)
            for (int y = 0; y <= 15; y++) {
                double dx = x / 9.0, dy = (y - 0) / 15.0;
                boolean outer = Math.abs(x) >= 8 || y >= 14;
                boolean inner = Math.abs(x) <= 6 && y <= 12;
                if (inner) { c.set(x, y, z, "magenta_stained_glass_pane"); continue; }
                c.set(x, y, z, outer ? (y % 3 == 0 ? "pearlescent_froglight" : "black_concrete") : (y % 2 == 0 ? "sea_lantern" : "polished_blackstone"));
                c.set(x, y, z + 1, "polished_deepslate");
            }
        for (int x = -6; x <= 6; x++) c.set(x, -1, z, "crying_obsidian");
        // Stufen hinab zur Metro (Deko)
        for (int s = 0; s < 4; s++) for (int x = -5; x <= 5; x++) c.set(x, -1 - s, z + 2 + s, "polished_blackstone_stairs[facing=north]");
        c.mark("gate", 0, 6, z);
        c.mark("sign_gate", 0, 17, z);
        footprints.add(new int[]{-10, z - 1, 10, z + 6});
    }

    private void towerRing(Canvas c) {
        List<int[]> placed = new ArrayList<>();
        int theme = 0;
        for (double ring : new double[]{33, 47, 62}) {
            int count = ring < 40 ? 14 : ring < 55 ? 18 : 26;
            for (int k = 0; k < count; k++) {
                double a = k * Math.PI * 2 / count + (ring > 50 ? 0.13 : 0);
                int w = 8 + rnd.nextInt(6), d = 8 + rnd.nextInt(6);
                int cx = (int) Math.round(Math.cos(a) * ring), cz = (int) Math.round(Math.sin(a) * ring);
                if (!free(cx - w / 2, cz - d / 2, cx + w / 2, cz + d / 2)) continue;
                if (dist(cx, cz) + Math.max(w, d) / 2.0 > R_PLATFORM - 2) continue;
                if (ring < 40) { w = 7 + rnd.nextInt(4); d = 7 + rnd.nextInt(4); }
                if (!free(cx - w / 2, cz - d / 2, cx + w / 2, cz + d / 2)) continue;
                int h = ring < 40 ? 8 + rnd.nextInt(9) : ring < 55 ? 24 + rnd.nextInt(32) : 45 + rnd.nextInt(60);
                tower(c, cx, cz, w, d, 0, h, theme++, false);
                if (ring < 40) storefront(c, cx, cz, w, d, theme);
                placed.add(new int[]{cx, cz, h});
            }
        }
        // Lücken auffüllen: zufällige kleinere Türme
        for (int tries = 0; tries < 400; tries++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 36 + rnd.nextDouble() * 32;
            int w = 6 + rnd.nextInt(5), d = 6 + rnd.nextInt(5);
            int cx = (int) Math.round(Math.cos(a) * r), cz = (int) Math.round(Math.sin(a) * r);
            if (dist(cx, cz) + Math.max(w, d) * 0.75 > R_PLATFORM - 2) continue;
            if (!free(cx - w / 2, cz - d / 2, cx + w / 2, cz + d / 2)) continue;
            int h = 14 + rnd.nextInt((int) (r - 20));
            tower(c, cx, cz, w, d, 0, h, theme++, false);
            placed.add(new int[]{cx, cz, h});
        }
        // Himmelsbrücken zwischen Nachbarn
        for (int i = 0; i < placed.size(); i++)
            for (int j = i + 1; j < placed.size(); j++) {
                int[] p = placed.get(i), q = placed.get(j);
                double dd = dist(p[0] - q[0], p[1] - q[1]);
                if (dd < 13 || dd > 17 || rnd.nextDouble() > 0.45) continue;
                int y = Math.min(p[2], q[2]) - 6 - rnd.nextInt(8);
                if (y < 10) continue;
                skyBridge(c, p[0], p[1], q[0], q[1], y);
            }
    }

    private void skyline(Canvas c) {
        for (int k = 0; k < 20; k++) {
            double a = k * Math.PI * 2 / 20 + rnd.nextDouble() * 0.12;
            double r = 82 + rnd.nextDouble() * 26;
            int cx = (int) Math.round(Math.cos(a) * r), cz = (int) Math.round(Math.sin(a) * r);
            int w = 12 + rnd.nextInt(8);
            tower(c, cx, cz, w, w, -50, 70 + rnd.nextInt(80), k + 2, true);
        }
    }
}
