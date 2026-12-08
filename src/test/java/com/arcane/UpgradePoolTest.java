package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.entity.Player;
import com.arcane.upgrade.Upgrade;
import com.arcane.upgrade.UpgradePool;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.OrbitBlades;
import com.arcane.weapon.RunicChakram;
import com.arcane.weapon.Weapon;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class UpgradePoolTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void rollsThreeDistinctCardsDeterministicallyForSameSeed() {
        UpgradePool pool = new UpgradePool(cfg);
        Player p1 = new Player(cfg, 500, 500);
        p1.addWeapon(new MagicBolt(cfg));

        Player p2 = new Player(cfg, 500, 500);
        p2.addWeapon(new MagicBolt(cfg));

        List<Upgrade> roll1 = pool.roll(p1, new Rng(12345L));
        List<Upgrade> roll2 = pool.roll(p2, new Rng(12345L));

        assertEquals(3, roll1.size());
        assertEquals(3, roll2.size());

        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            assertEquals(roll1.get(i).id(), roll2.get(i).id());
            ids.add(roll1.get(i).id());
        }
        assertEquals(3, ids.size());
    }

    @Test
    void excludesMaxedWeaponsFromPool() {
        UpgradePool pool = new UpgradePool(cfg);
        Player player = new Player(cfg, 500, 500);
        Weapon bolt = new MagicBolt(cfg);
        Weapon blades = new OrbitBlades(cfg);
        Weapon chain = new ChainLightning(cfg);
        Weapon chakram = new RunicChakram(cfg);
        maxOut(bolt);
        maxOut(blades);
        maxOut(chain);
        maxOut(chakram);
        player.addWeapon(bolt);
        player.addWeapon(blades);
        player.addWeapon(chain);
        player.addWeapon(chakram);

        // With 4 weapon slots full & maxed, neither level-ups nor new weapon unlocks appear
        List<Upgrade> all = pool.roll(player, new Rng(99L), 20);
        for (Upgrade u : all) {
            assertFalse(u.id().startsWith("levelup_"), "Maxed weapon should not appear: " + u.id());
            assertFalse(u.id().startsWith("unlock_"), "Slot cap (4) should block new weapon unlocks: " + u.id());
        }
    }

    private static void maxOut(Weapon w) {
        while (!w.isMaxLevel()) {
            w.levelUp();
        }
    }
}
