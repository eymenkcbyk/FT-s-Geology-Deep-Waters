package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsgeology.config.GeyserConfig;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The bedrock {@link ReliefDeepMixin} cannot reach. With Geology's rock layers off, the fill lays whole sections of
 * plain stone under the ground without asking each block; and under the deepest trenches the band of stone kept under
 * the ground runs to the bottom of the world. This lays the bedrock of both afterwards.
 */
@Mixin(value = ReliefChunkGenerator.class, remap = false)
public abstract class ReliefFillMixin {
    /**
     * Geology fills each section of a chunk block by block. Under a deep world's land and shelves that is up to 448
     * blocks of bedrock a column, every one asked of the rock model only to come back bedrock: it doubled the time a
     * land chunk took. A section that lies wholly in the bedrock is laid as one block state instead. Should a later
     * Geology fill its sections another way, this does nothing and the fill stays as it was.
     */
    @Inject(method = "lambda$fill$9", at = @At("HEAD"), cancellable = true, require = 0)
    private static void fts_deepwaters$bedrockSection(ChunkAccess chunk, int highest, LevelChunkSection[] sections, int lowest, @Coerce Object deep,
                                                      BlockState a, int[] b, int[] c, BlockState d, boolean[] e, BlockState f, int index, CallbackInfo ci) {
        if (!DeepWorld.active()) return;
        int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
        if (y0 + 15 > DeepWorld.bedrockTop(lowest)) return;
        sections[index] = new LevelChunkSection(new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.BEDROCK.defaultBlockState(), PalettedContainer.Strategy.SECTION_STATES),
                sections[index].getBiomes());
        ci.cancel();
    }

    @Inject(method = "fill", at = @At("RETURN"))
    private void fts_deepwaters$bedrockUnderStone(ChunkAccess chunk, RandomState random, int[] top, float[] part, int[] pool, CallbackInfoReturnable<ChunkAccess> cir) {
        if (!DeepWorld.active()) return;
        int lowest = Integer.MAX_VALUE;
        for (int t : top) lowest = Math.min(lowest, t);
        int solid = DeepWorld.bedrockTop(lowest);
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        LevelChunkSection[] sections = chunk.getSections();
        int bottom = chunk.getMinBuildHeight();
        // The deepest trenches: the stone Geology keeps under the ground reaches the bottom of the world, and the
        // bedrock under it has no room left. The world still ends in bedrock there.
        if (lowest - 24 <= bottom + 4 && sections.length > 0) {
            LevelChunkSection section = sections[0];
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int t = top[dx * 16 + dz];
                    for (int y = bottom; y <= Math.min(bottom + 4, t - 2); y++) {
                        if (y == bottom || fts_deepwaters$chance(minX + dx, y, minZ + dz) < (bottom + 5 - y) / 5.0) {
                            section.setBlockState(dx, y - bottom, dz, bedrock, false);
                        }
                    }
                }
            }
            section.recalcBlockCounts();
        }
        if (GeyserConfig.LITHOLOGY.get()) return;
        for (int i = 0; i < sections.length; i++) {
            int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            if (y0 + 15 >= lowest - 24) break;
            if (y0 + 15 <= solid) {
                sections[i] = new LevelChunkSection(new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, bedrock, PalettedContainer.Strategy.SECTION_STATES), sections[i].getBiomes());
                continue;
            }
            LevelChunkSection section = sections[i];
            boolean any = false;
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int floor = DeepWorld.bedrockTop(top[dx * 16 + dz]);
                    for (int y = y0; y <= Math.min(y0 + 15, floor + 4); y++) {
                        if (y <= floor || fts_deepwaters$chance(minX + dx, y, minZ + dz) < (floor + 5 - y) / 5.0) {
                            section.setBlockState(dx, y - y0, dz, bedrock, false);
                            any = true;
                        }
                    }
                }
            }
            if (any) section.recalcBlockCounts();
        }
    }

    private static double fts_deepwaters$chance(int x, int y, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0x1000000;
    }
}
