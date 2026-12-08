package com.arcane.fx;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Pre-renders soft radial glow sprites with quantized opacity baked directly
 * into VRAM-compatible images, avoiding per-call {@code AlphaComposite} stalls.
 */
public final class GlowCache {
    private static final Map<Long, BufferedImage> CACHE = new HashMap<>();

    private GlowCache() {
    }

    /** Draws a glow centred on (x, y) with the given opacity (0..1). */
    public static void draw(Graphics2D g, float x, float y, Color color, int radius, float alpha) {
        if (radius <= 0 || alpha <= 0.02f) {
            return;
        }
        int alphaBucket = Math.max(1, Math.min(20, Math.round(alpha * 20f)));
        BufferedImage img = get(color, radius, alphaBucket);
        g.drawImage(img, Math.round(x - radius), Math.round(y - radius), null);
    }

    private static synchronized BufferedImage get(Color color, int radius, int alphaBucket) {
        long key = (((long) (color.getRGB() & 0xffffff)) << 24)
                | ((long) (radius & 0xffff) << 8)
                | (alphaBucket & 0xff);
        return CACHE.computeIfAbsent(key, k -> create(color, radius, alphaBucket / 20f));
    }

    private static BufferedImage create(Color c, int radius, float alpha) {
        int size = radius * 2;
        BufferedImage img = Images.createTranslucent(size, size);
        Graphics2D g = img.createGraphics();
        int a0 = Math.min(255, Math.round(170 * alpha));
        int a1 = Math.min(255, Math.round(60 * alpha));
        float[] fractions = {0f, 0.35f, 1f};
        Color[] colors = {
                new Color(c.getRed(), c.getGreen(), c.getBlue(), a0),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), a1),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)
        };
        g.setPaint(new RadialGradientPaint(radius, radius, radius, fractions, colors));
        g.fillRect(0, 0, size, size);
        g.dispose();
        return img;
    }
}
