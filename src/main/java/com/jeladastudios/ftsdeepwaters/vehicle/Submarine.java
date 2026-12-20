package com.jeladastudios.ftsdeepwaters.vehicle;

import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.registry.ModDamage;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A submarine: a sealed cabin at the pressure of the surface, so whoever is inside breathes and stays as at home, at
 * any depth the hull is rated for. Past that the hull strains, then leaks, then gives way all at once.
 *
 * Driven like a boat: the pilot's game moves it and the server follows; ballast takes it up and down. The battery runs
 * the thrusters, the floodlights and the scrubber that keeps the air fit to breathe, and is charged at a dock.
 */
public class Submarine extends Entity implements GeoEntity, HasCustomInventoryScreen {
    public static final int HULL0 = 0, HULL1 = 1, MOTOR = 2, BATTERY0 = 3, BATTERY1 = 4, SONAR = 5, LIGHTS = 6, SCRUBBER = 7, PARTS = 8;
    private static final EntityDataAccessor<Integer> ENERGY = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> INTEGRITY = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CO2 = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LAMPS = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> RATING = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAPACITY = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DEPTH = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.FLOAT);

    public final SubmarineType kind;
    public final SimpleContainer inventory;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final List<BlockPos> lights = new ArrayList<>();
    private double ballast;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot;
    private Vec3 lastPos = Vec3.ZERO;

    public Submarine(EntityType<? extends Submarine> type, Level level, SubmarineType kind) {
        super(type, level);
        this.kind = kind;
        // The hold, and after it, for a work submarine, the slot for its arm's drill bit: last, so older saves keep their places.
        this.inventory = new SimpleContainer(PARTS + kind.cargo + (kind.cargo > 0 ? 1 : 0));
        this.inventory.addListener(c -> refit());
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(ENERGY, 0);
        builder.define(INTEGRITY, 100.0F);
        builder.define(CO2, 0.0F);
        builder.define(LAMPS, false);
        builder.define(RATING, 0);
        builder.define(CAPACITY, 0);
        builder.define(DEPTH, 0.0F);
    }

    // ---------------------------------------------------------------- what the parts make it

    /** Recomputes what the fitted parts give: depth rating, battery size. */
    private void refit() {
        if (level().isClientSide) return;
        int rating = kind.baseDepth + Upgrades.hull(inventory.getItem(HULL0)) + Upgrades.hull(inventory.getItem(HULL1));
        entityData.set(RATING, Math.min(kind.maxDepth, rating));
        int capacity = kind.battery + Upgrades.battery(inventory.getItem(BATTERY0)) + Upgrades.battery(inventory.getItem(BATTERY1));
        entityData.set(CAPACITY, capacity);
        if (energy() > capacity) entityData.set(ENERGY, capacity);
    }

    public int rating() {
        int r = entityData.get(RATING);
        return r == 0 ? kind.baseDepth : r;
    }

    public int capacity() {
        int c = entityData.get(CAPACITY);
        return c == 0 ? kind.battery : c;
    }

    public int energy() {
        return entityData.get(ENERGY);
    }

    public float integrity() {
        return entityData.get(INTEGRITY);
    }

    public float co2() {
        return entityData.get(CO2);
    }

    public boolean lamps() {
        return entityData.get(LAMPS);
    }

    public float depth() {
        return entityData.get(DEPTH);
    }

    public boolean hasSonar(net.minecraft.world.item.Item item) {
        return inventory.getItem(SONAR).is(item);
    }

    /** Adds charge from a dock; returns how much it took. */
    public int charge(int amount) {
        int room = capacity() - energy();
        int took = Math.min(room, amount);
        if (took > 0) entityData.set(ENERGY, energy() + took);
        return took;
    }

    private boolean use(int amount) {
        if (energy() < amount) {
            entityData.set(ENERGY, 0);
            return false;
        }
        entityData.set(ENERGY, energy() - amount);
        return true;
    }

    private double thrust() {
        return kind.speed * (1.0 + Upgrades.motor(inventory.getItem(MOTOR)));
    }

    /** Whether the cabin holds the surface's pressure and air: true until the hull gives way. */
    public boolean sealed() {
        return isAlive() && integrity() > 0;
    }

    // ---------------------------------------------------------------- riding

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide) openCustomInventoryScreen(player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide) {
            if (!player.startRiding(this)) return InteractionResult.PASS;
            player.setYRot(getYRot());
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inv, p) -> new SubmarineMenu(id, inv, this), getDisplayName()), buf -> buf.writeVarInt(getId()));
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < kind.seats;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        int i = getPassengers().indexOf(passenger);
        double forward = switch (kind) {
            case EXPLORER -> i == 0 ? 0.6 : -0.3;
            case WORKER -> i < 2 ? 0.6 : -0.4;
            case BATHYSCAPHE -> 0.0;
        };
        double side = switch (kind) {
            case EXPLORER -> 0;
            case WORKER -> i % 2 == 0 ? 0.45 : -0.45;
            case BATHYSCAPHE -> (i - 1) * 0.45;
        };
        double up = kind == SubmarineType.BATHYSCAPHE ? 0.25 : 0.35;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double x = getX() - Mth.sin(yaw) * forward + Mth.cos(yaw) * side;
        double z = getZ() + Mth.cos(yaw) * forward + Mth.sin(yaw) * side;
        move.accept(passenger, x, getY() + up + (passenger instanceof net.minecraft.world.entity.player.Player ? -0.35 : 0.0), z);
        if (passenger instanceof LivingEntity l) l.setYBodyRot(getYRot());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(getX(), getY() + kind.height + 0.2, getZ());
    }

    /** A seat faces forward: the crew can look about, but not round behind them. */
    @Override
    public void onPassengerTurned(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(off, -110.0F, 110.0F);
        passenger.yRotO += clamped - off;
        passenger.setYRot(passenger.getYRot() + clamped - off);
        passenger.setYHeadRot(passenger.getYRot());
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
    public boolean isPushable() {
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.SUBMARINES.get(kind).get());
    }

    // ---------------------------------------------------------------- moving

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpSteps = 10;
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            double x = getX() + (lerpX - getX()) / lerpSteps, y = getY() + (lerpY - getY()) / lerpSteps, z = getZ() + (lerpZ - getZ()) / lerpSteps;
            setYRot(getYRot() + (float) Mth.wrapDegrees(lerpYRot - getYRot()) / lerpSteps);
            lerpSteps--;
            setPos(x, y, z);
            setRot(getYRot(), getXRot());
        }
    }

    @Override
    public void tick() {
        super.tick();
        tickLerp();
        // The pilot let go of the arm's key: the half-cut block mends.
        if (cutting != null && tickCount - lastCut > 6) stopCutting();
        boolean wet = isInWater();
        if (isControlledByLocalInstance()) {
            if (getControllingPassenger() instanceof Player pilot) drive(pilot, wet);
            else drift(wet);
            move(MoverType.SELF, getDeltaMovement());
        } else if (!level().isClientSide && getControllingPassenger() == null) {
            drift(wet);
            move(MoverType.SELF, getDeltaMovement());
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        checkInsideBlocks();
        if (!level().isClientSide) serverTick(wet);
    }

    /** The pilot's hands: forward and back on the throttle, the rudder, and the ballast. */
    private void drive(Player pilot, boolean wet) {
        float forward = pilot.zza, turn = pilot.xxa;
        boolean up = SubInput.ascend, down = SubInput.descend;
        boolean power = energy() > 0;
        Vec3 v = getDeltaMovement();
        if (!wet) {
            setDeltaMovement(v.multiply(0.6, 1, 0.6).add(0, -0.06, 0));
            return;
        }
        float rudder = (float) (3.5 / (1 + kind.width * 0.15));
        float before = getYRot();
        setYRot(getYRot() - turn * rudder);
        // The crew turns with the hull, as in a boat.
        for (Entity p : getPassengers()) {
            p.setYRot(p.getYRot() + getYRot() - before);
            p.setYHeadRot(p.getYHeadRot() + getYRot() - before);
        }
        if (power && forward != 0) {
            double a = 0.012 * thrust() * (forward < 0 ? 0.5 : 1.0) * Math.signum(forward);
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            v = v.add(-Mth.sin(yaw) * a, 0, Mth.cos(yaw) * a);
        }
        if (up) ballast = Math.min(1, ballast + 0.08);
        else if (down && power) ballast = Math.max(-1, ballast - 0.08);
        else ballast *= 0.9;
        if (!power) ballast = Math.max(ballast, 0.4);
        double vy = ballast * 0.08 * kind.vertical;
        v = new Vec3(v.x * 0.94, v.y + (vy - v.y) * 0.15, v.z * 0.94);
        if (surfaced() && v.y > 0) v = new Vec3(v.x, 0, v.z);
        setDeltaMovement(v);
    }

    /** No one at the helm: it hangs where it is in the water, or settles out of it. */
    private void drift(boolean wet) {
        Vec3 v = getDeltaMovement();
        if (wet) setDeltaMovement(v.x * 0.9, surfaced() ? 0 : v.y * 0.85 + (energy() == 0 ? 0.01 : 0), v.z * 0.9);
        else setDeltaMovement(v.x * 0.6, v.y - 0.06, v.z * 0.6);
    }

    /** Its top is out of the water. */
    private boolean surfaced() {
        return !level().getFluidState(BlockPos.containing(getX(), getY() + kind.height * 0.75, getZ())).is(FluidTags.WATER);
    }

    // ---------------------------------------------------------------- the hull, the battery, the air

    private void serverTick(boolean wet) {
        Vec3 here = position();
        double moved = here.distanceTo(lastPos);
        lastPos = here;
        if (tickCount % 20 == 0) {
            double depth = Math.max(0, Pressure.depthAt(level(), here.add(0, kind.height / 2, 0)));
            entityData.set(DEPTH, (float) depth);
            pressure(depth);
            air(wet);
        }
        if (!getPassengers().isEmpty()) {
            // Sized so a full charge drives about a quarter of an hour flat out: a dive to the rating and back.
            double drain = 0.25 + Math.min(8.0, moved * 30.0);
            if (lamps()) drain += 1.0;
            if (!inventory.getItem(SCRUBBER).isEmpty()) drain += 0.25;
            drainCarry += drain;
            int whole = (int) drainCarry;
            if (whole > 0) {
                use(whole);
                drainCarry -= whole;
            }
        }
        if (lamps() && tickCount % 4 == 0) lights();
        else if (!lamps() && !lights.isEmpty()) clearLights();
        if (kind == SubmarineType.WORKER && tickCount % 10 == 0) collect();
    }

    /**
     * Deeper than its rating the hull takes the strain a little at a time, faster the deeper; with less than 40% left it
     * leaks and the crew's air runs out; at nothing it implodes. Within its rating it holds, and a dock repairs it. The
     * crew is told each step: the limit passed, then the leak.
     */
    private void pressure(double depth) {
        int rating = rating();
        float hull = integrity();
        if (depth > rating) {
            double over = (depth - rating) / rating;
            hull -= (float) (1.5 + over * 40.0);
            if (random.nextInt(3) == 0) playSound(SoundEvents.CHAIN_BREAK, 1.5F, 0.4F + random.nextFloat() * 0.2F);
        }
        hull = Math.max(0, hull);
        entityData.set(INTEGRITY, hull);
        if (hull < 40 && level() instanceof ServerLevel s) {
            s.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + kind.height * 0.6, getZ(), 6, kind.width * 0.3, 0.2, kind.width * 0.3, 0.05);
            for (Entity p : getPassengers()) if (p instanceof LivingEntity l) l.setAirSupply(Math.max(-19, l.getAirSupply() - 60));
        }
        if (hull <= 0) implode();
        else if (hull < 40) warn(Component.translatable("message.fts_deepwaters.hull_leaking", Math.round(hull)).withStyle(net.minecraft.ChatFormatting.RED));
        else if (depth > rating) warn(Component.translatable("message.fts_deepwaters.hull_over_rating", Math.round(depth), rating, Math.round(hull))
                .withStyle(net.minecraft.ChatFormatting.GOLD));
    }

    private void warn(Component message) {
        for (Entity p : getPassengers()) if (p instanceof Player pl) pl.displayClientMessage(message, true);
    }

    /** The cabin's air: carbon dioxide builds under water and clears at the surface; a scrubber holds it down. */
    private void air(boolean wet) {
        float co2 = co2();
        int crew = getPassengers().size();
        if (!surfaced() && crew > 0) {
            boolean scrub = !inventory.getItem(SCRUBBER).isEmpty() && energy() > 0;
            co2 += crew * (scrub ? 0.02F : 0.12F);
        } else {
            co2 = Math.max(0, co2 - 3.0F);
        }
        co2 = Math.min(100, co2);
        entityData.set(CO2, co2);
        for (Entity p : getPassengers()) {
            if (!(p instanceof LivingEntity l)) continue;
            if (co2 > 60) l.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 60, 0, false, false));
            if (co2 > 85 && tickCount % 40 == 0) l.hurt(ModDamage.source(l, ModDamage.HYPOXIA), 2.0F);
        }
    }

    private void implode() {
        if (level() instanceof ServerLevel s) {
            s.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + kind.height / 2, getZ(), 1, 0, 0, 0, 0);
            s.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + kind.height / 2, getZ(), 120, 1.5, 1.5, 1.5, 0.4);
            s.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 4.0F, 0.5F);
        }
        for (Entity p : new ArrayList<>(getPassengers())) {
            p.stopRiding();
            if (p instanceof LivingEntity l) l.hurt(ModDamage.source(l, ModDamage.IMPLOSION), 1000.0F);
        }
        clearLights();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i < PARTS && random.nextFloat() < 0.5F) continue;
            Containers.dropItemStack(level(), getX(), getY() + 1, getZ(), inventory.getItem(i));
        }
        Containers.dropItemStack(level(), getX(), getY() + 1, getZ(), new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 6 + random.nextInt(6)));
        discard();
    }

    /** Floodlights: light set in the water ahead, moved as the submarine moves. */
    private void lights() {
        clearLights();
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 dir = new Vec3(-Mth.sin(yaw), -0.25, Mth.cos(yaw));
        for (double d : new double[]{3.0, 7.0, 12.0}) {
            BlockPos p = BlockPos.containing(position().add(0, kind.height * 0.5, 0).add(dir.scale(d)));
            BlockState s = level().getBlockState(p);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource()) {
                level().setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, d < 5 ? 15 : 12).setValue(LightBlock.WATERLOGGED, true), 3);
                lights.add(p);
            }
        }
    }

    private void clearLights() {
        for (BlockPos p : lights) {
            if (level().getBlockState(p).is(Blocks.LIGHT)) level().setBlock(p, Blocks.WATER.defaultBlockState(), 3);
        }
        lights.clear();
    }

    public void toggleLamps() {
        if (inventory.getItem(LIGHTS).isEmpty()) return;
        entityData.set(LAMPS, !lamps());
    }

    /**
     * Puts a stack into the hold, the slots after the fitted parts, never into a part's own slot: first onto stacks of
     * the same thing, then into empty slots. What does not fit is given back.
     */
    private ItemStack toHold(ItemStack stack) {
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = PARTS; i < PARTS + kind.cargo && !stack.isEmpty(); i++) {
                ItemStack here = inventory.getItem(i);
                if (pass == 0 && !here.isEmpty() && ItemStack.isSameItemSameComponents(here, stack)) {
                    int room = Math.min(here.getMaxStackSize(), inventory.getMaxStackSize()) - here.getCount();
                    int move = Math.min(room, stack.getCount());
                    if (move > 0) {
                        here.grow(move);
                        stack.shrink(move);
                    }
                } else if (pass == 1 && here.isEmpty()) {
                    inventory.setItem(i, stack.copy());
                    stack.setCount(0);
                }
            }
        }
        inventory.setChanged();
        return stack;
    }

    /** A work submarine's arm and basket: what it passes over goes into its hold. */
    private void collect() {
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(2.5))) {
            ItemStack left = toHold(item.getItem().copy());
            if (left.isEmpty()) item.discard();
            else item.setItem(left);
        }
    }

    private int lastTorpedo = -100;
    private double drainCarry;

    /**
     * Fires a torpedo from the bow tube, if the crew carries one: from the pilot's own pack first, then from the hold.
     * Two seconds to reload, and a charge of the battery.
     */
    public void fireTorpedo(Player gunner) {
        if (tickCount - lastTorpedo < 40 || energy() < 1500) return;
        ItemStack round = ItemStack.EMPTY;
        for (ItemStack s : gunner.getInventory().items) if (s.is(ModItems.TORPEDO.get())) round = s;
        if (round.isEmpty()) for (int i = PARTS; i < PARTS + kind.cargo; i++) if (inventory.getItem(i).is(ModItems.TORPEDO.get())) round = inventory.getItem(i);
        if (round.isEmpty() && !gunner.getAbilities().instabuild) return;
        use(1500);
        lastTorpedo = tickCount;
        if (!gunner.getAbilities().instabuild) round.shrink(1);
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 at = position().add(ahead.scale(kind.width * 0.5 + 1.2)).add(0, kind.height * 0.3, 0);
        level().addFreshEntity(new com.jeladastudios.ftsdeepwaters.boss.Torpedo(level(), gunner, at, ahead.add(0, -Mth.sin(gunner.getXRot() * Mth.DEG_TO_RAD) * 0.5, 0)));
        playSound(SoundEvents.TRIDENT_THROW.value(), 2.0F, 0.5F);
    }

    /** The slot of a work submarine's drill bit, after its hold. */
    public int drillSlot() {
        return PARTS + kind.cargo;
    }

    private BlockPos cutting;
    private float cut;
    private int lastCut = -100;

    /**
     * The arm works the block ahead of the submarine while the pilot holds its key: called each time the key's packet
     * comes, every other tick. A block takes as long as its hardness says, a few seconds for stone, less with a bit in
     * the drill slot; when it gives, what it drops goes into the hold.
     */
    public void arm() {
        if (kind != SubmarineType.WORKER || !(level() instanceof ServerLevel sl)) return;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        BlockPos p = BlockPos.containing(position().add(-Mth.sin(yaw) * (kind.width * 0.5 + 1.0), 0.3, Mth.cos(yaw) * (kind.width * 0.5 + 1.0)));
        BlockState s = level().getBlockState(p);
        float hardness = s.getDestroySpeed(level(), p);
        if (s.isAir() || hardness < 0 || !s.getFluidState().isEmpty() && s.getFluidState().isSource() && s.is(Blocks.WATER)) {
            stopCutting();
            return;
        }
        if (!p.equals(cutting) || tickCount - lastCut > 6) {
            stopCutting();
            cutting = p;
        }
        lastCut = tickCount;
        ItemStack bit = inventory.getItem(drillSlot());
        // Ticks for this block with no bit: twenty and forty a point of hardness, so dirt a second and a half, stone four.
        float need = (20.0F + hardness * 40.0F) / (float) Upgrades.drill(bit);
        cut += 2.0F;
        sl.destroyBlockProgress(getId(), p, Math.min(9, (int) (cut / need * 10.0F)));
        if (cut < need || !use(400)) return;
        for (ItemStack drop : net.minecraft.world.level.block.Block.getDrops(s, sl, p, level().getBlockEntity(p))) {
            ItemStack left = toHold(drop);
            if (!left.isEmpty()) Containers.dropItemStack(level(), p.getX(), p.getY(), p.getZ(), left);
        }
        level().setBlock(p, Blocks.WATER.defaultBlockState(), 3);
        playSound(s.getSoundType().getBreakSound(), 1.0F, 0.8F);
        if (!bit.isEmpty() && level() instanceof net.minecraft.server.level.ServerLevel bitLevel) bit.hurtAndBreak(1, bitLevel, null, item -> inventory.setItem(drillSlot(), ItemStack.EMPTY));
        stopCutting();
    }

    private void stopCutting() {
        if (cutting != null && level() instanceof ServerLevel sl) sl.destroyBlockProgress(getId(), cutting, -1);
        cutting = null;
        cut = 0;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) clearLights();
        super.remove(reason);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || level().isClientSide || isRemoved()) return false;
        // Taken apart by a player, sneaking or in creative, with no one inside: back to an item, its parts dropped.
        if (source.getEntity() instanceof Player p && getPassengers().isEmpty() && (p.isCreative() || p.isShiftKeyDown())) {
            for (int i = 0; i < inventory.getContainerSize(); i++) Containers.dropItemStack(level(), getX(), getY() + 1, getZ(), inventory.getItem(i));
            if (!p.isCreative()) spawnAtLocation(new ItemStack(ModItems.SUBMARINES.get(kind).get()));
            discard();
            return true;
        }
        entityData.set(INTEGRITY, Math.max(0, integrity() - amount * 0.5F));
        if (integrity() <= 0) implode();
        return true;
    }

    public void repair(float amount) {
        entityData.set(INTEGRITY, Math.min(100, integrity() + amount));
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Energy", energy());
        tag.putFloat("Integrity", integrity());
        tag.putFloat("CO2", co2());
        tag.putBoolean("Lamps", lamps());
        ListTag items = new ListTag();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            if (s.isEmpty()) continue;
            CompoundTag t = (CompoundTag) s.save(registryAccess());
            t.putByte("Slot", (byte) i);
            items.add(t);
        }
        tag.put("Items", items);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ListTag items = tag.getList("Items", 10);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag t = items.getCompound(i);
            int slot = t.getByte("Slot") & 255;
            if (slot < inventory.getContainerSize()) inventory.setItem(slot, ItemStack.parseOptional(registryAccess(), t));
        }
        refit();
        entityData.set(ENERGY, tag.getInt("Energy"));
        entityData.set(INTEGRITY, tag.contains("Integrity") ? tag.getFloat("Integrity") : 100.0F);
        entityData.set(CO2, tag.getFloat("CO2"));
        entityData.set(LAMPS, tag.getBoolean("Lamps"));
    }

    // ---------------------------------------------------------------- GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation run = RawAnimation.begin().thenLoop("animation." + kind.id + ".run");
        RawAnimation idle = RawAnimation.begin().thenLoop("animation." + kind.id + ".idle");
        controllers.add(new AnimationController<>(this, "drive", 4, state -> state.setAndContinue(
                getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 && energy() > 0 ? run : idle)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public Component status() {
        return Component.translatable("hud.fts_deepwaters.sub_status", Math.round(depth()), rating(), Math.round(integrity()),
                Math.round(100.0 * energy() / Math.max(1, capacity())), Math.round(co2()));
    }
}
