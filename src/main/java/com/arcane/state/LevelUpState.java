package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.fx.PixelUi;
import com.arcane.fx.Text;
import com.arcane.fx.UiIconBank;
import com.arcane.system.I18n;
import com.arcane.upgrade.Upgrade;
import com.arcane.upgrade.WeaponFusion;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Handcrafted pixel-art Level-Up upgrade selector displaying up to 3 stepped
 * stone cards (highlighting Mythic Legendary Fusions) plus a Gold Reroll button.
 */
public final class LevelUpState implements GameState {
    private static final Font HEADER_FONT = PixelUi.bold(38);
    private static final Font SUB_FONT = PixelUi.bold(14);
    private static final Font TAG_FONT = PixelUi.bold(11);
    private static final Font CARD_TITLE_FONT = PixelUi.bold(17);
    private static final Font DESC_FONT = PixelUi.regular(13);
    private static final Font KEY_FONT = PixelUi.bold(14);

    private static final int CARD_W = 290;
    private static final int CARD_H = 344;
    private static final int CARD_GAP = 24;
    private static final int START_Y = 166;

    private final Game game;
    private final PlayingState playing;
    private final int rerollCost;
    private List<Upgrade> choices;
    private int hoveredIndex = -1;
    private boolean hoveredReroll;

    public LevelUpState(Game game, PlayingState playing, List<Upgrade> choices) {
        this.game = game;
        this.playing = playing;
        this.rerollCost = playing.world().config().i("upgrade.reroll_cost");
        this.choices = choices;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        hoveredIndex = cardAt(in.mouseX(), in.mouseY());
        hoveredReroll = rerollBounds().contains(in.mouseX(), in.mouseY());

        if (in.wasPressed(KeyEvent.VK_1)) {
            pick(0);
        } else if (in.wasPressed(KeyEvent.VK_2)) {
            pick(1);
        } else if (in.wasPressed(KeyEvent.VK_3)) {
            pick(2);
        } else if (in.wasPressed(KeyEvent.VK_R)) {
            tryReroll();
        } else if (in.wasClicked()) {
            if (hoveredIndex >= 0) {
                pick(hoveredIndex);
            } else if (hoveredReroll) {
                tryReroll();
            }
        }
    }

    private void tryReroll() {
        if (!playing.world().consumeFreeReroll() && !playing.world().spendRunGold(rerollCost)) {
            return;
        }
        List<Upgrade> fresh = game.upgradePool().roll(playing.world().player(), playing.world().rng());
        if (!fresh.isEmpty()) {
            this.choices = fresh;
            playing.world().playSound(SoundEffect.LEVEL_UP);
        }
    }

    private void pick(int index) {
        if (index < 0 || index >= choices.size()) {
            return;
        }
        Upgrade chosen = choices.get(index);
        chosen.apply(playing.world().player());
        if (chosen instanceof WeaponFusion) {
            playing.world().playSound(SoundEffect.EVOLVE);
            playing.world().showBanner(I18n.tf("banner.fused", chosen.title().toUpperCase()),
                    PixelUi.MYTHIC, 3.0f);
        }

        if (playing.world().experience().consumeLevelUp()) {
            List<Upgrade> next = game.upgradePool().roll(playing.world().player(), playing.world().rng());
            if (!next.isEmpty()) {
                game.showLevelUp(playing, next);
                return;
            }
        }
        game.resume(playing);
    }

    @Override
    public void render(Graphics2D g) {
        playing.render(g);

        int w = game.width();
        int h = game.height();
        g.setColor(new Color(6, 7, 14, 200));
        g.fillRect(0, 0, w, h);

        PixelUi.drawTitle(g, I18n.t("levelup.title"), w / 2, 102, HEADER_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);
        PixelUi.drawCentered(g, I18n.t("levelup.subtitle"), w / 2, 134, SUB_FONT, PixelUi.ASH);

        int n = choices.size();
        int totalW = n * CARD_W + Math.max(0, n - 1) * CARD_GAP;
        int startX = (w - totalW) / 2;

        for (int i = 0; i < n; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            int cy = (i == hoveredIndex) ? START_Y - 6 : START_Y;
            drawCard(g, choices.get(i), i, cx, cy, i == hoveredIndex);
        }

        int freeLeft = playing.world().freeRerollsRemaining();
        boolean canAfford = freeLeft > 0 || playing.world().runGold() >= rerollCost;
        Rectangle rb = rerollBounds();
        String rLabel = freeLeft > 0
                ? I18n.tf("levelup.reroll_free", freeLeft)
                : I18n.tf("levelup.reroll", rerollCost, playing.world().runGold());
        PixelUi.drawButton(g, rb.x, rb.y, rb.width, rb.height, rLabel, KEY_FONT,
                freeLeft > 0 ? PixelUi.JADE : (canAfford ? PixelUi.GOLD : PixelUi.BORDER_STONE),
                canAfford && hoveredReroll, false);
    }

    private void drawCard(Graphics2D g, Upgrade u, int idx, int x, int y, boolean hovered) {
        boolean isFusion = u instanceof WeaponFusion;
        Color accent = isFusion ? PixelUi.MYTHIC : u.accentColor();
        int centerX = x + CARD_W / 2;

        PixelUi.drawPanel(g, x, y, CARD_W, CARD_H,
                hovered ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL,
                hovered ? PixelUi.PARCHMENT : accent, true);

        // Tag ribbon
        int tagW = 152;
        PixelUi.drawPanel(g, centerX - tagW / 2, y + 16, tagW, 24, PixelUi.PANEL_INSET, accent, false);
        PixelUi.drawCentered(g, u.tag(), centerX, y + 32, TAG_FONT, accent);

        // Pixel icon pedestal (56x56 square frame)
        int box = 62;
        int bx = centerX - box / 2;
        int by = y + 54;
        PixelUi.drawPanel(g, bx, by, box, box, PixelUi.PANEL_INSET, accent, false);

        var uiIcon = UiIconBank.upgradeIcon(u.id());
        if (uiIcon != null) {
            Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(uiIcon, bx + 11, by + 11, 40, 40, null);
            if (oldInterp != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
            }
        } else {
            PixelUi.drawCentered(g, isFusion ? "*" : "+", centerX, by + 39, PixelUi.bold(24), accent);
        }

        // Title & wrapped description
        PixelUi.drawCentered(g, u.title(), centerX, y + 148, CARD_TITLE_FONT,
                isFusion ? PixelUi.MYTHIC : PixelUi.PARCHMENT);

        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(u.description(), g.getFontMetrics(), CARD_W - 36);
        int textY = y + 178;
        for (int i = 0; i < Math.min(5, lines.size()); i++) {
            PixelUi.drawCentered(g, lines.get(i), centerX, textY + i * 20, DESC_FONT, PixelUi.ASH);
        }

        // Bottom shortcut button
        PixelUi.drawButton(g, centerX - 58, y + CARD_H - 50, 116, 34,
                "[ " + (idx + 1) + " ]", KEY_FONT, accent, hovered, isFusion);
    }

    private Rectangle rerollBounds() {
        int ry = START_Y + CARD_H + 22;
        int rw = 360;
        return new Rectangle(game.width() / 2 - rw / 2, ry, rw, 44);
    }

    private int cardAt(int mx, int my) {
        int n = choices.size();
        int totalW = n * CARD_W + Math.max(0, n - 1) * CARD_GAP;
        int startX = (game.width() - totalW) / 2;
        for (int i = 0; i < n; i++) {
            int cx = startX + i * (CARD_W + CARD_GAP);
            if (mx >= cx && mx <= cx + CARD_W && my >= START_Y - 10 && my <= START_Y + CARD_H) {
                return i;
            }
        }
        return -1;
    }
}
