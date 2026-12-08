package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.HeroSkin;
import com.arcane.fx.PixelUi;
import com.arcane.system.Achievement;
import com.arcane.system.I18n;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

/**
 * Pixel-art Achievements Hall displaying all 8 unlockable milestones and their
 * Gold, Hero Skin, and 4th Hero Class (Shadow Reaper) rewards.
 */
public final class AchievementsState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(30);
    private static final Font SUB_FONT = PixelUi.bold(14);
    private static final Font NAME_FONT = PixelUi.bold(16);
    private static final Font DESC_FONT = PixelUi.regular(13);
    private static final Font BADGE_FONT = PixelUi.bold(12);
    private static final Font BTN_FONT = PixelUi.bold(15);

    private final Game game;

    public AchievementsState(Game game) {
        this.game = game;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_A)) {
            game.showMenu();
            return;
        }
        if (in.wasClicked() && backBounds().contains(in.mouseX(), in.mouseY())) {
            game.showMenu();
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        PixelUi.drawBackdrop(g, w, h, PixelUi.BG_DARK);

        Achievement[] all = Achievement.values();
        int unlocked = game.meta().unlockedAchievements().size();

        PixelUi.drawTitle(g, I18n.t("ach.title"), w / 2, 48,
                TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);
        PixelUi.drawCentered(g, I18n.tf("ach.progress", unlocked, all.length, game.meta().gold()),
                w / 2, 74, SUB_FONT, PixelUi.ASH);

        Rectangle back = backBounds();
        PixelUi.drawButton(g, back.x, back.y, back.width, back.height,
                I18n.t("settings.back"), BTN_FONT, PixelUi.BORDER_LIGHT,
                back.contains(game.input().mouseX(), game.input().mouseY()), false);

        int cols = 2;
        int cardW = 588;
        int cardH = 124;
        int gapX = 24;
        int gapY = 18;
        int gridW = cols * cardW + gapX;
        int startX = (w - gridW) / 2;
        int startY = 104;

        for (int i = 0; i < all.length; i++) {
            Achievement ach = all[i];
            int col = i % cols;
            int row = i / cols;
            int x = startX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);
            drawAchievementCard(g, ach, x, y, cardW, cardH);
        }
    }

    private void drawAchievementCard(Graphics2D g, Achievement ach, int x, int y, int w, int h) {
        boolean done = game.meta().isAchievementUnlocked(ach);
        Color border = done ? PixelUi.GOLD : PixelUi.BORDER_STONE;
        PixelUi.drawPanel(g, x, y, w, h, done ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL, border, true);

        // Emblem box on the left
        int box = 74;
        int bx = x + 18;
        int by = y + (h - box) / 2;
        PixelUi.drawPanel(g, bx, by, box, box, PixelUi.PANEL_INSET,
                done ? PixelUi.GOLD_DARK : PixelUi.BORDER_SHADOW, false);

        BufferedImage preview = null;
        if (ach.rewardClass() != null) {
            preview = CharacterSpriteBank.portrait(ach.rewardClass(), HeroSkin.DEFAULT);
        } else if (ach.rewardSkin() != null) {
            preview = CharacterSpriteBank.portrait(CharacterClass.ARCANIST, ach.rewardSkin());
        }
        if (preview != null) {
            Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(preview, bx + 9, by + 9, 56, 56, null);
            if (oldInterp != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
            }
        } else {
            PixelUi.drawCentered(g, done ? "OK" : "?", bx + box / 2, by + 44,
                    PixelUi.bold(24), done ? PixelUi.GOLD : PixelUi.ASH);
        }

        int tx = bx + box + 18;
        PixelUi.drawText(g, ach.title(), tx, y + 36, NAME_FONT, done ? PixelUi.GOLD : PixelUi.PARCHMENT);

        String badge = done ? I18n.t("ach.unlocked") : I18n.t("ach.locked");
        Color badgeCol = done ? PixelUi.JADE : PixelUi.ASH;
        PixelUi.drawText(g, badge, x + w - 122, y + 34, BADGE_FONT, badgeCol);

        PixelUi.drawText(g, ach.description(), tx, y + 66, DESC_FONT, PixelUi.ASH);

        // Reward bar
        int rw = w - (tx - x) - 18;
        PixelUi.drawPanel(g, tx, y + h - 38, rw, 24, PixelUi.PANEL_INSET,
                done ? PixelUi.JADE : PixelUi.BORDER_SHADOW, false);
        PixelUi.drawText(g, I18n.tf("ach.reward", ach.rewardSummary()),
                tx + 10, y + h - 21, BADGE_FONT, done ? PixelUi.JADE : PixelUi.GOLD);
    }

    private Rectangle backBounds() {
        return new Rectangle(24, 20, 150, 38);
    }
}
