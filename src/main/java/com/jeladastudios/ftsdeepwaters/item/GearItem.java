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
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** A piece of dive gear worn on the body, drawn with the dive gear model. */
public abstract class GearItem extends ArmorItem {
    private final String texture;

    protected GearItem(DiveGear material, Type type, String texture, Properties properties) {
        super(material, type, properties);
        this.texture = texture;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return FtsDeepWaters.ID + ":textures/models/gear/" + texture + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.jeladastudios.ftsdeepwaters.client.GearRender.extensions());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
