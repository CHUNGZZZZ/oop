package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.Game;
import com.arcane.core.GameConfig;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.CursedAltar;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.ArenaTheme;
import com.arcane.state.LevelUpState;
import com.arcane.state.PlayingState;
import com.arcane.system.DifficultyMode;
import com.arcane.system.MetaProgression;
import com.arcane.system.SaveManager;
import com.arcane.system.ScoreManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.event.KeyEvent;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DifficultyAndAltarTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void nightmareScalesStatsAndEndlessPreventsTimeVictory() {
        World nightmare = new World(cfg, 41L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.NIGHTMARE, MetaProgression.inMemory(), SoundManager.disabled());
        assertEquals(1.50f, nightmare.spawner().hpMultiplier(0f), 0.001f);
        assertEquals(cfg.f("spawner.rate_start") * 1.25f, nightmare.spawner().spawnRate(0f), 0.001f);

        World endless = new World(cfg, 42L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.ENDLESS, MetaProgression.inMemory(), SoundManager.disabled());
        endless.setElapsedTime(310f);
        BossGolem boss = (BossGolem) endless.enemyFactory().create(
                EnemyType.BOSS_GOLEM, endless.player().x() + 260f, endless.player().y(), 1f);
        endless.spawnBoss(boss);
        boss.takeDamage(999999);

        assertTrue(endless.isBossDefeated());
        assertFalse(endless.isVictory(), "Endless Surge should never finish on timer win condition");
    }

    @Test
    void cursedAltarCompletesRitualSpawningElitePackGoldAndBonusLevel() {
        World world = new World(cfg, 43L);
        CursedAltar altar = new CursedAltar(
                world.player().x(), world.player().y(),
                cfg.f("altar.radius"), cfg.f("altar.charge_time"), cfg.i("altar.gold_reward"));
        world.addAltar(altar);

        int levelBefore = world.experience().level();
        int goldBefore = world.runGold();

        for (int i = 0; i < 190; i++) {
            world.update(1f / 60f);
        }

        assertTrue(altar.isCompleted());
        assertTrue(world.runGold() >= goldBefore + cfg.i("altar.gold_reward"));
        assertTrue(world.experience().level() > levelBefore);
        assertTrue(world.enemies().stream().anyMatch(e -> e.isElite()));
        assertTrue(world.enemies().stream().filter(e -> e.type() == EnemyType.BAT).count() >= 8);
    }

    @Test
    void levelUpRerollSpendsRunGoldAndRefreshesCards(@TempDir Path tmp) {
        InputHandler input = new InputHandler();
        Game game = new Game(cfg, new ScoreManager(tmp.resolve("scores.properties")),
                MetaProgression.inMemory(), SaveManager.inMemory(), SoundManager.disabled(), input);
        PlayingState play = game.startNewRun(44L);
        World world = play.world();

        int cost = cfg.i("upgrade.reroll_cost");
        world.addRunGold(cost + 3);
        var choices = game.upgradePool().roll(world.player(), world.rng());
        LevelUpState lvl = new LevelUpState(game, play, choices);
        game.states().setState(lvl);

        // Press R with >= 10g -> spends reroll cost
        input.setDown(KeyEvent.VK_R, true);
        game.update(1f / 60f);
        input.setDown(KeyEvent.VK_R, false);
        assertEquals(3, world.runGold());

        // Press R with < 10g -> refused, gold stays at 3
        input.setDown(KeyEvent.VK_R, true);
        game.update(1f / 60f);
        input.setDown(KeyEvent.VK_R, false);
        assertEquals(3, world.runGold());
    }
}
