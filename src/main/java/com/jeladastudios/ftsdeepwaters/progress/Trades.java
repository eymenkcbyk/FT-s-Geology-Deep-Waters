package com.jeladastudios.ftsdeepwaters.progress;

import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/** What the coins from the wrecks are worth: fishermen and cartographers buy them, the wandering trader too. */
public final class Trades {
    private Trades() {
    }

    public static void villagers(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FISHERMAN) {
            event.getTrades().get(2).add(new BasicItemListing(new ItemStack(ModItems.OLD_COIN.get(), 6), new ItemStack(Items.EMERALD, 2), 12, 10, 0.05F));
            event.getTrades().get(3).add(new BasicItemListing(new ItemStack(Items.EMERALD, 4), new ItemStack(ModItems.OXYGEN_CARTRIDGE.get(), 2), 8, 10, 0.05F));
        }
        if (event.getType() == VillagerProfession.CARTOGRAPHER) {
            event.getTrades().get(2).add(new BasicItemListing(new ItemStack(ModItems.ANCIENT_COIN.get(), 2), new ItemStack(Items.EMERALD, 5), 8, 15, 0.05F));
            event.getTrades().get(3).add(new BasicItemListing(new ItemStack(ModItems.OLD_COIN.get(), 12), new ItemStack(Items.EMERALD, 5), 8, 15, 0.05F));
        }
    }

    public static void wanderer(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(new ItemStack(ModItems.ANCIENT_COIN.get(), 1), new ItemStack(Items.EMERALD, 3), 6, 5, 0.05F));
        event.getRareTrades().add(new BasicItemListing(new ItemStack(Items.EMERALD, 10), new ItemStack(ModItems.HELIUM_CARTRIDGE.get(), 2), 4, 10, 0.05F));
    }
}
