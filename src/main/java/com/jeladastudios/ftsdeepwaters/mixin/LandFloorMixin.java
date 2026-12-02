package com.jeladastudios.ftsdeepwaters.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Names the Geology classes whose "bottom of the world" means the bottom of the land's rock. It adds nothing itself:
 * {@link LandFloorPlugin} rewrites their reads of the world's bottom to {@code DeepWorld.landFloor}.
 */
@Mixin(targets = {
        "com.jeladastudios.ftsgeology.worldgen.OreGenesis",
        "com.jeladastudios.ftsgeology.worldgen.OreGenesis$Deposit",
        "com.jeladastudios.ftsgeology.worldgen.OreOutcrops",
        "com.jeladastudios.ftsgeology.worldgen.DeepStructure",
        "com.jeladastudios.ftsgeology.worldgen.PetroleumFields",
        "com.jeladastudios.ftsgeology.worldgen.HotSpringSites",
        "com.jeladastudios.ftsgeology.worldgen.HotSpringShape",
        "com.jeladastudios.ftsgeology.worldgen.BlockGeysers",
        "com.jeladastudios.ftsgeology.worldgen.KarstCaves",
        "com.jeladastudios.ftsgeology.worldgen.SurfaceFeatures",
        "com.jeladastudios.ftsgeology.worldgen.EmergentGeyserHandler",
        "com.jeladastudios.ftsgeology.worldgen.SoilProfile",
        "com.jeladastudios.ftsgeology.worldgen.DeadTrees",
        "com.jeladastudios.ftsgeology.gas.world.GasWorldGen"
}, remap = false)
public abstract class LandFloorMixin {
}
