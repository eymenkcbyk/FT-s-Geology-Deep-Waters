package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.block.CompressorBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, FtsDeepWaters.ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompressorBlockEntity>> COMPRESSOR = TYPES.register("compressor",
            () -> BlockEntityType.Builder.of(CompressorBlockEntity::new, ModBlocks.COMPRESSOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.jeladastudios.ftsdeepwaters.vehicle.DockBlockEntity>> DOCK = TYPES.register("submarine_dock",
            () -> BlockEntityType.Builder.of(com.jeladastudios.ftsdeepwaters.vehicle.DockBlockEntity::new, ModBlocks.DOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.jeladastudios.ftsdeepwaters.block.KeystoneBlockEntity>> KEYSTONE = TYPES.register("cave_keystone",
            () -> BlockEntityType.Builder.of(com.jeladastudios.ftsdeepwaters.block.KeystoneBlockEntity::new, ModBlocks.KEYSTONE.get()).build(null));

    private ModBlockEntities() {
    }

    /** Energy and item access for other mods: the compressor and the dock take Forge Energy and fuel from pipes. */
    public static void capabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        var energy = net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK;
        var items = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK;
        event.registerBlockEntity(energy, COMPRESSOR.get(), (be, side) -> be.energyStorage());
        event.registerBlockEntity(items, COMPRESSOR.get(), (be, side) -> be.itemHandler());
        event.registerBlockEntity(energy, DOCK.get(), (be, side) -> be.energyStorage());
        event.registerBlockEntity(items, DOCK.get(), (be, side) -> be.itemHandler());
    }
}
