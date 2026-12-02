package com.jeladastudios.ftsdeepwaters.world;

import com.jeladastudios.ftsgeology.worldgen.relief.Simplex;

/**
 * The shape Geology's deep sea floor is missing: it lays the ocean crust as one level sheet at 4200 m, which is right
 * on average and wrong everywhere else. Added in metres, before Geology turns its ground into blocks:
 *
 * <ul>
 *   <li>abyssal hills, the commonest landform on Earth: low ridges drawn out along one direction that turns slowly
 *       across the ocean, with smaller knolls on them;</li>
 *   <li>submarine canyons cut down the continental slope;</li>
 *   <li>seamounts standing off the plain, some of them guyots, their tops planed flat when they stood at the surface;</li>
 *   <li>trenches: long narrow arcs where one plate goes under another, cut thousands of metres below the plain into
 *       the hadal zone, below 6000 m.</li>
 * </ul>
 */
public final class SeafloorRelief {
    private static final long SALT = 0x5EAF100DL;
    /** Seamounts: one chance per cell this many blocks across. */
    private static final int MOUNT_CELL = 1400;
    /** Trenches: one chance per cell this many blocks across. */
    private static final int TRENCH_CELL = 5200;
    /** The height of one fault scarp on the abyssal hills, in metres. */
    private static final double SCARP = 100.0;

    private SeafloorRelief() {
    }

    /** {@code metres}, Geology's ground at x, z, with the deep sea's own relief added. */
    public static double apply(long seed, int x, int z, double metres) {
        if (metres > -120.0) return metres;
        double deep = smooth((-metres - 1500.0) / 1800.0);
        double slope = smooth((-metres - 150.0) / 350.0) * (1.0 - smooth((-metres - 2400.0) / 900.0));
        double m = metres;
        if (slope > 0.0) m -= slope * canyon(seed, x, z);
        if (deep > 0.0) m += deep * hills(seed, x, z);
        if (deep > 0.0) m -= deep * trenches(seed, x, z);
        m = seamounts(seed, x, z, m, deep);
        return m;
    }

    private static double hills(long seed, int x, int z) {
        double turn = Math.PI * Simplex.fbm(seed ^ SALT ^ 0x11L, x, z, 24000.0, 2, 0.5);
        double c = Math.cos(turn), s = Math.sin(turn);
        double u = x * c + z * s;
        double v = -x * s + z * c;
        // Drawn out four to one along v: long low ridges across u.
        double ridges = 650.0 * Simplex.fbm(seed ^ SALT ^ 0x12L, u * 4.0, v, 1600.0, 3, 0.5)
                + 330.0 * Simplex.fbm(seed ^ SALT ^ 0x16L, u * 3.0, v, 420.0, 2, 0.5);
        // The hills are fault blocks: their sides break in scarps a few blocks high.
        double q = ridges / SCARP;
        double fl = Math.floor(q);
        double stepped = SCARP * (fl + smooth((q - fl - 0.7) / 0.3));
        double scarps = smooth((Simplex.fbm(seed ^ SALT ^ 0x17L, x, z, 5000.0, 2, 0.5) + 0.1) / 0.4);
        double knolls = 420.0 * Simplex.fbm(seed ^ SALT ^ 0x13L, x, z, 180.0, 2, 0.5)
                + 180.0 * Simplex.fbm(seed ^ SALT ^ 0x18L, x, z, 60.0, 2, 0.5);
        double grain = 75.0 * Simplex.fbm(seed ^ SALT ^ 0x14L, x, z, 28.0, 2, 0.45);
        double amount = 0.65 + 0.35 * Simplex.fbm(seed ^ SALT ^ 0x15L, x, z, 9000.0, 2, 0.5);
        return amount * (ridges + scarps * (stepped - ridges) + knolls + grain);
    }

    /**
     * How far the trenches cut below the floor at x, z, in metres. Each is an arc of a circle a few thousand blocks
     * across, a few hundred blocks wide, V-shaped across with a narrow flat floor, shallowing out at both ends.
     */
    private static double trenches(long seed, int x, int z) {
        int cx = Math.floorDiv(x, TRENCH_CELL), cz = Math.floorDiv(z, TRENCH_CELL);
        double cut = 0.0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long h = mix(seed ^ SALT ^ 0x7E3C11L ^ ((cx + i) * 0x9E3779B97F4A7C15L) ^ ((cz + j) * 0xC2B2AE3D27D4EB4FL));
                if (unit(h, 0) > 0.6) continue;
                double radius = 2600.0 + 4200.0 * unit(h, 1);
                double span = (2600.0 + 2600.0 * unit(h, 2)) / radius;
                double start = 2.0 * Math.PI * unit(h, 3);
                // The circle's centre sits off the cell so the arc runs through it.
                double mid = start + span / 2.0;
                double ax = (cx + i + 0.5) * TRENCH_CELL - radius * Math.cos(mid);
                double az = (cz + j + 0.5) * TRENCH_CELL - radius * Math.sin(mid);
                double dx = x - ax, dz = z - az;
                double r = Math.sqrt(dx * dx + dz * dz);
                double half = 160.0 + 110.0 * unit(h, 4);
                if (Math.abs(r - radius) > half * 1.3) continue;
                double a = Math.atan2(dz, dx) - start;
                a = a - 2.0 * Math.PI * Math.floor(a / (2.0 * Math.PI));
                if (a > span) continue;
                double along = a / span;
                double ends = smooth(Math.min(along, 1.0 - along) / 0.18);
                double wobble = 1.0 + 0.2 * Simplex.fbm(h, x, z, 220.0, 2, 0.5);
                double d = Math.abs(r - radius) / (half * wobble);
                if (d >= 1.0) continue;
                double profile = smooth((1.0 - d) / 0.85);
                // Cut from the abyssal plain near 4300 m to a floor between about 6000 and 6800 m: the hadal zone, as deep as the
                // world's bottom has room for with rock left under it.
                double depth = (1800.0 + 800.0 * unit(h, 5)) * ends;
                cut = Math.max(cut, depth * profile);
            }
        }
        return cut;
    }

    private static double canyon(long seed, int x, int z) {
        double wx = x + 300.0 * Simplex.fbm(seed ^ SALT ^ 0x21L, x, z, 2500.0, 2, 0.5);
        double wz = z + 300.0 * Simplex.fbm(seed ^ SALT ^ 0x22L, x, z, 2500.0, 2, 0.5);
        double r = 1.0 - Math.abs(Simplex.fbm(seed ^ SALT ^ 0x23L, wx, wz, 1300.0, 2, 0.5));
        double walls = smooth((r - 0.86) / 0.11);
        double gullies = smooth((1.0 - Math.abs(Simplex.fbm(seed ^ SALT ^ 0x24L, wx, wz, 260.0, 2, 0.5)) - 0.9) / 0.08);
        return 900.0 * walls + 250.0 * gullies;
    }

    private static double seamounts(long seed, int x, int z, double m, double deep) {
        int cx = Math.floorDiv(x, MOUNT_CELL), cz = Math.floorDiv(z, MOUNT_CELL);
        double out = m;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                long h = mix(seed ^ SALT ^ ((cx + i) * 0x9E3779B97F4A7C15L) ^ ((cz + j) * 0xC2B2AE3D27D4EB4FL));
                if (unit(h, 0) > 0.42) continue;
                double mx = (cx + i + 0.15 + 0.7 * unit(h, 1)) * MOUNT_CELL;
                double mz = (cz + j + 0.15 + 0.7 * unit(h, 2)) * MOUNT_CELL;
                double radius = 140.0 + 260.0 * unit(h, 3);
                double dx = x - mx, dz = z - mz;
                double wobble = 1.0 + 0.18 * Simplex.fbm(h, x, z, 90.0, 2, 0.5);
                double d = Math.sqrt(dx * dx + dz * dz) / (radius * wobble);
                if (d >= 1.0) continue;
                double height = (1400.0 + 2600.0 * unit(h, 4)) * deep;
                double cone = Math.pow(1.0 - d, 1.6);
                double v = m + height * cone;
                boolean guyot = unit(h, 5) < 0.4;
                double top = guyot ? -900.0 - 900.0 * unit(h, 6) : -260.0;
                v = softMin(v, top, guyot ? 25.0 : 80.0);
                out = Math.max(out, v);
            }
        }
        return out;
    }

    private static double softMin(double a, double b, double k) {
        return -k * Math.log(Math.exp(-a / k) + Math.exp(-b / k));
    }

    static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    public static double unit(long h, int which) {
        return (mix(h + which * 0x632BE59BD9B4E019L) >>> 11) / (double) (1L << 53);
    }

    static double smooth(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        return t * t * (3.0 - 2.0 * t);
    }
}
