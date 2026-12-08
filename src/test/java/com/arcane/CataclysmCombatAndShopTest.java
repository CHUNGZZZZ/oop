package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.EliteAffix;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.status.BurnEffect;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MetaProgression;
import com.arcane.weapon.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v4.0 Crit scaling, Elemental Reactions, Elite Commander Aura, Arena perks, and Shop Capstones. */
final class CataclysmCombatAndShopTest {
    @Test
    void elementalReactionsTriggerMeltSuperconductAndOverload() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 1001L);
        Player p = world.player();
        // Keep crit deterministic off via baseline or check Melt multiplier bounds
        Enemy frozen = world.enemyFactory().create(EnemyType.IRON_SENTINEL, p.x() + 120f, p.y(), 5f);
        world.spawnEnemy(frozen);
        frozen.applyStatus(new FreezeEffect(3f));
        int hpBeforeMelt = frozen.hp();
        world.hurtEnemy(frozen, 20, 0f, 0f, false, "inferno_meteor", Element.FIRE);
        int meltDealt = hpBeforeMelt - frozen.hp();
        assertTrue(meltDealt >= 40, "Fire hitting Frozen target should trigger Melt >= 2.0x damage");

        // Superconduct: Lightning hitting Frozen stuns nearby ally
        Enemy chilled = world.enemyFactory().create(EnemyType.IRON_SENTINEL, p.x() + 200f, p.y(), 4f);
        Enemy bystander = world.enemyFactory().create(EnemyType.SLIME, p.x() + 240f, p.y(), 4f);
        world.spawnEnemy(chilled);
        world.spawnEnemy(bystander);
        chilled.applyStatus(new FreezeEffect(3f));
        int bystanderHp = bystander.hp();
        world.hurtEnemy(chilled, 24, 0f, 0f, false, "chain_lightning", Element.LIGHTNING);
        assertTrue(bystander.hp() < bystanderHp, "Superconduct should damage nearby foes");
        assertTrue(bystander.isStunned(), "Superconduct should stun nearby foes");

        // Overload: Lightning hitting Burning blasts nearby foes
        Enemy burning = world.enemyFactory().create(EnemyType.IRON_SENTINEL, p.x() - 200f, p.y(), 4f);
        Enemy nearBurn = world.enemyFactory().create(EnemyType.SLIME, p.x() - 245f, p.y(), 4f);
        world.spawnEnemy(burning);
        world.spawnEnemy(nearBurn);
        burning.applyStatus(new BurnEffect(3f, 0.5f, 4));
        int nearBurnHp = nearBurn.hp();
        world.hurtEnemy(burning, 24, 0f, 0f, false, "chain_lightning", Element.LIGHTNING);
        assertTrue(nearBurn.hp() < nearBurnHp, "Overload should AoE blast nearby enemies");
    }

    @Test
    void eliteCommanderAuraBuffsNearbyRegularEnemiesSpeedAndArmor() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 1002L);
        Enemy elite = world.enemyFactory().create(EnemyType.SHADOW_CHARGER,
                world.player().x() + 300f, world.player().y(), 1f);
        elite.makeElite(3f, 1.2f, EliteAffix.SWIFT);
        Enemy minion = world.enemyFactory().create(EnemyType.IRON_SENTINEL,
                elite.x() + 60f, elite.y(), 2f);
        float baseSpd = minion.effectiveSpeed();

        world.spawnEnemy(elite);
        world.spawnEnemy(minion);
        world.update(1f / 60f);

        assertTrue(minion.isCommanderBuffed());
        assertTrue(minion.effectiveSpeed() > baseSpd * 1.20f,
                "Elite Commander Aura must boost nearby minions speed");

        int hpBefore = minion.hp();
        world.hurtEnemy(minion, 40, 0f, 0f, false);
        assertEquals(30, hpBefore - minion.hp(),
                "Commander Aura must attenuate incoming minion damage by 25%");
    }

    @Test
    void shopExponentialCostsCapstonesAndArenaPerksApplyProperly() {
        GameConfig cfg = GameConfig.loadDefault();
        MetaProgression meta = MetaProgression.inMemory();
        int rank0Cost = meta.upgradeCost(MetaProgression.MetaStat.VITALITY, cfg);
        meta.addGold(50000);
        assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.VITALITY, cfg));
        int rank1Cost = meta.upgradeCost(MetaProgression.MetaStat.VITALITY, cfg);
        assertTrue(rank1Cost > rank0Cost * 1.5, "Exponential cost curve should escalate sharply");

        for (MetaProgression.MetaStat st : MetaProgression.MetaStat.values()) {
            while (meta.upgradeCost(st, cfg) > 0) {
                assertTrue(meta.buyUpgrade(st, cfg));
            }
            assertTrue(meta.hasCapstone(st, cfg));
        }
        assertEquals(30, meta.startingGoldBonus(cfg), "Greed Capstone grants +30 starting Gold");

        World world = new World(cfg, 1003L, CharacterClass.SHADOW_REAPER, ArenaTheme.EMBER_RUINS,
                DifficultyMode.STANDARD, meta, SoundManager.disabled(), GameSettings.inMemory(), false);
        Player p = world.player();
        assertTrue(p.hasVitalityCapstone());
        assertTrue(p.hasMasteryCapstone());
        assertTrue(p.hasArmorCapstone());
        assertEquals(30, world.runGold());

        // Ember Ruins +10% Crit, Shadow Reaper 20% base, Mastery Lv5 +10%, Precision Lv5 +20% = 60% base crit
        assertEquals(0.60f, p.baseCritChance(), 0.005f);
        for (int i = 0; i < 90; i++) {
            world.frenzy().onKill(false);
        }
        assertEquals(0.72f, p.effectiveCritChance(world.frenzy()), 0.005f,
                "S-Rank Frenzy should add +12% Crit Chance");

        // Armor Capstone Thorns Nova damages attackers
        Enemy attacker = world.enemyFactory().create(EnemyType.IRON_SENTINEL, p.x() + 28f, p.y(), 2f);
        int attackerHp = attacker.hp();
        world.spawnEnemy(attacker);
        world.damagePlayer(p, 20);
        assertTrue(attacker.hp() < attackerHp, "Armor Capstone Thorns Nova should damage nearby foes on hit");
    }
}
