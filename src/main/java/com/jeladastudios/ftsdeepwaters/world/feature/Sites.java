package com.jeladastudios.ftsdeepwaters.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Helpers shared by the lighthouse and the guarded cave. */
public final class Sites {
    private Sites() {
    }

    /**
     * Sets rock where there may be sea. Placed by hand in a running world, a block set straight into water is taken by
     * Flowing Fluids as displacing it, and the water is heaped up elsewhere: an islet set down that way stood under a
     * hill of water. The water is cleared first, quietly, so there is nothing to displace.
     */
    static void fill(WorldGenLevel level, BlockPos at, BlockState state) {
        if (!(level instanceof WorldGenRegion) && !level.getFluidState(at).isEmpty() && state.getFluidState().isEmpty()) {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        level.setBlock(at, state, 2);
    }
}
