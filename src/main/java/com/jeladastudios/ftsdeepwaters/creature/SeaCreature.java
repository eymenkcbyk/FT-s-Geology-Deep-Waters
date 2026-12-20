package com.jeladastudios.ftsdeepwaters.creature;

import com.jeladastudios.ftsdeepwaters.creature.goal.AmbushGoal;
import com.jeladastudios.ftsdeepwaters.creature.goal.CruiseGoal;
import com.jeladastudios.ftsdeepwaters.creature.goal.ReturnToBandGoal;
import com.jeladastudios.ftsdeepwaters.creature.goal.ScavengeGoal;
import com.jeladastudios.ftsdeepwaters.creature.goal.SchoolGoal;
import com.jeladastudios.ftsdeepwaters.creature.goal.SwimAttackGoal;
import com.jeladastudios.ftsdeepwaters.creature.goal.WalkFloorGoal;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreathAirGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Every species of the mod is this one entity, told apart by its {@link CreatureData}: the goals it gets, how it moves,
 * what it does when touched or hurt all follow from that description.
 */
public class SeaCreature extends WaterAnimal implements GeoEntity {
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(SeaCreature.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> RETRACTED = SynchedEntityData.defineId(SeaCreature.class, EntityDataSerializers.BOOLEAN);

    private final CreatureData data;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private BlockPos home;
    private int abilityCooldown;
    private int retractTicks;

    public SeaCreature(EntityType<? extends SeaCreature> type, Level level) {
        super(type, level);
        this.data = ModEntities.data(type);
        if (data.walker() || data.sessile()) {
            this.moveControl = new MoveControl(this);
        } else {
            this.moveControl = new SwimMoveControl(this);
            this.lookControl = new SmoothSwimmingLookControl(this, 10);
        }
        this.xpReward = data.sizeRank() + 1;
        // The air supply was set inside Entity's constructor, possibly before the data could be read: set it again.
        this.setAirSupply(this.getMaxAirSupply());
    }

    public CreatureData data() {
        return d();
    }

    /** The description; asked for during construction too, before the field is set. */
    private CreatureData d() {
        return data != null ? data : ModEntities.data(this.getType());
    }

    public static AttributeSupplier.Builder attributes(CreatureData d) {
        return WaterAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, d.health)
                .add(Attributes.MOVEMENT_SPEED, d.walker() ? 0.25 * d.speed : d.speed)
                .add(Attributes.ATTACK_DAMAGE, Math.max(0.5, d.damage))
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, d.sizeRank() >= 3 ? 0.9 : d.sizeRank() * 0.2);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SCALE, 1.0F);
        builder.define(RETRACTED, false);
    }

    public float scale() {
        return this.entityData.get(SCALE);
    }

    public boolean retracted() {
        return this.entityData.get(RETRACTED);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        CreatureData d = d();
        return d.walker() || d.sessile() ? new GroundPathNavigation(this, level) : new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        CreatureData d = d();
        if (d.boss) return;
        if (d.sessile()) return;
        if (d.has("breathes_air")) this.goalSelector.addGoal(0, new BreathAirGoal(this));
        this.goalSelector.addGoal(1, new ReturnToBandGoal(this));
        if (d.aggression >= 1 && d.damage > 0) this.goalSelector.addGoal(2, new SwimAttackGoal(this));
        if (d.has("ambush")) this.goalSelector.addGoal(3, new AmbushGoal(this));
        if (d.has("scavenger")) this.goalSelector.addGoal(4, new ScavengeGoal(this));
        if (d.walker()) this.goalSelector.addGoal(5, new WalkFloorGoal(this));
        else if ("school".equals(d.archetype) || d.group[1] >= 6) this.goalSelector.addGoal(5, new SchoolGoal(this));
        else this.goalSelector.addGoal(6, new CruiseGoal(this));

        if (d.aggression >= 1 && d.damage > 0) this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        if (d.aggression >= 2) {
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false, this::isPrey));
        }
        if (d.aggression >= 3) {
            this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 40, true, false, this::huntsDiver));
        }
    }

    /** Smaller swimmers it can catch: the mod's prey species and the vanilla fish. */
    private boolean isPrey(LivingEntity e) {
        if (e == this || !e.isInWater()) return false;
        if (e instanceof SeaCreature other) return other.d().prey && other.d().sizeRank() < this.data.sizeRank() && other.getType() != this.getType();
        return e instanceof AbstractFish && this.data.sizeRank() >= 1;
    }

    /** A shark goes for a diver that bleeds; a squid pack for one alone in the dark. */
    private boolean huntsDiver(LivingEntity e) {
        if (!(e instanceof Player p) || p.isCreative() || p.isSpectator() || !p.isInWater() || level().getDifficulty() == Difficulty.PEACEFUL) return false;
        if (d().has("smell_blood")) return p.getHealth() < p.getMaxHealth() * 0.7F;
        return level().getSkyDarken() >= 4 || this.getY() < 30;
    }

    @Override
    public void travel(Vec3 input) {
        if (this.isEffectiveAi() && this.isInWater() && !d().walker() && !d().sessile()) {
            this.moveRelative(this.getSpeed(), input);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
            if (d().has("drift")) this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
        } else {
            super.travel(input);
        }
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return d().has("breathes_air") && super.canDrownInFluidType(type);
    }

    @Override
    protected void handleAirSupply(int air) {
        if (!d().has("breathes_air")) {
            super.handleAirSupply(air);
            return;
        }
        if (this.isAlive() && this.isInWaterOrBubble()) {
            this.setAirSupply(air - 1);
            if (this.getAirSupply() == -20) {
                this.setAirSupply(0);
                this.hurt(this.damageSources().drown(), 2.0F);
            }
        } else {
            this.setAirSupply(this.getMaxAirSupply());
        }
    }

    @Override
    public int getMaxAirSupply() {
        CreatureData d = d();
        return d != null && d.has("breathes_air") ? 6000 : super.getMaxAirSupply();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (abilityCooldown > 0) abilityCooldown--;
        if (!this.isInWater() && this.onGround() && !d().has("breathes_air") && this.random.nextFloat() < 0.05F) {
            this.setDeltaMovement(this.getDeltaMovement().add((random.nextFloat() * 2 - 1) * 0.05, 0.4, (random.nextFloat() * 2 - 1) * 0.05));
            this.playSound(SoundEvents.COD_FLOP, 0.6F, 1.0F);
        }
        if (d().has("sting_touch") || d().has("venom_touch") && this.random.nextInt(4) == 0) touch();
        if (d().has("shock") && this.tickCount % 30 == 0) shock();
        if (d().has("surface")) holdSurface();
        if (d().has("retract")) watchForTouch();
        if (d().has("thief") && this.tickCount % 20 == 0) steal();
        if (d().has("sand") && this.random.nextInt(2400) == 0) this.spawnAtLocation(new ItemStack(Items.SAND));
        if (d().has("song") && this.random.nextInt(900) == 0) this.playSound(com.jeladastudios.ftsdeepwaters.registry.ModSounds.WHALE_SONG.get(), 6.0F, 0.9F + random.nextFloat() * 0.2F);
        if (d().has("pressure_fragile") && this.getY() > d().top() + 80 && this.tickCount % 20 == 0) this.hurt(this.damageSources().generic(), 1.0F);
        if (d().has("lure") && this.tickCount % 10 == 0) lure();
        if (d().has("curious") && this.tickCount % 40 == 0) curious();
    }

    /** Stinging cells on everything that brushes against it. Gear covers the skin: a wetsuit halves the sting. */
    private void touch() {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(d().has("drift") ? 0.6 : 0.15), x -> x != this && !(x instanceof SeaCreature))) {
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            boolean suit = e.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof com.jeladastudios.ftsdeepwaters.item.WetsuitItem;
            if (d().has("sting_touch")) {
                e.hurt(this.damageSources().mobAttack(this), (float) d().damage * (suit ? 0.5F : 1.0F));
                e.addEffect(new MobEffectInstance(MobEffects.POISON, suit ? 60 : 160, d().damage >= 4 ? 1 : 0));
            } else {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                e.hurt(this.damageSources().mobAttack(this), 1.0F);
            }
        }
    }

    /**
     * An electric ray or eel: a discharge through the water around it. It numbs as much as it hurts, and a diver in a
     * hard suit or a hull feels nothing.
     */
    private void shock() {
        if (!(level() instanceof ServerLevel s)) return;
        boolean any = false;
        for (LivingEntity e : s.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(1.5), x -> x != this && !(x instanceof SeaCreature) && x.isInWater())) {
            if (e instanceof Player p && (p.isCreative() || p.isSpectator() || com.jeladastudios.ftsdeepwaters.dive.Diving.sheltered(p))) continue;
            e.hurt(this.damageSources().lightningBolt(), (float) Math.max(1.0, d().damage));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            any = true;
        }
        if (any) {
            s.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() / 2, getZ(), 12, 0.6, 0.4, 0.6, 0.2);
            this.playSound(SoundEvents.BEEHIVE_WORK, 0.8F, 2.0F);
        }
    }

    /** A man o' war rides on the surface. */
    private void holdSurface() {
        BlockPos at = this.blockPosition();
        if (level().getFluidState(at.above()).is(FluidTags.WATER)) this.setDeltaMovement(this.getDeltaMovement().add(0, 0.02, 0));
        else this.setDeltaMovement(this.getDeltaMovement().multiply(1, 0.5, 1));
    }

    /** Tube worms pull their plumes in when anything comes close. */
    private void watchForTouch() {
        boolean near = !level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.0), x -> x != this && !(x instanceof SeaCreature s && s.getType() == this.getType())).isEmpty();
        if (near) retractTicks = 100;
        else if (retractTicks > 0) retractTicks--;
        if (retracted() != retractTicks > 0) this.entityData.set(RETRACTED, retractTicks > 0);
    }

    /** An octopus takes what lies on the floor near it and keeps it until it dies. */
    private void steal() {
        if (!this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) return;
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(4.0))) {
            if (item.isInWater() && !item.hasPickUpDelay()) {
                this.setItemSlot(EquipmentSlot.MAINHAND, item.getItem().copyWithCount(1));
                this.setGuaranteedDrop(EquipmentSlot.MAINHAND);
                this.setPersistenceRequired();
                item.getItem().shrink(1);
                if (item.getItem().isEmpty()) item.discard();
                return;
            }
        }
    }

    /** The angler's light draws small fish in. */
    private void lure() {
        for (SeaCreature s : level().getEntitiesOfClass(SeaCreature.class, this.getBoundingBox().inflate(10.0), x -> x.d().prey && x.d().sizeRank() == 0 && x != this)) {
            s.getMoveControl().setWantedPosition(getX(), getY() + getBbHeight(), getZ(), 0.6);
        }
    }

    /** Some deep things come to look at a diver's light. */
    private void curious() {
        Player p = level().getNearestPlayer(this, 12.0);
        if (p != null && p.isInWater() && this.distanceTo(p) > 3.0) this.getMoveControl().setWantedPosition(p.getX(), p.getEyeY(), p.getZ(), 0.4);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A crab nudged into a slope by its neighbours climbs out; it does not choke in the rock.
        if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            if (!level().isClientSide) setPos(getX(), getY() + 0.6, getZ());
            return false;
        }
        if (retracted() && d().has("curl")) amount *= 0.3F;
        boolean hurt = super.hurt(source, amount);
        if (!hurt || level().isClientSide) return hurt;
        Entity attacker = source.getEntity();
        if (d().has("curl")) retractTicks = 80;
        if (d().has("venom_touch") && attacker instanceof LivingEntity l && source.getDirectEntity() == attacker && l.getMainHandItem().isEmpty()) {
            l.addEffect(new MobEffectInstance(MobEffects.POISON, 240, 1));
        }
        if (abilityCooldown == 0 && level() instanceof ServerLevel s) {
            if (d().has("ink")) cloud(s, ParticleTypes.SQUID_INK, MobEffects.BLINDNESS, 60);
            else if (d().has("glow_cloud")) cloud(s, ParticleTypes.GLOW_SQUID_INK, MobEffects.BLINDNESS, 40);
            else if (d().has("slime")) cloud(s, ParticleTypes.ITEM_SLIME, MobEffects.MOVEMENT_SLOWDOWN, 120);
            if (d().has("ink") || d().has("glow_cloud") || d().has("slime")) abilityCooldown = 100;
        }
        if (d().aggression == 0 && attacker != null) {
            Vec3 away = this.position().subtract(attacker.position()).normalize().scale(8.0);
            this.getMoveControl().setWantedPosition(getX() + away.x, getY() + away.y * 0.3, getZ() + away.z, 2.0);
        }
        return hurt;
    }

    private void cloud(ServerLevel s, net.minecraft.core.particles.ParticleOptions particle, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks) {
        s.sendParticles(particle, getX(), getY() + getBbHeight() / 2, getZ(), 40, 0.6, 0.6, 0.6, 0.05);
        for (LivingEntity e : s.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(3.0), x -> x != this && !(x instanceof SeaCreature))) {
            e.addEffect(new MobEffectInstance(effect, ticks, effect == MobEffects.MOVEMENT_SLOWDOWN ? 2 : 0));
            if (effect == MobEffects.MOVEMENT_SLOWDOWN) e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 1));
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && d().hasAnimation("attack")) this.triggerAnim("action", "attack");
        return hit;
    }

    @Override
    public boolean isPushable() {
        return !d().sessile() && super.isPushable();
    }

    @Override
    public boolean isNoGravity() {
        return d().sessile() || super.isNoGravity();
    }

    @Override
    public void push(Entity entity) {
        if (!d().sessile()) super.push(entity);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        this.entityData.set(SCALE, 0.88F + this.random.nextFloat() * 0.24F);
        if (d().has("home") || d().sessile()) home = this.blockPosition();
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    /** Where it should be by day or night: the lanternfish and the squid rise to the surface after dark. */
    public int[] band() {
        if (d().has("migrate") && level().getSkyDarken() >= 4) {
            return new int[]{Math.min(61, d().top() + 25), Math.max(d().bottom(), d().top() - 10)};
        }
        int top = Math.min(61, d().top());
        return new int[]{top, Math.min(d().bottom(), top - 2)};
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Scale", scale());
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Scale")) this.entityData.set(SCALE, tag.getFloat("Scale"));
        if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (d().plan) {
            case "octopus", "squid" -> SoundEvents.SQUID_HURT;
            case "turtle" -> SoundEvents.TURTLE_HURT;
            case "whale" -> SoundEvents.DOLPHIN_HURT;
            case "jelly", "man_o_war", "siphonophore", "tube_worms", "sea_pig" -> SoundEvents.SLIME_SQUISH_SMALL;
            default -> SoundEvents.COD_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (d().plan) {
            case "octopus", "squid" -> SoundEvents.SQUID_DEATH;
            case "turtle" -> SoundEvents.TURTLE_DEATH;
            case "whale" -> SoundEvents.DOLPHIN_DEATH;
            case "jelly", "man_o_war", "siphonophore", "tube_worms", "sea_pig" -> SoundEvents.SLIME_DEATH_SMALL;
            default -> SoundEvents.COD_DEATH;
        };
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.FISH_SWIM;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return d().group[1];
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !this.hasCustomName() && this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
    }

    // ---------------------------------------------------------------- GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String id = d().id;
        RawAnimation swim = RawAnimation.begin().thenLoop("animation." + id + ".swim");
        RawAnimation idle = RawAnimation.begin().thenLoop("animation." + id + ".idle");
        RawAnimation retract = RawAnimation.begin().thenPlayAndHold("animation." + id + ".retract");
        boolean canRetract = d().hasAnimation("retract");
        controllers.add(new AnimationController<>(this, "move", 6, state -> {
            if (canRetract && retracted()) return state.setAndContinue(retract);
            boolean moving = this.getDeltaMovement().lengthSqr() > 2.5E-5 || state.isMoving();
            return state.setAndContinue(moving && d().hasAnimation("swim") ? swim : idle);
        }).setAnimationSpeedHandler(c -> 0.7 + Math.min(1.3, c.getDeltaMovement().length() * 8.0)));
        if (d().hasAnimation("attack")) {
            controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP)
                    .triggerableAnim("attack", RawAnimation.begin().thenPlay("animation." + id + ".attack")));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public static boolean inRange(CreatureData d, int y) {
        int top = Math.min(62, d.top());
        return y <= top && y >= Math.min(d.bottom(), top - 2);
    }

    static double clampY(double y, int top, int bottom) {
        return Mth.clamp(y, bottom + 1.0, top - 0.5);
    }
}
