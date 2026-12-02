package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Schooling, by the three rules of a flock: keep apart from the nearest, swim the way the others swim, stay with the
 * school. A school that sees a hunter or a diver close turns away from it together.
 */
public final class SchoolGoal extends Goal {
    private final SeaCreature mob;
    private Vec3 wander = Vec3.ZERO;
    private int wanderTicks;

    public SchoolGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mob.isInWater();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return false;
    }

    @Override
    public void tick() {
        double reach = 3.0 + mob.getBbWidth() * 4;
        List<SeaCreature> mates = mob.level().getEntitiesOfClass(SeaCreature.class, mob.getBoundingBox().inflate(reach), x -> x != mob && x.getType() == mob.getType());
        Vec3 here = mob.position();
        Vec3 apart = Vec3.ZERO, along = Vec3.ZERO, centre = Vec3.ZERO;
        for (SeaCreature m : mates) {
            Vec3 d = here.subtract(m.position());
            double dist = Math.max(0.05, d.length());
            if (dist < mob.getBbWidth() * 2.0 + 0.3) apart = apart.add(d.scale(1.0 / (dist * dist)));
            along = along.add(m.getDeltaMovement());
            centre = centre.add(m.position());
        }
        if (--wanderTicks <= 0) {
            wanderTicks = 60 + mob.getRandom().nextInt(80);
            Vec3 t = Swim.target(mob, 10, 3);
            wander = t == null ? Vec3.ZERO : t.subtract(here).normalize();
        }
        Vec3 steer = wander.scale(0.6);
        if (!mates.isEmpty()) {
            centre = centre.scale(1.0 / mates.size());
            steer = steer.add(centre.subtract(here).normalize().scale(0.5)).add(along.normalize().scale(0.8)).add(apart.scale(0.6));
        }
        double speed = 0.9;
        LivingEntity threat = threat(reach * 2.5);
        if (threat != null) {
            steer = steer.add(here.subtract(threat.position()).normalize().scale(2.5));
            speed = 1.6;
        }
        if (steer.lengthSqr() < 1.0E-4) return;
        Vec3 to = here.add(steer.normalize().scale(3.0));
        int[] band = mob.band();
        double y = Math.max(band[1] + 1.0, Math.min(band[0] - 0.5, to.y));
        if (!Swim.water(mob, to.x, y, to.z)) {
            wander = wander.scale(-1);
            return;
        }
        mob.getMoveControl().setWantedPosition(to.x, y, to.z, speed);
    }

    private LivingEntity threat(double range) {
        LivingEntity worst = null;
        double best = range * range;
        for (LivingEntity e : mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(range))) {
            boolean danger = e instanceof Player p ? !p.isSpectator() && p.isInWater() && p.getDeltaMovement().lengthSqr() > 0.004
                    : e instanceof SeaCreature s && s.data().aggression >= 2 && s.data().sizeRank() > mob.data().sizeRank();
            if (!danger) continue;
            double d = e.distanceToSqr(mob);
            if (d < best) {
                best = d;
                worst = e;
            }
        }
        return worst;
    }
}
