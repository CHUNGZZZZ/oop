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

    private static final int ROW_COUNT = 5;

    private final Game game;
    private final GameState returnTo;
    private int selectedRow;

    public SettingsState(Game game, GameState returnTo) {
        this.game = game;
        this.returnTo = returnTo;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) {
            goBack();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_UP) || in.wasPressed(KeyEvent.VK_W)) {
            selectedRow = (selectedRow + ROW_COUNT - 1) % ROW_COUNT;
        }
        if (in.wasPressed(KeyEvent.VK_DOWN) || in.wasPressed(KeyEvent.VK_S)) {
            selectedRow = (selectedRow + 1) % ROW_COUNT;
        }
        if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) {
            adjustRow(selectedRow, -1);
        }
        if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) {
            adjustRow(selectedRow, +1);
        }
        if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) {
            if (selectedRow >= 2) {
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
            for (int r = 0; r < ROW_COUNT; r++) {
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

        int panelW = 700;
        int panelH = 490;
        int px = (w - panelW) / 2;
        int py = (h - panelH) / 2;
        PixelUi.drawPanel(g, px, py, panelW, panelH, PixelUi.GOLD);

        PixelUi.drawTitle(g, I18n.t("settings.title"), w / 2, py + 54,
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

        Rectangle back = backBounds();
        PixelUi.drawButton(g, back.x, back.y, back.width, back.height,
                I18n.t("settings.back"), VAL_FONT, PixelUi.BORDER_LIGHT,
                back.contains(mx, my), false);

        PixelUi.drawCentered(g, I18n.t("settings.hint"), w / 2, py + panelH - 18, HINT_FONT, PixelUi.ASH);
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
        int panelW = 700;
        int panelH = 490;
        int px = (game.width() - panelW) / 2;
        int py = (game.height() - panelH) / 2;
        return new Rectangle(px + 34, py + 84 + row * 62, panelW - 68, 52);
    }

    private Rectangle minusBounds(int row) {
        Rectangle rb = rowBounds(row);
        return new Rectangle(rb.x + rb.width - 280, rb.y + 9, 36, 34);
    }

    private Rectangle plusBounds(int row) {
        Rectangle rb = rowBounds(row);
        return new Rectangle(rb.x + rb.width - 50, rb.y + 9, 36, 34);
    }

    private Rectangle backBounds() {
        int panelH = 490;
        int py = (game.height() - panelH) / 2;
        return new Rectangle(game.width() / 2 - 120, py + panelH - 80, 240, 42);
    }
}
