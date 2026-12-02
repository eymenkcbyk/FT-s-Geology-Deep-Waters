package com.jeladastudios.ftsdeepwaters.world.feature;

import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A whale that died and sank: its skeleton on the floor of the deep, the ribs fallen outward, the sediment round it black
 * with what the carcass fed, and the scavengers still at it.
 */
public final class WhaleFall extends Feature<NoneFeatureConfiguration> {
    public WhaleFall() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ()) - 1;
        if (floor > -20 || floor < -420) return false;
        double yaw = r.nextDouble() * Math.PI * 2;
        double fx = Math.cos(yaw), fz = Math.sin(yaw);
        int length = 12 + r.nextInt(5);
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        Direction.Axis along = Math.abs(fx) > Math.abs(fz) ? Direction.Axis.X : Direction.Axis.Z;
        Direction.Axis across = along == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                if (dx * dx + dz * dz > 70 || r.nextFloat() < 0.25F || !Wreck.inRegion(o, dx, dz)) continue;
                int x = o.getX() + dx, z = o.getZ() + dz;
                BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, z);
                if (level.getBlockState(p).isSolid()) level.setBlock(p, Blocks.MUD.defaultBlockState(), 2);
            }
        }
        for (int i = 0; i < length; i++) {
            double t = i - length / 2.0;
            double bend = Math.sin(i * 0.35) * 0.8;
            double x = o.getX() + fx * t - fz * bend, z = o.getZ() + fz * t + fx * bend;
            int bx = Mth.floor(x), bz = Mth.floor(z);
            if (!Wreck.inRegion(o, bx - o.getX(), bz - o.getZ())) continue;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, bx, bz);
            level.setBlock(new BlockPos(bx, y, bz), bone.setValue(RotatedPillarBlock.AXIS, along), 2);
            if (i % 2 == 0 && i > 2 && i < length * 0.7) {
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 1; k <= 4; k++) {
                        int rx = Mth.floor(x - fz * side * k + fx * k * 0.3), rz = Mth.floor(z + fx * side * k + fz * k * 0.3);
                        if (!Wreck.inRegion(o, rx - o.getX(), rz - o.getZ()) || r.nextFloat() < 0.15F) continue;
                        int ry = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, rx, rz) + (k == 2 ? 1 : 0);
                        level.setBlock(new BlockPos(rx, ry, rz), bone.setValue(RotatedPillarBlock.AXIS, across), 2);
                    }
                }
            }
        }
        // The skull at the front, the two long jaw bones in front of it.
        int sx = Mth.floor(o.getX() + fx * (length / 2.0 + 1)), sz = Mth.floor(o.getZ() + fz * (length / 2.0 + 1));
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int x = sx + a, z = sz + b;
                if (!Wreck.inRegion(o, x - o.getX(), z - o.getZ())) continue;
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                level.setBlock(new BlockPos(x, y, z), bone, 2);
                if (a == 0 && b == 0) level.setBlock(new BlockPos(x, y + 1, z), bone, 2);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 2; k <= 6; k++) {
                int x = Mth.floor(sx + fx * k - fz * side * 1.5), z = Mth.floor(sz + fz * k + fx * side * 1.5);
                if (!Wreck.inRegion(o, x - o.getX(), z - o.getZ())) continue;
                level.setBlock(new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z), bone.setValue(RotatedPillarBlock.AXIS, along), 2);
            }
        }
        scavengers(level, o, floor, r);
        Finds.record("whale_fall", o.atY(floor));
        return true;
    }

    private static void scavengers(WorldGenLevel level, BlockPos o, int floor, RandomSource r) {
        String[] kinds = floor > -160 ? new String[]{"hagfish", "hagfish", "giant_isopod"} : new String[]{"grenadier", "grenadier", "hagfish"};
        for (String kind : kinds) {
            var type = ModEntities.BY_ID.get(kind);
            if (type == null) continue;
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                SeaCreature c = type.get().create(level.getLevel());
                if (c == null) continue;
                c.moveTo(o.getX() + r.nextInt(7) - 3 + 0.5, floor + 1.5 + r.nextFloat(), o.getZ() + r.nextInt(7) - 3 + 0.5, r.nextFloat() * 360, 0);
                c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.STRUCTURE, null, null);
                c.setPersistenceRequired();
                level.addFreshEntityWithPassengers(c);
            }
        }
    }
}
