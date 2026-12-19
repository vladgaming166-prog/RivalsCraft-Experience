package com.rivalscraft.experience.network;

import com.rivalscraft.experience.client.ClientSlideState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class SlideSyncPacket {
    public final UUID player;
    public final boolean sliding;
    public final float progress;
    public final float dirX;
    public final float dirZ;

    public SlideSyncPacket(UUID player, boolean sliding, float progress, float dirX, float dirZ) {
        this.player = player;
        this.sliding = sliding;
        this.progress = progress;
        this.dirX = dirX;
        this.dirZ = dirZ;
    }

    public static void encode(SlideSyncPacket p, FriendlyByteBuf buf) {
        buf.writeUUID(p.player);
        buf.writeBoolean(p.sliding);
        buf.writeFloat(p.progress);
        buf.writeFloat(p.dirX);
        buf.writeFloat(p.dirZ);
    }

    public static SlideSyncPacket decode(FriendlyByteBuf buf) {
        return new SlideSyncPacket(buf.readUUID(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(SlideSyncPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSlideState.apply(packet)));
        ctx.get().setPacketHandled(true);
    }
}
