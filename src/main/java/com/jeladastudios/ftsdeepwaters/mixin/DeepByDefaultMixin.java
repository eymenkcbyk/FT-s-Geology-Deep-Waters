package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.Config;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A dedicated server left at the default level-type makes Geology's relief world; with this mod it makes the deep one,
 * which is the same world with its oceans taken down to the abyss. An explicit level-type is always kept.
 */
@Mixin(value = ReliefDefault.class, remap = false)
public abstract class DeepByDefaultMixin {
    @Inject(method = "levelType", at = @At("RETURN"), cancellable = true)
    private static void fts_deepwaters$deep(String asked, CallbackInfoReturnable<String> cir) {
        if (ReliefDefault.LEVEL_TYPE.equals(cir.getReturnValue()) && deepByDefault()) cir.setReturnValue("fts_deepwaters:deep_waters");
    }

    private static boolean deepByDefault() {
        try {
            return Config.DEEP_BY_DEFAULT.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
