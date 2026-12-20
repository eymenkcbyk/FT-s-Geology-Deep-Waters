package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.registry.ModDamage;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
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
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * An atmospheric diving suit: a jointed shell that holds the surface's pressure inside, so the diver neither takes up
 * gas nor feels the depth, down to the 700 m its joints are good for. It weighs as much as a small car: slow on land,
 * heavy in the water, it sinks unless its thrusters lift it. A rebreather in its back keeps the air for hours.
 */
public final class HardSuitItem extends GearItem implements Cylinder {
    /** The depth a suit is built for, metres on the map: 300 as first made, 700 with deep pressure plates fitted. */
    public static final double RATING = 300.0, DEEP_RATING = 700.0;

    public static double rating(ItemStack stack) {
        CompoundTag t = ItemData.get(stack);
        return t != null && t.getBoolean("Deep") ? DEEP_RATING : RATING;
    }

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
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player) || player.getItemBySlot(EquipmentSlot.CHEST) != stack || !player.isInWater()) return;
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
    public net.minecraft.world.item.component.ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        var chest = net.minecraft.world.entity.EquipmentSlotGroup.CHEST;
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id("hard_suit_armor"), 10, AttributeModifier.Operation.ADD_VALUE), chest)
                .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id("hard_suit_slow"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), chest)
                .add(NeoForgeMod.SWIM_SPEED, new AttributeModifier(id("hard_suit_swim"), -0.55, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), chest)
                .build();
    }

    private static net.minecraft.resources.ResourceLocation id(String name) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.jeladastudios.ftsdeepwaters.FtsDeepWaters.ID, name);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.fts_deepwaters.hard_suit", String.format(Locale.ROOT, "%.0f", ScubaSetItem.bar(stack)), (int) rating(stack))
                .withStyle(ChatFormatting.AQUA));
    }
}
