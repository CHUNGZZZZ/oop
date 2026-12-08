package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.entity.Player;
import com.arcane.upgrade.StatBoost;
import com.arcane.upgrade.Upgrade;
import com.arcane.upgrade.UpgradePool;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.Weapon;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponEvolutionTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void evolutionOfferedOnlyWhenMaxLevelAndPairedPassiveOwned() {
        UpgradePool pool = new UpgradePool(cfg);
        Player player = new Player(cfg, 500, 500);
        Weapon bolt = new MagicBolt(cfg);
        while (!bolt.isMaxLevel()) {
            bolt.levelUp();
        }
        player.addWeapon(bolt);

        // Without stat_damage passive -> no evolution card
        List<Upgrade> before = pool.roll(player, new Rng(1L), 20);
        assertFalse(before.stream().anyMatch(u -> "evolve_magic_bolt".equals(u.id())));

        // Apply paired passive -> evolution card appears
        new StatBoost("stat_damage", "Empower", "", "PASSIVE", null, p -> p.addDamageFraction(0.15f)).apply(player);
        List<Upgrade> ready = pool.roll(player, new Rng(1L), 20);
        Upgrade evo = ready.stream().filter(u -> "evolve_magic_bolt".equals(u.id())).findFirst().orElse(null);
        assertTrue(evo != null);

        // Apply evolution -> transforms to Void Ray and is not offered again
        evo.apply(player);
        assertTrue(bolt.isEvolved());
        assertEquals("Void Ray", bolt.name());

        List<Upgrade> after = pool.roll(player, new Rng(1L), 20);
        assertFalse(after.stream().anyMatch(u -> "evolve_magic_bolt".equals(u.id())));
    }
}
