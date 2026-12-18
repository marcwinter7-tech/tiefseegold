package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import java.util.Random;

import static de.marc.arena.arena.build.Kit.stairs;

/**
 * Drachenzitadelle (Vorschau, noch nicht im Spiel): eine schwarze Burg auf einem zerbrochenen, schwebenden
 * Berg. Ringmauer mit acht Türmen, Torhaus mit Kettenbrücke zum Feuertor, Thronsaal-Bergfried (Ruhmeshalle),
 * Schmiede (Händler), Altarturm, Lava-Fälle ins Nichts, Drachenskelett, schwebende Felsbrocken. In der Mitte
 * das Drachenherz – ein schwebendes Ei an Ketten. Drache, Feueratem, Blitze und Funken kommen als Effekte dazu.
 */
public final class DragonCitadel extends ArenaDesign {

    @Override public String id() { return "drachenzitadelle"; }
    @Override public String displayName() { return "Drachenzitadelle"; }
    @Override public String description() { return "Schwarze Burg auf einem schwebenden Berg – Drachenherz, Thronsaal, Schmiede, Lava-Fälle."; }
    @Override public String icon() { return "DRAGON_HEAD"; }
    @Override public int playRadius() { return 60; }
    @Override public long time() { return 18000; }
    @Override public int[] skyColors() { return new int[]{0x0A0306, 0x2A0A08}; }

    static final int R_WALL = 31;
    static final String WALL = "polished_blackstone_bricks", WALL2 = "cracked_polished_blackstone_bricks", TRIM = "gilded_blackstone",
            ROOF = "deepslate_tiles", DARK = "blackstone", FIRE_GLASS = "orange_stained_glass";
    private Random rnd;

    @Override
    protected void build(Canvas c) {
        rnd = new Random(seed());
        mountain(c);
        courtyard(c);
        dragonHeart(c);
        curtainWall(c);
        gatehouse(c);
        keep(c);
        forge(c);
        altarTower(c);
        skeleton(c);
        lavaFalls(c);
        debris(c);
        c.mark("spawn", 0, 0, 20);
    }

    static double dist(double x, double z) { return Math.sqrt(x * x + z * z); }

    private Pal wall() { return Pal.of(WALL, 6, WALL2, 2, "polished_blackstone", 1, "chiseled_polished_blackstone", 1); }

    // ------------------------------------------------------------------ Berg

    private void mountain(Canvas c) {
        Kit.floatingIsland(c, 0, -1, 0, 60, 80,
                Pal.of("blackstone", 4, "basalt[axis=y]", 2, "tuff", 1, "polished_blackstone", 1),
                Pal.of("blackstone", 3, "deepslate", 2, "magma_block", 1),
                Pal.of("blackstone", 4, "deepslate", 3, "basalt[axis=y]", 2, "magma_block", 1, "gilded_blackstone", 1), seed());
        // Zerklüftete Felsspitzen am Rand
        for (int k = 0; k < 46; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 38 + rnd.nextDouble() * 18;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (Math.abs(x) < 7 && z > 30) continue;   // Torweg frei
            int h = 4 + rnd.nextInt(16);
            for (int y = 0; y < h; y++) {
                double rr = 2.6 * (1 - y / (double) h) + 0.4;
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++)
                        if (dx * dx + dz * dz <= rr * rr) c.set(x + dx, y, z + dz, y > h - 3 ? "basalt[axis=y]" : rnd.nextDouble() < 0.1 ? "magma_block" : "blackstone");
            }
        }
        // Lavatümpel verstreut
        for (int k = 0; k < 30; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = R_WALL + 5 + rnd.nextDouble() * 18;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (Math.abs(x) < 6 && z > 0) continue;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (dx * dx + dz * dz <= 3) { c.set(x + dx, -1, z + dz, "lava"); c.set(x + dx, -2, z + dz, "magma_block"); }
        }
        // Lavarisse im Boden außerhalb der Mauer
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9 + 0.2;
            for (double r = R_WALL + 3; r < 56; r += 0.5) {
                double w = Math.sin(r * 0.35 + k) * 2.5;
                int x = (int) Math.round(Math.cos(a) * r - Math.sin(a) * w), z = (int) Math.round(Math.sin(a) * r + Math.cos(a) * w);
                if (Math.abs(x) < 6 && z > 0) continue;
                c.set(x, -1, z, rnd.nextDouble() < 0.6 ? "lava" : "magma_block");
                c.set(x, -2, z, "magma_block");
            }
        }
    }

    // ------------------------------------------------------------------ Burghof

    private void courtyard(Canvas c) {
        for (int x = -R_WALL; x <= R_WALL; x++)
            for (int z = -R_WALL; z <= R_WALL; z++) {
                double d = dist(x, z);
                if (d > R_WALL) continue;
                String f;
                if (Math.abs(d - 12) < 0.5 || Math.abs(d - 22) < 0.5) f = TRIM;
                else if (d < 12 && Math.abs(Math.sin(Math.atan2(z, x) * 4)) < 0.07) f = "magma_block";
                else f = Pal.of("polished_blackstone_bricks", 5, "cracked_polished_blackstone_bricks", 2, "polished_blackstone", 2, "deepslate_tiles", 1).pick(rnd);
                c.set(x, -1, z, f);
            }
        // Feuerschalen ringsum
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6 + Math.PI / 12;
            int x = (int) Math.round(Math.cos(a) * 22), z = (int) Math.round(Math.sin(a) * 22);
            if (Math.abs(x) <= 3 && z > 0) continue;
            c.set(x, 0, z, "polished_blackstone_wall");
            c.set(x, 1, z, "chiseled_polished_blackstone");
            c.set(x, 2, z, "campfire[lit=true,signal_fire=false]");
            c.mark("brazier", x, 3, z);
        }
    }

    // ------------------------------------------------------------------ Drachenherz (Mitte)

    private void dragonHeart(Canvas c) {
        // runder Sockel mit Runenring
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double d = dist(x, z);
                if (d > 7.3) continue;
                c.set(x, 0, z, d > 6.4 ? stairsOut(x, z) : d > 5.4 ? "magma_block" : "polished_blackstone_bricks");
                if (d <= 5) c.set(x, 1, z, d > 4.2 ? "polished_blackstone_brick_slab[type=bottom]" : d > 3.2 ? "crying_obsidian" : "obsidian");
            }
        // Lavagraben um den Sockel
        for (double a = 0; a < Math.PI * 2; a += 0.02) {
            int x = (int) Math.round(Math.cos(a) * 8.4), z = (int) Math.round(Math.sin(a) * 8.4);
            if (Math.abs(x) <= 1 && z > 0) continue;
            c.set(x, -1, z, "lava");
            c.set(x, -2, z, "magma_block");
        }
        // vier Obelisken mit Ketten zum Ei
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 9.5), z = (int) Math.round(Math.sin(a) * 9.5);
            for (int y = 0; y <= 13; y++) {
                int rr = y < 3 ? 1 : 0;
                for (int dx = -rr; dx <= rr; dx++) for (int dz = -rr; dz <= rr; dz++) c.set(x + dx, y, z + dz, y < 3 ? "polished_blackstone_bricks" : y % 4 == 3 ? TRIM : "polished_blackstone");
            }
            c.set(x, 14, z, "magma_block");
            c.set(x, 15, z, "campfire[lit=true,signal_fire=false]");
            // Kette schräg zum Ei
            for (double t = 0.1; t < 0.9; t += 0.04) {
                int cx = (int) Math.round(x * (1 - t)), cz = (int) Math.round(z * (1 - t)), cy = (int) Math.round(12 - t * 2 + Math.sin(t * Math.PI) * -1.5);
                c.set(cx, cy, cz, "chain[axis=y]");
            }
        }
        // das schwebende Drachen-Ei (y 6..17)
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (int y = 6; y <= 18; y++) {
                    double ny = (y - 11.5) / 6.0, nr = dist(x, z) / (3.9 * (1 - Math.max(0, ny) * 0.35));
                    if (nr * nr + ny * ny > 1) continue;
                    boolean shell = nr * nr + ny * ny > 0.62;
                    if (!shell) continue;
                    double vein = Noise.n2(x * 2 + y, z * 2 - y, 2.0, seed() + 9);
                    c.set(x, y, z, vein > 0.78 ? "magma_block" : vein < 0.18 ? "crying_obsidian" : "obsidian");
                }
        c.mark("heart", 0, 12, 0);
    }

    private static String stairsOut(int x, int z) {
        String f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : (z > 0 ? "north" : "south");
        return "polished_blackstone_brick_stairs[facing=" + f + "]";
    }

    // ------------------------------------------------------------------ Mauer und Türme

    private void curtainWall(Canvas c) {
        int h = 12;
        for (double a = 0; a < Math.PI * 2; a += 0.005) {
            for (double r = R_WALL - 1.5; r <= R_WALL + 1.5; r += 0.5) {
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                if (Math.abs(x) <= 4 && z > 0) continue;            // Tor
                if (x >= -16 && x <= 16 && z >= -55 && z <= -21) continue;   // Bergfried
                boolean inner = r <= R_WALL - 1, outer = r >= R_WALL + 1;
                for (int y = 0; y <= h; y++) {
                    if (!inner && !outer && y > 0 && y < h) continue;   // hohl
                    c.set(x, y, z, y == h ? "polished_blackstone_bricks" : wall().pick(rnd));
                }
                if (outer || inner) {
                    boolean merlon = ((int) Math.round(a * R_WALL)) % 3 != 0;
                    if (merlon) c.set(x, h + 1, z, "polished_blackstone_brick_wall");
                    if (inner && ((int) Math.round(a * R_WALL)) % 12 == 0) { c.set(x, h + 1, z, "netherrack"); c.set(x, h + 2, z, "fire"); }
                    if (outer && ((int) Math.round(a * R_WALL)) % 6 == 3) c.set(x, 4, z, "magma_block");
                }
                if (outer && ((int) Math.round(a * R_WALL * 2)) % 9 == 0) {   // Schießscharten mit Glut
                    c.set(x, 6, z, "iron_bars");
                    c.set(x, 7, z, "iron_bars");
                }
            }
        }
        // Wandbanner innen
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * (R_WALL - 2.2)), z = (int) Math.round(Math.sin(a) * (R_WALL - 2.2));
            if (Math.abs(x) <= 5 && z > 0) continue;
            String f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : (z > 0 ? "north" : "south");
            c.set(x, 9, z, "red_wall_banner[facing=" + f + "]");
            c.set(x, 10, z, "lantern[hanging=false]");
        }
        // acht Türme
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * R_WALL), z = (int) Math.round(Math.sin(a) * R_WALL);
            tower(c, x, z, 4.6, 24 + rnd.nextInt(8));
        }
    }

    /** Runder Turm mit Fensterschlitzen, Zinnenkranz und Kegeldach mit Spitze. */
    private void tower(Canvas c, int cx, int cz, double r, int h) {
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                double d = dist(x, z);
                if (d > r + 0.3) continue;
                boolean shell = d > r - 1.1;
                for (int y = -1; y <= h; y++) {
                    if (!shell && y > -1 && y < h) continue;
                    String b = wall().pick(rnd);
                    if (shell && y % 5 == 3 && Math.abs(Math.sin(Math.atan2(z, x) * 3)) < 0.22) b = "shroomlight";
                    if (shell && y % 5 == 4 && Math.abs(Math.sin(Math.atan2(z, x) * 3)) < 0.22) b = FIRE_GLASS;
                    if (shell && y % 9 == 0 && y > 0 && rnd.nextDouble() < 0.18) b = "magma_block";
                    if (y == h - 1 && shell) b = TRIM;
                    c.set(cx + x, y, cz + z, b);
                }
                if (d > r - 1.1) c.set(cx + x, h + 1, cz + z, ((x + z) & 1) == 0 ? "polished_blackstone_brick_wall" : "air");
            }
        // Kegeldach
        int top = h + 1;
        double rr = r + 0.8;
        int y = top;
        while (rr > 0.4) {
            for (int x = -7; x <= 7; x++)
                for (int z = -7; z <= 7; z++) {
                    double d = dist(x, z);
                    if (d <= rr && d > rr - 1.2) c.set(cx + x, y, cz + z, ROOF);
                }
            rr -= 0.55;
            y++;
        }
        for (int k = 0; k < 4; k++) c.set(cx, y + k, cz, k == 3 ? "lightning_rod[facing=up]" : "polished_blackstone_wall");
        c.mark("tower_top", cx, y + 4, cz);
    }

    // ------------------------------------------------------------------ Torhaus und Kettenbrücke

    private void gatehouse(Canvas c) {
        int z0 = R_WALL;
        for (int x = -9; x <= 9; x++)
            for (int y = 0; y <= 18; y++)
                for (int z = z0 - 2; z <= z0 + 2; z++) {
                    boolean opening = Math.abs(x) <= 3 && y <= 9 - (Math.abs(x) == 3 ? 1 : 0);
                    if (opening) continue;
                    c.set(x, y, z, y == 18 ? (Math.abs(x) % 2 == 0 ? "polished_blackstone_brick_wall" : "air") : y == 17 ? TRIM : wall().pick(rnd));
                }
        for (int x = -3; x <= 3; x++) c.set(x, 9, z0 + 2, "iron_bars");   // hochgezogenes Fallgitter
        for (int x = -3; x <= 3; x++) for (int y = 7; y <= 8; y++) c.set(x, y, z0 + 2, "iron_bars");
        tower(c, -10, z0 + 1, 4.2, 30);
        tower(c, 10, z0 + 1, 4.2, 30);
        c.set(-4, 12, z0 + 3, "red_wall_banner[facing=south]");
        c.set(4, 12, z0 + 3, "red_wall_banner[facing=south]");
        c.mark("sign_gate", 0, 21, z0 + 3);
        // Kettenbrücke über den Abgrund zum Feuertor-Felsen
        int z1 = z0 + 3, z2 = 92;
        for (int z = z1; z <= z2; z++) {
            double t = (z - z1) / (double) (z2 - z1);
            int sag = (int) Math.round(Math.sin(t * Math.PI) * 3);
            int y = -1 - sag;
            for (int x = -2; x <= 2; x++) c.set(x, y, z, Math.abs(x) == 2 ? "dark_oak_log[axis=z]" : (z % 2 == 0 ? "dark_oak_planks" : "spruce_planks"));
            c.set(-3, y + 1, z, "chain[axis=z]");
            c.set(3, y + 1, z, "chain[axis=z]");
            if (z % 8 == 0) {
                for (int yy = y; yy <= y + 4; yy++) { c.set(-3, yy, z, "dark_oak_fence"); c.set(3, yy, z, "dark_oak_fence"); }
                c.set(-3, y + 5, z, "lantern[hanging=false]");
                c.set(3, y + 5, z, "lantern[hanging=false]");
                for (int yy = y - 1; yy > y - 6; yy--) c.set(0, yy, z, "chain[axis=y]");
            }
        }
        // Feuertor-Felsen
        Kit.floatingIsland(c, 0, -2, 104, 13, 22, Pal.of("blackstone", 3, "basalt[axis=y]", 1), Pal.of("blackstone", 1), Pal.of("blackstone", 3, "magma_block", 1), seed() + 3);
        for (double a = 0; a < Math.PI * 2; a += 0.03) {
            int x = (int) Math.round(Math.cos(a) * 6), y = (int) Math.round(Math.sin(a) * 6.5) + 6;
            if (y < -1) continue;
            c.set(x, y, 104, Math.abs(Math.sin(a * 6)) < 0.3 ? "magma_block" : "obsidian");
            c.set(x, y, 105, "obsidian");
        }
        for (int x = -5; x <= 5; x++) for (int y = 0; y <= 12; y++) if (x * x + (y - 6) * (y - 6) * 0.85 < 26) c.set(x, y, 104, "orange_stained_glass_pane[east=true,west=true]");
        c.mark("gate", 0, 6, 104);
        c.mark("sign_portal", 0, 14, 104);
    }

    // ------------------------------------------------------------------ Bergfried mit Thronsaal

    private void keep(Canvas c) {
        int x1 = -15, x2 = 15, z1 = -54, z2 = -22, h = 30;
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                for (int y = 0; y <= h; y++) {
                    boolean wallX = x == x1 || x == x2, wallZ = z == z1 || z == z2;
                    if (!wallX && !wallZ) {
                        if (y == 0) c.set(x, -1, z, (x + z) % 2 == 0 ? "red_nether_bricks" : "polished_blackstone_bricks");
                        if (y == h) c.set(x, y, z, ROOF);
                        continue;
                    }
                    String b = wall().pick(rnd);
                    int along = wallX ? z : x;
                    if (y > 3 && y < 16 && Math.floorMod(along, 5) == 2 && !(wallX && wallZ)) b = y == 15 ? "polished_blackstone_brick_stairs[half=top,facing=north]".replace("north", wallZ ? (z == z1 ? "south" : "north") : (x == x1 ? "east" : "west")) : "red_stained_glass";
                    if (y == 18) b = TRIM;
                    c.set(x, y, z, b);
                }
        // Rosettenfenster zur Hofseite
        for (int x = -6; x <= 6; x++)
            for (int y = 12; y <= 26; y++) {
                double d = Math.sqrt(x * x + (y - 19) * (y - 19));
                if (d > 6.5) continue;
                double a = Math.atan2(y - 19, x);
                c.set(x, y, z2, d < 1.5 ? "shroomlight" : Math.abs(Math.sin(a * 6)) < 0.25 || Math.abs(d - 4) < 0.5 ? "polished_blackstone" : d < 4 ? "orange_stained_glass" : "red_stained_glass");
            }
        // Eingang mit Treppe
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 6; y++) c.clear(x, y, z2);
        for (int s = 0; s < 3; s++) for (int x = -5; x <= 5; x++) c.set(x, -1 + 0, z2 + 1 + s, s == 0 ? "polished_blackstone_brick_slab[type=bottom]" : "polished_blackstone_bricks");
        // Dachgiebel (Satteldach)
        for (int k = 0; k <= 15; k++)
            for (int z = z1; z <= z2; z++) {
                c.set(x1 + k, h + 1 + k / 2, z, ROOF);
                c.set(x2 - k, h + 1 + k / 2, z, ROOF);
            }
        // Thron
        c.set(0, 0, z1 + 3, "polished_blackstone_bricks");
        c.set(0, 1, z1 + 3, "polished_blackstone_brick_stairs[facing=south]");
        c.set(0, 2, z1 + 2, TRIM);
        c.set(0, 3, z1 + 2, "dragon_head[rotation=8]");
        for (int z = z1 + 5; z < z2; z++) c.set(0, -1, z, "red_carpet");
        for (int z = z1 + 4; z < z2; z += 4) for (int x : new int[]{-8, 8}) { for (int y = 0; y <= 14; y++) c.set(x, y, z, y % 6 == 5 ? TRIM : "polished_blackstone_bricks"); c.set(x, 15, z, "shroomlight"); }
        c.mark("ruhm", 0, 0, -40);
        for (int z = z1 + 2; z < z2 - 1; z++) { c.set(-11, -1, z, "lava"); c.set(11, -1, z, "lava"); c.set(-11, -2, z, "magma_block"); c.set(11, -2, z, "magma_block"); }
        for (int z = z1 + 6; z < z2 - 2; z += 8)
            for (int x : new int[]{-4, 4}) {
                for (int y = h - 1; y > 18; y--) c.set(x, y, z, "chain[axis=y]");
                c.set(x, 18, z, "shroomlight");
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) c.set(x + d[0], 18, z + d[1], "lantern[hanging=true]");
            }
        // zwei hohe Ecktürme
        tower(c, x1, z1, 5.2, 52);
        tower(c, x2, z1, 5.2, 48);
        tower(c, x1, z2, 4.2, 38);
        tower(c, x2, z2, 4.2, 40);
        c.mark("sign_keep", 0, 34, z2 + 1);
    }

    // ------------------------------------------------------------------ Schmiede (Händler, Osten)

    private void forge(Canvas c) {
        int x1 = 15, x2 = 26, z1 = -7, z2 = 7;
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                for (int y = 0; y <= 9; y++) {
                    boolean wall = x == x2 || z == z1 || z == z2;
                    boolean front = x == x1;
                    if (y == 9) { c.set(x, y, z, ROOF); continue; }
                    if (front && (Math.abs(z) < 6 && y < 7)) { if (y == 0 && Math.abs(z) % 4 == 0) for (int yy = 0; yy < 7; yy++) c.set(x, yy, z, "dark_oak_log[axis=y]"); continue; }
                    if (wall || front) c.set(x, y, z, y == 7 ? "dark_oak_log[axis=x]" : wall().pick(rnd));
                }
        for (int z = -4; z <= 4; z++) { c.set(24, 0, z, "lava"); c.set(25, 0, z, "polished_blackstone_bricks"); }
        c.set(20, 0, -3, "anvil[facing=north]");
        c.set(20, 0, 3, "damaged_anvil[facing=north]");
        c.set(22, 0, 0, "blast_furnace[facing=west,lit=true]");
        c.set(22, 1, 0, "blast_furnace[facing=west,lit=true]");
        c.set(18, 0, -5, "smithing_table");
        c.set(18, 0, 5, "grindstone[face=floor,facing=north]");
        for (int y = 9; y <= 16; y++) c.set(25, y, 5, y == 16 ? "campfire[lit=true,signal_fire=true]" : "polished_blackstone_bricks");
        c.mark("shop", 18, 0, 0);
        c.mark("sign_forge", 14, 11, 0);
    }

    // ------------------------------------------------------------------ Altarturm (Westen)

    private void altarTower(Canvas c) {
        int cx = -20, cz = 0;
        tower(c, cx, cz, 5.6, 26);
        for (int y = 0; y <= 6; y++) for (int z = -2; z <= 2; z++) c.clear(cx + 5, y, cz + z);
        for (int y = 0; y <= 6; y++) for (int z = -2; z <= 2; z++) c.clear(cx + 6, y, cz + z);
        c.set(cx, 0, cz, "crying_obsidian");
        c.set(cx, 1, cz, "enchanting_table");
        for (int[] d : new int[][]{{2, 2}, {-2, 2}, {2, -2}, {-2, -2}}) { c.set(cx + d[0], 0, cz + d[1], "obsidian"); c.set(cx + d[0], 1, cz + d[1], "end_rod[facing=up]"); }
        c.mark("altar", cx, 2, cz);
        c.mark("sign_altar", cx + 7, 10, cz);
    }

    // ------------------------------------------------------------------ Drachenskelett (Westhang)

    private void skeleton(Canvas c) {
        int bx = -46, bz = 18;
        for (int k = -9; k <= 9; k++) c.set(bx, 4 + (int) (Math.sin(k * 0.3) * 1.5), bz + k * 2, "bone_block[axis=z]");
        for (int k = -6; k <= 6; k++) {
            int z = bz + k * 2;
            int ribH = 7 - Math.abs(k) / 2;
            for (int side : new int[]{-1, 1})
                for (double t = 0; t <= Math.PI * 0.95; t += 0.15) {
                    int x = bx + side * (int) Math.round(Math.sin(t) * 5);
                    int y = 4 - (int) Math.round(Math.cos(t) * ribH) + ribH - 4;
                    if (y < 0) continue;
                    c.set(x, Math.max(0, 4 + ribH - (int) Math.round((1 - Math.cos(t)) * ribH)), z, "bone_block[axis=y]");
                }
        }
        // Schädel
        Kit.blob(c, bx, 3, bz - 22, 3.2, 2.4, "bone_block", rnd, 0.15);
        c.set(bx - 1, 4, bz - 24, "air");
        c.set(bx + 1, 4, bz - 24, "air");
        c.set(bx - 1, 4, bz - 23, "magma_block");
        c.set(bx + 1, 4, bz - 23, "magma_block");
    }

    // ------------------------------------------------------------------ Lava-Fälle ins Nichts

    private void lavaFalls(Canvas c) {
        for (int k = 0; k < 7; k++) {
            double a = k * Math.PI * 2 / 7 + 0.35;
            if (Math.abs(Math.cos(a)) < 0.25 && Math.sin(a) > 0) continue;
            int x = (int) Math.round(Math.cos(a) * 55), z = (int) Math.round(Math.sin(a) * 55);
            int bottom = -40 - rnd.nextInt(30);
            for (int y = 0; y >= bottom; y--)
                for (int w = -2; w <= 2; w++) {
                    int px = x + (int) Math.round(-Math.sin(a) * w), pz = z + (int) Math.round(Math.cos(a) * w);
                    double r = dist(px, pz) + 1.6;
                    int fx = (int) Math.round(Math.cos(a) * r) + (int) Math.round(-Math.sin(a) * w), fz = (int) Math.round(Math.sin(a) * r) + (int) Math.round(Math.cos(a) * w);
                    c.set(fx, y, fz, "lava");
                }
            c.mark("lavafall", (int) Math.round(Math.cos(a) * 57), bottom, (int) Math.round(Math.sin(a) * 57));
        }
    }

    // ------------------------------------------------------------------ Schwebende Felsbrocken mit Ruinen

    private void debris(Canvas c) {
        int[][] rocks = {{-78, 10, -30, 7}, {72, 18, -48, 6}, {-64, -12, 62, 6}, {80, 4, 30, 8}, {-20, 30, -86, 6}, {40, -20, 78, 5}, {-90, 26, 20, 5}, {30, 36, -80, 4}};
        for (int[] r : rocks) {
            Kit.floatingIsland(c, r[0], r[1], r[2], r[3], r[3] * 2.4, Pal.of("blackstone", 3, "basalt[axis=y]", 1), Pal.of("blackstone", 1),
                    Pal.of("blackstone", 3, "magma_block", 1, "deepslate", 2), seed() + r[0] * 7L + r[2]);
            // Ruinenrest: halbe Turmmauer
            for (int y = 1; y <= 4 + rnd.nextInt(6); y++)
                for (double a = 0; a < Math.PI * (0.8 + rnd.nextDouble() * 0.7); a += 0.2)
                    c.set(r[0] + (int) Math.round(Math.cos(a) * 3), r[1] + y, r[2] + (int) Math.round(Math.sin(a) * 3), wall().pick(rnd));
            c.set(r[0], r[1] + 1, r[2], "campfire[lit=true,signal_fire=false]");
        }
    }
}
