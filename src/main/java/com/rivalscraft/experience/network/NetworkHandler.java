package com.rivalscraft.experience.network;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.match.MatchState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class NetworkHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RivalsCraft.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int id;

    private NetworkHandler() {
    }

    public static void register() {
        CHANNEL.registerMessage(id++, MatchSyncPacket.class, MatchSyncPacket::encode, MatchSyncPacket::decode, MatchSyncPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, SelectSlotPacket.class, SelectSlotPacket::encode, SelectSlotPacket::decode, SelectSlotPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SlideStartPacket.class, SlideStartPacket::encode, SlideStartPacket::decode, SlideStartPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SlideSyncPacket.class, SlideSyncPacket::encode, SlideSyncPacket::decode, SlideSyncPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, RecoilPacket.class, RecoilPacket::encode, RecoilPacket::decode, RecoilPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, PrimaryChoicePacket.class, PrimaryChoicePacket::encode, PrimaryChoicePacket::decode, PrimaryChoicePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ReloadPacket.class, ReloadPacket::encode, ReloadPacket::decode, ReloadPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, LoadoutStatusPacket.class, LoadoutStatusPacket::encode, LoadoutStatusPacket::decode, LoadoutStatusPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void syncMatch(MinecraftServer server, MatchState state) {
        MatchSyncPacket packet = MatchSyncPacket.from(state);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    public static void recoil(ServerPlayer player, float pitch) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RecoilPacket(pitch));
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToTracking(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }
}
