package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.SeafloorPainter;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the surface, the carvers and Geology's own rock: the sea floor's sediment and crust. */
@Mixin(value = ReliefChunkGenerator.class, remap = false)
public abstract class ReliefPaintMixin {
    @Inject(method = "geology", at = @At("RETURN"))
    private void fts_deepwaters$seafloor(ChunkAccess chunk, CallbackInfo ci) {
        SeafloorPainter.paint(chunk);
    }
}
