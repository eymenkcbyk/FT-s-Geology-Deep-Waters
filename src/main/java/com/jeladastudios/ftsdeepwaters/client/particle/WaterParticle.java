package com.jeladastudios.ftsdeepwaters.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;

/** A particle that lives only in water, drawn on the translucent sheet every shader pack knows how to draw. */
public abstract class WaterParticle extends TextureSheetParticle {
    protected final float peakAlpha;

    protected WaterParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, float alpha) {
        super(level, x, y, z);
        this.peakAlpha = alpha;
        this.alpha = 0.0F;
        this.hasPhysics = false;
        pickSprite(sprites);
    }

    protected boolean inWater() {
        return level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    /** Fades in over the first tenth of its life and out over the last third. */
    protected void fade() {
        float t = (float) age / lifetime;
        alpha = peakAlpha * Math.min(1.0F, Math.min(t * 10.0F, (1.0F - t) * 3.0F));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
