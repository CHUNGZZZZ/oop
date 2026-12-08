package com.arcane.system;

import com.arcane.core.GameConfig;
import com.arcane.fx.Palette;

import java.awt.Color;

/**
 * Tracks kill-streak Combat Frenzy (D -> S rank granting faster attack speed
 * and bonus Gold/XP, reset on taking damage) and the Class Ultimate fury gauge.
 */
public final class FrenzySystem {
    /** Frenzy tiers escalating with consecutive kills without getting hit. */
    public enum Rank {
        D("D", 0, 1.00f, 0.00f, 0.00f, Palette.TEXT_DIM),
        C("C", 10, 1.10f, 0.06f, 0.03f, Palette.ARCANE_CYAN),
        B("B", 25, 1.25f, 0.12f, 0.06f, Palette.XP_GREEN),
        A("A", 50, 1.40f, 0.18f, 0.09f, Palette.ARCANE_VIOLET),
        S("S", 85, 1.60f, 0.25f, 0.12f, Palette.GOLD);

        private final String label;
        private final int minStreak;
        private final float rewardMultiplier;
        private final float attackSpeedBonus;
        private final float critChanceBonus;
        private final Color color;

        Rank(String label, int minStreak, float rewardMultiplier, float attackSpeedBonus,
             float critChanceBonus, Color color) {
            this.label = label;
            this.minStreak = minStreak;
            this.rewardMultiplier = rewardMultiplier;
            this.attackSpeedBonus = attackSpeedBonus;
            this.critChanceBonus = critChanceBonus;
            this.color = color;
        }

        public String label() {
            return label;
        }

        public float rewardMultiplier() {
            return rewardMultiplier;
        }

        public float attackSpeedBonus() {
            return attackSpeedBonus;
        }

        public float critChanceBonus() {
            return critChanceBonus;
        }

        public Color color() {
            return color;
        }

        public static Rank forStreak(int streak) {
            Rank best = D;
            for (Rank r : values()) {
                if (streak >= r.minStreak) {
                    best = r;
                }
            }
            return best;
        }
    }

    private final float decayTime;
    private final float furyPerKill;
    private final float furyPerElite;
    private final float furyMax;

    private int streak;
    private float streakTimer;
    private float fury;

    public FrenzySystem(GameConfig cfg) {
        this.decayTime = cfg.f("frenzy.decay_time");
        this.furyPerKill = cfg.f("fury.per_kill");
        this.furyPerElite = cfg.f("fury.per_elite");
        this.furyMax = cfg.f("fury.max");
    }

    /** Advances streak decay timer each simulation tick. */
    public void update(float dt) {
        if (streak > 0) {
            streakTimer -= dt;
            if (streakTimer <= 0f) {
                streak = 0;
                streakTimer = 0f;
            }
        }
    }

    /** Records an enemy kill, extending Frenzy and charging Ultimate Fury. */
    public void onKill(boolean eliteOrBoss) {
        streak++;
        streakTimer = decayTime;
        fury = Math.min(furyMax, fury + (eliteOrBoss ? furyPerElite : furyPerKill));
    }

    /** Taking damage shatters the current Frenzy streak (Fury stays banked). */
    public void onPlayerHit() {
        streak = 0;
        streakTimer = 0f;
    }

    public boolean isUltimateReady() {
        return fury >= furyMax - 0.001f;
    }

    /** Spends full Fury to trigger the Class Ultimate; returns true if ready. */
    public boolean consumeUltimate() {
        if (!isUltimateReady()) {
            return false;
        }
        fury = 0f;
        return true;
    }

    /** Adds fury directly (used in tests and evidence showcases). */
    public void addFury(float amount) {
        fury = Math.max(0f, Math.min(furyMax, fury + amount));
    }

    public int streak() {
        return streak;
    }

    public float streakTimerRatio() {
        return decayTime <= 0f ? 0f : Math.max(0f, Math.min(1f, streakTimer / decayTime));
    }

    public Rank rank() {
        return Rank.forStreak(streak);
    }

    /** Cooldown rate multiplier (>1 means weapons fire faster). */
    public float attackSpeedMultiplier() {
        return 1f + rank().attackSpeedBonus();
    }

    public float furyRatio() {
        return furyMax <= 0f ? 0f : Math.max(0f, Math.min(1f, fury / furyMax));
    }

    public float fury() {
        return fury;
    }
}
