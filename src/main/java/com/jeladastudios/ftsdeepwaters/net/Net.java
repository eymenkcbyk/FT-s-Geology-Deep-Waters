package com.jeladastudios.ftsdeepwaters.net;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(FtsDeepWaters.ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private Net() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DiveSyncPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DiveSyncPacket::encode).decoder(DiveSyncPacket::decode).consumerMainThread(DiveSyncPacket::handle).add();
        CHANNEL.messageBuilder(com.jeladastudios.ftsdeepwaters.sonar.SideScanPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(com.jeladastudios.ftsdeepwaters.sonar.SideScanPacket::encode).decoder(com.jeladastudios.ftsdeepwaters.sonar.SideScanPacket::decode)
                .consumerMainThread(com.jeladastudios.ftsdeepwaters.sonar.SideScanPacket::handle).add();
        CHANNEL.messageBuilder(com.jeladastudios.ftsdeepwaters.vehicle.SubKeyPacket.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.jeladastudios.ftsdeepwaters.vehicle.SubKeyPacket::encode).decoder(com.jeladastudios.ftsdeepwaters.vehicle.SubKeyPacket::decode)
                .consumerMainThread(com.jeladastudios.ftsdeepwaters.vehicle.SubKeyPacket::handle).add();
    }

    public static void toServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void toPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
