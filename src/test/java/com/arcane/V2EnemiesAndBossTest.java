package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.SupplyChest;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.CrimsonLich;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.enemy.IronSentinel;
import com.arcane.entity.enemy.ShadowCharger;
import com.arcane.entity.enemy.VolatileWisp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class V2EnemiesAndBossTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void shadowChargerLocksOnWithWindupAndLungesFast() {
        World world = new World(cfg, 31L);
        ShadowCharger charger = (ShadowCharger) world.enemyFactory().create(
                EnemyType.SHADOW_CHARGER, world.player().x() + 240f, world.player().y(), 1f);
        world.spawnEnemy(charger);

        // Step past initial 0.6s cooldown into WINDUP
        for (int i = 0; i < 42; i++) {
            charger.update(1f / 60f, world);
        }
        assertTrue(charger.isWindingUp(), "Charger should enter laser windup near player");

        float distBeforeLunge = Vector2.dist(charger.x(), charger.y(), world.player().x(), world.player().y());
        // Finish 0.55s windup + sample 0.15s of LUNGE
        for (int i = 0; i < 42; i++) {
            charger.update(1f / 60f, world);
        }
        assertTrue(charger.isLunging());
        float distAfterLunge = Vector2.dist(charger.x(), charger.y(), world.player().x(), world.player().y());
        assertTrue(distBeforeLunge - distAfterLunge > 45f, "Lunge should surge rapidly toward locked line");
    }

    @Test
    void volatileWispDetonatesOnDeathChainDamagingNearbyEnemies() {
        World world = new World(cfg, 32L);
        VolatileWisp wisp = (VolatileWisp) world.enemyFactory().create(
                EnemyType.VOLATILE_WISP, world.player().x() + 260f, world.player().y(), 1f);
        Enemy nearbySlime = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 275f, world.player().y(), 5f);
        world.spawnEnemy(wisp);
        world.spawnEnemy(nearbySlime);

        int hpBefore = nearbySlime.hp();
        wisp.takeDamage(999);

        assertTrue(wisp.hasDetonated());
        assertEquals(hpBefore - cfg.i("wisp.chain_damage"), nearbySlime.hp());
    }

    @Test
    void ironSentinelHalvesFrontalProjectileDamageButTakesFullRearHits() {
        World world = new World(cfg, 33L);
        IronSentinel sentinel = (IronSentinel) world.enemyFactory().create(
                EnemyType.IRON_SENTINEL, world.player().x() + 220f, world.player().y(), 1f);
        world.spawnEnemy(sentinel);
        // Step once so shield facing (-1, 0) points directly at the player on the left
        sentinel.update(1f / 60f, world);

        int hpStart = sentinel.hp();
        // Hit from front (left side, toward player)
        world.hurtEnemyFromProjectile(sentinel, 40, sentinel.x() - 80f, sentinel.y(), 0f, 0f);
        int frontalDamage = hpStart - sentinel.hp();
        assertEquals(20, frontalDamage, "Frontal shield should mitigate 50% projectile damage");

        int hpMid = sentinel.hp();
        // Hit from behind (right side)
        world.hurtEnemyFromProjectile(sentinel, 40, sentinel.x() + 80f, sentinel.y(), 0f, 0f);
        int rearDamage = hpMid - sentinel.hp();
        assertEquals(40, rearDamage, "Rear/flank hits should bypass directional shield");
    }

    @Test
    void crimsonLichFires6OrbSpiralVolleyAndDropsChestOnDeath() {
        World world = new World(cfg, 34L);
        CrimsonLich lich = (CrimsonLich) world.enemyFactory().create(
                EnemyType.CRIMSON_LICH, world.player().x() + 280f, world.player().y(), 1f);
        world.spawnMiniBoss(lich);

        for (int i = 0; i < 80; i++) {
            lich.update(1f / 60f, world);
        }
        assertTrue(world.enemyProjectiles().size() >= 6, "Lich should unleash 6-orb spiral volley");

        lich.takeDamage(99999);
        assertNull(world.activeMiniBoss());
        assertTrue(world.pickups().stream().anyMatch(p -> p instanceof SupplyChest));
    }

    @Test
    void bossGolemEscalatesAcross3PhasesAndCastsMagmaNova() {
        World world = new World(cfg, 35L);
        BossGolem boss = (BossGolem) world.enemyFactory().create(
                EnemyType.BOSS_GOLEM, world.player().x() + 180f, world.player().y(), 1f);
        world.spawnBoss(boss);
        assertEquals(1, boss.phase());

        // Drop boss to Phase 2 (50% HP) and advance until slam triggers 8-way Magma Nova
        boss.takeDamage(boss.maxHp() / 2);
        assertEquals(2, boss.phase());
        for (int i = 0; i < 180 && world.enemyProjectiles().isEmpty(); i++) {
            boss.update(1f / 60f, world);
        }
        assertTrue(world.enemyProjectiles().size() >= 8, "Phase 2 slam should launch 8-way magma nova");
        assertTrue(world.enemies().stream().anyMatch(e -> e.type() == EnemyType.VOLATILE_WISP),
                "Phase 2 slam should summon a Volatile Wisp");

        // Drop boss to Phase 3 (<=30% HP) and check 12-way Enraged slam
        int clearBefore = world.enemyProjectiles().size();
        boss.takeDamage(boss.hp() - Math.max(10, boss.maxHp() / 5));
        assertEquals(3, boss.phase());
        for (int i = 0; i < 300 && world.enemyProjectiles().size() < clearBefore + 12; i++) {
            boss.update(1f / 60f, world);
        }
        assertTrue(world.enemyProjectiles().size() - clearBefore >= 12,
                "Phase 3 slam should launch 12-way enraged magma nova");
    }
}
