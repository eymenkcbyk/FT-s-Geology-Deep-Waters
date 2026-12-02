package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsgeology.worldgen.lithology.Lithology;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * The rock under a column. Geology ends it in bedrock at Y=-64; under a deep sea the bedrock follows the sea floor
 * down instead, so the floor of a trench is rock and not the world's bottom laid bare.
 */
@Mixin(targets = "com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator$Deep", remap = false)
public abstract class ReliefDeepMixin {
    @Shadow
    @Final
    private int[] top;

    @ModifyConstant(method = "at", constant = @Constant(intValue = -59))
    private int fts_deepwaters$bedrockFade(int vanilla, int k, int y, Lithology.Cursor cur) {
        return DeepWorld.bedrockTop(this.top[k]) + 5;
    }

    @ModifyConstant(method = "at", constant = @Constant(intValue = -64))
    private int fts_deepwaters$bedrockTop(int vanilla, int k, int y, Lithology.Cursor cur) {
        return DeepWorld.bedrockTop(this.top[k]);
    }
}
