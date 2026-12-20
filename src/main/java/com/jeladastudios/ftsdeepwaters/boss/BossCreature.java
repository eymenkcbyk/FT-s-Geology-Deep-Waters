package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A mythic creature: one of the sea's own creatures in body, but with a boss bar, a fight of its own written in its
 * {@link BossBrain}, and no wandering off. It stays until it is killed, or until nobody has come near it for two minutes.
 */
public class BossCreature extends SeaCreature {
    private final ServerBossEvent bar;
    private final BossBrain brain;
    private int lonely;
    /** Ticks into the brain's current move; brains use it as they like. */
    public int clock;
    public int phase;

    /** Hit boxes strung along a body longer than the creature's own box can be. */
    private final BossPart[] parts;
    private final double partSpan;

    public BossCreature(EntityType<? extends SeaCreature> type, Level level) {
        super(type, level);
        float length = data().length, width = getBbWidth(), height = getBbHeight();
        int n = length > width * 1.4F ? Math.round(length / width) : 0;
        this.parts = new BossPart[n];
        this.partSpan = n == 0 ? 0 : length / n;
        for (int i = 0; i < n; i++) parts[i] = new BossPart(this, width * 0.9F, height * 0.9F);
        this.brain = BossBrain.of(data().id);
        this.bar = new ServerBossEvent(Component.translatable("entity.fts_deepwaters." + data().id), brain.colour(), BossEvent.BossBarOverlay.NOTCHED_10);
        this.bar.setDarkenScreen(brain.darkens());
        this.xpReward = 120;
        this.setPersistenceRequired();
    }

    @Override
    public boolean isMultipartEntity() {
        return parts.length > 0;
    }

    @Override
    public net.neoforged.neoforge.entity.PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public void tick() {
        super.tick();
        // Along the body, nose to tail, following its heading and pitch.
        if (parts.length == 0) return;
        Vec3 along = Vec3.directionFromRotation(getXRot(), getYRot());
        Vec3 centre = position().add(0, getBbHeight() / 2.0 - parts[0].getBbHeight() / 2.0, 0);
        for (int i = 0; i < parts.length; i++) {
            double off = (parts.length / 2.0 - i - 0.5) * partSpan;
            Vec3 at = centre.add(along.scale(off));
            BossPart part = parts[i];
            part.xo = part.getX();
            part.yo = part.getY();
            part.zo = part.getZ();
            part.xOld = part.getX();
            part.yOld = part.getY();
            part.zOld = part.getZ();
            part.setPos(at);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Goal() {
            {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
            }

            @Override
            public boolean canUse() {
                return true;
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }

            @Override
            public void tick() {
                clock++;
                brain.tick(BossCreature.this);
            }
        });
    }

    /** The nearest player it can reach: in the water, aboard a boat or a ship, or inside a submarine. */
    @Nullable
    public Player prey(double range) {
        Player best = null;
        double bestD = range * range;
        for (Player p : level().players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this);
            if (d < bestD && (p.isInWater() || p.getVehicle() != null)) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    public List<Player> playersNear(double r) {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(r), p -> !p.isSpectator() && !p.isCreative());
    }

    /** What the target is in, if anything: the thing to strike when someone hides in a hull. */
    public static Entity shell(Player p) {
        return p.getVehicle() != null ? p.getVehicle() : p;
    }

    public void swimTo(Vec3 at, double speed) {
        getMoveControl().setWantedPosition(at.x, at.y, at.z, speed);
    }

    /** Strikes whatever the player is in: a submarine's hull, a boat, or the player. */
    /** For the debug probe: told of every blow a boss lands. */
    public static java.util.function.BiConsumer<BossCreature, Entity> onStrike = (b, e) -> {
    };

    public void strike(Player p, float damage) {
        onStrike.accept(this, shell(p));
        Entity shell = shell(p);
        if (shell instanceof Submarine sub) sub.hurt(damageSources().mobAttack(this), damage);
        else if (shell != p) shell.hurt(damageSources().mobAttack(this), damage);
        else p.hurt(damageSources().mobAttack(this), damage);
        if (data().hasAnimation("attack")) triggerAnim("action", "attack");
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        bar.setProgress(getHealth() / getMaxHealth());
        int now = getHealth() < getMaxHealth() / 3 ? 2 : getHealth() < getMaxHealth() * 2 / 3 ? 1 : 0;
        if (now > phase) {
            phase = now;
            brain.phase(this, now);
        }
        // Never left buried: a long body turning near a wall can end up in it.
        if (tickCount % 10 == 0 && !level().noCollision(this)) setPos(getX(), getY() + 1.0, getZ());
        if (tickCount % 20 == 0) {
            // The bar is for those in the fight: within 64 blocks.
            for (ServerPlayer p : java.util.List.copyOf(bar.getPlayers())) if (!p.isAlive() || p.level() != level() || p.distanceToSqr(this) > 64 * 64) bar.removePlayer(p);
            for (ServerPlayer p : server().players()) if (p.distanceToSqr(this) <= 64 * 64) bar.addPlayer(p);
            lonely = prey(96) == null ? lonely + 20 : 0;
            if (lonely > 2400) {
                brain.leave(this);
                discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL)) return false;
        return super.hurt(source, brain.damageTaken(this, source, amount));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (player.distanceToSqr(this) <= 64 * 64) bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level, DamageSource source, boolean hitByPlayer) {
        super.dropCustomDeathLoot(level, source, hitByPlayer);
        int looting = source.getEntity() instanceof net.minecraft.world.entity.LivingEntity killer ? net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentLevel(
                level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LOOTING), killer) : 0;
        for (net.minecraft.world.item.ItemStack s : brain.trophies(this, looting)) spawnAtLocation(s, getBbHeight() / 2);
    }

    /** Everyone in the fight shares the kill: whoever stood under the bar earns the challenge, not only the last blow. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isRemoved() && !dead) {
            String id = data().id;
            for (ServerPlayer p : java.util.List.copyOf(bar.getPlayers())) {
                com.jeladastudios.ftsdeepwaters.progress.Progress.award(p, "bosses/" + id);
                var all = p.server.getAdvancements().get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fts_deepwaters", "bosses/all"));
                if (all != null) p.getAdvancements().award(all, id);
            }
        }
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bar.removeAllPlayers();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phase = tag.getInt("Phase");
        if (hasCustomName()) bar.setName(getDisplayName());
    }

    public ServerLevel server() {
        return (ServerLevel) level();
    }
}
