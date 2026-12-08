package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.EliteAffix;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.status.SlowEffect;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MetaProgression;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v3.0 time-based monster scaling, 5 Elite Affixes, Rune Armor, and Phoenix Revive. */
final class EliteAffixAndReviveTest {
    @Test
    void spawnerScalesSpeedAndDamageOverTimeWithFairSpeedCap() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 606L);

        float spd0 = world.spawner().speedMultiplier(0f);
        float spd3 = world.spawner().speedMultiplier(180f);
        float spd60 = world.spawner().speedMultiplier(3600f);
        assertTrue(spd3 > spd0, "Monster speed should scale up with elapsed minutes");
        assertEquals(1f + cfg.f("spawner.speed_growth_cap"), spd60, 0.001f,
                "Speed growth should obey configured cap");

        float dmg0 = world.spawner().damageMultiplier(0f);
        float dmg5 = world.spawner().damageMultiplier(300f);
        assertTrue(dmg5 > dmg0, "Monster damage should scale up over time");
    }

    @Test
    void eliteAffixesApplyDistinctCombatBehaviors() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 707L);
        Player p = world.player();

        // 1. SWIFT increases base speed by 35%
        Enemy normal = world.enemyFactory().create(EnemyType.SLIME, p.x() + 180f, p.y(), 1f);
        Enemy swift = world.enemyFactory().create(EnemyType.SLIME, p.x() + 180f, p.y(), 1f);
        float baseSpd = swift.effectiveSpeed();
        swift.makeElite(3f, 1.2f, EliteAffix.SWIFT);
        assertTrue(swift.effectiveSpeed() > baseSpd * 1.30f);

        // 2. FROSTBOUND ignores SlowEffect and fires 4 icy shards on death
        Enemy frost = world.enemyFactory().create(EnemyType.SLIME, p.x() + 200f, p.y(), 1f);
        frost.makeElite(2f, 1f, EliteAffix.FROSTBOUND);
        float frostSpd = frost.effectiveSpeed();
        frost.applyStatus(new SlowEffect(3f, 0.5f));
        assertEquals(frostSpd, frost.effectiveSpeed(), 0.01f, "FROSTBOUND should resist slow");
        world.spawnEnemy(frost);
        frost.takeDamage(99999);
        assertEquals(4, world.enemyProjectiles().size(), "FROSTBOUND death should fire 4 icy shards");

        // 3. VAMPIRIC heals when hitting player
        Enemy vamp = world.enemyFactory().create(EnemyType.SLIME, p.x() + 100f, p.y(), 2f);
        vamp.makeElite(4f, 1f, EliteAffix.VAMPIRIC);
        vamp.takeDamage(40);
        int woundedHp = vamp.hp();
        vamp.onHitPlayer(world);
        assertTrue(vamp.hp() > woundedHp, "VAMPIRIC elite should lifesteal on hitting player");

        // 4. EXPLOSIVE hurts nearby player on death
        Enemy boom = world.enemyFactory().create(EnemyType.SLIME, p.x() + 30f, p.y(), 1f);
        boom.makeElite(2f, 1f, EliteAffix.EXPLOSIVE);
        world.spawnEnemy(boom);
        int hpBefore = p.hp();
        boom.takeDamage(99999);
        assertTrue(p.hp() < hpBefore, "EXPLOSIVE elite should blast nearby player on death");
    }

    @Test
    void runeArmorMitigatesDamageAndPhoenixReviveSavesFromDeath() {
        GameConfig cfg = GameConfig.loadDefault();
        MetaProgression meta = MetaProgression.inMemory();
        meta.addGold(1000);
        assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.ARMOR, cfg));
        assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.ARMOR, cfg));
        assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.REVIVAL, cfg));

        World world = new World(cfg, 808L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, meta, SoundManager.disabled(), GameSettings.inMemory(), false);
        Player p = world.player();
        assertEquals(4, p.armor(), "Rank 2 Rune Armor should provide 4 flat mitigation");
        assertEquals(1, p.revivesRemaining(), "Rank 1 Phoenix Revival should grant 1 extra life");

        int fullHp = p.hp();
        world.damagePlayer(10);
        assertEquals(fullHp - 6, p.hp(), "10 incoming - 4 armor = 6 damage taken");

        // Wait out brief i-frames, then deal lethal blow -> Phoenix Revive triggers!
        for (int i = 0; i < 60; i++) {
            world.update(1f / 60f);
        }
        Enemy nearby = world.enemyFactory().create(EnemyType.IRON_SENTINEL, p.x() + 60f, p.y(), 3f);
        int nearbyHp = nearby.hp();
        world.spawnEnemy(nearby);

        world.damagePlayer(9999);
        assertFalse(p.isDead(), "Phoenix Revive must save the player from lethal damage");
        assertEquals(0, p.revivesRemaining(), "Revive token consumed");
        assertEquals(Math.round(p.maxHp() * 0.60f), p.hp());
        assertTrue(p.isInvulnerable());
        assertTrue(nearby.hp() < nearbyHp, "Phoenix Revive nova should damage nearby foes");
    }
}
