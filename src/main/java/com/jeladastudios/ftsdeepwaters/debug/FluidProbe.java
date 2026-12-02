package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** A patch of sea left to tick with whatever fluid mods are loaded: does the water settle, and what does it cost. */
final class FluidProbe {
    private static int x, z, ticks;
    private static MinecraftServer server;
    private static long nanos;

    private FluidProbe() {
    }

    static void start(MinecraftServer s, int px, int pz) {
        server = s;
        x = px;
        z = pz;
        ServerLevel level = s.overworld();
        ChunkPos c = new ChunkPos(x >> 4, z >> 4);
        for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) level.setChunkForced(c.x + i, c.z + j, true);
        count(level, "start");
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.START) {
                nanos -= System.nanoTime();
                return;
            }
            nanos += System.nanoTime();
            ticks++;
            if (ticks % 200 == 0) {
                count(level, "t" + ticks + " avg tick " + String.format("%.1f", nanos / 200 / 1e6) + " ms");
                nanos = 0;
            }
            if (ticks >= 1200) server.halt(false);
        });
    }

    private static void count(ServerLevel level, String when) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int flowing = 0, air = 0, surfaceLow = 0;
        TreeMap<Integer, Integer> byY = new TreeMap<>();
        for (int bx = x - 72; bx < x + 72; bx++) {
            for (int bz = z - 72; bz < z + 72; bz++) {
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, bx, bz);
                if (!level.getBlockState(at.set(bx, 62, bz)).getFluidState().isSource()) surfaceLow++;
                for (int y = 62; y >= floor; y--) {
                    var st = level.getBlockState(at.set(bx, y, bz));
                    var fl = st.getFluidState();
                    if (st.isAir()) {
                        air++;
                        byY.merge(y / 16 * 16, 1, Integer::sum);
                    } else if (fl.is(FluidTags.WATER) && !fl.isSource()) {
                        flowing++;
                        byY.merge(y / 16 * 16, 1, Integer::sum);
                    }
                }
            }
        }
        FtsDeepWaters.LOG.info("FLUIDS {}: flowing {}, air {} below the sea, surface not source {}, by Y {}", when, flowing, air, surfaceLow, byY);
    }
}
