package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.block.CompressorBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, FtsDeepWaters.ID);
    public static final RegistryObject<BlockEntityType<CompressorBlockEntity>> COMPRESSOR = TYPES.register("compressor",
            () -> BlockEntityType.Builder.of(CompressorBlockEntity::new, ModBlocks.COMPRESSOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.jeladastudios.ftsdeepwaters.vehicle.DockBlockEntity>> DOCK = TYPES.register("submarine_dock",
            () -> BlockEntityType.Builder.of(com.jeladastudios.ftsdeepwaters.vehicle.DockBlockEntity::new, ModBlocks.DOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.jeladastudios.ftsdeepwaters.block.KeystoneBlockEntity>> KEYSTONE = TYPES.register("cave_keystone",
            () -> BlockEntityType.Builder.of(com.jeladastudios.ftsdeepwaters.block.KeystoneBlockEntity::new, ModBlocks.KEYSTONE.get()).build(null));

    private ModBlockEntities() {
    }
}
