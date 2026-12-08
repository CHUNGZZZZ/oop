package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.fx.PixelUi;
import com.arcane.fx.Text;
import com.arcane.system.I18n;
import com.arcane.system.MerchantDeal;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Pixel-art Black-Market Peddler overlay triggered when touching a spawned
 * {@link com.arcane.entity.BlackMarketMerchant} during an active run.
 */
public final class MerchantState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(32);
    private static final Font SUB_FONT = PixelUi.bold(14);
    private static final Font CARD_TITLE_FONT = PixelUi.bold(16);
    private static final Font DESC_FONT = PixelUi.regular(13);
    private static final Font BTN_FONT = PixelUi.bold(14);

    private static final int CARD_W = 294;
    private static final int CARD_H = 310;
    private static final int CARD_GAP = 22;
    private static final int CARD_Y = 176;

    private final Game game;
    private final PlayingState playing;
    private final List<MerchantDeal> deals;
    private int hoveredCard = -1;

    public MerchantState(Game game, PlayingState playing, List<MerchantDeal> deals) {
        this.game = game;
        this.playing = playing;
        this.deals = deals;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        int mx = in.mouseX();
        int my = in.mouseY();
        hoveredCard = cardAt(mx, my);

        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_ENTER)) {
            game.resume(playing);
            return;
        }
        if (in.wasPressed(KeyEvent.VK_1)) buy(0);
        else if (in.wasPressed(KeyEvent.VK_2)) buy(1);
        else if (in.wasPressed(KeyEvent.VK_3)) buy(2);
        else if (in.wasClicked()) {
            if (hoveredCard >= 0) {
                buy(hoveredCard);
            } else if (leaveBounds().contains(mx, my)) {
                game.resume(playing);
            }
        }
    }

    private void buy(int idx) {
        if (idx >= 0 && idx < deals.size()) {
            deals.get(idx).purchase(playing.world());
        }
    }

    @Override
    public void render(Graphics2D g) {
        playing.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(6, 7, 14, 226));
        g.fillRect(0, 0, w, h);

        World world = playing.world();
        PixelUi.drawTitle(g, I18n.t("merchant.title"), w / 2, 92, TITLE_FONT, PixelUi.AMETHYST, PixelUi.BORDER_INK);
        PixelUi.drawPanel(g, w / 2 - 220, 108, 440, 30, PixelUi.PANEL_FILL, PixelUi.AMETHYST, false);
        PixelUi.drawCentered(g, I18n.tf("merchant.subtitle", world.runGold(), world.player().hp(), world.player().maxHp()),
                w / 2, 128, SUB_FONT, PixelUi.GOLD);

        int n = deals.size();
        int totalW = n * CARD_W + Math.max(0, n - 1) * CARD_GAP;
        int startX = (w - totalW) / 2;

        for (int i = 0; i < n; i++) {
            MerchantDeal deal = deals.get(i);
            int x = startX + i * (CARD_W + CARD_GAP);
            boolean hov = hoveredCard == i;
            boolean sold = deal.isSold();
            boolean affordable = deal.canAfford(world);

            Color border = sold ? PixelUi.BORDER_SHADOW
                    : (hov ? PixelUi.PARCHMENT : (affordable ? deal.accent() : PixelUi.BORDER_STONE));
            PixelUi.drawPanel(g, x, CARD_Y, CARD_W, CARD_H,
                    hov && !sold ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL, border, true);

            int cx = x + CARD_W / 2;
            String tag = deal.isBloodPact() ? I18n.t("merchant.tag.pact") : I18n.t("merchant.tag.gold");
            PixelUi.drawPanel(g, cx - 86, CARD_Y + 16, 172, 24, PixelUi.PANEL_INSET, deal.accent(), false);
            PixelUi.drawCentered(g, tag, cx, CARD_Y + 32, PixelUi.bold(11), deal.accent());

            PixelUi.drawCentered(g, deal.title(), cx, CARD_Y + 86, CARD_TITLE_FONT,
                    sold ? PixelUi.ASH : PixelUi.PARCHMENT);

            g.setFont(DESC_FONT);
            List<String> lines = Text.wrap(deal.description(), g.getFontMetrics(), CARD_W - 36);
            for (int l = 0; l < Math.min(4, lines.size()); l++) {
                PixelUi.drawCentered(g, lines.get(l), cx, CARD_Y + 122 + l * 22, DESC_FONT, PixelUi.ASH);
            }

            String action;
            if (sold) {
                action = I18n.t("merchant.sold");
            } else if (deal.isBloodPact()) {
                action = I18n.tf("merchant.cost_pact", i + 1, Math.round(deal.hpCostFraction() * 100));
            } else {
                action = I18n.tf("merchant.cost_gold", i + 1, deal.goldCost());
            }
            PixelUi.drawButton(g, x + 28, CARD_Y + CARD_H - 54, CARD_W - 56, 38, action, BTN_FONT,
                    sold ? PixelUi.BORDER_SHADOW : (affordable ? deal.accent() : PixelUi.BORDER_STONE),
                    hov && !sold, !sold && affordable && deal.isBloodPact());
        }

        Rectangle leave = leaveBounds();
        PixelUi.drawButton(g, leave.x, leave.y, leave.width, leave.height,
                I18n.t("merchant.leave"), BTN_FONT, PixelUi.BORDER_LIGHT,
                leave.contains(game.input().mouseX(), game.input().mouseY()), false);
    }

    private Rectangle leaveBounds() {
        return new Rectangle(game.width() / 2 - 140, CARD_Y + CARD_H + 26, 280, 44);
    }

    private int cardAt(int mx, int my) {
        int n = deals.size();
        int totalW = n * CARD_W + Math.max(0, n - 1) * CARD_GAP;
        int startX = (game.width() - totalW) / 2;
        for (int i = 0; i < n; i++) {
            int x = startX + i * (CARD_W + CARD_GAP);
            if (mx >= x && mx <= x + CARD_W && my >= CARD_Y && my <= CARD_Y + CARD_H) {
                return i;
            }
        }
        return -1;
    }
}
