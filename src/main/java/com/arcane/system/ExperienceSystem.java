package com.arcane.system;

import com.arcane.core.GameConfig;

/**
 * Tracks player XP, calculates level thresholds via {@code base + step * level},
 * and queues pending level-ups with overflow carried forward.
 */
public final class ExperienceSystem {
    private final int base;
    private final int step;
    private int level = 1;
    private int xp;
    private int pendingLevelUps;

    /** Creates an experience tracker configured from {@code cfg}. */
    public ExperienceSystem(GameConfig cfg) {
        this.base = cfg.i("xp.base");
        this.step = cfg.i("xp.step");
    }

    /** XP required to advance from level {@code n} to {@code n + 1}. */
    public int xpForLevel(int n) {
        return base + step * n;
    }

    /**
     * Adds {@code amount} XP, carrying overflow across one or multiple level-ups.
     *
     * @return number of levels gained from this addition
     */
    public int addXp(int amount) {
        if (amount <= 0) {
            return 0;
        }
        xp += amount;
        int gained = 0;
        while (xp >= xpToNextLevel()) {
            xp -= xpToNextLevel();
            level++;
            pendingLevelUps++;
            gained++;
        }
        return gained;
    }

    /** Consumes one queued level-up prompt, returning true if one was pending. */
    public boolean consumeLevelUp() {
        if (pendingLevelUps <= 0) {
            return false;
        }
        pendingLevelUps--;
        return true;
    }

    public int level() {
        return level;
    }

    public int xp() {
        return xp;
    }

    public int xpToNextLevel() {
        return xpForLevel(level);
    }

    /** Fraction [0, 1] of progress toward the next level. */
    public float progress() {
        int needed = xpToNextLevel();
        return needed <= 0 ? 0f : Math.min(1f, (float) xp / needed);
    }

    public int pendingLevelUps() {
        return pendingLevelUps;
    }

    /** Restores exact level and XP from a {@link RunSnapshot} without queuing level-ups. */
    public void restoreState(int savedLevel, int savedXp) {
        this.level = Math.max(1, savedLevel);
        this.xp = Math.max(0, savedXp);
        this.pendingLevelUps = 0;
    }
}
