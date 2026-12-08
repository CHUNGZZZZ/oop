package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.Game;
import com.arcane.core.GameConfig;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.entity.BlackMarketMerchant;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.GroundZone;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.enemy.TreasureGoblin;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.HeroSkin;
import com.arcane.render.SwingGraphicsRenderer;
import com.arcane.system.Achievement;
import com.arcane.system.GameSettings;
import com.arcane.system.Language;
import com.arcane.system.MerchantDeal;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunSnapshot;
import com.arcane.system.SaveManager;
import com.arcane.system.ScoreManager;
import com.arcane.system.WeatherEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v4.0 Treasure Goblin, Black Market Deals, Weather Events & Full Progress Reset. */
final class EventsAndResetTest {
    @Test
    void treasureGoblinDropsGoldWithoutPollutingBestiaryAndEscapesAtZeroTimer() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 1101L);

        TreasureGoblin gob = world.spawnTreasureGoblin();
        int killsBefore = world.kills();
        int goldBefore = world.runGold();
        gob.takeDamage(99999);
        assertTrue(world.runGold() > goldBefore);
        assertEquals(killsBefore + 1, world.kills());
        assertEquals(0, world.meta().bestiaryKills(EnemyType.SLIME),
                "Treasure Goblin kill must not pollute Slime Bestiary count");

        TreasureGoblin runner = world.spawnTreasureGoblin();
        for (int i = 0; i < Math.round(cfg.f("goblin.lifetime") * 60f) + 30; i++) {
            runner.update(1f / 60f, world);
        }
        assertTrue(runner.hasEscaped());
        assertFalse(runner.isAlive());
    }

    @Test
    void blackMarketDealsAcceptGoldAndBloodPacts() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 1102L);
        BlackMarketMerchant peddler = world.spawnBlackMarketMerchant();
        peddler.collect(world);

        List<MerchantDeal> deals = world.consumePendingMerchantDeals();
        assertNotNull(deals);
        assertEquals(3, deals.size());

        // Insufficient gold blocks gold deal, but Blood Pact succeeds at cost of 25% HP
        assertFalse(deals.get(0).purchase(world));
        world.addRunGold(50);
        assertTrue(deals.get(0).purchase(world));
        assertTrue(deals.get(0).isSold());

        int hpBefore = world.player().hp();
        MerchantDeal pact = deals.get(2);
        assertTrue(pact.isBloodPact());
        assertTrue(pact.purchase(world));
        assertTrue(world.player().hp() < hpBefore);
        assertTrue(pact.isSold());
    }

    @Test
    void weatherEventsBoostOverdriveAndMeteorsDamageAll() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 1103L);
        world.startWeatherEvent(WeatherEvent.GOLDEN_OVERDRIVE);
        assertEquals(WeatherEvent.GOLDEN_OVERDRIVE, world.activeWeather());
        assertEquals(1.50f, world.weatherWeaponSpeedMultiplier(), 0.001f);
        assertEquals(2.00f, world.weatherGoldMultiplier(), 0.001f);

        // Enemy meteor hazard with hurtsEnemies=true blasts nearby enemies too
        Enemy foe = world.enemyFactory().create(EnemyType.IRON_SENTINEL,
                world.player().x() + 300f, world.player().y(), 2f);
        int foeHp = foe.hp();
        world.spawnEnemy(foe);
        GroundZone meteor = new GroundZone(GroundZone.Kind.RED_HAZARD, foe.x(), foe.y(),
                78f, 26, 0.2f, "other", true);
        world.addGroundZone(meteor);
        for (int i = 0; i < 20; i++) {
            world.update(1f / 60f);
        }
        assertTrue(foe.hp() < foeHp, "Blood Meteor Storm hazard should blast enemies inside impact circle");
    }

    @Test
    void fullResetClearsAllProgressionRecordsAndSavesWhileKeepingLanguage(@TempDir Path dir) {
        GameConfig cfg = GameConfig.loadDefault();
        Path metaFile = dir.resolve("meta.properties");
        Path scoreFile = dir.resolve("scores.properties");
        Path saveFile = dir.resolve("save.properties");

        MetaProgression meta = new MetaProgression(metaFile);
        ScoreManager scores = new ScoreManager(scoreFile);
        SaveManager saves = new SaveManager(saveFile);
        meta.selectLanguage(Language.EN);
        meta.addGold(5000);
        meta.buyUpgrade(MetaProgression.MetaStat.VITALITY, cfg);
        meta.unlockTheme(ArenaTheme.FROZEN_CRYPT, cfg);
        meta.unlockAchievement(Achievement.NIGHTMARE_SURVIVOR);
        meta.selectSkin(HeroSkin.DEFAULT);
        meta.recordEnemyKill(EnemyType.BOSS_GOLEM);
        scores.recordRun(305f, 400, 12, true);
        saves.save(new RunSnapshot(1L, CharacterClass.ARCANIST, ArenaTheme.FROZEN_CRYPT,
                com.arcane.system.DifficultyMode.STANDARD, 50f, 10, 15, false,
                1500f, 1500f, 100, 100, 220f, 110f, 1f, 3, 2, List.of(), List.of()));

        Game game = new Game(cfg, scores, meta, saves, SoundManager.disabled(),
                GameSettings.inMemory(), new InputHandler(), new SwingGraphicsRenderer());
        game.resetAllProgress();

        // Reload everything from disk to prove wipe was persisted!
        MetaProgression reloadedMeta = new MetaProgression(metaFile);
        ScoreManager reloadedScores = new ScoreManager(scoreFile);
        SaveManager reloadedSaves = new SaveManager(saveFile);

        assertEquals(0, reloadedMeta.gold());
        assertEquals(0, reloadedMeta.level(MetaProgression.MetaStat.VITALITY));
        assertFalse(reloadedMeta.isThemeUnlocked(ArenaTheme.FROZEN_CRYPT));
        assertFalse(reloadedMeta.isClassUnlocked(CharacterClass.SHADOW_REAPER));
        assertTrue(reloadedMeta.unlockedAchievements().isEmpty());
        assertEquals(0, reloadedMeta.bestiaryKills(EnemyType.BOSS_GOLEM));
        assertEquals(Language.EN, reloadedMeta.selectedLanguage(), "Language preference is preserved on reset");
        assertEquals(0f, reloadedScores.bestTime(), 0.001f);
        assertEquals(0, reloadedScores.victories());
        assertFalse(reloadedSaves.hasSave());
    }
}
