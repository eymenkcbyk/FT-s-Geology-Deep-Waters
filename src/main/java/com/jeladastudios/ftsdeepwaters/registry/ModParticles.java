package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(net.minecraft.core.registries.Registries.PARTICLE_TYPE, FtsDeepWaters.ID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MARINE_SNOW = TYPES.register("marine_snow", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> REGULATOR_BUBBLE = TYPES.register("regulator_bubble", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SILT = TYPES.register("silt", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PLANKTON_GLOW = TYPES.register("plankton_glow", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
