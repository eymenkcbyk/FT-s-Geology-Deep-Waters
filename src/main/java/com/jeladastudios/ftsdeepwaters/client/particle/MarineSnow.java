package com.jeladastudios.ftsdeepwaters.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;

/** Flakes of dead plankton and dust sinking through the water column: the light off them shows how dark it is. */
public final class MarineSnow extends WaterParticle {
    private final double phase;

    public MarineSnow(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites, 0.55F + level.random.nextFloat() * 0.35F);
        lifetime = 260 + random.nextInt(260);
        quadSize = 0.035F + random.nextFloat() * 0.045F;
        float grey = 0.78F + random.nextFloat() * 0.18F;
        setColor(grey, grey * 1.01F, grey * 0.96F);
        yd = -0.0015 - random.nextFloat() * 0.003;
        phase = random.nextDouble() * Math.PI * 2;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime || !inWater()) {
            remove();
            return;
        }
        double t = age * 0.03 + phase;
        x += Math.sin(t) * 0.0025;
        z += Math.cos(t * 0.8) * 0.0025;
        y += yd;
        roll += 0.004F;
        oRoll = roll;
        fade();
    }
}
