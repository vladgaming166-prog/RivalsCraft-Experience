package com.rivalscraft.experience.network;

import com.rivalscraft.experience.client.ClientRecoil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RecoilPacket {
    public final float pitch;

    public RecoilPacket(float pitch) {
        this.pitch = pitch;
    }

    public static void encode(RecoilPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.pitch);
    }

    public static RecoilPacket decode(FriendlyByteBuf buf) {
        return new RecoilPacket(buf.readFloat());
    }

    public static void handle(RecoilPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRecoil.add(packet.pitch)));
        ctx.get().setPacketHandled(true);
    }
}
