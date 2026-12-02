package com.jeladastudios.ftsdeepwaters.dive;

import com.jeladastudios.ftsdeepwaters.Config;
import com.jeladastudios.ftsdeepwaters.item.DiveComputerItem;
import com.jeladastudios.ftsdeepwaters.item.DiveGear;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.net.DiveSyncPacket;
import com.jeladastudios.ftsdeepwaters.net.Net;
import com.jeladastudios.ftsdeepwaters.registry.ModDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * A diver's body, once a second: the gas taken up and given off at the pressure around it, what the gas breathed does
 * at that pressure, what the water takes of the diver's warmth; and, every tick, the gas a cylinder gives.
 */
public final class Diving {
    private Diving() {
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.isSpectator()) return;
        ItemStack scuba = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean sheltered = sheltered(player);
        boolean underwater = player.isEyeInFluid(FluidTags.WATER) && !sheltered;
        if (sheltered && !(com.jeladastudios.ftsdeepwaters.item.HardSuitItem.worn(player))) player.setAirSupply(player.getMaxAirSupply());
        boolean bell = player.getVehicle() instanceof com.jeladastudios.ftsdeepwaters.vehicle.DivingBell;
        boolean onGas = underwater && (bell || scuba.getItem() instanceof ScubaSetItem && ScubaSetItem.bar(scuba) > 0.5)
                && !(player.getPersistentData().getCompound("fts_deepwaters:dive").getInt("convulsion") > 0);
        if (onGas) player.setAirSupply(player.getMaxAirSupply());
        else if (underwater && player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof com.jeladastudios.ftsdeepwaters.item.MaskItem
                && snorkelClear(player)) player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 4));
        if (player.isCreative()) return;
        // With the diving model off a cylinder, a sub and the bell still give air; nothing else happens to the body.
        if (!Config.DIVING.get()) {
            if (onGas && !bell && player.tickCount % 5 == 0) breatheFromCylinder(player, scuba, 5);
            return;
        }
        if (player.tickCount % 20 != 0) {
            if (onGas && !bell && player.tickCount % 5 == 0) breatheFromCylinder(player, scuba, 5);
            return;
        }
        if (onGas && !bell) breatheFromCylinder(player, scuba, 5);
        second(player, bell ? ItemStack.EMPTY : scuba, underwater, onGas);
    }

    /**
     * The depth the body feels, from the depth on the map. Geology's world is ten metres to the block, which would put
     * the limit of air at five and a half blocks down; by default the body counts each block as two metres of water, so
     * the whole continental shelf is open to a diver on air. Machines (hulls, the hard suit, the bell's cable) keep the
     * map's metres. 1.0 in the config is the real thing.
     */
    public static double body(double mapDepth) {
        return mapDepth * Config.BODY_DEPTH_SCALE.get();
    }

    /**
     * Inside a sealed submarine, or a hard suit: the body stays at the surface's pressure whatever the depth outside, and
     * breathes the cabin's air.
     */
    public static boolean sheltered(net.minecraft.world.entity.player.Player player) {
        if (player.getVehicle() instanceof com.jeladastudios.ftsdeepwaters.vehicle.Submarine sub) return sub.sealed();
        return com.jeladastudios.ftsdeepwaters.item.HardSuitItem.worn(player);
    }

    /** A snorkel reaches about a block over the eyes: face down at the surface, the diver breathes. */
    private static boolean snorkelClear(ServerPlayer player) {
        BlockPos top = BlockPos.containing(player.getX(), player.getEyeY() + 0.75, player.getZ());
        return !player.level().getFluidState(top).is(FluidTags.WATER) && player.level().getBlockState(top).isAir();
    }

    private static void second(ServerPlayer player, ItemStack scuba, boolean underwater, boolean onGas) {
        DiveState s = DiveState.of(player);
        double scale = Config.TISSUE_TIME.get();
        double minutes = scale / 60.0;
        int surfaceY = underwater ? Pressure.surfaceAbove(player.level(), BlockPos.containing(player.getEyePosition()), 700) : Integer.MIN_VALUE;
        if (sheltered(player)) surfaceY = Integer.MIN_VALUE;
        double air = Pressure.air(player.level(), surfaceY == Integer.MIN_VALUE ? player.getY() : surfaceY);
        double mapDepth = surfaceY == Integer.MIN_VALUE ? 0.0 : Pressure.depth(player.level(), player.getEyeY(), surfaceY);
        double depth = body(mapDepth);
        double ambient = Pressure.at(depth, air);
        Gas gas = onGas && scuba.getItem() instanceof ScubaSetItem ? ScubaSetItem.gas(scuba) : Gas.AIR;

        // A computer's ascent rate is an average over the last ten seconds or so, not one kick of the fins.
        double moved = s.lastDepth - depth;
        // More than 60 m in a second is not swimming: a teleport, or a fall into the sea. The tissues still answer it.
        if (Math.abs(moved) > 60.0) moved = 0.0;
        s.ascentRate += (moved * 60.0 - s.ascentRate) * 0.1;
        s.lastDepth = depth;
        if (depth > 1.0) {
            if (s.surfaceSeconds > 0) s.diveSeconds = 0;
            s.surfaceSeconds = 0;
            s.diveSeconds++;
            s.maxDepth = Math.max(s.maxDepth, depth);
        } else {
            if (s.surfaceSeconds == 0) s.maxDepth = 0;
            s.surfaceSeconds++;
        }

        // A diver holding his breath takes up almost no gas at depth: only gas breathed at pressure loads the tissues.
        if (onGas || !underwater) s.tissues.breathe(gas, ambient, minutes);
        else s.tissues.breathe(Gas.AIR, air, minutes * 0.05);

        double ppo2 = onGas ? (ambient - Pressure.WATER_VAPOUR) * gas.oxygen() : 0.21 * air;
        s.cns = Math.min(999.0, Math.max(0.0, s.cns + Oxygen.cnsPerMinute(ppo2) * minutes - (ppo2 < 0.5 ? s.cns * (1.0 - Math.pow(0.5, minutes / 90.0)) : 0.0)));
        if (s.convulsion > 0) s.convulsion = Math.max(0, s.convulsion - 20);

        if (Config.stops() > 0.0) bends(player, s, ambient, minutes);
        if (onGas && Config.NARCOSIS.get()) narcosis(player, gas, ambient);
        if (onGas && Config.OXYGEN_TOXICITY.get()) oxygen(player, s, ppo2);
        if (onGas && ppo2 < 0.16) hypoxia(player, ppo2);
        if (Config.COLD.get() && Config.GEAR.get() > 0.0 && !sheltered(player)) cold(player, s, underwater, mapDepth);

        s.save(player);
        if (underwater || s.surfaceSeconds < 600 || DiveComputerItem.carried(player) != null || s.bubbles > 0.01) {
            sync(player, s, scuba, onGas, gas, depth, mapDepth, ambient, air, ppo2, surfaceY != Integer.MIN_VALUE);
        }
    }

    private static void breatheFromCylinder(ServerPlayer player, ItemStack scuba, int ticks) {
        int surfaceY = Pressure.surfaceAbove(player.level(), BlockPos.containing(player.getEyePosition()), 700);
        double air = Pressure.air(player.level(), surfaceY == Integer.MIN_VALUE ? player.getY() : surfaceY);
        double depth = surfaceY == Integer.MIN_VALUE ? 0 : body(Pressure.depth(player.level(), player.getEyeY(), surfaceY));
        double effort = player.isSwimming() ? (player.isSprinting() ? 1.8 : 1.3) : 0.9;
        double litres = Config.SAC.get() / 1200.0 * ticks * Pressure.at(depth, air) * effort;
        ScubaSetItem.use(scuba, litres);
    }

    /** Gas come out of solution: what the tissues hold past their limit at the pressure around them, and how fast it clears. */
    private static void bends(ServerPlayer player, DiveState s, double ambient, double minutes) {
        double over = s.tissues.supersaturation(ambient);
        if (over > 1.0) s.bubbles += (over - 1.0) * 6.0 * minutes;
        if (s.ascentRate > 18.0) s.bubbles += (s.ascentRate - 18.0) / 18.0 * 0.4 * minutes;
        if (over < 0.8) s.bubbles = Math.max(0.0, s.bubbles - (0.08 + 0.4 * Math.max(0.0, 0.8 - over)) * minutes * Math.max(1.0, s.bubbles));
        if (s.bubbles >= 1.0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, s.bubbles >= 3.0 ? 2 : 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, false, false, true));
            if (player.tickCount % 200 == 0) player.hurt(ModDamage.source(player, ModDamage.DECOMPRESSION), 1.0F);
        }
        if (s.bubbles >= 3.0) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
            if (player.getRandom().nextInt(12) == 0) player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
            if (player.tickCount % 60 == 0) player.hurt(ModDamage.source(player, ModDamage.DECOMPRESSION), 2.0F);
        }
        if (s.bubbles >= 6.0 && player.tickCount % 40 == 0) player.hurt(ModDamage.source(player, ModDamage.DECOMPRESSION), 1.0F);
    }

    /** The narcotic depth, from the nitrogen breathed: past 30 m the mind slows, past 70 m it slips. */
    public static double narcoticDepth(Gas gas, double ambient) {
        return Math.max(0.0, (ambient * gas.nitrogen() / 0.79 - Pressure.SURFACE) * 10.0);
    }

    private static void narcosis(ServerPlayer player, Gas gas, double ambient) {
        double end = narcoticDepth(gas, ambient);
        if (end > 50.0) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, end > 70 ? 1 : 0, false, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, end > 70 ? 1 : 0, false, false, false));
        }
        if (end > 70.0) player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false, false));
        if (end > 100.0 && player.getRandom().nextInt(6) == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false, false));
        }
    }

    private static void oxygen(ServerPlayer player, DiveState s, double ppo2) {
        double chance = 0.0;
        if (ppo2 > 1.6) chance += (ppo2 - 1.6) * 0.05;
        // A full oxygen clock matters while the oxygen is still high; breathing air in the shallows it only runs down.
        if (s.cns >= 100.0 && ppo2 > 1.0) chance += 0.02 * (s.cns - 99.0);
        // Warn first: every five seconds while the oxygen is past the working limit or the clock is near full.
        if (s.convulsion == 0 && player.tickCount % 100 < 20 && (ppo2 > 1.4 || s.cns >= 80.0 && ppo2 > 1.0)) {
            String key = ppo2 > 3.0 ? "message.fts_deepwaters.oxygen_deadly" : "message.fts_deepwaters.oxygen_warning";
            player.displayClientMessage(Component.translatable(key, String.format(java.util.Locale.ROOT, "%.1f", ppo2), Math.round(s.cns))
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
        }
        if (s.convulsion == 0 && player.getRandom().nextDouble() < chance) {
            s.convulsion = 200;
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 220, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 6, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false, true));
            player.hurt(ModDamage.source(player, ModDamage.OXYGEN), 4.0F);
            player.displayClientMessage(Component.translatable("message.fts_deepwaters.convulsion", String.format(java.util.Locale.ROOT, "%.1f", ppo2))
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
        }
    }

    private static void hypoxia(ServerPlayer player, double ppo2) {
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
        player.setAirSupply(Math.max(-19, player.getAirSupply() - 60));
        if (ppo2 < 0.1) player.hurt(ModDamage.source(player, ModDamage.HYPOXIA), 2.0F);
    }

    /** The water's temperature, °C: the surface's warmth down to the thermocline, then the cold of the deep. */
    public static double waterTemperature(ServerPlayer player, double depth) {
        float t = player.level().getBiome(player.blockPosition()).value().getBaseTemperature();
        double surface = Math.max(1.0, Math.min(29.0, 4.0 + 20.0 * t));
        if (depth <= 40.0) return surface;
        if (depth <= 400.0) return surface + (4.0 - surface) * Math.sqrt((depth - 40.0) / 360.0);
        return Math.max(1.5, 4.0 - (depth - 400.0) / 1200.0);
    }

    private static void cold(ServerPlayer player, DiveState s, boolean underwater, double depth) {
        if (!underwater && !player.isInWater()) {
            s.warmth = Math.min(100.0, s.warmth + 1.0);
            return;
        }
        double water = waterTemperature(player, depth);
        double keep = DiveGear.insulation(player);
        double loss = Math.max(0.0, (33.0 - water) / 33.0) * 0.35 * (1.0 - keep) * Config.GEAR.get() - 0.05;
        s.warmth = Math.max(0.0, Math.min(100.0, s.warmth - loss));
        if (s.warmth < 60) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, s.warmth < 35 ? 1 : 0, false, false, true));
        if (s.warmth < 35) player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 0, false, false, true));
        if (s.warmth < 15 && player.tickCount % 60 == 0) player.hurt(player.damageSources().freeze(), 1.0F);
    }

    private static void sync(ServerPlayer player, DiveState s, ItemStack scuba, boolean onGas, Gas gas, double depth, double mapDepth, double ambient,
                             double air, double ppo2, boolean inWater) {
        int gfLow = Config.GF_LOW.get(), gfHigh = Config.GF_HIGH.get();
        Gas planGas = scuba.getItem() instanceof ScubaSetItem ? ScubaSetItem.gas(scuba) : Gas.AIR;
        // With decompression off the computer never calls for a stop.
        int ndl = Config.stops() > 0.0 ? s.tissues.noStopTime(planGas, ambient, air, gfHigh / 100.0) : 99;
        Tissues.Plan plan = ndl > 0 ? Tissues.Plan.NONE : s.tissues.plan(planGas, depth, air, gfLow / 100.0, gfHigh / 100.0);
        if (plan.stopDepth() > 0 && onGas && Math.abs(depth - plan.stopDepth()) < 1.5) com.jeladastudios.ftsdeepwaters.progress.Progress.stopCalled(player);
        double scale = Config.TISSUE_TIME.get();
        boolean hasScuba = scuba.getItem() instanceof ScubaSetItem;
        Net.toPlayer(player, new DiveSyncPacket(inWater, (float) depth, (float) s.maxDepth, s.diveSeconds,
                hasScuba ? (float) ScubaSetItem.bar(scuba) : -1F, onGas ? gas.label() : (hasScuba ? planGas.label() : ""),
                (float) ppo2, (float) s.cns, ndl == 99 ? 99 : (int) Math.round(ndl / scale), (float) plan.stopDepth(),
                (int) Math.ceil(plan.stopMinutes() / scale), (int) Math.ceil(plan.totalMinutes() / scale), (float) s.ascentRate,
                (float) narcoticDepth(onGas ? gas : Gas.AIR, onGas ? ambient : air), (float) s.bubbles, (float) s.warmth,
                (float) waterTemperature(player, mapDepth), (float) mapDepth));
    }

    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        event.getEntity().getPersistentData().remove("fts_deepwaters:dive");
    }
}
