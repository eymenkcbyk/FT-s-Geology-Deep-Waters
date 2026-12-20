package com.jeladastudios.ftsdeepwaters.vehicle;

import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A diving bell: used on the water beside a Small Ships vessel you are aboard, or from a quay edge. */
public final class DivingBellItem extends Item {
    public DivingBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            DivingBell bell = ModEntities.DIVING_BELL.get().create(level);
            if (bell == null) return InteractionResultHolder.fail(stack);
            BlockPos water = hit.getBlockPos();
            bell.moveTo(hit.getLocation().x, water.getY() - 1.5, hit.getLocation().z, player.getYRot(), 0);
            Entity ship = ship(player);
            bell.hang(ship, ship != null ? ship.blockPosition() : water);
            level.addFreshEntity(bell);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.displayClientMessage(Component.translatable(ship != null ? "message.fts_deepwaters.bell_ship" : "message.fts_deepwaters.bell_quay"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The Small Ships vessel the player is aboard, found without depending on that mod's classes. */
    @Nullable
    static Entity ship(Player player) {
        Entity v = player.getVehicle();
        while (v != null) {
            if (v.getClass().getName().startsWith("com.talhanation.smallships")) return v;
            v = v.getVehicle();
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
