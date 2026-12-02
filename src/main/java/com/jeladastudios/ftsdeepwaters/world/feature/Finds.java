package com.jeladastudios.ftsdeepwaters.world.feature;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;

/** What the features have placed in this session, for checking generation. */
public final class Finds {
    public static final Map<String, List<BlockPos>> PLACED = new ConcurrentHashMap<>();

    private Finds() {
    }

    static void record(String what, BlockPos at) {
        PLACED.computeIfAbsent(what, k -> new CopyOnWriteArrayList<>()).add(at.immutable());
    }
}
