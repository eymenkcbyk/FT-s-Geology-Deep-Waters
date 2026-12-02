package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Geology's one step from metres to blocks: every height of the relief world goes through it. */
@Mixin(value = ReliefGround.class, remap = false)
public abstract class ReliefGroundMixin {
    @Inject(method = "blocks", at = @At("HEAD"), cancellable = true)
    private static void fts_deepwaters$deepSea(double metres, CallbackInfoReturnable<Double> cir) {
        if (DeepWorld.active()) cir.setReturnValue(DeepWorld.blocks(metres));
    }
}
