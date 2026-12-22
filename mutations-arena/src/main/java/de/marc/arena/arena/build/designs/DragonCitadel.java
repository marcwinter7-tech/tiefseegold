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
        courtyardDetails(c);
        dragonHeart(c);
        curtainWall(c);
        gatehouse(c);
        keep(c);
        forge(c);
        altarTower(c);
        skeleton(c);
        lavaFalls(c);
        debris(c);
        volcanoes(c);
        trophies(c);
        museum(c);
        parkour(c);
        c.mark("leaderboard", -21, 5, -12);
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
        // Gelände außerhalb der Mauer: Hügel, Mulden, verschiedene Böden
        for (int x = -66; x <= 66; x++)
            for (int z = -66; z <= 66; z++) {
                String top = c.get(x, -1, z);
                if (top == null || top.equals("air")) continue;
                int h = height(x, z);
                double n = Noise.n2(x, z, 7, seed() + 21), m = Noise.n2(x, z, 4, seed() + 22);
                String surf = n > 0.72 ? "soul_soil" : n < 0.2 ? "crimson_nylium" : m > 0.75 ? "cobbled_deepslate" : m < 0.22 ? "tuff" : rnd.nextDouble() < 0.5 ? "blackstone" : "basalt[axis=y]";
                for (int y = 0; y < h; y++) c.set(x, y, z, y == h - 1 ? surf : Pal.of("blackstone", 3, "deepslate", 1).pick(rnd));
                if (h > 0 && dist(x, z) > R_WALL + 3) c.set(x, -1, z, "blackstone");
                if (dist(x, z) > R_WALL + 3) {
                    if (h == 0) c.set(x, -1, z, surf);
                    // Bewuchs und Kleinkram
                    double r = rnd.nextDouble();
                    String deco = null;
                    if (surf.equals("crimson_nylium")) deco = r < 0.35 ? "crimson_roots" : r < 0.45 ? "crimson_fungus" : null;
                    else if (surf.equals("soul_soil")) deco = r < 0.05 ? "soul_fire" : r < 0.08 ? "bone_block[axis=x]" : null;
                    else if (r < 0.025) deco = "dead_bush";
                    else if (r < 0.035) deco = "skeleton_skull[rotation=" + rnd.nextInt(16) + "]";
                    else if (r < 0.04) deco = "pointed_dripstone[vertical_direction=up,thickness=tip]";
                    else if (r < 0.05) deco = "blackstone_slab[type=bottom]";
                    else if (r < 0.055) deco = "polished_blackstone_button[face=floor,facing=north]";
                    if (deco != null) c.set(x, h, z, deco);
                }
            }
        // Weg vom Tor zur Brücke mit Laternenpfosten
        for (int z = R_WALL + 2; z <= 60; z++)
            for (int x = -4; x <= 4; x++) {
                if (c.get(x, -1, z) == null) continue;
                c.set(x, -1, z, Math.abs(x) == 4 ? "polished_blackstone_brick_slab[type=top]" : (x + z) % 3 == 0 ? "cracked_polished_blackstone_bricks" : "polished_blackstone_bricks");
                if (Math.abs(x) == 4) c.set(x, 0, z, "polished_blackstone_brick_slab[type=bottom]");
                if (Math.abs(x) == 4 && z % 7 == 0) { for (int y = 0; y <= 3; y++) c.set(x, y, z, "polished_blackstone_wall"); c.set(x, 4, z, "lantern[hanging=false]"); }
                for (int y = 0; y <= 6; y++) if (Math.abs(x) < 4) c.clear(x, y, z);
            }
        // Zerklüftete Felsspitzen am Rand
        for (int k = 0; k < 46; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 38 + rnd.nextDouble() * 18;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (Math.abs(x) < 7 && z > 30) continue;   // Torweg frei
            int base = height(x, z), h = 4 + rnd.nextInt(16);
            for (int y = 0; y < h; y++) {
                double rr = 2.6 * (1 - y / (double) h) + 0.4;
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++)
                        if (dx * dx + dz * dz <= rr * rr) c.set(x + dx, base + y, z + dz, y > h - 3 ? "basalt[axis=y]" : rnd.nextDouble() < 0.1 ? "magma_block" : "blackstone");
            }
        }
        // Lavatümpel verstreut (in Mulden)
        for (int k = 0; k < 30; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = R_WALL + 5 + rnd.nextDouble() * 18;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (Math.abs(x) < 6 && z > 0) continue;
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                int dd = dx * dx + dz * dz;
                if (dd > 8) continue;
                for (int y = 0; y < 8; y++) c.clear(x + dx, y, z + dz);
                c.set(x + dx, -1, z + dz, dd <= 4 ? "lava" : "magma_block");
                c.set(x + dx, -2, z + dz, "magma_block");
                if (dd > 4 && dd <= 8) c.set(x + dx, 0, z + dz, rnd.nextBoolean() ? "blackstone_slab[type=bottom]" : "air");
            }
        }
        // Lavarisse: Schluchten durch das Gelände
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9 + 0.2;
            for (double r = R_WALL + 3; r < 56; r += 0.5) {
                double w = Math.sin(r * 0.35 + k) * 2.5;
                int x = (int) Math.round(Math.cos(a) * r - Math.sin(a) * w), z = (int) Math.round(Math.sin(a) * r + Math.cos(a) * w);
                if (Math.abs(x) < 6 && z > 0) continue;
                for (int y = 0; y < 9; y++) c.clear(x, y, z);
                c.set(x, -1, z, rnd.nextDouble() < 0.7 ? "lava" : "magma_block");
                c.set(x, -2, z, "magma_block");
            }
        }
    }

    /** Geländehöhe außerhalb der Mauer (0 im Burgbereich und auf dem Torweg). */
    private int height(int x, int z) {
        double d = dist(x, z);
        if (d < R_WALL + 3 || (Math.abs(x) < 6 && z > 0)) return 0;
        double ramp = Math.min(1, (d - R_WALL - 3) / 7.0);
        double n = Noise.n2(x, z, 13, seed() + 31) * 5 + Noise.n2(x, z, 5, seed() + 32) * 2.2;
        return (int) Math.max(0, Math.round((n - 1.2) * ramp));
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

    /** Mehr Tiefe im Burghof: erhöhte Wege mit Bordstein, Laternen, Trümmer, Lager, Gräber, Übungsplatz, Statuen. */
    private void courtyardDetails(Canvas c) {
        // Kreuzwege (Nord–Süd, Ost–West) mit Bordsteinen und Laternen
        for (int i = -29; i <= 29; i++)
            for (int w = -3; w <= 3; w++) {
                for (int[] p : new int[][]{{w, i}, {i, w}}) {
                    int x = p[0], z = p[1];
                    double d = dist(x, z);
                    if (d < 9.6 || d > R_WALL - 2) continue;
                    boolean curb = Math.abs(w) == 3;
                    c.set(x, -1, z, curb ? "polished_blackstone_bricks" : (Math.floorMod(i, 4) == 0 ? "chiseled_polished_blackstone" : "polished_blackstone_bricks"));
                    if (curb) c.set(x, 0, z, "polished_blackstone_brick_slab[type=bottom]");
                    if (curb && Math.floorMod(i, 6) == 0) { for (int y = 0; y <= 3; y++) c.set(x, y, z, "polished_blackstone_wall"); c.set(x, 4, z, "lantern[hanging=false]"); }
                }
            }
        // Trümmer und Bodenrelief überall
        for (int k = 0; k < 220; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 10 + rnd.nextDouble() * (R_WALL - 13);
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            if (Math.abs(x) <= 3 || Math.abs(z) <= 3) continue;
            if (!c.isEmpty(x, 0, z)) continue;
            double q = rnd.nextDouble();
            String b2 = q < 0.3 ? "cracked_polished_blackstone_bricks" : q < 0.55 ? "polished_blackstone_brick_slab[type=bottom]"
                    : q < 0.7 ? stairs("polished_blackstone_brick_stairs", Kit.FACES[rnd.nextInt(4)], false) : q < 0.8 ? "cobbled_deepslate_slab[type=bottom]"
                    : q < 0.88 ? "polished_blackstone_button[face=floor,facing=north]" : q < 0.94 ? "cobweb" : "skeleton_skull[rotation=" + rnd.nextInt(16) + "]";
            c.set(x, 0, z, b2);
            if (q < 0.3 && rnd.nextBoolean()) c.set(x, 1, z, "polished_blackstone_brick_slab[type=bottom]");
        }
        // NO: Übungsplatz – Zielscheiben, Waffenständer
        for (int k = 0; k < 4; k++) {
            int x = 9 + k * 3, z = -14;
            c.set(x, 0, z, "dark_oak_fence"); c.set(x, 1, z, "dark_oak_fence"); c.set(x, 2, z, "target");
        }
        for (int x = 9; x <= 17; x++) { c.set(x, 0, -19, "dark_oak_slab[type=top]"); if (x % 2 == 1) c.set(x, 1, -19, "lightning_rod[facing=up]"); }
        for (int[] b3 : new int[][]{{19, -11}, {20, -11}, {19, -12}}) c.set(b3[0], 0, b3[1], "barrel[facing=up]");
        c.set(19, 1, -11, "barrel[facing=up]");
        // NW: Gräber gefallener Drachenreiter
        for (int k = 0; k < 6; k++) {
            int x = -10 - (k % 3) * 4, z = -12 - (k / 3) * 5;
            c.set(x, 0, z, "polished_blackstone_brick_wall");
            c.set(x, 1, z, "chiseled_polished_blackstone");
            c.set(x, 0, z + 1, "polished_blackstone_slab[type=bottom]");
            c.set(x + 1, 0, z + 1, "candle[candles=" + (1 + k % 3) + ",lit=true]");
        }
        // SO: Lager mit Kisten, Fässern, Lagerfeuer und Bänken
        for (int[] b3 : new int[][]{{10, 12}, {11, 12}, {10, 13}, {12, 15}, {13, 15}}) c.set(b3[0], 0, b3[1], rnd.nextBoolean() ? "barrel[facing=up]" : "spruce_planks");
        c.set(10, 1, 12, "barrel[facing=up]");
        c.set(15, 0, 10, "campfire[lit=true,signal_fire=false]");
        for (int[] l : new int[][]{{13, 10, 'z'}, {17, 10, 'z'}, {15, 8, 'x'}, {15, 12, 'x'}}) c.set(l[0], 0, l[1], "stripped_dark_oak_log[axis=" + (char) l[2] + "]");
        c.set(18, 0, 15, "anvil[facing=east]");
        c.set(17, 0, 17, "cauldron");
        // SW: Drachenstatue auf Sockel
        statue(c, -14, 14);
        statue(c, 12, 21);
    }

    /** Wächter-Drachenstatue: Sockel, Körper, Flügelstummel, Drachenkopf. */
    private void statue(Canvas c, int x, int z) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            c.set(x + dx, 0, z + dz, Math.abs(dx) == 2 || Math.abs(dz) == 2 ? "polished_blackstone_brick_stairs[facing=" + (Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? "west" : "east") : (dz > 0 ? "north" : "south")) + "]" : "polished_blackstone_bricks");
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) c.set(x + dx, 1, z + dz, TRIM);
        }
        for (int y = 2; y <= 5; y++) c.set(x, y, z, "polished_blackstone");
        c.set(x, 4, z - 1, "polished_blackstone_stairs[facing=north,half=top]");
        c.set(x - 1, 5, z, "polished_blackstone_stairs[facing=east,half=top]");
        c.set(x + 1, 5, z, "polished_blackstone_stairs[facing=west,half=top]");
        c.set(x - 2, 6, z, "polished_blackstone_slab[type=bottom]");
        c.set(x + 2, 6, z, "polished_blackstone_slab[type=bottom]");
        c.set(x, 6, z, "dragon_head[rotation=0]");
        c.set(x - 1, 1, z - 2, "candle[candles=3,lit=true]");
        c.set(x + 1, 1, z - 2, "candle[candles=2,lit=true]");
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
                c.set(cx, cy, cz, "iron_chain[axis=y]");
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
        // Strebepfeiler innen und Pechnasen (Überhang) außen
        for (int k = 0; k < 40; k++) {
            double a = k * Math.PI * 2 / 40;
            int x = (int) Math.round(Math.cos(a) * (R_WALL - 2.5)), z = (int) Math.round(Math.sin(a) * (R_WALL - 2.5));
            if (Math.abs(x) <= 6 && z > 0) continue;
            if (x >= -16 && x <= 16 && z <= -20) continue;
            String f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : (z > 0 ? "north" : "south");
            for (int y = 0; y <= 7; y++) c.set(x, y, z, y == 7 ? "polished_blackstone_brick_stairs[facing=" + f + "]" : wall().pick(rnd));
            int x2 = (int) Math.round(Math.cos(a) * (R_WALL - 3.5)), z2 = (int) Math.round(Math.sin(a) * (R_WALL - 3.5));
            for (int y = 0; y <= 3; y++) c.set(x2, y, z2, y == 3 ? "polished_blackstone_brick_stairs[facing=" + f + "]" : wall().pick(rnd));
        }
        for (double a = 0; a < Math.PI * 2; a += 0.006) {
            int x = (int) Math.round(Math.cos(a) * (R_WALL + 2.4)), z = (int) Math.round(Math.sin(a) * (R_WALL + 2.4));
            if (Math.abs(x) <= 5 && z > 0) continue;
            if (x >= -16 && x <= 16 && z <= -20) continue;
            String f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : (z > 0 ? "north" : "south");
            c.set(x, 11, z, "polished_blackstone_brick_stairs[half=top,facing=" + f + "]");
            c.set(x, 12, z, "polished_blackstone_bricks");
            if (((int) Math.round(a * 60)) % 4 == 0) c.set(x, 10, z, "polished_blackstone_brick_wall");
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
        // Sockelstufe und Gesimse
        for (double a = 0; a < Math.PI * 2; a += 0.05) {
            int x = (int) Math.round(Math.cos(a) * (r + 1)), z = (int) Math.round(Math.sin(a) * (r + 1));
            String f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : (z > 0 ? "north" : "south");
            c.setIfEmpty(cx + x, 0, cz + z, "polished_blackstone_brick_stairs[facing=" + f + "]");
            for (int y = 9; y < h - 2; y += 9) c.setIfEmpty(cx + x, y, cz + z, "polished_blackstone_brick_stairs[half=top,facing=" + f + "]");
            c.setIfEmpty(cx + x, h, cz + z, "polished_blackstone_brick_stairs[half=top,facing=" + f + "]");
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
        int z1 = 50, z2 = 98;
        for (int z = z1; z <= z2; z++) {
            double t = (z - z1) / (double) (z2 - z1);
            int half = (int) Math.round(Math.sin(t * Math.PI) * 5);      // Durchhang in halben Blöcken
            boolean slab = half % 2 == 1;
            int y = -1 - (half + 1) / 2;
            for (int x = -3; x <= 3; x++) for (int yy = y + 1; yy <= 6; yy++) c.clear(x, yy, z);
            for (int x = -2; x <= 2; x++) {
                c.set(x, y, z, Math.abs(x) == 2 ? "dark_oak_log[axis=z]" : (z % 2 == 0 ? "dark_oak_planks" : "spruce_planks"));
                if (slab) c.set(x, y + 1, z, z % 2 == 0 ? "dark_oak_slab[type=bottom]" : "spruce_slab[type=bottom]");
            }
            int rail = slab ? y + 2 : y + 1;
            c.set(-3, rail, z, "iron_chain[axis=z]");
            c.set(3, rail, z, "iron_chain[axis=z]");
            if (z % 8 == 0) {
                for (int yy = y; yy <= y + 4; yy++) { c.set(-3, yy, z, "dark_oak_fence"); c.set(3, yy, z, "dark_oak_fence"); }
                c.set(-3, y + 5, z, "lantern[hanging=false]");
                c.set(3, y + 5, z, "lantern[hanging=false]");
                if (z > 60) for (int yy = y - 1; yy > y - 6; yy--) c.set(0, yy, z, "iron_chain[axis=y]");
            }
        }
        // Feuertor-Felsen
        Kit.floatingIsland(c, 0, -1, 104, 13, 22, Pal.of("blackstone", 3, "basalt[axis=y]", 1), Pal.of("blackstone", 1), Pal.of("blackstone", 3, "magma_block", 1), seed() + 3);
        for (double a = 0; a < Math.PI * 2; a += 0.03) {
            int x = (int) Math.round(Math.cos(a) * 6), y = (int) Math.round(Math.sin(a) * 6.5) + 5;
            if (y < -1) continue;
            c.set(x, y, 104, Math.abs(Math.sin(a * 6)) < 0.3 ? "magma_block" : "obsidian");
            c.set(x, y, 105, "obsidian");
        }
        for (int x = -5; x <= 5; x++) for (int z = 99; z <= 109; z++) c.set(x, -1, z, z == 104 || z == 105 ? "crying_obsidian" : "polished_blackstone_bricks");
        c.mark("gate", 0, 5, 104);
        c.mark("sky_vortex", 0, 5, 104);
        c.mark("text_arena", 0, 15, 104);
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
                        else c.clear(x, y, z);   // Gelände, Felsen und Lavarisse des Bergs raus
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
        // Strebepfeiler an den Langseiten, Fialen auf dem Dachfirst
        for (int z = z1 + 3; z < z2 - 2; z += 5)
            for (int side : new int[]{-1, 1}) {
                int x = side < 0 ? x1 - 1 : x2 + 1;
                for (int y = 0; y <= 20; y++) {
                    int depth = y < 8 ? 2 : y < 15 ? 1 : 0;
                    for (int k = 0; k <= depth; k++) c.set(x + side * k, y, z, y == 20 || (k == depth && y % 7 == 6) ? "polished_blackstone_brick_stairs[facing=" + (side < 0 ? "east" : "west") + "]" : wall().pick(rnd));
                }
            }
        for (int z = z1; z <= z2; z += 4) { c.set(0, h + 9, z, "polished_blackstone_wall"); c.set(0, h + 10, z, "lightning_rod[facing=up]"); }
        for (int z = z1 + 2; z < z2; z += 6) for (int x : new int[]{x1 - 1, x2 + 1}) c.set(x, 17, z, "wither_skeleton_wall_skull[facing=" + (x < 0 ? "west" : "east") + "]");
        // Thron
        c.set(0, 0, z1 + 3, "polished_blackstone_bricks");
        c.set(0, 1, z1 + 3, "polished_blackstone_brick_stairs[facing=south]");
        c.set(0, 2, z1 + 2, TRIM);
        c.set(0, 3, z1 + 2, "dragon_head[rotation=8]");
        for (int z = z1 + 5; z < z2; z++) for (int x = -1; x <= 1; x++) c.set(x, 0, z, "red_carpet");
        for (int z = z1 + 4; z < z2; z += 4) for (int x : new int[]{-8, 8}) { for (int y = 0; y <= 14; y++) c.set(x, y, z, y % 6 == 5 ? TRIM : "polished_blackstone_bricks"); c.set(x, 15, z, "shroomlight"); }
        c.mark("ruhm", 0, 0, -40);
        // Siegerpodest vor dem Thron (Blick nach Süden zum Eingang): 2 rechts, 1 Mitte, 3 links
        c.fill(-1, 0, -45, 1, 2, -43, "gold_block");
        c.fill(2, 0, -45, 4, 1, -43, "iron_block");
        c.fill(-4, 0, -45, -2, 0, -43, "waxed_copper_block");
        for (int x = -4; x <= 4; x++) c.set(x, 0, -42, Math.abs(x) <= 1 ? "polished_blackstone_brick_stairs[facing=north]" : "polished_blackstone_stairs[facing=north]");
        c.mark("podium", 0, 0, -44);
        c.mark("podium_face", 0, 0, -30);
        c.mark("text_ruhm", 0, 7, -44);
        // Platz 4: Mülltonne neben dem Podest
        c.set(6, 0, -41, "cauldron");
        c.set(7, 0, -41, "iron_trapdoor[facing=east,half=bottom,open=true]");
        c.set(6, 0, -40, "dead_bush");
        c.set(5, 0, -40, "composter[level=7]");
        c.mark("podium_trash", 6, 0, -41);
        for (int z = z1 + 2; z < z2 - 1; z++) { c.set(-11, -1, z, "lava"); c.set(11, -1, z, "lava"); c.set(-11, -2, z, "magma_block"); c.set(11, -2, z, "magma_block"); }
        for (int z = z1 + 6; z < z2 - 2; z += 8)
            for (int x : new int[]{-4, 4}) {
                for (int y = h - 1; y > 18; y--) c.set(x, y, z, "iron_chain[axis=y]");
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
        c.mark("text_shop", 17, 3, 0);
        c.mark("item_shop", 17, 1, 0);
        c.set(17, 0, 0, "polished_blackstone_bricks");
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
        c.mark("text_altar", cx, 4, cz);
        c.mark("item_altar", cx, 2, cz);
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

    // ------------------------------------------------------------------ Trophäen im Thronsaal (Seitenwände)

    private void trophies(Canvas c) {
        for (int side : new int[]{-1, 1}) {
            int x = side * 13;
            for (int z = -48; z <= -28; z++) {
                c.set(x, 0, z, "polished_blackstone_brick_slab[type=bottom]");
                c.set(x, 2, z, "polished_blackstone_brick_slab[type=top]");
            }
            for (int z = -48; z <= -28; z += 2) {
                c.set(x, 0, z, "polished_blackstone_bricks");
                c.set(x + side, 1, z, "shroomlight");
                c.set(x + side, 3, z, "shroomlight");
                c.mark("trophy", x, 1, z);
                c.mark("trophy", x, 3, z);
            }
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) c.set(dx, 0, -27 + dz, dx == 0 && dz == 0 ? "gold_block" : "polished_blackstone_bricks");
        c.mark("trophy_center", 0, 1, -27);
        c.mark("text_trophies", 0, 6, -27);
    }

    // ------------------------------------------------------------------ Museum: Gewölbe unter dem Burghof

    private void museum(Canvas c) {
        int fl = -10, ce = -3;
        for (int x = -18; x <= 18; x++)
            for (int z = -14; z <= 14; z++)
                for (int y = fl - 1; y <= ce; y++) {
                    boolean wall = Math.abs(x) == 18 || Math.abs(z) == 14;
                    if (y == fl - 1) c.set(x, y, z, (x + z) % 2 == 0 ? "calcite" : "polished_andesite");
                    else if (y == ce) c.set(x, y, z, (x % 3 == 0 && z % 3 == 0) ? "shroomlight" : "deepslate_tiles");
                    else if (wall) c.set(x, y, z, y % 3 == 0 ? TRIM : wall().pick(rnd));
                    else c.clear(x, y, z);
                }
        for (int x = -16; x <= 16; x += 2)
            for (int z = -11; z <= 11; z += 2) {
                if (x <= -10 && z >= 3) continue;   // Treppe
                c.set(x, fl, z, "ochre_froglight");
                c.mark("museum_slot", x, fl + 1, z);
            }
        // Wandregale (Ost, West, Süd) in drei Ebenen
        for (int level = fl + 2; level <= fl + 6; level += 2) {
            for (int z = -11; z <= 11; z += 2)
                for (int sx : new int[]{-1, 1}) {
                    if (sx < 0 && z >= 3) continue;   // Treppe
                    c.set(sx * 17, level - 1, z, "polished_blackstone_slab[type=top]");
                    c.mark("museum_slot", sx * 17, level, z);
                }
            for (int x = -8; x <= 16; x += 2) {
                c.set(x, level - 1, 13, "polished_blackstone_slab[type=top]");
                c.mark("museum_slot", x, level, 13);
            }
        }
        // Göttlich, Glitch und Evolution über den Sonderkarten der Nordwand
        String[] kinds = {"divine", "glitch", "evolution"}, bases = {"gold_block", "magenta_glazed_terracotta", "moss_block"};
        for (int k = 0; k < 3; k++) {
            int x0 = -15 + k * 12;
            for (int i = 0; i < 4; i++) {
                c.set(x0 + i * 2, fl + 3, -13, bases[k]);
                c.mark("museum_" + kinds[k], x0 + i * 2, fl + 4, -13);
            }
            c.mark("text_museum_" + kinds[k], x0 + 3, fl + 6, -13);
        }
        // Sonderkarten an der Nordwand
        for (int k = 0; k < 6; k++) { int x = -13 + k * 2; c.set(x, fl, -13, "crying_obsidian"); c.mark("museum_cursed", x, fl + 1, -13); }
        for (int k = 0; k < 4; k++) { int x = 4 + k * 3; c.set(x, fl, -13, "gilded_blackstone"); c.mark("museum_secret", x, fl + 1, -13); }
        c.mark("text_museum_cursed", -8, fl + 3, -12);
        c.mark("text_museum_secret", 8, fl + 3, -12);
        c.mark("text_museum_hall", 0, fl + 5, 0);
        // Treppe vom Burghof hinab (Westseite des Südwegs)
        for (int i = 0; i <= 9; i++) {
            int z = 4 + i, y = -1 - i;
            for (int x = -13; x <= -11; x++) {
                for (int yy = y + 1; yy <= y + 4; yy++) c.clear(x, yy, z);
                c.set(x, y, z, "polished_blackstone_brick_stairs[facing=north]");
                c.set(x, y - 1, z, "polished_blackstone_bricks");
            }
            if (i > 6) continue;   // unten offen, damit man ins Gewölbe kommt
            c.set(-14, y + 1, z, "polished_blackstone_brick_wall");
            c.set(-10, y + 1, z, "polished_blackstone_brick_wall");
        }
        c.set(-14, 1, 4, "lantern[hanging=false]");
        c.set(-10, 1, 4, "lantern[hanging=false]");
        for (int x = -13; x <= -11; x++) for (int y = 0; y <= 4; y++) c.clear(x, y, 3);   // kein Bordstein/Pfosten vor der Treppe
        c.mark("text_museum", -12, 3, 3);
    }

    // ------------------------------------------------------------------ Parkour: Spirale um das Drachenherz

    private void parkour(Canvas c) {
        int sx = -4, sz = 13;
        c.set(sx, 0, sz, "heavy_weighted_pressure_plate");
        c.mark("parkour_start", sx, 0, sz);
        c.mark("text_parkour", sx, 3, sz);
        c.mark("pk_node", sx, -1, sz);
        int px = sx, pz = sz, py = -1, steps = 60;
        java.util.List<int[]> nodes = new java.util.ArrayList<>();
        for (int k = 1; k <= steps; k++) {
            // nächster Stein: 2–2,3 Blöcke entfernt, möglichst genau auf der Spirale, immer im selben Drehsinn
            double r = 13.4 - 1.6 * k / (double) steps, bestErr = 1e9;
            int x = px, z = pz;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d < 2 || d > 2.3) continue;
                    if (px * dz - pz * dx >= 0) continue;      // nur vorwärts
                    double err = Math.abs(dist(px + dx, pz + dz) - r);
                    if (err < bestErr) { bestErr = err; x = px + dx; z = pz + dz; }
                }
            int y = py + (k % 2 == 1 ? 1 : 0);   // nur jeder zweite Sprung geht eine Stufe hoch
            String m = k % 8 == 0 ? "magma_block" : k % 2 == 0 ? "polished_blackstone_bricks" : "chiseled_polished_blackstone";
            c.set(x, y, z, m);
            for (int yy = y + 1; yy <= y + 4; yy++) c.clear(x, yy, z);
            nodes.add(new int[]{px, py, pz, x, y, z});
            c.mark("pk_node", x, y, z);
            if (k % 10 == 0) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) c.setIfEmpty(x + dx, y, z + dz, "polished_blackstone_bricks");   // Ruheplattform
            if (k == 20 || k == 40) { c.set(x, y + 1, z, "light_weighted_pressure_plate"); c.mark("parkour_cp", x, y + 1, z); c.mark("text_parkour_cp", x, y + 3, z); c.set(x, y, z, TRIM); }
            if (k == steps) {
                c.set(x, y, z, TRIM);
                c.set(x, y + 1, z, "heavy_weighted_pressure_plate");
                c.mark("parkour_end", x, y + 1, z);
                c.mark("text_parkour_end", x, y + 3, z);
            }
            px = x; pz = z; py = y;
        }
        java.util.Set<Long> stones = new java.util.HashSet<>();
        for (int[] n : nodes) stones.add(Canvas.key(n[3], n[4], n[5]));
        for (int[] n : nodes)
            for (double t = 0; t <= 1.0001; t += 0.1) {
                int fx = (int) Math.round(n[0] + (n[3] - n[0]) * t), fz = (int) Math.round(n[2] + (n[5] - n[2]) * t);
                int top = Math.max(n[1], n[4]);
                for (int yy = top + 1; yy <= top + 3; yy++) if (!stones.contains(Canvas.key(fx, yy, fz))) c.clear(fx, yy, fz);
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

    // ------------------------------------------------------------------ Vulkane am Horizont

    /** x, z, Fuß-Höhe, Gipfel-Höhe, Fuß-Radius, Krater-Radius. */
    public static final int[][] VOLCANOES = {{-62, -104, -84, 84, 88, 17}, {104, -62, -76, 66, 72, 13}, {-114, 46, -76, 60, 70, 13}, {98, 76, -70, 40, 60, 10}};

    /** Riesige Vulkane rund um den Burgberg: zerfurchte Kegel mit offenem Krater, Lavasee und Lavaströmen zur Burg. */
    private void volcanoes(Canvas c) {
        for (int v = 0; v < VOLCANOES.length; v++) {
            int[] q = VOLCANOES[v];
            volcano(c, q[0], q[1], q[2], q[3], q[4], q[5], seed() + 900 + v * 37L);
        }
    }

    private void volcano(Canvas c, int cx, int cz, int y0, int y1, int radius, int crater, long seed) {
        int n = radius * 2 + 3;
        int[][] h = new int[n][n];
        boolean[][] flow = new boolean[n][n], crust = new boolean[n][n];
        int lake = y1 - crater / 2 - 3;
        double home = Math.atan2(-cz, -cx);   // Richtung zur Burg
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                int x = i - radius - 1, z = j - radius - 1;
                double d = dist(x, z), a = Math.atan2(z, x);
                if (d > radius) { h[i][j] = Integer.MIN_VALUE; continue; }
                double y;
                if (d < crater) {
                    y = y1 - (1 - Math.pow(d / crater, 2)) * (crater + 6);
                } else {
                    double t = Math.pow((d - crater) / (radius - crater), 1 / 1.3);
                    y = y1 - t * (y1 - y0);
                    // Rippen und Rinnen laufen den Hang hinab, dazu grobe Buckel
                    double rib = Math.sin(a * 9 + Noise.n2(x + 500, z + 500, 22, seed) * 7) * 3.2 * Math.min(1, t * 2.5);
                    y += rib + (Noise.n2(x + 900, z + 900, 9, seed + 1) - 0.5) * 9 * Math.min(1, t * 3);
                }
                // zerbrochener Rand, zur Burg hin eingerissen
                double rim = Math.exp(-Math.pow((d - crater) / 3.5, 2));
                y += rim * (Noise.n2(x + 300, z + 300, 5, seed + 2) - 0.35) * 8;
                double da = Math.abs(Math.atan2(Math.sin(a - home), Math.cos(a - home)));
                if (d > crater * 0.6 && d < crater + 7 && da < 0.42) y = Math.min(y, lake + 0.5 - Math.max(0, d - crater) * 1.6);
                h[i][j] = (int) Math.round(y);
            }
        // Lavaströme: der Hauptstrom aus dem Riss zur Burg, weitere ringsum, unten verzweigt
        double[] starts = {home, home - 0.75, home + 0.85, home - 1.7, home + 2.0, home + 3.0};
        for (int s = 0; s < starts.length; s++) {
            for (double d = crater - 1; d < radius; d += 0.35) {
                double k = (d - crater) / (radius - crater);
                double a = starts[s] + Math.sin(d * 0.13 + s * 1.9) * 0.10 + (s % 2 == 0 ? 1 : -1) * k * k * 0.35;
                double w = (s == 0 ? 3.4 : 1.7) * (1 - k * 0.4);
                if (s > 0 && k > 0.5 + s * 0.06) break;
                double fx = Math.cos(a) * d, fz = Math.sin(a) * d;
                for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                    int i = (int) Math.round(fx + dx) + radius + 1, j = (int) Math.round(fz + dz) + radius + 1;
                    if (i < 0 || j < 0 || i >= n || j >= n) continue;
                    double e = Math.sqrt(dx * dx + dz * dz);
                    if (e <= w) flow[i][j] = true; else if (e <= w + 1.4) crust[i][j] = true;
                }
            }
        }
        for (int i = 1; i < n - 1; i++)
            for (int j = 1; j < n - 1; j++) {
                int top = h[i][j];
                if (top == Integer.MIN_VALUE) continue;
                int x = i - radius - 1 + cx, z = j - radius - 1 + cz;
                double d = dist(i - radius - 1, j - radius - 1);
                int low = Math.min(Math.min(low(h[i - 1][j], y0), low(h[i + 1][j], y0)), Math.min(low(h[i][j - 1], y0), low(h[i][j + 1], y0)));
                int from = Math.max(y0 - 2, Math.min(top - 1, low));
                double t = (top - y0) / (double) (y1 - y0);
                boolean lava = flow[i][j] && d >= crater - 1;
                for (int y = from; y <= top; y++) {
                    if (!c.isEmpty(x, y, z)) continue;
                    String b;
                    if (lava) b = "lava";
                    else if (crust[i][j] && rnd.nextDouble() < 0.6) b = "magma_block";
                    else {
                        double m = Noise.n2(x, z + y, 6, seed + 5);
                        if (rnd.nextDouble() < 0.012 + 0.05 * Math.max(0, t - 0.6)) b = "magma_block";
                        else if (t > 0.72) b = m > 0.55 ? "smooth_basalt" : m > 0.3 ? "blackstone" : "basalt[axis=y]";
                        else if (t > 0.35) b = m > 0.6 ? "deepslate" : m > 0.32 ? "blackstone" : "cobbled_deepslate";
                        else b = m > 0.6 ? "tuff" : m > 0.3 ? "deepslate" : "blackstone";
                    }
                    c.set(x, y, z, b);
                }
                if (d < crater && top < lake) for (int y = top + 1; y <= lake; y++) c.set(x, y, z, "lava");
            }
        c.mark("volcano", cx, lake + 1, cz);
    }

    private static int low(int h, int y0) { return h == Integer.MIN_VALUE ? y0 - 2 : h; }
}
