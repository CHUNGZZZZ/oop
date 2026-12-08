package com.arcane.fx;

import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.CrimsonLich;
import com.arcane.entity.enemy.Enemy;
import com.arcane.system.DifficultyMode;
import com.arcane.system.ExperienceSystem;
import com.arcane.system.FrenzySystem;
import com.arcane.system.I18n;
import com.arcane.weapon.Weapon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Draws the screen-space HUD: XP, HP, Dash, [Q] Ultimate Fury, Weapon slots,
 * Combat Frenzy rank/streak card, Timer/Mode, Kills, Gold, Mute, and Boss/Mini-Boss bars.
 */
public final class HudRenderer {
    private static final Font TIMER_FONT = new Font("SansSerif", Font.BOLD, 24);
    private static final Font RANK_FONT = new Font("SansSerif", Font.BOLD, 26);
    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final Font SMALL_FONT = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font CHIP_FONT = new Font("SansSerif", Font.BOLD, 11);

    private static final Stroke THIN_STROKE = new BasicStroke(1.2f);
    private static final Stroke MED_STROKE = new BasicStroke(1.6f);
    private static final Color XP_BG = new Color(12, 16, 28, 230);
    private static final Color XP_START = new Color(0x1db96b);
    private static final Color XP_TIP = new Color(220, 255, 235, 190);
    private static final Color XP_BORDER = new Color(70, 90, 130, 140);
    private static final Color HP_BG = new Color(18, 12, 22, 230);
    private static final Color HP_START = new Color(0xb51f3e);
    private static final Color HP_BORDER = new Color(255, 130, 150, 160);
    private static final Color BOSS_BG = new Color(20, 10, 14, 235);
    private static final Color DASH_READY_FILL = new Color(79, 227, 255, 90);
    private static final Color DASH_CHARGE_FILL = new Color(79, 227, 255, 45);
    private static final Color FURY_READY_FILL = new Color(255, 196, 61, 105);
    private static final Color FURY_CHARGE_FILL = new Color(179, 108, 255, 65);

    /** Renders full v2.0 HUD directly from {@link World}. */
    public void render(Graphics2D g, int width, int height, World world, int fps, boolean muted) {
        render(g, width, height, world.player(), world.experience(), world.frenzy(),
                world.elapsedTime(), world.winTime(), world.kills(), world.runGold(),
                world.theme(), world.difficulty(), world.activeBoss(), world.activeMiniBoss(),
                fps, muted);
    }

    /** Backwards-compatible overload with default theme/gold/frenzy values. */
    public void render(Graphics2D g, int width, int height, Player player, ExperienceSystem xp,
                       float elapsedSec, float winSec, int kills, BossGolem boss, int fps) {
        render(g, width, height, player, xp, null, elapsedSec, winSec, kills, 0,
                ArenaTheme.OBSIDIAN_SANCTUM, DifficultyMode.STANDARD, boss, null, fps, true);
    }

    /** Backwards-compatible v1.5 overload. */
    public void render(Graphics2D g, int width, int height, Player player, ExperienceSystem xp,
                       float elapsedSec, float winSec, int kills, int runGold,
                       ArenaTheme theme, BossGolem boss, int fps, boolean muted) {
        render(g, width, height, player, xp, null, elapsedSec, winSec, kills, runGold,
                theme, DifficultyMode.STANDARD, boss, null, fps, muted);
    }

    /** Full HUD pass. */
    public void render(Graphics2D g, int width, int height, Player player, ExperienceSystem xp,
                       FrenzySystem frenzy, float elapsedSec, float winSec, int kills, int runGold,
                       ArenaTheme theme, DifficultyMode difficulty, BossGolem boss,
                       CrimsonLich miniBoss, int fps, boolean muted) {
        // 1. Top full-width XP bar
        int xpH = 12;
        g.setColor(XP_BG);
        g.fillRect(0, 0, width, xpH);
        int fillW = Math.round(width * xp.progress());
        if (fillW > 0) {
            g.setPaint(new GradientPaint(0, 0, XP_START, fillW, 0, Palette.XP_GREEN));
            g.fillRect(0, 0, fillW, xpH);
            g.setColor(XP_TIP);
            g.fillRect(Math.max(0, fillW - 3), 0, 3, xpH);
        }
        g.setColor(XP_BORDER);
        g.drawLine(0, xpH, width, xpH);

        // 2. Top-left row: LV, HP, DASH, [Q] ULT
        RoundRectangle2D lvPill = new RoundRectangle2D.Float(16, 22, 68, 26, 12, 12);
        g.setColor(Palette.PANEL);
        g.fill(lvPill);
        g.setColor(Palette.XP_GREEN);
        g.setStroke(MED_STROKE);
        g.draw(lvPill);
        Text.outlinedCentered(g, I18n.tf("hud.lv", xp.level()), 50, 40, LABEL_FONT, Palette.XP_GREEN);

        int hpX = 92;
        int hpY = 23;
        int hpW = 190;
        int hpH = 24;
        RoundRectangle2D hpBg = new RoundRectangle2D.Float(hpX, hpY, hpW, hpH, 10, 10);
        g.setColor(HP_BG);
        g.fill(hpBg);
        float hpRatio = player.maxHp() > 0 ? Math.max(0f, (float) player.hp() / player.maxHp()) : 0f;
        int hpFill = Math.round((hpW - 4) * hpRatio);
        if (hpFill > 0) {
            g.setPaint(new GradientPaint(hpX, hpY, HP_START, hpX + hpFill, hpY, Palette.HP_RED));
            g.fill(new RoundRectangle2D.Float(hpX + 2, hpY + 2, hpFill, hpH - 4, 8, 8));
        }
        g.setColor(HP_BORDER);
        g.draw(hpBg);
        Text.outlinedCentered(g, I18n.tf("hud.hp", player.hp(), player.maxHp()),
                hpX + hpW / 2f, hpY + 17, LABEL_FONT, Palette.TEXT);

        int dashX = 290;
        int dashY = 23;
        int dashW = 114;
        int dashH = 24;
        RoundRectangle2D dashPill = new RoundRectangle2D.Float(dashX, dashY, dashW, dashH, 10, 10);
        g.setColor(Palette.PANEL);
        g.fill(dashPill);
        float dashRatio = player.dashReadyRatio();
        int dashFill = Math.round((dashW - 4) * dashRatio);
        if (dashFill > 0) {
            g.setColor(dashRatio >= 1f ? DASH_READY_FILL : DASH_CHARGE_FILL);
            g.fill(new RoundRectangle2D.Float(dashX + 2, dashY + 2, dashFill, dashH - 4, 8, 8));
        }
        g.setColor(dashRatio >= 1f ? Palette.ARCANE_CYAN : Palette.TEXT_DIM);
        g.setStroke(THIN_STROKE);
        g.draw(dashPill);
        String dashLabel = dashRatio >= 1f
                ? I18n.t("hud.dash_ready")
                : I18n.tf("hud.dash_cd", player.dashCooldownRemaining());
        Text.outlinedCentered(g, dashLabel, dashX + dashW / 2f, dashY + 16, CHIP_FONT,
                dashRatio >= 1f ? Palette.ARCANE_CYAN : Palette.TEXT_DIM);

        // [Q] Class Ultimate Fury pill
        if (frenzy != null) {
            int ultX = 412;
            int ultY = 23;
            int ultW = 132;
            int ultH = 24;
            RoundRectangle2D ultPill = new RoundRectangle2D.Float(ultX, ultY, ultW, ultH, 10, 10);
            g.setColor(Palette.PANEL);
            g.fill(ultPill);
            float furyRatio = frenzy.furyRatio();
            boolean ultReady = frenzy.isUltimateReady();
            int ultFill = Math.round((ultW - 4) * furyRatio);
            if (ultFill > 0) {
                g.setColor(ultReady ? FURY_READY_FILL : FURY_CHARGE_FILL);
                g.fill(new RoundRectangle2D.Float(ultX + 2, ultY + 2, ultFill, ultH - 4, 8, 8));
            }
            g.setColor(ultReady ? Palette.GOLD : Palette.ARCANE_VIOLET);
            g.setStroke(ultReady ? MED_STROKE : THIN_STROKE);
            g.draw(ultPill);
            String ultLabel = ultReady
                    ? I18n.t("hud.ult_ready")
                    : I18n.tf("hud.ult_pct", Math.round(furyRatio * 100f));
            Text.outlinedCentered(g, ultLabel, ultX + ultW / 2f, ultY + 16, CHIP_FONT,
                    ultReady ? Palette.GOLD : Palette.TEXT);
        }

        // 3. Equipped weapon chips with 16x16 pixel icons (wrap below y=56 before center kills text)
        List<Weapon> weapons = player.weapons();
        int chipX = 16;
        int chipY = 56;
        int maxChipRight = Math.min(520, width / 2 - 125);
        for (int i = 0; i < weapons.size(); i++) {
            Weapon w = weapons.get(i);
            String label = w.isEvolved() ? ("★ " + w.name()) : I18n.tf("hud.weapon_lv", w.name(), w.level());
            Color accent = w.isEvolved() ? Palette.GOLD : Palette.ARCANE_CYAN;
            var icon = UiIconBank.weaponIcon(w.id());
            g.setFont(CHIP_FONT);
            int labelW = g.getFontMetrics().stringWidth(label);
            int iconPad = icon != null ? 20 : 0;
            int tw = labelW + 16 + iconPad;
            if (chipX > 16 && chipX + tw > maxChipRight) {
                chipX = 16;
                chipY += 26;
            }
            RoundRectangle2D chip = new RoundRectangle2D.Float(chipX, chipY, tw, 22, 8, 8);
            g.setColor(Palette.PANEL);
            g.fill(chip);
            g.setColor(accent);
            g.setStroke(w.isEvolved() ? MED_STROKE : THIN_STROKE);
            g.draw(chip);
            if (icon != null) {
                g.drawImage(icon, chipX + 5, chipY + 3, 16, 16, null);
                Text.centered(g, label, chipX + 24 + labelW / 2f, chipY + 15, CHIP_FONT, accent);
            } else {
                Text.centered(g, label, chipX + tw / 2f, chipY + 15, CHIP_FONT, accent);
            }
            chipX += tw + 8;
        }

        // 4. Top-center survival timer & kills + gold
        String timeStr = difficulty != null && difficulty.isEndless()
                ? I18n.tf("hud.endless", formatTime(elapsedSec))
                : formatTime(elapsedSec) + " / " + formatTime(winSec);
        Text.outlinedCentered(g, timeStr, width / 2f, 40, TIMER_FONT, Palette.TEXT);
        Text.outlinedCentered(g, I18n.tf("hud.kills_gold", kills, runGold),
                width / 2f, 61, LABEL_FONT, Palette.GOLD);

        // 5. Top-right status tag (Theme • Mode • Audio • FPS) + Combat Frenzy card
        String modeTag = (difficulty != null ? difficulty.displayName() : DifficultyMode.STANDARD.displayName()).toUpperCase();
        String sfxTag = I18n.t(muted ? "hud.sfx_off" : "hud.sfx_on");
        String rightText = theme.displayName() + "  •  " + modeTag + "  •  [V] " + sfxTag + "  •  " + fps + " FPS";
        g.setFont(SMALL_FONT);
        int rtw = g.getFontMetrics().stringWidth(rightText);
        Text.outlined(g, rightText, width - 16 - rtw, 34, SMALL_FONT, Palette.TEXT_DIM);

        if (frenzy != null) {
            renderFrenzyCard(g, width, frenzy);
        }

        // 6. Boss & Mid-Boss HP bars at bottom-center
        int nextBarY = height - 48;
        if (boss != null && boss.isAlive()) {
            String title = boss.phase() == 3
                    ? I18n.t("hud.boss_enraged")
                    : I18n.tf("hud.boss_title", boss.phase());
            drawEnemyBar(g, width, nextBarY, title, boss, Palette.EMBER, Palette.BLOOD, Palette.GOLD, true);
            nextBarY -= 54;
        }
        if (miniBoss != null && miniBoss.isAlive()) {
            drawEnemyBar(g, width, nextBarY, I18n.t("hud.miniboss_title"), miniBoss,
                    Palette.ARCANE_VIOLET, Palette.BLOOD, Palette.ARCANE_VIOLET, false);
        }
    }

    private void renderFrenzyCard(Graphics2D g, int width, FrenzySystem frenzy) {
        FrenzySystem.Rank rank = frenzy.rank();
        int cardW = 248;
        int cardH = 44;
        int cx = width - 16 - cardW;
        int cy = 46;
        RoundRectangle2D card = new RoundRectangle2D.Float(cx, cy, cardW, cardH, 10, 10);
        g.setColor(Palette.PANEL);
        g.fill(card);
        g.setColor(rank.color());
        g.setStroke(rank == FrenzySystem.Rank.S ? MED_STROKE : THIN_STROKE);
        g.draw(card);

        Text.outlinedCentered(g, rank.label(), cx + 24, cy + 29, RANK_FONT, rank.color());
        int spdPct = Math.round(rank.attackSpeedBonus() * 100f);
        int lootPct = Math.round((rank.rewardMultiplier() - 1f) * 100f);
        Text.outlined(g, I18n.tf("hud.frenzy_title", frenzy.streak()), cx + 48, cy + 18, CHIP_FONT, Palette.TEXT);
        Text.outlined(g, I18n.tf("hud.frenzy_bonus", spdPct, lootPct), cx + 48, cy + 32, SMALL_FONT, rank.color());

        int barW = cardW - 12;
        int barFill = Math.round(barW * frenzy.streakTimerRatio());
        if (barFill > 0) {
            g.setColor(rank.color());
            g.fillRect(cx + 6, cy + cardH - 5, barFill, 2);
        }
    }

    private static void drawEnemyBar(Graphics2D g, int width, int y, String title, Enemy target,
                                     Color titleColor, Color gradLeft, Color gradRight, boolean bossNotches) {
        int bw = 460;
        int bh = 22;
        int bx = (width - bw) / 2;
        Text.outlinedCentered(g, title, width / 2f, y - 8, LABEL_FONT, titleColor);
        RoundRectangle2D bg = new RoundRectangle2D.Float(bx, y, bw, bh, 10, 10);
        g.setColor(BOSS_BG);
        g.fill(bg);
        float ratio = target.maxHp() > 0 ? Math.max(0f, (float) target.hp() / target.maxHp()) : 0f;
        int fill = Math.round((bw - 4) * ratio);
        if (fill > 0) {
            g.setPaint(new GradientPaint(bx, y, gradLeft, bx + fill, y, gradRight));
            g.fill(new RoundRectangle2D.Float(bx + 2, y + 2, fill, bh - 4, 8, 8));
        }
        if (bossNotches) {
            g.setColor(BOSS_BG);
            int n1 = bx + Math.round(bw * 0.30f);
            int n2 = bx + Math.round(bw * 0.65f);
            g.fillRect(n1, y + 2, 2, bh - 4);
            g.fillRect(n2, y + 2, 2, bh - 4);
        }
        g.setColor(gradRight);
        g.setStroke(MED_STROKE);
        g.draw(bg);
    }

    /** Formats seconds as MM:SS. */
    public static String formatTime(float seconds) {
        int total = Math.max(0, (int) seconds);
        int m = total / 60;
        int s = total % 60;
        return String.format("%02d:%02d", m, s);
    }
}
