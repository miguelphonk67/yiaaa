package com.example.nieblafog;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class FogSyncPacket {
    private final FogState state;

    public FogSyncPacket(FogState state) {
        this.state = state;
    }

    public static void encode(FogSyncPacket msg, FriendlyByteBuf buf) {
        msg.state.encode(buf);
    }

    public static FogSyncPacket decode(FriendlyByteBuf buf) {
        return new FogSyncPacket(FogState.decode(buf));
    }

    public static void handle(FogSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        // ClientFogState es solo datos, es seguro tocarla desde aca
        ClientFogState.set(msg.state);
        ctx.get().setPacketHandled(true);
    }
}
