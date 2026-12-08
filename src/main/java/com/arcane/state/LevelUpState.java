package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.fx.Text;
import com.arcane.fx.UiIconBank;
import com.arcane.system.I18n;
import com.arcane.upgrade.Upgrade;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Displays up to 3 upgrade cards over the paused arena when the player levels up,
 * supporting both keyboard shortcuts (1/2/3) and mouse selection.
 */
public final class LevelUpState implements GameState {
    private static final Font HEADER_FONT = new Font("SansSerif", Font.BOLD, 42);
    private static final Font SUB_FONT = new Font("SansSerif", Font.PLAIN, 16);
    private static final Font TAG_FONT = new Font("SansSerif", Font.BOLD, 11);
    private static final Font CARD_TITLE_FONT = new Font("SansSerif", Font.BOLD, 20);
    private static final Font DESC_FONT = new Font("SansSerif", Font.PLAIN, 15);
    private static final Font KEY_FONT = new Font("SansSerif", Font.BOLD, 14);

    private static final int CARD_W = 270;
    private static final int CARD_H = 330;
    private static final int CARD_GAP = 28;

    private final Game game;
    private final PlayingState playing;
    private final int rerollCost;
    private List<Upgrade> choices;
    private int hoveredIndex = -1;
    private boolean hoveredReroll;

    public LevelUpState(Game game, PlayingState playing, List<Upgrade> choices) {
        this.game = game;
        this.playing = playing;
        this.rerollCost = playing.world().config().i("upgrade.reroll_cost");
        this.choices = choices;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        hoveredIndex = cardAt(in.mouseX(), in.mouseY());
        int ry = 185 + CARD_H + 22;
        int rx = game.width() / 2 - 170;
        hoveredReroll = in.mouseX() >= rx && in.mouseX() <= rx + 340
                && in.mouseY() >= ry && in.mouseY() <= ry + 40;

        if (in.wasPressed(KeyEvent.VK_1)) {
            pick(0);
        } else if (in.wasPressed(KeyEvent.VK_2)) {
            pick(1);
        } else if (in.wasPressed(KeyEvent.VK_3)) {
            pick(2);
        } else if (in.wasPressed(KeyEvent.VK_R)) {
            tryReroll();
        } else if (in.wasClicked()) {
            if (hoveredIndex >= 0) {
                pick(hoveredIndex);
            } else if (hoveredReroll) {
                tryReroll();
            }
        }
    }

    private void tryReroll() {
        if (!playing.world().spendRunGold(rerollCost)) {
            return;
        }
        List<Upgrade> fresh = game.upgradePool().roll(playing.world().player(), playing.world().rng());
        if (!fresh.isEmpty()) {
            this.choices = fresh;
            playing.world().playSound(SoundEffect.LEVEL_UP);
        }
    }

    private void pick(int index) {
        if (index < 0 || index >= choices.size()) {
            return;
        }
        choices.get(index).apply(playing.world().player());

        if (playing.world().experience().consumeLevelUp()) {
            List<Upgrade> next = game.upgradePool().roll(playing.world().player(), playing.world().rng());
            if (!next.isEmpty()) {
                game.showLevelUp(playing, next);
                return;
            }
        }
        game.resume(playing);
    }

    @Override
    public void render(Graphics2D g) {
        playing.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(4, 6, 14, 190));
        g.fillRect(0, 0, w, h);

        Text.glowCentered(g, I18n.t("levelup.title"), w / 2f, 112, HEADER_FONT, Palette.GOLD, Palette.EMBER);
        Text.centered(g, I18n.t("levelup.subtitle"), w / 2f, 145, SUB_FONT, Palette.TEXT_DIM);

        int n = choices.size();
        int totalW = n * CARD_W + Math.max(0, n - 1) * CARD_GAP;
        int startX = (w - totalW) / 2;
        int startY = 185;

        for (int i = 0; i < n; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            int cy = (i == hoveredIndex) ? startY - 8 : startY;
            drawCard(g, choices.get(i), i, cx, cy, i == hoveredIndex);
        }

        // [R] Reroll button centered beneath cards
        boolean canAfford = playing.world().runGold() >= rerollCost;
        int ry = startY + CARD_H + 22;
        int rw = 340;
        int rh = 40;
        float rx = w / 2f - rw / 2f;
        RoundRectangle2D rerollBtn = new RoundRectangle2D.Float(rx, ry, rw, rh, 12, 12);
        g.setColor(Palette.PANEL);
        g.fill(rerollBtn);
        Color rColor = canAfford ? (hoveredReroll ? Color.WHITE : Palette.GOLD) : Palette.TEXT_DIM;
        g.setColor(rColor);
        g.setStroke(new BasicStroke(canAfford && hoveredReroll ? 2.4f : 1.6f));
        g.draw(rerollBtn);
        String rLabel = I18n.tf("levelup.reroll", rerollCost, playing.world().runGold());
        Text.centered(g, rLabel, w / 2f, ry + 25, KEY_FONT, rColor);
    }

    private void drawCard(Graphics2D g, Upgrade u, int idx, int x, int y, boolean hovered) {
        Color accent = u.accentColor();
        float centerX = x + CARD_W / 2f;

        if (hovered) {
            GlowCache.draw(g, centerX, y + CARD_H / 2f, accent, 175, 0.35f);
        }

        RoundRectangle2D card = new RoundRectangle2D.Float(x, y, CARD_W, CARD_H, 18, 18);
        g.setPaint(new GradientPaint(x, y, new Color(24, 28, 52, 245), x, y + CARD_H, new Color(13, 15, 28, 248)));
        g.fill(card);
        g.setColor(hovered ? Color.WHITE : accent);
        g.setStroke(new BasicStroke(hovered ? 3f : 2f));
        g.draw(card);

        // Tag pill
        RoundRectangle2D tagPill = new RoundRectangle2D.Float(centerX - 62, y + 18, 124, 24, 12, 12);
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 45));
        g.fill(tagPill);
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(tagPill);
        Text.centered(g, u.tag(), centerX, y + 34, TAG_FONT, accent);

        // Vector icon crest
        drawIcon(g, u.id(), centerX, y + 98, accent);

        // Title & wrapped description
        Text.outlinedCentered(g, u.title(), centerX, y + 166, CARD_TITLE_FONT, Palette.TEXT);
        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(u.description(), g.getFontMetrics(), CARD_W - 44);
        int textY = y + 198;
        for (int i = 0; i < lines.size(); i++) {
            Text.centered(g, lines.get(i), centerX, textY + i * 22, DESC_FONT, Palette.TEXT_DIM);
        }

        // Shortcut badge at bottom
        RoundRectangle2D keyPill = new RoundRectangle2D.Float(centerX - 38, y + CARD_H - 46, 76, 28, 10, 10);
        g.setColor(new Color(10, 12, 24, 220));
        g.fill(keyPill);
        g.setColor(accent);
        g.draw(keyPill);
        Text.centered(g, "[ " + (idx + 1) + " ]", centerX, y + CARD_H - 27, KEY_FONT, Palette.TEXT);
    }

    private static void drawIcon(Graphics2D g, String id, float cx, float cy, Color accent) {
        GlowCache.draw(g, cx, cy, accent, 42, 0.7f);
        g.setColor(new Color(14, 18, 36));
        g.fill(new Ellipse2D.Float(cx - 26, cy - 26, 52, 52));
        g.setColor(accent);
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Float(cx - 26, cy - 26, 52, 52));

        var uiIcon = UiIconBank.upgradeIcon(id);
        if (uiIcon != null) {
            g.drawImage(uiIcon, Math.round(cx) - 16, Math.round(cy) - 16, 32, 32, null);
            return;
        }

        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (id.contains("orbit")) {
            g.draw(new Ellipse2D.Float(cx - 14, cy - 14, 28, 28));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Float(cx + 10, cy - 4, 8, 8));
            g.fill(new Ellipse2D.Float(cx - 18, cy - 4, 8, 8));
        } else if (id.contains("lightning")) {
            Path2D bolt = new Path2D.Float();
            bolt.moveTo(cx + 4, cy - 15);
            bolt.lineTo(cx - 7, cy + 1);
            bolt.lineTo(cx + 1, cy + 1);
            bolt.lineTo(cx - 5, cy + 15);
            bolt.lineTo(cx + 9, cy - 2);
            bolt.lineTo(cx + 1, cy - 2);
            bolt.closePath();
            g.setColor(Color.WHITE);
            g.fill(bolt);
        } else if (id.contains("chakram")) {
            g.setColor(accent);
            g.draw(new Ellipse2D.Float(cx - 14, cy - 14, 28, 28));
            g.setColor(Color.WHITE);
            for (int k = 0; k < 3; k++) {
                double a = k * (Math.PI * 2.0 / 3.0) - 0.5;
                g.draw(new Line2D.Double(cx + Math.cos(a) * 6, cy + Math.sin(a) * 6,
                        cx + Math.cos(a + 0.5) * 18, cy + Math.sin(a + 0.5) * 18));
            }
        } else if (id.contains("meteor")) {
            g.setColor(Palette.EMBER);
            g.fill(new Ellipse2D.Float(cx - 11, cy - 11, 22, 22));
            g.setColor(Palette.GOLD);
            g.fill(new Ellipse2D.Float(cx - 6, cy - 6, 12, 12));
            g.setColor(Color.WHITE);
            g.draw(new Line2D.Float(cx - 15, cy - 15, cx - 7, cy - 7));
        } else if (id.contains("nova") || id.contains("frost")) {
            g.setColor(Color.WHITE);
            for (int k = 0; k < 3; k++) {
                double a = k * (Math.PI / 3.0);
                g.draw(new Line2D.Double(cx - Math.cos(a) * 14, cy - Math.sin(a) * 14,
                        cx + Math.cos(a) * 14, cy + Math.sin(a) * 14));
            }
        } else if (id.contains("bolt")) {
            g.setColor(Color.WHITE);
            g.draw(new Line2D.Float(cx - 13, cy + 10, cx + 12, cy - 10));
            g.setColor(accent);
            g.fill(new Ellipse2D.Float(cx + 6, cy - 14, 10, 10));
        } else {
            // Arcane diamond / stat emblem
            Path2D gem = new Path2D.Float();
            gem.moveTo(cx, cy - 15);
            gem.lineTo(cx + 13, cy);
            gem.lineTo(cx, cy + 15);
            gem.lineTo(cx - 13, cy);
            gem.closePath();
            g.setColor(accent);
            g.fill(gem);
            g.setColor(Color.WHITE);
            g.draw(gem);
        }
    }

    private int cardAt(int mx, int my) {
        int n = choices.size();
        int totalW = n * CARD_W + Math.max(0, n - 1) * CARD_GAP;
        int startX = (game.width() - totalW) / 2;
        int startY = 185;
        for (int i = 0; i < n; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            if (mx >= cx && mx <= cx + CARD_W && my >= startY - 10 && my <= startY + CARD_H) {
                return i;
            }
        }
        return -1;
    }
}
