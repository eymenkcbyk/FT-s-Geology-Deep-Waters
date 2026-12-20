package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Rises under boats and ships. Tears at hulls, sweeps the water with its arms, takes hold of a swimmer and draws them
 * to its beak. Hurt badly, it clouds the sea with ink and sinks away to gather itself.
 */
final class Kraken implements BossBrain {
    private Player held;
    private int holdTicks;
    private float hurtWhileHolding;
    private int sinkTicks;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.PURPLE;
    }

    @Override
    public boolean darkens() {
        return true;
    }

    @Override
    public void tick(BossCreature b) {
        if (sinkTicks > 0) {
            sinkTicks--;
            b.swimTo(b.position().add(0, -1.5, 0), 1.2);
            if (sinkTicks % 20 == 0) b.heal(4);
            return;
        }
        if (held != null) {
            hold(b);
            return;
        }
        Player p = b.prey(64);
        if (p == null) return;
        Entity shell = BossCreature.shell(p);
        boolean afloat = shell != p;
        // Under a hull it comes up from below; at a swimmer, straight on.
        Vec3 aim = afloat ? shell.position().add(0, -b.getBbHeight() - 1.5, 0) : p.position();
        b.swimTo(aim, b.distanceTo(p) > 20 ? 1.4 : 0.9);
        double reach = b.getBbWidth() / 2 + 5.0;
        if (b.clock % 40 == 0 && b.distanceTo(shell) < reach + 2) tearHull(b, p, shell);
        if (b.clock % (b.phase == 2 ? 60 : 90) == 0) slam(b);
        if (!afloat && b.clock % 140 == 70 && b.distanceTo(p) < reach && !BossBrain.sealedIn(p)) {
            held = p;
            holdTicks = 80;
            hurtWhileHolding = 0;
            b.playSound(SoundEvents.SQUID_SQUIRT, 3.0F, 0.5F);
        }
    }

    /** Arms over the gunwale: a boat breaks, a ship takes damage, and anyone aboard a small boat is pulled into the sea. */
    private void tearHull(BossCreature b, Player p, Entity shell) {
        BossBrain.line(b, ParticleTypes.SQUID_INK, b.position().add(0, b.getBbHeight(), 0), shell.position(), 0.6);
        b.strike(p, (float) b.data().damage);
        if (shell instanceof Boat boat && b.getRandom().nextInt(3) == 0) {
            p.stopRiding();
            BossBrain.pull(p, b.position(), 0.8);
            boat.hurt(b.damageSources().mobAttack(b), 60);
        }
        b.playSound(SoundEvents.WOOD_BREAK, 3.0F, 0.6F);
    }

    /** All arms at once: everyone close is struck and thrown. */
    private void slam(BossCreature b) {
        List<Player> near = b.playersNear(9);
        if (near.isEmpty()) return;
        Vec3 c = b.position().add(0, b.getBbHeight() / 2, 0);
        for (int i = 0; i < 8; i++) BossBrain.line(b, ParticleTypes.BUBBLE, c, BossBrain.around(c, i * Math.PI / 4, 9, 0), 0.7);
        for (Player p : near) {
            b.strike(p, (float) b.data().damage * 0.7F);
            BossBrain.pull(p, new Vec3(c.x, p.getY(), c.z), -0.9);
        }
        b.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.5F);
    }

    /** Held at the beak: bitten every second until it lets go or is hurt enough to drop its prey. */
    private void hold(BossCreature b) {
        holdTicks--;
        Vec3 beak = b.position().add(0, b.getBbHeight() * 0.3, 0);
        if (!held.isAlive() || holdTicks <= 0 || hurtWhileHolding > 30 || held.distanceTo(b) > 14) {
            held = null;
            return;
        }
        held.setDeltaMovement(beak.subtract(held.position()).scale(0.2));
        held.hurtMarked = true;
        if (holdTicks % 20 == 0) held.hurt(b.damageSources().mobAttack(b), (float) b.data().damage * 0.5F);
    }

    @Override
    public float damageTaken(BossCreature b, DamageSource source, float amount) {
        if (held != null) hurtWhileHolding += amount;
        return amount;
    }

    @Override
    public void phase(BossCreature b, int phase) {
        BossBrain.burst(b, ParticleTypes.SQUID_INK, b.position().add(0, b.getBbHeight() / 2, 0), 400, 4.0, 0.15);
        for (Player p : b.playersNear(14)) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120));
        b.playSound(SoundEvents.SQUID_SQUIRT, 4.0F, 0.4F);
        held = null;
        sinkTicks = 100;
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.KRAKEN_BEAK.get()), new ItemStack(Items.INK_SAC, 12 + looting * 4), new ItemStack(Items.GLOW_INK_SAC, 4 + looting * 2));
    }
}
