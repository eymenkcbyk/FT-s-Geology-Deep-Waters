package com.jeladastudios.ftsdeepwaters.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;

/** Dinoflagellates flashing where the water is disturbed at night: a blue-green spark that lights itself. */
public final class PlanktonGlow extends WaterParticle {
    public PlanktonGlow(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites, 0.9F);
        lifetime = 14 + random.nextInt(30);
        quadSize = 0.08F + random.nextFloat() * 0.09F;
        float g = random.nextFloat();
        setColor(0.35F + 0.2F * g, 1.0F, 0.9F + 0.1F * g);
        xd = (random.nextDouble() - 0.5) * 0.01;
        yd = (random.nextDouble() - 0.5) * 0.01;
        zd = (random.nextDouble() - 0.5) * 0.01;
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
        x += xd;
        y += yd;
        z += zd;
        float t = (float) age / lifetime;
        alpha = peakAlpha * (t < 0.15F ? t / 0.15F : (1.0F - t) / 0.85F) * (0.8F + 0.2F * random.nextFloat());
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }
}
