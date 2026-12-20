package com.jeladastudios.ftsdeepwaters.item;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Fins: a long blade on each foot. Twice the push in the water, and a clumsy walk on land. */
public final class FinsItem extends GearItem {

    public FinsItem(Properties properties) {
        super(DiveGear.NEOPRENE, Type.BOOTS, "fins", properties);
    }

    @Override
    public net.minecraft.world.item.component.ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        var feet = net.minecraft.world.entity.EquipmentSlotGroup.FEET;
        return super.getDefaultAttributeModifiers(stack)
                .withModifierAdded(NeoForgeMod.SWIM_SPEED, new AttributeModifier(id("fins_swim"), 0.8, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), feet)
                .withModifierAdded(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(id("fins_walk"), -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), feet);
    }

    private static net.minecraft.resources.ResourceLocation id(String name) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.jeladastudios.ftsdeepwaters.FtsDeepWaters.ID, name);
    }
}
