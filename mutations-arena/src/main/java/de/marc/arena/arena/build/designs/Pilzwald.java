package de.marc.arena.arena.build.designs;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Kit;
import de.marc.arena.arena.build.Noise;
import de.marc.arena.arena.build.Pal;

import java.util.Random;

/** Pilzwald: Riesenpilze mit begehbaren Hüten, Pilzstufen, umgestürzten Stämmen – und Sporenwolken. */
public final class Pilzwald extends ArenaDesign {

    @Override public String id() { return "pilzwald"; }
    @Override public String displayName() { return "Pilzwald"; }
    @Override public String description() { return "Riesenpilze mit begehbaren Hüten – kämpft oben oder unten, aber meidet die Sporen."; }
    @Override public String icon() { return "RED_MUSHROOM_BLOCK"; }
    @Override public int playRadius() { return 34; }
    @Override public int spawnRadius() { return 30; }
    @Override public long time() { return 13200; }
    @Override public String biome() { return "mushroom_fields"; }
    @Override public int[] skyColors() { return new int[]{0x3B2A5C, 0xC98BB0}; }
    @Override public int minY() { return -2; }
    @Override public int maxY() { return 12; }

    private static final Pal GROUND = Pal.of("mycelium", 6, "podzol", 2, "moss_block", 2, "rooted_dirt", 1, "coarse_dirt", 1);

    @Override
    protected void build(Canvas c) {
        long seed = seed();
        Kit.terrain(c, 0, 52, (x, z) -> {
            double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
            if (d <= 36) return -1 + (Noise.n2(x, z, 5, seed) > 0.8 && d > 9 && d < 28 ? 1 : 0);
            double n = Noise.f2(Math.cos(a) * 25 + 1, Math.sin(a) * 25 + 1, 7, seed);
            double fall = Math.max(0, Math.min(1, (51.5 - d) / 5.0));
            return (int) Math.round(-1 + Math.min(1, (d - 36) / 5) * fall * (2 + n * 13));
        }, 3, (x, y, z, depth, top) -> depth == 0 ? GROUND.pick(c.rnd) : depth < 3 ? "dirt" : "stone");
        // Mitte: Hexenring aus kleinen Pilzen und Pilzlichtern
        for (int i = 0; i < 20; i++) {
            double a = Math.PI * 2 * i / 20;
            int x = (int) Math.round(Math.cos(a) * 6.5), z = (int) Math.round(Math.sin(a) * 6.5);
            c.set(x, 0, z, i % 2 == 0 ? "red_mushroom" : "brown_mushroom");
        }
        c.disc(0, -1, 0, 3.5, Pal.of("moss_block", 2, "mycelium", 1));
        // erhöhter Moosteppich in der Mitte (eine Stufe)
        c.disc(0, 0, 0, 2.2, Pal.of("moss_block"));
        c.set(0, 1, 0, "moss_carpet");
        c.rot4(() -> {
            c.set(4, 0, 4, "shroomlight");
            c.set(4, 1, 4, "red_mushroom");
            c.set(3, 0, 0, "moss_carpet");
        });
        c.rot4(() -> {
            platformMushroom(c, 17, 17);
            redMushroom(c, 25, 10, 7, 3.2);
            redMushroom(c, 10, -24, 5, 2.4);
            fallenLog(c);
            stumpCircle(c);
        });
        backdrop(c, seed);
        Kit.scatter(c, -37, -37, 37, 37, -2, 1, n -> n.equals("mycelium") || n.equals("moss_block") || n.equals("podzol"), 0.25,
                Pal.of("brown_mushroom", 3, "red_mushroom", 2, "fern", 3, "short_grass", 2, "crimson_roots", 1, "warped_roots", 1,
                        "tall:large_fern", 1));
        Kit.underside(c, 52, -4, 46, Pal.of("dirt", 4, "stone", 4, "rooted_dirt", 2, "mycelium", 0 + 1, "tuff", 1, "mossy_cobblestone", 1), seed + 3);
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.15, "roots");
        Kit.danglers(c, -52, -52, 52, 52, -55, -4, 0.05, "vines");
    }

    /** Brauner Riesenpilz mit flachem, begehbarem Hut (y=5) und Stufen-Pilzen rundherum. */
    private void platformMushroom(Canvas c, int x, int z) {
        int capY = 5;
        for (int y = 0; y < capY; y++) c.set(x, y, z, "mushroom_stem");
        for (int[] d : Kit.DIR) c.set(x + d[0], 0, z + d[1], "mushroom_stem");
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > 5.3) continue;
                c.set(x + dx, capY, z + dz, "brown_mushroom_block");
                if (r > 4.3 && Noise.rand(x + dx, 0, z + dz, 3) < 0.3) c.set(x + dx, capY - 1, z + dz, "shroomlight");
            }
        c.set(x, capY - 1, z, "shroomlight");
        c.set(x + 1, capY + 1, z - 1, "brown_mushroom");
        c.set(x - 2, capY + 1, z + 1, "moss_carpet");
        // Treppe aus Konsolenpilzen (spiralförmig außen herum)
        double a0 = Math.atan2(-z, -x);  // Richtung Mitte
        for (int k = 0; k < 5; k++) {
            double a = a0 + Math.toRadians(30 + k * 24);
            int sx = x + (int) Math.round(Math.cos(a) * 6.4), sz = z + (int) Math.round(Math.sin(a) * 6.4);
            int y = k;
            for (int yy = -1; yy <= y; yy++) c.set(sx, yy, sz, yy == y ? "brown_mushroom_block" : "mushroom_stem");
            c.clear(sx, y + 1, sz);
            c.clear(sx, y + 2, sz);
        }
        // Sporenblüte unter dem Hut
        c.set(x + 2, capY - 1, z + 2, "spore_blossom");
    }

    private void redMushroom(Canvas c, int x, int z, int h, double r) {
        for (int y = 0; y < h; y++) c.set(x, y, z, "mushroom_stem");
        int ir = (int) Math.ceil(r);
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++)
                for (int dy = 0; dy <= ir; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 1.6);
                    if (d > r + 0.3 || d < r - 0.9) continue;
                    c.set(x + dx, h + dy - 1, z + dz, "red_mushroom_block");
                }
        c.set(x, h - 1, z, "shroomlight");
    }

    private void fallenLog(Canvas c) {
        for (int x = 9; x <= 15; x++) c.set(x, 0, -13, x == 9 ? "mossy_cobblestone" : "dark_oak_log[axis=x]");
        c.set(11, 1, -13, "moss_carpet");
        c.set(13, 1, -13, "brown_mushroom");
        c.set(14, 1, -13, "moss_carpet");
        c.set(10, 0, -14, "fern");
        c.set(12, 0, -12, "brown_mushroom");
        Kit.boulder(c, 27, 0, -4, 1.5, Pal.of("mossy_cobblestone", 2, "moss_block", 1, "cobblestone", 1), 3);
    }

    /** Kreis aus moosigen Baumstümpfen mit Pilzlampe – kleine Deckung, leicht erhöht. */
    private void stumpCircle(Canvas c) {
        int cx = 24, cz = -14;
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5;
            int x = cx + (int) Math.round(Math.cos(a) * 2.5), z = cz + (int) Math.round(Math.sin(a) * 2.5);
            c.set(x, 0, z, "stripped_dark_oak_log[axis=y]");
            c.set(x, 1, z, i % 2 == 0 ? "moss_carpet" : "brown_mushroom");
        }
        c.set(cx, 0, cz, "mushroom_stem");
        c.set(cx, 1, cz, "shroomlight");
        c.set(cx, 2, cz, "red_mushroom");
    }

    private void backdrop(Canvas c, long seed) {
        Random r = c.rnd;
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32 + r.nextDouble() * 0.15, d = 40 + r.nextDouble() * 8;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            int t = c.top(x, z, -3, 40);
            if (t == Integer.MIN_VALUE) continue;
            if (i % 2 == 0) redMushroomAt(c, x, t + 1, z, 9 + r.nextInt(6), 3.5 + r.nextDouble() * 1.5);
            else {
                int h = 8 + r.nextInt(6);
                for (int y = 1; y <= h; y++) c.set(x, t + y, z, "mushroom_stem");
                c.disc(x, t + h + 1, z, 4.5 + r.nextDouble() * 1.5, Pal.of("brown_mushroom_block"));
                c.set(x, t + h, z, "shroomlight");
                c.set(x + 2, t + h, z - 1, "spore_blossom");
            }
        }
        Kit.scatter(c, -52, -52, 52, 52, -2, 34, n -> n.equals("mycelium") || n.equals("moss_block"), 0.3,
                Pal.of("brown_mushroom", 3, "red_mushroom", 2, "fern", 2, "tall:large_fern", 1));
    }

    private void redMushroomAt(Canvas c, int x, int y0, int z, int h, double r) {
        for (int y = 0; y < h; y++) c.set(x, y0 + y, z, "mushroom_stem");
        int ir = (int) Math.ceil(r);
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++)
                for (int dy = 0; dy <= ir; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 1.6);
                    if (d > r + 0.3 || d < r - 0.9) continue;
                    c.set(x + dx, y0 + h + dy - 1, z + dz, Noise.rand(x + dx, dy, z + dz, 5) < 0.12 ? "mushroom_stem" : "red_mushroom_block");
                }
        c.set(x, y0 + h - 1, z, "shroomlight");
    }
}
