package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.world.feature.BlueHole;
import com.jeladastudios.ftsdeepwaters.world.feature.SeaCave;
import com.jeladastudios.ftsdeepwaters.world.feature.Ships;
import com.jeladastudios.ftsdeepwaters.world.feature.Treasure;
import com.jeladastudios.ftsdeepwaters.world.feature.WhaleFall;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, FtsDeepWaters.ID);

    static {
        FEATURES.register("galley_wreck", Ships.Galley::new);
        FEATURES.register("galleon_wreck", Ships.Galleon::new);
        FEATURES.register("steamship_wreck", Ships.Steamship::new);
        FEATURES.register("whale_fall", WhaleFall::new);
        FEATURES.register("sunken_treasure", Treasure::new);
        FEATURES.register("blue_hole", BlueHole::new);
        FEATURES.register("sea_cave", SeaCave::new);
        FEATURES.register("lighthouse", com.jeladastudios.ftsdeepwaters.world.feature.Lighthouse::new);
        FEATURES.register("guarded_cave", com.jeladastudios.ftsdeepwaters.world.feature.BossCave::new);
    }

    private ModFeatures() {
    }
}
