package com.jeladastudios.ftsdeepwaters.net;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** What a diver's instruments show, once a second. */
public record DiveSyncPacket(boolean inWater, float depth, float maxDepth, int diveSeconds, float bar, String gas, float ppo2, float cns,
                             int noStop, float stopDepth, int stopMinutes, int ascentMinutes, float ascentRate, float narcoticDepth,
                             float bubbles, float warmth, float waterTemperature, float mapDepth) {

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

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.jeladastudios.ftsdeepwaters.client.ClientDive.receive(this));
    }
}
