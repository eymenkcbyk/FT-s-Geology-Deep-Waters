package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Back into its own depth: a creature that has drifted or been chased out of its band swims back to it. */
public final class ReturnToBandGoal extends Goal {
    private final SeaCreature mob;
    private int ticks;

    public ReturnToBandGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!mob.isInWater() || mob.data().walker()) return false;
        int[] band = mob.band();
        return mob.getY() > band[0] + 1 || mob.getY() < band[1] - 1;
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public boolean canContinueToUse() {
        int[] band = mob.band();
        return mob.isInWater() && ++ticks < 200 && (mob.getY() > band[0] - 1.5 || mob.getY() < band[1] + 1.5);
    }

    @Override
    public void tick() {
        int[] band = mob.band();
        double target = mob.getY() > band[0] ? band[0] - 2 : band[1] + 2;
        double dx = mob.getLookAngle().x * 4, dz = mob.getLookAngle().z * 4;
        mob.getMoveControl().setWantedPosition(mob.getX() + dx, target, mob.getZ() + dz, 1.0);
    }
}
