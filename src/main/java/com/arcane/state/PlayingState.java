package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.fx.Text;
import com.arcane.upgrade.Upgrade;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

/** Active arena gameplay state: movement, Dash, Mute, Pauses, Level-Ups, and run end. */
public final class PlayingState implements GameState {
    private static final Font BANNER_FONT = new Font("SansSerif", Font.BOLD, 28);

    private final Game game;
    private final World world;

    public PlayingState(Game game, World world) {
        this.game = game;
        this.world = world;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_P)) {
            game.showPaused(this);
            return;
        }
        if (in.wasPressed(KeyEvent.VK_V)) {
            game.sound().toggleMute();
        }

        float dx = 0f;
        float dy = 0f;
        if (in.isDown(KeyEvent.VK_A) || in.isDown(KeyEvent.VK_LEFT)) {
            dx -= 1f;
        }
        if (in.isDown(KeyEvent.VK_D) || in.isDown(KeyEvent.VK_RIGHT)) {
            dx += 1f;
        }
        if (in.isDown(KeyEvent.VK_W) || in.isDown(KeyEvent.VK_UP)) {
            dy -= 1f;
        }
        if (in.isDown(KeyEvent.VK_S) || in.isDown(KeyEvent.VK_DOWN)) {
            dy += 1f;
        }
        world.player().setMoveInput(dx, dy);

        if (in.wasPressed(KeyEvent.VK_SPACE) && world.player().tryDash()) {
            game.sound().play(SoundEffect.DASH);
        }
        if (in.wasPressed(KeyEvent.VK_Q)) {
            world.triggerClassUltimate();
        }

        world.update(dt);

        boolean bossActive = world.activeBoss() != null || world.activeMiniBoss() != null;
        game.sound().setBgm(bossActive ? com.arcane.audio.SoundManager.BgmTrack.BOSS
                : com.arcane.audio.SoundManager.BgmTrack.BATTLE);

        if (world.isGameOver()) {
            boolean newBest = finishRun(false);
            game.sound().play(SoundEffect.GAME_OVER);
            game.showGameOver(world, newBest);
            return;
        }
        if (world.isVictory()) {
            boolean newBest = finishRun(true);
            game.sound().play(SoundEffect.VICTORY);
            game.showVictory(world, newBest);
            return;
        }
        if (world.experience().consumeLevelUp()) {
            List<Upgrade> choices = game.upgradePool().roll(world.player(), world.rng());
            if (!choices.isEmpty()) {
                game.showLevelUp(this, choices);
            }
        }
    }

    private boolean finishRun(boolean victory) {
        game.meta().addGold(world.runGold());
        game.saves().clear();
        return game.scores().recordRun(
                world.elapsedTime(), world.kills(), world.experience().level(), victory);
    }

    @Override
    public void render(Graphics2D g) {
        game.renderer().renderWorld(world, g);
        game.renderer().renderHud(world, game.width(), game.height(),
                game.fps(), game.sound().isMuted(), g);

        if (world.bannerTimer() > 0f && world.bannerText() != null) {
            Text.glowCentered(g, world.bannerText(), game.width() / 2f, 128,
                    BANNER_FONT, world.bannerColor(), world.bannerColor());
        }
    }

    public World world() {
        return world;
    }
}
