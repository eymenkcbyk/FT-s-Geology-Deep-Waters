package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Sleeps on the trench wall, silted over. Light and movement wake it: a floodlit submarine, a diver who does not keep
 * still. Then it runs along the floor, takes hold with its mandibles and does not stop until it is hurt enough to go
 * back to sleep.
 */
final class TrenchCrawler implements BossBrain {
    private boolean awake;
    private int rest;

    @Override
    public BossEvent.BossBarColor colour() {
        return BossEvent.BossBarColor.YELLOW;
    }

    @Override
    public void tick(BossCreature b) {
        Player p = b.prey(40);
        if (!awake) {
            b.setDeltaMovement(b.getDeltaMovement().multiply(0.5, 1, 0.5));
            if (b.tickCount % 30 == 0) BossBrain.burst(b, ParticleTypes.MYCELIUM, b.position().add(0, 0.6, 0), 4, 0.8, 0.0);
            if (p != null && disturbs(b, p)) {
                awake = true;
                b.playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
                BossBrain.burst(b, ParticleTypes.CAMPFIRE_COSY_SMOKE, b.position(), 40, 1.5, 0.02);
            }
            return;
        }
        if (p == null) {
            awake = false;
            return;
        }
        if (rest > 0) {
            rest--;
            return;
        }
        // Keeps low: along the floor, a block above it.
        Vec3 at = BossCreature.shell(p).position();
        int floor = b.level().getHeight(Heightmap.Types.OCEAN_FLOOR, (int) Math.floor(at.x), (int) Math.floor(at.z));
        b.swimTo(new Vec3(at.x, Math.max(floor + 1, at.y - 1), at.z), b.distanceTo(p) < 8 ? 2.0 : 1.4);
        if (b.distanceTo(BossCreature.shell(p)) < b.getBbWidth() / 2 + 2.2 && b.clock % 15 == 0) {
            b.strike(p, (float) b.data().damage);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
            b.playSound(SoundEvents.SPIDER_HURT, 2.0F, 0.4F);
        }
    }

    /** A light in the dark, or a body moving near it. */
    private static boolean disturbs(BossCreature b, Player p) {
        double d = b.distanceTo(p);
        if (p.getVehicle() instanceof Submarine sub) return sub.lamps() && d < 28 || d < 10;
        boolean lamp = b.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, BlockPos.containing(p.getEyePosition())) > 7;
        return lamp && d < 20 || d < 12 && p.getDeltaMovement().lengthSqr() > 0.004;
    }

    @Override
    public void phase(BossCreature b, int phase) {
        rest = 40;
        BossBrain.burst(b, ParticleTypes.CAMPFIRE_COSY_SMOKE, b.position(), 60, 2, 0.02);
    }

    @Override
    public List<ItemStack> trophies(BossCreature b, int looting) {
        return List.of(new ItemStack(ModItems.CRAWLER_MANDIBLE.get(), 1 + looting / 2));
    }
}
