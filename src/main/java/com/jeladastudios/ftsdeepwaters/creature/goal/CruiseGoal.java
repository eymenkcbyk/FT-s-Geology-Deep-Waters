package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Swimming about: big hunters range far, slow ones and drifters barely move, a creature with a home keeps near it.
 */
public final class CruiseGoal extends Goal {
    private final SeaCreature mob;
    private Vec3 target;
    private int timeout;

    public CruiseGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!mob.isInWater() || mob.getTarget() != null) return false;
        boolean drifter = mob.data().has("drift");
        if (mob.getRandom().nextInt(drifter ? 60 : mob.data().has("home") ? 80 : 25) != 0) return false;
        double reach = drifter ? 3 : 6 + mob.data().sizeRank() * 8;
        target = Swim.target(mob, reach, drifter ? 1 : 3 + mob.data().sizeRank());
        if (target != null && mob.home() != null && mob.home().distToCenterSqr(target) > 36) {
            target = Vec3.atCenterOf(mob.home());
        }
        return target != null;
    }

    @Override
    public void start() {
        timeout = 200;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && --timeout > 0 && mob.getTarget() == null && mob.position().distanceToSqr(target) > 1.5;
    }

    @Override
    public void tick() {
        double speed = mob.data().has("drift") ? 0.3 : 0.7;
        mob.getMoveControl().setWantedPosition(target.x, target.y, target.z, speed);
    }
}
