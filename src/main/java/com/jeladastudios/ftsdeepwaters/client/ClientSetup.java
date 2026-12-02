package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.item.MaskItem;
import com.jeladastudios.ftsdeepwaters.net.DiveSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init(IEventBus mod) {
        mod.addListener(ClientSetup::layers);
        mod.addListener(ClientSetup::renderers);
        mod.addListener(VehicleClient::keys);
        mod.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(() ->
                {
                    net.minecraft.client.gui.screens.MenuScreens.register(com.jeladastudios.ftsdeepwaters.registry.ModMenus.SUBMARINE.get(), VehicleClient.SubmarineScreen::new);
                    net.minecraft.client.gui.screens.MenuScreens.register(com.jeladastudios.ftsdeepwaters.registry.ModMenus.COMPRESSOR.get(), CompressorScreen::new);
                }));
        MinecraftForge.EVENT_BUS.addListener(VehicleClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(VehicleClient::scroll);
        // Before anything else at the frame's end: a recording or screenshot of the frame must already have the dark.
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, DeepDark::onRenderTick);
        MinecraftForge.EVENT_BUS.addListener(VehicleClient::hideCrew);
        MinecraftForge.EVENT_BUS.addListener(VehicleClient::bossBar);
        MinecraftForge.EVENT_BUS.addListener(VehicleClient::frameDone);
        mod.addListener(ClientSetup::overlays);
        mod.addListener(com.jeladastudios.ftsdeepwaters.client.particle.Sprites::register);
        MinecraftForge.EVENT_BUS.addListener(Underwater::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(SonarHud::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(Underwater::onFogColour);
        if (System.getenv("DEEPWATERS_SHOTS") != null) com.jeladastudios.ftsdeepwaters.FtsDeepWaters.devHook("com.jeladastudios.ftsdeepwaters.debug.ClientShots");
        MinecraftForge.EVENT_BUS.addListener(ClientSetup::fog);
        MinecraftForge.EVENT_BUS.addListener(ClientSetup::sway);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GearModel.INNER, () -> GearModel.create(0.4F));
        event.registerLayerDefinition(GearModel.OUTER, () -> GearModel.create(0.7F));
        event.registerLayerDefinition(GearModel.HARD_SUIT, GearModel::hardSuit);
        GearRender.forget();
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        com.jeladastudios.ftsdeepwaters.registry.ModEntities.BY_ID.forEach((id, type) -> {
            var data = com.jeladastudios.ftsdeepwaters.creature.CreatureData.all().get(id);
            event.registerEntityRenderer(type.get(), ctx -> new CreatureRenderer(ctx, data));
        });
        vehicles(event);
    }

    private static void vehicles(EntityRenderersEvent.RegisterRenderers event) {
        com.jeladastudios.ftsdeepwaters.registry.ModEntities.SUBMARINE_TYPES.forEach((kind, type) ->
                event.registerEntityRenderer(type.get(), ctx -> new VehicleRenderers.SubmarineRenderer(ctx, kind.id)));
        event.registerEntityRenderer(com.jeladastudios.ftsdeepwaters.registry.ModEntities.DIVING_BELL.get(), VehicleRenderers.BellRenderer::new);
        event.registerEntityRenderer(com.jeladastudios.ftsdeepwaters.registry.ModEntities.TORPEDO.get(), ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 1.6F, true));
        event.registerEntityRenderer(com.jeladastudios.ftsdeepwaters.registry.ModEntities.HARPOON.get(), ctx -> new net.minecraft.client.renderer.entity.ArrowRenderer<com.jeladastudios.ftsdeepwaters.boss.Harpoon>(ctx) {
            private final net.minecraft.resources.ResourceLocation texture = new net.minecraft.resources.ResourceLocation(com.jeladastudios.ftsdeepwaters.FtsDeepWaters.ID, "textures/entity/harpoon.png");

            @Override
            public net.minecraft.resources.ResourceLocation getTextureLocation(com.jeladastudios.ftsdeepwaters.boss.Harpoon h) {
                return texture;
            }
        });
    }

    private static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerBelowAll("deep_dark", DeepDark::render);
        event.registerBelow(VanillaGuiOverlay.HELMET.id(), "mask", DiveHud::mask);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "instruments", DiveHud::instruments);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "sonar", SonarHud::render);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "vehicle", VehicleClient::hud);
    }

    /**
     * An eye in water cannot focus: without a mask the world under water is a blur a few blocks out. Through a mask's
     * pocket of air it is as clear as the water lets it be.
     */
    private static void fog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.WATER || Shaders.active()) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        boolean mask = p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MaskItem;
        float far = event.getFarPlaneDistance();
        event.setFarPlaneDistance(mask ? far * 1.35F : Math.min(far, 10.0F + far * 0.25F));
        if (!mask) event.setNearPlaneDistance(-4.0F);
        event.setCanceled(true);
    }

    /** Nitrogen narcosis: past 30 m the view sways a little, more the deeper it goes. */
    private static void sway(ViewportEvent.ComputeCameraAngles event) {
        DiveSyncPacket d = ClientDive.now();
        if (d == null || !d.inWater() || d.narcoticDepth() < 30) return;
        double strength = Math.min(4.0, (d.narcoticDepth() - 30.0) / 15.0);
        double t = (Minecraft.getInstance().player.tickCount + event.getPartialTick()) / 20.0;
        event.setRoll((float) (event.getRoll() + strength * Math.sin(t * 0.9)));
        event.setYaw((float) (event.getYaw() + strength * 0.4 * Math.sin(t * 0.53 + 1.0)));
    }
}
