package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.GroundZone;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.weapon.FrostNova;
import com.arcane.weapon.InfernoMeteor;
import com.arcane.weapon.RunicChakram;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NewWeaponsTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void runicChakramBoomerangsBackAndHitsBothWays() {
        World world = new World(cfg, 21L);
        RunicChakram chakram = new RunicChakram(cfg);
        world.player().addWeapon(chakram);

        // Place tough enemy directly on throw path
        Enemy target = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 180f, world.player().y(), 12f);
        world.spawnEnemy(target);
        int initialHp = target.hp();

        // Fire outbound and resolve first pass
        world.update(1f / 60f);
        assertFalse(world.chakrams().isEmpty());
        ChakramProjectile proj = world.chakrams().get(0);

        boolean sawReturn = false;
        int hpAtReturnTurn = initialHp;
        for (int i = 0; i < 120; i++) {
            world.update(1f / 60f);
            if (!sawReturn && proj.isReturning()) {
                sawReturn = true;
                hpAtReturnTurn = target.hp();
            }
            if (!proj.isAlive()) {
                break;
            }
        }
        assertTrue(sawReturn, "Chakram should flip to returning mode");
        assertTrue(hpAtReturnTurn < initialHp, "Enemy should take outbound chakram damage");
        assertTrue(target.hp() < hpAtReturnTurn, "Enemy should take second hit on return");
        assertFalse(proj.isAlive(), "Chakram should disappear after reaching the player");
    }

    @Test
    void infernoMeteorDealsImpactAndSpawnsBurningLavaPool() {
        World world = new World(cfg, 22L);
        world.player().addWeapon(new InfernoMeteor(cfg));
        Enemy target = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 190f, world.player().y(), 15f);
        world.spawnEnemy(target);
        int initialHp = target.hp();

        world.update(1f / 60f);
        assertTrue(target.hp() < initialHp, "Meteor impact should damage enemy");
        int hpAfterBlast = target.hp();
        assertTrue(world.groundZones().stream().anyMatch(z -> z.kind() == GroundZone.Kind.LAVA_POOL));

        // Step 1.2s so lava ticks and Burn status reduce HP further
        for (int i = 0; i < 72; i++) {
            world.update(1f / 60f);
        }
        assertTrue(target.hp() < hpAfterBlast, "Lava pool and Burn should keep hurting target");
    }

    @Test
    void frostNovaFreezesEnemiesAndAbsoluteZeroShattersFrozenFoesOnDeath() {
        World world = new World(cfg, 23L);
        FrostNova nova = new FrostNova(cfg);
        world.player().addWeapon(nova);

        Enemy slime = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 90f, world.player().y(), 10f);
        BossGolem boss = (BossGolem) world.enemyFactory().create(
                EnemyType.BOSS_GOLEM, world.player().x() - 95f, world.player().y(), 1f);
        world.spawnEnemy(slime);
        world.spawnBoss(boss);

        world.update(1f / 60f);
        assertTrue(slime.isFrozen(), "Regular enemy should freeze from Frost Nova");
        assertFalse(boss.isFrozen(), "Bosses resist full freeze stun");
        assertTrue(boss.effectiveSpeed() < cfg.f("boss.speed"), "Boss should still receive chill slow");

        // Evolve Frost Nova -> Absolute Zero and verify Ice Shatter when a frozen enemy dies
        while (!nova.isMaxLevel()) {
            nova.levelUp();
        }
        nova.evolve();

        Enemy frozenDying = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 300f, world.player().y(), 1f);
        Enemy bystander = world.enemyFactory().create(
                EnemyType.SLIME, world.player().x() + 335f, world.player().y(), 10f);
        world.spawnEnemy(frozenDying);
        world.spawnEnemy(bystander);

        frozenDying.applyStatus(new FreezeEffect(2f));
        int bystanderBefore = bystander.hp();
        frozenDying.takeDamage(999);

        assertTrue(bystander.hp() < bystanderBefore, "Absolute Zero should shatter nearby enemies on frozen kill");
    }
}
