package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.PixelUi;
import com.arcane.fx.UiIconBank;
import com.arcane.fx.WorldSpriteBank;
import com.arcane.system.I18n;
import com.arcane.system.MetaProgression;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;

/**
 * Handcrafted pixel-art Permanent Arcane Shop:
 * - 6 Permanent Blessings (3x2 grid): Vitality, Haste, Mastery, Greed, Revival, Rune Armor
 * - 2 Unlockable Arenas (Frozen Crypt, Ember Ruins) + Unlockable 4th Class (Shadow Reaper)
 */
public final class ShopState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(32);
    private static final Font GOLD_FONT = PixelUi.bold(17);
    private static final Font SEC_FONT = PixelUi.bold(14);
    private static final Font ITEM_FONT = PixelUi.bold(15);
    private static final Font DESC_FONT = PixelUi.regular(12);
    private static final Font COST_FONT = PixelUi.bold(13);

    private static final int STAT_W = 376;
    private static final int STAT_H = 136;
    private static final int GAP_X = 18;
    private static final int GAP_Y = 14;
    private static final int STAT_START_Y = 122;
    private static final int UNLOCK_Y = 448;
    private static final int UNLOCK_H = 156;

    private final Game game;
    private int hoveredSlot = -1;

    public ShopState(Game game) {
        this.game = game;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        hoveredSlot = slotAt(in.mouseX(), in.mouseY());

        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_B)) {
            game.showMenu();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_1)) buyStat(0);
        else if (in.wasPressed(KeyEvent.VK_2)) buyStat(1);
        else if (in.wasPressed(KeyEvent.VK_3)) buyStat(2);
        else if (in.wasPressed(KeyEvent.VK_4)) buyStat(3);
        else if (in.wasPressed(KeyEvent.VK_5)) buyStat(4);
        else if (in.wasPressed(KeyEvent.VK_6)) buyStat(5);
        else if (in.wasPressed(KeyEvent.VK_7)) buyOrSelectTheme(ArenaTheme.FROZEN_CRYPT);
        else if (in.wasPressed(KeyEvent.VK_8)) buyOrSelectTheme(ArenaTheme.EMBER_RUINS);
        else if (in.wasPressed(KeyEvent.VK_9)) buyOrSelectReaper();
        else if (in.wasClicked()) {
            if (hoveredSlot >= 0 && hoveredSlot < 6) {
                buyStat(hoveredSlot);
            } else if (hoveredSlot == 6) {
                buyOrSelectTheme(ArenaTheme.FROZEN_CRYPT);
            } else if (hoveredSlot == 7) {
                buyOrSelectTheme(ArenaTheme.EMBER_RUINS);
            } else if (hoveredSlot == 8) {
                buyOrSelectReaper();
            } else if (hoveredSlot == 9 || backBounds().contains(in.mouseX(), in.mouseY())) {
                game.showMenu();
            }
        }
    }

    private void buyStat(int idx) {
        MetaProgression.MetaStat[] stats = MetaProgression.MetaStat.values();
        if (idx >= 0 && idx < stats.length && game.meta().buyUpgrade(stats[idx], game.config())) {
            game.sound().play(SoundEffect.CHEST);
        }
    }

    private void buyOrSelectTheme(ArenaTheme theme) {
        if (game.meta().unlockTheme(theme, game.config())) {
            game.sound().play(SoundEffect.CHEST);
        }
    }

    private void buyOrSelectReaper() {
        if (game.meta().unlockClass(CharacterClass.SHADOW_REAPER, game.config())) {
            game.sound().play(SoundEffect.EVOLVE);
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        int cx = w / 2;
        int mx = game.input().mouseX();
        int my = game.input().mouseY();

        PixelUi.drawBackdrop(g, w, h, PixelUi.BG_DARK);

        // Header + Gold Plaque + Back button
        PixelUi.drawTitle(g, I18n.t("shop.title"), cx, 48, TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);

        String goldText = I18n.tf("shop.gold", game.meta().gold());
        int gpW = 240;
        PixelUi.drawPanel(g, cx - gpW / 2, 58, gpW, 32, PixelUi.PANEL_INSET, PixelUi.GOLD_DARK, false);
        var coin = WorldSpriteBank.goldCoin();
        if (coin != null) {
            g.drawImage(coin, cx - gpW / 2 + 12, 65, 18, 18, null);
        }
        PixelUi.drawCentered(g, goldText, cx + 6, 79, GOLD_FONT, PixelUi.GOLD);

        Rectangle back = backBounds();
        PixelUi.drawButton(g, back.x, back.y, back.width, back.height,
                I18n.t("settings.back"), COST_FONT, PixelUi.BORDER_LIGHT,
                back.contains(mx, my), false);

        // Section 1: 6 Permanent Blessings (3x2 grid)
        PixelUi.drawCentered(g, I18n.t("shop.blessings"), cx, 112, SEC_FONT, PixelUi.FROST);
        MetaProgression.MetaStat[] stats = MetaProgression.MetaStat.values();
        int gridW = 3 * STAT_W + 2 * GAP_X;
        int startX = (w - gridW) / 2;

        for (int i = 0; i < stats.length; i++) {
            MetaProgression.MetaStat st = stats[i];
            int col = i % 3;
            int row = i / 3;
            int x = startX + col * (STAT_W + GAP_X);
            int y = STAT_START_Y + row * (STAT_H + GAP_Y);
            drawStatCard(g, st, i, x, y, hoveredSlot == i);
        }

        // Section 2: Arenas & Unlockable 4th Hero Class (3 equal cards)
        PixelUi.drawCentered(g, I18n.t("shop.unlocks"), cx, 434, SEC_FONT, PixelUi.AMETHYST);

        drawArenaCard(g, ArenaTheme.FROZEN_CRYPT, 7, startX, UNLOCK_Y, hoveredSlot == 6);
        drawArenaCard(g, ArenaTheme.EMBER_RUINS, 8, startX + (STAT_W + GAP_X), UNLOCK_Y, hoveredSlot == 7);
        drawReaperCard(g, startX + 2 * (STAT_W + GAP_X), UNLOCK_Y, hoveredSlot == 8);

        // Bottom back button
        Rectangle botBack = bottomBackBounds();
        PixelUi.drawButton(g, botBack.x, botBack.y, botBack.width, botBack.height,
                I18n.t("shop.back"), COST_FONT, PixelUi.FROST, hoveredSlot == 9, false);
    }

    private void drawStatCard(Graphics2D g, MetaProgression.MetaStat st, int idx, int x, int y, boolean hov) {
        int lv = game.meta().level(st);
        int maxLv = st.maxLevel(game.config());
        int cost = game.meta().upgradeCost(st, game.config());
        boolean affordable = cost >= 0 && game.meta().gold() >= cost;

        Color border = cost < 0 ? PixelUi.JADE : (hov ? PixelUi.PARCHMENT
                : (affordable ? PixelUi.FROST : PixelUi.BORDER_STONE));
        PixelUi.drawPanel(g, x, y, STAT_W, STAT_H,
                hov ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL, border, true);

        // Left pixel icon frame
        int box = 54;
        PixelUi.drawPanel(g, x + 14, y + 18, box, box, PixelUi.PANEL_INSET, PixelUi.BORDER_STONE, false);
        var icon = UiIconBank.shopIcon(st);
        if (icon != null) {
            Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(icon, x + 23, y + 27, 36, 36, null);
            if (oldInterp != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
            }
        }

        int tx = x + 80;
        PixelUi.drawText(g, st.displayName(), tx, y + 34, ITEM_FONT, PixelUi.PARCHMENT);
        PixelUi.drawText(g, st.summary(), tx, y + 54, DESC_FONT, PixelUi.ASH);
        PixelUi.drawText(g, I18n.tf("shop.rank", lv, maxLv), tx, y + 74, COST_FONT, PixelUi.AMETHYST);

        // Crisp segmented rank pips
        int pipAreaW = STAT_W - 28;
        int pipGap = 6;
        int pipW = (pipAreaW - (maxLv - 1) * pipGap) / Math.max(1, maxLv);
        for (int r = 0; r < maxLv; r++) {
            int px = x + 14 + r * (pipW + pipGap);
            g.setColor(PixelUi.BORDER_INK);
            g.fillRect(px, y + 86, pipW, 10);
            g.setColor(r < lv ? PixelUi.JADE : PixelUi.PANEL_INSET);
            g.fillRect(px + 1, y + 87, pipW - 2, 8);
        }

        String costLabel = cost < 0 ? I18n.t("shop.maxed") : I18n.tf("shop.cost_item", idx + 1, cost);
        Color costCol = cost < 0 ? PixelUi.JADE : (affordable ? PixelUi.GOLD : PixelUi.ASH);
        PixelUi.drawCentered(g, costLabel, x + STAT_W / 2, y + STAT_H - 14, COST_FONT, costCol);
    }

    private void drawArenaCard(Graphics2D g, ArenaTheme t, int keyNum, int x, int y, boolean hov) {
        boolean unlocked = game.meta().isThemeUnlocked(t);
        boolean selected = game.meta().selectedTheme() == t;
        int cost = game.meta().themeCost(t, game.config());
        boolean affordable = !unlocked && game.meta().gold() >= cost;

        Color border = selected ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (unlocked ? PixelUi.JADE : t.pillarAccent()));
        PixelUi.drawPanel(g, x, y, STAT_W, UNLOCK_H, t.floorColor(), border, true);

        int cx = x + STAT_W / 2;
        PixelUi.drawCentered(g, t.displayName(), cx, y + 40, ITEM_FONT, t.pillarAccent());
        String status = selected ? I18n.t("shop.selected")
                : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
        PixelUi.drawCentered(g, status, cx, y + 72, DESC_FONT, PixelUi.PARCHMENT);

        String action = unlocked
                ? I18n.tf(selected ? "shop.active_arena" : "shop.select_arena", keyNum)
                : I18n.tf("shop.unlock_arena", keyNum, cost);
        PixelUi.drawButton(g, x + 28, y + UNLOCK_H - 52, STAT_W - 56, 36, action, COST_FONT,
                unlocked ? PixelUi.JADE : (affordable ? PixelUi.GOLD : PixelUi.BORDER_STONE),
                hov, false);
    }

    private void drawReaperCard(Graphics2D g, int x, int y, boolean hov) {
        CharacterClass reaper = CharacterClass.SHADOW_REAPER;
        boolean unlocked = game.meta().isClassUnlocked(reaper);
        boolean selected = game.meta().selectedClass() == reaper;
        int cost = game.meta().classUnlockCost(reaper, game.config());
        boolean affordable = !unlocked && game.meta().gold() >= cost;

        Color border = selected ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (unlocked ? PixelUi.JADE : PixelUi.CRIMSON));
        PixelUi.drawPanel(g, x, y, STAT_W, UNLOCK_H, PixelUi.PANEL_FILL, border, true);

        int box = 64;
        PixelUi.drawPanel(g, x + 16, y + 18, box, box, PixelUi.PANEL_INSET, PixelUi.CRIMSON, false);
        var portrait = CharacterSpriteBank.portrait(reaper);
        if (portrait != null) {
            CharacterSpriteBank.drawSprite(g, portrait, x + 16 + box / 2f, y + 18 + box / 2f, 54, 1f);
        }

        int tx = x + 92;
        PixelUi.drawText(g, reaper.displayName(), tx, y + 36, ITEM_FONT, PixelUi.CRIMSON);
        PixelUi.drawText(g, I18n.t("shop.reaper_hint"), tx, y + 58, DESC_FONT, PixelUi.ASH);
        String status = selected ? I18n.t("shop.selected")
                : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
        PixelUi.drawText(g, status, tx, y + 78, DESC_FONT, unlocked ? PixelUi.JADE : PixelUi.PARCHMENT);

        String action = unlocked
                ? I18n.tf(selected ? "shop.active_arena" : "shop.select_arena", 9)
                : I18n.tf("shop.unlock_arena", 9, cost);
        PixelUi.drawButton(g, x + 28, y + UNLOCK_H - 52, STAT_W - 56, 36, action, COST_FONT,
                unlocked ? PixelUi.JADE : (affordable ? PixelUi.GOLD : PixelUi.BORDER_STONE),
                hov, false);
    }

    private Rectangle backBounds() {
        return new Rectangle(24, 18, 150, 36);
    }

    private Rectangle bottomBackBounds() {
        return new Rectangle(game.width() / 2 - 150, 626, 300, 44);
    }

    private int slotAt(int mx, int my) {
        int gridW = 3 * STAT_W + 2 * GAP_X;
        int startX = (game.width() - gridW) / 2;
        for (int i = 0; i < 6; i++) {
            int x = startX + (i % 3) * (STAT_W + GAP_X);
            int y = STAT_START_Y + (i / 3) * (STAT_H + GAP_Y);
            if (mx >= x && mx <= x + STAT_W && my >= y && my <= y + STAT_H) {
                return i;
            }
        }
        for (int i = 0; i < 3; i++) {
            int x = startX + i * (STAT_W + GAP_X);
            if (mx >= x && mx <= x + STAT_W && my >= UNLOCK_Y && my <= UNLOCK_Y + UNLOCK_H) {
                return 6 + i;
            }
        }
        if (bottomBackBounds().contains(mx, my)) {
            return 9;
        }
        return -1;
    }
}
