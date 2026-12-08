package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.system.ExperienceSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExperienceSystemTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void levelThresholdFollowsFivePlusFourN() {
        ExperienceSystem xp = new ExperienceSystem(cfg);
        assertEquals(9, xp.xpForLevel(1));
        assertEquals(13, xp.xpForLevel(2));
        assertEquals(17, xp.xpForLevel(3));
        assertEquals(25, xp.xpForLevel(5));
    }

    @Test
    void overflowCarriesAcrossSingleAndMultipleLevels() {
        ExperienceSystem xp = new ExperienceSystem(cfg);

        // Level 1 needs 9, Level 2 needs 13 (total 22). Adding 25 yields Level 3 with 3 overflow.
        int gained = xp.addXp(25);
        assertEquals(2, gained);
        assertEquals(3, xp.level());
        assertEquals(3, xp.xp());
        assertEquals(2, xp.pendingLevelUps());

        assertTrue(xp.consumeLevelUp());
        assertTrue(xp.consumeLevelUp());
        assertFalse(xp.consumeLevelUp());
        assertEquals(0, xp.pendingLevelUps());
    }
}
