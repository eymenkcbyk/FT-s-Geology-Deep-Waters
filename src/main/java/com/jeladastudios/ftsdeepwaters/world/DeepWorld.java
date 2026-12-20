package com.jeladastudios.ftsdeepwaters.world;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefGround;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * The deep sea of a Deep Waters world: where FT's Geology's ground, which is modelled in metres, lands in blocks.
 *
 * Geology squeezes everything below its shelf break (300 m) at 45 m to the block so the abyss fits above Y=-64. A
 * world whose overworld reaches below that is given the room instead: the same metres at 12.5 m to the block down to
 * the abyssal plain (near Y=-280), and at Geology's own 10 m to the block in the trenches under it, which puts the
 * deepest of them just above the bottom of the world.
 */
public final class DeepWorld {
    /** The bottom of a Deep Waters overworld. */
    public static final int MIN_Y = -512;
    /** Where the land's rock ends, as in every Geology world: bedrock from here down. */
    public static final int LAND_FLOOR = -64;
    public static final int SEA = 63;
    /** The lowest floor an ocean monument is built over, and the longest its legs grow. */
    public static final int MONUMENT_FLOOR = 8;
    public static final int MONUMENT_LEGS = 40;
    /** The bottom of the sunlit water, 300 m down: below it nothing grows that needs light. */
    public static final int LIGHT_FLOOR = SEA - 30;

    private static final double SHELF_METRES = -300.0;
    private static final double SHELF_Y = 33.0;
    /** Metres to the block below the shelf break. */
    private static final double DEEP_SCALE = 12.5;
    /** Below the abyssal plain only trenches are left; they are given the land's scale. */
    private static final double TRENCH_METRES = -4300.0;
    private static final double TRENCH_Y = SHELF_Y + (TRENCH_METRES - SHELF_METRES) / DEEP_SCALE;
    private static final double TRENCH_SCALE = 10.0;
    /** Below this the sea floor is eased towards {@link #DEEPEST} so no trench is cut off flat by the world's bottom. */
    private static final double KNEE = -480.0;
    private static final double DEEPEST = -506.0;
    /** Rock kept under the sea floor before bedrock. */
    private static final int SEABED_ROCK = 40;

    private static volatile boolean active;

    private DeepWorld() {
    }

    /** Whether the running world's overworld is a deep one. */
    public static boolean active() {
        return active;
    }

    /** Geology's metres as a block height, in a deep world. */
    public static double blocks(double metres) {
        if (metres >= SHELF_METRES) return SEA + metres / 10.0;
        double y = metres >= TRENCH_METRES ? SHELF_Y + (metres - SHELF_METRES) / DEEP_SCALE : TRENCH_Y + (metres - TRENCH_METRES) / TRENCH_SCALE;
        if (y < KNEE) {
            double span = KNEE - DEEPEST;
            y = KNEE - span * (1.0 - Math.exp((y - KNEE) / span));
        }
        return y;
    }

    /** The depth in metres a block height stands for, in a deep world: the inverse of {@link #blocks}. */
    public static double metres(double y) {
        if (y >= SHELF_Y) return (y - SEA) * 10.0;
        if (y < KNEE) {
            double span = KNEE - DEEPEST;
            double d = Math.min(KNEE - y, span - 1e-6);
            y = KNEE + span * Math.log(1.0 - d / span);
        }
        return y >= TRENCH_Y ? SHELF_METRES + (y - SHELF_Y) * DEEP_SCALE : TRENCH_METRES + (y - TRENCH_Y) * TRENCH_SCALE;
    }

    /**
     * The floor Geology's land features measure from. They place ore bodies, plumbing and soil a set distance above
     * the bottom of the world, which in a deep world is hundreds of blocks of bedrock below the rock.
     */
    public static int landFloor(LevelHeightAccessor level) {
        int min = level.getMinBuildHeight();
        return active && min < LAND_FLOOR ? LAND_FLOOR : min;
    }

    /** The highest solid bedrock under a column whose ground is at {@code top}. */
    public static int bedrockTop(int top) {
        if (!active) return LAND_FLOOR;
        return Math.max(MIN_Y, Math.min(LAND_FLOOR, top - SEABED_ROCK));
    }

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        LevelStem stem = event.getServer().registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        boolean deep = stem != null && stem.generator() instanceof ReliefChunkGenerator && stem.type().value().minY() < LAND_FLOOR;
        set(deep);
        if (deep) {
            FtsDeepWaters.LOG.info("Deep Waters: the overworld reaches Y={}, the sea floor is laid out to its real depth", stem.type().value().minY());
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        set(false);
    }

    private static void set(boolean deep) {
        if (active != deep) {
            active = deep;
            ReliefGround.clear();
        }
    }
}
