package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.PixelUi;
import com.arcane.system.Achievement;
import com.arcane.system.DifficultyMode;
import com.arcane.system.MerchantDeal;
import com.arcane.upgrade.Upgrade;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

/** Active arena gameplay state: Solo & 2P Local Co-op controls, Dash, Ultimate, Mute, Pause, Level-Up. */
public final class PlayingState implements GameState {
    private static final Font BANNER_FONT = PixelUi.bold(20);
    private static final Font TOAST_FONT = PixelUi.bold(13);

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

        if (world.isCoop()) {
            // Player 1: WASD + SPACE Dash + Q Ultimate
            float dx1 = 0f;
            float dy1 = 0f;
            if (in.isDown(KeyEvent.VK_A)) dx1 -= 1f;
            if (in.isDown(KeyEvent.VK_D)) dx1 += 1f;
            if (in.isDown(KeyEvent.VK_W)) dy1 -= 1f;
            if (in.isDown(KeyEvent.VK_S)) dy1 += 1f;
            world.player().setMoveInput(dx1, dy1);
            if (in.wasPressed(KeyEvent.VK_SPACE) && world.player().tryDash()) {
                game.sound().play(SoundEffect.DASH);
            }
            if (in.wasPressed(KeyEvent.VK_Q)) {
                world.triggerClassUltimate(world.player());
            }

            // Player 2: Arrow Keys + SHIFT Dash + / (or M) Ultimate
            Player p2 = world.player2();
            if (p2 != null) {
                float dx2 = 0f;
                float dy2 = 0f;
                if (in.isDown(KeyEvent.VK_LEFT)) dx2 -= 1f;
                if (in.isDown(KeyEvent.VK_RIGHT)) dx2 += 1f;
                if (in.isDown(KeyEvent.VK_UP)) dy2 -= 1f;
                if (in.isDown(KeyEvent.VK_DOWN)) dy2 += 1f;
                p2.setMoveInput(dx2, dy2);
                if (in.wasPressed(KeyEvent.VK_SHIFT) && p2.tryDash()) {
                    game.sound().play(SoundEffect.DASH);
                }
                if (in.wasPressed(KeyEvent.VK_SLASH) || in.wasPressed(KeyEvent.VK_M)) {
                    world.triggerClassUltimate(p2);
                }
            }
        } else {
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
        }

        if (world.tickHitStop(dt)) {
            return;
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
        List<MerchantDeal> deals = world.consumePendingMerchantDeals();
        if (deals != null && !deals.isEmpty()) {
            game.showMerchant(this, deals);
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
        if (victory && world.difficulty().isBossRush()) {
            world.unlockAchievement(Achievement.BOSS_RUSHER);
        }
        if (victory && world.difficulty() == DifficultyMode.NIGHTMARE) {
            world.unlockAchievement(Achievement.NIGHTMARE_SURVIVOR);
        }
        game.meta().addGold(world.runGold());
        game.meta().save();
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
            int bw = Math.min(game.width() - 80, Math.max(380, world.bannerText().length() * 14 + 44));
            int bx = (game.width() - bw) / 2;
            int by = 104;
            PixelUi.drawPanel(g, bx, by, bw, 38, PixelUi.PANEL_FILL, world.bannerColor(), false);
            PixelUi.drawCentered(g, world.bannerText(), game.width() / 2, by + 25,
                    BANNER_FONT, world.bannerColor());
        }

        if (world.achievementToastTimer() > 0f && world.achievementToastText() != null) {
            String msg = world.achievementToastText();
            int tw = Math.min(game.width() - 40, Math.max(340, msg.length() * 9 + 44));
            int tx = game.width() - tw - 18;
            int ty = game.height() - 62;
            PixelUi.drawPanel(g, tx, ty, tw, 42, PixelUi.PANEL_FILL, PixelUi.GOLD, false);
            PixelUi.drawCentered(g, msg, tx + tw / 2, ty + 26, TOAST_FONT, PixelUi.GOLD);
        }
    }

    public World world() {
        return world;
    }
}
