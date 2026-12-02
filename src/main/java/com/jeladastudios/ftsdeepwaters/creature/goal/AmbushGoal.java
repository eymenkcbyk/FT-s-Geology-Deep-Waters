package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Lying still: no wandering until something comes within reach, which the targeting goals then answer. */
public final class AmbushGoal extends Goal {
    private final SeaCreature mob;

    public AmbushGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null && mob.getRandom().nextInt(10) != 0;
    }

    @Override
    public boolean canContinueToUse() {
        return mob.getTarget() == null && mob.getRandom().nextInt(400) != 0;
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        mob.setDeltaMovement(mob.getDeltaMovement().scale(0.8));
    }
}
