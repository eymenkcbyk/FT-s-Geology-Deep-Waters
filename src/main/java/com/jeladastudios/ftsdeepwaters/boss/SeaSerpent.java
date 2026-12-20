package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Comes with storms. Rides the surface, spits a jet of water that throws a sailor from the deck, dives and breaches
 * beside its prey. Lightning finds it, and lightning makes it stronger.
 */
final class SeaSerpent implements BossBrain {
    private int charged;
    private int dive;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.GREEN;
    }

    @Override
    public void tick(BossCreature b) {
        if (charged > 0) {
            charged--;
            if (b.tickCount % 3 == 0) BossBrain.burst(b, ParticleTypes.ELECTRIC_SPARK, b.position().add(0, b.getBbHeight(), 0), 3, 1.5, 0.1);
        }
        if (b.level().isThundering() && b.getRandom().nextInt(b.phase == 2 ? 200 : 500) == 0 && b.level().canSeeSky(b.blockPosition().above(4))) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(b.level());
            if (bolt != null) {
                bolt.moveTo(b.getX(), b.getY() + b.getBbHeight(), b.getZ());
                bolt.setVisualOnly(true);
                b.level().addFreshEntity(bolt);
                charged = 300;
                b.heal(20);
            }
        }
        Player p = b.prey(72);
        if (p == null) {
            b.swimTo(new Vec3(b.getX() + Math.cos(b.clock * 0.01) * 10, 61.5, b.getZ() + Math.sin(b.clock * 0.01) * 10), 0.8);
            return;
        }
        if (dive > 0) {
            dive--;
            Vec3 under = BossCreature.shell(p).position();
            if (dive > 30) b.swimTo(new Vec3(under.x + 6, Math.min(under.y - 14, 45), under.z + 6), 1.8);
            else b.swimTo(under.add(0, 1, 0), 2.6);
            if (dive < 30 && b.distanceTo(BossCreature.shell(p)) < 4) {
                b.strike(p, (float) b.data().damage * (charged > 0 ? 1.5F : 1.0F));
                BossBrain.pull(p, b.position(), -1.0);
                BossBrain.burst(b, ParticleTypes.SPLASH, b.position().add(0, b.getBbHeight(), 0), 80, 2, 0.5);
                b.playSound(SoundEvents.GENERIC_SPLASH, 4.0F, 0.5F);
                dive = 0;
            }
            return;
        }
        // Holds off at a spitting distance, head up out of the water.
        Vec3 from = BossCreature.shell(p).position();
        Vec3 off = b.position().subtract(from).multiply(1, 0, 1).normalize().scale(14);
        b.swimTo(new Vec3(from.x + off.x, 61.5, from.z + off.z), 1.2);
        if (b.clock % (charged > 0 ? 40 : 70) == 0 && b.distanceTo(p) < 28 && b.hasLineOfSight(p)) jet(b, p);
        if (b.clock % 320 == 200) dive = 90;
    }

    private void jet(BossCreature b, Player p) {
        Vec3 mouth = b.getEyePosition();
        BossBrain.line(b, charged > 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SPLASH, mouth, p.getEyePosition(), 0.4);
        BossBrain.line(b, ParticleTypes.BUBBLE_POP, mouth, p.getEyePosition(), 0.8);
        b.triggerAnim("action", "attack");
        b.playSound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 3.0F, 0.6F);
        b.strike(p, (float) b.data().damage * 0.6F * (charged > 0 ? 1.5F : 1.0F));
        if (p.getVehicle() != null && !BossBrain.sealedIn(p) && b.getRandom().nextInt(3) == 0) p.stopRiding();
        BossBrain.pull(p, mouth, -0.8);
    }

    @Override
    public float damageTaken(BossCreature b, DamageSource source, float amount) {
        if (source.is(DamageTypes.LIGHTNING_BOLT)) return 0;
        return amount;
    }

    @Override
    public void phase(BossCreature b, int phase) {
        dive = 90;
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.STORM_SCALE.get(), 1 + looting), new ItemStack(net.minecraft.world.item.Items.PRISMARINE_CRYSTALS, 16));
    }
}
