package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.registry.ModEffects;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Beeswax, pressed into the ears: ten minutes of deafness to a siren's song. */
public class EarplugsItem extends Item {
    public EarplugsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        player.addEffect(new MobEffectInstance(ModEffects.PLUGGED_EARS, 12000, 0, false, false, true));
        player.playSound(SoundEvents.HONEYCOMB_WAX_ON, 1.0F, 1.2F);
        if (!player.getAbilities().instabuild) s.shrink(1);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
