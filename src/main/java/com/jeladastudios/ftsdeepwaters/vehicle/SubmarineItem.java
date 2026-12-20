package com.jeladastudios.ftsdeepwaters.vehicle;

import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A submarine, as carried: set in water like a boat. */
public final class SubmarineItem extends Item {
    private final SubmarineType kind;

    public SubmarineItem(SubmarineType kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            Submarine sub = ModEntities.SUBMARINE_TYPES.get(kind).get().create(level);
            if (sub == null) return InteractionResultHolder.fail(stack);
            sub.moveTo(hit.getLocation().x, hit.getLocation().y - kind.height * 0.5, hit.getLocation().z, player.getYRot(), 0);
            if (!level.noCollision(sub, sub.getBoundingBox().deflate(0.1))) return InteractionResultHolder.fail(stack);
            sub.charge(sub.capacity() / 2);
            level.addFreshEntity(sub);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.fts_deepwaters.sub", kind.seats, kind.baseDepth, kind.maxDepth).withStyle(ChatFormatting.AQUA));
    }
}
