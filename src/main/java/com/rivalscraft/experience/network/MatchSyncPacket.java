package com.rivalscraft.experience.network;

import com.rivalscraft.experience.client.ClientMatchState;
import com.rivalscraft.experience.match.MatchPhase;
import com.rivalscraft.experience.match.MatchState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class MatchSyncPacket {
    public final boolean active;
    public final UUID playerA;
    public final UUID playerB;
    public final String nameA;
    public final String nameB;
    public final int scoreA;
    public final int scoreB;
    public final int scoreLimit;
    public final MatchPhase phase;
    public final int phaseTicks;
    public final int round;
    public final UUID lastScorer;
    public final UUID winner;

    public MatchSyncPacket(boolean active, UUID playerA, UUID playerB, String nameA, String nameB,
                           int scoreA, int scoreB, int scoreLimit, MatchPhase phase, int phaseTicks,
                           int round, UUID lastScorer, UUID winner) {
        this.active = active;
        this.playerA = playerA;
        this.playerB = playerB;
        this.nameA = nameA;
        this.nameB = nameB;
        this.scoreA = scoreA;
        this.scoreB = scoreB;
        this.scoreLimit = scoreLimit;
        this.phase = phase;
        this.phaseTicks = phaseTicks;
        this.round = round;
        this.lastScorer = lastScorer;
        this.winner = winner;
    }

    public static MatchSyncPacket from(MatchState s) {
        return new MatchSyncPacket(s.active, s.playerA, s.playerB, s.nameA, s.nameB, s.scoreA, s.scoreB,
                s.scoreLimit, s.phase, s.phaseTicks, s.round, s.lastScorer, s.winner);
    }

    public static void encode(MatchSyncPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.active);
        buf.writeUUID(p.playerA);
        buf.writeUUID(p.playerB);
        buf.writeUtf(p.nameA, 32);
        buf.writeUtf(p.nameB, 32);
        buf.writeVarInt(p.scoreA);
        buf.writeVarInt(p.scoreB);
        buf.writeVarInt(p.scoreLimit);
        buf.writeEnum(p.phase);
        buf.writeVarInt(p.phaseTicks);
        buf.writeVarInt(p.round);
        buf.writeUUID(p.lastScorer);
        buf.writeUUID(p.winner);
    }

    public static MatchSyncPacket decode(FriendlyByteBuf buf) {
        return new MatchSyncPacket(
                buf.readBoolean(),
                buf.readUUID(),
                buf.readUUID(),
                buf.readUtf(32),
                buf.readUtf(32),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readEnum(MatchPhase.class),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUUID(),
                buf.readUUID()
        );
    }

    public static void handle(MatchSyncPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMatchState.apply(packet)));
        ctx.get().setPacketHandled(true);
    }
}
