package com.arcane.fx;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Handcrafted retro pixel-art UI kit: stepped 9-slice stone frames, raised
 * bevel buttons, segmented pixel gauges, restricted dungeon palette, and crisp
 * monospaced bitmap-style typography (no glossy AI gradients or fuzzy neon).
 */
public final class PixelUi {
    public static final Color BG_DARK = new Color(0x0b0c14);
    public static final Color PANEL_FILL = new Color(0x161826);
    public static final Color PANEL_INSET = new Color(0x10121d);
    public static final Color PANEL_HOVER = new Color(0x202438);
    public static final Color BORDER_INK = new Color(0x06070c);
    public static final Color BORDER_STONE = new Color(0x454c6b);
    public static final Color BORDER_LIGHT = new Color(0x636c94);
    public static final Color BORDER_SHADOW = new Color(0x25293e);
    public static final Color RIVET = new Color(0x8892ba);

    public static final Color GOLD = new Color(0xe6b84c);
    public static final Color GOLD_DARK = new Color(0x9c7224);
    public static final Color CRIMSON = new Color(0xc93b4b);
    public static final Color JADE = new Color(0x4bc272);
    public static final Color FROST = new Color(0x57bfd6);
    public static final Color AMETHYST = new Color(0x9a6ad6);
    public static final Color MYTHIC = new Color(0xf08c3a);
    public static final Color PARCHMENT = new Color(0xebe5d5);
    public static final Color ASH = new Color(0x8f96b0);
    public static final Color SHADOW_TEXT = new Color(0x07080e);

    private static final String FONT_FAMILY = resolvePixelFamily();

    private PixelUi() {
    }

    private static String resolvePixelFamily() {
        // Consolas renders crisp pixel-aligned glyphs with full Vietnamese UTF-8 diacritics on Windows
        Font probe = new Font("Consolas", Font.BOLD, 14);
        if ("Consolas".equalsIgnoreCase(probe.getFamily())) {
            return "Consolas";
        }
        return Font.MONOSPACED;
    }

    public static Font bold(int size) {
        return new Font(FONT_FAMILY, Font.BOLD, size);
    }

    public static Font regular(int size) {
        return new Font(FONT_FAMILY, Font.PLAIN, size);
    }

    /** Draws a pixel-stepped 9-slice stone frame with chamfered corners and iron rivets. */
    public static void drawPanel(Graphics2D g, int x, int y, int w, int h, Color accentBorder) {
        drawPanel(g, x, y, w, h, PANEL_FILL, accentBorder, true);
    }

    /** Draws a stepped pixel frame with custom fill, border color, and optional corner rivets. */
    public static void drawPanel(Graphics2D g, int x, int y, int w, int h,
                                 Color fill, Color border, boolean rivets) {
        if (w < 8 || h < 8) {
            return;
        }
        Object oldAa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color rim = border != null ? border : BORDER_STONE;
        // 1. Outer 2px dark ink silhouette with 2px stepped pixel corners
        g.setColor(BORDER_INK);
        g.fillRect(x + 2, y, w - 4, h);
        g.fillRect(x, y + 2, w, h - 4);

        // 2. Main stone border band
        g.setColor(rim);
        g.fillRect(x + 2, y + 2, w - 4, h - 4);

        // 3. Inner matte fill
        g.setColor(fill);
        g.fillRect(x + 4, y + 4, w - 8, h - 8);

        // 4. Top-left pixel bevel highlight + bottom-right inner shadow
        g.setColor(blend(rim, Color.WHITE, 0.25f));
        g.fillRect(x + 4, y + 4, w - 8, 2);
        g.fillRect(x + 4, y + 4, 2, h - 8);

        g.setColor(BORDER_SHADOW);
        g.fillRect(x + 4, y + h - 6, w - 8, 2);
        g.fillRect(x + w - 6, y + 4, 2, h - 8);

        // 5. Corner 2x2 iron rivets for handcrafted dungeon feel
        if (rivets && w >= 40 && h >= 32) {
            g.setColor(RIVET);
            g.fillRect(x + 7, y + 7, 2, 2);
            g.fillRect(x + w - 9, y + 7, 2, 2);
            g.fillRect(x + 7, y + h - 9, 2, 2);
            g.fillRect(x + w - 9, y + h - 9, 2, 2);
        }

        if (oldAa != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAa);
        }
    }

    /** Draws a tactile raised pixel button with 3D bottom lip and crisp centered label. */
    public static void drawButton(Graphics2D g, int x, int y, int w, int h,
                                  String label, Font font, Color accent, boolean hovered, boolean primary) {
        int dy = hovered ? 1 : 0;
        // Drop shadow lip underneath button
        g.setColor(BORDER_INK);
        g.fillRect(x + 2, y + 4, w - 4, h - 2);

        Color fill = primary
                ? (hovered ? new Color(0x3a2d6b) : new Color(0x2b2252))
                : (hovered ? PANEL_HOVER : PANEL_FILL);
        Color border = hovered ? PARCHMENT : accent;
        drawPanel(g, x, y + dy, w, h - 2, fill, border, false);

        // Bottom raised edge stripe
        g.setColor(blend(fill, BORDER_INK, 0.45f));
        g.fillRect(x + 4, y + dy + h - 6, w - 8, 2);

        Color textCol = hovered ? Color.WHITE : (primary ? PARCHMENT : accent);
        drawCentered(g, label, x + w / 2, y + dy + h / 2 + font.getSize() / 3, font, textCol);
    }

    /** Draws a crisp stepped pixel progress bar with specular top pixel line and optional notches. */
    public static void drawBar(Graphics2D g, int x, int y, int w, int h,
                               float ratio, Color fillCol, Color bgCol, int segments) {
        Object oldAa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        g.setColor(BORDER_INK);
        g.fillRect(x, y, w, h);
        g.setColor(BORDER_STONE);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.setColor(bgCol);
        g.fillRect(x + 2, y + 2, w - 4, h - 4);

        float clamped = Math.max(0f, Math.min(1f, ratio));
        int fillW = Math.round((w - 4) * clamped);
        if (fillW > 0) {
            g.setColor(fillCol);
            g.fillRect(x + 2, y + 2, fillW, h - 4);
            // Crisp 2px pixel highlight at top edge
            if (h >= 8) {
                g.setColor(blend(fillCol, Color.WHITE, 0.35f));
                g.fillRect(x + 2, y + 2, fillW, 2);
            }
        }
        if (segments > 1) {
            g.setColor(BORDER_INK);
            for (int i = 1; i < segments; i++) {
                int sx = x + 2 + Math.round((w - 4) * (i / (float) segments));
                g.fillRect(sx, y + 2, 2, h - 4);
            }
        }
        if (oldAa != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAa);
        }
    }

    /** Draws crisp left-aligned pixel text with hard 2px shadow. */
    public static void drawText(Graphics2D g, String text, int x, int y, Font font, Color color) {
        g.setFont(font);
        g.setColor(SHADOW_TEXT);
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    /** Draws crisp centered pixel text with hard 2px shadow. */
    public static void drawCentered(Graphics2D g, String text, int cx, int y, Font font, Color color) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int x = cx - fm.stringWidth(text) / 2;
        g.setColor(SHADOW_TEXT);
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    /** Draws a retro pixel title with chunky 3px drop shadow + subtle 1px accent rim. */
    public static void drawTitle(Graphics2D g, String text, int cx, int y, Font font,
                                 Color mainColor, Color shadowAccent) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int x = cx - fm.stringWidth(text) / 2;
        g.setColor(BORDER_INK);
        g.drawString(text, x + 4, y + 4);
        g.setColor(shadowAccent);
        g.drawString(text, x + 2, y + 2);
        g.setColor(mainColor);
        g.drawString(text, x, y);
    }

    /** Subtle pixel checkerboard/dither backdrop strip to frame retro screens cleanly. */
    public static void drawBackdrop(Graphics2D g, int w, int h, Color base) {
        g.setColor(base);
        g.fillRect(0, 0, w, h);
        // Subtle 4px dungeon scanline bands (non-glossy, retro matte feel)
        g.setColor(new Color(0, 0, 0, 22));
        for (int y = 0; y < h; y += 4) {
            g.fillRect(0, y, w, 1);
        }
    }

    public static Color blend(Color a, Color b, float t) {
        float c = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * c);
        int gr = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * c);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * c);
        return new Color(r, gr, bl);
    }
}
