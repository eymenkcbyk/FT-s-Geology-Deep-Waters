package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.item.DiveComputerItem;
import com.jeladastudios.ftsdeepwaters.item.MaskItem;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.net.DiveSyncPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** The diver's instruments on the screen, and the frame of the mask round the view. */
public final class DiveHud {
    private static final ResourceLocation MASK = new ResourceLocation(FtsDeepWaters.ID, "textures/misc/mask_overlay.png");
    private static final int PANEL = 0xB0101820, EDGE = 0xFF2E4A5C, TEXT = 0xFFD8E6EE, DIM = 0xFF7E97A6;
    private static final int GOOD = 0xFF6BD18A, WARN = 0xFFF0C24B, BAD = 0xFFF0605A, CYAN = 0xFF63C7F2;

    private DiveHud() {
    }

    public static void mask(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
        if (!(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MaskItem) || !p.isEyeInFluid(FluidTags.WATER)) return;
        // Drawn as the vanilla vignette is, clear of the depth buffer: a shader pack's GUI pass keeps depth testing on,
        // and a frame pushed back to z -90 was hidden behind it.
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blit(MASK, 0, 0, 0, 0.0F, 0.0F, width, height, width, height);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
    }

    public static void instruments(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) return;
        DiveSyncPacket d = ClientDive.now();
        DiveComputerItem instrument = DiveComputerItem.carried(p);
        boolean scuba = p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ScubaSetItem;
        if (d == null || (!d.inWater() && d.bubbles() < 0.5 && (instrument == null || !instrument.computer() || d.ascentMinutes() == 0 && d.noStop() >= 99))) return;
        if (instrument == null && !scuba) return;
        Font f = mc.font;
        List<Line> lines = new ArrayList<>();
        if (instrument != null) {
            lines.add(new Line(t("depth"), String.format(Locale.ROOT, "%.1f m", d.depth()), CYAN,
                    String.format(Locale.ROOT, "%s %.0f", t("max").getString(), d.maxDepth())));
            // The body counts each block as less than the map does: show both, so hulls and suits can be judged.
            if (Math.abs(d.mapDepth() - d.depth()) > 1.0F) lines.add(new Line(t("map_depth"), String.format(Locale.ROOT, "%.0f m", d.mapDepth()), DIM, null));
            lines.add(new Line(t("time"), String.format(Locale.ROOT, "%d:%02d", d.diveSeconds() / 60, d.diveSeconds() % 60), TEXT,
                    String.format(Locale.ROOT, "%.0f°C", d.waterTemperature())));
        }
        if (scuba && d.bar() >= 0) {
            int c = d.bar() > 50 ? GOOD : d.bar() > 20 ? WARN : BAD;
            lines.add(new Line("Air".equals(d.gas()) ? Component.translatable("gas.fts_deepwaters.air") : Component.literal(d.gas()), String.format(Locale.ROOT, "%.0f bar", d.bar()), c, null));
        }
        if (instrument != null && instrument.computer()) {
            if (d.noStop() > 0) {
                lines.add(new Line(t("ndl"), d.noStop() >= 99 ? "99+" : d.noStop() + " min", d.noStop() > 5 ? GOOD : WARN, null));
            } else {
                lines.add(new Line(t("stop"), String.format(Locale.ROOT, "%.0f m  %d min", d.stopDepth(), d.stopMinutes()), BAD,
                        t("tts").getString() + " " + d.ascentMinutes()));
            }
            int oc = d.ppo2() > 1.6 || d.ppo2() < 0.16 ? BAD : d.ppo2() > 1.4 ? WARN : TEXT;
            lines.add(new Line(Component.literal("pO₂"), String.format(Locale.ROOT, "%.2f", d.ppo2()), oc,
                    String.format(Locale.ROOT, "CNS %.0f%%", d.cns())));
            float rate = d.ascentRate();
            if (rate > 3.0F) {
                int rc = rate > 18 ? BAD : rate > 10 ? WARN : GOOD;
                lines.add(new Line(t("ascent"), String.format(Locale.ROOT, "%.0f m/min", rate), rc, rate > 10 ? t("slow").getString() : null));
            }
        }
        List<Component> warnings = new ArrayList<>();
        if (d.narcoticDepth() > 30 && d.inWater()) warnings.add(t("narcosis"));
        if (d.bubbles() >= 1.0) warnings.add(t("bends"));
        if (d.warmth() < 60) warnings.add(t("cold"));

        int labelW = 0, valueW = 0, extraW = 0;
        for (Line l : lines) {
            labelW = Math.max(labelW, f.width(l.label));
            valueW = Math.max(valueW, f.width(l.value));
            if (l.extra != null) extraW = Math.max(extraW, f.width(l.extra));
        }
        int w = 5 + labelW + 6 + valueW + (extraW > 0 ? 8 + extraW : 0) + 5;
        for (Component c : warnings) w = Math.max(w, f.width(c) + 10);
        int h = lines.size() * 11 + warnings.size() * 10 + 6;
        int x = width - w - 6, y = height / 2 - h / 2;
        g.fill(x, y, x + w, y + h, PANEL);
        g.renderOutline(x, y, w, h, EDGE);
        int ly = y + 4;
        for (Line l : lines) {
            g.drawString(f, l.label, x + 5, ly, DIM, false);
            g.drawString(f, l.value, x + 5 + labelW + 6, ly, l.colour, false);
            if (l.extra != null) g.drawString(f, l.extra, x + w - 5 - f.width(l.extra), ly, DIM, false);
            ly += 11;
        }
        boolean blink = (p.tickCount / 10) % 2 == 0;
        for (Component c : warnings) {
            if (blink) g.drawString(f, c, x + 5, ly, BAD, false);
            ly += 10;
        }
    }

    private static Component t(String key) {
        return Component.translatable("hud.fts_deepwaters." + key);
    }

    private record Line(Component label, String value, int colour, String extra) {
    }
}
