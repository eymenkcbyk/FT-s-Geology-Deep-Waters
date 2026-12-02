package com.jeladastudios.ftsdeepwaters.dive;

/** The NOAA oxygen exposure limits: how long the brain stands a partial pressure of oxygen before it convulses. */
public final class Oxygen {
    private static final double[] PPO2 = {0.6, 0.7, 0.8, 0.9, 1.0, 1.1, 1.2, 1.3, 1.4, 1.5, 1.6};
    private static final double[] MINUTES = {720, 570, 450, 360, 300, 240, 210, 180, 150, 120, 45};

    private Oxygen() {
    }

    /** Percent of the day's CNS allowance used per minute at {@code ppo2}. */
    public static double cnsPerMinute(double ppo2) {
        if (ppo2 < 0.5) return 0.0;
        if (ppo2 >= 1.6) return 100.0 / 45.0 * Math.pow(2.0, Math.min(12.0, (ppo2 - 1.6) / 0.1));
        for (int i = 1; i < PPO2.length; i++) {
            if (ppo2 <= PPO2[i]) {
                double t = (ppo2 - PPO2[i - 1]) / (PPO2[i] - PPO2[i - 1]);
                return 100.0 / (MINUTES[i - 1] + t * (MINUTES[i] - MINUTES[i - 1]));
            }
        }
        return 100.0 / 720.0 * Math.max(0.0, (ppo2 - 0.5) / 0.1);
    }
}
