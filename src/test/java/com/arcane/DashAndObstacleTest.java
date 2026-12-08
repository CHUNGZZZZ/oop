package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Obstacle;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashAndObstacleTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void dashBurstsDistanceGrantsIframesAndEnforcesCooldown() {
        World world = new World(cfg, 5L);
        Player p = world.player();
        p.setMoveInput(1f, 0f);
        float startX = p.x();

        assertTrue(p.tryDash());
        assertTrue(p.isDashing());
        assertTrue(p.isInvulnerable());
        assertFalse(p.tryDash()); // cannot dash again while on cooldown

        p.update(0.1f, world);
        // Should move significantly further than normal 220 * 0.1 = 22px
        assertTrue(p.x() - startX > 50f);
    }

    @Test
    void obstaclePushesPlayerAndEnemiesOutAndBlocksEnemyProjectiles() {
        World world = new World(cfg, 6L);
        Player p = world.player();
        Obstacle pillar = new Obstacle(p.x(), p.y(), 40f);
        world.addObstacle(pillar);

        Enemy slime = world.enemyFactory().create(EnemyType.SLIME, pillar.x() + 5f, pillar.y(), 1f);
        world.spawnEnemy(slime);

        EnemyProjectile fireball = new EnemyProjectile(pillar.x(), pillar.y(), 100f, 0f, 6f, 10, 2f);
        world.addEnemyProjectile(fireball);

        world.update(1f / 60f);

        double playerDist = Math.hypot(p.x() - pillar.x(), p.y() - pillar.y());
        assertTrue(playerDist >= pillar.radius() + p.radius() - 0.5f);

        double enemyDist = Math.hypot(slime.x() - pillar.x(), slime.y() - pillar.y());
        assertTrue(enemyDist >= pillar.radius() + slime.radius() - 0.5f);

        assertFalse(fireball.isAlive());
    }
}
