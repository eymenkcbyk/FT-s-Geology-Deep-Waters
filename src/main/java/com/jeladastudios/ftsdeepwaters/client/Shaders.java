package com.jeladastudios.ftsdeepwaters.client;

import java.lang.reflect.Method;
import net.minecraft.Util;

/**
 * Whether an Oculus shader pack is drawing the world. A pack does its own water: its colour, its fog, its light under
 * the surface. While one is on, the mod leaves the fog alone and keeps to what every pack draws the same way.
 */
public final class Shaders {
    private static Object api;
    private static Method inUse;
    private static boolean looked;
    private static boolean last;
    private static long checked;

    private Shaders() {
    }

    public static boolean active() {
        long now = Util.getMillis();
        if (now - checked < 1000) return last;
        checked = now;
        if (!looked) {
            looked = true;
            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                inUse = c.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError e) {
                api = null;
            }
        }
        try {
            last = api != null && (Boolean) inUse.invoke(api);
        } catch (ReflectiveOperationException e) {
            last = false;
        }
        return last;
    }
}
