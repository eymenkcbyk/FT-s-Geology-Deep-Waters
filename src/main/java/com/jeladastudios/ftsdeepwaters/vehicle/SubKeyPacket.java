package com.jeladastudios.ftsdeepwaters.vehicle;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A pilot's command that the server carries out: floodlights, the arm, a sonar ping. */
public record SubKeyPacket(int action) implements CustomPacketPayload {
    public static final Type<SubKeyPacket> TYPE = com.jeladastudios.ftsdeepwaters.net.Net.type("sub_key_packet");
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, SubKeyPacket> CODEC =
            com.jeladastudios.ftsdeepwaters.net.Net.codec(SubKeyPacket::encode, SubKeyPacket::decode);

    @Override
    public Type<SubKeyPacket> type() {
        return TYPE;
    }

    public static final int LIGHTS = 0, ARM = 1, PING = 2, WINCH_UP = 3, WINCH_DOWN = 4, TORPEDO = 5;

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(action);
    }

    public static SubKeyPacket decode(FriendlyByteBuf b) {
        return new SubKeyPacket(b.readVarInt());
    }

    public void handle(IPayloadContext context) {
        var player = (net.minecraft.server.level.ServerPlayer) context.player();
        if (player != null && player.getVehicle() instanceof DivingBell bell) {
            if (action == WINCH_UP) bell.winch(-1);
            if (action == WINCH_DOWN) bell.winch(1);
            return;
        }
        if (player == null || !(player.getVehicle() instanceof Submarine sub)) return;
        switch (action) {
            case LIGHTS -> sub.toggleLamps();
            case ARM -> sub.arm();
            case TORPEDO -> sub.fireTorpedo(player);
            case PING -> {
                if (sub.hasSonar(com.jeladastudios.ftsdeepwaters.registry.ModItems.SIDE_SCAN.get()) && sub.energy() > 2000) {
                    com.jeladastudios.ftsdeepwaters.sonar.SideScan.ping(player);
                }
            }
            default -> {
            }
        }
    }
}
