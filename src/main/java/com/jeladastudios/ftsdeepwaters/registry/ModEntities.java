package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.creature.CreatureData;
import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** One entity type for each species in creatures.json, with its attributes, its spawn rule and its egg. */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FtsDeepWaters.ID);
    /**
     * The sea's own spawn pools, kept apart from vanilla's water creatures (five for a whole area): with the water
     * column four hundred blocks deeper there is far more sea to fill.
     */
    public static final MobCategory SEA = MobCategory.create("FTS_DEEPWATERS_SEA", "fts_deepwaters_sea", 12, true, false, 128);
    public static final MobCategory SHOAL = MobCategory.create("FTS_DEEPWATERS_SHOAL", "fts_deepwaters_shoal", 28, true, false, 64);

    public static final Map<String, RegistryObject<EntityType<SeaCreature>>> BY_ID = new LinkedHashMap<>();
    public static final RegistryObject<EntityType<com.jeladastudios.ftsdeepwaters.vehicle.DivingBell>> DIVING_BELL = TYPES.register("diving_bell",
            () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.vehicle.DivingBell>of(com.jeladastudios.ftsdeepwaters.vehicle.DivingBell::new, MobCategory.MISC)
                    .sized(1.6F, 1.9F).clientTrackingRange(10).build(FtsDeepWaters.ID + ":diving_bell"));
    public static final RegistryObject<EntityType<com.jeladastudios.ftsdeepwaters.boss.Harpoon>> HARPOON = TYPES.register("harpoon",
            () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.boss.Harpoon>of(com.jeladastudios.ftsdeepwaters.boss.Harpoon::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(20).build(FtsDeepWaters.ID + ":harpoon"));
    public static final RegistryObject<EntityType<com.jeladastudios.ftsdeepwaters.boss.Torpedo>> TORPEDO = TYPES.register("torpedo",
            () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.boss.Torpedo>of(com.jeladastudios.ftsdeepwaters.boss.Torpedo::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).build(FtsDeepWaters.ID + ":torpedo"));
    public static final Map<com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType, RegistryObject<EntityType<com.jeladastudios.ftsdeepwaters.vehicle.Submarine>>> SUBMARINE_TYPES =
            new java.util.EnumMap<>(com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.class);
    /** Read from world generation's worker threads too (C2ME, Geology's parallel features): must be safe to share. */
    private static final Map<EntityType<?>, CreatureData> DATA = new java.util.concurrent.ConcurrentHashMap<>();

    private ModEntities() {
    }

    public static void register(IEventBus bus) {
        for (CreatureData d : CreatureData.all().values()) {
            MobCategory category = d.boss ? MobCategory.MISC : d.sizeRank() == 0 && d.group[1] >= 4 ? SHOAL : SEA;
            EntityType.EntityFactory<SeaCreature> factory = d.boss ? com.jeladastudios.ftsdeepwaters.boss.BossCreature::new : SeaCreature::new;
            RegistryObject<EntityType<SeaCreature>> type = TYPES.register(d.id, () -> EntityType.Builder.<SeaCreature>of(factory, category)
                    .fireImmune()
                    .sized(d.width, d.height).clientTrackingRange(d.boss ? 16 : d.sizeRank() >= 3 ? 12 : 8).build(FtsDeepWaters.ID + ":" + d.id));
            BY_ID.put(d.id, type);
            ModItems.ITEMS.register(d.id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, d.egg[0], d.egg[1], new Item.Properties()));
        }
        for (var kind : com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.values()) {
            SUBMARINE_TYPES.put(kind, TYPES.register(kind.id, () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.vehicle.Submarine>of(
                    (t, level) -> new com.jeladastudios.ftsdeepwaters.vehicle.Submarine(t, level, kind), MobCategory.MISC)
                    .sized(kind.width, kind.height).clientTrackingRange(10).build(FtsDeepWaters.ID + ":" + kind.id)));
        }
        TYPES.register(bus);
        bus.addListener(ModEntities::attributes);
        bus.addListener(ModEntities::placements);
    }

    public static CreatureData data(EntityType<?> type) {
        // Some mods ask an entity questions inside Entity's constructor, before its type is set.
        if (type == null) return null;
        CreatureData d = DATA.get(type);
        if (d == null) {
            var key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            d = key == null ? null : CreatureData.all().get(key.getPath());
            if (d != null) DATA.put(type, d);
        }
        return d;
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        BY_ID.forEach((id, type) -> event.put(type.get(), SeaCreature.attributes(CreatureData.all().get(id)).build()));
    }

    private static void placements(SpawnPlacementRegisterEvent event) {
        BY_ID.forEach((id, type) -> {
            CreatureData d = CreatureData.all().get(id);
            if (d.boss) return;
            event.register(type.get(), SpawnPlacements.Type.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (t, level, reason, pos, random) -> canSpawn(d, level, reason, pos, random), SpawnPlacementRegisterEvent.Operation.REPLACE);
        });
    }

    /**
     * In open water, in its own depth band; floor dwellers only just above a floor; tube worms only on the black rock
     * round a vent; a man o' war only at the surface.
     */
    static boolean canSpawn(CreatureData d, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!level.getFluidState(pos).is(FluidTags.WATER)) return false;
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWNER) return true;
        if (!SeaCreature.inRange(d, pos.getY())) return false;
        if (d.has("surface")) return pos.getY() >= 60 && !level.getFluidState(pos.above(2)).is(FluidTags.WATER);
        if (!level.getFluidState(pos.above()).is(FluidTags.WATER)) return false;
        if (d.nearFloor()) {
            for (int dy = 1; dy <= 3; dy++) {
                BlockState below = level.getBlockState(pos.below(dy));
                if (below.getFluidState().isEmpty() && below.isSolid()) {
                    if (d.has("vent")) return vent(below);
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    private static boolean vent(BlockState floor) {
        String id = ForgeRegistries.BLOCKS.getKey(floor.getBlock()).getPath();
        return id.contains("basalt") || id.contains("blackstone") || id.contains("sulfide") || id.contains("magma");
    }
}
