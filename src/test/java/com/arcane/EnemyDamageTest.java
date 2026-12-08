package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyFactory;
import com.arcane.entity.enemy.EnemyType;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnemyDamageTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void takeDamageClampsHpAndFiresDeathListenerExactlyOnce() {
        EnemyFactory factory = new EnemyFactory(cfg);
        Enemy slime = factory.create(EnemyType.SLIME, 100f, 100f, 1f);
        AtomicInteger deathCount = new AtomicInteger();
        slime.setOnDeath(e -> deathCount.incrementAndGet());

        int expectedRemaining = slime.maxHp() - 10;
        slime.takeDamage(10);
        assertEquals(expectedRemaining, slime.hp());
        assertFalse(slime.isDead());
        assertTrue(slime.isAlive());
        assertEquals(0, deathCount.get());

        // Overkill damage clamps to 0 and triggers death once
        slime.takeDamage(999);
        assertEquals(0, slime.hp());
        assertTrue(slime.isDead());
        assertFalse(slime.isAlive());
        assertEquals(1, deathCount.get());

        // Subsequent hits after death are ignored
        slime.takeDamage(50);
        assertEquals(0, slime.hp());
        assertEquals(1, deathCount.get());
    }
}
