package com.arcane.fx;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Caches procedurally painted sprites (and their white "hit flash" silhouettes)
 * so detailed vector art is painted once and blitted every frame.
 */
public final class SpriteCache {
    /** Paints a sprite centred in a size x size canvas. */
    @FunctionalInterface
    public interface Painter {
        void paint(Graphics2D g, int size);
    }

    private static final Map<String, BufferedImage> NORMAL = new HashMap<>();
    private static final Map<String, BufferedImage> FLASH = new HashMap<>();

    private SpriteCache() {
    }

    /** The sprite for {@code key}, painting it on first use. */
    public static synchronized BufferedImage get(String key, int size, Painter painter) {
        return NORMAL.computeIfAbsent(key + "@" + size, k -> paint(size, painter));
    }

    /** A pure-white silhouette of the sprite, used for the hit flash. */
    public static synchronized BufferedImage flash(String key, int size, Painter painter) {
        String k = key + "@" + size;
        BufferedImage cached = FLASH.get(k);
        if (cached != null) {
            return cached;
        }
        BufferedImage src = get(key, size, painter);
        BufferedImage white = Images.createTranslucent(size, size);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int a = (src.getRGB(x, y) >>> 24) & 0xff;
                white.setRGB(x, y, (a << 24) | 0xffffff);
            }
        }
        FLASH.put(k, white);
        return white;
    }

    private static BufferedImage paint(int size, Painter painter) {
        BufferedImage img = Images.createTranslucent(size, size);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        painter.paint(g, size);
        g.dispose();
        return img;
    }
}
