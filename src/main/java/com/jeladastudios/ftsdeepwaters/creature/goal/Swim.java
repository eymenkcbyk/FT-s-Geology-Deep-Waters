package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Picking places to swim to: in open water, inside the creature's depth band. */
final class Swim {
    private Swim() {
    }

    /** A point within reach that is water, in the band. Null after a few misses. */
    @Nullable
    static Vec3 target(SeaCreature mob, double reach, double vertical) {
        RandomSource r = mob.getRandom();
        int[] band = mob.band();
        for (int i = 0; i < 8; i++) {
            double x = mob.getX() + (r.nextDouble() * 2 - 1) * reach;
            double z = mob.getZ() + (r.nextDouble() * 2 - 1) * reach;
            double y = mob.getY() + (r.nextDouble() * 2 - 1) * vertical;
            y = Math.max(band[1] + 1.0, Math.min(band[0] - 0.5, y));
            if (water(mob, x, y, z)) return new Vec3(x, y, z);
        }
        return null;
    }

    static boolean water(SeaCreature mob, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        return mob.level().isLoaded(p) && mob.level().getFluidState(p).is(FluidTags.WATER) && mob.level().getBlockState(p).getCollisionShape(mob.level(), p).isEmpty();
    }
}
