package com.jeladastudios.ftsdeepwaters.dive;

import net.minecraft.nbt.CompoundTag;

/**
 * Bühlmann's ZH-L16C model: sixteen compartments that take up and give off nitrogen and helium each at its own rate,
 * and the most each can hold over the pressure around it before gas comes out of solution. Gradient factors set how
 * close to that limit a diver lets them come: {@code low} at the first stop, {@code high} at the surface.
 */
public final class Tissues {
    static final double[] N2_HALF = {5.0, 8.0, 12.5, 18.5, 27.0, 38.3, 54.3, 77.0, 109.0, 146.0, 187.0, 239.0, 305.0, 390.0, 498.0, 635.0};
    static final double[] N2_A = {1.1696, 1.0, 0.8618, 0.7562, 0.62, 0.5043, 0.441, 0.4, 0.375, 0.35, 0.3295, 0.3065, 0.2835, 0.261, 0.248, 0.2327};
    static final double[] N2_B = {0.5578, 0.6514, 0.7222, 0.7825, 0.8126, 0.8434, 0.8693, 0.891, 0.9092, 0.9222, 0.9319, 0.9403, 0.9477, 0.9544, 0.9602, 0.9653};
    static final double[] HE_HALF = {1.88, 3.02, 4.72, 6.99, 10.21, 14.48, 20.53, 29.11, 41.20, 55.19, 70.69, 90.34, 115.29, 147.42, 188.24, 240.03};
    static final double[] HE_A = {1.6189, 1.383, 1.1919, 1.0458, 0.922, 0.8205, 0.7305, 0.6502, 0.595, 0.5545, 0.5333, 0.5189, 0.5181, 0.5176, 0.5172, 0.5119};
    static final double[] HE_B = {0.477, 0.5747, 0.6527, 0.7223, 0.7582, 0.7957, 0.8279, 0.8553, 0.8757, 0.8903, 0.8997, 0.9073, 0.9122, 0.9171, 0.9217, 0.9267};
    static final int N = 16;

    final double[] n2 = new double[N];
    final double[] he = new double[N];

    public Tissues() {
        reset(Pressure.SURFACE);
    }

    /** Saturated with air at {@code ambient} bar, as after a long time out of the water. */
    public void reset(double ambient) {
        for (int i = 0; i < N; i++) {
            n2[i] = 0.7902 * (ambient - Pressure.WATER_VAPOUR);
            he[i] = 0.0;
        }
    }

    public Tissues copy() {
        Tissues t = new Tissues();
        System.arraycopy(n2, 0, t.n2, 0, N);
        System.arraycopy(he, 0, t.he, 0, N);
        return t;
    }

    /** {@code minutes} breathing {@code gas} at {@code ambient} bar. */
    public void breathe(Gas gas, double ambient, double minutes) {
        double inspired = Math.max(0.0, ambient - Pressure.WATER_VAPOUR);
        double pn2 = inspired * gas.nitrogen(), phe = inspired * gas.helium();
        // The config's decompression-stop length: gas leaves the tissues that much more slowly, so every stop the
        // computer works out runs that much longer, while the time a diver may stay down without one is unchanged.
        double slow = Math.max(0.05, com.jeladastudios.ftsdeepwaters.Config.stops());
        for (int i = 0; i < N; i++) {
            n2[i] += (pn2 - n2[i]) * (1.0 - Math.pow(2.0, -(pn2 < n2[i] ? minutes / slow : minutes) / N2_HALF[i]));
            he[i] += (phe - he[i]) * (1.0 - Math.pow(2.0, -(phe < he[i] ? minutes / slow : minutes) / HE_HALF[i]));
        }
    }

    /** The lowest ambient pressure each compartment allows at gradient factor {@code gf}; the highest of them. */
    public double ceiling(double gf) {
        double worst = 0.0;
        for (int i = 0; i < N; i++) {
            double p = n2[i] + he[i];
            if (p <= 0) continue;
            double a = (N2_A[i] * n2[i] + HE_A[i] * he[i]) / p;
            double b = (N2_B[i] * n2[i] + HE_B[i] * he[i]) / p;
            worst = Math.max(worst, (p - a * gf) / (gf / b + 1.0 - gf));
        }
        return worst;
    }

    /**
     * How far past the safe limit the compartments are at {@code ambient}: 0 when nothing is over the pressure around
     * it, 1 at Bühlmann's M-value, more past it. The highest of the sixteen.
     */
    public double supersaturation(double ambient) {
        double worst = 0.0;
        for (int i = 0; i < N; i++) {
            double p = n2[i] + he[i];
            if (p <= ambient) continue;
            double a = (N2_A[i] * n2[i] + HE_A[i] * he[i]) / p;
            double b = (N2_B[i] * n2[i] + HE_B[i] * he[i]) / p;
            double m = ambient / b + a;
            worst = Math.max(worst, (p - ambient) / (m - ambient));
        }
        return worst;
    }

    /** Minutes left at this depth and gas before a direct ascent to {@code surface} bar would break {@code gfHigh}; up to 99. */
    public int noStopTime(Gas gas, double ambient, double surface, double gfHigh) {
        if (ceiling(gfHigh) > surface) return 0;
        Tissues t = copy();
        for (int m = 1; m <= 99; m++) {
            t.breathe(gas, ambient, 1.0);
            if (t.ceiling(gfHigh) > surface) return m - 1;
        }
        return 99;
    }

    /** A plan for the ascent: the first stop and its time, and the minutes to the surface with every stop. */
    public record Plan(double stopDepth, int stopMinutes, int totalMinutes) {
        public static final Plan NONE = new Plan(0, 0, 0);
    }

    /**
     * The stops from {@code depth} metres, at three-metre steps, rising at 10 m a minute and breathing {@code gas}
     * throughout; the gradient factor runs from {@code gfLow} at the first stop to {@code gfHigh} at the surface.
     */
    public Plan plan(Gas gas, double depth, double surface, double gfLow, double gfHigh) {
        Tissues t = copy();
        double first = stopFor(t.ceiling(gfLow), surface);
        // Past the no-stop time but under the low factor's ceiling: the surface is still out of reach; a safety stop.
        if (first <= 0 && t.ceiling(gfHigh) > surface) first = 3.0;
        if (first <= 0) return Plan.NONE;
        double minutes = Math.max(0.0, (depth - first) / 10.0);
        t.breathe(gas, surface + (depth + first) / 20.0, minutes);
        first = Math.max(first, stopFor(t.ceiling(gfLow), surface));
        double stop = first;
        int firstMinutes = -1;
        int guard = 0;
        while (stop > 0 && guard++ < 600) {
            double next = stop - 3.0;
            double gf = gfHigh - (gfHigh - gfLow) * Math.max(0.0, next) / first;
            int held = 0;
            while (t.ceiling(gf) > surface + Math.max(0.0, next) / 10.0 + 1e-6 && held < 300) {
                t.breathe(gas, surface + stop / 10.0, 1.0);
                held++;
                minutes += 1.0;
            }
            if (firstMinutes < 0) firstMinutes = held;
            t.breathe(gas, surface + (stop + Math.max(0.0, next)) / 20.0, 0.3);
            minutes += 0.3;
            stop = next;
        }
        return new Plan(first, Math.max(1, firstMinutes), (int) Math.ceil(minutes));
    }

    private static double stopFor(double ceiling, double surface) {
        double metres = (ceiling - surface) * 10.0;
        return metres <= 0 ? 0 : Math.ceil(metres / 3.0) * 3.0;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        long[] packed = new long[N * 2];
        for (int i = 0; i < N; i++) {
            packed[i] = Double.doubleToRawLongBits(n2[i]);
            packed[N + i] = Double.doubleToRawLongBits(he[i]);
        }
        t.putLongArray("p", packed);
        return t;
    }

    public void load(CompoundTag t) {
        long[] packed = t.getLongArray("p");
        if (packed.length != N * 2) return;
        for (int i = 0; i < N; i++) {
            n2[i] = Double.longBitsToDouble(packed[i]);
            he[i] = Double.longBitsToDouble(packed[N + i]);
        }
    }
}
