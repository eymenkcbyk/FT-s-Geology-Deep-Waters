package com.jeladastudios.ftsdeepwaters.world.structure;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import java.util.List;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.util.RandomSource;

/**
 * Keeps an underground structure in rock. Vanilla sets them by height alone: trial chambers between Y=-40 and -20,
 * ancient cities at -27, strongholds and mineshafts anywhere from the bottom of the world up to the sea. In a deep world
 * that leaves trial chambers and ancient cities hanging in open water over the abyss, and puts strongholds and
 * mineshafts in the sea or deep in the bedrock. Here a structure is moved, whole, into the rock under its own footprint:
 * between the lowest floor over it (with a roof of rock left above) and the highest bedrock under it.
 */
public final class Underground {
    /** Rock left over the top of a structure. */
    public static final int COVER = 8;

    private Underground() {
    }

    /** Rock, not bedrock, kept this far around a structure's box. */
    public static final int MARGIN = 3;

    /**
     * Seats the structure in rock, in the part of the chunk being decorated. Under the sea the rock above the bedrock is
     * only forty blocks deep, and a stronghold or a trial chamber is taller: the bedrock around and inside its box
     * becomes gabbro, the rock of the deep crust, so the halls are cut into rock (the bottom of the world stays bedrock).
     * And the deep floor is rough: where a hollow in it dips to the structure's roof, the water there is filled with the
     * same rock, so no hall opens to the sea.
     */
    public static void seat(net.minecraft.world.level.WorldGenLevel level, BoundingBox structure, BoundingBox chunk) {
        BoundingBox around = structure.inflatedBy(MARGIN);
        if (!around.intersects(chunk)) return;
        int floorOfWorld = level.getMinBuildHeight() + 5;
        int x0 = Math.max(around.minX(), chunk.minX()), x1 = Math.min(around.maxX(), chunk.maxX());
        int z0 = Math.max(around.minZ(), chunk.minZ()), z1 = Math.min(around.maxZ(), chunk.maxZ());
        int y0 = Math.max(around.minY(), floorOfWorld), y1 = around.maxY();
        net.minecraft.world.level.block.state.BlockState rock = com.jeladastudios.ftsdeepwaters.world.OceanCrust.gabbro();
        net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) {
            at.set(x, y, z);
            var here = level.getBlockState(at);
            if (here.is(net.minecraft.world.level.block.Blocks.BEDROCK) || here.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) level.setBlock(at, rock, 2);
        }
    }

    /** The rock band under a footprint: {top, bottom}, the highest and lowest Y a structure may fill. */
    public static int[] band(BoundingBox box, ChunkGenerator generator, RandomState random, LevelHeightAccessor height) {
        int floor = Integer.MAX_VALUE, bedrock = Integer.MIN_VALUE;
        // The deep floor rises and falls by tens of blocks within a few metres: sampled closely, so no hollow is missed.
        int stepX = Math.max(4, box.getXSpan() / 24), stepZ = Math.max(4, box.getZSpan() / 24);
        for (int x = box.minX(); ; x = Math.min(box.maxX(), x + stepX)) {
            for (int z = box.minZ(); ; z = Math.min(box.maxZ(), z + stepZ)) {
                int top = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, random) - 1;
                floor = Math.min(floor, top);
                bedrock = Math.max(bedrock, DeepWorld.bedrockTop(top));
                if (z == box.maxZ()) break;
            }
            if (x == box.maxX()) break;
        }
        return new int[]{floor - COVER, bedrock + 1};
    }

    /**
     * Moves the pieces into the rock band if they stand outside it. Returns false when the structure cannot be placed
     * at all (the floor is so deep that even its top would sit below the bottom of the world).
     */
    public static boolean keep(List<StructurePiece> pieces, ChunkGenerator generator, RandomState random, LevelHeightAccessor height, long seed, ChunkPos chunk) {
        if (pieces.isEmpty()) return true;
        BoundingBox box = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        int[] band = band(box, generator, random, height);
        int top = band[0], bottom = band[1];
        if (box.maxY() <= top && box.minY() >= bottom) return true;
        int span = box.getYSpan();
        int newMin;
        if (top - bottom + 1 >= span) {
            // It fits: anywhere in the band, as vanilla places it anywhere in its own range.
            RandomSource r = RandomSource.create(seed ^ chunk.toLong() * 0x9E3779B97F4A7C15L);
            newMin = bottom + r.nextInt(top - bottom + 2 - span);
        } else {
            // Taller than the rock: its top under the floor, its bottom into the bedrock.
            newMin = top - span + 1;
        }
        if (newMin < height.getMinBuildHeight() + 2) return false;
        int dy = newMin - box.minY();
        for (StructurePiece p : pieces) p.move(0, dy, 0);
        return true;
    }
}
