package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.dive.Gas;
import com.jeladastudios.ftsdeepwaters.item.DiveComputerItem;
import com.jeladastudios.ftsdeepwaters.item.FinsItem;
import com.jeladastudios.ftsdeepwaters.item.MaskItem;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.item.WetsuitItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(net.minecraft.core.registries.Registries.ITEM, FtsDeepWaters.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FtsDeepWaters.ID);

    public static final DeferredHolder<Item, Item> MASK = ITEMS.register("mask_and_snorkel", () -> new MaskItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> FINS = ITEMS.register("fins", () -> new FinsItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> WETSUIT = ITEMS.register("wetsuit", () -> new WetsuitItem(0.6, "wetsuit", new Item.Properties()));
    public static final DeferredHolder<Item, Item> SCUBA = ITEMS.register("scuba_set", () -> new ScubaSetItem(12.0, "scuba_set", new Item.Properties()));
    public static final DeferredHolder<Item, Item> TWIN_SCUBA = ITEMS.register("twin_scuba_set", () -> new ScubaSetItem(24.0, "twin_scuba_set", new Item.Properties()));
    public static final DeferredHolder<Item, Item> DEPTH_GAUGE = ITEMS.register("depth_gauge", () -> new DiveComputerItem(false, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> DIVE_COMPUTER = ITEMS.register("dive_computer", () -> new DiveComputerItem(true, new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> FISH_FINDER = ITEMS.register("fish_finder", () -> new com.jeladastudios.ftsdeepwaters.sonar.SonarItem(
            com.jeladastudios.ftsdeepwaters.sonar.SonarItem.Kind.FISH_FINDER, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> SIDE_SCAN = ITEMS.register("side_scan_sonar", () -> new com.jeladastudios.ftsdeepwaters.sonar.SonarItem(
            com.jeladastudios.ftsdeepwaters.sonar.SonarItem.Kind.SIDE_SCAN, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> METAL_DETECTOR = ITEMS.register("metal_detector", () -> new com.jeladastudios.ftsdeepwaters.sonar.SonarItem(
            com.jeladastudios.ftsdeepwaters.sonar.SonarItem.Kind.METAL_DETECTOR, new Item.Properties().stacksTo(1)));
    public static final java.util.Map<com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType, DeferredHolder<Item, Item>> SUBMARINES = new java.util.EnumMap<>(
            com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.class);

    static {
        for (var kind : com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.values()) {
            SUBMARINES.put(kind, ITEMS.register(kind.id, () -> new com.jeladastudios.ftsdeepwaters.vehicle.SubmarineItem(kind, new Item.Properties().stacksTo(1))));
        }
    }

    public static final DeferredHolder<Item, Item> DIVING_BELL = ITEMS.register("diving_bell", () -> new com.jeladastudios.ftsdeepwaters.vehicle.DivingBellItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> HARD_SUIT = ITEMS.register("hard_suit", () -> new com.jeladastudios.ftsdeepwaters.item.HardSuitItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> PRESSURE_PLATE = part("pressure_plate", 16);
    public static final DeferredHolder<Item, Item> DEEP_PRESSURE_PLATE = part("deep_pressure_plate", 16);
    public static final DeferredHolder<Item, Item> ELECTRIC_THRUSTER = part("electric_thruster", 1);
    public static final DeferredHolder<Item, Item> BATTERY_PACK = part("battery_pack", 1);
    public static final DeferredHolder<Item, Item> FLOODLIGHT = part("floodlight", 1);
    public static final DeferredHolder<Item, Item> CO2_SCRUBBER = part("co2_scrubber", 1);
    /** Bits for a work submarine's arm: it cuts faster with one fitted, and each block it takes wears it. */
    public static final DeferredHolder<Item, Item> IRON_DRILL = drill("iron_drill_bit", 600);
    public static final DeferredHolder<Item, Item> DIAMOND_DRILL = drill("diamond_drill_bit", 2400);
    public static final DeferredHolder<Item, Item> HARPOON_GUN = ITEMS.register("harpoon_gun", () -> new com.jeladastudios.ftsdeepwaters.item.HarpoonGunItem(new Item.Properties().durability(350)));
    public static final DeferredHolder<Item, Item> HARPOON = part("harpoon", 16);
    public static final DeferredHolder<Item, Item> TORPEDO = part("torpedo", 8);
    public static final DeferredHolder<Item, Item> EARPLUGS = ITEMS.register("earplugs", () -> new com.jeladastudios.ftsdeepwaters.item.EarplugsItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> OXYGEN_CARTRIDGE = part("oxygen_cartridge", 16);
    public static final DeferredHolder<Item, Item> HELIUM_CARTRIDGE = part("helium_cartridge", 16);
    public static final DeferredHolder<Item, Item> OLD_COIN = part("old_coin", 64);
    public static final DeferredHolder<Item, Item> ANCIENT_COIN = part("ancient_coin", 64);
    public static final DeferredHolder<Item, Item> KRAKEN_BEAK = trophy("kraken_beak");
    public static final DeferredHolder<Item, Item> MEGALODON_TOOTH = trophy("megalodon_tooth");
    public static final DeferredHolder<Item, Item> LEVIATHAN_SCALE = trophy("leviathan_scale");
    public static final DeferredHolder<Item, Item> CHARYBDIS_PEARL = trophy("charybdis_pearl");
    public static final DeferredHolder<Item, Item> STORM_SCALE = trophy("storm_scale");
    public static final DeferredHolder<Item, Item> SIREN_SHELL = trophy("siren_shell");
    public static final DeferredHolder<Item, Item> CRAWLER_MANDIBLE = trophy("crawler_mandible");
    public static final DeferredHolder<Item, Item> FISH_FILLET = food("fish_fillet", 2, 0.2F);
    public static final DeferredHolder<Item, Item> COOKED_FISH_FILLET = food("cooked_fish_fillet", 5, 0.6F);
    public static final DeferredHolder<Item, Item> FISH_STEAK = food("fish_steak", 3, 0.3F);
    public static final DeferredHolder<Item, Item> COOKED_FISH_STEAK = food("cooked_fish_steak", 8, 0.8F);
    public static final DeferredHolder<Item, Item> CALAMARI = food("calamari", 2, 0.2F);
    public static final DeferredHolder<Item, Item> COOKED_CALAMARI = food("cooked_calamari", 6, 0.6F);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fts_deepwaters"))
            .icon(() -> new ItemStack(ModBlocks.NODULE_CLAY.get()))
            .displayItems((params, out) -> {
                for (DeferredHolder<Item, ? extends Item> i : ITEMS.getEntries()) {
                    if (i.get() instanceof ScubaSetItem) {
                        out.accept(ScubaSetItem.filled(new ItemStack(i.get()), Gas.AIR));
                        out.accept(ScubaSetItem.filled(new ItemStack(i.get()), Gas.EAN32));
                        out.accept(ScubaSetItem.filled(new ItemStack(i.get()), Gas.TRIMIX_18_45));
                    } else {
                        out.accept(i.get());
                    }
                }
            })
            .build());

    private ModItems() {
    }

    private static DeferredHolder<Item, Item> part(String name, int stack) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stack)) {
            @Override
            public void appendHoverText(ItemStack s, net.minecraft.world.item.Item.TooltipContext context, java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    private static DeferredHolder<Item, Item> drill(String name, int durability) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().durability(durability)) {
            @Override
            public void appendHoverText(ItemStack s, net.minecraft.world.item.Item.TooltipContext context, java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    /** A mythic creature's remains: rare, fireproof, and each good for something. */
    private static DeferredHolder<Item, Item> trophy(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()) {
            @Override
            public void appendHoverText(ItemStack s, net.minecraft.world.item.Item.TooltipContext context, java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }

            @Override
            public boolean isFoil(ItemStack s) {
                return true;
            }
        });
    }

    private static DeferredHolder<Item, Item> food(String name, int nutrition, float saturation) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(nutrition).saturationModifier(saturation).build())));
    }

    public static void register(IEventBus bus) {
        ModBlocks.items(ITEMS);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
