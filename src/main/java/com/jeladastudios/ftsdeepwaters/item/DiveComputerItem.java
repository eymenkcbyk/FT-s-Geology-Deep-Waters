package com.jeladastudios.ftsdeepwaters.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Carried anywhere in the inventory: a depth gauge reads depth and time; a dive computer also keeps the tissue model
 * and gives the no-stop time, the stops, the oxygen and the ascent rate.
 */
public final class DiveComputerItem extends Item {
    private final boolean computer;

    public DiveComputerItem(boolean computer, Properties properties) {
        super(properties);
        this.computer = computer;
    }

    public boolean computer() {
        return computer;
    }

    /** The best instrument the player carries, or null. */
    @Nullable
    public static DiveComputerItem carried(Player player) {
        DiveComputerItem best = null;
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof DiveComputerItem d && (best == null || d.computer)) best = d;
        }
        if (player.getOffhandItem().getItem() instanceof DiveComputerItem d && (best == null || d.computer)) best = d;
        return best;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
