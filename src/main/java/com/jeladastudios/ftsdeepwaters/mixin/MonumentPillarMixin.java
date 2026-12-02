package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The legs of a monument: filled down until they meet something. However the monument came to stand where it does,
 * they stop {@link DeepWorld#MONUMENT_LEGS} blocks under it.
 */
@Mixin(StructurePiece.class)
public abstract class MonumentPillarMixin {
    @Redirect(method = "fillColumnDown", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos$MutableBlockPos;getY()I"))
    private int fts_deepwaters$shortLegs(BlockPos.MutableBlockPos pos, WorldGenLevel level, BlockState state, int x, int y, int z, BoundingBox box) {
        int at = pos.getY();
        if (DeepWorld.active() && ((StructurePiece) (Object) this).getType() == StructurePieceType.OCEAN_MONUMENT_BUILDING) {
            int start = ((StructurePiece) (Object) this).getBoundingBox().minY() - 1;
            if (at < start - DeepWorld.MONUMENT_LEGS) return Integer.MIN_VALUE;
        }
        return at;
    }
}
