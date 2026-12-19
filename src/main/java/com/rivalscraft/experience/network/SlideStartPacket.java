package com.rivalscraft.experience.network;

import com.rivalscraft.experience.movement.SlideHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SlideStartPacket {
    public final float dirX;
    public final float dirZ;

    public SlideStartPacket(float dirX, float dirZ) {
        this.dirX = dirX;
        this.dirZ = dirZ;
    }

    public static void encode(SlideStartPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.dirX);
        buf.writeFloat(p.dirZ);
    }

    public static SlideStartPacket decode(FriendlyByteBuf buf) {
        return new SlideStartPacket(buf.readFloat(), buf.readFloat());
    }

    public static void handle(SlideStartPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                SlideHandler.tryStart(player, packet.dirX, packet.dirZ);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
