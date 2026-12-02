package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * The dark of the deep sea while a shader pack draws the world. A pack colours its own water the same at every depth,
 * so without the mod's fog the abyss is as bright as a reef. Over the finished picture this lays a darkness that grows
 * with the camera's depth as the mod's own fog does. Lamps and other block light near the camera open a pool of light
 * in the middle of it, as a lamp does in dark water.
 */
public final class DeepDark {
    private static final ResourceLocation POOL = new ResourceLocation(FtsDeepWaters.ID, "deep_dark_pool");
    private static final int SIZE = 256;
    private static boolean made;
    private static float shown;

    private DeepDark() {
    }

    /** How dark the water is at a depth in metres: 0 in the sunlit water, near black below a kilometre. */
    static float darkness(double depth) {
        if (depth < 60) return 0;
        double t = (depth - 60) / 900.0;
        return (float) Math.min(0.94, 0.94 * (1.0 - Math.exp(-3.0 * t)));
    }

    /**
     * With the HUD hidden (F1) the game draws no overlays at all, this one included, and a picture taken that way
     * would show the deep as bright as a reef. Then it is laid at the end of the frame instead, before the frame is
     * shown, with nothing over it to hide.
     */
    public static void onRenderTick(net.minecraftforge.event.TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || !mc.options.hideGui || mc.screen != null || mc.level == null) return;
        // The frame's GUI projection, and the view pushed back into it as the game does for its own overlays: without
        // it the quad stands in front of the near plane and is clipped away.
        var window = mc.getWindow();
        float far = net.minecraftforge.client.ForgeHooksClient.getGuiFarPlane();
        RenderSystem.setProjectionMatrix(new org.joml.Matrix4f().setOrtho(0.0F, (float) (window.getWidth() / window.getGuiScale()),
                (float) (window.getHeight() / window.getGuiScale()), 0.0F, 1000.0F, far), com.mojang.blaze3d.vertex.VertexSorting.ORTHOGRAPHIC_Z);
        var view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        view.translate(0.0F, 0.0F, 1000.0F - far);
        RenderSystem.applyModelViewMatrix();
        GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        render(null, g, event.renderTickTime, window.getGuiScaledWidth(), window.getGuiScaledHeight());
        g.flush();
        view.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !Shaders.active()) {
            shown = 0;
            return;
        }
        double depth = Underwater.cameraDepth();
        float target = depth < 0 ? 0 : Math.min(0.97F, darkness(depth) * (float) com.jeladastudios.ftsdeepwaters.Config.darkness());
        // Night vision sees through the dark here as it does without a pack.
        if (mc.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) {
            target *= 1.0F - 0.85F * net.minecraft.client.renderer.GameRenderer.getNightVisionScale(mc.player, partialTick);
        }
        // Eased so a wave washing over the camera does not flicker it.
        shown += (target - shown) * 0.08F;
        if (shown < 0.01F) return;
        float lit = Math.max(light(mc, BlockPos.containing(mc.gameRenderer.getMainCamera().getPosition())),
                light(mc, BlockPos.containing(mc.player.getEyePosition(partialTick))));
        // A submarine's floodlights reach far ahead of it; in third person the camera stands back out of their light,
        // but what it looks at is the lit hull and the water before it.
        if (mc.player.getVehicle() instanceof com.jeladastudios.ftsdeepwaters.vehicle.Submarine sub && sub.lamps()) lit = 1.0F;
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int edge = (int) (shown * 255) << 24;
        if (lit <= 0.05F) {
            g.fill(0, 0, width, height, edge);
        } else {
            pool();
            float centre = shown * (1.0F - 0.8F * lit);
            // The pool texture holds how much of the extra dark between centre and edge each point gets.
            g.fill(0, 0, width, height, (int) (centre * 255) << 24);
            // The fill above draws through its own render type, which turns blending off when it is done.
            g.flush();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (shown - centre) / Math.max(0.01F, 1.0F - centre));
            int side = (int) (Math.max(width, height) * 1.4F);
            g.blit(POOL, (width - side) / 2, (height - side) / 2, 0, 0.0F, 0.0F, side, side, side, side);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** The brightest block light a step or two round a point: a lamp's light, which the camera may sit just outside. */
    private static float light(Minecraft mc, BlockPos at) {
        int best = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dy = -2; dy <= 2; dy += 2) {
                for (int dz = -2; dz <= 2; dz += 2) {
                    best = Math.max(best, mc.level.getBrightness(LightLayer.BLOCK, p.setWithOffset(at, dx, dy, dz)));
                }
            }
        }
        return best / 15.0F;
    }

    private static void pool() {
        if (made) return;
        made = true;
        NativeImage img = new NativeImage(SIZE, SIZE, false);
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                double dx = (x + 0.5) / SIZE * 2 - 1, dy = (y + 0.5) / SIZE * 2 - 1;
                double r = Math.sqrt(dx * dx + dy * dy);
                double a = Math.max(0, Math.min(1, (r - 0.05) / 0.8));
                a = a * a * (3 - 2 * a);
                img.setPixelRGBA(x, y, (int) (a * 255) << 24);
            }
        }
        DynamicTexture texture = new DynamicTexture(img);
        // Smoothed when it is stretched over the screen, so the edge of the light is a fade and not a stair of pixels.
        texture.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(POOL, texture);
    }
}
