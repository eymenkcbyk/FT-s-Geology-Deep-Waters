package com.jeladastudios.ftsdeepwaters.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The surface rule that lays the bedrock floor measures from the bottom of the generator's noise (Y=-64), and calls
 * everything at or under it bedrock. Where the world itself goes deeper than its noise, that would turn the floor of
 * the deep sea to bedrock; there the rule is left out, and the generator lays the bedrock under its own rock.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$VerticalGradientConditionSource")
public abstract class BedrockFloorRuleMixin {
    @Shadow
    @Final
    private ResourceLocation randomName;

    @Inject(method = "apply(Lnet/minecraft/world/level/levelgen/SurfaceRules$Context;)Lnet/minecraft/world/level/levelgen/SurfaceRules$Condition;",
            at = @At("HEAD"), cancellable = true)
    private void fts_deepwaters$noFloorAboveTheDeep(SurfaceRules.Context context, CallbackInfoReturnable<SurfaceRules.Condition> cir) {
        if (!this.randomName.getPath().equals("bedrock_floor")) return;
        SurfaceContextAccess access = (SurfaceContextAccess) (Object) context;
        if (access.fts_deepwaters$chunk().getMinBuildHeight() < access.fts_deepwaters$context().getMinGenY()) {
            cir.setReturnValue(() -> false);
        }
    }
}
