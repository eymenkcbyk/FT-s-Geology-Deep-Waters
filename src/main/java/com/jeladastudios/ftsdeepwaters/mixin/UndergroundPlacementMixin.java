package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.registry.ModTags;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsdeepwaters.world.structure.Underground;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before an underground structure is built into a chunk of a deep world, the bedrock and sea water where it goes become rock. */
@Mixin(StructureStart.class)
public abstract class UndergroundPlacementMixin {
    @Shadow
    public abstract Structure getStructure();

    @Shadow
    public abstract BoundingBox getBoundingBox();

    @Inject(method = "placeInChunk", at = @At("HEAD"))
    private void fts_deepwaters$rockNotBedrock(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                                               BoundingBox chunk, ChunkPos pos, CallbackInfo ci) {
        if (!DeepWorld.active() || !((StructureStart) (Object) this).isValid()) return;
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).wrapAsHolder(getStructure());
        if (holder.is(ModTags.KEPT_UNDERGROUND)) Underground.seat(level, getBoundingBox(), chunk);
    }
}
