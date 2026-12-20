package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Underground structures in the deep world: for each, the starts nearest a grid of points over sea and land, where they
 * stand against the floor and the bedrock over and under them, and in the chunk at the centre of a few, how much of
 * the structure's box is water (hanging in the sea) or bedrock (sunk into the floor of the world).
 */
final class UndergroundProbe {
    private UndergroundProbe() {
    }

    private static void log(String msg, Object... args) {
        FtsDeepWaters.LOG.info("UNDERGROUND " + msg, args);
    }

    static void run(ServerLevel level) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        for (String id : List.of("trial_chambers", "stronghold", "ancient_city", "mineshaft")) {
            Holder<Structure> structure = registry.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.withDefaultNamespace(id)));
            Set<Long> seen = new HashSet<>();
            int sea = 0, land = 0, hanging = 0, sunk = 0, checked = 0;
            for (int gx = -3; gx <= 3; gx++) {
                for (int gz = -3; gz <= 3; gz++) {
                    BlockPos origin = new BlockPos(gx * 2500, 0, gz * 2500);
                    var found = generator.findNearestMapStructure(level, HolderSet.direct(structure), origin, 24, false);
                    if (found == null) continue;
                    ChunkPos cp = new ChunkPos(found.getFirst());
                    if (!seen.add(cp.toLong())) continue;
                    StructureStart start = level.getChunk(cp.x, cp.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
                    if (start == null || !start.isValid()) continue;
                    BoundingBox box = start.getBoundingBox();
                    BlockPos c = box.getCenter();
                    int floor = generator.getBaseHeight(c.getX(), c.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
                    boolean wet = floor < DeepWorld.SEA - 1;
                    if (wet) sea++;
                    else land++;
                    String inside = "";
                    if (checked < 8 && (wet || checked < 3)) {
                        checked++;
                        int[] n = count(level.getChunk(c.getX() >> 4, c.getZ() >> 4), box);
                        if (n[0] > 0) hanging++;
                        if (n[1] > n[2] / 3) sunk++;
                        inside = String.format(" | centre chunk: %d water, %d bedrock, %d other blocks in the box", n[0], n[1], n[2]);
                    }
                    log("{} at {},{}: box Y {}..{}, floor over it Y {}, bedrock from Y {} ({}){}", id, c.getX(), c.getZ(), box.minY(), box.maxY(), floor,
                            DeepWorld.bedrockTop(floor), wet ? "sea" : "land", inside);
                }
            }
            log("{}: {} starts, {} under the sea, {} under land; of those checked, {} with water inside, {} mostly in bedrock", id, sea + land, sea, land, hanging, sunk);
        }
    }

    /** In the part of the box inside this chunk: water, bedrock, and every other block. */
    private static int[] count(LevelChunk chunk, BoundingBox box) {
        int[] n = new int[3];
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int x0 = Math.max(box.minX(), chunk.getPos().getMinBlockX()), x1 = Math.min(box.maxX(), chunk.getPos().getMaxBlockX());
        int z0 = Math.max(box.minZ(), chunk.getPos().getMinBlockZ()), z1 = Math.min(box.maxZ(), chunk.getPos().getMaxBlockZ());
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = box.minY(); y <= box.maxY(); y++) {
            at.set(x, y, z);
            if (chunk.getFluidState(at).is(FluidTags.WATER)) n[0]++;
            else if (chunk.getBlockState(at).is(Blocks.BEDROCK)) n[1]++;
            else n[2]++;
        }
        return n;
    }
}
