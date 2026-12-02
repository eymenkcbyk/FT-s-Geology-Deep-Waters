package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/** What a world costs to make and to hold: the same squares of land and sea generated in turn, timed and weighed. */
final class BenchProbe {
    private BenchProbe() {
    }

    static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int[] sea = Probe.findTop(-300, -150);
        int[] land = Probe.findTop(70, 110);
        heap("start");
        if (System.getenv("DEEPWATERS_BENCH_LAND_ONLY") == null) square(level, "sea", sea);
        square(level, "land", land);
        heap("end");
    }

    private static void square(ServerLevel level, String name, int[] at) {
        if (at == null) {
            FtsDeepWaters.LOG.info("BENCH {}: none found", name);
            return;
        }
        int cx = at[0] >> 4, cz = at[1] >> 4, n = 0, sections = 0, empty = 0;
        long t0 = System.nanoTime();
        for (int i = -10; i < 10; i++) {
            for (int j = -10; j < 10; j++) {
                LevelChunk c = level.getChunk(cx + i, cz + j);
                n++;
                for (var s : c.getSections()) {
                    sections++;
                    if (s.hasOnlyAir()) empty++;
                }
            }
        }
        long ms = (System.nanoTime() - t0) / 1000000;
        FtsDeepWaters.LOG.info("BENCH {} at {},{}: {} chunks in {} ms ({} ms/chunk), {} sections, {} air-only", name, at[0], at[1], n, ms, ms / Math.max(1, n), sections, empty);
        heap(name);
    }

    private static void heap(String when) {
        Runtime r = Runtime.getRuntime();
        for (int i = 0; i < 3; i++) System.gc();
        FtsDeepWaters.LOG.info("BENCH heap after {}: {} MB used", when, (r.totalMemory() - r.freeMemory()) >> 20);
    }
}
