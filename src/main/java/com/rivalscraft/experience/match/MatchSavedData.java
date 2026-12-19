package com.rivalscraft.experience.match;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class MatchSavedData extends SavedData {
    public static final String ID = "rivalscraft_match";
    public final MatchState state = new MatchState();

    public static MatchSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(MatchSavedData::load, MatchSavedData::new, ID);
    }

    public static MatchSavedData load(CompoundTag tag) {
        MatchSavedData data = new MatchSavedData();
        if (tag.contains("Match")) {
            MatchState loaded = MatchState.load(tag.getCompound("Match"));
            data.state.playerA = loaded.playerA;
            data.state.playerB = loaded.playerB;
            data.state.nameA = loaded.nameA;
            data.state.nameB = loaded.nameB;
            data.state.scoreA = loaded.scoreA;
            data.state.scoreB = loaded.scoreB;
            data.state.scoreLimit = loaded.scoreLimit;
            data.state.phase = loaded.phase;
            data.state.phaseTicks = loaded.phaseTicks;
            data.state.round = loaded.round;
            data.state.lastScorer = loaded.lastScorer;
            data.state.winner = loaded.winner;
            data.state.active = loaded.active;
            data.state.spawnAX = loaded.spawnAX;
            data.state.spawnAY = loaded.spawnAY;
            data.state.spawnAZ = loaded.spawnAZ;
            data.state.spawnAW = loaded.spawnAW;
            data.state.spawnBX = loaded.spawnBX;
            data.state.spawnBY = loaded.spawnBY;
            data.state.spawnBZ = loaded.spawnBZ;
            data.state.spawnBW = loaded.spawnBW;
            data.state.dimension = loaded.dimension;
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("Match", state.save());
        return tag;
    }
}
