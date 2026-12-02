package com.jeladastudios.ftsdeepwaters.vehicle;

import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What each part does in a submarine's slots. Immersive Aircraft's parts fit where they make sense when that mod is
 * installed: its hull reinforcement as a pressure plate, its engines and propellers as drives.
 */
public final class Upgrades {
    public enum Slot { HULL, MOTOR, BATTERY, SONAR, LIGHTS, SCRUBBER, DRILL }

    /** Metres added to the depth rating. */
    private static final Map<String, Integer> HULL = Map.of(
            "fts_deepwaters:pressure_plate", 600,
            "fts_deepwaters:deep_pressure_plate", 2200,
            "fts_deepwaters:leviathan_scale", 3000,
            "immersive_aircraft:hull_reinforcement", 450);
    /** Thrust added, as a share of the hull's own. */
    private static final Map<String, Double> MOTOR = Map.of(
            "fts_deepwaters:electric_thruster", 0.35,
            "immersive_aircraft:engine", 0.3,
            "immersive_aircraft:eco_engine", 0.2,
            "immersive_aircraft:enhanced_propeller", 0.45,
            "immersive_aircraft:propeller", 0.2);
    /** Forge Energy added to the battery. */
    private static final Map<String, Integer> BATTERY = Map.of(
            "fts_deepwaters:battery_pack", 120_000,
            "immersive_aircraft:steel_boiler", 60_000);

    private Upgrades() {
    }

    private static String id(ItemStack s) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()));
    }

    public static boolean fits(Slot slot, ItemStack s) {
        if (s.isEmpty()) return true;
        String id = id(s);
        return switch (slot) {
            case HULL -> HULL.containsKey(id);
            case MOTOR -> MOTOR.containsKey(id);
            case BATTERY -> BATTERY.containsKey(id);
            case SONAR -> id.equals("fts_deepwaters:fish_finder") || id.equals("fts_deepwaters:side_scan_sonar");
            case LIGHTS -> id.equals("fts_deepwaters:floodlight");
            case SCRUBBER -> id.equals("fts_deepwaters:co2_scrubber");
            case DRILL -> drill(s) > 1.0;
        };
    }

    public static int hull(ItemStack s) {
        return HULL.getOrDefault(id(s), 0);
    }

    public static double motor(ItemStack s) {
        return MOTOR.getOrDefault(id(s), 0.0);
    }

    /** How much faster the arm cuts with this bit: 1 with none. */
    public static double drill(ItemStack s) {
        return switch (id(s)) {
            case "fts_deepwaters:iron_drill_bit" -> 2.5;
            case "fts_deepwaters:diamond_drill_bit" -> 5.0;
            default -> 1.0;
        };
    }

    public static int battery(ItemStack s) {
        return BATTERY.getOrDefault(id(s), 0);
    }
}
