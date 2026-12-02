package com.jeladastudios.ftsdeepwaters.client;

/**
 * A camera that follows a path instead of the player: set only by the development harness that records the trailer and
 * takes the gallery pictures, and never in play. Each frame the camera is put where the path says for the time now.
 */
public final class CameraPath {
    /** Where the camera stands and looks at a moment: x, y, z, yaw, pitch. */
    public interface Pose {
        double[] at(double seconds);
    }

    private static volatile Pose pose;
    private static long start;

    private CameraPath() {
    }

    public static void follow(Pose p) {
        start = System.nanoTime();
        pose = p;
    }

    public static void stop() {
        pose = null;
    }

    /** Seconds since the path began. */
    public static double seconds() {
        return (System.nanoTime() - start) / 1e9;
    }

    /** The pose for now, or null when the camera is the player's own. */
    public static double[] now() {
        Pose p = pose;
        return p == null ? null : p.at(seconds());
    }
}
