package com.jeladastudios.ftsdeepwaters.world;

import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsgeology.worldgen.relief.Simplex;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The rock under the deep sea, where Geology's lithology has nothing to say: a section through ocean crust, top down.
 *
 * <ol>
 *   <li>Layer 1, old sediment turned to rock, thick off the continents and thin on the open ocean, thinner still on
 *       slopes and seamounts. Its beds follow where it was laid: turbidites (shale with sandstone beds) on the slope and
 *       rise; chalk with chert bands above the carbonate compensation depth; claystone (shale) with chert below it.
 *       The beds are wavy and a few blocks thick.</li>
 *   <li>Layer 2A, pillow lava.</li>
 *   <li>Layer 2B, sheeted dykes: thin upright sheets of basalt side by side.</li>
 *   <li>Layer 3, gabbro, with pods of peridotite and serpentinite low down.</li>
 * </ol>
 */
public final class OceanCrust {
    private static final long SALT = 0x0CEA_C2B5L;
    private static volatile BlockState[] blocks;

    private OceanCrust() {
    }

    private static final int SHALE = 0, SANDSTONE = 1, CHALK = 2, CHERT = 3, PILLOW = 4, DYKE = 5, DYKE_DARK = 6, GABBRO = 7, PERIDOTITE = 8, SERPENTINITE = 9;

    /**
     * @param depth  blocks below the top of the column's ground
     * @param metres the depth of the sea floor here, metres (negative)
     * @param steep  the largest step to a neighbouring column, blocks
     */
    static BlockState rock(long seed, int x, int y, int z, int depth, double metres, int steep, double ccd) {
        BlockState[] b = blocks();
        int pile = pile(seed, x, z, metres, steep);
        if (depth < pile) return b[bed(seed, x, y, z, metres, ccd)];
        int below = depth - pile;
        int pillows = 4 + (int) (3.0 * unit(seed, x, z, 1));
        if (below < pillows) return b[PILLOW];
        int dykes = 9 + (int) (6.0 * unit(seed, x, z, 2));
        if (below < pillows + dykes) {
            // Upright sheets a block or two wide, all along one strike: the ridge axis they were fed from.
            double strike = Math.PI * Simplex.fbm(seed ^ SALT ^ 3, x, z, 9000.0, 2, 0.5);
            double across = x * Math.cos(strike) + z * Math.sin(strike);
            return b[Math.floorMod((int) Math.floor(across / 1.6 + 0.8 * Simplex.fbm(seed ^ SALT ^ 4, x, z, 12.0, 1, 0.5)), 3) == 0 ? DYKE_DARK : DYKE];
        }
        int deep = below - pillows - dykes;
        if (deep > 25) {
            double pod = Simplex.fbm(seed ^ SALT ^ 5, x + y * 0.7, z - y * 0.5, 30.0, 2, 0.5);
            if (pod > 0.42) return b[pod > 0.52 ? PERIDOTITE : SERPENTINITE];
        }
        return b[GABBRO];
    }

    /** How thick layer 1 is, blocks. */
    private static int pile(long seed, int x, int z, double metres, int steep) {
        double supply = metres > -3200.0 ? 1.0 - (-metres - 150.0) / 3050.0 : 0.0;
        // Three to five hundred metres on the abyssal plain, two or three times that off a continent.
        double t = 22.0 + 30.0 * Math.max(0.0, supply) + 8.0 * Simplex.fbm(seed ^ SALT ^ 6, x, z, 400.0, 2, 0.5);
        if (metres < -5600.0) t = 14.0;
        t -= 1.5 * steep;
        return Math.max(1, (int) t);
    }

    private static int bed(long seed, int x, int y, int z, double metres, double ccd) {
        // Wavy bedding: the beds bend over hills and pinch out a little, three blocks on average.
        double warp = 3.0 * Simplex.fbm(seed ^ SALT ^ 7, x, z, 90.0, 2, 0.5) + 1.2 * Simplex.fbm(seed ^ SALT ^ 8, x, z, 22.0, 2, 0.5);
        double level = (y + warp) / 3.0;
        int n = (int) Math.floor(level);
        double kind = unit(seed ^ n * 0x9E3779B97F4A7C15L, 0, 0, 9);
        if (metres > -3000.0) return kind < 0.3 ? SANDSTONE : SHALE;
        if (metres > ccd) return kind < 0.2 ? CHERT : CHALK;
        return kind < 0.15 ? CHERT : SHALE;
    }

    private static double unit(long seed, int x, int z, int which) {
        return SeafloorRelief.unit(seed ^ (long) x * 0x9E3779B97F4A7C15L ^ (long) z * 0xC2B2AE3D27D4EB4FL, which);
    }

    /** The deepest layer's rock, gabbro: what an underground structure is set in where the bedrock would be. */
    public static BlockState gabbro() {
        return blocks()[GABBRO];
    }

    private static BlockState[] blocks() {
        BlockState[] b = blocks;
        if (b != null) return b;
        b = new BlockState[10];
        b[SHALE] = geology("shale", Blocks.STONE);
        b[SANDSTONE] = Blocks.SANDSTONE.defaultBlockState();
        b[CHALK] = Blocks.CALCITE.defaultBlockState();
        b[CHERT] = geology("chert", Blocks.SMOOTH_BASALT);
        b[PILLOW] = ModBlocks.PILLOW_BASALT.get().defaultBlockState();
        b[DYKE] = Blocks.BASALT.defaultBlockState();
        b[DYKE_DARK] = Blocks.SMOOTH_BASALT.defaultBlockState();
        b[GABBRO] = geology("gabbro", Blocks.DEEPSLATE);
        b[PERIDOTITE] = geology("peridotite", Blocks.DEEPSLATE);
        b[SERPENTINITE] = geology("serpentinite", Blocks.DEEPSLATE);
        blocks = b;
        return b;
    }

    private static BlockState geology(String name, Block fallback) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("fts_geology", name));
        return (b == null || b == Blocks.AIR ? fallback : b).defaultBlockState();
    }
}
