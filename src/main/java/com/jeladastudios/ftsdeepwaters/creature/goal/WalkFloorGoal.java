package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Walking the sea floor: a few blocks at a time, slowly, staying on the bottom. */
public final class WalkFloorGoal extends Goal {
    private final SeaCreature mob;

    public WalkFloorGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mob.getRandom().nextInt(40) == 0 && mob.getNavigation().isDone();
    }

    @Override
    public void start() {
        for (int i = 0; i < 6; i++) {
            BlockPos p = mob.blockPosition().offset(mob.getRandom().nextInt(13) - 6, 0, mob.getRandom().nextInt(13) - 6);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos at = p.above(dy);
                if (!mob.level().getBlockState(at.below()).isAir() && mob.level().getBlockState(at.below()).isSolidRender(mob.level(), at.below())
                        && mob.level().getBlockState(at).getCollisionShape(mob.level(), at).isEmpty()) {
                    mob.getNavigation().moveTo(Vec3.atBottomCenterOf(at).x, at.getY(), Vec3.atBottomCenterOf(at).z, 1.0);
                    return;
                }
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone();
    }
}
