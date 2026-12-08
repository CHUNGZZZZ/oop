package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.DifficultyMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveRestoreTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void mementoSnapshotRoundTripsClassThemeStatsWeaponsAndPassives(@TempDir Path tmp) {
        Path saveFile = tmp.resolve("save.properties");
        com.arcane.system.SaveManager saves = new com.arcane.system.SaveManager(saveFile);

        World orig = new World(cfg, 888L, CharacterClass.STORM_CALLER, ArenaTheme.EMBER_RUINS,
                DifficultyMode.NIGHTMARE,
                com.arcane.system.MetaProgression.inMemory(), com.arcane.audio.SoundManager.disabled());
        orig.setElapsedTime(123.5f);
        orig.addRunGold(42);
        orig.player().recordPassive("stat_magnet");
        var chain = orig.player().findWeapon("chain_lightning");
        chain.evolve();
        orig.player().addWeapon(new com.arcane.weapon.OrbitBlades(cfg));
        orig.collectXp(15); // pushes past level 1 (9 xp) -> level 2 with 6 xp

        com.arcane.system.RunSnapshot snap = orig.createSnapshot();
        saves.save(snap);
        assertTrue(saves.hasSave());

        com.arcane.system.RunSnapshot loaded = saves.load();
        assertNotNull(loaded);

        World restored = new World(cfg, loaded.seed(), loaded.characterClass(), loaded.arenaTheme(),
                loaded.difficulty(),
                com.arcane.system.MetaProgression.inMemory(), com.arcane.audio.SoundManager.disabled());
        restored.restoreSnapshot(loaded);

        assertEquals(CharacterClass.STORM_CALLER, restored.player().characterClass());
        assertEquals(ArenaTheme.EMBER_RUINS, restored.theme());
        assertEquals(DifficultyMode.NIGHTMARE, restored.difficulty());
        assertEquals(123.5f, restored.elapsedTime(), 0.05f);
        assertEquals(42, restored.runGold());
        assertEquals(2, restored.experience().level());
        assertEquals(6, restored.experience().xp());
        assertTrue(restored.player().hasPassive("stat_magnet"));
        assertTrue(restored.player().findWeapon("chain_lightning").isEvolved());
        assertNotNull(restored.player().findWeapon("orbit_blades"));

        saves.clear();
        assertFalse(saves.hasSave());
    }
}
