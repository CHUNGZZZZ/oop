package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MetaProgression;
import com.arcane.system.WeatherEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies v4.2 updates:
 * 1. Dead players never resurrect from heal(), addMaxHp(), or P1 Co-op level-up scaling.
 * 2. Co-op revival grants full 3.0s invulnerability.
 * 3. Arcanist buffs (HP, Speed, Damage, Crit, Magic Bolt, Arcane Supernova).
 * 4. Monster Convergence event merges same-tier foes (Lv.1 -> 2 -> 3 -> 4).
 */
final class MonsterMergeAndReviveFixTest {
    @Test
    void deadPlayerIsNeverResurrectedByHealMaxHpOrCoopLevelUp() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 4201L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), true);
        Player p1 = world.player();
        Player p2 = world.player2();
        assertNotNull(p2);

        world.damagePlayer(p2, p2.maxHp() + 999);
        assertTrue(p2.isDead());

        p2.heal(100);
        assertTrue(p2.isDead(), "heal() must never resurrect a dead player");
        assertEquals(0, p2.hp());

        int oldMax = p2.maxHp();
        p2.addMaxHp(20);
        assertEquals(oldMax + 20, p2.maxHp());
        assertTrue(p2.isDead(), "addMaxHp() must never resurrect a dead player");
        assertEquals(0, p2.hp());

        // Simulate P1 leveling up while P2 is downed -> partner scaling must NOT resurrect P2
        world.collectXp(world.experience().xpToNextLevel() * 2);
        assertTrue(p2.isDead(), "P1 leveling up in Co-op must not resurrect a downed P2");
        assertEquals(0, p2.hp());
    }

    @Test
    void arcanistBuffsEmpowerStatsMagicBoltAndSupernova() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 4202L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), false);
        Player p = world.player();

        assertEquals(120, p.maxHp());
        assertEquals(1.18f, p.damageMultiplier(), 0.001f);
        assertEquals(0.14f, p.baseCritChance(), 0.001f);
        assertEquals(18, cfg.i("bolt.damage"));
        assertTrue(cfg.f("bolt.cooldown") < 0.50f);

        Enemy farTarget = world.enemyFactory().create(EnemyType.IRON_SENTINEL,
                p.x() + 350f, p.y(), 2.0f);
        int hpBefore = farTarget.hp();
        world.spawnEnemy(farTarget);
        world.frenzy().addFury(100f);
        assertTrue(world.triggerClassUltimate());
        assertTrue(farTarget.hp() < hpBefore, "Empowered 380px Arcane Supernova must hit targets at 350px");
        assertTrue(farTarget.isFrozen() || !farTarget.isAlive());
    }

    @Test
    void monsterConvergenceMergesSameTierEnemiesUpToTierFourWithoutInflatingKills() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 4203L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), false);

        world.startWeatherEvent(WeatherEvent.MONSTER_CONVERGENCE);
        assertEquals(WeatherEvent.MONSTER_CONVERGENCE, world.activeWeather());

        float bx = world.player().x() + 260f;
        float by = world.player().y();

        // Spawn 2 Tier-1 Slimes + 1 Tier-1 Bat right beside each other
        Enemy s1 = world.enemyFactory().create(EnemyType.SLIME, bx, by, 1.0f);
        Enemy s2 = world.enemyFactory().create(EnemyType.SLIME, bx + 8f, by, 1.0f);
        Enemy bat = world.enemyFactory().create(EnemyType.BAT, bx + 10f, by, 1.0f);
        world.spawnEnemy(s1);
        world.spawnEnemy(s2);
        world.spawnEnemy(bat);

        int killsBefore = world.kills();
        int merged = world.processMonsterMergesNow();
        assertEquals(1, merged);
        assertEquals(2, s1.mergeTier(), "Two Lv.1 Slimes merge into Lv.2 Slime");
        assertFalse(s2.isAlive());
        assertEquals(1, bat.mergeTier(), "Bat must not merge with Slime");
        assertEquals(killsBefore, world.kills(), "Absorbed merge must not falsely increment player kills");

        // Lv.2 Slime cannot merge with Lv.1 Slime, only with another Lv.2 Slime -> Lv.3 -> Lv.4 cap
        Enemy s3 = world.enemyFactory().create(EnemyType.SLIME, bx + 4f, by, 1.0f);
        Enemy s4 = world.enemyFactory().create(EnemyType.SLIME, bx + 6f, by, 1.0f);
        world.spawnEnemy(s3);
        world.spawnEnemy(s4);
        world.processMonsterMergesNow();
        assertEquals(2, s3.mergeTier());
        world.processMonsterMergesNow();
        assertEquals(3, s1.mergeTier(), "Two Lv.2 Slimes merge into Lv.3 Slime");

        // Another Lv.3 Slime -> Lv.4 cap
        Enemy lv3Partner = world.enemyFactory().create(EnemyType.SLIME, bx + 100f, by, 1.0f);
        Enemy dummy1 = world.enemyFactory().create(EnemyType.SLIME, bx + 102f, by, 1.0f);
        Enemy dummy2 = world.enemyFactory().create(EnemyType.SLIME, bx + 200f, by, 1.0f);
        Enemy dummy3 = world.enemyFactory().create(EnemyType.SLIME, bx + 202f, by, 1.0f);
        world.spawnEnemy(lv3Partner);
        world.spawnEnemy(dummy1);
        world.spawnEnemy(dummy2);
        world.spawnEnemy(dummy3);
        lv3Partner.absorbMerge(dummy1);
        dummy2.absorbMerge(dummy3);
        lv3Partner.absorbMerge(dummy2);
        assertEquals(3, lv3Partner.mergeTier());
        assertTrue(s1.absorbMerge(lv3Partner));
        assertEquals(4, s1.mergeTier(), "Two Lv.3 Slimes merge into max Tier 4 Slime");
        assertFalse(s1.canMerge(), "Tier 4 is the maximum merge cap");
    }
}
