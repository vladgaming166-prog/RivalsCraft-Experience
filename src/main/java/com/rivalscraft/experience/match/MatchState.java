package com.rivalscraft.experience.match;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MatchState {
    public UUID playerA = new UUID(0L, 0L);
    public UUID playerB = new UUID(0L, 0L);
    public String nameA = "Player 1";
    public String nameB = "Player 2";
    public int scoreA;
    public int scoreB;
    public int scoreLimit = 5;
    public MatchPhase phase = MatchPhase.IDLE;
    public int phaseTicks;
    public int round;
    public UUID lastScorer = new UUID(0L, 0L);
    public UUID winner = new UUID(0L, 0L);
    public boolean active;
    public double spawnAX, spawnAY, spawnAZ, spawnAW;
    public double spawnBX, spawnBY, spawnBZ, spawnBW;
    public String dimension = "minecraft:overworld";

    public boolean isParticipant(UUID id) {
        return active && (id.equals(playerA) || id.equals(playerB));
    }

    public int scoreOf(UUID id) {
        if (id.equals(playerA)) {
            return scoreA;
        }
        if (id.equals(playerB)) {
            return scoreB;
        }
        return 0;
    }

    public UUID opponent(UUID id) {
        if (id.equals(playerA)) {
            return playerB;
        }
        if (id.equals(playerB)) {
            return playerA;
        }
        return new UUID(0L, 0L);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("A", playerA);
        tag.putUUID("B", playerB);
        tag.putString("NameA", nameA);
        tag.putString("NameB", nameB);
        tag.putInt("ScoreA", scoreA);
        tag.putInt("ScoreB", scoreB);
        tag.putInt("Limit", scoreLimit);
        tag.putString("Phase", phase.name());
        tag.putInt("PhaseTicks", phaseTicks);
        tag.putInt("Round", round);
        tag.putUUID("LastScorer", lastScorer);
        tag.putUUID("Winner", winner);
        tag.putBoolean("Active", active);
        tag.putDouble("SAX", spawnAX);
        tag.putDouble("SAY", spawnAY);
        tag.putDouble("SAZ", spawnAZ);
        tag.putFloat("SAW", (float) spawnAW);
        tag.putDouble("SBX", spawnBX);
        tag.putDouble("SBY", spawnBY);
        tag.putDouble("SBZ", spawnBZ);
        tag.putFloat("SBW", (float) spawnBW);
        tag.putString("Dim", dimension);
        return tag;
    }

    public static MatchState load(CompoundTag tag) {
        MatchState s = new MatchState();
        if (tag.hasUUID("A")) {
            s.playerA = tag.getUUID("A");
        }
        if (tag.hasUUID("B")) {
            s.playerB = tag.getUUID("B");
        }
        s.nameA = tag.getString("NameA");
        s.nameB = tag.getString("NameB");
        s.scoreA = tag.getInt("ScoreA");
        s.scoreB = tag.getInt("ScoreB");
        s.scoreLimit = tag.contains("Limit") ? tag.getInt("Limit") : 5;
        try {
            s.phase = MatchPhase.valueOf(tag.getString("Phase"));
        } catch (IllegalArgumentException ex) {
            s.phase = MatchPhase.IDLE;
        }
        s.phaseTicks = tag.getInt("PhaseTicks");
        s.round = tag.getInt("Round");
        if (tag.hasUUID("LastScorer")) {
            s.lastScorer = tag.getUUID("LastScorer");
        }
        if (tag.hasUUID("Winner")) {
            s.winner = tag.getUUID("Winner");
        }
        s.active = tag.getBoolean("Active");
        s.spawnAX = tag.getDouble("SAX");
        s.spawnAY = tag.getDouble("SAY");
        s.spawnAZ = tag.getDouble("SAZ");
        s.spawnAW = tag.getFloat("SAW");
        s.spawnBX = tag.getDouble("SBX");
        s.spawnBY = tag.getDouble("SBY");
        s.spawnBZ = tag.getDouble("SBZ");
        s.spawnBW = tag.getFloat("SBW");
        s.dimension = tag.getString("Dim");
        return s;
    }

    public List<UUID> participants() {
        List<UUID> list = new ArrayList<>();
        if (!playerA.equals(new UUID(0, 0))) {
            list.add(playerA);
        }
        if (!playerB.equals(new UUID(0, 0))) {
            list.add(playerB);
        }
        return list;
    }

    public static ListTag inventoryFrom(CompoundTag ignored) {
        return new ListTag();
    }

    public static CompoundTag copy(CompoundTag src) {
        return src.copy();
    }

    public static ListTag copyList(ListTag src) {
        ListTag out = new ListTag();
        for (Tag t : src) {
            out.add(t.copy());
        }
        return out;
    }
}
