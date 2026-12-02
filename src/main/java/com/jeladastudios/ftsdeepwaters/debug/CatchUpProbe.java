package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Why Geology's surface catch-up waits on chunks of a deep world: each of the checks it waits on, chunk by chunk. */
final class CatchUpProbe {
    private static int ticks;

    private CatchUpProbe() {
    }

    static void start(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int[] sea = Probe.findTop(-300, -200);
        int[] shelf = Probe.findTop(20, 50);
        int[] land = Probe.findTop(70, 110);
        int[][] spots = {sea, shelf, land};
        String[] names = {"abyss", "shelf", "land"};
        for (int[] s : spots) {
            if (s == null) continue;
            for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) level.setChunkForced((s[0] >> 4) + i, (s[1] >> 4) + j, true);
        }
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            ticks++;
            if (ticks % 300 == 0) {
                for (int k = 0; k < spots.length; k++) if (spots[k] != null) report(level, names[k], spots[k]);
                job();
            }
            if (ticks >= 1800) server.halt(false);
        });
    }

    @SuppressWarnings("unchecked")
    private static void report(ServerLevel level, String name, int[] s) {
        try {
            Class<?> rh = Class.forName("com.jeladastudios.ftsgeology.worldgen.RetrogenHandler");
            Method keyOf = rh.getDeclaredMethod("keyOf", LevelAccessor.class, ChunkAccess.class);
            keyOf.setAccessible(true);
            Field pf = rh.getDeclaredField("PROCESSED");
            pf.setAccessible(true);
            Set<String> processed = (Set<String>) pf.get(null);
            Method deep = rh.getMethod("deepCurrent", net.minecraft.resources.ResourceKey.class, ChunkPos.class);
            Method quiet = Class.forName("com.jeladastudios.ftsgeology.quake.QuakeQuiet").getMethod("isQuiet", ServerLevel.class, int.class, int.class);
            Method ready = Class.forName("com.jeladastudios.ftsgeology.volcano.VolcanoField").getMethod("readyAround", ServerLevel.class, int.class, int.class, int.class);
            Method ground = Class.forName("com.jeladastudios.ftsgeology.hydrology.WaterTable").getMethod("groundReady", ServerLevel.class, int.class, int.class);
            int n = 0, p = 0, d = 0, q = 0, r = 0, g = 0;
            for (int i = -4; i <= 4; i++) {
                for (int j = -4; j <= 4; j++) {
                    ChunkPos c = new ChunkPos((s[0] >> 4) + i, (s[1] >> 4) + j);
                    var chunk = level.getChunk(c.x, c.z);
                    n++;
                    if (processed.contains((String) keyOf.invoke(null, level, chunk))) p++;
                    if ((Boolean) deep.invoke(null, level.dimension(), c)) d++;
                    if ((Boolean) quiet.invoke(null, level, c.getMinBlockX(), c.getMinBlockZ())) q++;
                    if ((Boolean) ready.invoke(null, level, c.getMinBlockX(), c.getMinBlockZ(), 80)) r++;
                    if ((Boolean) ground.invoke(null, level, c.getMinBlockX(), c.getMinBlockZ())) g++;
                }
            }
            FtsDeepWaters.LOG.info("CATCHUP t{} {} at {},{}: of {} chunks processed {}, deepCurrent {}, quakeQuiet {}, volcanoReady {}, groundReady {}",
                    ticks, name, s[0], s[1], n, p, d, q, r, g);
        } catch (Throwable t) {
            FtsDeepWaters.LOG.error("CATCHUP report failed", t);
        }
    }

    private static void job() {
        try {
            Class<?> scu = Class.forName("com.jeladastudios.ftsgeology.worldgen.SurfaceCatchUp");
            Field af = scu.getDeclaredField("active");
            af.setAccessible(true);
            Object job = af.get(null);
            if (job == null) {
                FtsDeepWaters.LOG.info("CATCHUP t{} no job", ticks);
                return;
            }
            StringBuilder b = new StringBuilder();
            for (String f : new String[]{"target", "held", "done", "skipped", "started"}) {
                Field x = job.getClass().getDeclaredField(f);
                x.setAccessible(true);
                b.append(f).append('=').append(x.get(job)).append(' ');
            }
            FtsDeepWaters.LOG.info("CATCHUP t{} job {}", ticks, b);
        } catch (Throwable t) {
            FtsDeepWaters.LOG.error("CATCHUP job failed", t);
        }
    }
}
