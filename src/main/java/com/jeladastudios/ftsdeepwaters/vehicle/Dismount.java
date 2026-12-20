package com.jeladastudios.ftsdeepwaters.vehicle;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.EntityMountEvent;

/**
 * Getting out of a submarine takes two presses of the sneak key, not one: a hand resting on it to dive, or a slip of
 * the finger, would otherwise put a diver into the deep sea without the hull. The first press shows a warning; letting
 * go and pressing again within two seconds leaves. Leaving for any other reason (the hull giving way, the sub taken
 * apart) is never held back.
 */
public final class Dismount {
    private static final int WINDOW = 40;
    /** Per player: when the current press began, when the sneak key was last seen held, and whether it was let go between. */
    private static final Map<UUID, long[]> PRESSES = new ConcurrentHashMap<>();

    private Dismount() {
    }

    public static void onMount(EntityMountEvent event) {
        if (!event.isDismounting() || !(event.getEntityMounting() instanceof ServerPlayer p) || !(event.getEntityBeingMounted() instanceof Submarine sub)) return;
        if (!sub.isAlive() || !p.isShiftKeyDown() || p.isCreative() && !sub.isInWater()) return;
        long now = p.level().getGameTime();
        long[] s = PRESSES.computeIfAbsent(p.getUUID(), k -> new long[]{Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, 0});
        boolean held = now - s[1] <= 1;
        s[1] = now;
        if (held) {
            // Still the same press: held down from the first time, or from a second press already allowed through.
            event.setCanceled(s[2] == 0);
            return;
        }
        if (now - s[0] <= WINDOW) {
            // A second press after letting go: out.
            s[2] = 1;
            PRESSES.remove(p.getUUID());
            return;
        }
        s[0] = now;
        s[2] = 0;
        event.setCanceled(true);
        p.displayClientMessage(Component.translatable("message.fts_deepwaters.dismount_confirm").withStyle(ChatFormatting.GOLD), true);
    }
}
