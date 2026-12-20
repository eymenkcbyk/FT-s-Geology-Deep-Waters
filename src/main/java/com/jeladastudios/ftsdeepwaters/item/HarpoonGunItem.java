package com.jeladastudios.ftsdeepwaters.item;

import com.jeladastudios.ftsdeepwaters.boss.Harpoon;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A pneumatic speargun: one harpoon a shot, a second to recharge. Made to be fired under water. */
public class HarpoonGunItem extends Item {
    public HarpoonGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        ItemStack ammo = ammo(player);
        if (ammo.isEmpty() && !player.getAbilities().instabuild) return InteractionResultHolder.fail(gun);
        if (!level.isClientSide) {
            Harpoon h = new Harpoon(level, player);
            h.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, player.isInWater() ? 3.2F : 2.6F, 0.5F);
            h.setBaseDamage(player.isInWater() ? 5.0 : 3.5);
            if (player.getAbilities().instabuild) h.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(h);
            if (!player.getAbilities().instabuild) ammo.shrink(1);
            gun.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.6F);
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    private static ItemStack ammo(Player player) {
        if (player.getOffhandItem().is(ModItems.HARPOON.get())) return player.getOffhandItem();
        for (ItemStack s : player.getInventory().items) if (s.is(ModItems.HARPOON.get())) return s;
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack s, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
