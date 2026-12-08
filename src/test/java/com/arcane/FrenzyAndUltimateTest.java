package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.DifficultyMode;
import com.arcane.system.FrenzySystem;
import com.arcane.system.MetaProgression;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrenzyAndUltimateTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void frenzyEscalatesRanksResetsStreakOnHitAndDecaysOverTime() {
        FrenzySystem frenzy = new FrenzySystem(cfg);
        assertEquals(FrenzySystem.Rank.D, frenzy.rank());
        assertEquals(1.0f, frenzy.attackSpeedMultiplier(), 0.001f);

        for (int i = 0; i < 85; i++) {
            frenzy.onKill(false);
        }
        assertEquals(FrenzySystem.Rank.S, frenzy.rank());
        assertEquals(1.25f, frenzy.attackSpeedMultiplier(), 0.001f);
        assertEquals(1.60f, frenzy.rank().rewardMultiplier(), 0.001f);
        assertTrue(frenzy.isUltimateReady());

        // Taking damage shatters streak back to D while keeping banked Fury
        frenzy.onPlayerHit();
        assertEquals(0, frenzy.streak());
        assertEquals(FrenzySystem.Rank.D, frenzy.rank());
        assertTrue(frenzy.isUltimateReady());

        // Streak decays cleanly after frenzy.decay_time
        for (int i = 0; i < 12; i++) {
            frenzy.onKill(false);
        }
        assertEquals(FrenzySystem.Rank.C, frenzy.rank());
        frenzy.update(cfg.f("frenzy.decay_time") + 0.1f);
        assertEquals(0, frenzy.streak());
        assertEquals(FrenzySystem.Rank.D, frenzy.rank());
    }

    @Test
    void arcanistUltimateSupernovaDamagesAndFreezesNearbyEnemies() {
        World world = new World(cfg, 10L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled());
        Enemy tough = world.enemyFactory().create(
                EnemyType.BOSS_GOLEM, world.player().x() + 180f, world.player().y(), 1f);
        // Also test normal enemy freeze
        Enemy slime = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 140f, world.player().y(), 20f);
        world.spawnEnemy(tough);
        world.spawnEnemy(slime);
        int slimeHpBefore = slime.hp();

        assertFalse(world.triggerClassUltimate());
        world.frenzy().addFury(100f);
        assertTrue(world.triggerClassUltimate());
        assertFalse(world.frenzy().isUltimateReady());
        assertTrue(slime.hp() < slimeHpBefore);
        assertTrue(slime.isFrozen());
        assertFalse(world.triggerClassUltimate());
    }

    @Test
    void bladeDancerUltimateGrantsInvulnerableWhirlwindTempest() {
        World world = new World(cfg, 11L, CharacterClass.BLADE_DANCER, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled());
        Enemy target = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 70f, world.player().y(), 10f);
        world.spawnEnemy(target);
        int before = target.hp();

        world.frenzy().addFury(100f);
        assertTrue(world.triggerClassUltimate());
        assertTrue(world.player().isTempestActive());
        assertTrue(world.player().isInvulnerable());

        for (int i = 0; i < 25; i++) {
            world.update(1f / 60f);
        }
        assertTrue(target.hp() < before);
    }

    @Test
    void stormCallerUltimateJudgmentSkyfallDamagesAndStunsEnemies() {
        World world = new World(cfg, 12L, CharacterClass.STORM_CALLER, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled());
        Enemy target = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 210f, world.player().y(), 20f);
        world.spawnEnemy(target);
        int before = target.hp();

        world.frenzy().addFury(100f);
        assertTrue(world.triggerClassUltimate());
        assertTrue(target.hp() < before);
        assertTrue(target.isStunned());
    }
}
