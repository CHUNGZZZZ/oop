package com.arcane.fx;

import com.arcane.entity.CharacterClass;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads, slices, and VRAM-caches the 48x48 pixel-art hero sprite sheets
 * (idle 0..3 @ 220ms, walk 4..7 @ 120ms), pre-flipped frames, Dash ghosts,
 * 4th unlockable hero (Shadow Reaper), and palette-swapped {@link HeroSkin} variants.
 */
public final class CharacterSpriteBank {
    public static final int FRAME_SIZE = 128;
    public static final int WORLD_DRAW_SIZE = 56;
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

    private static final Map<String, SheetEntry> CACHE = new HashMap<>();

    private CharacterSpriteBank() {
    }

    public static boolean hasSprites(CharacterClass cls) {
        return getOrLoad(cls, HeroSkin.DEFAULT) != null;
    }

    public static int frameIndex(boolean moving, float animTime) {
        if (moving) {
            return 4 + (Math.max(0, (int) (animTime / WALK_FRAME_TIME)) & 3);
        }
        return Math.max(0, (int) (animTime / IDLE_FRAME_TIME)) & 3;
    }

    public static BufferedImage frame(CharacterClass cls, int idx, float facingDir) {
        return frame(cls, HeroSkin.DEFAULT, idx, facingDir);
    }

    public static BufferedImage frame(CharacterClass cls, HeroSkin skin, int idx, float facingDir) {
        SheetEntry e = getOrLoad(cls, skin);
        if (e == null) {
            return null;
        }
        int safe = Math.max(0, Math.min(FRAME_COUNT - 1, idx));
        return facingDir < 0f ? e.flippedFrames[safe] : e.frames[safe];
    }

    public static BufferedImage frame(CharacterClass cls, int idx) {
        return frame(cls, HeroSkin.DEFAULT, idx, 1f);
    }

    public static BufferedImage ghostFrame(CharacterClass cls, int idx, float facingDir) {
        return ghostFrame(cls, HeroSkin.DEFAULT, idx, facingDir);
    }

    public static BufferedImage ghostFrame(CharacterClass cls, HeroSkin skin, int idx, float facingDir) {
        SheetEntry e = getOrLoad(cls, skin);
        if (e == null) {
            return null;
        }
        int safe = Math.max(0, Math.min(FRAME_COUNT - 1, idx));
        return facingDir < 0f ? e.flippedGhosts[safe] : e.ghosts[safe];
    }

    public static BufferedImage ghostFrame(CharacterClass cls, int idx) {
        return ghostFrame(cls, HeroSkin.DEFAULT, idx, 1f);
    }

    public static BufferedImage portrait(CharacterClass cls) {
        return portrait(cls, HeroSkin.DEFAULT);
    }

    public static BufferedImage portrait(CharacterClass cls, HeroSkin skin) {
        SheetEntry e = getOrLoad(cls, skin);
        return e != null ? e.portrait : null;
    }

    public static void drawSprite(Graphics2D g, BufferedImage img, float centerX, float centerY,
                                  int drawSize, float facingDir) {
        if (img == null) {
            return;
        }
        int srcW = img.getWidth();
        int srcH = img.getHeight();
        int half = drawSize / 2;
        int dx = Math.round(centerX) - half;
        int dy = Math.round(centerY) - half;
        if (drawSize == srcW && drawSize == srcH) {
            g.drawImage(img, dx, dy, null);
            return;
        }
        Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        // Bilinear downsampling keeps 128x128 HD pixel art crisp at 56-76px; nearest preserves upscale blocks
        Object interp = drawSize < srcW
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interp);
        g.drawImage(img, dx, dy, dx + drawSize, dy + drawSize, 0, 0, srcW, srcH, null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                oldInterp != null ? oldInterp : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static synchronized SheetEntry getOrLoad(CharacterClass cls, HeroSkin skin) {
        HeroSkin effSkin = skin != null ? skin : HeroSkin.DEFAULT;
        String key = cls.name() + ":" + effSkin.name();
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        String assetBase = assetBaseName(cls);
        BufferedImage rawSheet = readImage("/assets/" + assetBase + "_sheet.png");
        if (rawSheet == null && cls == CharacterClass.SHADOW_REAPER) {
            assetBase = "player_blade_dancer";
            rawSheet = readImage("/assets/" + assetBase + "_sheet.png");
        }
        if (rawSheet == null) {
            CACHE.put(key, null);
            return null;
        }
        int frameSize = rawSheet.getHeight();
        if (frameSize <= 0 || rawSheet.getWidth() < frameSize * FRAME_COUNT) {
            CACHE.put(key, null);
            return null;
        }
        BufferedImage rawPortrait = readImage("/assets/" + assetBase + ".png");
        Color skinTint = effSkin.tint();
        float skinStrength = effSkin.tint() != null ? effSkin.strength() : 0f;

        BufferedImage portraitSrc = rawPortrait != null
                ? rawPortrait
                : rawSheet.getSubimage(0, 0, frameSize, frameSize);
        BufferedImage portrait = applyTintAndCompat(portraitSrc, false, skinTint, skinStrength);

        SheetEntry entry = new SheetEntry(portrait);
        int accentRgb = (effSkin != HeroSkin.DEFAULT ? effSkin.accent() : cls.accent()).getRGB() & 0x00ffffff;
        for (int i = 0; i < FRAME_COUNT; i++) {
            BufferedImage sub = rawSheet.getSubimage(i * frameSize, 0, frameSize, frameSize);
            entry.frames[i] = applyTintAndCompat(sub, false, skinTint, skinStrength);
            entry.flippedFrames[i] = applyTintAndCompat(sub, true, skinTint, skinStrength);
            entry.ghosts[i] = buildGhost(entry.frames[i], accentRgb);
            entry.flippedGhosts[i] = buildGhost(entry.flippedFrames[i], accentRgb);
        }
        CACHE.put(key, entry);
        return entry;
    }

    private static String assetBaseName(CharacterClass cls) {
        return switch (cls) {
            case ARCANIST -> "player_arcanist";
            case BLADE_DANCER -> "player_blade_dancer";
            case STORM_CALLER -> "player_storm_caller";
            case SHADOW_REAPER -> "player_shadow_reaper";
        };
    }

    private static BufferedImage readImage(String resourcePath) {
        try (InputStream in = CharacterSpriteBank.class.getResourceAsStream(resourcePath)) {
            return in != null ? ImageIO.read(in) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static BufferedImage applyTintAndCompat(BufferedImage src, boolean flipX,
                                                    Color tint, float strength) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = Images.createTranslucent(w, h);
        Graphics2D g = dst.createGraphics();
        if (flipX) {
            g.drawImage(src, 0, 0, w, h, w, 0, 0, h, null);
        } else {
            g.drawImage(src, 0, 0, w, h, null);
        }
        g.dispose();

        if (tint != null && strength > 0f) {
            int tr = tint.getRed();
            int tg = tint.getGreen();
            int tb = tint.getBlue();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = dst.getRGB(x, y);
                    int a = (argb >>> 24) & 0xff;
                    if (a == 0) {
                        continue;
                    }
                    int r = (argb >>> 16) & 0xff;
                    int gr = (argb >>> 8) & 0xff;
                    int b = argb & 0xff;
                    // Preserve dark pixel-art ink outlines so sprites remain super crisp
                    if (r + gr + b < 75) {
                        continue;
                    }
                    int nr = Math.min(255, Math.round(r * (1f - strength) + tr * strength));
                    int ng = Math.min(255, Math.round(gr * (1f - strength) + tg * strength));
                    int nb = Math.min(255, Math.round(b * (1f - strength) + tb * strength));
                    dst.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
                }
            }
        }
        return dst;
    }

    private static BufferedImage buildGhost(BufferedImage src, int rgb) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage ghost = Images.createTranslucent(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (src.getRGB(x, y) >>> 24) & 0xff;
                if (a > 0) {
                    ghost.setRGB(x, y, (a << 24) | rgb);
                }
            }
        }
        return ghost;
    }
}
