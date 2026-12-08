package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.core.World;
import com.arcane.entity.FusionCore;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.upgrade.FusionRecipe;
import com.arcane.upgrade.Upgrade;
import com.arcane.upgrade.UpgradePool;
import com.arcane.upgrade.WeaponFusion;
import com.arcane.weapon.AstralOblivion;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.FrostNova;
import com.arcane.weapon.GlacialMaelstrom;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.OrbitBlades;
import com.arcane.weapon.SolarEclipse;
import com.arcane.weapon.Weapon;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v3.0 Weapon Fusion recipes, FusionCore drops, slot freeing, and all 3 Legendary weapons. */
final class FusionAndLegendaryTest {
    @Test
    void fusionRequiresBothEvolvedAndCoreAndFreesSlot() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 101L);
        Player p = world.player();

        MagicBolt bolt = (MagicBolt) p.findWeapon("magic_bolt");
        ChainLightning lightning = new ChainLightning(cfg);
        p.addWeapon(lightning);
        OrbitBlades blades = new OrbitBlades(cfg);
        p.addWeapon(blades);

        assertEquals(3, p.weapons().size());
        assertFalse(FusionRecipe.ASTRAL_OBLIVION.canFuse(p), "Unevolved weapons cannot fuse");

        bolt.setStateForRestore(5, true);
        lightning.setStateForRestore(5, true);
        assertFalse(FusionRecipe.ASTRAL_OBLIVION.canFuse(p), "Requires Fusion Core");

        // Collect a FusionCore pickup
        FusionCore core = new FusionCore(p.x(), p.y(), 14f);
        core.collect(world);
        assertEquals(1, p.fusionCores());
        assertTrue(FusionRecipe.ASTRAL_OBLIVION.canFuse(p));

        // UpgradePool prioritizes eligible WeaponFusion at index 0
        UpgradePool pool = new UpgradePool(cfg);
        List<Upgrade> rolled = pool.roll(p, new Rng(7L));
        assertFalse(rolled.isEmpty());
        assertInstanceOf(WeaponFusion.class, rolled.get(0));

        // Applying fusion consumes core, removes 2 evolved weapons, equips Astral Oblivion (frees 1 slot!)
        rolled.get(0).apply(p);
        assertEquals(0, p.fusionCores());
        assertEquals(1, p.fusionsCrafted());
        assertEquals(2, p.weapons().size(), "Replacing 2 weapons with 1 Legendary frees 1 slot");
        assertNull(p.findWeapon("magic_bolt"));
        assertNull(p.findWeapon("chain_lightning"));
        Weapon fused = p.findWeapon("astral_oblivion");
        assertNotNull(fused);
        assertTrue(fused.isLegendary());
        assertTrue(fused.isEvolved());
    }

    @Test
    void legendaryWeaponsDealAttributedDamage() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 202L);
        Player p = world.player();
        p.removeWeapon("magic_bolt");
        p.addWeapon(new AstralOblivion(cfg));
        p.addWeapon(new GlacialMaelstrom(cfg));
        p.addWeapon(new SolarEclipse(cfg));

        for (int i = 0; i < 6; i++) {
            double a = (i / 6.0) * Math.PI * 2.0;
            Enemy e = world.enemyFactory().create(EnemyType.IRON_SENTINEL,
                    p.x() + (float) Math.cos(a) * 110f,
                    p.y() + (float) Math.sin(a) * 110f, 3.0f);
            world.spawnEnemy(e);
        }

        for (int f = 0; f < 140; f++) {
            world.update(1f / 60f);
        }

        assertTrue(world.runStats().damageFor("astral_oblivion") > 0, "Astral Oblivion should deal damage");
        assertTrue(world.runStats().damageFor("glacial_maelstrom") > 0, "Glacial Maelstrom should deal damage");
        assertTrue(world.runStats().damageFor("solar_eclipse") > 0, "Solar Eclipse should deal damage");
        assertTrue(world.runStats().totalDamage() > 0);
    }

    @Test
    void glacialMaelstromTriggersIceShatterOnFrozenKill() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 303L);
        Player p = world.player();
        p.removeWeapon("magic_bolt");
        p.addWeapon(new GlacialMaelstrom(cfg));

        Enemy frozenTarget = world.enemyFactory().create(EnemyType.SLIME, p.x() + 90f, p.y(), 1f);
        Enemy neighbor = world.enemyFactory().create(EnemyType.IRON_SENTINEL, p.x() + 125f, p.y(), 2f);
        int neighborInitialHp = neighbor.hp();
        world.spawnEnemy(frozenTarget);
        world.spawnEnemy(neighbor);

        frozenTarget.applyStatus(new com.arcane.entity.status.FreezeEffect(3f));
        frozenTarget.takeDamage(9999);

        assertTrue(neighbor.hp() < neighborInitialHp, "Killing a frozen enemy with GlacialMaelstrom should shatter nearby enemies");
        assertTrue(world.runStats().damageFor("glacial_maelstrom") > 0);
    }
}
