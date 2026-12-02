package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Closing on a target through the water and biting when in reach; a walker does it along the floor. */
public final class SwimAttackGoal extends Goal {
    private final SeaCreature mob;
    private int cooldown;

    public SwimAttackGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive() && t.isInWater();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive() && t.isInWater() && mob.distanceToSqr(t) < 40 * 40
                && (mob.home() == null || mob.home().distToCenterSqr(t.position()) < 100);
    }

    @Override
    public void stop() {
        mob.setTarget(null);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) return;
        mob.getLookControl().setLookAt(t, 30, 30);
        mob.getMoveControl().setWantedPosition(t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 1.5);
        if (cooldown > 0) cooldown--;
        double reach = (mob.getBbWidth() + t.getBbWidth()) / 2.0 + 0.8;
        if (cooldown == 0 && mob.distanceToSqr(t) <= reach * reach) {
            mob.doHurtTarget(t);
            cooldown = 20 + mob.getRandom().nextInt(10);
        }
    }
}
