package com.rivalscraft.experience.network;

import com.rivalscraft.experience.inventory.LoadoutManager;
import com.rivalscraft.experience.inventory.PrimaryChoice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PrimaryChoicePacket {
    public final boolean sniper;

    public PrimaryChoicePacket(boolean sniper) {
        this.sniper = sniper;
    }

    public static void encode(PrimaryChoicePacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.sniper);
    }

    public static PrimaryChoicePacket decode(FriendlyByteBuf buf) {
        return new PrimaryChoicePacket(buf.readBoolean());
    }

    public static void handle(PrimaryChoicePacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                LoadoutManager.setPrimary(player, packet.sniper ? PrimaryChoice.SNIPER : PrimaryChoice.ASSAULT);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
