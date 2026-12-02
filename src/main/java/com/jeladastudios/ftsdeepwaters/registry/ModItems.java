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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, FtsDeepWaters.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FtsDeepWaters.ID);

    public static final RegistryObject<Item> MASK = ITEMS.register("mask_and_snorkel", () -> new MaskItem(new Item.Properties()));
    public static final RegistryObject<Item> FINS = ITEMS.register("fins", () -> new FinsItem(new Item.Properties()));
    public static final RegistryObject<Item> WETSUIT = ITEMS.register("wetsuit", () -> new WetsuitItem(0.6, "wetsuit", new Item.Properties()));
    public static final RegistryObject<Item> SCUBA = ITEMS.register("scuba_set", () -> new ScubaSetItem(12.0, "scuba_set", new Item.Properties()));
    public static final RegistryObject<Item> TWIN_SCUBA = ITEMS.register("twin_scuba_set", () -> new ScubaSetItem(24.0, "twin_scuba_set", new Item.Properties()));
    public static final RegistryObject<Item> DEPTH_GAUGE = ITEMS.register("depth_gauge", () -> new DiveComputerItem(false, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DIVE_COMPUTER = ITEMS.register("dive_computer", () -> new DiveComputerItem(true, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FISH_FINDER = ITEMS.register("fish_finder", () -> new com.jeladastudios.ftsdeepwaters.sonar.SonarItem(
            com.jeladastudios.ftsdeepwaters.sonar.SonarItem.Kind.FISH_FINDER, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SIDE_SCAN = ITEMS.register("side_scan_sonar", () -> new com.jeladastudios.ftsdeepwaters.sonar.SonarItem(
            com.jeladastudios.ftsdeepwaters.sonar.SonarItem.Kind.SIDE_SCAN, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> METAL_DETECTOR = ITEMS.register("metal_detector", () -> new com.jeladastudios.ftsdeepwaters.sonar.SonarItem(
            com.jeladastudios.ftsdeepwaters.sonar.SonarItem.Kind.METAL_DETECTOR, new Item.Properties().stacksTo(1)));
    public static final java.util.Map<com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType, RegistryObject<Item>> SUBMARINES = new java.util.EnumMap<>(
            com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.class);

    static {
        for (var kind : com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.values()) {
            SUBMARINES.put(kind, ITEMS.register(kind.id, () -> new com.jeladastudios.ftsdeepwaters.vehicle.SubmarineItem(kind, new Item.Properties().stacksTo(1))));
        }
    }

    public static final RegistryObject<Item> DIVING_BELL = ITEMS.register("diving_bell", () -> new com.jeladastudios.ftsdeepwaters.vehicle.DivingBellItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> HARD_SUIT = ITEMS.register("hard_suit", () -> new com.jeladastudios.ftsdeepwaters.item.HardSuitItem(new Item.Properties()));
    public static final RegistryObject<Item> PRESSURE_PLATE = part("pressure_plate", 16);
    public static final RegistryObject<Item> DEEP_PRESSURE_PLATE = part("deep_pressure_plate", 16);
    public static final RegistryObject<Item> ELECTRIC_THRUSTER = part("electric_thruster", 1);
    public static final RegistryObject<Item> BATTERY_PACK = part("battery_pack", 1);
    public static final RegistryObject<Item> FLOODLIGHT = part("floodlight", 1);
    public static final RegistryObject<Item> CO2_SCRUBBER = part("co2_scrubber", 1);
    /** Bits for a work submarine's arm: it cuts faster with one fitted, and each block it takes wears it. */
    public static final RegistryObject<Item> IRON_DRILL = drill("iron_drill_bit", 600);
    public static final RegistryObject<Item> DIAMOND_DRILL = drill("diamond_drill_bit", 2400);
    public static final RegistryObject<Item> HARPOON_GUN = ITEMS.register("harpoon_gun", () -> new com.jeladastudios.ftsdeepwaters.item.HarpoonGunItem(new Item.Properties().durability(350)));
    public static final RegistryObject<Item> HARPOON = part("harpoon", 16);
    public static final RegistryObject<Item> TORPEDO = part("torpedo", 8);
    public static final RegistryObject<Item> EARPLUGS = ITEMS.register("earplugs", () -> new com.jeladastudios.ftsdeepwaters.item.EarplugsItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> OXYGEN_CARTRIDGE = part("oxygen_cartridge", 16);
    public static final RegistryObject<Item> HELIUM_CARTRIDGE = part("helium_cartridge", 16);
    public static final RegistryObject<Item> OLD_COIN = part("old_coin", 64);
    public static final RegistryObject<Item> ANCIENT_COIN = part("ancient_coin", 64);
    public static final RegistryObject<Item> KRAKEN_BEAK = trophy("kraken_beak");
    public static final RegistryObject<Item> MEGALODON_TOOTH = trophy("megalodon_tooth");
    public static final RegistryObject<Item> LEVIATHAN_SCALE = trophy("leviathan_scale");
    public static final RegistryObject<Item> CHARYBDIS_PEARL = trophy("charybdis_pearl");
    public static final RegistryObject<Item> STORM_SCALE = trophy("storm_scale");
    public static final RegistryObject<Item> SIREN_SHELL = trophy("siren_shell");
    public static final RegistryObject<Item> CRAWLER_MANDIBLE = trophy("crawler_mandible");
    public static final RegistryObject<Item> FISH_FILLET = food("fish_fillet", 2, 0.2F);
    public static final RegistryObject<Item> COOKED_FISH_FILLET = food("cooked_fish_fillet", 5, 0.6F);
    public static final RegistryObject<Item> FISH_STEAK = food("fish_steak", 3, 0.3F);
    public static final RegistryObject<Item> COOKED_FISH_STEAK = food("cooked_fish_steak", 8, 0.8F);
    public static final RegistryObject<Item> CALAMARI = food("calamari", 2, 0.2F);
    public static final RegistryObject<Item> COOKED_CALAMARI = food("cooked_calamari", 6, 0.6F);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fts_deepwaters"))
            .icon(() -> new ItemStack(ModBlocks.NODULE_CLAY.get()))
            .displayItems((params, out) -> {
                for (RegistryObject<Item> i : ITEMS.getEntries()) {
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

    private static RegistryObject<Item> part(String name, int stack) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stack)) {
            @Override
            public void appendHoverText(ItemStack s, @javax.annotation.Nullable net.minecraft.world.level.Level level, java.util.List<Component> lines,
                                        net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    private static RegistryObject<Item> drill(String name, int durability) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().durability(durability)) {
            @Override
            public void appendHoverText(ItemStack s, @javax.annotation.Nullable net.minecraft.world.level.Level level, java.util.List<Component> lines,
                                        net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    /** A mythic creature's remains: rare, fireproof, and each good for something. */
    private static RegistryObject<Item> trophy(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()) {
            @Override
            public void appendHoverText(ItemStack s, @javax.annotation.Nullable net.minecraft.world.level.Level level, java.util.List<Component> lines,
                                        net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }

            @Override
            public boolean isFoil(ItemStack s) {
                return true;
            }
        });
    }

    private static RegistryObject<Item> food(String name, int nutrition, float saturation) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(nutrition).saturationMod(saturation).build())));
    }

    public static void register(IEventBus bus) {
        ModBlocks.items(ITEMS);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
