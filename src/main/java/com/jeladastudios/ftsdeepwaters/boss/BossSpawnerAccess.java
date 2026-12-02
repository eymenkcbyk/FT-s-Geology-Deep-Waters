package com.jeladastudios.ftsdeepwaters.boss;

/** For the debug probe: the spawner's placement, without its dice. */
public final class BossSpawnerAccess {
    private BossSpawnerAccess() {
    }

    public static boolean spawn(net.minecraft.server.level.ServerPlayer p, net.minecraft.server.level.ServerLevel level, String id) {
        return BossSpawner.spawn(p, level, id);
    }
}
