package com.arcane.fx;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Text drawing helpers: centred, outlined and glowing text, and word wrap. */
public final class Text {
    private Text() {
    }

    /** Draws text centred horizontally on {@code cx} at baseline {@code y}. */
    public static void centered(Graphics2D g, String s, float cx, float y, Font font, Color color) {
        g.setFont(font);
        int w = g.getFontMetrics().stringWidth(s);
        g.setColor(color);
        g.drawString(s, cx - w / 2f, y);
    }

    /** Draws text with a dark outline so it reads on any background. */
    public static void outlined(Graphics2D g, String s, float x, float y, Font font, Color fill) {
        g.setFont(font);
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(s, x - 1.5f, y);
        g.drawString(s, x + 1.5f, y);
        g.drawString(s, x, y - 1.5f);
        g.drawString(s, x, y + 1.5f);
        g.drawString(s, x + 1.5f, y + 2f);
        g.setColor(fill);
        g.drawString(s, x, y);
    }

    /** Outlined text centred on {@code cx}. */
    public static void outlinedCentered(Graphics2D g, String s, float cx, float y, Font font, Color fill) {
        g.setFont(font);
        int w = g.getFontMetrics().stringWidth(s);
        outlined(g, s, cx - w / 2f, y, font, fill);
    }

    /** Centred text with a soft coloured halo, for titles. */
    public static void glowCentered(Graphics2D g, String s, float cx, float y, Font font, Color fill, Color glow) {
        g.setFont(font);
        int w = g.getFontMetrics().stringWidth(s);
        float x = cx - w / 2f;
        for (int r = 6; r >= 2; r -= 2) {
            g.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 28));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                g.drawString(s, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r);
            }
        }
        outlined(g, s, x, y, font, fill);
    }

    /** Splits text into lines no wider than {@code maxWidth}. */
    public static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
