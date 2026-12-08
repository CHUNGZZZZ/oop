package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.Palette;
import com.arcane.fx.Text;
import com.arcane.system.I18n;
import com.arcane.system.ScoreManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

/** Shared end-of-run summary screen used by both Victory and Game Over states. */
public abstract class EndState implements GameState {
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 56);
    private static final Font SUB_FONT = new Font("SansSerif", Font.PLAIN, 18);
    private static final Font STAT_FONT = new Font("SansSerif", Font.BOLD, 20);
    private static final Font REC_FONT = new Font("SansSerif", Font.BOLD, 15);
    private static final Font OPT_FONT = new Font("SansSerif", Font.BOLD, 18);

    private final Game game;
    private final World world;
    private final boolean newBest;

    protected EndState(Game game, World world, boolean newBest) {
        this.game = game;
        this.world = world;
        this.newBest = newBest;
    }

    protected abstract String heading();

    protected abstract String subtitle();

    protected abstract Color accent();

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_R)) {
            game.startNewRun(System.nanoTime());
        } else if (in.wasPressed(KeyEvent.VK_M) || in.wasPressed(KeyEvent.VK_ESCAPE)) {
            game.showMenu();
        }
    }

    @Override
    public void render(Graphics2D g) {
        world.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(4, 4, 10, 195));
        g.fillRect(0, 0, w, h);

        float cx = w / 2f;
        Color accent = accent();

        Text.glowCentered(g, heading(), cx, 165, TITLE_FONT, accent, accent);
        Text.centered(g, subtitle(), cx, 205, SUB_FONT, Palette.TEXT_DIM);

        float pw = 580;
        float ph = 290;
        float px = cx - pw / 2f;
        float py = 230;
        RoundRectangle2D panel = new RoundRectangle2D.Float(px, py, pw, ph, 20, 20);
        g.setColor(Palette.PANEL);
        g.fill(panel);
        g.setColor(accent);
        g.setStroke(new BasicStroke(2f));
        g.draw(panel);

        if (newBest) {
            Text.outlinedCentered(g, I18n.t("end.new_record"), cx, py + 34, REC_FONT, Palette.GOLD);
        }

        Text.outlinedCentered(g, I18n.tf("end.time", HudRenderer.formatTime(world.elapsedTime())),
                cx, py + 76, STAT_FONT, Palette.TEXT);
        Text.outlinedCentered(g, I18n.tf("end.kills", world.kills()),
                cx, py + 114, STAT_FONT, Palette.TEXT);
        Text.outlinedCentered(g, I18n.tf("end.level", world.experience().level()),
                cx, py + 152, STAT_FONT, Palette.TEXT);
        Text.outlinedCentered(g, I18n.tf("end.gold", world.runGold(), game.meta().gold()),
                cx, py + 190, STAT_FONT, Palette.GOLD);

        ScoreManager s = game.scores();
        Text.centered(g, I18n.tf("end.all_time",
                HudRenderer.formatTime(s.bestTime()), s.bestKills(), s.victories()),
                cx, py + 244, REC_FONT, Palette.TEXT_DIM);

        Text.outlinedCentered(g, I18n.t("end.controls"),
                cx, 568, OPT_FONT, Palette.ARCANE_CYAN);
    }
}
