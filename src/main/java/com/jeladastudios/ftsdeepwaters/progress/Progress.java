package com.jeladastudios.ftsdeepwaters.progress;

import com.jeladastudios.ftsdeepwaters.Config;
import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Teaching the player the way down: the handbook on first joining, the warning in a world whose sea is not deep, and
 * the depth advancements, awarded from the depth the mod measures itself (a location predicate cannot tell the sea
 * from an underground lake).
 */
public final class Progress {
    private static final String GIVEN = "fts_deepwaters.guide", WARNED = "fts_deepwaters.shallow_warned";
    private static final int PAGES = 9;

    private Progress() {
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag kept = persisted(p);
        if (Config.GUIDE.get() && !kept.getBoolean(GIVEN)) {
            kept.putBoolean(GIVEN, true);
            if (!p.getInventory().add(handbook())) p.drop(handbook(), false);
        }
        if (!DeepWorld.active() && !kept.getBoolean(WARNED)) {
            kept.putBoolean(WARNED, true);
            p.sendSystemMessage(Component.translatable("message.fts_deepwaters.shallow_world").withStyle(ChatFormatting.GOLD));
        }
    }

    /** Kept through death, like the vanilla advancements. */
    private static CompoundTag persisted(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)) root.put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
    }

    /** A written book whose pages are translated on the reader's own client. */
    public static ItemStack handbook() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        java.util.List<net.minecraft.server.network.Filterable<Component>> pages = new java.util.ArrayList<>();
        for (int i = 1; i <= PAGES; i++) pages.add(net.minecraft.server.network.Filterable.passThrough(Component.translatable("guide.fts_deepwaters.p" + i)));
        book.set(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
                net.minecraft.server.network.Filterable.passThrough("Dalgıç El Kitabı"), "FT's Deep Waters", 0, pages, true));
        book.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.translatable("guide.fts_deepwaters.title").withStyle(s -> s.withItalic(false)));
        return book;
    }

    /** Depth advancements: body depth for the diver's own milestones, the map's metres for the zones of the sea. */
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0 || p.isSpectator()) return;
        if (!p.isInWater() && !(p.getVehicle() != null && p.getVehicle().isInWater())) return;
        if (!Pressure.deep(p.level())) return;
        double map = Pressure.depthAt(p.level(), p.getEyePosition());
        if (map < 0) return;
        double body = com.jeladastudios.ftsdeepwaters.dive.Diving.body(map);
        boolean breathing = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
        if (breathing && body >= 20) award(p, "diving/first_dive");
        if (breathing && body >= 30) award(p, "diving/narcosis");
        if (breathing && body >= 50) award(p, "diving/shelf_edge");
        if (map >= 200) award(p, "diving/twilight");
        if (map >= 1000) award(p, "diving/midnight");
        if (map >= 4000) award(p, "diving/abyss");
        if (map >= 6000) award(p, "diving/hadal");
    }

    /** The bubbles of a decompression stop: called when the computer asks for one. */
    public static void stopCalled(ServerPlayer p) {
        award(p, "diving/deco_stop");
    }

    public static void award(ServerPlayer p, String path) {
        net.minecraft.advancements.AdvancementHolder a = p.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, path));
        if (a == null) return;
        var progress = p.getAdvancements().getOrStartProgress(a);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) p.getAdvancements().award(a, criterion);
    }
}
