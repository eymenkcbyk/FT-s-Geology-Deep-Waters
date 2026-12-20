package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The whirlpool. It does not move: it breathes. It draws the sea in, swimmers and boats with it; holds what it caught
 * in its throat; throws the water out again; then lies open, spent, and only then can it really be hurt.
 */
final class Charybdis implements BossBrain {
    static final int DRAW = 160, HOLD = 240, EXPEL = 280, CYCLE = 420;
    private Vec3 anchor;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.WHITE;
    }

    private int stage(BossCreature b) {
        return b.clock % (CYCLE - 60 * b.phase);
    }

    @Override
    public void tick(BossCreature b) {
        if (anchor == null) anchor = b.position();
        b.setDeltaMovement(Vec3.ZERO);
        if (b.position().distanceToSqr(anchor) > 0.01) b.moveTo(anchor.x, anchor.y, anchor.z, b.getYRot(), 0);
        b.setYRot(b.getYRot() + 2.0F);
        b.yBodyRot = b.getYRot();
        Vec3 maw = anchor.add(0, b.getBbHeight(), 0);
        int t = stage(b);
        double reach = 26 + 4 * b.phase;
        // The funnel reaches from the maw up through the surface: boats on top feel it most.
        AABB area = new AABB(maw.x - reach, maw.y - 6, maw.z - reach, maw.x + reach, Math.max(maw.y + 16, 66), maw.z + reach);
        if (t < DRAW) {
            spiral(b, maw, reach, t);
            for (Entity e : b.level().getEntities(b, area, e -> e instanceof LivingEntity || e instanceof Boat || e instanceof ItemEntity || e.getClass().getName().startsWith("com.talhanation.smallships"))) {
                if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                if (!e.isInWater() && !(e instanceof Boat) && e.getVehicle() == null) continue;
                Entity moved = e.getVehicle() != null ? e.getRootVehicle() : e;
                Vec3 d = maw.subtract(moved.position());
                Vec3 swirl = new Vec3(-d.z, 0, d.x).normalize().scale(0.05);
                BossBrain.pull(moved, maw, 0.04 + 0.03 * b.phase);
                moved.setDeltaMovement(moved.getDeltaMovement().add(swirl));
            }
            if (t % 40 == 0) b.playSound(SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE, 4.0F, 0.5F);
        } else if (t < HOLD) {
            if (t % 20 == 0) {
                for (LivingEntity e : b.level().getEntitiesOfClass(LivingEntity.class, new AABB(maw, maw).inflate(5), e -> e != b)) {
                    e.hurt(b.damageSources().mobAttack(b), (float) b.data().damage);
                    e.setDeltaMovement(maw.subtract(e.position()).scale(0.3));
                    e.hurtMarked = true;
                }
                for (Entity e : b.level().getEntities(b, new AABB(maw, maw).inflate(6), e -> !(e instanceof LivingEntity) && !(e instanceof ItemEntity))) {
                    e.hurt(b.damageSources().mobAttack(b), 20);
                }
                BossBrain.burst(b, ParticleTypes.BUBBLE_COLUMN_UP, maw, 30, 2, 0.2);
            }
        } else if (t < EXPEL) {
            if (t == HOLD) {
                b.playSound(SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.6F);
                BossBrain.burst(b, ParticleTypes.CLOUD, maw, 120, 3, 0.4);
                b.triggerAnim("action", "attack");
                for (Entity e : b.level().getEntities(b, new AABB(maw, maw).inflate(12))) {
                    if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                    BossBrain.pull(e.getRootVehicle(), maw, -3.0);
                    if (e instanceof LivingEntity l) l.hurt(b.damageSources().mobAttack(b), (float) b.data().damage * 0.5F);
                }
            }
            BossBrain.burst(b, ParticleTypes.SPLASH, maw.add(0, 1, 0), 20, 2, 0.6);
        } else if (t % 10 == 0) {
            BossBrain.burst(b, ParticleTypes.GLOW, maw, 4, 1.5, 0.0);
        }
    }

    /** Spiral arms of foam and bubbles drawing in towards the maw. */
    private void spiral(BossCreature b, Vec3 maw, double reach, int t) {
        if (t % 2 != 0) return;
        for (int arm = 0; arm < 4; arm++) {
            for (int i = 0; i < 6; i++) {
                double r = reach * (1 - ((t * 0.02 + i / 6.0) % 1.0));
                double a = arm * Math.PI / 2 + r * 0.18 + t * 0.06;
                Vec3 p = BossBrain.around(maw, a, r, -0.2 * (reach - r) / reach * 6);
                b.server().sendParticles(r < 6 ? ParticleTypes.BUBBLE_COLUMN_UP : ParticleTypes.BUBBLE, p.x, p.y, p.z, 1, 0.2, 0.1, 0.2, 0.0);
            }
        }
    }

    /** Only the spent, open maw is soft. */
    @Override
    public float damageTaken(BossCreature b, DamageSource source, float amount) {
        return stage(b) >= EXPEL ? amount * 1.5F : amount * 0.25F;
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.CHARYBDIS_PEARL.get()), new ItemStack(net.minecraft.world.item.Items.NAUTILUS_SHELL, 3 + looting), new ItemStack(net.minecraft.world.item.Items.HEART_OF_THE_SEA));
    }
}
