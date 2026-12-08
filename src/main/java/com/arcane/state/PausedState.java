package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/** Handcrafted retro pixel-art Pause overlay with live Settings access. */
public final class PausedState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(34);
    private static final Font BODY_FONT = PixelUi.bold(14);
    private static final Font OPT_FONT = PixelUi.bold(15);

    private static final int BOX_W = 500;
    private static final int BOX_H = 398;

    private final Game game;
    private final PlayingState playing;

    public PausedState(Game game, PlayingState playing) {
        this.game = game;
        this.playing = playing;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_P) || in.wasPressed(KeyEvent.VK_ENTER)) {
            game.resume(playing);
        } else if (in.wasPressed(KeyEvent.VK_O)) {
            game.showSettings(this);
        } else if (in.wasPressed(KeyEvent.VK_R)) {
            game.startNewRun(System.nanoTime());
        } else if (in.wasPressed(KeyEvent.VK_K)) {
            game.saves().save(playing.world().createSnapshot());
            game.showMenu();
        } else if (in.wasPressed(KeyEvent.VK_M)) {
            game.showMenu();
        } else if (in.wasClicked()) {
            int mx = in.mouseX();
            int my = in.mouseY();
            if (btn(0).contains(mx, my)) {
                game.resume(playing);
            } else if (btn(1).contains(mx, my)) {
                game.showSettings(this);
            } else if (btn(2).contains(mx, my)) {
                game.saves().save(playing.world().createSnapshot());
                game.showMenu();
            } else if (btn(3).contains(mx, my)) {
                game.startNewRun(System.nanoTime());
            } else if (btn(4).contains(mx, my)) {
                game.showMenu();
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        playing.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(6, 7, 12, 185));
        g.fillRect(0, 0, w, h);

        int px = (w - BOX_W) / 2;
        int py = (h - BOX_H) / 2;
        PixelUi.drawPanel(g, px, py, BOX_W, BOX_H, PixelUi.PANEL_FILL, PixelUi.GOLD, true);

        int cx = w / 2;
        World world = playing.world();
        PixelUi.drawTitle(g, I18n.t("paused.title"), cx, py + 52, TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);
        PixelUi.drawCentered(g, I18n.tf("paused.stats",
                HudRenderer.formatTime(world.elapsedTime()),
                world.experience().level(),
                world.kills(),
                world.runGold()),
                cx, py + 86, BODY_FONT, PixelUi.ASH);

        int mx = game.input().mouseX();
        int my = game.input().mouseY();
        drawOption(g, 0, I18n.t("paused.resume"), PixelUi.JADE, true, mx, my);
        drawOption(g, 1, I18n.t("paused.settings"), PixelUi.AMETHYST, false, mx, my);
        drawOption(g, 2, I18n.t("paused.save_quit"), PixelUi.FROST, false, mx, my);
        drawOption(g, 3, I18n.t("paused.restart"), PixelUi.GOLD, false, mx, my);
        drawOption(g, 4, I18n.t("paused.menu"), PixelUi.BORDER_LIGHT, false, mx, my);
    }

    private void drawOption(Graphics2D g, int idx, String label, Color accent, boolean primary, int mx, int my) {
        Rectangle r = btn(idx);
        PixelUi.drawButton(g, r.x, r.y, r.width, r.height, label, OPT_FONT, accent, r.contains(mx, my), primary);
    }

    private Rectangle btn(int idx) {
        int py = (game.height() - BOX_H) / 2;
        return new Rectangle(game.width() / 2 - 190, py + 112 + idx * 52, 380, 42);
    }
}
