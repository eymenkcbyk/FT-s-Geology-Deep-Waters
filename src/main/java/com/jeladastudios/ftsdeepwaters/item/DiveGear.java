package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the dive gear is made of, and how much of a diver's warmth it keeps. */
public enum DiveGear {
    NEOPRENE("neoprene", 140, 1, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER)),
    GLASS_AND_RUBBER("mask", 120, 1, SoundEvents.ARMOR_EQUIP_TURTLE, () -> Ingredient.of(Items.GLASS_PANE)),
    STEEL_CYLINDER("cylinder", 400, 2, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(Items.IRON_INGOT));

    /** Its own class so the register exists before the constants that fill it. */
    public static final class Materials {
        public static final DeferredRegister<ArmorMaterial> REGISTER = DeferredRegister.create(Registries.ARMOR_MATERIAL, FtsDeepWaters.ID);

        static {
            values();
        }
    }

    public final int durability;
    private final DeferredHolder<ArmorMaterial, ArmorMaterial> material;

    DiveGear(String name, int durability, int defense, Holder<SoundEvent> sound, Supplier<Ingredient> repair) {
        this.durability = durability;
        this.material = Materials.REGISTER.register(name, () -> {
            EnumMap<ArmorItem.Type, Integer> defenses = new EnumMap<>(ArmorItem.Type.class);
            for (ArmorItem.Type t : ArmorItem.Type.values()) defenses.put(t, defense);
            // The worn look comes from the gear model's own texture (GearItem#getArmorTexture), not from these layers.
            return new ArmorMaterial(defenses, 8, sound, repair, List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, name))), 0, 0);
        });
    }

    public Holder<ArmorMaterial> holder() {
        return material;
    }

    /** The share of the water's pull on a diver's warmth the worn gear holds back. */
    public static double insulation(Player player) {
        double keep = 0.0;
        if (player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof WetsuitItem w) keep += w.insulation();
        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MaskItem) keep += 0.05;
        if (player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof FinsItem) keep += 0.03;
        return Math.min(0.92, keep);
    }
}
