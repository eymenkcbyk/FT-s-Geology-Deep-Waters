package com.jeladastudios.ftsdeepwaters.client.particle;

import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleTypes;

/**
 * An exhaled bubble. It rises faster as it goes, wobbles, and swells: the gas in it expands as the pressure on it falls,
 * so a bubble from 30 m is four times its volume when it breaks the surface.
 */
public final class RegulatorBubble extends WaterParticle {
    private final float baseSize;
    private final double startDepth;
    private final double wobble;

    public RegulatorBubble(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, sprites, 0.9F);
        lifetime = 400;
        baseSize = 0.05F + random.nextFloat() * 0.08F;
        quadSize = baseSize;
        xd = dx;
        yd = dy;
        zd = dz;
        startDepth = Math.max(0.0, Pressure.depthAt(level, new net.minecraft.world.phys.Vec3(x, y, z)));
        wobble = random.nextDouble() * 10.0;
        setColor(0.88F, 0.96F, 1.0F);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        if (!inWater()) {
            level.addParticle(ParticleTypes.BUBBLE_POP, x, y, z, 0, 0, 0);
            remove();
            return;
        }
        yd = Math.min(0.11 + baseSize, yd + 0.006);
        xd *= 0.9;
        zd *= 0.9;
        double w = age * 0.35 + wobble;
        x += xd + Math.sin(w) * 0.008;
        y += yd;
        z += zd + Math.cos(w * 1.3) * 0.008;
        if (age % 10 == 0) {
            double depth = Math.max(0.0, Pressure.depthAt(level, new net.minecraft.world.phys.Vec3(x, y, z)));
            quadSize = baseSize * (float) Math.cbrt((Pressure.SURFACE + startDepth / 10.0) / (Pressure.SURFACE + depth / 10.0));
        }
        alpha = Math.min(peakAlpha, age / 3.0F);
    }
}
