package com.example.nieblafog;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FogNetwork {
    private static final String PROTOCOL = "1";

    // acceptMissingOr: un cliente SIN el mod puede entrar igual (solo que no ve la niebla)
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(NieblaFog.MODID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL))
            .simpleChannel();

    private FogNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(FogSyncPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FogSyncPacket::encode)
                .decoder(FogSyncPacket::decode)
                .consumerMainThread(FogSyncPacket::handle)
                .add();
    }

    public static void send(ServerPlayer player, FogState state) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FogSyncPacket(state.copy()));
        }
    }
}
