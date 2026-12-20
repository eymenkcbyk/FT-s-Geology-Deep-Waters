package com.jeladastudios.ftsdeepwaters.sonar;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SideScanPacket(byte[] image) implements CustomPacketPayload {
    public static final Type<SideScanPacket> TYPE = com.jeladastudios.ftsdeepwaters.net.Net.type("side_scan_packet");
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, SideScanPacket> CODEC =
            com.jeladastudios.ftsdeepwaters.net.Net.codec(SideScanPacket::encode, SideScanPacket::decode);

    @Override
    public Type<SideScanPacket> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf b) {
        b.writeByteArray(image);
    }

    public static SideScanPacket decode(FriendlyByteBuf b) {
        return new SideScanPacket(b.readByteArray(SideScan.ACROSS * SideScan.ALONG));
    }

    public void handle(IPayloadContext context) {
        com.jeladastudios.ftsdeepwaters.client.SonarHud.sideScan(image);
    }
}
