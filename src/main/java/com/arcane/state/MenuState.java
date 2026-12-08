package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.Rng;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.GlowCache;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.Palette;
import com.arcane.fx.Text;
import com.arcane.system.DifficultyMode;
import com.arcane.system.I18n;
import com.arcane.system.Language;
import com.arcane.system.ScoreManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Animated arcane title screen with pixel-art Character Class selection,
 * Arena Theme cycling, Difficulty selector, Language toggle (VI/EN),
 * Continue Saved Run (Memento), Arcane Shop access, and records.
 */
public final class MenuState implements GameState {
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 56);
    private static final Font SUB_FONT = new Font("SansSerif", Font.PLAIN, 16);
    private static final Font CLS_FONT = new Font("SansSerif", Font.BOLD, 16);
    private static final Font DESC_FONT = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font BTN_FONT = new Font("SansSerif", Font.BOLD, 18);
    private static final Font INFO_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 12);

    private static final int CARD_W = 306;
    private static final int CARD_H = 175;
    private static final int CARD_GAP = 20;
    private static final int CARD_Y = 212;

    private final Game game;
    private final float[] starX = new float[70];
    private final float[] starY = new float[70];
    private final float[] starPhase = new float[70];
    private float time;
    private int hoveredClass = -1;

    public MenuState(Game game) {
        this.game = game;
        Rng rng = new Rng(42L);
        int w = game.width();
        int h = game.height();
        for (int i = 0; i < starX.length; i++) {
            starX[i] = rng.range(0f, w);
            starY[i] = rng.range(0f, h);
            starPhase[i] = rng.range(0f, 6.28f);
        }
    }

    @Override
    public void update(float dt) {
        time += dt;
        InputHandler in = game.input();
        hoveredClass = classAt(in.mouseX(), in.mouseY());

        if (in.wasPressed(KeyEvent.VK_1)) {
            game.meta().selectClass(CharacterClass.ARCANIST);
        } else if (in.wasPressed(KeyEvent.VK_2)) {
            game.meta().selectClass(CharacterClass.BLADE_DANCER);
        } else if (in.wasPressed(KeyEvent.VK_3)) {
            game.meta().selectClass(CharacterClass.STORM_CALLER);
        } else if (in.wasPressed(KeyEvent.VK_T)) {
            cycleUnlockedTheme();
        } else if (in.wasPressed(KeyEvent.VK_D)) {
            game.meta().selectDifficulty(game.meta().selectedDifficulty().next());
        } else if (in.wasPressed(KeyEvent.VK_L)) {
            toggleLanguage();
        } else if (in.wasPressed(KeyEvent.VK_S)) {
            game.showShop();
        } else if (in.wasPressed(KeyEvent.VK_C) && game.saves().hasSave()) {
            game.continueSavedRun();
        } else if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) {
            game.startNewRun(System.nanoTime());
        } else if (in.wasClicked()) {
            if (hoveredClass >= 0) {
                game.meta().selectClass(CharacterClass.values()[hoveredClass]);
            } else if (inRect(in.mouseX(), in.mouseY(), game.width() - 196, 20, 180, 34)) {
                toggleLanguage();
            } else if (inRect(in.mouseX(), in.mouseY(), game.width() / 2f - 350, 404, 700, 42)) {
                game.meta().selectDifficulty(game.meta().selectedDifficulty().next());
            } else if (inRect(in.mouseX(), in.mouseY(), game.width() / 2f - 170, 468, 340, 50)) {
                game.startNewRun(System.nanoTime());
            } else if (inRect(in.mouseX(), in.mouseY(), game.width() / 2f + 195, 468, 220, 50)) {
                game.showShop();
            } else if (game.saves().hasSave() && inRect(in.mouseX(), in.mouseY(), game.width() / 2f - 415, 468, 220, 50)) {
                game.continueSavedRun();
            }
        }
    }

    private void toggleLanguage() {
        Language next = game.meta().selectedLanguage().next();
        game.meta().selectLanguage(next);
    }

    private void cycleUnlockedTheme() {
        ArenaTheme cur = game.meta().selectedTheme();
        for (int i = 0; i < ArenaTheme.values().length; i++) {
            cur = cur.next();
            if (game.meta().isThemeUnlocked(cur)) {
                game.meta().selectTheme(cur);
                return;
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        float cx = w / 2f;
        ArenaTheme theme = game.meta().selectedTheme();

        g.setPaint(new GradientPaint(0, 0, theme.voidColor(), 0, h, theme.floorColor().brighter()));
        g.fillRect(0, 0, w, h);

        // Ambient floating arcane motes
        for (int i = 0; i < starX.length; i++) {
            float pulse = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(time * 2.1f + starPhase[i]));
            float r = (i % 3 == 0) ? 2.4f : 1.5f;
            Color c = (i % 2 == 0) ? theme.pillarAccent() : theme.wallColor();
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(160 * pulse)));
            g.fill(new Ellipse2D.Float(starX[i] - r, starY[i] - r, r * 2, r * 2));
        }

        // Top-right Language toggle pill ([L] Tiếng Việt / English)
        Language lang = game.meta().selectedLanguage();
        RoundRectangle2D langPill = new RoundRectangle2D.Float(w - 196, 20, 180, 34, 12, 12);
        g.setColor(Palette.PANEL);
        g.fill(langPill);
        g.setColor(Palette.ARCANE_CYAN);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(langPill);
        Text.outlinedCentered(g, I18n.tf("menu.lang_pill", lang.nativeName()),
                w - 106, 42, INFO_FONT, Palette.ARCANE_CYAN);

        // Rotating magic sigil behind title
        float sigilY = 128f;
        GlowCache.draw(g, cx, sigilY, theme.wallColor(), 150, 0.4f);
        GlowCache.draw(g, cx, sigilY, theme.pillarAccent(), 95, 0.3f);

        AffineTransform old = g.getTransform();
        g.translate(cx, sigilY);
        g.rotate(time * 0.25f);
        g.setColor(new Color(155, 107, 255, 85));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Ellipse2D.Float(-95, -95, 190, 190));
        g.draw(new Ellipse2D.Float(-70, -70, 140, 140));
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            double b = (i + 2) * Math.PI / 3.0;
            g.draw(new Line2D.Double(Math.cos(a) * 93, Math.sin(a) * 93,
                    Math.cos(b) * 93, Math.sin(b) * 93));
        }
        g.setTransform(old);

        Text.glowCentered(g, "ARCANE SURVIVORS", cx, 130, TITLE_FONT, Palette.TEXT, Palette.ARCANE_CYAN);
        Text.outlinedCentered(g, I18n.t("menu.subtitle"), cx, 166, SUB_FONT, Palette.TEXT_DIM);

        // Class selection cards (3 cards with 2x pixel-art hero portraits)
        CharacterClass[] classes = CharacterClass.values();
        int startX = (w - (3 * CARD_W + 2 * CARD_GAP)) / 2;
        CharacterClass selectedCls = game.meta().selectedClass();

        Text.centered(g, I18n.tf("menu.select_header", theme.displayName()),
                cx, 198, INFO_FONT, Palette.GOLD);

        for (int i = 0; i < classes.length; i++) {
            CharacterClass cls = classes[i];
            boolean sel = cls == selectedCls;
            boolean hov = hoveredClass == i;
            int x = startX + i * (CARD_W + CARD_GAP);

            RoundRectangle2D card = new RoundRectangle2D.Float(x, CARD_Y, CARD_W, CARD_H, 16, 16);
            g.setColor(Palette.PANEL);
            g.fill(card);
            g.setColor(sel ? cls.accent() : (hov ? Color.WHITE : new Color(75, 80, 115)));
            g.setStroke(new BasicStroke(sel ? 2.8f : 1.4f));
            g.draw(card);

            // Pixel-art 2x portrait on left of card (fallback to vector crest if missing)
            float px = x + 60f;
            float py = CARD_Y + CARD_H / 2f;
            GlowCache.draw(g, px, py, cls.accent(), 48, sel ? 0.78f : 0.42f);
            BufferedImage portrait = CharacterSpriteBank.portrait(cls);
            if (portrait != null) {
                CharacterSpriteBank.drawSprite(g, portrait, px, py, 96, 1f);
            } else {
                g.setPaint(new GradientPaint(px, py - 24, cls.robeTop(), px, py + 24, cls.robeBottom()));
                g.fill(new Ellipse2D.Float(px - 24, py - 24, 48, 48));
            }

            float rightCx = x + 206f;
            Text.outlinedCentered(g, "[" + (i + 1) + "] " + cls.displayName(),
                    rightCx, CARD_Y + 46, CLS_FONT, sel ? cls.accent() : Palette.TEXT);

            g.setFont(DESC_FONT);
            List<String> lines = Text.wrap(cls.tagline(), g.getFontMetrics(), 174);
            for (int l = 0; l < lines.size(); l++) {
                Text.centered(g, lines.get(l), rightCx, CARD_Y + 76 + l * 18, DESC_FONT, Palette.TEXT_DIM);
            }

            if (sel) {
                Text.outlinedCentered(g, I18n.t("menu.selected"),
                        rightCx, CARD_Y + CARD_H - 18, INFO_FONT, Palette.GOLD);
            }
        }

        // Difficulty selector pill
        DifficultyMode diff = game.meta().selectedDifficulty();
        RoundRectangle2D diffPill = new RoundRectangle2D.Float(cx - 350, 404, 700, 42, 12, 12);
        g.setColor(Palette.PANEL);
        g.fill(diffPill);
        g.setColor(diff.accent());
        g.setStroke(new BasicStroke(1.8f));
        g.draw(diffPill);
        Text.outlinedCentered(g, I18n.tf("menu.mode_pill",
                diff.displayName().toUpperCase(), diff.summary()),
                cx, 430, INFO_FONT, diff.accent());

        // Action Buttons row: [C] Continue (if save), [ENTER] Play, [S] Shop
        if (game.saves().hasSave()) {
            drawPillButton(g, cx - 415, 468, 220, 50, I18n.t("menu.continue"), Palette.XP_GREEN, false);
        }

        float pulse = 0.7f + 0.3f * (float) Math.sin(time * 4f);
        Color playBorder = new Color(79, 227, 255, Math.round(165 + 90 * pulse));
        drawPillButton(g, cx - 170, 468, 340, 50, I18n.t("menu.start"), playBorder, true);
        drawPillButton(g, cx + 195, 468, 220, 50,
                I18n.tf("menu.shop", game.meta().gold()), Palette.GOLD, false);

        // Best record box
        ScoreManager scores = game.scores();
        float boxW = 810;
        float boxH = 92;
        RoundRectangle2D panel = new RoundRectangle2D.Float(cx - boxW / 2f, 545, boxW, boxH, 16, 16);
        g.setColor(Palette.PANEL);
        g.fill(panel);
        g.setColor(new Color(120, 110, 200, 120));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(panel);

        Text.outlinedCentered(g, I18n.t("menu.records"), cx, 570, INFO_FONT, Palette.GOLD);
        String bestSummary = scores.bestTime() > 0f
                ? I18n.tf("menu.best_summary",
                        HudRenderer.formatTime(scores.bestTime()), scores.bestKills(),
                        scores.bestLevel(), scores.victories(), game.meta().gold())
                : I18n.tf("menu.default_summary", game.meta().gold());
        Text.centered(g, bestSummary, cx, 596, HINT_FONT, Palette.TEXT);
        Text.centered(g, I18n.t("menu.controls"), cx, 620, HINT_FONT, Palette.TEXT_DIM);
    }

    private static void drawPillButton(Graphics2D g, float x, float y, float w, float h,
                                       String text, Color border, boolean primary) {
        RoundRectangle2D btn = new RoundRectangle2D.Float(x, y, w, h, 14, 14);
        if (primary) {
            g.setPaint(new GradientPaint(x, y, new Color(0x3a2485), x + w, y + h, new Color(0x185c7a)));
        } else {
            g.setColor(Palette.PANEL);
        }
        g.fill(btn);
        g.setColor(border);
        g.setStroke(new BasicStroke(2f));
        g.draw(btn);
        Text.outlinedCentered(g, text, x + w / 2f, y + 31, BTN_FONT, Palette.TEXT);
    }

    private int classAt(int mx, int my) {
        int startX = (game.width() - (3 * CARD_W + 2 * CARD_GAP)) / 2;
        for (int i = 0; i < 3; i++) {
            int x = startX + i * (CARD_W + CARD_GAP);
            if (mx >= x && mx <= x + CARD_W && my >= CARD_Y && my <= CARD_Y + CARD_H) {
                return i;
            }
        }
        return -1;
    }

    private static boolean inRect(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
