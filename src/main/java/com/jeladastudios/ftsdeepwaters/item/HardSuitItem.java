package com.jeladastudios.ftsdeepwaters.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.registry.ModDamage;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

/**
 * An atmospheric diving suit: a jointed shell that holds the surface's pressure inside, so the diver neither takes up
 * gas nor feels the depth, down to the 700 m its joints are good for. It weighs as much as a small car: slow on land,
 * heavy in the water, it sinks unless its thrusters lift it. A rebreather in its back keeps the air for hours.
 */
public final class HardSuitItem extends GearItem implements Cylinder {
    /** The depth a suit is built for, metres on the map: 300 as first made, 700 with deep pressure plates fitted. */
    public static final double RATING = 300.0, DEEP_RATING = 700.0;

    public static double rating(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean("Deep") ? DEEP_RATING : RATING;
    }
    private static final UUID SLOW = UUID.fromString("2a0f6c0e-1d43-4b33-8c11-6f2b9a3e5d71");
    private static final UUID SWIM = UUID.fromString("9c1d4e7a-55b2-4e8b-a3f0-0b8f2d6c7e42");
    private static final UUID ARMOR = UUID.fromString("e7b3a1c2-9d4f-4a6e-8b5c-1f2e3d4c5b6a");

    public HardSuitItem(Properties properties) {
        super(DiveGear.STEEL_CYLINDER, Type.CHESTPLATE, "hard_suit", properties);
    }

    /** The rebreather holds enough oxygen for a long working dive: as a cylinder, a large one, used slowly. */
    @Override
    public double litres() {
        return 120.0;
    }

    public static boolean worn(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HardSuitItem;
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (!player.isInWater()) return;
        // Heavy: it settles to the floor unless the thrusters are used. The player moves on their own client.
        if (level.isClientSide) {
            boolean thrust = com.jeladastudios.ftsdeepwaters.vehicle.SubInput.ascend;
            if (thrust) player.setDeltaMovement(player.getDeltaMovement().add(0, 0.02, 0));
            else if (!player.onGround()) player.setDeltaMovement(player.getDeltaMovement().add(0, -0.012, 0));
        }
        if (level.isClientSide || player.tickCount % 20 != 0) return;
        if (ScubaSetItem.bar(stack) > 0.5) {
            ScubaSetItem.use(stack, 1.6);
            player.setAirSupply(player.getMaxAirSupply());
        } else {
            player.setAirSupply(Math.max(-19, player.getAirSupply() - 40));
        }
        double depth = Pressure.depthAt(level, player.getEyePosition());
        double rating = rating(stack);
        double gear = com.jeladastudios.ftsdeepwaters.Config.DIVING.get() ? com.jeladastudios.ftsdeepwaters.Config.GEAR.get() : 0.0;
        if (depth > rating && gear > 0.0) {
            player.hurt(ModDamage.source(player, ModDamage.IMPLOSION), (float) (gear * Math.min(20, 2 + (depth - rating) / 25.0)));
            if (player.tickCount % 60 == 0) player.displayClientMessage(Component.translatable("message.fts_deepwaters.hard_suit_crush"), true);
        }
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.CHEST) return super.getAttributeModifiers(slot, stack);
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ARMOR, new AttributeModifier(ARMOR, "Hard suit", 10, AttributeModifier.Operation.ADDITION))
                .put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SLOW, "Hard suit", -0.5, AttributeModifier.Operation.MULTIPLY_TOTAL))
                .put(ForgeMod.SWIM_SPEED.get(), new AttributeModifier(SWIM, "Hard suit", -0.55, AttributeModifier.Operation.MULTIPLY_TOTAL))
                .build();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.fts_deepwaters.hard_suit", String.format(Locale.ROOT, "%.0f", ScubaSetItem.bar(stack)), (int) rating(stack))
                .withStyle(ChatFormatting.AQUA));
    }
}
