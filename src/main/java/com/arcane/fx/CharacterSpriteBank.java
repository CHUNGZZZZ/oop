package com.arcane.fx;

import com.arcane.entity.CharacterClass;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Loads, slices, and VRAM-caches the 48x48 pixel-art starter hero sprite sheets
 * (idle frames 0..3 @ 220ms, walk frames 4..7 @ 120ms) and pre-tinted Dash ghosts.
 */
public final class CharacterSpriteBank {
    public static final int FRAME_SIZE = 48;
    public static final int FRAME_COUNT = 8;
    private static final float IDLE_FRAME_TIME = 0.22f;
    private static final float WALK_FRAME_TIME = 0.12f;

    private static final class SheetEntry {
        final BufferedImage portrait;
        final BufferedImage[] frames = new BufferedImage[FRAME_COUNT];
        final BufferedImage[] flippedFrames = new BufferedImage[FRAME_COUNT];
        final BufferedImage[] ghosts = new BufferedImage[FRAME_COUNT];
        final BufferedImage[] flippedGhosts = new BufferedImage[FRAME_COUNT];

        SheetEntry(BufferedImage portrait) {
            this.portrait = portrait;
        }
    }

    private static final Map<CharacterClass, SheetEntry> CACHE = new EnumMap<>(CharacterClass.class);

    private CharacterSpriteBank() {
    }

    /** Returns true if a pixel-art spritesheet was loaded for {@code cls}. */
    public static boolean hasSprites(CharacterClass cls) {
        return getOrLoad(cls) != null;
    }

    /** Computes the active animation frame index (0..3 idle, 4..7 walk). */
    public static int frameIndex(boolean moving, float animTime) {
        if (moving) {
            return 4 + (Math.max(0, (int) (animTime / WALK_FRAME_TIME)) & 3);
        }
        return Math.max(0, (int) (animTime / IDLE_FRAME_TIME)) & 3;
    }

    /** Returns frame {@code idx} (0..7) oriented toward {@code facingDir} for {@code cls}. */
    public static BufferedImage frame(CharacterClass cls, int idx, float facingDir) {
        SheetEntry e = getOrLoad(cls);
        if (e == null) {
            return null;
        }
        int safe = Math.max(0, Math.min(FRAME_COUNT - 1, idx));
        return facingDir < 0f ? e.flippedFrames[safe] : e.frames[safe];
    }

    /** Returns frame {@code idx} (0..7) for {@code cls}, or null if unavailable. */
    public static BufferedImage frame(CharacterClass cls, int idx) {
        return frame(cls, idx, 1f);
    }

    /** Returns the pre-tinted dash afterimage frame {@code idx} oriented toward {@code facingDir}. */
    public static BufferedImage ghostFrame(CharacterClass cls, int idx, float facingDir) {
        SheetEntry e = getOrLoad(cls);
        if (e == null) {
            return null;
        }
        int safe = Math.max(0, Math.min(FRAME_COUNT - 1, idx));
        return facingDir < 0f ? e.flippedGhosts[safe] : e.ghosts[safe];
    }

    /** Returns the pre-tinted dash afterimage frame {@code idx} for {@code cls}. */
    public static BufferedImage ghostFrame(CharacterClass cls, int idx) {
        return ghostFrame(cls, idx, 1f);
    }

    /** Returns the 48x48 idle master portrait for menu cards, or null if unavailable. */
    public static BufferedImage portrait(CharacterClass cls) {
        SheetEntry e = getOrLoad(cls);
        return e != null ? e.portrait : null;
    }

    /** Draws a pre-oriented 48x48 sprite with 1:1 fast blit (or nearest-neighbor when scaled). */
    public static void drawSprite(Graphics2D g, BufferedImage img, float centerX, float centerY,
                                  int drawSize, float facingDir) {
        int half = drawSize / 2;
        int dx = Math.round(centerX) - half;
        int dy = Math.round(centerY) - half;
        if (drawSize == FRAME_SIZE) {
            g.drawImage(img, dx, dy, null);
            return;
        }
        Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, dx, dy, dx + drawSize, dy + drawSize, 0, 0, FRAME_SIZE, FRAME_SIZE, null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                oldInterp != null ? oldInterp : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static synchronized SheetEntry getOrLoad(CharacterClass cls) {
        if (CACHE.containsKey(cls)) {
            return CACHE.get(cls);
        }
        String assetBase = assetBaseName(cls);
        BufferedImage rawSheet = readImage("/assets/" + assetBase + "_sheet.png");
        if (rawSheet == null || rawSheet.getWidth() < FRAME_SIZE * FRAME_COUNT
                || rawSheet.getHeight() < FRAME_SIZE) {
            CACHE.put(cls, null);
            return null;
        }
        BufferedImage rawPortrait = readImage("/assets/" + assetBase + ".png");
        BufferedImage portrait = toCompatible(rawPortrait != null
                ? rawPortrait
                : rawSheet.getSubimage(0, 0, FRAME_SIZE, FRAME_SIZE));

        SheetEntry entry = new SheetEntry(portrait);
        int accentRgb = cls.accent().getRGB() & 0x00ffffff;
        for (int i = 0; i < FRAME_COUNT; i++) {
            BufferedImage sub = rawSheet.getSubimage(i * FRAME_SIZE, 0, FRAME_SIZE, FRAME_SIZE);
            entry.frames[i] = toCompatible(sub, false);
            entry.flippedFrames[i] = toCompatible(sub, true);
            entry.ghosts[i] = buildGhost(entry.frames[i], accentRgb);
            entry.flippedGhosts[i] = buildGhost(entry.flippedFrames[i], accentRgb);
        }
        CACHE.put(cls, entry);
        return entry;
    }

    private static String assetBaseName(CharacterClass cls) {
        return switch (cls) {
            case ARCANIST -> "player_arcanist";
            case BLADE_DANCER -> "player_blade_dancer";
            case STORM_CALLER -> "player_storm_caller";
        };
    }

    private static BufferedImage readImage(String resourcePath) {
        try (InputStream in = CharacterSpriteBank.class.getResourceAsStream(resourcePath)) {
            return in != null ? ImageIO.read(in) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static BufferedImage toCompatible(BufferedImage src) {
        return toCompatible(src, false);
    }

    private static BufferedImage toCompatible(BufferedImage src, boolean flipX) {
        BufferedImage dst = Images.createTranslucent(FRAME_SIZE, FRAME_SIZE);
        Graphics2D g = dst.createGraphics();
        if (flipX) {
            g.drawImage(src, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, 0, 0, FRAME_SIZE, null);
        } else {
            g.drawImage(src, 0, 0, FRAME_SIZE, FRAME_SIZE, null);
        }
        g.dispose();
        return dst;
    }

    private static BufferedImage buildGhost(BufferedImage src, int rgb) {
        BufferedImage ghost = Images.createTranslucent(FRAME_SIZE, FRAME_SIZE);
        for (int y = 0; y < FRAME_SIZE; y++) {
            for (int x = 0; x < FRAME_SIZE; x++) {
                int a = (src.getRGB(x, y) >>> 24) & 0xff;
                if (a > 0) {
                    ghost.setRGB(x, y, (a << 24) | rgb);
                }
            }
        }
        return ghost;
    }
}
