package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.net.Net;
import com.jeladastudios.ftsdeepwaters.vehicle.DivingBell;
import com.jeladastudios.ftsdeepwaters.vehicle.SubInput;
import com.jeladastudios.ftsdeepwaters.vehicle.SubKeyPacket;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineMenu;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;

/** The pilot's keys and instruments, and the fitting-out screen. */
public final class VehicleClient {
    private static final String CATEGORY = "key.categories." + FtsDeepWaters.ID;
    public static final KeyMapping DESCEND = new KeyMapping("key.fts_deepwaters.descend", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping LIGHTS = new KeyMapping("key.fts_deepwaters.lights", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, CATEGORY);
    public static final KeyMapping ARM = new KeyMapping("key.fts_deepwaters.arm", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping PING = new KeyMapping("key.fts_deepwaters.ping", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);

    private VehicleClient() {
    }

    public static final KeyMapping TORPEDO = new KeyMapping("key.fts_deepwaters.torpedo", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_T, CATEGORY);

    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(TORPEDO);
        event.register(DESCEND);
        event.register(LIGHTS);
        event.register(ARM);
        event.register(PING);
    }

    /** How far the third-person camera stands back aboard a submarine or the bell, beyond its own distance: set by the wheel. */
    private static double zoom;

    public static double zoom() {
        return zoom;
    }

    /** Aboard a submarine or the bell, in third person, the mouse wheel moves the camera in and out instead of the hotbar. */
    public static void scroll(net.minecraftforge.client.event.InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null || mc.options.getCameraType().isFirstPerson()) return;
        if (!(p.getVehicle() instanceof Submarine) && !(p.getVehicle() instanceof DivingBell)) return;
        zoom = Math.max(-6.0, Math.min(24.0, zoom - event.getScrollDelta() * 1.5));
        event.setCanceled(true);
    }

    /** Whoever sits in a submarine is inside its hull: not drawn sitting on top of it. */
    public static void hideCrew(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity().getVehicle() instanceof Submarine) event.setCanceled(true);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        boolean jump = p.input != null && p.input.jumping;
        SubInput.ascend = jump;
        SubInput.descend = DESCEND.isDown();
        if (p.getVehicle() instanceof Submarine) {
            while (LIGHTS.consumeClick()) Net.toServer(new SubKeyPacket(SubKeyPacket.LIGHTS));
            // The arm cuts for as long as its key is held.
            while (ARM.consumeClick()) {
            }
            if (ARM.isDown() && p.tickCount % 2 == 0) Net.toServer(new SubKeyPacket(SubKeyPacket.ARM));
            while (PING.consumeClick()) Net.toServer(new SubKeyPacket(SubKeyPacket.PING));
            while (TORPEDO.consumeClick()) Net.toServer(new SubKeyPacket(SubKeyPacket.TORPEDO));
        } else if (p.getVehicle() instanceof DivingBell && p.tickCount % 2 == 0) {
            if (jump) Net.toServer(new SubKeyPacket(SubKeyPacket.WINCH_UP));
            else if (SubInput.descend) Net.toServer(new SubKeyPacket(SubKeyPacket.WINCH_DOWN));
        }
    }

    /** The submarine's own instruments while aboard: depth against its rating, hull, battery, cabin air. */
    private static int bossBottom, bossBottomNow;

    /** Where the boss bars end: the vehicle panels sit under them rather than over them. */
    public static void bossBar(net.minecraftforge.client.event.CustomizeGuiOverlayEvent.BossEventProgress event) {
        bossBottomNow = Math.max(bossBottomNow, event.getY() + event.getIncrement());
    }

    public static void frameDone(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
        bossBottom = bossBottomNow;
        bossBottomNow = 0;
    }

    public static void hud(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        if (mc.player.getVehicle() instanceof DivingBell bell) {
            String s = String.format(Locale.ROOT, "%s %.0f / %.0f m", Component.translatable("hud.fts_deepwaters.cable").getString(), bell.cable() * 10, DivingBell.MAX_CABLE * 10);
            int top = Math.max(4, bossBottom);
            g.fill(width / 2 - 70, top, width / 2 + 70, top + 14, 0xB0101820);
            g.drawCenteredString(mc.font, s, width / 2, top + 3, 0xFFD8E6EE);
            return;
        }
        if (!(mc.player.getVehicle() instanceof Submarine sub)) return;
        int x = width / 2 - 110, y = Math.max(4, bossBottom), w = 220;
        g.fill(x, y, x + w, y + 34, 0xB0101820);
        g.renderOutline(x, y, w, 34, 0xFF2E4A5C);
        float over = sub.depth() / sub.rating();
        int dc = over > 1 ? 0xFFF0605A : over > 0.85 ? 0xFFF0C24B : 0xFF63C7F2;
        g.drawString(mc.font, String.format(Locale.ROOT, "%.0f m / %d m", sub.depth(), sub.rating()), x + 6, y + 4, dc, false);
        bar(g, x + 6, y + 16, 66, sub.integrity() / 100F, sub.integrity() > 60 ? 0xFF6BD18A : sub.integrity() > 30 ? 0xFFF0C24B : 0xFFF0605A,
                Component.translatable("hud.fts_deepwaters.hull").getString());
        bar(g, x + 78, y + 16, 66, (float) sub.energy() / Math.max(1, sub.capacity()), 0xFFF2C230, Component.translatable("hud.fts_deepwaters.battery").getString());
        bar(g, x + 150, y + 16, 64, 1 - sub.co2() / 100F, sub.co2() < 40 ? 0xFF63C7F2 : 0xFFF0605A, "CO₂");
        if (sub.lamps()) g.drawString(mc.font, "☀", x + w - 12, y + 4, 0xFFF2E27A, false);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float v, int colour, String label) {
        g.drawString(Minecraft.getInstance().font, label, x, y, 0xFF7E97A6, false);
        g.fill(x, y + 10, x + w, y + 14, 0xFF0A1418);
        g.fill(x, y + 10, x + (int) (w * Math.max(0, Math.min(1, v))), y + 14, colour);
    }

    /** Drawn, not from a picture: slot frames named for what goes in them. */
    public static final class SubmarineScreen extends AbstractContainerScreen<SubmarineMenu> {
        private static final String[] NAMES = {"hull", "hull", "motor", "battery", "battery", "sonar", "lights", "scrubber"};

        public SubmarineScreen(SubmarineMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            imageWidth = 176;
            imageHeight = menu.inventoryTop() + 82;
            inventoryLabelY = menu.inventoryTop() - 10;
        }

        @Override
        protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
            int x = leftPos, y = topPos;
            g.fill(x, y, x + imageWidth, y + imageHeight, 0xF0182630);
            g.renderOutline(x, y, imageWidth, imageHeight, 0xFF3E6A80);
            for (int i = 0; i < SubmarineMenu.PART_XY.length; i++) {
                int sx = x + SubmarineMenu.PART_XY[i][0] - 1, sy = y + SubmarineMenu.PART_XY[i][1] - 1;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C161C);
                g.renderOutline(sx, sy, 18, 18, 0xFFB5893B);
                g.drawString(font, Component.translatable("slot.fts_deepwaters." + NAMES[i]), sx, sy - 9, 0xFF9AB4C2, false);
            }
            if (menu.cargo > 0) {
                int sx = x + SubmarineMenu.DRILL_XY[0] - 1, sy = y + SubmarineMenu.DRILL_XY[1] - 1;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C161C);
                g.renderOutline(sx, sy, 18, 18, 0xFFB5893B);
                Component label = Component.translatable("slot.fts_deepwaters.drill");
                g.drawString(font, label, sx - font.width(label) - 4, sy + 5, 0xFF9AB4C2, false);
            }
            for (var slot : menu.slots) {
                if (slot.index < com.jeladastudios.ftsdeepwaters.vehicle.Submarine.PARTS || slot.getContainerSlot() == menu.sub.drillSlot() && menu.cargo > 0) continue;
                g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF0C161C);
                g.renderOutline(x + slot.x - 1, y + slot.y - 1, 18, 18, 0xFF2E4A5C);
            }
        }

        @Override
        protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
            g.drawString(font, title, 8, 6, 0xFFD8E6EE, false);
            g.drawString(font, Component.translatable("hud.fts_deepwaters.sub_depth", Math.round(menu.sub.depth()), menu.sub.rating()), 8,
                    menu.cargo > 0 ? 78 : menu.inventoryTop() - 22, 0xFF7E97A6, false);
            g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xFFD8E6EE, false);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            renderBackground(g);
            super.render(g, mouseX, mouseY, partialTick);
            renderTooltip(g, mouseX, mouseY);
        }
    }
}
