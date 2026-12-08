package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.GameConfig;
import com.arcane.core.InputHandler;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.EnemySpriteBank;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Pixel-art Monster Bestiary showcasing all 8 enemy & boss archetypes,
 * animated pixel sprites, stats, special traits, and lifetime kill counts.
 */
public final class BestiaryState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(30);
    private static final Font SUB_FONT = PixelUi.bold(14);
    private static final Font NAME_FONT = PixelUi.bold(15);
    private static final Font STAT_FONT = PixelUi.bold(12);
    private static final Font TRAIT_FONT = PixelUi.regular(12);
    private static final Font BTN_FONT = PixelUi.bold(15);

    private final Game game;
    private float anim;

    public BestiaryState(Game game) {
        this.game = game;
    }

    @Override
    public void update(float dt) {
        anim += dt;
        InputHandler in = game.input();
        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_B)) {
            game.showMenu();
            return;
        }
        if (in.wasClicked() && backBounds().contains(in.mouseX(), in.mouseY())) {
            game.showMenu();
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        PixelUi.drawBackdrop(g, w, h, PixelUi.BG_DARK);

        EnemyType[] types = EnemyType.values();
        int discovered = 0;
        int totalSlain = 0;
        for (EnemyType t : types) {
            int k = game.meta().bestiaryKills(t);
            if (k > 0) {
                discovered++;
            }
            totalSlain += k;
        }

        PixelUi.drawTitle(g, I18n.t("bestiary.title"), w / 2, 48,
                TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);
        PixelUi.drawCentered(g, I18n.tf("bestiary.progress", discovered, types.length, totalSlain),
                w / 2, 74, SUB_FONT, PixelUi.ASH);

        Rectangle back = backBounds();
        PixelUi.drawButton(g, back.x, back.y, back.width, back.height,
                I18n.t("settings.back"), BTN_FONT, PixelUi.BORDER_LIGHT,
                back.contains(game.input().mouseX(), game.input().mouseY()), false);

        int cols = 4;
        int cardW = 286;
        int cardH = 264;
        int gapX = 18;
        int gapY = 18;
        int gridW = cols * cardW + (cols - 1) * gapX;
        int startX = (w - gridW) / 2;
        int startY = 98;

        for (int i = 0; i < types.length; i++) {
            EnemyType t = types[i];
            int col = i % cols;
            int row = i / cols;
            int x = startX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);
            drawEntryCard(g, t, x, y, cardW, cardH);
        }
    }

    private void drawEntryCard(Graphics2D g, EnemyType type, int x, int y, int w, int h) {
        int kills = game.meta().bestiaryKills(type);
        boolean known = kills > 0;
        boolean boss = type == EnemyType.BOSS_GOLEM || type == EnemyType.CRIMSON_LICH;
        Color border = !known ? PixelUi.BORDER_SHADOW : (boss ? PixelUi.MYTHIC : PixelUi.BORDER_LIGHT);

        PixelUi.drawPanel(g, x, y, w, h, PixelUi.PANEL_FILL, border, true);

        // Sprite pedestal
        int boxSize = 86;
        int bx = x + (w - boxSize) / 2;
        int by = y + 14;
        PixelUi.drawPanel(g, bx, by, boxSize, boxSize, PixelUi.PANEL_INSET, PixelUi.BORDER_STONE, false);

        BufferedImage sprite = EnemySpriteBank.frame(type, known ? anim : 0f, !known);
        if (sprite != null) {
            int maxDraw = 72;
            int drawSize = Math.min(maxDraw, Math.max(48, sprite.getWidth()));
            int dx = bx + (boxSize - drawSize) / 2;
            int dy = by + (boxSize - drawSize) / 2;
            Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (!known) {
                Composite old = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.16f));
                g.drawImage(sprite, dx, dy, drawSize, drawSize, null);
                g.setComposite(old);
            } else {
                g.drawImage(sprite, dx, dy, drawSize, drawSize, null);
            }
            if (oldInterp != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
            }
        }

        String keyPrefix = "bestiary." + type.name().toLowerCase(Locale.ROOT);
        if (!known) {
            PixelUi.drawCentered(g, "???", x + w / 2, y + 128, NAME_FONT, PixelUi.ASH);
            PixelUi.drawCentered(g, I18n.t("bestiary.undiscovered"), x + w / 2, y + 166, TRAIT_FONT, PixelUi.BORDER_LIGHT);
            PixelUi.drawCentered(g, I18n.tf("bestiary.slain", 0), x + w / 2, y + h - 18, STAT_FONT, PixelUi.ASH);
            return;
        }

        PixelUi.drawCentered(g, I18n.t(keyPrefix + ".name"), x + w / 2, y + 124,
                NAME_FONT, boss ? PixelUi.MYTHIC : PixelUi.PARCHMENT);

        String stats = statsLine(type, game.config());
        PixelUi.drawCentered(g, stats, x + w / 2, y + 146, STAT_FONT, PixelUi.FROST);

        drawWrappedCentered(g, I18n.t(keyPrefix + ".trait"), x + 16, y + 170, w - 32, TRAIT_FONT, PixelUi.ASH);

        PixelUi.drawPanel(g, x + 18, y + h - 38, w - 36, 26, PixelUi.PANEL_INSET, PixelUi.GOLD_DARK, false);
        PixelUi.drawCentered(g, I18n.tf("bestiary.slain", kills), x + w / 2, y + h - 20, STAT_FONT, PixelUi.GOLD);
    }

    private String statsLine(EnemyType t, GameConfig cfg) {
        String pfx = switch (t) {
            case SLIME -> "slime";
            case BAT -> "bat";
            case SHADOW_CHARGER -> "charger";
            case VOLATILE_WISP -> "wisp";
            case SKULL_MAGE -> "skull";
            case IRON_SENTINEL -> "sentinel";
            case CRIMSON_LICH -> "lich";
            case BOSS_GOLEM -> "boss";
        };
        int hp = cfg.i(pfx + ".hp");
        int dmg = cfg.i(pfx + ".damage");
        int spd = Math.round(cfg.f(pfx + ".speed"));
        return "HP:" + hp + "  DMG:" + dmg + "  SPD:" + spd;
    }

    private static void drawWrappedCentered(Graphics2D g, String text, int x, int y, int maxW, Font font, Color col) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int curY = y;
        int lines = 0;
        for (String word : words) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxW && !line.isEmpty()) {
                PixelUi.drawCentered(g, line.toString(), x + maxW / 2, curY, font, col);
                curY += 16;
                lines++;
                line.setLength(0);
                if (lines >= 3) {
                    return;
                }
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty() && lines < 3) {
            PixelUi.drawCentered(g, line.toString(), x + maxW / 2, curY, font, col);
        }
    }

    private Rectangle backBounds() {
        return new Rectangle(24, 20, 150, 38);
    }
}
