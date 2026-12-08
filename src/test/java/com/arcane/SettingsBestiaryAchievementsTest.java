package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.Camera;
import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.HeroSkin;
import com.arcane.fx.ScreenShake;
import com.arcane.system.Achievement;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v3.0 Settings persistence, RunStats chart sorting, Bestiary kills, Achievements, Skins & Shadow Reaper. */
final class SettingsBestiaryAchievementsTest {
    @Test
    void settingsPersistAndControlShakeAndSoundVolumes(@TempDir Path dir) {
        Path file = dir.resolve("settings.properties");
        GameSettings s1 = new GameSettings(file);
        s1.setSfxVolume(40);
        s1.setBgmVolume(25);
        s1.toggleScreenShake();
        s1.toggleDamageNumbers();

        GameSettings s2 = new GameSettings(file);
        assertEquals(40, s2.sfxVolume());
        assertEquals(25, s2.bgmVolume());
        assertFalse(s2.screenShake());
        assertFalse(s2.showDamageNumbers());

        // Disabled ScreenShake produces zero camera offset
        GameConfig cfg = GameConfig.loadDefault();
        ScreenShake shake = new ScreenShake(cfg);
        shake.setEnabled(false);
        shake.addTrauma(1.0f);
        Camera cam = new Camera(1280, 720);
        float baseLeft = cam.left();
        float baseTop = cam.top();
        shake.update(0.016f, cam, new Rng(1L));
        assertEquals(baseLeft, cam.left(), 0.001f);
        assertEquals(baseTop, cam.top(), 0.001f);

        // SoundManager clamps volume 0..100
        SoundManager sound = SoundManager.disabled();
        sound.setSfxVolume(150);
        sound.setBgmVolume(-20);
        assertEquals(100, sound.sfxVolume());
        assertEquals(0, sound.bgmVolume());
    }

    @Test
    void achievementsBestiaryAndShadowReaperPersistAcrossSessions(@TempDir Path dir) {
        Path metaPath = dir.resolve("meta.properties");
        MetaProgression m1 = new MetaProgression(metaPath);

        assertFalse(m1.isClassUnlocked(CharacterClass.SHADOW_REAPER));
        assertFalse(m1.isSkinUnlocked(HeroSkin.SHADOW_ROBE));

        assertTrue(m1.unlockAchievement(Achievement.FIRST_BLOOD));
        assertFalse(m1.unlockAchievement(Achievement.FIRST_BLOOD), "Duplicate unlock should return false");
        assertTrue(m1.isSkinUnlocked(HeroSkin.SHADOW_ROBE));

        assertTrue(m1.unlockAchievement(Achievement.NIGHTMARE_SURVIVOR));
        assertTrue(m1.isClassUnlocked(CharacterClass.SHADOW_REAPER));

        m1.selectSkin(HeroSkin.SHADOW_ROBE);
        m1.selectClass(CharacterClass.SHADOW_REAPER);
        m1.recordEnemyKill(EnemyType.CRIMSON_LICH);
        m1.recordEnemyKill(EnemyType.CRIMSON_LICH);
        m1.save();

        MetaProgression m2 = new MetaProgression(metaPath);
        assertTrue(m2.isAchievementUnlocked(Achievement.FIRST_BLOOD));
        assertTrue(m2.isAchievementUnlocked(Achievement.NIGHTMARE_SURVIVOR));
        assertTrue(m2.isClassUnlocked(CharacterClass.SHADOW_REAPER));
        assertEquals(HeroSkin.SHADOW_ROBE, m2.selectedSkin());
        assertEquals(CharacterClass.SHADOW_REAPER, m2.selectedClass());
        assertEquals(2, m2.bestiaryKills(EnemyType.CRIMSON_LICH));
    }

    @Test
    void runStatsSortsDescendingAndShadowReaperUltimateHealsAndSlices() {
        RunStats stats = new RunStats();
        stats.recordDamage("frost_nova", 400);
        stats.recordDamage("astral_oblivion", 2500);
        stats.recordDamage("magic_bolt", 900);
        assertEquals(3800L, stats.totalDamage());
        var rows = stats.sortedBreakdown();
        assertEquals("astral_oblivion", rows.get(0).getKey());
        assertEquals("magic_bolt", rows.get(1).getKey());
        assertEquals("frost_nova", rows.get(2).getKey());

        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 909L, CharacterClass.SHADOW_REAPER, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), false);

        world.damagePlayer(30);
        int woundedHp = world.player().hp();
        Enemy foe = world.enemyFactory().create(EnemyType.IRON_SENTINEL,
                world.player().x() + 140f, world.player().y(), 4f);
        int foeHp = foe.hp();
        world.spawnEnemy(foe);

        // Fill frenzy fury bar to 100% and fire Shadow Reaper Eclipse Slash
        for (int i = 0; i < 40; i++) {
            world.frenzy().onKill(true);
        }
        assertTrue(world.triggerClassUltimate());
        assertTrue(foe.hp() < foeHp, "Shadow Reaper Ultimate should slash enemies within 340px");
        assertTrue(world.player().hp() > woundedHp, "Shadow Reaper Ultimate should heal 15% max HP");
        assertTrue(world.runStats().damageFor("ultimate") > 0);
    }
}
