package com.arcane.system;

import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;

import java.util.List;

/**
 * Immutable Memento capturing an in-progress run's full state so the player
 * can save and quit mid-run and resume cleanly later.
 */
public record RunSnapshot(
        long seed,
        CharacterClass characterClass,
        ArenaTheme arenaTheme,
        DifficultyMode difficulty,
        float elapsedTime,
        int kills,
        int runGold,
        boolean bossDefeated,
        float playerX,
        float playerY,
        int hp,
        int maxHp,
        float speed,
        float magnet,
        float damageMultiplier,
        int level,
        int xp,
        List<WeaponRecord> weapons,
        List<String> passives
) {
    /** Serialized snapshot of a single equipped weapon's state. */
    public record WeaponRecord(String id, int level, boolean evolved) {}
}
