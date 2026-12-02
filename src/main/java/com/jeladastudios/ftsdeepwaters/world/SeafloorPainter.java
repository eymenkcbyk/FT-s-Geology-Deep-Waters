package com.jeladastudios.ftsdeepwaters.world;

import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsgeology.worldgen.lithology.Lithology;
import com.jeladastudios.ftsgeology.worldgen.relief.Relief;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator;
import com.jeladastudios.ftsgeology.worldgen.relief.Simplex;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The sea floor's rock and what settles on it.
 *
 * Rock: Geology's own lithology, the same strata, folds, plutons and basement it lays under the land, carried on under
 * the sea down to bedrock. Geology itself stops at the old world floor, so without this the deep sea is plain
 * deepslate.
 *
 * Sediment: a thin cover, never more than a few blocks, which thins out and lets the rock show on slopes, on scarps
 * and in patches swept by bottom currents. Which sediment is a matter of depth and of how much falls: sand and gravel
 * on the shelf; mud off the land down the slope, with sand lenses where turbidity currents ran out; carbonate ooze
 * above the carbonate compensation depth, red clay under it, nodules where the clay builds slowest, diatom ooze where
 * the surface water is rich; dark mud in the trenches. Neighbouring sediments interfinger at their edges.
 */
public final class SeafloorPainter {
    private static final long SALT = 0x5ED1L;
    /** The carbonate compensation depth, in metres; the line wanders by {@link #CCD_WANDER}. */
    private static final double CCD = -4450.0;
    private static final double CCD_WANDER = 350.0;

    private SeafloorPainter() {
    }

    public static void paint(ChunkAccess chunk) {
        if (!DeepWorld.active()) return;
        long seed = Relief.seed();
        long rockSeed = com.jeladastudios.ftsgeology.worldgen.terrain.TerrainContext.seed();
        var params = com.jeladastudios.ftsgeology.worldgen.terrain.TerrainContext.params();
        int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
        int[] floor = new int[18 * 18];
        for (int i = 0; i < 18; i++) {
            for (int j = 0; j < 18; j++) {
                floor[i * 18 + j] = ReliefChunkGenerator.top(minX + i - 1, minZ + j - 1);
            }
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int bottom = chunk.getMinBuildHeight();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = minX + dx, z = minZ + dz;
                int planned = floor[(dx + 1) * 18 + dz + 1];
                if (planned >= DeepWorld.SEA - 7) continue;
                int top = surface(chunk, at, x, z, planned);
                if (top == Integer.MIN_VALUE) continue;
                double metres = DeepWorld.metres(top);
                int steep = 0;
                for (int[] n : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                    steep = Math.max(steep, Math.abs(floor[(dx + 1 + n[0]) * 18 + dz + 1 + n[1]] - planned));
                }
                int thick = cover(seed, x, z, metres, steep);
                BlockState sediment = sediment(seed, x, z, metres);
                var column = Lithology.column(rockSeed, params, x, z);
                int floorRock = DeepWorld.bedrockTop(planned);
                for (int y = top, d = 0; y > Math.max(bottom, floorRock); y--, d++) {
                    at.set(x, y, z);
                    BlockState here = chunk.getBlockState(at);
                    if (here.isAir() || !here.getFluidState().isEmpty() || here.is(Blocks.BEDROCK)) continue;
                    BlockState put;
                    if (d < thick && (metres < -150.0 ? !here.is(Blocks.BEDROCK) : bare(here) || loose(here))) put = sediment;
                    // Geology's rock where Geology stopped: its fill is plain stone and deepslate below the old floor.
                    else if (here.is(Blocks.DEEPSLATE) || here.is(Blocks.STONE)) {
                        put = rock(rockSeed, column, x, y, z, top, here);
                        if (put == here) put = OceanCrust.rock(seed, x, y, z, d, metres, steep, ccd(seed, x, z));
                    }
                    else continue;
                    if (put != here) chunk.setBlockState(at, put, false);
                }
            }
        }
    }

    /**
     * How many blocks of sediment: none on steep ground and scarps, little on the slope where it keeps sliding off,
     * up to four on the plains; and in patches the current has swept, none, so the rock shows.
     */
    private static int cover(long seed, int x, int z, double metres, int steep) {
        if (steep >= 3) return 0;
        double swept = Simplex.fbm(seed ^ SALT ^ 21, x, z, 70.0, 3, 0.5);
        if (swept > 0.42) return 0;
        int base = metres > -150.0 ? 3 : metres > -2600.0 ? 2 : 3;
        int t = base + (int) Math.round(1.5 * Simplex.fbm(seed ^ SALT ^ 3, x, z, 40.0, 2, 0.5));
        if (steep == 2) t = Math.min(t, 1);
        if (swept > 0.3) t = Math.min(t, 1);
        return Math.max(0, Math.min(4, t));
    }

    /** Geology's rock at a point under the sea; vanilla stone where it says to keep what is there. */
    private static BlockState rock(long seed, Lithology.Column column, int x, int y, int z, int ground, BlockState here) {
        Lithology.Rock r = Lithology.rockAt(seed, column, x, y, z, ground);
        if (r == null || r == Lithology.Rock.KEEP) return here;
        BlockState s = Rocks.state(r);
        return s == null ? here : s;
    }

    /** The highest block of the column that is not water, from a little above where the ground was planned. */
    private static int surface(ChunkAccess chunk, BlockPos.MutableBlockPos at, int x, int z, int planned) {
        for (int y = Math.min(DeepWorld.SEA - 1, planned + 6); y > planned - 12; y--) {
            BlockState s = chunk.getBlockState(at.set(x, y, z));
            if (s.isAir() || s.is(Blocks.WATER)) continue;
            return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean bare(BlockState s) {
        return s.is(Blocks.STONE) || s.is(Blocks.DEEPSLATE) || s.is(Blocks.TUFF) || s.is(Blocks.GRANITE) || s.is(Blocks.DIORITE)
                || s.is(Blocks.ANDESITE) || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.CALCITE);
    }

    /** What the vanilla surface rule and Geology spread on an ocean floor: only for the shallows. */
    private static boolean loose(BlockState s) {
        return s.is(Blocks.GRAVEL) || s.is(Blocks.SAND) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.DIRT);
    }

    private static BlockState sediment(long seed, int x, int z, double metres) {
        // Edges between sediments are ragged: the depth each one is judged at wanders by a few tens of metres.
        metres += 120.0 * Simplex.fbm(seed ^ SALT ^ 31, x, z, 25.0, 2, 0.5);
        if (metres > -150.0) {
            double g = Simplex.fbm(seed ^ SALT ^ 32, x, z, 22.0, 2, 0.5);
            return (g > 0.4 ? Blocks.GRAVEL : g < -0.45 ? Blocks.CLAY : Blocks.SAND).defaultBlockState();
        }
        if (metres > -2600.0) {
            double gravel = Simplex.fbm(seed ^ SALT ^ 11, x, z, 30.0, 2, 0.5);
            // Turbidite fans: tongues of sand run out from the canyon mouths over the mud.
            double fan = Simplex.fbm(seed ^ SALT ^ 33, x, z, 160.0, 3, 0.5);
            if (gravel > 0.45) return Blocks.GRAVEL.defaultBlockState();
            if (fan > 0.35) return Blocks.SAND.defaultBlockState();
            return ModBlocks.TERRIGENOUS_MUD.get().defaultBlockState();
        }
        if (metres < -5600.0) return ModBlocks.HADAL_MUD.get().defaultBlockState();
        // Patches where the bottom current has sorted or swept the floor: the next sediment down shows through.
        double patch = Simplex.fbm(seed ^ SALT ^ 16, x, z, 40.0, 2, 0.5);
        if (patch > 0.42) metres -= 500.0;
        if (patch < -0.48) metres += 400.0;
        double ccd = ccd(seed, x, z);
        double rich = Simplex.fbm(seed ^ SALT ^ 13, x, z, 7000.0, 2, 0.5);
        if (rich > 0.38) return ModBlocks.SILICEOUS_OOZE.get().defaultBlockState();
        if (metres > ccd) return ModBlocks.CALCAREOUS_OOZE.get().defaultBlockState();
        double slow = Simplex.fbm(seed ^ SALT ^ 14, x, z, 220.0, 3, 0.5) + 0.4 * Simplex.fbm(seed ^ SALT ^ 15, x, z, 2400.0, 2, 0.5);
        return (slow > 0.38 ? ModBlocks.NODULE_CLAY.get() : ModBlocks.ABYSSAL_CLAY.get()).defaultBlockState();
    }

    static double ccd(long seed, int x, int z) {
        return CCD + CCD_WANDER * Simplex.fbm(seed ^ SALT ^ 12, x, z, 3000.0, 3, 0.5);
    }

    private static double unit(int x, int z, int which) {
        return SeafloorRelief.unit((long) x * 0x9E3779B97F4A7C15L ^ (long) z * 0xC2B2AE3D27D4EB4FL, which);
    }
}
