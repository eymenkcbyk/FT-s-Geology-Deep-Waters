package com.jeladastudios.ftsdeepwaters.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;

/** Fins: a long blade on each foot. Twice the push in the water, and a clumsy walk on land. */
public final class FinsItem extends GearItem {
    private static final UUID SWIM = UUID.fromString("6f6b2a59-5b0f-4d70-9d4e-1f3c2b7d0a11");
    private static final UUID WALK = UUID.fromString("0c1e2f88-7d1a-4f1c-b3f5-7a2c9e4d5b22");

    public FinsItem(Properties properties) {
        super(DiveGear.NEOPRENE, Type.BOOTS, "fins", properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.FEET) return super.getAttributeModifiers(slot, stack);
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .putAll(super.getAttributeModifiers(slot, stack))
                .put(ForgeMod.SWIM_SPEED.get(), new AttributeModifier(SWIM, "Fins", 0.8, AttributeModifier.Operation.MULTIPLY_BASE))
                .put(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(WALK, "Fins on land", -0.25, AttributeModifier.Operation.MULTIPLY_TOTAL))
                .build();
    }
}
