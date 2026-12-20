package com.jeladastudios.ftsdeepwaters;

import com.jeladastudios.ftsdeepwaters.dive.Diving;
import com.jeladastudios.ftsdeepwaters.net.Net;
import com.jeladastudios.ftsdeepwaters.registry.ModBlockEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.config.ModConfig;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.neoforged.bus.api.IEventBus;
import com.mojang.logging.LogUtils;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(FtsDeepWaters.ID)
public final class FtsDeepWaters {
    public static final String ID = "fts_deepwaters";
    public static final Logger LOG = LogUtils.getLogger();

    public static IEventBus MOD_BUS;

    public FtsDeepWaters(IEventBus mod, ModContainer container) {
        MOD_BUS = mod;
        com.jeladastudios.ftsdeepwaters.item.DiveGear.Materials.REGISTER.register(mod);
        ModBlocks.BLOCKS.register(mod);
        ModEntities.register(mod);
        ModItems.register(mod);
        ModBlockEntities.TYPES.register(mod);
        mod.addListener(ModBlockEntities::capabilities);
        com.jeladastudios.ftsdeepwaters.registry.ModFeatures.FEATURES.register(mod);
        com.jeladastudios.ftsdeepwaters.world.structure.DeepStructures.TYPES.register(mod);
        com.jeladastudios.ftsdeepwaters.world.structure.DeepStructures.PIECES.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModMenus.MENUS.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModParticles.TYPES.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModSounds.SOUNDS.register(mod);
        com.jeladastudios.ftsdeepwaters.registry.ModEffects.EFFECTS.register(mod);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.boss.BossSpawner::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.compat.FlowingFluidsCompat::onServerStarted);
        container.registerConfig(ModConfig.Type.SERVER, Config.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        mod.addListener(Net::register);
        NeoForge.EVENT_BUS.addListener(Diving::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Diving::onRespawn);
        NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.vehicle.Dismount::onMount);
        NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Progress::onLogin);
        NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Trades::villagers);
        NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Trades::wanderer);
        NeoForge.EVENT_BUS.addListener(com.jeladastudios.ftsdeepwaters.progress.Progress::onPlayerTick);
        if (FMLEnvironment.dist == Dist.CLIENT) com.jeladastudios.ftsdeepwaters.client.ClientSetup.init(mod);
        NeoForge.EVENT_BUS.addListener(DeepWorld::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(DeepWorld::onServerStopped);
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
