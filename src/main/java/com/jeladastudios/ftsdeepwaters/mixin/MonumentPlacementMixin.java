package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A monument stands at a set height, Y=39, on legs that reach down to the floor. In a deep sea the floor under most of
 * the ocean is hundreds of blocks below: there it is only built where the floor comes up to meet its legs.
 */
@Mixin(OceanMonumentStructure.class)
public abstract class MonumentPlacementMixin {
    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void fts_deepwaters$onlyWhereItStands(Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (!DeepWorld.active()) return;
        int cx = context.chunkPos().getBlockX(9), cz = context.chunkPos().getBlockZ(9);
        for (int[] o : new int[][]{{0, 0}, {-29, -29}, {29, -29}, {-29, 29}, {29, 29}}) {
            int floor = context.chunkGenerator().getBaseHeight(cx + o[0], cz + o[1], Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            if (floor < DeepWorld.MONUMENT_FLOOR) {
                cir.setReturnValue(Optional.empty());
                return;
            }
        }
    }
}
