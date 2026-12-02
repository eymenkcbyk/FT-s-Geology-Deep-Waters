package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Floors loose enough to cloud the water when stirred. */
    public static final TagKey<Block> SILTY = BlockTags.create(new ResourceLocation(FtsDeepWaters.ID, "silty"));

    /** What a side-scan sonar sees as a hard target: wreck timber, metal, bone, pottery. */
    public static final TagKey<Block> SONAR_HARD = BlockTags.create(new ResourceLocation(FtsDeepWaters.ID, "sonar_hard"));
    /** What a metal detector answers to. */
    public static final TagKey<Block> METAL = BlockTags.create(new ResourceLocation(FtsDeepWaters.ID, "metal"));

    private ModTags() {
    }
}
