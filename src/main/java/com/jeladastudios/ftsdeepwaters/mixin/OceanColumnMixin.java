package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Geology's volcanic islands and seamounts find the sea floor under each column by looking down at most 200 blocks
 * from the surface. In the deep world the floor round an island is often deeper than that: those columns were left
 * unbuilt, and the island's submarine flank broke off in walls a hundred and fifty blocks sheer wherever the floor
 * dropped past the limit. Here it looks all the way down.
 */
@Mixin(targets = "com.jeladastudios.ftsgeology.volcano.OceanColumn", remap = false)
public abstract class OceanColumnMixin {
    @ModifyConstant(method = "seabed", constant = @Constant(intValue = 200))
    private static int fts_deepwaters$lookDeeper(int reach) {
        return DeepWorld.active() ? 1100 : reach;
    }
}
