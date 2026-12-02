package com.jeladastudios.ftsdeepwaters;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec.DoubleValue TISSUE_TIME;
    public static final ForgeConfigSpec.IntValue GF_LOW;
    public static final ForgeConfigSpec.IntValue GF_HIGH;
    public static final ForgeConfigSpec.DoubleValue SAC;
    public static final ForgeConfigSpec.BooleanValue NARCOSIS;
    public static final ForgeConfigSpec.BooleanValue OXYGEN_TOXICITY;
    public static final ForgeConfigSpec.BooleanValue DECOMPRESSION_SICKNESS;
    public static final ForgeConfigSpec.BooleanValue COLD;
    public static final ForgeConfigSpec.DoubleValue BODY_DEPTH_SCALE;
    public static final ForgeConfigSpec.BooleanValue DIVING;
    public static final ForgeConfigSpec.DoubleValue GEAR;
    public static final ForgeConfigSpec.DoubleValue STOPS;
    public static final ForgeConfigSpec.BooleanValue INFINITE_OCEAN;
    public static final ForgeConfigSpec.BooleanValue BOSSES;
    public static final ForgeConfigSpec.DoubleValue BOSS_CHANCE;
    public static final ForgeConfigSpec.IntValue BOSS_COOLDOWN;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("How a diver's body answers the pressure. The defaults are realistic: a minute in the game is a minute",
                "of nitrogen, a mistake on the way up can kill.").push("diving");
        DIVING = b.comment("The whole diving model. Off, the sea is vanilla for a diver: no pressure, gas, cold or decompression,",
                "and the hard suit is never crushed. Submarines still have their depth ratings.").define("divingMechanics", true);
        GEAR = b.comment("How much the sea asks of a diver's gear: how fast the cold takes the warmth of one without a wetsuit, and how",
                "hard the deep crushes a hard suit past its rating. 1 = as designed, 0.5 = half, 0 = never: no cold, no crushing.")
                .defineInRange("gearRequirement", 1.0, 0.0, 3.0);
        STOPS = b.comment("How long decompression stops last: 1 = as the dive model works them out, 2 = twice as long, 0.5 = half.",
                "0 turns them off altogether: no stops on the computer and no decompression sickness.")
                .defineInRange("decompressionStops", 1.0, 0.0, 3.0);
        BODY_DEPTH_SCALE = b.comment("How deep the diver's body feels itself, against the depth on the map. The map is ten metres to the block;",
                "at 1.0 the body feels all of it, and air turns toxic five and a half blocks down. The default 0.2 counts each block",
                "as two metres of water: air is good to about 28 blocks, narcosis begins at 15. Hulls, the hard suit and the bell",
                "always use the map's metres.").defineInRange("bodyDepthScale", 0.2, 0.05, 1.0);
        TISSUE_TIME = b.comment("How fast the tissues take up and give off gas, and oxygen exposure adds up, against real time.",
                "1 = real time. The default 3 makes a decompression stop a third as long.").defineInRange("tissueTimeScale", 3.0, 0.25, 20.0);
        GF_LOW = b.comment("Gradient factor low, percent: how close to Buhlmann's limit the first stop lets the tissues come.")
                .defineInRange("gradientFactorLow", 30, 10, 100);
        GF_HIGH = b.comment("Gradient factor high, percent: the same at the surface. Past 100 the bends begin.")
                .defineInRange("gradientFactorHigh", 85, 50, 100);
        SAC = b.comment("Gas a diver breathes at rest at the surface, litres a minute; it rises with the pressure and with effort.")
                .defineInRange("surfaceAirConsumption", 20.0, 5.0, 60.0);
        NARCOSIS = b.define("nitrogenNarcosis", true);
        OXYGEN_TOXICITY = b.define("oxygenToxicity", true);
        DECOMPRESSION_SICKNESS = b.define("decompressionSickness", true);
        COLD = b.comment("Water takes a diver's heat; deep water is near freezing.").define("cold", true);
        b.pop();
        b.comment("Other mods.").push("compat");
        INFINITE_OCEAN = b.comment("With Flowing Fluids: keep the deep world's oceans infinite, so a disturbance in the sea does not leave the surface",
                "levelling for ever. Applied in memory for the running server only.").define("flowingFluidsInfiniteOcean", true);
        b.pop();
        b.comment("The mythic creatures: kraken, megalodon, leviathan, charybdis, sea serpent, siren and the trench crawler.").push("bosses");
        BOSSES = b.comment("Whether they come on their own. /summon works either way.").define("naturalBosses", true);
        BOSS_CHANCE = b.comment("Multiplies every boss's chance to appear. 1 = an encounter every hour or two of sailing or diving where each lives.")
                .defineInRange("bossChance", 1.0, 0.0, 50.0);
        BOSS_COOLDOWN = b.comment("Minutes after one appears near a player before another can.").defineInRange("bossCooldownMinutes", 45, 0, 1440);
        b.pop();
        SERVER_SPEC = b.build();
    }

    /** Settings that apply before any world exists: read by the dedicated server and the world creation screen. */
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.BooleanValue DEEP_BY_DEFAULT;
    public static final ForgeConfigSpec.BooleanValue GUIDE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DEEP_BY_DEFAULT = b.comment("New worlds are FT's Geology: Deep Waters unless told otherwise: a dedicated server whose server.properties",
                "leaves level-type at its default, and the Create World screen's world type. Set level-type=fts_geology:geology_relief",
                "(or minecraft:normal) to make another kind.").define("deepWorldByDefault", true);
        GUIDE = b.comment("Give each player the Diver's Handbook the first time they join.").define("giveHandbook", true);
        COMMON_SPEC = b.build();
    }

    /** What each player sees, set on their own machine. */
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final ForgeConfigSpec.BooleanValue DARKNESS;
    public static final ForgeConfigSpec.DoubleValue DARKNESS_STRENGTH;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("How the deep sea looks.").push("underwater");
        DARKNESS = b.comment("The water darkening with depth: the colour of the water, and with a shader pack the dark laid over the deep.",
                "Off, the sea keeps vanilla's colour at every depth.").define("depthDarkness", true);
        DARKNESS_STRENGTH = b.comment("How dark the deep gets: 1 = as designed, 0.5 = half as dark, 0 = no darkening, up to 1.5 = darker.")
                .defineInRange("depthDarknessStrength", 1.0, 0.0, 1.5);
        b.pop();
        CLIENT_SPEC = b.build();
    }

    /** The share of the mod's darkening to show: 0 when it is off. */
    public static double darkness() {
        return DARKNESS.get() ? DARKNESS_STRENGTH.get() : 0.0;
    }

    /** Whether decompression stops and sickness are on, and the length stops are worked to. */
    public static double stops() {
        return DECOMPRESSION_SICKNESS.get() ? STOPS.get() : 0.0;
    }

    private Config() {
    }
}
