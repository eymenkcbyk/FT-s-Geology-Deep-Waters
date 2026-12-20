package com.jeladastudios.ftsdeepwaters.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** What a diver's instruments show, once a second. */
public record DiveSyncPacket(boolean inWater, float depth, float maxDepth, int diveSeconds, float bar, String gas, float ppo2, float cns,
                             int noStop, float stopDepth, int stopMinutes, int ascentMinutes, float ascentRate, float narcoticDepth,
                             float bubbles, float warmth, float waterTemperature, float mapDepth) implements CustomPacketPayload {
    public static final Type<DiveSyncPacket> TYPE = com.jeladastudios.ftsdeepwaters.net.Net.type("dive_sync_packet");
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, DiveSyncPacket> CODEC =
            com.jeladastudios.ftsdeepwaters.net.Net.codec(DiveSyncPacket::encode, DiveSyncPacket::decode);

    @Override
    public Type<DiveSyncPacket> type() {
        return TYPE;
    }


    public void encode(FriendlyByteBuf b) {
        b.writeBoolean(inWater);
        b.writeFloat(depth);
        b.writeFloat(maxDepth);
        b.writeVarInt(diveSeconds);
        b.writeFloat(bar);
        b.writeUtf(gas, 32);
        b.writeFloat(ppo2);
        b.writeFloat(cns);
        b.writeVarInt(noStop);
        b.writeFloat(stopDepth);
        b.writeVarInt(stopMinutes);
        b.writeVarInt(ascentMinutes);
        b.writeFloat(ascentRate);
        b.writeFloat(narcoticDepth);
        b.writeFloat(bubbles);
        b.writeFloat(warmth);
        b.writeFloat(waterTemperature);
        b.writeFloat(mapDepth);
    }

    public static DiveSyncPacket decode(FriendlyByteBuf b) {
        return new DiveSyncPacket(b.readBoolean(), b.readFloat(), b.readFloat(), b.readVarInt(), b.readFloat(), b.readUtf(32), b.readFloat(),
                b.readFloat(), b.readVarInt(), b.readFloat(), b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readFloat());
    }

    public void handle(IPayloadContext context) {
        com.jeladastudios.ftsdeepwaters.client.ClientDive.receive(this);
    }
}
