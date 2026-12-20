package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.dive.Gas;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Cylinder, regulator and buoyancy jacket, worn on the back. The cylinder holds {@link #litres} of water volume
 * filled to {@link #WORKING} bar: at 200 bar, a 12 litre cylinder holds 2400 litres of gas at the surface.
 */
public final class ScubaSetItem extends GearItem implements Cylinder {
    public static final double WORKING = 200.0;
    private final double litres;

    public ScubaSetItem(double litres, String texture, Properties properties) {
        super(DiveGear.STEEL_CYLINDER, Type.CHESTPLATE, texture, properties);
        this.litres = litres;
    }

    @Override
    public double litres() {
        return litres;
    }

    public static double bar(ItemStack stack) {
        CompoundTag t = ItemData.get(stack);
        return t == null ? 0.0 : t.getDouble("bar");
    }

    public static Gas gas(ItemStack stack) {
        CompoundTag t = ItemData.get(stack);
        return t == null || !t.contains("gas") ? Gas.AIR : Gas.load(t.getCompound("gas"));
    }

    public static void fill(ItemStack stack, Gas gas, double bar) {
        ItemData.edit(stack, t -> {
            t.put("gas", gas.save());
            t.putDouble("bar", Math.max(0.0, Math.min(WORKING, bar)));
        });
    }

    /** Takes {@code surfaceLitres} of gas, as measured at the surface, out of the cylinder. */
    public static void use(ItemStack stack, double surfaceLitres) {
        if (!(stack.getItem() instanceof Cylinder set)) return;
        ItemData.edit(stack, t -> t.putDouble("bar", Math.max(0.0, t.getDouble("bar") - surfaceLitres / set.litres())));
    }

    public static ItemStack filled(ItemStack stack, Gas gas) {
        fill(stack, gas, WORKING);
        return stack;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * bar(stack) / WORKING);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        double f = bar(stack) / WORKING;
        return f > 0.25 ? 0x4FB3E8 : f > 0.1 ? 0xE8C14F : 0xE8574F;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Gas gas = gas(stack);
        double bar = bar(stack);
        lines.add(Component.translatable("tooltip.fts_deepwaters.cylinder", String.format(Locale.ROOT, "%.0f", litres), gas.name(),
                String.format(Locale.ROOT, "%.0f", bar)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.fts_deepwaters.mod", String.format(Locale.ROOT, "%.0f", gas.maxDepth(1.4)),
                String.format(Locale.ROOT, "%.0f", gas.maxDepth(1.6))).withStyle(ChatFormatting.DARK_AQUA));
        if (gas.minDepth() > 0.5) {
            lines.add(Component.translatable("tooltip.fts_deepwaters.hypoxic", String.format(Locale.ROOT, "%.0f", gas.minDepth())).withStyle(ChatFormatting.RED));
        }
    }
}
