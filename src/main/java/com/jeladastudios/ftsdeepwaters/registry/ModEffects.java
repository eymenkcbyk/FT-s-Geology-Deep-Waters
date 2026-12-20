package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(net.minecraft.core.registries.Registries.MOB_EFFECT, FtsDeepWaters.ID);
    /** Wax in the ears: the siren's song does not reach. */
    public static final DeferredHolder<MobEffect, MobEffect> PLUGGED_EARS = EFFECTS.register("plugged_ears", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xE8C25A) {
    });

    private ModEffects() {
    }
}
