package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.CrimsonLich;
import com.arcane.entity.enemy.EliteAffix;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.status.BurnEffect;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.fx.ArenaTheme;
import com.arcane.render.SwingGraphicsRenderer;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.I18n;
import com.arcane.system.Language;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunConsumable;
import com.arcane.system.StarterCharm;
import com.arcane.system.WeatherEvent;
import com.arcane.weapon.AstralOblivion;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.FrostNova;
import com.arcane.weapon.GlacialMaelstrom;
import com.arcane.weapon.InfernoMeteor;
import com.arcane.weapon.SolarEclipse;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression & chaos stress tests verifying zero runtime crashes across:
 * 1. Phoenix Revival Capstone Wrath HUD formatting in EN & VI (previously IllegalFormatConversionException)
 * 2. Storm Caller Ultimate + Frost Nova Ice Shatter + VolatileWisp chain reactions (previously IndexOutOfBoundsException)
 * 3. Full chaotic combat + weather + bosses + legendary weapons + full frame rendering.
 */
final class StabilityCrashTest {
    @Test
    void phoenixWrathHudRendersCleanlyInBothLanguages() {
        GameConfig cfg = GameConfig.loadDefault();
        MetaProgression meta = MetaProgression.inMemory();
        meta.addGold(50000);
        for (MetaProgression.MetaStat st : MetaProgression.MetaStat.values()) {
            while (meta.upgradeCost(st, cfg) > 0) {
                meta.buyUpgrade(st, cfg);
            }
        }

        World world = new World(cfg, 9001L, CharacterClass.ARCANIST, ArenaTheme.EMBER_RUINS,
                DifficultyMode.NIGHTMARE, meta, SoundManager.disabled(), GameSettings.inMemory(), false);
        // Trigger lethal hit -> Phoenix Revival + 10s Phoenix Wrath buff
        world.damagePlayer(world.player(), 9999);
        assertTrue(world.player().phoenixBuffTimer() > 0f);

        SwingGraphicsRenderer renderer = new SwingGraphicsRenderer();
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            for (Language lang : Language.values()) {
                I18n.setLanguage(lang);
                assertDoesNotThrow(() -> {
                    renderer.renderWorld(world, g);
                    renderer.renderHud(world, 1280, 720, 60, false, g);
                }, "Rendering HUD during Phoenix Wrath must never throw in " + lang);
            }
        } finally {
            g.dispose();
            I18n.setLanguage(Language.EN);
        }
    }

    @Test
    void stormCallerUltimateWithFrozenIceShatterAndWispsNeverThrows() {
        GameConfig cfg = GameConfig.loadDefault();
        MetaProgression meta = MetaProgression.inMemory();
        meta.addGold(50000);
        for (MetaProgression.MetaStat st : MetaProgression.MetaStat.values()) {
            while (meta.upgradeCost(st, cfg) > 0) {
                meta.buyUpgrade(st, cfg);
            }
        }
        meta.buyOrToggleCharm(StarterCharm.FROSTHEART_SEAL, cfg);

        World world = new World(cfg, 9002L, CharacterClass.STORM_CALLER, ArenaTheme.FROZEN_CRYPT,
                DifficultyMode.STANDARD, meta, SoundManager.disabled(), GameSettings.inMemory(), false);
        Player p = world.player();
        FrostNova fn = new FrostNova(cfg);
        fn.setStateForRestore(5, true);
        p.addWeapon(fn);
        p.addWeapon(new InfernoMeteor(cfg));
        p.addWeapon(new ChainLightning(cfg));

        // Surround with 36 Frozen + Burning enemies + VolatileWisps + Explosive Elites
        for (int i = 0; i < 36; i++) {
            double a = (i / 36.0) * Math.PI * 2.0;
            float dist = 55f + (i % 4) * 35f;
            EnemyType type = (i % 4 == 0) ? EnemyType.VOLATILE_WISP : EnemyType.SLIME;
            Enemy e = world.enemyFactory().create(type,
                    p.x() + (float) Math.cos(a) * dist,
                    p.y() + (float) Math.sin(a) * dist, 0.35f);
            if (i % 9 == 0) {
                e.makeElite(1.0f, 1.0f, EliteAffix.EXPLOSIVE);
            }
            e.applyStatus(new FreezeEffect(3.0f));
            e.applyStatus(new BurnEffect(3.0f, 0.4f, 4));
            world.spawnEnemy(e);
        }

        world.frenzy().addFury(100f);
        assertDoesNotThrow(() -> {
            assertTrue(world.triggerClassUltimate());
            world.damagePlayer(p, 15);
            for (int i = 0; i < 60; i++) {
                world.update(1f / 60f);
            }
        });
    }

    @Test
    void fullChaosStressSimulationWithAllSystemsAndRenderingDoesNotCrash() {
        GameConfig cfg = GameConfig.loadDefault();
        MetaProgression meta = MetaProgression.inMemory();
        meta.addGold(80000);
        for (MetaProgression.MetaStat st : MetaProgression.MetaStat.values()) {
            while (meta.upgradeCost(st, cfg) > 0) {
                meta.buyUpgrade(st, cfg);
            }
        }
        for (RunConsumable item : RunConsumable.values()) {
            meta.buyConsumable(item, cfg);
        }
        meta.buyOrToggleCharm(StarterCharm.STORM_BATTERY, cfg);

        World world = new World(cfg, 9003L, CharacterClass.SHADOW_REAPER, ArenaTheme.EMBER_RUINS,
                DifficultyMode.NIGHTMARE, meta, SoundManager.disabled(), GameSettings.inMemory(), true);
        Player p = world.player();
        p.addWeapon(new AstralOblivion(cfg));
        p.addWeapon(new GlacialMaelstrom(cfg));
        p.addWeapon(new SolarEclipse(cfg));

        world.spawnTreasureGoblin();
        world.spawnBlackMarketMerchant();
        world.startWeatherEvent(WeatherEvent.BLOOD_METEOR_STORM);
        world.spawnMiniBoss((CrimsonLich) world.enemyFactory().create(
                EnemyType.CRIMSON_LICH, p.x() + 260f, p.y(), 1.5f));
        world.spawnBoss((BossGolem) world.enemyFactory().create(
                EnemyType.BOSS_GOLEM, p.x() - 260f, p.y(), 1.5f));

        SwingGraphicsRenderer renderer = new SwingGraphicsRenderer();
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            assertDoesNotThrow(() -> {
                for (int frame = 0; frame < 600; frame++) {
                    if (frame % 120 == 0) {
                        p.setMoveInput(1f, 0.5f);
                        p.tryDash();
                        world.frenzy().addFury(100f);
                        world.triggerClassUltimate();
                    }
                    if (frame == 300) {
                        world.startWeatherEvent(WeatherEvent.GOLDEN_OVERDRIVE);
                    }
                    if (world.isGameOver() || world.isVictory()) {
                        break;
                    }
                    world.update(1f / 60f);
                    if (frame % 15 == 0) {
                        renderer.renderWorld(world, g);
                        renderer.renderHud(world, 1280, 720, 60, false, g);
                    }
                }
            });
        } finally {
            g.dispose();
        }
    }
}
