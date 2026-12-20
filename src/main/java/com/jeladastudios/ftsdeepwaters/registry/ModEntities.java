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
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/** One entity type for each species in creatures.json, with its attributes, its spawn rule and its egg. */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, FtsDeepWaters.ID);
    /**
     * The sea's own spawn pools, kept apart from vanilla's water creatures (five for a whole area): with the water
     * column four hundred blocks deeper there is far more sea to fill.
     */
    public static final MobCategory SEA = MobCategory.valueOf("FTS_DEEPWATERS_SEA"); // declared in META-INF/enumextensions.json
    public static final MobCategory SHOAL = MobCategory.valueOf("FTS_DEEPWATERS_SHOAL");

    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<SeaCreature>>> BY_ID = new LinkedHashMap<>();
    public static final DeferredHolder<EntityType<?>, EntityType<com.jeladastudios.ftsdeepwaters.vehicle.DivingBell>> DIVING_BELL = TYPES.register("diving_bell",
            () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.vehicle.DivingBell>of(com.jeladastudios.ftsdeepwaters.vehicle.DivingBell::new, MobCategory.MISC)
                    .sized(1.6F, 1.9F).clientTrackingRange(10).build(FtsDeepWaters.ID + ":diving_bell"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.jeladastudios.ftsdeepwaters.boss.Harpoon>> HARPOON = TYPES.register("harpoon",
            () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.boss.Harpoon>of(com.jeladastudios.ftsdeepwaters.boss.Harpoon::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(20).build(FtsDeepWaters.ID + ":harpoon"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.jeladastudios.ftsdeepwaters.boss.Torpedo>> TORPEDO = TYPES.register("torpedo",
            () -> EntityType.Builder.<com.jeladastudios.ftsdeepwaters.boss.Torpedo>of(com.jeladastudios.ftsdeepwaters.boss.Torpedo::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).build(FtsDeepWaters.ID + ":torpedo"));
    public static final Map<com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType, DeferredHolder<EntityType<?>, EntityType<com.jeladastudios.ftsdeepwaters.vehicle.Submarine>>> SUBMARINE_TYPES =
            new java.util.EnumMap<>(com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.class);
    /** Read from world generation's worker threads too (C2ME, Geology's parallel features): must be safe to share. */
    private static final Map<EntityType<?>, CreatureData> DATA = new java.util.concurrent.ConcurrentHashMap<>();

    private ModEntities() {
    }

    public static void register(IEventBus bus) {
        for (CreatureData d : CreatureData.all().values()) {
            MobCategory category = d.boss ? MobCategory.MISC : d.sizeRank() == 0 && d.group[1] >= 4 ? SHOAL : SEA;
            EntityType.EntityFactory<SeaCreature> factory = d.boss ? com.jeladastudios.ftsdeepwaters.boss.BossCreature::new : SeaCreature::new;
            DeferredHolder<EntityType<?>, EntityType<SeaCreature>> type = TYPES.register(d.id, () -> EntityType.Builder.<SeaCreature>of(factory, category)
                    .fireImmune()
                    .sized(d.width, d.height).clientTrackingRange(d.boss ? 16 : d.sizeRank() >= 3 ? 12 : 8).build(FtsDeepWaters.ID + ":" + d.id));
            BY_ID.put(d.id, type);
            ModItems.ITEMS.register(d.id + "_spawn_egg", () -> new DeferredSpawnEggItem(type, d.egg[0], d.egg[1], new Item.Properties()));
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
            var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
            d = key == null ? null : CreatureData.all().get(key.getPath());
            if (d != null) DATA.put(type, d);
        }
        return d;
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        BY_ID.forEach((id, type) -> event.put(type.get(), SeaCreature.attributes(CreatureData.all().get(id)).build()));
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        BY_ID.forEach((id, type) -> {
            CreatureData d = CreatureData.all().get(id);
            if (d.boss) return;
            event.register(type.get(), net.minecraft.world.entity.SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (t, level, reason, pos, random) -> canSpawn(d, level, reason, pos, random), RegisterSpawnPlacementsEvent.Operation.REPLACE);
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
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(floor.getBlock()).getPath();
        return id.contains("basalt") || id.contains("blackstone") || id.contains("sulfide") || id.contains("magma");
    }
}
