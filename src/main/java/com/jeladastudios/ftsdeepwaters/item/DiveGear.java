package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** What the dive gear is made of, and how much of a diver's warmth it keeps. */
public enum DiveGear implements ArmorMaterial {
    NEOPRENE("neoprene", 140, 1, SoundEvents.ARMOR_EQUIP_LEATHER, Ingredient.of(Items.LEATHER)),
    GLASS_AND_RUBBER("mask", 120, 1, SoundEvents.ARMOR_EQUIP_TURTLE, Ingredient.of(Items.GLASS_PANE)),
    STEEL_CYLINDER("cylinder", 400, 2, SoundEvents.ARMOR_EQUIP_IRON, Ingredient.of(Items.IRON_INGOT));

    private final String name;
    private final int durability;
    private final int defense;
    private final SoundEvent sound;
    private final Ingredient repair;

    DiveGear(String name, int durability, int defense, SoundEvent sound, Ingredient repair) {
        this.name = name;
        this.durability = durability;
        this.defense = defense;
        this.sound = sound;
        this.repair = repair;
    }

    /** The share of the water's pull on a diver's warmth the worn gear holds back. */
    public static double insulation(Player player) {
        double keep = 0.0;
        if (player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof WetsuitItem w) keep += w.insulation();
        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MaskItem) keep += 0.05;
        if (player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof FinsItem) keep += 0.03;
        return Math.min(0.92, keep);
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return durability;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense;
    }

    @Override
    public int getEnchantmentValue() {
        return 8;
    }

    @Override
    public SoundEvent getEquipSound() {
        return sound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repair;
    }

    @Override
    public String getName() {
        return FtsDeepWaters.ID + ":" + name;
    }

    @Override
    public float getToughness() {
        return 0;
    }

    @Override
    public float getKnockbackResistance() {
        return 0;
    }
}
