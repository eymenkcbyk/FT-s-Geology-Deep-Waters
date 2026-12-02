package com.jeladastudios.ftsdeepwaters.creature;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/**
 * Swimming to a point without a path: turn towards it no faster than the body allows, tip the nose up or down, and
 * push forward along the way it faces. A tuna turns on its length; a whale takes its time.
 */
public final class SwimMoveControl extends MoveControl {
    private final SeaCreature creature;
    private final float turn;

    public SwimMoveControl(SeaCreature creature) {
        super(creature);
        this.creature = creature;
        this.turn = switch (creature.data().sizeRank()) {
            case 0 -> 22.0F;
            case 1 -> 14.0F;
            case 2 -> 8.0F;
            default -> 4.0F;
        };
    }

    @Override
    public void tick() {
        if (!mob.isInWater()) {
            super.tick();
            return;
        }
        if (operation != Operation.MOVE_TO) {
            mob.setXRot(rotlerp(mob.getXRot(), 0.0F, 3.0F));
            mob.setZza(0.0F);
            return;
        }
        Vec3 d = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ());
        double len = d.length();
        if (len < 0.3) {
            operation = Operation.WAIT;
            return;
        }
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(rotlerp(mob.getYRot(), yaw, turn));
        mob.yBodyRot = mob.getYRot();
        mob.yHeadRot = mob.getYRot();
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        mob.setXRot(rotlerp(mob.getXRot(), Mth.clamp(pitch, -65.0F, 65.0F), turn * 0.5F));
        double accel = speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.02;
        Vec3 facing = Vec3.directionFromRotation(mob.getXRot(), mob.getYRot());
        // Mostly along the body, a little straight at the point: close in without circling it for ever.
        Vec3 push = facing.scale(0.8).add(d.scale(0.2 / len)).scale(accel);
        mob.setDeltaMovement(mob.getDeltaMovement().add(push));
    }
}
