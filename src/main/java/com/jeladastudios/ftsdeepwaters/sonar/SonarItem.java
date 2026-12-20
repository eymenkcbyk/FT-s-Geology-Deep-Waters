package com.jeladastudios.ftsdeepwaters.sonar;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The three instruments: a fish finder and a metal detector work while held; a side-scan sonar sends one ping. */
public final class SonarItem extends Item {
    public enum Kind { FISH_FINDER, SIDE_SCAN, METAL_DETECTOR }

    private final Kind kind;

    public SonarItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind != Kind.SIDE_SCAN) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            SideScan.ping(sp);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), com.jeladastudios.ftsdeepwaters.registry.ModSounds.SONAR_PING.get(),
                    SoundSource.PLAYERS, 1.2F, 1.0F);
        }
        player.getCooldowns().addCooldown(this, 60);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }

    /** The instrument of this kind the player holds, if any. */
    public static boolean holds(Player p, Kind kind) {
        return p.getMainHandItem().getItem() instanceof SonarItem s && s.kind == kind || p.getOffhandItem().getItem() instanceof SonarItem o && o.kind == kind;
    }
}
