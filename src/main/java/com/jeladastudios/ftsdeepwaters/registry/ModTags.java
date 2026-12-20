package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Floors loose enough to cloud the water when stirred. */
    public static final TagKey<Block> SILTY = BlockTags.create(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "silty"));

    /** What a side-scan sonar sees as a hard target: wreck timber, metal, bone, pottery. */
    public static final TagKey<Block> SONAR_HARD = BlockTags.create(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "sonar_hard"));
    /** What a metal detector answers to. */
    public static final TagKey<Block> METAL = BlockTags.create(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "metal"));

    /**
     * Structures that belong underground (strongholds, mineshafts, trial chambers, ancient cities): in a deep world they
     * are kept in the rock between the floor and the bedrock, never left hanging in the open sea. Other mods can add theirs.
     */
    public static final TagKey<net.minecraft.world.level.levelgen.structure.Structure> KEPT_UNDERGROUND = TagKey.create(
            net.minecraft.core.registries.Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "kept_underground"));

    private ModTags() {
    }
}
