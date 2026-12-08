package com.arcane.fx;

import com.arcane.entity.enemy.EnemyType;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Loads, slices, and VRAM-caches the 4-frame pixel-art spritesheets for all 8
 * enemy/boss archetypes, their white hit-flash silhouettes, and the 16x16 Elite Crown.
 */
public final class EnemySpriteBank {
    public static final int FRAME_COUNT = 4;
    private static final float FRAME_DURATION = 0.16f;

    private static final class Entry {
        final int size;
        final BufferedImage[] frames = new BufferedImage[FRAME_COUNT];
        final BufferedImage[] flashes = new BufferedImage[FRAME_COUNT];

        Entry(int size) {
            this.size = size;
        }
    }

    private static final Map<EnemyType, Entry> CACHE = new EnumMap<>(EnemyType.class);
    private static volatile BufferedImage eliteCrown;
    private static volatile boolean crownLoaded;

    private EnemySpriteBank() {
    }

    /** Returns true if a pixel-art spritesheet is loaded for {@code type}. */
    public static boolean hasSprites(EnemyType type) {
        return getOrLoad(type) != null;
    }

    /** Returns the animated frame (or white hit-flash frame) for {@code type}. */
    public static BufferedImage frame(EnemyType type, float animTime, boolean hitFlash) {
        Entry e = getOrLoad(type);
        if (e == null) {
            return null;
        }
        int idx = Math.max(0, (int) (animTime / FRAME_DURATION)) & 3;
        return hitFlash ? e.flashes[idx] : e.frames[idx];
    }

    /** Returns the 16x16 pixel-art Elite Crown icon, or null if unavailable. */
    public static BufferedImage eliteCrown() {
        if (!crownLoaded) {
            synchronized (EnemySpriteBank.class) {
                if (!crownLoaded) {
                    BufferedImage raw = readImage("/assets/icon_elite_crown.png");
                    if (raw != null) {
                        eliteCrown = toCompatible(raw, raw.getWidth(), raw.getHeight());
                    }
                    crownLoaded = true;
                }
            }
        }
        return eliteCrown;
    }

    private static synchronized Entry getOrLoad(EnemyType type) {
        if (CACHE.containsKey(type)) {
            return CACHE.get(type);
        }
        String base = assetBaseName(type);
        int size = expectedSize(type);
        BufferedImage raw = readImage("/assets/" + base + "_sheet.png");
        if (raw == null || raw.getWidth() < size * FRAME_COUNT || raw.getHeight() < size) {
            CACHE.put(type, null);
            return null;
        }
        Entry entry = new Entry(size);
        for (int i = 0; i < FRAME_COUNT; i++) {
            BufferedImage sub = raw.getSubimage(i * size, 0, size, size);
            entry.frames[i] = toCompatible(sub, size, size);
            entry.flashes[i] = buildFlash(entry.frames[i], size);
        }
        CACHE.put(type, entry);
        return entry;
    }

    private static String assetBaseName(EnemyType type) {
        return switch (type) {
            case SLIME -> "enemy_slime";
            case BAT -> "enemy_bat";
            case SHADOW_CHARGER -> "enemy_charger";
            case VOLATILE_WISP -> "enemy_wisp";
            case SKULL_MAGE -> "enemy_skull_mage";
            case IRON_SENTINEL -> "enemy_sentinel";
            case CRIMSON_LICH -> "boss_crimson_lich";
            case BOSS_GOLEM -> "boss_golem";
        };
    }

    private static int expectedSize(EnemyType type) {
        return switch (type) {
            case SLIME, BAT, VOLATILE_WISP -> 36;
            case SHADOW_CHARGER -> 40;
            case SKULL_MAGE -> 42;
            case IRON_SENTINEL -> 48;
            case CRIMSON_LICH -> 72;
            case BOSS_GOLEM -> 108;
        };
    }

    private static BufferedImage readImage(String path) {
        try (InputStream in = EnemySpriteBank.class.getResourceAsStream(path)) {
            return in != null ? ImageIO.read(in) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static BufferedImage toCompatible(BufferedImage src, int w, int h) {
        BufferedImage dst = Images.createTranslucent(w, h);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }

    private static BufferedImage buildFlash(BufferedImage src, int size) {
        BufferedImage white = Images.createTranslucent(size, size);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int a = (src.getRGB(x, y) >>> 24) & 0xff;
                if (a > 0) {
                    white.setRGB(x, y, (a << 24) | 0xffffff);
                }
            }
        }
        return white;
    }
}
