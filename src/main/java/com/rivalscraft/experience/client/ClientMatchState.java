package com.rivalscraft.experience.client;

import com.rivalscraft.experience.match.MatchPhase;
import com.rivalscraft.experience.network.MatchSyncPacket;
import net.minecraft.util.Mth;

import java.util.UUID;

public final class ClientMatchState {
    public static boolean active;
    public static boolean loadout;
    public static UUID playerA = new UUID(0, 0);
    public static UUID playerB = new UUID(0, 0);
    public static String nameA = "Player 1";
    public static String nameB = "Player 2";
    public static int scoreA;
    public static int scoreB;
    public static int scoreLimit = 5;
    public static MatchPhase phase = MatchPhase.IDLE;
    public static int phaseTicks;
    public static int round;
    public static UUID lastScorer = new UUID(0, 0);
    public static UUID winner = new UUID(0, 0);

    public static float displayScoreA;
    public static float displayScoreB;
    public static float punchA;
    public static float punchB;
    public static float resultAlpha;
    public static int lastScoreA = -1;
    public static int lastScoreB = -1;

    private ClientMatchState() {
    }

    public static void apply(MatchSyncPacket p) {
        active = p.active;
        if (p.active) {
            loadout = true;
        }
        playerA = p.playerA;
        playerB = p.playerB;
        nameA = p.nameA;
        nameB = p.nameB;
        scoreA = p.scoreA;
        scoreB = p.scoreB;
        scoreLimit = p.scoreLimit;
        phase = p.phase;
        phaseTicks = p.phaseTicks;
        round = p.round;
        lastScorer = p.lastScorer;
        winner = p.winner;
        if (!active) {
            displayScoreA = 0;
            displayScoreB = 0;
            punchA = 0;
            punchB = 0;
            resultAlpha = 0;
            lastScoreA = -1;
            lastScoreB = -1;
            return;
        }
        if (lastScoreA >= 0 && p.scoreA > lastScoreA) {
            punchA = 1f;
        }
        if (lastScoreB >= 0 && p.scoreB > lastScoreB) {
            punchB = 1f;
        }
        lastScoreA = p.scoreA;
        lastScoreB = p.scoreB;
    }

    public static boolean inMatch() {
        return active || loadout;
    }

    public static boolean scoredMatch() {
        return active;
    }

    public static void tick() {
        displayScoreA = Mth.lerp(0.25f, displayScoreA, scoreA);
        displayScoreB = Mth.lerp(0.25f, displayScoreB, scoreB);
        punchA = Math.max(0f, punchA - 0.08f);
        punchB = Math.max(0f, punchB - 0.08f);
        float target = phase == MatchPhase.MATCH_END ? 1f : 0f;
        resultAlpha = Mth.lerp(0.12f, resultAlpha, target);
        if (active && phaseTicks > 0 && phase == MatchPhase.COUNTDOWN) {
            phaseTicks = Math.max(0, phaseTicks - 1);
        }
    }

    public static int countdownNumber() {
        if (phase != MatchPhase.COUNTDOWN) {
            return -1;
        }
        return (int) Math.ceil(phaseTicks / 20.0);
    }
}
