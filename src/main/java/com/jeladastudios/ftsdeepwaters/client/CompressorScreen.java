package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.block.CompressorMenu;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The compressor, laid out like a furnace: cylinder over fuel with the flame between, an arrow filling as the cylinder
 * does, and on the right the cylinder's pressure gauge and the engine's charge.
 */
public final class CompressorScreen extends AbstractContainerScreen<CompressorMenu> {
    private static final ResourceLocation BG = new ResourceLocation(FtsDeepWaters.ID, "textures/gui/compressor.png");
    /** Where the moving parts sit on the background, and their filled sprites at the texture's right. */
    private static final int FLAME_X = 57, FLAME_Y = 37, ARROW_X = 79, ARROW_Y = 34, GAUGE_X = 112, GAUGE_Y = 16, GAUGE_W = 12, GAUGE_H = 54,
            CHARGE_X = 152, CHARGE_Y = 16, CHARGE_W = 8;

    private net.minecraft.client.gui.components.Button blend;

    public CompressorScreen(CompressorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void init() {
        super.init();
        blend = addRenderableWidget(net.minecraft.client.gui.components.Button.builder(menu.blend().name(), b -> press(0))
                .bounds(leftPos + 7, topPos + 38, 44, 14).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.fts_deepwaters.compressor.blend"))).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("gui.fts_deepwaters.compressor.vent"), b -> press(1))
                .bounds(leftPos + 7, topPos + 55, 44, 14).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.fts_deepwaters.compressor.vent.tip"))).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (blend != null) blend.setMessage(menu.blend().name());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.blit(BG, x, y, 0, 0, imageWidth, imageHeight);
        float flame = menu.flame();
        if (flame > 0) {
            int h = Math.max(1, Math.round(13 * flame));
            g.blit(BG, x + FLAME_X, y + FLAME_Y + 13 - h, 176, 13 - h, 14, h + 1);
        }
        float fill = (float) (menu.bar() / ScubaSetItem.WORKING);
        if (menu.slots.get(0).hasItem()) g.blit(BG, x + ARROW_X, y + ARROW_Y, 176, 14, Math.round(24 * fill), 17);
        int gh = Math.round(GAUGE_H * fill);
        if (menu.slots.get(0).hasItem()) {
            int colour = fill >= 0.995F ? 0xFF6BD18A : 0xFF63C7F2;
            g.fill(x + GAUGE_X, y + GAUGE_Y + GAUGE_H - gh, x + GAUGE_X + GAUGE_W, y + GAUGE_Y + GAUGE_H, colour);
        }
        int ch = Math.round(GAUGE_H * Math.min(1F, menu.energy() / 20000F));
        g.fill(x + CHARGE_X, y + CHARGE_Y + GAUGE_H - ch, x + CHARGE_X + CHARGE_W, y + CHARGE_Y + GAUGE_H, 0xFFF2C230);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // A warning takes the title's place: the one line a player reads first.
        Component warn = null;
        var c = menu.slots.get(0).getItem();
        if (c.getItem() instanceof com.jeladastudios.ftsdeepwaters.item.Cylinder && menu.bar() > 1.0F && !ScubaSetItem.gas(c).same(menu.blend())) {
            warn = Component.translatable("gui.fts_deepwaters.compressor.other_gas");
        } else if (!menu.blend().isAir() && menu.slots.get(2).getItem().isEmpty() && menu.data.get(6) <= 0) {
            warn = Component.translatable("gui.fts_deepwaters.compressor.cartridge");
        } else if (!menu.intake()) {
            warn = Component.translatable("gui.fts_deepwaters.compressor.intake");
        }
        if (warn != null) g.drawString(font, warn, 8, 6, 0xFFB03020, false);
        else g.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        String bar = menu.slots.get(0).hasItem() ? String.format(Locale.ROOT, "%.0f bar", menu.bar()) : "-";
        g.drawString(font, bar, GAUGE_X + GAUGE_W / 2 - font.width(bar) / 2 + 12, GAUGE_Y + GAUGE_H + 3, 0xFF404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx >= GAUGE_X && rx < GAUGE_X + GAUGE_W && ry >= GAUGE_Y && ry < GAUGE_Y + GAUGE_H) {
            g.renderComponentTooltip(font, List.of(Component.translatable("gui.fts_deepwaters.compressor.pressure", String.format(Locale.ROOT, "%.1f", menu.bar()),
                    (int) ScubaSetItem.WORKING)), mouseX, mouseY);
        } else if (rx >= CHARGE_X && rx < CHARGE_X + CHARGE_W && ry >= CHARGE_Y && ry < CHARGE_Y + GAUGE_H) {
            g.renderComponentTooltip(font, List.of(Component.translatable("gui.fts_deepwaters.compressor.energy", menu.energy(), 20000)), mouseX, mouseY);
        } else {
            renderTooltip(g, mouseX, mouseY);
        }
    }
}
