package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.client.Underwater;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The twilight of the open sea. Minecraft's water takes one level of skylight a block, so with Geology's ten metres to
 * the block the sea is black from 150 m. Real daylight fades much more slowly: through the twilight zone a diver still
 * sees shapes to near a kilometre. Under water, the lightmap gets a floor that falls away with depth.
 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @Inject(method = "getBrightness", at = @At("RETURN"), cancellable = true)
    private static void fts_deepwaters$twilight(DimensionType type, int level, CallbackInfoReturnable<Float> cir) {
        float floor = Underwater.twilight();
        if (floor > 0) cir.setReturnValue(Math.max(cir.getReturnValueF(), floor + (1 - floor) * cir.getReturnValueF()));
    }
}
