package com.jeladastudios.ftsdeepwaters.vehicle;

/** What the pilot presses, set by the client each tick and read by the submarine it drives. */
public final class SubInput {
    public static volatile boolean descend;
    public static volatile boolean ascend;

    private SubInput() {
    }
}
