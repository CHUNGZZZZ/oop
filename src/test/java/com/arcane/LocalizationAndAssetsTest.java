package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.Game;
import com.arcane.core.GameConfig;
import com.arcane.core.InputHandler;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.EnemySpriteBank;
import com.arcane.fx.FxSpriteBank;
import com.arcane.system.DifficultyMode;
import com.arcane.system.I18n;
import com.arcane.system.Language;
import com.arcane.system.MetaProgression;
import com.arcane.system.SaveManager;
import com.arcane.system.ScoreManager;
import com.arcane.weapon.FrostNova;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.event.KeyEvent;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalizationAndAssetsTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @AfterEach
    void restoreDefaultLanguage() {
        I18n.setLanguage(Language.EN);
    }

    @Test
    void heroSpriteSheetsAndPortraitsLoadForAllStarterClasses() {
        for (CharacterClass cls : CharacterClass.values()) {
            assertTrue(CharacterSpriteBank.hasSprites(cls), "Missing spritesheet for " + cls);
            assertNotNull(CharacterSpriteBank.portrait(cls));
            assertEquals(48, CharacterSpriteBank.portrait(cls).getWidth());
            assertEquals(48, CharacterSpriteBank.portrait(cls).getHeight());

            for (int f = 0; f < CharacterSpriteBank.FRAME_COUNT; f++) {
                assertNotNull(CharacterSpriteBank.frame(cls, f));
                assertNotNull(CharacterSpriteBank.ghostFrame(cls, f));
            }
        }
        int idleIdx = CharacterSpriteBank.frameIndex(false, 0.25f);
        int walkIdx = CharacterSpriteBank.frameIndex(true, 0.25f);
        assertTrue(idleIdx >= 0 && idleIdx <= 3);
        assertTrue(walkIdx >= 4 && walkIdx <= 7);

        for (EnemyType type : EnemyType.values()) {
            assertTrue(EnemySpriteBank.hasSprites(type), "Missing spritesheet for " + type);
            assertNotNull(EnemySpriteBank.frame(type, 0f, false));
            assertNotNull(EnemySpriteBank.frame(type, 0.2f, true));
        }
        assertNotNull(EnemySpriteBank.eliteCrown());

        for (FxSpriteBank.Sheet sheet : FxSpriteBank.Sheet.values()) {
            assertTrue(FxSpriteBank.has(sheet), "Missing FX spritesheet " + sheet);
            for (int f = 0; f < FxSpriteBank.FRAME_COUNT; f++) {
                assertNotNull(FxSpriteBank.frameByIndex(sheet, f));
            }
        }
    }

    @Test
    void i18nSwitchesCleanlyBetweenEnglishAndVietnamese() {
        I18n.setLanguage(Language.EN);
        assertEquals("Arcanist", CharacterClass.ARCANIST.displayName());
        assertEquals("Nightmare", DifficultyMode.NIGHTMARE.displayName());
        assertEquals("Frost Nova", new FrostNova(cfg).name());

        I18n.setLanguage(Language.VI);
        assertEquals("Pháp Sư Huyền Bí", CharacterClass.ARCANIST.displayName());
        assertEquals("Ác Mộng", DifficultyMode.NIGHTMARE.displayName());
        assertEquals("Xung Băng Giá", new FrostNova(cfg).name());
        assertNotEquals("menu.title", I18n.t("menu.start"));
    }

    @Test
    void menuKeyLTogglesLanguageAndPersistsToMetaFile(@TempDir Path tmp) {
        Path metaFile = tmp.resolve("meta.properties");
        MetaProgression meta = new MetaProgression(metaFile);
        assertEquals(Language.VI, meta.selectedLanguage());

        InputHandler input = new InputHandler();
        Game game = new Game(cfg, new ScoreManager(tmp.resolve("scores.properties")),
                meta, SaveManager.inMemory(), SoundManager.disabled(), input);
        assertEquals(Language.VI, I18n.language());

        input.setDown(KeyEvent.VK_L, true);
        game.update(1f / 60f);
        input.setDown(KeyEvent.VK_L, false);

        assertEquals(Language.EN, meta.selectedLanguage());
        assertEquals(Language.EN, I18n.language());

        MetaProgression reloaded = new MetaProgression(metaFile);
        assertEquals(Language.EN, reloaded.selectedLanguage());
    }
}
