package com.jeladastudios.ftsdeepwaters.sonar;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record SideScanPacket(byte[] image) {
    public void encode(FriendlyByteBuf b) {
        b.writeByteArray(image);
    }

    public static SideScanPacket decode(FriendlyByteBuf b) {
        return new SideScanPacket(b.readByteArray(SideScan.ACROSS * SideScan.ALONG));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.jeladastudios.ftsdeepwaters.client.SonarHud.sideScan(image));
    }
}
