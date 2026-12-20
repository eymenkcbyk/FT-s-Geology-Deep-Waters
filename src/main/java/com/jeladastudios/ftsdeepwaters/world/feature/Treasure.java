package com.jeladastudios.ftsdeepwaters.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A treasure chest lost overboard: sunk half into the sediment, coins scattered round it under the sand. */
public final class Treasure extends Feature<NoneFeatureConfiguration> {
    public Treasure() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ()) - 1;
        if (floor > 56 || floor < -120) return false;
        BlockPos chest = new BlockPos(o.getX(), floor, o.getZ());
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, false)
                .setValue(ChestBlock.FACING, net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r)), 2);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, chest, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Ships.loot("treasure")));
        if (r.nextBoolean()) level.setBlock(chest.above().relative(net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r)), Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 2);
        Wreck.finds(level, chest, 4, 4 + r.nextInt(4), Ships.loot("treasure_coins"), r);
        Finds.record("treasure", chest);
        return true;
    }
}
