package com.jeladastudios.ftsdeepwaters;

import com.jeladastudios.ftsdeepwaters.dive.Diving;
import com.jeladastudios.ftsdeepwaters.net.Net;
import com.jeladastudios.ftsdeepwaters.registry.ModBlockEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(FtsDeepWaters.ID)
public final class FtsDeepWaters {
    public static final String ID = "fts_deepwaters";
    public static final Logger LOG = LogUtils.getLogger();

    public FtsDeepWaters() {
        IEventBus mod = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(mod);
        ModEntities.register(mod);
        ModItems.register(mod);
        ModBlockEntities.TYPES.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModFeatures.FEATURES.register(mod);
        com.jeladastudios.ftsdeepwaters.world.structure.DeepStructures.TYPES.register(mod);
        com.jeladastudios.ftsdeepwaters.world.structure.DeepStructures.PIECES.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModMenus.MENUS.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModParticles.TYPES.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModSounds.SOUNDS.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModEffects.EFFECTS.register(mod);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.boss.BossSpawner::tick);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.compat.FlowingFluidsCompat::onServerStarted);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        Net.register();
        MinecraftForge.EVENT_BUS.addListener(Diving::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(Diving::onRespawn);
        MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.vehicle.Dismount::onMount);
        MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Progress::onLogin);
        MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Trades::villagers);
        MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Trades::wanderer);
        MinecraftForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Progress::onPlayerTick);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.jeladastudios.ftsdeepwaters.client.ClientSetup.init(mod));
        MinecraftForge.EVENT_BUS.addListener(DeepWorld::onServerAboutToStart);
        MinecraftForge.EVENT_BUS.addListener(DeepWorld::onServerStopped);
        // The test harness lives in the development tree only and is left out of the built jar.
        if (System.getenv("DEEPWATERS_PROBE") != null) devHook("com.jeladastudios.ftsdeepwaters.debug.Probe");
    }

    /** Starts a piece of the development test harness by name, if this build has it. */
    public static void devHook(String type) {
        try {
            Class.forName(type).getMethod("register").invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.warn("Test harness {} is not in this build", type);
        }
    }
}
