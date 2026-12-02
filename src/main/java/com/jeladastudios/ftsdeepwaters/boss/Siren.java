package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModEffects;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.registry.ModSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Lives in the air pockets of sea caves. Sings, and whoever hears it swims to her, dizzy, until she can reach them.
 * Ears stopped with wax hear nothing; neither does anyone inside a hull. Struck, she slips away and sings again.
 */
final class Siren implements BossBrain {
    private int song;
    private int flee;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.PINK;
    }

    static boolean hears(Player p) {
        return !p.hasEffect(ModEffects.PLUGGED_EARS.get()) && !BossBrain.sealedIn(p);
    }

    @Override
    public void tick(BossCreature b) {
        Player p = b.prey(48);
        if (flee > 0) {
            flee--;
            if (p != null) {
                Vec3 away = b.position().subtract(p.position()).normalize().scale(10);
                b.swimTo(b.position().add(away.x, away.y * 0.4, away.z), 1.8);
            }
            return;
        }
        if (b.clock % (b.phase == 2 ? 220 : 300) == 40) {
            song = 120;
            b.playSound(ModSounds.SIREN_SONG.get(), 4.0F, 1.0F);
        }
        if (song > 0) {
            song--;
            if (b.tickCount % 4 == 0) BossBrain.burst(b, ParticleTypes.NOTE, b.getEyePosition().add(0, 0.6, 0), 1, 0.4, 1.0);
            for (Player h : b.playersNear(28)) {
                if (!hears(h)) continue;
                if (h.getVehicle() != null) h.stopRiding();
                BossBrain.pull(h, b.getEyePosition(), 0.06);
                h.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
                h.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120));
            }
            b.swimTo(b.position(), 0.2);
            if (p != null) b.getLookControl().setLookAt(p);
        } else if (p != null) {
            b.swimTo(p.getEyePosition(), 1.1);
        }
        if (p != null && b.distanceTo(p) < 2.8 && b.clock % 20 == 0) b.strike(p, (float) b.data().damage * (song > 0 ? 1.5F : 1.0F));
    }

    @Override
    public float damageTaken(BossCreature b, DamageSource source, float amount) {
        if (amount > 3 && flee == 0) {
            flee = 50;
            song = 0;
            BossBrain.burst(b, ParticleTypes.BUBBLE, b.position(), 30, 0.6, 0.2);
        }
        return amount;
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.SIREN_SHELL.get()), new ItemStack(net.minecraft.world.item.Items.PEARLESCENT_FROGLIGHT, 2));
    }
}
