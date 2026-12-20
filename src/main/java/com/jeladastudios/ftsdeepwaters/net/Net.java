package com.jeladastudios.ftsdeepwaters.net;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.sonar.SideScanPacket;
import com.jeladastudios.ftsdeepwaters.vehicle.SubKeyPacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
    private static final String VERSION = "1";

    private Net() {
    }

    public static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, name));
    }

    /** A codec from a packet's own write method and reading constructor. */
    public static <T> StreamCodec<RegistryFriendlyByteBuf, T> codec(java.util.function.BiConsumer<T, net.minecraft.network.FriendlyByteBuf> write,
                                                                    java.util.function.Function<net.minecraft.network.FriendlyByteBuf, T> read) {
        return StreamCodec.of((b, p) -> write.accept(p, b), read::apply);
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar(VERSION);
        r.playToClient(DiveSyncPacket.TYPE, DiveSyncPacket.CODEC, DiveSyncPacket::handle);
        r.playToClient(SideScanPacket.TYPE, SideScanPacket.CODEC, SideScanPacket::handle);
        r.playToServer(SubKeyPacket.TYPE, SubKeyPacket.CODEC, SubKeyPacket::handle);
    }

    public static void toServer(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }

    public static void toPlayer(ServerPlayer player, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }
}
