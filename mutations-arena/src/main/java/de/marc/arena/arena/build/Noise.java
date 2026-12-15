package de.marc.arena.arena.build;

/** Kleine, deterministische Rausch-Funktionen (Wertrauschen) für natürliche Formen. */
public final class Noise {
    private Noise() {}

    public static long hash(int x, int y, int z, long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= x * 0xC2B2AE3D27D4EB4FL;
        h = Long.rotateLeft(h, 31) * 0x165667B19E3779F9L;
        h ^= y * 0x27D4EB2F165667C5L;
        h = Long.rotateLeft(h, 29) * 0x85EBCA77C2B2AE63L;
        h ^= z * 0x9E3779B185EBCA87L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h;
    }

    /** Zufallswert 0..1 pro Gitterpunkt. */
    public static double rand(int x, int y, int z, long seed) {
        return (hash(x, y, z, seed) >>> 11) * 0x1.0p-53;
    }

    private static double smooth(double t) { return t * t * (3 - 2 * t); }

    /** Glattes 2D-Wertrauschen 0..1. */
    public static double n2(double x, double z, double scale, long seed) {
        double fx = x / scale, fz = z / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = smooth(fx - ix), tz = smooth(fz - iz);
        double a = rand(ix, 0, iz, seed), b = rand(ix + 1, 0, iz, seed);
        double c = rand(ix, 0, iz + 1, seed), d = rand(ix + 1, 0, iz + 1, seed);
        return lerp(lerp(a, b, tx), lerp(c, d, tx), tz);
    }

    /** Glattes 3D-Wertrauschen 0..1. */
    public static double n3(double x, double y, double z, double scale, long seed) {
        double fx = x / scale, fy = y / scale, fz = z / scale;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy), iz = (int) Math.floor(fz);
        double tx = smooth(fx - ix), ty = smooth(fy - iy), tz = smooth(fz - iz);
        double v000 = rand(ix, iy, iz, seed), v100 = rand(ix + 1, iy, iz, seed);
        double v010 = rand(ix, iy + 1, iz, seed), v110 = rand(ix + 1, iy + 1, iz, seed);
        double v001 = rand(ix, iy, iz + 1, seed), v101 = rand(ix + 1, iy, iz + 1, seed);
        double v011 = rand(ix, iy + 1, iz + 1, seed), v111 = rand(ix + 1, iy + 1, iz + 1, seed);
        return lerp(lerp(lerp(v000, v100, tx), lerp(v010, v110, tx), ty),
                lerp(lerp(v001, v101, tx), lerp(v011, v111, tx), ty), tz);
    }

    /** Fraktales 2D-Rauschen (3 Oktaven) 0..1. */
    public static double f2(double x, double z, double scale, long seed) {
        return (n2(x, z, scale, seed) * 4 + n2(x, z, scale / 2, seed + 1) * 2 + n2(x, z, scale / 4, seed + 2)) / 7.0;
    }

    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
