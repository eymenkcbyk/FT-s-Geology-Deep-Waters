package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, FtsDeepWaters.ID);
    /** Wax in the ears: the siren's song does not reach. */
    public static final RegistryObject<MobEffect> PLUGGED_EARS = EFFECTS.register("plugged_ears", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xE8C25A) {
    });

    private ModEffects() {
    }
}
