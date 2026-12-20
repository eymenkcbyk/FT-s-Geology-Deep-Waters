package com.jeladastudios.ftsdeepwaters.client.particle;

import com.jeladastudios.ftsdeepwaters.registry.ModParticles;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** The sprite sheets of the particles, kept so the spawner can make particles that carry more than a type can. */
public final class Sprites {
    public static SpriteSet snow, bubble, silt, glow;

    private Sprites() {
    }

    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.MARINE_SNOW.get(), s -> {
            snow = s;
            return (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, dx, dy, dz) -> new MarineSnow(level, x, y, z, s);
        });
        event.registerSpriteSet(ModParticles.REGULATOR_BUBBLE.get(), s -> {
            bubble = s;
            return (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, dx, dy, dz) -> new RegulatorBubble(level, x, y, z, dx, dy, dz, s);
        });
        event.registerSpriteSet(ModParticles.SILT.get(), s -> {
            silt = s;
            return (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, dx, dy, dz) -> new Silt(level, x, y, z, dx, dy, dz, 0x6b5a48, s);
        });
        event.registerSpriteSet(ModParticles.PLANKTON_GLOW.get(), s -> {
            glow = s;
            return (ParticleProvider<SimpleParticleType>) (t, level, x, y, z, dx, dy, dz) -> new PlanktonGlow(level, x, y, z, s);
        });
    }
}
