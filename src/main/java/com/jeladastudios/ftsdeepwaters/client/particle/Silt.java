package com.jeladastudios.ftsdeepwaters.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;

/** Sediment kicked off the floor: a soft cloud the colour of the bottom, spreading and settling back. */
public final class Silt extends WaterParticle {
    private final float grow;

    public Silt(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, int rgb, SpriteSet sprites) {
        super(level, x, y, z, sprites, 0.55F + level.random.nextFloat() * 0.25F);
        lifetime = 90 + random.nextInt(110);
        quadSize = 0.22F + random.nextFloat() * 0.3F;
        grow = 1.004F + random.nextFloat() * 0.004F;
        // Stirred sediment hangs paler and greyer than the bed it came off.
        float shade = 0.9F + random.nextFloat() * 0.2F;
        float r = (((rgb >> 16) & 255) / 255F * 0.6F + 0.36F) * shade, g = (((rgb >> 8) & 255) / 255F * 0.6F + 0.36F) * shade,
                b = ((rgb & 255) / 255F * 0.6F + 0.34F) * shade;
        setColor(Math.min(1, r), Math.min(1, g), Math.min(1, b));
        xd = dx;
        yd = dy;
        zd = dz;
        roll = random.nextFloat() * 6.28F;
        oRoll = roll;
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
        xd *= 0.93;
        zd *= 0.93;
        yd = yd * 0.9 - 0.0006;
        x += xd;
        y += yd;
        z += zd;
        if (!inWater()) y -= yd;
        quadSize *= grow;
        fade();
    }
}
