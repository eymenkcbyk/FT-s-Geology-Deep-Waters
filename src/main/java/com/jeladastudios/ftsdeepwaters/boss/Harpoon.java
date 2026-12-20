package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A barbed steel shaft from a pneumatic gun. Keeps its speed under water far better than an arrow, and can be picked up again. */
public class Harpoon extends AbstractArrow {
    public Harpoon(EntityType<? extends Harpoon> type, Level level) {
        super(type, level);
    }

    public Harpoon(Level level, LivingEntity shooter) {
        super(ModEntities.HARPOON.get(), shooter, level, new ItemStack(ModItems.HARPOON.get()), null);
        setBaseDamage(4.5);
    }

    @Override
    protected float getWaterInertia() {
        return 0.97F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && isInWater() && !inGround) level().addParticle(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 0, 0, 0);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.HARPOON.get());
    }
}
