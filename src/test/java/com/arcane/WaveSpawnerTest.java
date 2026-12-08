package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.core.World;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.system.WaveSpawner;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaveSpawnerTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void spawnRateAndHpMultiplierFollowConfigCurvedScaling() {
        WaveSpawner spawner = new WaveSpawner(cfg, new com.arcane.entity.enemy.EnemyFactory(cfg));
        float rStart = cfg.f("spawner.rate_start");
        float rEnd = cfg.f("spawner.rate_end");
        assertEquals(rStart, spawner.spawnRate(0f), 0.001f);
        float expectedMid = rStart + (rEnd - rStart) * (float) Math.pow(0.5, 1.25);
        assertEquals(expectedMid, spawner.spawnRate(150f), 0.01f);
        assertEquals(rEnd, spawner.spawnRate(300f), 0.001f);

        float gLin = cfg.f("spawner.hp_growth_per_min");
        float gQuad = cfg.f("spawner.hp_growth_quad");
        assertEquals(1.0f, spawner.hpMultiplier(0f), 0.001f);
        assertEquals(1f + gLin + gQuad, spawner.hpMultiplier(60f), 0.001f);
        assertEquals(1f + 3f * gLin + 9f * gQuad, spawner.hpMultiplier(180f), 0.001f);
    }

    @Test
    void unlocksAllSixRegularTypesMidBossAt90sAndBossAt180s() {
        World world = new World(cfg, 42L);
        WaveSpawner spawner = world.spawner();
        Rng rng = new Rng(123L);

        // Before bat unlock only Slime spawns
        float beforeBat = Math.max(1f, cfg.f("spawner.bat_time") - 1f);
        Set<EnemyType> early = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            early.add(spawner.pickType(beforeBat, rng));
        }
        assertEquals(Set.of(EnemyType.SLIME), early);

        // At 150s all 6 regular enemies are unlocked
        Set<EnemyType> late = new HashSet<>();
        for (int i = 0; i < 240; i++) {
            late.add(spawner.pickType(150f, rng));
        }
        assertTrue(late.contains(EnemyType.SLIME));
        assertTrue(late.contains(EnemyType.BAT));
        assertTrue(late.contains(EnemyType.SHADOW_CHARGER));
        assertTrue(late.contains(EnemyType.VOLATILE_WISP));
        assertTrue(late.contains(EnemyType.SKULL_MAGE));
        assertTrue(late.contains(EnemyType.IRON_SENTINEL));

        // Mid-Boss Crimson Lich spawns once at 90s
        assertFalse(spawner.isLichSpawned());
        spawner.update(1f / 60f, 90f, world);
        assertTrue(spawner.isLichSpawned());
        assertNotNull(world.activeMiniBoss());

        // Boss Golem spawns once at 180s
        assertFalse(spawner.isBossSpawned());
        spawner.update(1f / 60f, 180f, world);
        assertTrue(spawner.isBossSpawned());
        assertNotNull(world.activeBoss());
        long bossCount = world.enemies().stream().filter(e -> e.type() == EnemyType.BOSS_GOLEM).count();
        assertEquals(1, bossCount);

        spawner.update(1f / 60f, 185f, world);
        long bossCountAfter = world.enemies().stream().filter(e -> e.type() == EnemyType.BOSS_GOLEM).count();
        assertEquals(1, bossCountAfter);
    }
}
