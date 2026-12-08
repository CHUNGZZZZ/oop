package com.arcane;

import com.arcane.core.Game;
import com.arcane.core.GameConfig;
import com.arcane.core.InputHandler;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.state.GameOverState;
import com.arcane.state.PlayingState;
import com.arcane.state.VictoryState;
import com.arcane.system.ScoreManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunSimulationTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void losingRunTransitionsToGameOverStateAndRecordsScore(@TempDir Path tmp) {
        ScoreManager scores = new ScoreManager(tmp.resolve("scores.properties"));
        Game game = new Game(cfg, scores, new InputHandler());
        PlayingState play = game.startNewRun(11L);

        // Place a Slime directly on the player and step ticks until HP reaches 0
        Enemy slime = play.world().enemyFactory().create(
                EnemyType.SLIME, play.world().player().x(), play.world().player().y(), 1f);
        play.world().spawnEnemy(slime);

        for (int i = 0; i < 6000 && !play.world().isGameOver(); i++) {
            slime.setOnDeath(null); // ensure contact test stays active even if bolt hits
            game.update(1f / 60f);
            if (!(game.states().current() instanceof PlayingState)) {
                break;
            }
            // Keep slime alive & overlapping if magic bolt killed it
            if (!slime.isAlive()) {
                slime = play.world().enemyFactory().create(
                        EnemyType.SLIME, play.world().player().x(), play.world().player().y(), 1f);
                play.world().spawnEnemy(slime);
            }
        }

        assertTrue(play.world().isGameOver());
        assertInstanceOf(GameOverState.class, game.states().current());
        assertTrue(scores.bestTime() > 0f);
        assertEquals(0, scores.victories());
    }

    @Test
    void winningRunTransitionsToVictoryStateAndIncrementsVictories(@TempDir Path tmp) {
        ScoreManager scores = new ScoreManager(tmp.resolve("scores.properties"));
        Game game = new Game(cfg, scores, new InputHandler());
        PlayingState play = game.startNewRun(22L);

        play.world().setElapsedTime(300f);
        BossGolem boss = (BossGolem) play.world().enemyFactory().create(
                EnemyType.BOSS_GOLEM, play.world().player().x() + 250f, play.world().player().y(), 1f);
        play.world().spawnBoss(boss);
        boss.takeDamage(999999);

        game.update(1f / 60f);

        assertTrue(play.world().isVictory());
        assertInstanceOf(VictoryState.class, game.states().current());
        assertEquals(1, scores.victories());
    }
}
