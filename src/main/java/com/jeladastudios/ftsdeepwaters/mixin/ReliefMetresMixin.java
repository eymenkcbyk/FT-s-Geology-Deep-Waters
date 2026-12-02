package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsdeepwaters.world.SeafloorRelief;
import com.jeladastudios.ftsgeology.tectonics.GeologyParams;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Geology's ground in metres, before it becomes blocks: the deep sea's relief goes in here. */
@Mixin(value = ReliefGround.class, remap = false)
public abstract class ReliefMetresMixin {
    @Inject(method = "metres(JLcom/jeladastudios/ftsgeology/tectonics/GeologyParams;II[D[DZ)D", at = @At("RETURN"), cancellable = true)
    private static void fts_deepwaters$seafloor(long seed, GeologyParams p, int x, int z, double[] fields, double[] classes, boolean texture,
                                                CallbackInfoReturnable<Double> cir) {
        if (DeepWorld.active()) cir.setReturnValue(SeafloorRelief.apply(seed, x, z, cir.getReturnValueD()));
    }
}
