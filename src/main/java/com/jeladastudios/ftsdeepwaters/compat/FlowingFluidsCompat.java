package com.jeladastudios.ftsdeepwaters.compat;

import com.jeladastudios.ftsdeepwaters.Config;
import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.ModList;

/**
 * Flowing Fluids makes water finite. Its oceans are meant to stay full: water that leaves an ocean is mostly put back,
 * and the surface does not drain into what it lost. Configured otherwise, every disturbance in the sea (a block broken,
 * an explosion, a falling block) opens a hollow in the surface that the levelling then carries across the sea for
 * good; in a sea four kilometres deep and thousands of blocks across that never settles and eats the server's ticks.
 * In the deep world the ocean is kept infinite: nothing taken from it is consumed, and its surface never drains.
 * Only for the running server, and only in memory: the player's own Flowing Fluids file is left as it is.
 */
public final class FlowingFluidsCompat {
    private FlowingFluidsCompat() {
    }

    public static void onServerStarted(ServerStartedEvent event) {
        if (!ModList.get().isLoaded("flowing_fluids") || !DeepWorld.active() || !Config.INFINITE_OCEAN.get()) return;
        try {
            Class<?> ff = Class.forName("traben.flowing_fluids.FlowingFluids");
            var field = ff.getDeclaredField("config");
            field.setAccessible(true);
            Object config = field.get(null);
            Class<?> c = config.getClass();
            float consume = c.getField("infiniteWaterBiomeNonConsumeChance").getFloat(config);
            float drain = c.getField("infiniteWaterBiomeDrainSurfaceChance").getFloat(config);
            c.getField("infiniteWaterBiomeNonConsumeChance").setFloat(config, 1.0F);
            c.getField("infiniteWaterBiomeDrainSurfaceChance").setFloat(config, 0.0F);
            if (c.getField("oceanRiverSwampRefillChance").getFloat(config) < 1.0F) c.getField("oceanRiverSwampRefillChance").setFloat(config, 1.0F);
            FtsDeepWaters.LOG.info("Flowing Fluids: the deep world's oceans kept infinite (non-consume {} -> 1.0, surface drain {} -> 0.0) for this server",
                    consume, drain);
        } catch (ReflectiveOperationException | RuntimeException e) {
            FtsDeepWaters.LOG.warn("Flowing Fluids found but its settings could not be read; oceans may drain: {}", e.toString());
        }
    }
}
