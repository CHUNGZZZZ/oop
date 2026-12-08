package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.PixelUi;
import com.arcane.fx.UiIconBank;
import com.arcane.system.I18n;
import com.arcane.system.RunStats;
import com.arcane.system.ScoreManager;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Map;

/**
 * Shared retro pixel-art end-of-run summary screen (Victory & Game Over)
 * featuring run records alongside a Per-Weapon Damage Breakdown Bar Chart.
 */
public abstract class EndState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(44);
    private static final Font SUB_FONT = PixelUi.bold(15);
    private static final Font SEC_FONT = PixelUi.bold(16);
    private static final Font STAT_FONT = PixelUi.bold(17);
    private static final Font BAR_FONT = PixelUi.bold(13);
    private static final Font REC_FONT = PixelUi.bold(13);
    private static final Font BTN_FONT = PixelUi.bold(16);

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
        } else if (in.wasClicked()) {
            if (playAgainBtn().contains(in.mouseX(), in.mouseY())) {
                game.startNewRun(System.nanoTime());
            } else if (menuBtn().contains(in.mouseX(), in.mouseY())) {
                game.showMenu();
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        world.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(6, 7, 14, 210));
        g.fillRect(0, 0, w, h);

        int cx = w / 2;
        Color accent = accent();

        PixelUi.drawTitle(g, heading(), cx, 96, TITLE_FONT, accent, PixelUi.BORDER_INK);
        PixelUi.drawCentered(g, subtitle(), cx, 128, SUB_FONT, PixelUi.ASH);

        // Two side-by-side stone panels: Left = Run Summary, Right = Damage Breakdown Chart
        int leftW = 470;
        int rightW = 580;
        int gap = 24;
        int totalW = leftW + gap + rightW;
        int leftX = (w - totalW) / 2;
        int rightX = leftX + leftW + gap;
        int panelY = 158;
        int panelH = 408;

        // Left Panel: Run Summary
        PixelUi.drawPanel(g, leftX, panelY, leftW, panelH, PixelUi.PANEL_FILL, accent, true);
        int lcx = leftX + leftW / 2;
        if (newBest) {
            PixelUi.drawPanel(g, lcx - 110, panelY + 18, 220, 26, PixelUi.PANEL_INSET, PixelUi.GOLD, false);
            PixelUi.drawCentered(g, I18n.t("end.new_record"), lcx, panelY + 36, REC_FONT, PixelUi.GOLD);
        } else {
            PixelUi.drawCentered(g, world.difficulty().displayName().toUpperCase(),
                    lcx, panelY + 38, SEC_FONT, world.difficulty().accent());
        }

        drawStatRow(g, leftX + 28, panelY + 74, leftW - 56,
                I18n.tf("end.time", HudRenderer.formatTime(world.elapsedTime())), PixelUi.PARCHMENT);
        drawStatRow(g, leftX + 28, panelY + 126, leftW - 56,
                I18n.tf("end.kills", world.kills()), PixelUi.PARCHMENT);
        drawStatRow(g, leftX + 28, panelY + 178, leftW - 56,
                I18n.tf("end.level", world.experience().level()), PixelUi.JADE);
        drawStatRow(g, leftX + 28, panelY + 230, leftW - 56,
                I18n.tf("end.gold", world.runGold(), game.meta().gold()), PixelUi.GOLD);

        ScoreManager s = game.scores();
        PixelUi.drawPanel(g, leftX + 24, panelY + panelH - 96, leftW - 48, 74,
                PixelUi.PANEL_INSET, PixelUi.BORDER_STONE, false);
        PixelUi.drawCentered(g, I18n.t("menu.records"), lcx, panelY + panelH - 68, REC_FONT, PixelUi.GOLD);
        PixelUi.drawCentered(g, I18n.tf("end.all_time",
                HudRenderer.formatTime(s.bestTime()), s.bestKills(), s.victories()),
                lcx, panelY + panelH - 42, REC_FONT, PixelUi.ASH);

        // Right Panel: Per-Weapon Damage Breakdown Chart
        PixelUi.drawPanel(g, rightX, panelY, rightW, panelH, PixelUi.PANEL_FILL, PixelUi.BORDER_LIGHT, true);
        int rcx = rightX + rightW / 2;
        PixelUi.drawCentered(g, I18n.t("end.damage_chart"), rcx, panelY + 36, SEC_FONT, PixelUi.GOLD);

        RunStats stats = world.runStats();
        List<Map.Entry<String, Integer>> rows = stats.sortedBreakdown();
        long totalDmg = stats.totalDamage();
        if (rows.isEmpty() || totalDmg <= 0L) {
            PixelUi.drawCentered(g, I18n.t("end.no_damage"), rcx, panelY + panelH / 2, STAT_FONT, PixelUi.ASH);
        } else {
            long topDmg = Math.max(1L, rows.get(0).getValue());
            int shown = Math.min(6, rows.size());
            int rowY = panelY + 62;
            for (int i = 0; i < shown; i++) {
                String id = rows.get(i).getKey();
                long dmg = rows.get(i).getValue();
                int pct = (int) Math.round((dmg * 100.0) / totalDmg);
                float ratio = (float) dmg / topDmg;

                int rx = rightX + 24;
                int rw = rightW - 48;
                var icon = UiIconBank.weaponIcon(id);
                int textStartX = rx;
                if (icon != null) {
                    g.drawImage(icon, rx, rowY + 2, 18, 18, null);
                    textStartX = rx + 24;
                }
                Color barCol = colorForSource(id);
                PixelUi.drawText(g, labelForSource(id), textStartX, rowY + 16, BAR_FONT, PixelUi.PARCHMENT);

                String dmgText = String.format("%,d (%d%%)", dmg, pct);
                g.setFont(BAR_FONT);
                int dw = g.getFontMetrics().stringWidth(dmgText);
                PixelUi.drawText(g, dmgText, rx + rw - dw, rowY + 16, BAR_FONT, barCol);

                PixelUi.drawBar(g, rx, rowY + 22, rw, 16, ratio, barCol, PixelUi.PANEL_INSET, 0);
                rowY += 50;
            }
            PixelUi.drawCentered(g, I18n.tf("end.total_damage", totalDmg),
                    rcx, panelY + panelH - 18, REC_FONT, PixelUi.ASH);
        }

        // Bottom Action Buttons
        int mx = game.input().mouseX();
        int my = game.input().mouseY();
        Rectangle playBtn = playAgainBtn();
        PixelUi.drawButton(g, playBtn.x, playBtn.y, playBtn.width, playBtn.height,
                I18n.t("end.play_again"), BTN_FONT, PixelUi.GOLD, playBtn.contains(mx, my), true);

        Rectangle mBtn = menuBtn();
        PixelUi.drawButton(g, mBtn.x, mBtn.y, mBtn.width, mBtn.height,
                I18n.t("end.main_menu"), BTN_FONT, PixelUi.FROST, mBtn.contains(mx, my), false);
    }

    private void drawStatRow(Graphics2D g, int x, int y, int w, String text, Color col) {
        PixelUi.drawPanel(g, x, y, w, 40, PixelUi.PANEL_INSET, PixelUi.BORDER_SHADOW, false);
        PixelUi.drawCentered(g, text, x + w / 2, y + 26, STAT_FONT, col);
    }

    private static String labelForSource(String id) {
        return switch (id) {
            case "magic_bolt" -> I18n.t("weapon.magic_bolt.name");
            case "orbit_blades" -> I18n.t("weapon.orbit_blades.name");
            case "chain_lightning" -> I18n.t("weapon.chain_lightning.name");
            case "runic_chakram" -> I18n.t("weapon.runic_chakram.name");
            case "inferno_meteor" -> I18n.t("weapon.inferno_meteor.name");
            case "frost_nova" -> I18n.t("weapon.frost_nova.name");
            case "astral_oblivion" -> "[*] " + I18n.t("weapon.astral_oblivion.name");
            case "glacial_maelstrom" -> "[*] " + I18n.t("weapon.glacial_maelstrom.name");
            case "solar_eclipse" -> "[*] " + I18n.t("weapon.solar_eclipse.name");
            case "ultimate" -> I18n.t("end.src.ultimate");
            case "phoenix_revive" -> I18n.t("end.src.phoenix");
            default -> I18n.t("end.src.other");
        };
    }

    private static Color colorForSource(String id) {
        return switch (id) {
            case "astral_oblivion", "glacial_maelstrom", "solar_eclipse" -> PixelUi.MYTHIC;
            case "ultimate", "phoenix_revive" -> PixelUi.GOLD;
            case "inferno_meteor" -> PixelUi.CRIMSON;
            case "frost_nova" -> PixelUi.FROST;
            case "chain_lightning" -> PixelUi.AMETHYST;
            default -> PixelUi.JADE;
        };
    }

    private Rectangle playAgainBtn() {
        return new Rectangle(game.width() / 2 - 260, 596, 244, 48);
    }

    private Rectangle menuBtn() {
        return new Rectangle(game.width() / 2 + 16, 596, 244, 48);
    }
}
