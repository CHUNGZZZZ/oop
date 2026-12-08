package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.status.BurnEffect;
import com.arcane.entity.status.SlowEffect;
import com.arcane.entity.status.StunEffect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatusEffectTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void burnDealsPeriodicDamageAndDuplicateRefreshesInsteadOfStacking() {
        World world = new World(cfg, 1L);
        Enemy slime = world.enemyFactory().create(EnemyType.SLIME, 500, 500, 1f);
        world.spawnEnemy(slime);

        int beforeBurn = slime.hp();
        slime.applyStatus(new BurnEffect(1.2f, 0.5f, 4));
        slime.applyStatus(new BurnEffect(2.0f, 0.5f, 4));
        assertEquals(1, slime.statuses().size());
        assertEquals(2.0f, slime.statuses().get(0).remaining(), 0.01f);

        // Advance past 0.5s tick -> takes 4 burn damage
        for (int i = 0; i < 32; i++) {
            slime.update(1f / 60f, world);
        }
        assertEquals(beforeBurn - 4, slime.hp());
    }

    @Test
    void slowReducesEffectiveSpeedAndExpires() {
        World world = new World(cfg, 2L);
        Enemy slime = world.enemyFactory().create(EnemyType.SLIME, 500, 500, 1f);
        float baseSpeed = slime.effectiveSpeed();

        slime.applyStatus(new SlowEffect(0.5f, 0.6f));
        assertEquals(baseSpeed * 0.6f, slime.effectiveSpeed(), 0.05f);

        for (int i = 0; i < 35; i++) {
            slime.update(1f / 60f, world);
        }
        assertEquals(baseSpeed, slime.effectiveSpeed(), 0.05f);
        assertTrue(slime.statuses().isEmpty());
    }

    @Test
    void stunHaltsRegularEnemyWhileBossResistsFullStun() {
        World world = new World(cfg, 3L);
        Enemy slime = world.enemyFactory().create(EnemyType.SLIME, 900, 900, 1f);
        BossGolem boss = (BossGolem) world.enemyFactory().create(EnemyType.BOSS_GOLEM, 400, 400, 1f);

        slime.applyStatus(new StunEffect(0.4f));
        assertTrue(slime.isStunned());
        assertEquals(0f, slime.effectiveSpeed(), 0.001f);

        float oldX = slime.x();
        float oldY = slime.y();
        slime.update(1f / 60f, world);
        assertEquals(oldX, slime.x(), 0.001f);
        assertEquals(oldY, slime.y(), 0.001f);

        boss.applyStatus(new StunEffect(0.4f));
        assertFalse(boss.isStunned());
        assertTrue(boss.effectiveSpeed() > 0f);
    }
}
