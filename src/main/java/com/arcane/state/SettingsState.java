package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.fx.PixelUi;
import com.arcane.system.GameSettings;
import com.arcane.system.I18n;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * Retro pixel-art Settings screen accessible from both Main Menu and Pause:
 * independent SFX/BGM volume sliders, Screen Shake, Damage Numbers, and Language.
 */
public final class SettingsState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(30);
    private static final Font ROW_FONT = PixelUi.bold(16);
    private static final Font VAL_FONT = PixelUi.bold(15);
    private static final Font HINT_FONT = PixelUi.regular(13);

    private final Game game;
    private final GameState returnTo;
    private int selectedRow;
    private boolean confirmReset;
    private float resetDoneTimer;

    public SettingsState(Game game, GameState returnTo) {
        this.game = game;
        this.returnTo = returnTo;
    }

    private boolean canReset() {
        return returnTo == null || returnTo instanceof MenuState;
    }

    private int rowCount() {
        return canReset() ? 6 : 5;
    }

    @Override
    public void update(float dt) {
        if (resetDoneTimer > 0f) {
            resetDoneTimer = Math.max(0f, resetDoneTimer - dt);
        }
        InputHandler in = game.input();
        int rows = rowCount();
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) {
            goBack();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_UP) || in.wasPressed(KeyEvent.VK_W)) {
            selectedRow = (selectedRow + rows - 1) % rows;
            confirmReset = false;
        }
        if (in.wasPressed(KeyEvent.VK_DOWN) || in.wasPressed(KeyEvent.VK_S)) {
            selectedRow = (selectedRow + 1) % rows;
            confirmReset = false;
        }
        if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) {
            if (selectedRow < 5) {
                adjustRow(selectedRow, -1);
            }
            confirmReset = false;
        }
        if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) {
            if (selectedRow < 5) {
                adjustRow(selectedRow, +1);
            }
            confirmReset = false;
        }
        if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) {
            if (selectedRow == 5 && canReset()) {
                handleResetClick();
            } else if (selectedRow >= 2 && selectedRow < 5) {
                adjustRow(selectedRow, +1);
            }
        }

        if (in.wasClicked()) {
            int mx = in.mouseX();
            int my = in.mouseY();
            if (backBounds().contains(mx, my)) {
                goBack();
                return;
            }
            if (canReset() && resetBounds().contains(mx, my)) {
                selectedRow = 5;
                handleResetClick();
                return;
            }
            confirmReset = false;
            for (int r = 0; r < 5; r++) {
                if (minusBounds(r).contains(mx, my)) {
                    selectedRow = r;
                    adjustRow(r, -1);
                    return;
                }
                if (plusBounds(r).contains(mx, my)) {
                    selectedRow = r;
                    adjustRow(r, +1);
                    return;
                }
                if (rowBounds(r).contains(mx, my)) {
                    selectedRow = r;
                    if (r >= 2) {
                        adjustRow(r, +1);
                    }
                    return;
                }
            }
        }
    }

    private void handleResetClick() {
        if (!confirmReset) {
            confirmReset = true;
            game.sound().play(SoundEffect.WARNING);
        } else {
            game.resetAllProgress();
            confirmReset = false;
            resetDoneTimer = 3.5f;
            game.sound().play(SoundEffect.EVOLVE);
        }
    }

    private void adjustRow(int row, int delta) {
        GameSettings s = game.settings();
        switch (row) {
            case 0 -> {
                s.setSfxVolume(s.sfxVolume() + delta * 10);
                game.sound().setSfxVolume(s.sfxVolume());
                game.sound().play(SoundEffect.GEM);
            }
            case 1 -> {
                s.setBgmVolume(s.bgmVolume() + delta * 10);
                game.sound().setBgmVolume(s.bgmVolume());
            }
            case 2 -> {
                s.toggleScreenShake();
                game.sound().play(SoundEffect.GEM);
            }
            case 3 -> {
                s.toggleDamageNumbers();
                game.sound().play(SoundEffect.GEM);
            }
            case 4 -> {
                game.meta().selectLanguage(game.meta().selectedLanguage().next());
                game.sound().play(SoundEffect.GEM);
            }
            default -> {
            }
        }
    }

    private void goBack() {
        if (returnTo != null) {
            game.states().setState(returnTo);
        } else {
            game.showMenu();
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        if (returnTo instanceof PausedState paused) {
            paused.render(g);
            g.setColor(new Color(6, 7, 12, 180));
            g.fillRect(0, 0, w, h);
        } else {
            PixelUi.drawBackdrop(g, w, h, PixelUi.BG_DARK);
        }

        int panelW = 720;
        int panelH = canReset() ? 560 : 480;
        int px = (w - panelW) / 2;
        int py = (h - panelH) / 2;
        PixelUi.drawPanel(g, px, py, panelW, panelH, PixelUi.GOLD);

        PixelUi.drawTitle(g, I18n.t("settings.title"), w / 2, py + 50,
                TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);

        GameSettings s = game.settings();
        int mx = game.input().mouseX();
        int my = game.input().mouseY();

        drawVolumeRow(g, 0, I18n.t("settings.sfx"), s.sfxVolume(), PixelUi.FROST, mx, my);
        drawVolumeRow(g, 1, I18n.t("settings.bgm"), s.bgmVolume(), PixelUi.AMETHYST, mx, my);
        drawToggleRow(g, 2, I18n.t("settings.shake"), s.screenShake(), mx, my);
        drawToggleRow(g, 3, I18n.t("settings.dmg_nums"), s.showDamageNumbers(), mx, my);
        drawChoiceRow(g, 4, I18n.t("settings.language"),
                game.meta().selectedLanguage().nativeName(), PixelUi.GOLD, mx, my);

        if (canReset()) {
            Rectangle rr = resetBounds();
            String rLabel = confirmReset ? I18n.t("settings.reset_confirm") : I18n.t("settings.reset_btn");
            Color rAccent = confirmReset ? PixelUi.MYTHIC : PixelUi.CRIMSON;
            PixelUi.drawButton(g, rr.x, rr.y, rr.width, rr.height, rLabel, VAL_FONT,
                    rAccent, selectedRow == 5 || rr.contains(mx, my), confirmReset);
        }

        Rectangle back = backBounds();
        PixelUi.drawButton(g, back.x, back.y, back.width, back.height,
                I18n.t("settings.back"), VAL_FONT, PixelUi.BORDER_LIGHT,
                back.contains(mx, my), false);

        if (resetDoneTimer > 0f) {
            PixelUi.drawCentered(g, I18n.t("settings.reset_done"), w / 2, py + panelH - 18, HINT_FONT, PixelUi.JADE);
        } else {
            PixelUi.drawCentered(g, I18n.t("settings.hint"), w / 2, py + panelH - 18, HINT_FONT, PixelUi.ASH);
        }
    }

    private void drawVolumeRow(Graphics2D g, int row, String label, int volume, Color barColor, int mx, int my) {
        Rectangle rb = rowBounds(row);
        boolean active = row == selectedRow || rb.contains(mx, my);
        PixelUi.drawPanel(g, rb.x, rb.y, rb.width, rb.height,
                active ? PixelUi.PANEL_HOVER : PixelUi.PANEL_INSET,
                active ? PixelUi.GOLD : PixelUi.BORDER_STONE, false);

        PixelUi.drawText(g, label, rb.x + 18, rb.y + 34, ROW_FONT,
                active ? PixelUi.PARCHMENT : PixelUi.ASH);

        Rectangle minus = minusBounds(row);
        Rectangle plus = plusBounds(row);
        PixelUi.drawButton(g, minus.x, minus.y, minus.width, minus.height,
                "-", ROW_FONT, PixelUi.BORDER_LIGHT, minus.contains(mx, my), false);

        int barX = minus.x + minus.width + 8;
        int pctW = 50;
        int barW = plus.x - barX - pctW - 10;
        PixelUi.drawBar(g, barX, rb.y + 16, barW, 20, volume / 100f, barColor, PixelUi.BG_DARK, 10);
        PixelUi.drawCentered(g, volume + "%", barX + barW + pctW / 2 + 4, rb.y + 32, VAL_FONT, PixelUi.PARCHMENT);

        PixelUi.drawButton(g, plus.x, plus.y, plus.width, plus.height,
                "+", ROW_FONT, PixelUi.BORDER_LIGHT, plus.contains(mx, my), false);
    }

    private void drawToggleRow(Graphics2D g, int row, String label, boolean on, int mx, int my) {
        String val = on ? I18n.t("settings.on") : I18n.t("settings.off");
        drawChoiceRow(g, row, label, val, on ? PixelUi.JADE : PixelUi.CRIMSON, mx, my);
    }

    private void drawChoiceRow(Graphics2D g, int row, String label, String val, Color accent, int mx, int my) {
        Rectangle rb = rowBounds(row);
        boolean active = row == selectedRow || rb.contains(mx, my);
        PixelUi.drawPanel(g, rb.x, rb.y, rb.width, rb.height,
                active ? PixelUi.PANEL_HOVER : PixelUi.PANEL_INSET,
                active ? PixelUi.GOLD : PixelUi.BORDER_STONE, false);

        PixelUi.drawText(g, label, rb.x + 18, rb.y + 34, ROW_FONT,
                active ? PixelUi.PARCHMENT : PixelUi.ASH);

        Rectangle minus = minusBounds(row);
        Rectangle plus = plusBounds(row);
        int boxX = minus.x;
        int boxW = (plus.x + plus.width) - minus.x;
        PixelUi.drawButton(g, boxX, rb.y + 9, boxW, rb.height - 18,
                "<  " + val + "  >", VAL_FONT, accent, active, false);
    }

    private Rectangle rowBounds(int row) {
        int panelW = 720;
        int panelH = canReset() ? 560 : 480;
        int px = (game.width() - panelW) / 2;
        int py = (game.height() - panelH) / 2;
        return new Rectangle(px + 34, py + 76 + row * 58, panelW - 68, 50);
    }

    private Rectangle minusBounds(int row) {
        Rectangle rb = rowBounds(row);
        return new Rectangle(rb.x + rb.width - 280, rb.y + 8, 36, 34);
    }

    private Rectangle plusBounds(int row) {
        Rectangle rb = rowBounds(row);
        return new Rectangle(rb.x + rb.width - 50, rb.y + 8, 36, 34);
    }

    private Rectangle resetBounds() {
        int panelW = 720;
        int panelH = 560;
        int px = (game.width() - panelW) / 2;
        int py = (game.height() - panelH) / 2;
        return new Rectangle(px + 34, py + 378, panelW - 68, 46);
    }

    private Rectangle backBounds() {
        int panelH = canReset() ? 560 : 480;
        int py = (game.height() - panelH) / 2;
        return new Rectangle(game.width() / 2 - 120, py + panelH - 84, 240, 42);
    }
}
