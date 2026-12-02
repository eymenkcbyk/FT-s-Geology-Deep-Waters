package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.CoralFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.KelpFeature;
import net.minecraft.world.level.levelgen.feature.SeaPickleFeature;
import net.minecraft.world.level.levelgen.feature.SeagrassFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kelp, seagrass, coral and sea pickles live on light. None is set on a floor the sun does not reach. */
@Mixin({KelpFeature.class, SeagrassFeature.class, CoralFeature.class, SeaPickleFeature.class})
public abstract class DarkFloorPlantsMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void fts_deepwaters$onlyInTheLight(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> cir) {
        if (!DeepWorld.active()) return;
        BlockPos at = context.origin();
        int floor = context.level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ());
        if (floor < DeepWorld.LIGHT_FLOOR) cir.setReturnValue(false);
    }
}
