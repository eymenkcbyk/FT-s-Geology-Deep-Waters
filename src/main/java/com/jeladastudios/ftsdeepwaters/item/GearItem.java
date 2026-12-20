package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** A piece of dive gear worn on the body, drawn with the dive gear model. */
public abstract class GearItem extends ArmorItem {
    private final String texture;

    protected GearItem(DiveGear material, Type type, String texture, Properties properties) {
        super(material.holder(), type, properties.durability(material.durability));
        this.texture = texture;
    }

    @Override
    public net.minecraft.resources.ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, net.minecraft.world.item.ArmorMaterial.Layer layer, boolean inner) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "textures/models/gear/" + texture + ".png");
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.jeladastudios.ftsdeepwaters.client.GearRender.extensions());
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
