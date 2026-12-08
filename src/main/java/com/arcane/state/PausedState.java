package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.Palette;
import com.arcane.fx.Text;
import com.arcane.system.I18n;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

/** Translucent pause overlay displayed over the frozen arena. */
public final class PausedState implements GameState {
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 44);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 17);
    private static final Font OPT_FONT = new Font("SansSerif", Font.BOLD, 18);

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
        } else if (in.wasPressed(KeyEvent.VK_R)) {
            game.startNewRun(System.nanoTime());
        } else if (in.wasPressed(KeyEvent.VK_K)) {
            game.saves().save(playing.world().createSnapshot());
            game.showMenu();
        } else if (in.wasPressed(KeyEvent.VK_M)) {
            game.showMenu();
        }
    }

    @Override
    public void render(Graphics2D g) {
        playing.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(4, 5, 12, 175));
        g.fillRect(0, 0, w, h);

        float pw = 510;
        float ph = 330;
        float px = (w - pw) / 2f;
        float py = (h - ph) / 2f;
        RoundRectangle2D box = new RoundRectangle2D.Float(px, py, pw, ph, 20, 20);
        g.setColor(Palette.PANEL);
        g.fill(box);
        g.setColor(Palette.ARCANE_CYAN);
        g.setStroke(new BasicStroke(2f));
        g.draw(box);

        float cx = w / 2f;
        World world = playing.world();
        Text.glowCentered(g, I18n.t("paused.title"), cx, py + 58, TITLE_FONT, Palette.TEXT, Palette.ARCANE_CYAN);
        Text.centered(g, I18n.tf("paused.stats",
                HudRenderer.formatTime(world.elapsedTime()),
                world.experience().level(),
                world.kills(),
                world.runGold()),
                cx, py + 98, BODY_FONT, Palette.TEXT_DIM);

        Text.outlinedCentered(g, I18n.t("paused.resume"), cx, py + 156, OPT_FONT, Palette.XP_GREEN);
        Text.outlinedCentered(g, I18n.t("paused.save_quit"), cx, py + 196, OPT_FONT, Palette.ARCANE_CYAN);
        Text.outlinedCentered(g, I18n.t("paused.restart"), cx, py + 236, OPT_FONT, Palette.GOLD);
        Text.outlinedCentered(g, I18n.t("paused.menu"), cx, py + 276, OPT_FONT, Palette.TEXT);
    }
}
