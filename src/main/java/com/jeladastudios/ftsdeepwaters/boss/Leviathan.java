package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The hadal serpent. Coils round a submarine and squeezes the hull; lunges at anything outside one; roars, and the
 * roar blinds and slows. Its scales turn ordinary weapons: harpoons and torpedoes bite.
 */
final class Leviathan implements BossBrain {
    private Submarine coiled;
    private int coil;
    private float hurtWhileCoiled;
    private int lastCoil = -400;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.BLUE;
    }

    @Override
    public boolean darkens() {
        return true;
    }

    @Override
    public void tick(BossCreature b) {
        if (b.clock % (b.phase == 2 ? 200 : 320) == 100) roar(b);
        if (coiled != null) {
            squeeze(b);
            return;
        }
        Player p = b.prey(96);
        if (p == null) return;
        if (p.getVehicle() instanceof Submarine sub) {
            b.swimTo(sub.position(), 1.3);
            if (b.distanceTo(sub) < b.getBbWidth() + 3 && b.clock - lastCoil > 240) {
                lastCoil = b.clock;
                coiled = sub;
                coil = 100 + 40 * b.phase;
                hurtWhileCoiled = 0;
                b.playSound(SoundEvents.ANVIL_LAND, 3.0F, 0.3F);
            }
            return;
        }
        boolean lunging = b.clock % 120 > 90;
        b.swimTo(p.position(), lunging ? 2.4 : 1.0);
        if (lunging && b.distanceTo(p) < b.getBbWidth() / 2 + 3 && b.clock % 10 == 0) b.strike(p, (float) b.data().damage);
    }

    /** Wrapped round the hull, the body circles it and squeezes once a second. Enough damage makes it let go. */
    private void squeeze(BossCreature b) {
        coil--;
        if (!coiled.isAlive() || coil <= 0 || hurtWhileCoiled > 25) {
            coiled = null;
            return;
        }
        Vec3 c = coiled.position();
        b.swimTo(BossBrain.around(c, b.clock * 0.15, 3.5, 0.5 * Math.sin(b.clock * 0.1)), 2.0);
        coiled.setDeltaMovement(coiled.getDeltaMovement().scale(0.3));
        if (coil % 20 == 0) {
            coiled.hurt(b.damageSources().mobAttack(b), (float) b.data().damage * 0.3F);
            BossBrain.burst(b, ParticleTypes.CRIT, c, 12, 1.2, 0.1);
            coiled.playSound(SoundEvents.ANVIL_PLACE, 2.0F, 0.4F);
        }
    }

    /** A sound felt more than heard: the light goes, the limbs go slow. */
    private void roar(BossCreature b) {
        b.playSound(SoundEvents.WARDEN_ROAR, 6.0F, 0.5F);
        BossBrain.burst(b, ParticleTypes.SONIC_BOOM, b.position().add(0, b.getBbHeight() / 2, 0), 1, 0, 0);
        for (Player p : b.playersNear(32)) {
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 140));
            if (!BossBrain.sealedIn(p)) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
        }
    }

    @Override
    public float damageTaken(BossCreature b, DamageSource source, float amount) {
        float taken = BossBrain.deepWeapon(source) ? amount : amount * 0.4F;
        if (coiled != null) hurtWhileCoiled += taken;
        return taken;
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.LEVIATHAN_SCALE.get(), 2 + b.getRandom().nextInt(2 + looting)));
    }
}
