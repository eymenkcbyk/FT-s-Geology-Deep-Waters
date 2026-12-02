package com.jeladastudios.ftsdeepwaters.dive;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;

/** Depth and pressure where a diver is. */
public final class Pressure {
    /** Sea-level air, bar. */
    public static final double SURFACE = 1.013;
    /** Water vapour in the lungs, bar. */
    public static final double WATER_VAPOUR = 0.0627;

    private Pressure() {
    }

    /**
     * The height in metres a block height stands for: Geology's 10 m to the block, and the deep sea's own scale below in
     * a world that goes down to it. Known on both sides: the client has the dimension's floor too.
     */
    public static double metresAt(Level level, double y) {
        return deep(level) ? DeepWorld.metres(y) : (y - DeepWorld.SEA) * 10.0;
    }

    public static boolean deep(Level level) {
        return level.dimensionType().minY() < DeepWorld.LAND_FLOOR;
    }

    /** The air's pressure at a height, bar: thinner on a mountain, which matters to a diver who drives up after a dive. */
    public static double air(Level level, double y) {
        return SURFACE * Math.exp(-Math.max(0.0, metresAt(level, y)) / 8434.0);
    }

    /** The top of the water over a point: the y of the highest water block, or {@code Integer.MIN_VALUE} if it is not in water. */
    public static int surfaceAbove(Level level, BlockPos start, int reach) {
        BlockPos.MutableBlockPos at = start.mutable();
        if (!level.getFluidState(at).is(FluidTags.WATER)) return Integer.MIN_VALUE;
        int top = at.getY();
        for (int i = 0; i < reach && at.getY() < level.getMaxBuildHeight(); i++) {
            at.move(0, 1, 0);
            if (!level.getFluidState(at).is(FluidTags.WATER)) break;
            top = at.getY();
        }
        return top;
    }

    /** Metres of water over eyes at {@code eyeY} under a surface at block {@code surfaceY}. */
    public static double depth(Level level, double eyeY, int surfaceY) {
        return Math.max(0.0, metresAt(level, surfaceY + 0.89) - metresAt(level, eyeY));
    }

    /** Metres of water over a point, or -1 out of water. */
    public static double depthAt(Level level, net.minecraft.world.phys.Vec3 at) {
        int top = surfaceAbove(level, BlockPos.containing(at), 700);
        return top == Integer.MIN_VALUE ? -1.0 : depth(level, at.y, top);
    }

    /** Pressure in bar at a depth under a surface whose air is at {@code air} bar. */
    public static double at(double depth, double air) {
        return air + depth / 10.0;
    }
}
