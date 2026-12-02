package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Geology gives every sea floor deeper than 2500 m a continentalness of -1.05: exactly where the overworld's biome table
 * turns from deep ocean to mushroom fields. The abyss came out as mushroom fields, and nothing that belongs in the ocean
 * was placed or spawned there. In a deep world it is kept just inside the deep ocean.
 */
@Mixin(value = ReliefGround.class, remap = false)
public abstract class ReliefContinentsMixin {
    @Inject(method = "continents", at = @At("RETURN"), cancellable = true)
    private static void fts_deepwaters$deepOcean(double[] fields, double metres, CallbackInfoReturnable<Double> cir) {
        if (DeepWorld.active() && cir.getReturnValueD() < -1.0) cir.setReturnValue(-1.0);
    }
}
