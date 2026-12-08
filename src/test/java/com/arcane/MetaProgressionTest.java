package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.MetaProgression;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetaProgressionTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void purchasesRespectGoldBalanceMaxLevelAndPersistAcrossReload(@TempDir Path tmp) {
        Path file = tmp.resolve("meta.properties");
        MetaProgression meta = new MetaProgression(file);

        // Insufficient gold initially
        assertFalse(meta.buyUpgrade(MetaProgression.MetaStat.VITALITY, cfg));
        assertFalse(meta.unlockTheme(ArenaTheme.FROZEN_CRYPT, cfg));

        meta.addGold(500);
        int firstCost = meta.upgradeCost(MetaProgression.MetaStat.VITALITY, cfg);
        assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.VITALITY, cfg));
        assertEquals(1, meta.level(MetaProgression.MetaStat.VITALITY));
        assertEquals(500 - firstCost, meta.gold());

        assertTrue(meta.unlockTheme(ArenaTheme.FROZEN_CRYPT, cfg));
        assertTrue(meta.isThemeUnlocked(ArenaTheme.FROZEN_CRYPT));
        assertEquals(ArenaTheme.FROZEN_CRYPT, meta.selectedTheme());

        // Reload from disk and verify state survives
        MetaProgression reloaded = new MetaProgression(file);
        assertEquals(1, reloaded.level(MetaProgression.MetaStat.VITALITY));
        assertTrue(reloaded.isThemeUnlocked(ArenaTheme.FROZEN_CRYPT));
        assertEquals(ArenaTheme.FROZEN_CRYPT, reloaded.selectedTheme());

        // Cap enforcement
        reloaded.addGold(5000);
        int maxLv = cfg.i("meta.max_level");
        while (reloaded.level(MetaProgression.MetaStat.HASTE) < maxLv) {
            assertTrue(reloaded.buyUpgrade(MetaProgression.MetaStat.HASTE, cfg));
        }
        assertEquals(-1, reloaded.upgradeCost(MetaProgression.MetaStat.HASTE, cfg));
        assertFalse(reloaded.buyUpgrade(MetaProgression.MetaStat.HASTE, cfg));
    }
}
