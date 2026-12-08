package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.fx.Text;
import com.arcane.fx.UiIconBank;
import com.arcane.fx.WorldSpriteBank;
import com.arcane.system.I18n;
import com.arcane.system.MetaProgression;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Permanent Arcane Shop allowing the player to invest earned Gold into
 * cross-run passive ranks and unlockable arena environments.
 */
public final class ShopState implements GameState {
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 44);
    private static final Font GOLD_FONT = new Font("SansSerif", Font.BOLD, 20);
    private static final Font SEC_FONT = new Font("SansSerif", Font.BOLD, 15);
    private static final Font ITEM_FONT = new Font("SansSerif", Font.BOLD, 17);
    private static final Font DESC_FONT = new Font("SansSerif", Font.PLAIN, 13);
    private static final Font COST_FONT = new Font("SansSerif", Font.BOLD, 14);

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
        if (in.wasPressed(KeyEvent.VK_1)) {
            buyStat(0);
        } else if (in.wasPressed(KeyEvent.VK_2)) {
            buyStat(1);
        } else if (in.wasPressed(KeyEvent.VK_3)) {
            buyStat(2);
        } else if (in.wasPressed(KeyEvent.VK_4)) {
            buyStat(3);
        } else if (in.wasPressed(KeyEvent.VK_5)) {
            buyOrSelectTheme(ArenaTheme.FROZEN_CRYPT);
        } else if (in.wasPressed(KeyEvent.VK_6)) {
            buyOrSelectTheme(ArenaTheme.EMBER_RUINS);
        } else if (in.wasClicked()) {
            if (hoveredSlot >= 0 && hoveredSlot < 4) {
                buyStat(hoveredSlot);
            } else if (hoveredSlot == 4) {
                buyOrSelectTheme(ArenaTheme.FROZEN_CRYPT);
            } else if (hoveredSlot == 5) {
                buyOrSelectTheme(ArenaTheme.EMBER_RUINS);
            } else if (hoveredSlot == 6) {
                game.showMenu();
            }
        }
    }

    private void buyStat(int idx) {
        MetaProgression.MetaStat[] stats = MetaProgression.MetaStat.values();
        if (idx < 0 || idx >= stats.length) {
            return;
        }
        if (game.meta().buyUpgrade(stats[idx], game.config())) {
            game.sound().play(SoundEffect.CHEST);
        }
    }

    private void buyOrSelectTheme(ArenaTheme theme) {
        if (game.meta().unlockTheme(theme, game.config())) {
            game.sound().play(SoundEffect.CHEST);
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        float cx = w / 2f;

        g.setPaint(new GradientPaint(0, 0, Palette.VOID, 0, h, new Color(0x11152c)));
        g.fillRect(0, 0, w, h);

        Text.glowCentered(g, I18n.t("shop.title"), cx, 78, TITLE_FONT, Palette.GOLD, Palette.EMBER);
        String goldText = I18n.tf("shop.gold", game.meta().gold());
        g.setFont(GOLD_FONT);
        int gw = g.getFontMetrics().stringWidth(goldText);
        var coin = WorldSpriteBank.goldCoin();
        if (coin != null) {
            g.drawImage(coin, Math.round(cx - gw / 2f) - 24, 98, 18, 18, null);
        }
        Text.outlinedCentered(g, goldText, cx, 114, GOLD_FONT, Palette.GOLD);

        // Section 1: Permanent Stat Ranks (4 cards)
        Text.centered(g, I18n.t("shop.blessings"), cx, 152, SEC_FONT, Palette.ARCANE_CYAN);
        MetaProgression.MetaStat[] stats = MetaProgression.MetaStat.values();
        int cardW = 250;
        int cardH = 190;
        int gap = 20;
        int totalW = stats.length * cardW + (stats.length - 1) * gap;
        int startX = (w - totalW) / 2;
        int statY = 170;
        int maxLv = game.config().i("meta.max_level");

        for (int i = 0; i < stats.length; i++) {
            MetaProgression.MetaStat st = stats[i];
            int lv = game.meta().level(st);
            int cost = game.meta().upgradeCost(st, game.config());
            boolean affordable = cost >= 0 && game.meta().gold() >= cost;
            int x = startX + i * (cardW + gap);
            boolean hov = hoveredSlot == i;

            RoundRectangle2D card = new RoundRectangle2D.Float(x, statY, cardW, cardH, 16, 16);
            g.setColor(Palette.PANEL);
            g.fill(card);
            Color border = cost < 0 ? Palette.XP_GREEN : (affordable ? Palette.ARCANE_CYAN : Palette.TEXT_DIM);
            g.setColor(hov ? Color.WHITE : border);
            g.setStroke(new BasicStroke(hov ? 2.5f : 1.6f));
            g.draw(card);

            float cardCx = x + cardW / 2f;
            var icon = UiIconBank.shopIcon(st);
            if (icon != null) {
                GlowCache.draw(g, cardCx, statY + 30f, Palette.ARCANE_CYAN, 26, 0.45f);
                g.drawImage(icon, Math.round(cardCx) - 16, statY + 14, 32, 32, null);
            }
            Text.outlinedCentered(g, st.displayName(), cardCx, statY + 66, ITEM_FONT, Palette.TEXT);
            Text.centered(g, st.summary(), cardCx, statY + 88, DESC_FONT, Palette.TEXT_DIM);
            Text.outlinedCentered(g, I18n.tf("shop.rank", lv, maxLv), cardCx, statY + 114, COST_FONT, Palette.ARCANE_VIOLET);

            // Rank pips
            int pipW = 28;
            int pipStart = x + (cardW - (maxLv * pipW + (maxLv - 1) * 6)) / 2;
            for (int r = 0; r < maxLv; r++) {
                g.setColor(r < lv ? Palette.XP_GREEN : new Color(36, 42, 68));
                g.fill(new RoundRectangle2D.Float(pipStart + r * (pipW + 6), statY + 128, pipW, 8, 4, 4));
            }

            String costLabel = cost < 0 ? I18n.t("shop.maxed") : I18n.tf("shop.cost_item", i + 1, cost);
            Text.outlinedCentered(g, costLabel, cardCx, statY + 166, COST_FONT,
                    cost < 0 ? Palette.XP_GREEN : (affordable ? Palette.GOLD : Palette.TEXT_DIM));
        }

        // Section 2: Arena Themes (2 cards)
        Text.centered(g, I18n.t("shop.arenas"), cx, 405, SEC_FONT, Palette.ARCANE_VIOLET);
        ArenaTheme[] themes = {ArenaTheme.FROZEN_CRYPT, ArenaTheme.EMBER_RUINS};
        int tw = 380;
        int th = 148;
        int tGap = 36;
        int tStartX = (w - (2 * tw + tGap)) / 2;
        int tY = 425;

        for (int i = 0; i < themes.length; i++) {
            ArenaTheme t = themes[i];
            boolean unlocked = game.meta().isThemeUnlocked(t);
            boolean selected = game.meta().selectedTheme() == t;
            int cost = game.meta().themeCost(t, game.config());
            boolean affordable = !unlocked && game.meta().gold() >= cost;
            int x = tStartX + i * (tw + tGap);
            boolean hov = hoveredSlot == 4 + i;

            RoundRectangle2D card = new RoundRectangle2D.Float(x, tY, tw, th, 16, 16);
            g.setColor(t.floorColor());
            g.fill(card);
            Color border = selected ? Palette.GOLD : (unlocked ? Palette.XP_GREEN : t.wallColor());
            g.setColor(hov ? Color.WHITE : border);
            g.setStroke(new BasicStroke(selected || hov ? 2.6f : 1.8f));
            g.draw(card);

            float tCx = x + tw / 2f;
            Text.outlinedCentered(g, t.displayName(), tCx, tY + 42, ITEM_FONT, t.pillarAccent());
            String status = selected ? I18n.t("shop.selected")
                    : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
            Text.centered(g, status, tCx, tY + 74, DESC_FONT, Palette.TEXT);
            String action = unlocked
                    ? I18n.tf(selected ? "shop.active_arena" : "shop.select_arena", 5 + i)
                    : I18n.tf("shop.unlock_arena", 5 + i, cost);
            Text.outlinedCentered(g, action, tCx, tY + 114, COST_FONT,
                    unlocked ? Palette.XP_GREEN : (affordable ? Palette.GOLD : Palette.TEXT_DIM));
        }

        // Back pill
        RoundRectangle2D back = new RoundRectangle2D.Float(cx - 150, 622, 300, 44, 14, 14);
        g.setColor(Palette.PANEL);
        g.fill(back);
        g.setColor(hoveredSlot == 6 ? Color.WHITE : Palette.ARCANE_CYAN);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(back);
        Text.outlinedCentered(g, I18n.t("shop.back"), cx, 650, COST_FONT, Palette.TEXT);
    }

    private int slotAt(int mx, int my) {
        int w = game.width();
        int cardW = 250;
        int cardH = 190;
        int gap = 20;
        int startX = (w - (4 * cardW + 3 * gap)) / 2;
        int statY = 170;
        for (int i = 0; i < 4; i++) {
            int x = startX + i * (cardW + gap);
            if (mx >= x && mx <= x + cardW && my >= statY && my <= statY + cardH) {
                return i;
            }
        }
        int tw = 380;
        int th = 148;
        int tGap = 36;
        int tStartX = (w - (2 * tw + tGap)) / 2;
        int tY = 425;
        for (int i = 0; i < 2; i++) {
            int x = tStartX + i * (tw + tGap);
            if (mx >= x && mx <= x + tw && my >= tY && my <= tY + th) {
                return 4 + i;
            }
        }
        float cx = w / 2f;
        if (mx >= cx - 150 && mx <= cx + 150 && my >= 622 && my <= 666) {
            return 6;
        }
        return -1;
    }
}
