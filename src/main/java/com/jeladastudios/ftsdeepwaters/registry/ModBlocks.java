package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The sea floor: what settles on it at each depth, and the rock under it. */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK, FtsDeepWaters.ID);

    /** Silt and clay washed off the land: the continental slope and rise. */
    public static final DeferredHolder<Block, Block> TERRIGENOUS_MUD = sediment("terrigenous_mud", MapColor.TERRACOTTA_BROWN);
    /** The shells of plankton, above the depth where the cold deep water dissolves them. */
    public static final DeferredHolder<Block, Block> CALCAREOUS_OOZE = sediment("calcareous_ooze", MapColor.SAND);
    /** Diatom and radiolarian glass, under the cold, rich water of the high latitudes. */
    public static final DeferredHolder<Block, Block> SILICEOUS_OOZE = sediment("siliceous_ooze", MapColor.TERRACOTTA_LIGHT_GRAY);
    /** Wind-blown dust that settles a millimetre in a thousand years: the floor below the carbonate line. */
    public static final DeferredHolder<Block, Block> ABYSSAL_CLAY = sediment("abyssal_clay", MapColor.TERRACOTTA_RED);
    /** Abyssal clay where so little falls that manganese nodules lie on it, grown a few millimetres in a million years. */
    public static final DeferredHolder<Block, Block> NODULE_CLAY = sediment("nodule_clay", MapColor.TERRACOTTA_BLACK);
    /** The soft dark mud that slumps into the floor of a trench. */
    public static final DeferredHolder<Block, Block> HADAL_MUD = sediment("hadal_mud", MapColor.TERRACOTTA_GRAY);
    /** Lava that erupted into the sea and set in rounded lobes: the top of the ocean crust. */
    public static final DeferredHolder<Block, Block> PILLOW_BASALT = BLOCKS.register("pillow_basalt", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.6F, 4.5F).sound(SoundType.BASALT)));

    /** Fills scuba cylinders with breathing air. */
    public static final DeferredHolder<Block, Block> COMPRESSOR = BLOCKS.register("compressor", () -> new com.jeladastudios.ftsdeepwaters.block.CompressorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion()));

    /** A submarine pen's charging post. */
    public static final DeferredHolder<Block, Block> DOCK = BLOCKS.register("submarine_dock", () -> new com.jeladastudios.ftsdeepwaters.vehicle.DockBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).requiresCorrectToolForDrops().strength(3.5F, 6.0F).sound(SoundType.COPPER)));

    /** The carved stone over a guarded cave's mouth: wakes the guardian when a diver comes near. */
    public static final DeferredHolder<Block, Block> KEYSTONE = BLOCKS.register("cave_keystone", () -> new com.jeladastudios.ftsdeepwaters.block.KeystoneBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).requiresCorrectToolForDrops().strength(25.0F, 1200.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS).lightLevel(s -> 9)));

    private ModBlocks() {
    }

    private static DeferredHolder<Block, Block> sediment(String name, MapColor color) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of().mapColor(color).strength(0.6F).sound(SoundType.MUD)));
    }

    public static void items(DeferredRegister<Item> items) {
        for (DeferredHolder<Block, ? extends Block> b : BLOCKS.getEntries()) {
            items.register(b.getId().getPath(), (Supplier<Item>) () -> new BlockItem(b.get(), new Item.Properties()));
        }
    }
}
