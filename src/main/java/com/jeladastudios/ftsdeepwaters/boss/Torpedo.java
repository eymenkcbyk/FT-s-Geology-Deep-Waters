package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A small electric torpedo from a submarine's tube: runs straight for six seconds and bursts on whatever it meets. */
public class Torpedo extends Projectile implements ItemSupplier {
    private static final int LIFE = 120;

    public Torpedo(EntityType<? extends Torpedo> type, Level level) {
        super(type, level);
    }

    public Torpedo(Level level, Entity owner, Vec3 at, Vec3 direction) {
        this(ModEntities.TORPEDO.get(), level);
        setOwner(owner);
        moveTo(at.x, at.y, at.z);
        setDeltaMovement(direction.normalize().scale(1.1));
        float h = (float) direction.horizontalDistance();
        setYRot((float) (Math.atan2(direction.x, direction.z) * 180 / Math.PI));
        setXRot((float) (Math.atan2(direction.y, h) * 180 / Math.PI));
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !level().isClientSide) {
            onHit(hit);
            return;
        }
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (level().isClientSide) {
            level().addParticle(isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.SMOKE, getX() - v.x, getY() - v.y, getZ() - v.z, 0, 0, 0);
        } else if (tickCount > LIFE) {
            burst();
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && e != getOwner() && !e.hasPassenger(getOwner() == null ? this : getOwner());
    }

    @Override
    protected void onHit(HitResult hit) {
        if (hit instanceof EntityHitResult e) e.getEntity().hurt(damageSources().explosion(this, getOwner()), 26.0F);
        burst();
    }

    private void burst() {
        level().explode(this, getX(), getY(), getZ(), 2.5F, Level.ExplosionInteraction.NONE);
        discard();
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.TORPEDO.get());
    }
}
