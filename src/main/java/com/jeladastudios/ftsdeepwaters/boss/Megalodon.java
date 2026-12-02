package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Circles wide, then comes in fast and straight. A bite on a swimmer, a ram on a hull; then it sheers off and circles
 * again. Wounded, it circles tighter and charges sooner.
 */
final class Megalodon implements BossBrain {
    private double angle;
    private int charge;
    private Vec3 chargeAt;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.RED;
    }

    @Override
    public void tick(BossCreature b) {
        Player p = b.prey(80);
        if (p == null) {
            b.swimTo(BossBrain.around(b.position(), b.getYRot(), 6, 0), 0.6);
            return;
        }
        Entity target = BossCreature.shell(p);
        if (charge > 0) {
            charge--;
            chargeAt = target.position().add(0, target.getBbHeight() / 2, 0);
            b.swimTo(chargeAt, 2.6);
            if (b.tickCount % 2 == 0) BossBrain.burst(b, ParticleTypes.BUBBLE, b.position().add(0, b.getBbHeight() / 2, 0), 6, 0.6, 0.05);
            if (b.distanceTo(target) < b.getBbWidth() / 2 + 2.5) {
                b.strike(p, (float) b.data().damage * (target instanceof com.jeladastudios.ftsdeepwaters.vehicle.Submarine ? 1.6F : 1.0F));
                BossBrain.pull(target == p ? p : target, b.position(), -1.2);
                b.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 3.0F, 0.5F);
                charge = 0;
                angle += Math.PI;
            }
            return;
        }
        double radius = b.phase == 0 ? 18 : b.phase == 1 ? 14 : 10;
        angle += 0.04 + 0.02 * b.phase;
        b.swimTo(BossBrain.around(target.position(), angle, radius, -1), 1.2);
        int every = b.phase == 0 ? 160 : b.phase == 1 ? 110 : 70;
        if (b.clock % every == 0) {
            charge = 60;
            b.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 1.5F, 0.4F);
        }
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.MEGALODON_TOOTH.get(), 1 + b.getRandom().nextInt(2 + looting)), new ItemStack(ModItems.FISH_STEAK.get(), 24));
    }
}
