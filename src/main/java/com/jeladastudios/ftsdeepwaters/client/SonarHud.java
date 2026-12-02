package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.registry.ModSounds;
import com.jeladastudios.ftsdeepwaters.registry.ModTags;
import com.jeladastudios.ftsdeepwaters.sonar.SideScan;
import com.jeladastudios.ftsdeepwaters.sonar.SonarItem;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;

/**
 * The sonar screens. A fish finder draws the water under the player as it passes: the floor as a band, fish as arches.
 * A side-scan ping shows its strip of floor for a while. A metal detector beeps faster as metal comes closer.
 */
public final class SonarHud {
    private static final int HISTORY = 140;
    private static final ArrayDeque<Column> columns = new ArrayDeque<>();
    private static double range = 60;
    private static DynamicTexture scan;
    private static ResourceLocation scanId;
    private static long scanAt;
    private static int beepTimer;
    private static double metal = -1;

    private record Column(double floor, double surface, float[] echoes) {
    }

    private SonarHud() {
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        if (SonarItem.holds(p, SonarItem.Kind.FISH_FINDER) && p.tickCount % 5 == 0) sound(mc.level, p);
        if (SonarItem.holds(p, SonarItem.Kind.METAL_DETECTOR)) detect(mc, p);
        else metal = -1;
    }

    /** One column of echoes straight down from where the player is, or from the water under a boat. */
    private static void sound(ClientLevel level, LocalPlayer p) {
        BlockPos.MutableBlockPos at = BlockPos.containing(p.getX(), p.getY() + 1, p.getZ()).mutable();
        int start = at.getY();
        while (at.getY() > start - 8 && !level.getFluidState(at).is(FluidTags.WATER)) at.move(0, -1, 0);
        if (!level.getFluidState(at).is(FluidTags.WATER)) {
            columns.addFirst(new Column(-1, 0, new float[0]));
            trim();
            return;
        }
        int top = Pressure.surfaceAbove(level, at, 700);
        double surface = Pressure.metresAt(level, top + 0.9);
        int y = at.getY();
        while (y > level.getMinBuildHeight() && level.getBlockState(at.setY(y)).getFluidState().is(FluidTags.WATER)) y--;
        double floor = surface - Pressure.metresAt(level, y + 1);
        List<Float> echoes = new ArrayList<>();
        double cone = Math.tan(Math.toRadians(16));
        AABB box = new AABB(p.getX() - 3, y, p.getZ() - 3, p.getX() + 3, start, p.getZ() + 3).inflate((start - y) * cone, 0, (start - y) * cone);
        for (Entity e : level.getEntities(p, box, x -> x instanceof LivingEntity && !(x instanceof Player) && x.isInWater())) {
            double down = start - e.getY();
            double r = Math.hypot(e.getX() - p.getX(), e.getZ() - p.getZ());
            if (r > 2 + down * cone) continue;
            echoes.add((float) (surface - Pressure.metresAt(level, e.getY() + e.getBbHeight() / 2)));
            echoes.add(Math.min(4F, e.getBbWidth() * 2F + 0.5F));
        }
        float[] e = new float[echoes.size()];
        for (int i = 0; i < e.length; i++) e[i] = echoes.get(i);
        columns.addFirst(new Column(floor, surface, e));
        trim();
        double deepest = 20;
        for (Column c : columns) deepest = Math.max(deepest, c.floor);
        range = range + (deepest * 1.15 - range) * 0.2;
    }

    private static void trim() {
        while (columns.size() > HISTORY) columns.removeLast();
    }

    /** The nearest hard, man-made or metal thing within reach: the beeps quicken as it closes. */
    private static void detect(Minecraft mc, LocalPlayer p) {
        if (p.tickCount % 10 == 0) {
            double best = -1;
            BlockPos centre = p.blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(centre.offset(-8, -8, -8), centre.offset(8, 8, 8))) {
                if (!mc.level.getBlockState(b).is(ModTags.METAL)) continue;
                double d = Math.sqrt(b.distSqr(centre));
                if (best < 0 || d < best) best = d;
            }
            metal = best;
        }
        if (metal < 0) return;
        int every = (int) (4 + metal * 2.5);
        if (++beepTimer >= every) {
            beepTimer = 0;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.METAL_BEEP.get(), 1.0F + (float) Math.max(0, 8 - metal) * 0.08F, 0.5F));
        }
    }

    public static void sideScan(byte[] image) {
        Minecraft mc = Minecraft.getInstance();
        NativeImage img = new NativeImage(SideScan.ACROSS, SideScan.ALONG, false);
        for (int a = 0; a < SideScan.ALONG; a++) {
            for (int c = 0; c < SideScan.ACROSS; c++) {
                int v = image[a * SideScan.ACROSS + c] & 255;
                // The amber of a side-scan display: dark brown to gold to white.
                int r = Math.min(255, (int) (v * 1.1)), g = Math.min(255, (int) (v * 0.82)), b = Math.min(255, (int) (v * 0.42 + (v > 230 ? 60 : 0)));
                img.setPixelRGBA(c, a, 0xFF000000 | b << 16 | g << 8 | r);
            }
        }
        if (scan == null) {
            scan = new DynamicTexture(img);
            scanId = mc.getTextureManager().register(FtsDeepWaters.ID + "_sidescan", scan);
        } else {
            scan.setPixels(img);
            scan.upload();
        }
        scanAt = Util.getMillis();
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) return;
        Font f = mc.font;
        int y = 8;
        if (SonarItem.holds(p, SonarItem.Kind.FISH_FINDER)) y = fishFinder(g, f, 8, y) + 6;
        if (scanId != null && Util.getMillis() - scanAt < 20000) y = sideScanPanel(g, f, 8, y) + 6;
        if (SonarItem.holds(p, SonarItem.Kind.METAL_DETECTOR)) metalPanel(g, f, 8, y);
    }

    private static int fishFinder(GuiGraphics g, Font f, int x, int y) {
        int w = HISTORY, h = 96;
        g.fill(x - 2, y - 2, x + w + 30, y + h + 14, 0xC0081018);
        g.fill(x, y, x + w, y + h, 0xFF0A1F33);
        int i = 0;
        double top = Double.NaN;
        for (Column c : columns) {
            int cx = x + w - 1 - i++;
            if (c.floor < 0) continue;
            int fy = y + (int) Math.min(h, c.floor / range * h);
            g.fill(cx, fy, cx + 1, y + h, 0xFF7A4A22);
            g.fill(cx, fy, cx + 1, Math.min(y + h, fy + 2), 0xFFE0A040);
            for (int k = 0; k < c.echoes.length; k += 2) {
                int ey = y + (int) (c.echoes[k] / range * h);
                int sz = Math.max(1, (int) c.echoes[k + 1]);
                g.fill(cx, ey - sz / 2, cx + 1, ey + sz / 2 + 1, c.echoes[k + 1] > 2 ? 0xFFFF5040 : 0xFFF0E040);
            }
            if (Double.isNaN(top)) top = c.floor;
        }
        for (int t = 0; t <= 4; t++) {
            int ty = y + t * h / 4;
            g.fill(x + w, ty, x + w + 3, ty + 1, 0xFF7E97A6);
            g.drawString(f, String.format(Locale.ROOT, "%.0f", range * t / 4), x + w + 4, ty - 3, 0xFF7E97A6, false);
        }
        String depth = Double.isNaN(top) ? "—" : String.format(Locale.ROOT, "%.0f m", top);
        g.drawString(f, Component.translatable("hud.fts_deepwaters.fish_finder").getString() + "  " + depth, x, y + h + 3, 0xFFD8E6EE, false);
        return y + h + 14;
    }

    private static int sideScanPanel(GuiGraphics g, Font f, int x, int y) {
        int w = SideScan.ACROSS * 2, h = SideScan.ALONG * 2;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 14, 0xC0081018);
        g.blit(scanId, x, y, 0, 0, w, h, w, h);
        g.fill(x + w / 2, y, x + w / 2 + 1, y + h, 0x80FFFFFF);
        g.drawString(f, Component.translatable("hud.fts_deepwaters.side_scan").getString() + "  ±48 m", x, y + h + 3, 0xFFD8E6EE, false);
        return y + h + 14;
    }

    private static void metalPanel(GuiGraphics g, Font f, int x, int y) {
        int w = 120;
        g.fill(x - 2, y - 2, x + w + 2, y + 22, 0xC0081018);
        double s = metal < 0 ? 0 : Math.max(0, 1 - metal / 12);
        g.fill(x, y + 10, x + (int) (w * s), y + 16, s > 0.6 ? 0xFFF0605A : s > 0.3 ? 0xFFF0C24B : 0xFF6BD18A);
        g.renderOutline(x, y + 10, w, 6, 0xFF2E4A5C);
        g.drawString(f, Component.translatable("hud.fts_deepwaters.metal_detector").getString(), x, y, 0xFFD8E6EE, false);
    }
}
