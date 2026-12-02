package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, FtsDeepWaters.ID);
    public static final RegistryObject<SimpleParticleType> MARINE_SNOW = TYPES.register("marine_snow", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> REGULATOR_BUBBLE = TYPES.register("regulator_bubble", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SILT = TYPES.register("silt", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> PLANKTON_GLOW = TYPES.register("plankton_glow", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
