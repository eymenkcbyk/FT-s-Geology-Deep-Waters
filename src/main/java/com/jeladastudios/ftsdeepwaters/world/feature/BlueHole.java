package com.jeladastudios.ftsdeepwaters.world.feature;

import com.jeladastudios.ftsdeepwaters.world.SeafloorRelief;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A blue hole: a sinkhole in the limestone of the shallows, dissolved when the sea stood lower, then drowned. A round
 * shaft dark blue from above, a ledge or two in its walls, stalactites hanging in it from the dry ages, and a floor of
 * black, airless mud.
 */
public final class BlueHole extends Feature<NoneFeatureConfiguration> {
    public BlueHole() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ()) - 1;
        if (floor > 59 || floor < 46) return false;
        double radius = 5 + r.nextInt(4);
        int depth = 26 + r.nextInt(16);
        int bottom = floor - depth;
        long seed = r.nextLong();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (!Wreck.inRegion(o, dx, dz)) continue;
                for (int y = bottom; y <= floor + 1; y++) {
                    double t = (double) (floor - y) / depth;
                    // Wider in the middle where the old cave was, with a lip at the top.
                    double rr = radius * (0.85 + 0.35 * Math.sin(t * Math.PI)) + 1.5 * (wobble(seed, dx, dz, y) - 0.5);
                    double d = Math.sqrt(dx * dx + dz * dz);
                    at.set(o.getX() + dx, y, o.getZ() + dz);
                    if (d < rr) {
                        if (y <= bottom + 1) level.setBlock(at, Blocks.MUD.defaultBlockState(), 2);
                        else level.setBlock(at, Blocks.WATER.defaultBlockState(), 2);
                    } else if (d < rr + 1.2 && y < floor - 1 && level.getBlockState(at).isSolid()) {
                        level.setBlock(at, Blocks.CALCITE.defaultBlockState(), 2);
                    }
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            int y = floor - 6 - r.nextInt(Math.max(1, depth - 12));
            double t = (double) (floor - y) / depth;
            double rr = radius * (0.85 + 0.35 * Math.sin(t * Math.PI)) - 0.5;
            BlockPos tip = new BlockPos(o.getX() + (int) Math.round(Math.cos(a) * rr), y, o.getZ() + (int) Math.round(Math.sin(a) * rr));
            if (!Wreck.inRegion(o, tip.getX() - o.getX(), tip.getZ() - o.getZ())) continue;
            if (!level.getBlockState(tip.above()).isSolid()) continue;
            int len = 1 + r.nextInt(3);
            for (int k = 0; k < len; k++) {
                DripstoneThickness thick = k == len - 1 ? DripstoneThickness.TIP : k == 0 && len > 2 ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
                level.setBlock(tip.below(k), Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN)
                        .setValue(PointedDripstoneBlock.THICKNESS, thick).setValue(PointedDripstoneBlock.WATERLOGGED, true), 2);
            }
        }
        Finds.record("blue_hole", o.atY(floor));
        return true;
    }

    private static double wobble(long seed, int x, int z, int y) {
        return SeafloorRelief.unit(seed ^ ((long) x * 341873128712L) ^ ((long) z * 132897987541L) ^ ((long) (y / 3) * 42317861L), 0);
    }
}
