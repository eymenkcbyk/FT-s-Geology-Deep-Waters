package com.jeladastudios.ftsdeepwaters.mixin;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$Context")
public interface SurfaceContextAccess {
    @Accessor("chunk")
    ChunkAccess fts_deepwaters$chunk();

    @Accessor("context")
    WorldGenerationContext fts_deepwaters$context();
}
