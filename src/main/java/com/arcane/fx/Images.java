package com.arcane.fx;

import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Transparency;
import java.awt.image.BufferedImage;

/**
 * Allocates VRAM-accelerated compatible translucent images when a display is
 * present, falling back to {@code TYPE_INT_ARGB} in headless environments.
 */
public final class Images {
    private static final GraphicsConfiguration GC = resolveConfig();

    private Images() {
    }

    private static GraphicsConfiguration resolveConfig() {
        try {
            if (GraphicsEnvironment.isHeadless()) {
                return null;
            }
            return GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice()
                    .getDefaultConfiguration();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Creates a translucent image compatible with the active display device. */
    public static BufferedImage createTranslucent(int width, int height) {
        int w = Math.max(1, width);
        int h = Math.max(1, height);
        if (GC != null) {
            return GC.createCompatibleImage(w, h, Transparency.TRANSLUCENT);
        }
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }
}
