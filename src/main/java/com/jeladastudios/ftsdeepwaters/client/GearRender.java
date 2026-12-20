package com.jeladastudios.ftsdeepwaters.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public final class GearRender {
    private static GearModel inner, outer, hard;

    private GearRender() {
    }

    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                String piece = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                if (piece.equals("mask_and_snorkel")) piece = "mask";
                GearModel model = piece.equals("hard_suit") ? hard() : slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET ? inner() : outer();
                net.neoforged.neoforge.client.ClientHooks.copyModelProperties(original, model);
                model.show(piece);
                // A full suit: the sleeves too, which leggings would leave off.
                if (piece.equals("wetsuit")) model.leftArm.visible = model.rightArm.visible = true;
                return model;
            }
        };
    }

    private static GearModel inner() {
        if (inner == null) inner = new GearModel(Minecraft.getInstance().getEntityModels().bakeLayer(GearModel.INNER));
        return inner;
    }

    private static GearModel hard() {
        if (hard == null) hard = new GearModel(Minecraft.getInstance().getEntityModels().bakeLayer(GearModel.HARD_SUIT));
        return hard;
    }

    private static GearModel outer() {
        if (outer == null) outer = new GearModel(Minecraft.getInstance().getEntityModels().bakeLayer(GearModel.OUTER));
        return outer;
    }

    /** After a resource reload the model layers are baked again. */
    static void forget() {
        inner = outer = hard = null;
    }
}
