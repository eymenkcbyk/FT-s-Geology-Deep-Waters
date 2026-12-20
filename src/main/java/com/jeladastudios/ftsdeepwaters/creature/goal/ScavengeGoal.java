package com.jeladastudios.ftsdeepwaters.creature.goal;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.EnumSet;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Leşçiller: anything edible sinking or lying in the water draws them from far off, and they eat it. Baits work. */
public final class ScavengeGoal extends Goal {
    private final SeaCreature mob;
    private ItemEntity food;

    public ScavengeGoal(SeaCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.tickCount % 20 != 0) return false;
        food = null;
        double best = 24 * 24;
        for (ItemEntity e : mob.level().getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(24), i -> i.isInWater() && edible(i))) {
            double d = e.distanceToSqr(mob);
            if (d < best) {
                best = d;
                food = e;
            }
        }
        return food != null;
    }

    private static boolean edible(ItemEntity i) {
        return i.getItem().has(net.minecraft.core.component.DataComponents.FOOD) || i.getItem().is(ItemTags.FISHES);
    }

    @Override
    public boolean canContinueToUse() {
        return food != null && food.isAlive();
    }

    @Override
    public void tick() {
        mob.getMoveControl().setWantedPosition(food.getX(), food.getY() + 0.3, food.getZ(), 1.0);
        if (mob.getNavigation() != null && mob.data().walker()) mob.getNavigation().moveTo(food, 1.0);
        if (mob.distanceToSqr(food) < 1.2) {
            food.getItem().shrink(1);
            if (food.getItem().isEmpty()) food.discard();
            mob.heal(2.0F);
            food = null;
        }
    }
}
