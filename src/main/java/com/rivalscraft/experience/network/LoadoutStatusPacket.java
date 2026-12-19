package com.rivalscraft.experience.network;

import com.rivalscraft.experience.client.ClientMatchState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class LoadoutStatusPacket {
    public final boolean loadout;

    public LoadoutStatusPacket(boolean loadout) {
        this.loadout = loadout;
    }

    public static void encode(LoadoutStatusPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.loadout);
    }

    public static LoadoutStatusPacket decode(FriendlyByteBuf buf) {
        return new LoadoutStatusPacket(buf.readBoolean());
    }

    public static void handle(LoadoutStatusPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMatchState.loadout = packet.loadout));
        ctx.get().setPacketHandled(true);
    }
}
