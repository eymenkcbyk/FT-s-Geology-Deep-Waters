package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.net.DiveSyncPacket;
import net.minecraft.Util;

/** The last reading of a diver's instruments the server sent. */
public final class ClientDive {
    private static DiveSyncPacket last;
    private static long at;

    private ClientDive() {
    }

    public static void receive(DiveSyncPacket packet) {
        last = packet;
        at = Util.getMillis();
    }

    /** The reading, if it is fresh: the server sends one a second while it matters. */
    public static DiveSyncPacket now() {
        return last != null && Util.getMillis() - at < 2500 ? last : null;
    }
}
