package com.rivalscraft.experience.match;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModSounds;
import com.rivalscraft.experience.inventory.LoadoutManager;
import com.rivalscraft.experience.network.NetworkHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class MatchManager {
    private MatchManager() {
    }

    public static MatchSavedData data(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return MatchSavedData.get(overworld);
    }

    public static MatchState get(Level level) {
        if (level instanceof ServerLevel server) {
            return data(server).state;
        }
        return new MatchState();
    }

    public static MatchState state(MinecraftServer server) {
        return MatchSavedData.get(server.overworld()).state;
    }

    public static boolean start(ServerPlayer a, ServerPlayer b) {
        if (a.getUUID().equals(b.getUUID())) {
            return false;
        }
        MinecraftServer server = a.getServer();
        if (server == null) {
            return false;
        }
        MatchSavedData saved = MatchSavedData.get(server.overworld());
        if (saved.state.active) {
            end(server, false);
        }
        MatchState s = saved.state;
        s.active = true;
        s.playerA = a.getUUID();
        s.playerB = b.getUUID();
        s.nameA = a.getGameProfile().getName();
        s.nameB = b.getGameProfile().getName();
        s.scoreA = 0;
        s.scoreB = 0;
        s.scoreLimit = RivalsCraftConfig.COMMON.scoreLimit.get();
        s.round = 1;
        s.winner = new UUID(0, 0);
        s.lastScorer = new UUID(0, 0);
        s.dimension = a.level().dimension().location().toString();
        s.spawnAX = a.getX();
        s.spawnAY = a.getY();
        s.spawnAZ = a.getZ();
        s.spawnAW = a.getYRot();
        s.spawnBX = b.getX();
        s.spawnBY = b.getY();
        s.spawnBZ = b.getZ();
        s.spawnBW = b.getYRot();
        LoadoutManager.stashAndEnter(a);
        LoadoutManager.stashAndEnter(b);
        beginCountdown(server);
        saved.setDirty();
        broadcast(server, Component.translatable("commands.rivalscraft.match.started", s.nameA, s.nameB));
        return true;
    }

    public static void end(MinecraftServer server, boolean announce) {
        MatchSavedData saved = MatchSavedData.get(server.overworld());
        MatchState s = saved.state;
        if (!s.active) {
            return;
        }
        ServerPlayer a = server.getPlayerList().getPlayer(s.playerA);
        ServerPlayer b = server.getPlayerList().getPlayer(s.playerB);
        if (a != null) {
            LoadoutManager.restoreAndLeave(a);
        }
        if (b != null) {
            LoadoutManager.restoreAndLeave(b);
        }
        s.active = false;
        s.phase = MatchPhase.IDLE;
        saved.setDirty();
        NetworkHandler.syncMatch(server, s);
        if (announce) {
            broadcast(server, Component.translatable("commands.rivalscraft.match.ended"));
        }
    }

    public static void beginCountdown(MinecraftServer server) {
        MatchSavedData saved = MatchSavedData.get(server.overworld());
        MatchState s = saved.state;
        s.phase = MatchPhase.COUNTDOWN;
        s.phaseTicks = RivalsCraftConfig.COMMON.roundCountdownTicks.get();
        saved.setDirty();
        respawnBoth(server, true);
        NetworkHandler.syncMatch(server, s);
        playToParticipants(server, ModSounds.UI_COUNTDOWN.get());
    }

    public static void tick(MinecraftServer server) {
        MatchSavedData saved = MatchSavedData.get(server.overworld());
        MatchState s = saved.state;
        if (!s.active) {
            return;
        }
        if (s.phaseTicks > 0) {
            s.phaseTicks--;
            if (s.phase == MatchPhase.COUNTDOWN && s.phaseTicks % 20 == 0 && s.phaseTicks <= 60) {
                playToParticipants(server, ModSounds.UI_COUNTDOWN.get());
                NetworkHandler.syncMatch(server, s);
            }
        }
        if (s.phase == MatchPhase.COUNTDOWN && s.phaseTicks <= 0) {
            s.phase = MatchPhase.LIVE;
            s.phaseTicks = 0;
            saved.setDirty();
            NetworkHandler.syncMatch(server, s);
        } else if (s.phase == MatchPhase.ROUND_END && s.phaseTicks <= 0) {
            if (s.scoreA >= s.scoreLimit || s.scoreB >= s.scoreLimit) {
                finishMatch(server);
            } else {
                s.round++;
                beginCountdown(server);
            }
        } else if (s.phase == MatchPhase.MATCH_END && s.phaseTicks <= 0) {
            end(server, true);
        } else if (s.phaseTicks % 20 == 0) {
            saved.setDirty();
            NetworkHandler.syncMatch(server, s);
        }
        ServerPlayer a = server.getPlayerList().getPlayer(s.playerA);
        ServerPlayer b = server.getPlayerList().getPlayer(s.playerB);
        if (a != null) {
            LoadoutManager.enforce(a);
        }
        if (b != null) {
            LoadoutManager.enforce(b);
        }
    }

    public static void onPlayerDeath(ServerPlayer dead, ServerPlayer killer) {
        MinecraftServer server = dead.getServer();
        if (server == null) {
            return;
        }
        MatchSavedData saved = MatchSavedData.get(server.overworld());
        MatchState s = saved.state;
        if (!s.active || s.phase != MatchPhase.LIVE) {
            return;
        }
        if (!s.isParticipant(dead.getUUID())) {
            return;
        }
        UUID scorer = killer != null && s.isParticipant(killer.getUUID()) && !killer.getUUID().equals(dead.getUUID())
                ? killer.getUUID()
                : s.opponent(dead.getUUID());
        if (scorer.equals(s.playerA)) {
            s.scoreA++;
        } else if (scorer.equals(s.playerB)) {
            s.scoreB++;
        }
        s.lastScorer = scorer;
        s.phase = MatchPhase.ROUND_END;
        s.phaseTicks = RivalsCraftConfig.COMMON.roundResetDelayTicks.get();
        saved.setDirty();
        NetworkHandler.syncMatch(server, s);
        playToParticipants(server, ModSounds.UI_SCORE.get());
        if (s.scoreA >= s.scoreLimit || s.scoreB >= s.scoreLimit) {
            s.phaseTicks = Math.max(s.phaseTicks, 30);
        }
    }

    private static void finishMatch(MinecraftServer server) {
        MatchSavedData saved = MatchSavedData.get(server.overworld());
        MatchState s = saved.state;
        s.phase = MatchPhase.MATCH_END;
        s.phaseTicks = 80;
        s.winner = s.scoreA >= s.scoreLimit ? s.playerA : s.playerB;
        saved.setDirty();
        NetworkHandler.syncMatch(server, s);
        ServerPlayer winner = server.getPlayerList().getPlayer(s.winner);
        ServerPlayer loser = server.getPlayerList().getPlayer(s.opponent(s.winner));
        if (winner != null) {
            winner.playNotifySound(ModSounds.UI_WIN.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        if (loser != null) {
            loser.playNotifySound(ModSounds.UI_LOSE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    public static void respawnBoth(MinecraftServer server, boolean heal) {
        MatchState s = state(server);
        teleport(server, s.playerA, s.spawnAX, s.spawnAY, s.spawnAZ, (float) s.spawnAW, heal);
        teleport(server, s.playerB, s.spawnBX, s.spawnBY, s.spawnBZ, (float) s.spawnBW, heal);
    }

    private static void teleport(MinecraftServer server, UUID id, double x, double y, double z, float yaw, boolean heal) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        MatchState s = state(server);
        ResourceLocation dim = ResourceLocation.tryParse(s.dimension);
        ServerLevel dest = player.serverLevel();
        if (dim != null) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dim);
            ServerLevel maybe = server.getLevel(key);
            if (maybe != null) {
                dest = maybe;
            }
        }
        player.teleportTo(dest, x, y, z, yaw, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (heal) {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.removeAllEffects();
        }
        LoadoutManager.applyLoadout(player, true);
    }

    public static void handleDisconnect(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        MatchState s = state(server);
        if (s.active && s.isParticipant(player.getUUID())) {
            LoadoutManager.restoreAndLeave(player);
            end(server, true);
        }
    }

    public static void broadcast(MinecraftServer server, Component message) {
        MatchState s = state(server);
        for (UUID id : s.participants()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.sendSystemMessage(message);
            }
        }
    }

    private static void playToParticipants(MinecraftServer server, net.minecraft.sounds.SoundEvent sound) {
        MatchState s = state(server);
        for (UUID id : s.participants()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.playNotifySound(sound, SoundSource.PLAYERS, 0.8f, 1.0f);
            }
        }
    }
}
