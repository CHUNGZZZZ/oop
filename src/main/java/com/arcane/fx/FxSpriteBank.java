package com.arcane.fx;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Loads and VRAM-caches the 4-frame pixel-art spritesheets for all weapons,
 * projectiles, lava pools, meteors, lightning, and frost crystal overlays.
 */
public final class FxSpriteBank {
    public static final int FRAME_COUNT = 4;
    private static final float FRAME_DURATION = 0.11f;

    public enum Sheet {
        MAGIC_BOLT("/assets/proj_magic_bolt_sheet.png", 24, 24),
        VOID_RAY("/assets/proj_void_ray_sheet.png", 24, 24),
        ORBIT_BLADE("/assets/weapon_orbit_blade_sheet.png", 28, 28),
        TEMPEST_RING("/assets/weapon_tempest_ring_sheet.png", 28, 28),
        LIGHTNING("/assets/fx_lightning_sheet.png", 32, 64),
        CHAKRAM("/assets/weapon_chakram_sheet.png", 32, 32),
        BLOOD_GLAIVE("/assets/weapon_blood_glaive_sheet.png", 32, 32),
        METEOR("/assets/fx_meteor_sheet.png", 64, 64),
        LAVA_POOL("/assets/fx_lava_pool_sheet.png", 64, 64),
        FROST_NOVA("/assets/fx_frost_nova_sheet.png", 48, 48),
        ICE_CRYSTAL("/assets/fx_ice_crystal_sheet.png", 48, 48),
        ENEMY_EMBER("/assets/proj_enemy_ember_sheet.png", 16, 16);

        final String path;
        final int w;
        final int h;

        Sheet(String path, int w, int h) {
            this.path = path;
            this.w = w;
            this.h = h;
        }
    }

    private static final Map<Sheet, BufferedImage[]> CACHE = new EnumMap<>(Sheet.class);

    private FxSpriteBank() {
    }

    public static boolean has(Sheet sheet) {
        return getOrLoad(sheet) != null;
    }

    public static BufferedImage frame(Sheet sheet, float animTime) {
        BufferedImage[] arr = getOrLoad(sheet);
        if (arr == null) {
            return null;
        }
        int idx = Math.max(0, (int) (animTime / FRAME_DURATION)) & 3;
        return arr[idx];
    }

    public static BufferedImage frameByIndex(Sheet sheet, int idx) {
        BufferedImage[] arr = getOrLoad(sheet);
        return arr != null ? arr[idx & 3] : null;
    }

    public static void drawRotated(Graphics2D g, BufferedImage img, float cx, float cy, double angleRad) {
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.rotate(angleRad);
        g.drawImage(img, -img.getWidth() / 2, -img.getHeight() / 2, null);
        g.setTransform(old);
    }

    private static synchronized BufferedImage[] getOrLoad(Sheet sheet) {
        if (CACHE.containsKey(sheet)) {
            return CACHE.get(sheet);
        }
        BufferedImage raw = readImage(sheet.path);
        if (raw == null || raw.getWidth() < sheet.w * FRAME_COUNT || raw.getHeight() < sheet.h) {
            CACHE.put(sheet, null);
            return null;
        }
        BufferedImage[] frames = new BufferedImage[FRAME_COUNT];
        for (int i = 0; i < FRAME_COUNT; i++) {
            BufferedImage sub = raw.getSubimage(i * sheet.w, 0, sheet.w, sheet.h);
            BufferedImage compat = Images.createTranslucent(sheet.w, sheet.h);
            Graphics2D g = compat.createGraphics();
            g.drawImage(sub, 0, 0, sheet.w, sheet.h, null);
            g.dispose();
            frames[i] = compat;
        }
        CACHE.put(sheet, frames);
        return frames;
    }

    private static BufferedImage readImage(String path) {
        try (InputStream in = FxSpriteBank.class.getResourceAsStream(path)) {
            return in != null ? ImageIO.read(in) : null;
        } catch (IOException ignored) {
            return null;
        }
    }
}
