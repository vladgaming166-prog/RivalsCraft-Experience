package com.rivalscraft.experience.network;

import com.rivalscraft.experience.inventory.LoadoutManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SelectSlotPacket {
    public final int slot;

    public SelectSlotPacket(int slot) {
        this.slot = slot;
    }

    public static void encode(SelectSlotPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.slot);
    }

    public static SelectSlotPacket decode(FriendlyByteBuf buf) {
        return new SelectSlotPacket(buf.readVarInt());
    }

    public static void handle(SelectSlotPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                LoadoutManager.selectSlot(player, packet.slot);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
