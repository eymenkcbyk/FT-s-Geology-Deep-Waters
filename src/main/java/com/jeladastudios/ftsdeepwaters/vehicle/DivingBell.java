package com.jeladastudios.ftsdeepwaters.vehicle;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A wet diving bell on a cable: lowered from a ship, or from the edge of a quay, its open bottom holding a pocket of air
 * at the pressure of the depth it hangs at. Divers breathe from it without using their cylinders, but the depth is
 * theirs to answer for. A Small Ships vessel it is hung from carries it along as it sails.
 */
public class DivingBell extends Entity implements GeoEntity {
    public static final double MAX_CABLE = 18.0;
    private static final EntityDataAccessor<Float> CABLE = SynchedEntityData.defineId(DivingBell.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> ANCHOR_ENTITY = SynchedEntityData.defineId(DivingBell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> ANCHOR_POS = SynchedEntityData.defineId(DivingBell.class, EntityDataSerializers.BLOCK_POS);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID anchorUuid;
    private Vec3 offset = Vec3.ZERO;

    public DivingBell(EntityType<? extends DivingBell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(CABLE, 1.0F);
        builder.define(ANCHOR_ENTITY, -1);
        builder.define(ANCHOR_POS, BlockPos.ZERO);
    }

    public void hang(@Nullable Entity ship, BlockPos pier) {
        if (ship != null) {
            anchorUuid = ship.getUUID();
            entityData.set(ANCHOR_ENTITY, ship.getId());
            offset = position().subtract(ship.position()).multiply(1, 0, 1);
        }
        entityData.set(ANCHOR_POS, pier);
        entityData.set(CABLE, (float) Math.max(1.0, pier.getY() + 1 - getY()));
    }

    /** The point the cable hangs from. */
    public Vec3 anchor() {
        Entity ship = level().getEntity(entityData.get(ANCHOR_ENTITY));
        if (ship != null) return ship.position().add(offset).add(0, ship.getBbHeight() * 0.5, 0);
        BlockPos p = entityData.get(ANCHOR_POS);
        return new Vec3(getX(), p.getY() + 1.0, getZ());
    }

    public float cable() {
        return entityData.get(CABLE);
    }

    public void winch(int direction) {
        entityData.set(CABLE, (float) Mth.clamp(cable() + direction * 0.25, 0.5, MAX_CABLE));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && anchorUuid != null && entityData.get(ANCHOR_ENTITY) < 0) {
            Entity ship = ((ServerLevel) level()).getEntity(anchorUuid);
            if (ship != null) entityData.set(ANCHOR_ENTITY, ship.getId());
        }
        Vec3 a = anchor();
        Vec3 target = new Vec3(a.x, a.y - cable() - getBbHeight(), a.z);
        Vec3 pull = target.subtract(position());
        setDeltaMovement(getDeltaMovement().scale(0.7).add(pull.scale(0.08)));
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide) return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        int i = getPassengers().indexOf(passenger);
        move.accept(passenger, getX() + (i == 0 ? 0.35 : -0.35), getY() + 0.25 + (passenger instanceof net.minecraft.world.entity.player.Player ? -0.35 : 0.0), getZ());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(getX(), getY() - 0.6, getZ());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (source.getEntity() instanceof Player p && getPassengers().isEmpty()) {
            if (!p.isCreative()) spawnAtLocation(new ItemStack(ModItems.DIVING_BELL.get()));
            discard();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.DIVING_BELL.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Cable", cable());
        if (anchorUuid != null) tag.putUUID("Ship", anchorUuid);
        tag.putLong("Pier", entityData.get(ANCHOR_POS).asLong());
        tag.putDouble("OffX", offset.x);
        tag.putDouble("OffZ", offset.z);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(CABLE, tag.getFloat("Cable"));
        if (tag.hasUUID("Ship")) anchorUuid = tag.getUUID("Ship");
        entityData.set(ANCHOR_POS, BlockPos.of(tag.getLong("Pier")));
        offset = new Vec3(tag.getDouble("OffX"), 0, tag.getDouble("OffZ"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "sway", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop("animation.diving_bell.idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
