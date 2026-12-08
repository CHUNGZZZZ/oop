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
import com.arcane.system.WeatherEvent;
import com.arcane.weapon.Weapon;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Handcrafted retro pixel-art HUD: stepped XP/HP/Dash/Ultimate gauges,
 * Legendary/Evolved weapon chips, Fusion Core & Phoenix Revive counters,
 * 2P Co-op partner health bar, Boss Rush wave display, Combat Frenzy box,
 * and segmented Boss/Mini-Boss bars.
 */
public final class HudRenderer {
    private static final Font TIMER_FONT = PixelUi.bold(22);
    private static final Font RANK_FONT = PixelUi.bold(26);
    private static final Font LABEL_FONT = PixelUi.bold(13);
    private static final Font SMALL_FONT = PixelUi.bold(11);
    private static final Font CHIP_FONT = PixelUi.bold(11);

    /** Renders full v4.0 HUD directly from {@link World}. */
    public void render(Graphics2D g, int width, int height, World world, int fps, boolean muted) {
        int rushWave = world.difficulty().isBossRush() ? world.spawner().bossRushWave() : 0;
        renderFull(g, width, height, world.player(), world.player2(), world.experience(), world.frenzy(),
                world.elapsedTime(), world.winTime(), world.kills(), world.runGold(),
                world.theme(), world.difficulty(), rushWave, world.activeWeather(),
                world.weatherRemainingRatio(), world.activeBoss(), world.activeMiniBoss(), fps, muted);
    }

    /** Backwards-compatible overload with default theme/gold/frenzy values. */
    public void render(Graphics2D g, int width, int height, Player player, ExperienceSystem xp,
                       float elapsedSec, float winSec, int kills, BossGolem boss, int fps) {
        renderFull(g, width, height, player, null, xp, null, elapsedSec, winSec, kills, 0,
                ArenaTheme.OBSIDIAN_SANCTUM, DifficultyMode.STANDARD, 0, WeatherEvent.NONE, 0f,
                boss, null, fps, true);
    }

    /** Backwards-compatible v1.5 overload. */
    public void render(Graphics2D g, int width, int height, Player player, ExperienceSystem xp,
                       float elapsedSec, float winSec, int kills, int runGold,
                       ArenaTheme theme, BossGolem boss, int fps, boolean muted) {
        renderFull(g, width, height, player, null, xp, null, elapsedSec, winSec, kills, runGold,
                theme, DifficultyMode.STANDARD, 0, WeatherEvent.NONE, 0f, boss, null, fps, muted);
    }

    /** Backwards-compatible v2.0 overload. */
    public void render(Graphics2D g, int width, int height, Player player, ExperienceSystem xp,
                       FrenzySystem frenzy, float elapsedSec, float winSec, int kills, int runGold,
                       ArenaTheme theme, DifficultyMode difficulty, BossGolem boss,
                       CrimsonLich miniBoss, int fps, boolean muted) {
        renderFull(g, width, height, player, null, xp, frenzy, elapsedSec, winSec, kills, runGold,
                theme, difficulty, 0, WeatherEvent.NONE, 0f, boss, miniBoss, fps, muted);
    }

    private void renderFull(Graphics2D g, int width, int height, Player player, Player player2,
                            ExperienceSystem xp, FrenzySystem frenzy, float elapsedSec, float winSec,
                            int kills, int runGold, ArenaTheme theme, DifficultyMode difficulty,
                            int bossRushWave, WeatherEvent weather, float weatherRatio,
                            BossGolem boss, CrimsonLich miniBoss, int fps, boolean muted) {
        // 1. Top full-width segmented pixel XP bar
        PixelUi.drawBar(g, 0, 0, width, 12, xp.progress(), PixelUi.JADE, PixelUi.BG_DARK, 12);

        // 2. Top-left row: LV, HP, DASH, [Q] ULT
        PixelUi.drawPanel(g, 14, 18, 66, 28, PixelUi.PANEL_FILL, PixelUi.JADE, false);
        PixelUi.drawCentered(g, I18n.tf("hud.lv", xp.level()), 47, 37, LABEL_FONT, PixelUi.JADE);

        int hpX = 86;
        int hpY = 19;
        int hpW = 186;
        int hpH = 26;
        float hpRatio = player.maxHp() > 0 ? Math.max(0f, (float) player.hp() / player.maxHp()) : 0f;
        PixelUi.drawBar(g, hpX, hpY, hpW, hpH, hpRatio, PixelUi.CRIMSON, PixelUi.PANEL_INSET, 5);
        String hpLabel = player2 != null
                ? I18n.tf("hud.p1_hp", player.hp(), player.maxHp())
                : I18n.tf("hud.hp", player.hp(), player.maxHp());
        PixelUi.drawCentered(g, hpLabel, hpX + hpW / 2, hpY + 18, LABEL_FONT, PixelUi.PARCHMENT);

        int dashX = 278;
        int dashY = 19;
        int dashW = 108;
        int dashH = 26;
        float dashRatio = player.dashReadyRatio();
        PixelUi.drawBar(g, dashX, dashY, dashW, dashH, dashRatio,
                dashRatio >= 1f ? PixelUi.FROST : new Color(0x28566b), PixelUi.PANEL_INSET, 0);
        String dashLabel = dashRatio >= 1f
                ? I18n.t("hud.dash_ready")
                : I18n.tf("hud.dash_cd", player.dashCooldownRemaining());
        PixelUi.drawCentered(g, dashLabel, dashX + dashW / 2, dashY + 18, CHIP_FONT,
                dashRatio >= 1f ? Color.WHITE : PixelUi.ASH);

        if (frenzy != null) {
            int ultX = 392;
            int ultY = 19;
            int ultW = 128;
            int ultH = 26;
            float furyRatio = frenzy.furyRatio();
            boolean ultReady = frenzy.isUltimateReady();
            PixelUi.drawBar(g, ultX, ultY, ultW, ultH, furyRatio,
                    ultReady ? PixelUi.GOLD : PixelUi.AMETHYST, PixelUi.PANEL_INSET, 0);
            String ultLabel = ultReady
                    ? I18n.t("hud.ult_ready")
                    : I18n.tf("hud.ult_pct", Math.round(furyRatio * 100f));
            PixelUi.drawCentered(g, ultLabel, ultX + ultW / 2, ultY + 18, CHIP_FONT,
                    ultReady ? Color.WHITE : PixelUi.PARCHMENT);
        }

        // 3. Equipped weapon chips + Phoenix Revive & Fusion Core counters
        List<Weapon> weapons = player.weapons();
        int chipX = 14;
        int chipY = 52;
        int maxChipRight = Math.min(520, width / 2 - 140);
        for (int i = 0; i < weapons.size(); i++) {
            Weapon w = weapons.get(i);
            String prefix = w.isLegendary() ? "[*] " : (w.isEvolved() ? "[+] " : "");
            String label = w.isEvolved() ? (prefix + w.name()) : I18n.tf("hud.weapon_lv", w.name(), w.level());
            Color accent = w.isLegendary() ? PixelUi.MYTHIC : (w.isEvolved() ? PixelUi.GOLD : PixelUi.FROST);
            var icon = UiIconBank.weaponIcon(w.id());
            g.setFont(CHIP_FONT);
            int labelW = g.getFontMetrics().stringWidth(label);
            int iconPad = icon != null ? 20 : 0;
            int tw = labelW + 16 + iconPad;
            if (chipX > 14 && chipX + tw > maxChipRight) {
                chipX = 14;
                chipY += 26;
            }
            PixelUi.drawPanel(g, chipX, chipY, tw, 24, PixelUi.PANEL_FILL, accent, false);
            if (icon != null) {
                g.drawImage(icon, chipX + 5, chipY + 4, 16, 16, null);
                PixelUi.drawText(g, label, chipX + 24, chipY + 16, CHIP_FONT, accent);
            } else {
                PixelUi.drawCentered(g, label, chipX + tw / 2, chipY + 16, CHIP_FONT, accent);
            }
            chipX += tw + 6;
        }

        if (player.revivesRemaining() > 0) {
            String revTxt = I18n.tf("hud.revives", player.revivesRemaining());
            g.setFont(CHIP_FONT);
            int rw = g.getFontMetrics().stringWidth(revTxt) + 16;
            if (chipX > 14 && chipX + rw > maxChipRight) {
                chipX = 14;
                chipY += 26;
            }
            PixelUi.drawPanel(g, chipX, chipY, rw, 24, PixelUi.PANEL_FILL, PixelUi.JADE, false);
            PixelUi.drawCentered(g, revTxt, chipX + rw / 2, chipY + 16, CHIP_FONT, PixelUi.JADE);
            chipX += rw + 6;
        }
        if (player.fusionCores() > 0) {
            String coreTxt = I18n.tf("hud.cores", player.fusionCores());
            g.setFont(CHIP_FONT);
            int cw = g.getFontMetrics().stringWidth(coreTxt) + 16;
            if (chipX > 14 && chipX + cw > maxChipRight) {
                chipX = 14;
                chipY += 26;
            }
            PixelUi.drawPanel(g, chipX, chipY, cw, 24, PixelUi.PANEL_FILL, PixelUi.MYTHIC, false);
            PixelUi.drawCentered(g, coreTxt, chipX + cw / 2, chipY + 16, CHIP_FONT, PixelUi.MYTHIC);
            chipX += cw + 6;
        }
        if (player.aegisShields() > 0) {
            String shTxt = I18n.tf("hud.aegis", player.aegisShields());
            g.setFont(CHIP_FONT);
            int sw = g.getFontMetrics().stringWidth(shTxt) + 16;
            if (chipX > 14 && chipX + sw > maxChipRight) {
                chipX = 14;
                chipY += 26;
            }
            PixelUi.drawPanel(g, chipX, chipY, sw, 24, PixelUi.PANEL_FILL, PixelUi.FROST, false);
            PixelUi.drawCentered(g, shTxt, chipX + sw / 2, chipY + 16, CHIP_FONT, PixelUi.FROST);
            chipX += sw + 6;
        }
        if (player.phoenixBuffTimer() > 0f) {
            String wTxt = I18n.tf("hud.wrath", (int) Math.ceil(player.phoenixBuffTimer()));
            g.setFont(CHIP_FONT);
            int ww = g.getFontMetrics().stringWidth(wTxt) + 16;
            if (chipX > 14 && chipX + ww > maxChipRight) {
                chipX = 14;
                chipY += 26;
            }
            PixelUi.drawPanel(g, chipX, chipY, ww, 24, PixelUi.PANEL_FILL, PixelUi.GOLD, false);
            PixelUi.drawCentered(g, wTxt, chipX + ww / 2, chipY + 16, CHIP_FONT, PixelUi.GOLD);
        }

        // 4. Top-center Timer / Boss Rush Wave & Kills + Gold stone plaque
        String timeStr;
        Color timerCol = PixelUi.PARCHMENT;
        if (difficulty != null && difficulty.isBossRush()) {
            int waveDisplay = Math.max(1, bossRushWave);
            timeStr = I18n.tf("hud.boss_rush_wave", waveDisplay, 5, formatTime(elapsedSec));
            timerCol = PixelUi.MYTHIC;
        } else if (difficulty != null && difficulty.isEndless()) {
            timeStr = I18n.tf("hud.endless", formatTime(elapsedSec));
            timerCol = PixelUi.AMETHYST;
        } else {
            timeStr = formatTime(elapsedSec) + " / " + formatTime(winSec);
        }
        int plaqueW = 244;
        int plaqueX = (width - plaqueW) / 2;
        PixelUi.drawPanel(g, plaqueX, 16, plaqueW, 52, PixelUi.PANEL_FILL, PixelUi.BORDER_STONE, false);
        PixelUi.drawCentered(g, timeStr, width / 2, 40, TIMER_FONT, timerCol);
        PixelUi.drawCentered(g, I18n.tf("hud.kills_gold", kills, runGold),
                width / 2, 59, LABEL_FONT, PixelUi.GOLD);

        if (weather != null && weather != WeatherEvent.NONE) {
            int ww = 290;
            int wx = (width - ww) / 2;
            PixelUi.drawPanel(g, wx, 72, ww, 26, PixelUi.PANEL_FILL, weather.accent(), false);
            PixelUi.drawCentered(g, weather.title(), width / 2, 87, SMALL_FONT, weather.accent());
            int barW = Math.round((ww - 16) * Math.max(0f, Math.min(1f, weatherRatio)));
            if (barW > 0) {
                g.setColor(weather.accent());
                g.fillRect(wx + 8, 93, barW, 2);
            }
        }

        // 5. Top-right status strip + Combat Frenzy card
        String modeTag = (difficulty != null ? difficulty.displayName() : DifficultyMode.STANDARD.displayName()).toUpperCase();
        String sfxTag = I18n.t(muted ? "hud.sfx_off" : "hud.sfx_on");
        String rightText = theme.displayName() + " | " + modeTag + " | [V] " + sfxTag + " | " + fps + " FPS";
        g.setFont(SMALL_FONT);
        int rtw = g.getFontMetrics().stringWidth(rightText);
        PixelUi.drawText(g, rightText, width - 14 - rtw, 30, SMALL_FONT, PixelUi.ASH);

        if (frenzy != null) {
            renderFrenzyCard(g, width, frenzy);
        }

        // 6. Optional 2P Co-op Partner HUD box at bottom-left
        if (player2 != null) {
            int p2X = 14;
            int p2Y = height - 54;
            int p2W = 212;
            PixelUi.drawPanel(g, p2X, p2Y, p2W, 40, PixelUi.PANEL_FILL,
                    player2.isDead() ? PixelUi.CRIMSON : PixelUi.JADE, false);
            float p2Ratio = player2.maxHp() > 0 ? Math.max(0f, (float) player2.hp() / player2.maxHp()) : 0f;
            PixelUi.drawBar(g, p2X + 8, p2Y + 8, p2W - 16, 24, p2Ratio,
                    PixelUi.JADE, PixelUi.PANEL_INSET, 5);
            String p2Label = player2.isDead()
                    ? I18n.t("hud.p2_downed")
                    : I18n.tf("hud.p2_hp", player2.hp(), player2.maxHp());
            PixelUi.drawCentered(g, p2Label, p2X + p2W / 2, p2Y + 25, CHIP_FONT, PixelUi.PARCHMENT);
        }

        // 7. Boss & Mid-Boss HP bars at bottom-center
        int nextBarY = height - 46;
        if (boss != null && boss.isAlive()) {
            String title = boss.phase() == 3
                    ? I18n.t("hud.boss_enraged")
                    : I18n.tf("hud.boss_title", boss.phase());
            drawEnemyBar(g, width, nextBarY, title, boss, PixelUi.MYTHIC, PixelUi.CRIMSON, true);
            nextBarY -= 54;
        }
        if (miniBoss != null && miniBoss.isAlive()) {
            drawEnemyBar(g, width, nextBarY, I18n.t("hud.miniboss_title"), miniBoss,
                    PixelUi.AMETHYST, PixelUi.AMETHYST, false);
        }
    }

    private void renderFrenzyCard(Graphics2D g, int width, FrenzySystem frenzy) {
        FrenzySystem.Rank rank = frenzy.rank();
        int cardW = 252;
        int cardH = 48;
        int cx = width - 14 - cardW;
        int cy = 40;
        PixelUi.drawPanel(g, cx, cy, cardW, cardH, PixelUi.PANEL_FILL, rank.color(), false);

        PixelUi.drawCentered(g, rank.label(), cx + 26, cy + 31, RANK_FONT, rank.color());
        int spdPct = Math.round(rank.attackSpeedBonus() * 100f);
        int lootPct = Math.round((rank.rewardMultiplier() - 1f) * 100f);
        PixelUi.drawText(g, I18n.tf("hud.frenzy_title", frenzy.streak()), cx + 50, cy + 19, CHIP_FONT, PixelUi.PARCHMENT);
        PixelUi.drawText(g, I18n.tf("hud.frenzy_bonus", spdPct, lootPct), cx + 50, cy + 34, SMALL_FONT, rank.color());

        int barW = cardW - 14;
        int barFill = Math.round(barW * frenzy.streakTimerRatio());
        if (barFill > 0) {
            g.setColor(rank.color());
            g.fillRect(cx + 7, cy + cardH - 7, barFill, 3);
        }
    }

    private static void drawEnemyBar(Graphics2D g, int width, int y, String title, Enemy target,
                                     Color titleColor, Color fillColor, boolean bossNotches) {
        int bw = 470;
        int bh = 24;
        int bx = (width - bw) / 2;
        PixelUi.drawCentered(g, title, width / 2, y - 6, LABEL_FONT, titleColor);
        float ratio = target.maxHp() > 0 ? Math.max(0f, (float) target.hp() / target.maxHp()) : 0f;
        PixelUi.drawBar(g, bx, y, bw, bh, ratio, fillColor, PixelUi.BG_DARK, 0);
        if (bossNotches) {
            g.setColor(PixelUi.BORDER_INK);
            g.fillRect(bx + Math.round(bw * 0.30f), y + 2, 2, bh - 4);
            g.fillRect(bx + Math.round(bw * 0.65f), y + 2, 2, bh - 4);
        }
        PixelUi.drawCentered(g, target.hp() + " / " + target.maxHp(), width / 2, y + 17, SMALL_FONT, Color.WHITE);
    }

    /** Formats seconds as MM:SS. */
    public static String formatTime(float seconds) {
        int total = Math.max(0, (int) seconds);
        int m = total / 60;
        int s = total % 60;
        return String.format("%02d:%02d", m, s);
    }
}
