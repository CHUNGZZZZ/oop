package com.arcane.fx;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Loads and VRAM-caches Part 4 world sprites: 80x80 seamless floor tiles,
 * 68x68 theme pillars, 4-frame 64x64 Cursed Altar shrine, 3 XP gem tiers,
 * 36x36 Supply Chest, 24x24 Magnet Orb, and 16x16 Gold Coin.
 */
public final class WorldSpriteBank {
    private static final int ALTAR_FRAMES = 4;
    private static final float ALTAR_FRAME_SEC = 0.16f;

    private static final Map<ArenaTheme, BufferedImage> TILES = new EnumMap<>(ArenaTheme.class);
    private static final Map<ArenaTheme, BufferedImage> PILLARS = new EnumMap<>(ArenaTheme.class);
    private static volatile BufferedImage[] altarFrames;
    private static volatile boolean altarLoaded;
    private static final BufferedImage[] GEMS = new BufferedImage[3];
    private static volatile boolean gemsLoaded;
    private static volatile BufferedImage chestImg;
    private static volatile BufferedImage magnetImg;
    private static volatile BufferedImage coinImg;
    private static volatile boolean pickupsLoaded;
    private static volatile BufferedImage[] goblinFrames;
    private static volatile BufferedImage[] goblinFlippedFrames;
    private static volatile boolean goblinLoaded;
    private static volatile BufferedImage[] merchantFrames;
    private static volatile boolean merchantLoaded;

    private WorldSpriteBank() {
    }

    public static BufferedImage floorTile(ArenaTheme theme) {
        if (TILES.containsKey(theme)) {
            return TILES.get(theme);
        }
        synchronized (WorldSpriteBank.class) {
            if (!TILES.containsKey(theme)) {
                String path = switch (theme) {
                    case OBSIDIAN_SANCTUM -> "/assets/tile_obsidian_sanctum.png";
                    case FROZEN_CRYPT -> "/assets/tile_frozen_crypt.png";
                    case EMBER_RUINS -> "/assets/tile_ember_ruins.png";
                };
                TILES.put(theme, loadCompat(path));
            }
            return TILES.get(theme);
        }
    }

    public static BufferedImage pillar(ArenaTheme theme) {
        if (PILLARS.containsKey(theme)) {
            return PILLARS.get(theme);
        }
        synchronized (WorldSpriteBank.class) {
            if (!PILLARS.containsKey(theme)) {
                String path = switch (theme) {
                    case OBSIDIAN_SANCTUM -> "/assets/pillar_obsidian.png";
                    case FROZEN_CRYPT -> "/assets/pillar_frozen.png";
                    case EMBER_RUINS -> "/assets/pillar_ember.png";
                };
                PILLARS.put(theme, loadCompat(path));
            }
            return PILLARS.get(theme);
        }
    }

    public static BufferedImage cursedAltarFrame(float animTime) {
        if (!altarLoaded) {
            synchronized (WorldSpriteBank.class) {
                if (!altarLoaded) {
                    BufferedImage raw = readRaw("/assets/cursed_altar_sheet.png");
                    if (raw != null && raw.getWidth() >= 64 * ALTAR_FRAMES && raw.getHeight() >= 64) {
                        BufferedImage[] arr = new BufferedImage[ALTAR_FRAMES];
                        for (int i = 0; i < ALTAR_FRAMES; i++) {
                            arr[i] = toCompat(raw.getSubimage(i * 64, 0, 64, 64));
                        }
                        altarFrames = arr;
                    }
                    altarLoaded = true;
                }
            }
        }
        if (altarFrames == null) {
            return null;
        }
        return altarFrames[Math.max(0, (int) (animTime / ALTAR_FRAME_SEC)) & 3];
    }

    public static BufferedImage xpGem(int tier) {
        if (!gemsLoaded) {
            synchronized (WorldSpriteBank.class) {
                if (!gemsLoaded) {
                    GEMS[0] = loadCompat("/assets/gem_xp_green.png");
                    GEMS[1] = loadCompat("/assets/gem_xp_blue.png");
                    GEMS[2] = loadCompat("/assets/gem_xp_gold.png");
                    gemsLoaded = true;
                }
            }
        }
        return GEMS[Math.max(0, Math.min(2, tier))];
    }

    public static BufferedImage supplyChest() {
        ensurePickupsLoaded();
        return chestImg;
    }

    public static BufferedImage magnetOrb() {
        ensurePickupsLoaded();
        return magnetImg;
    }

    public static BufferedImage goldCoin() {
        ensurePickupsLoaded();
        return coinImg;
    }

    /** Returns the animated 128x128 HD Treasure Goblin frame (4 walk frames @ 0.13s). */
    public static BufferedImage treasureGoblinFrame(float animTime, boolean flipX) {
        if (!goblinLoaded) {
            synchronized (WorldSpriteBank.class) {
                if (!goblinLoaded) {
                    BufferedImage raw = readRaw("/assets/npc_treasure_goblin_sheet.png");
                    if (raw != null && raw.getHeight() > 0 && raw.getWidth() >= raw.getHeight() * 4) {
                        int sz = raw.getHeight();
                        BufferedImage[] fwd = new BufferedImage[4];
                        BufferedImage[] rev = new BufferedImage[4];
                        for (int i = 0; i < 4; i++) {
                            BufferedImage sub = raw.getSubimage(i * sz, 0, sz, sz);
                            fwd[i] = toCompat(sub);
                            rev[i] = toCompatFlipped(sub);
                        }
                        goblinFrames = fwd;
                        goblinFlippedFrames = rev;
                    }
                    goblinLoaded = true;
                }
            }
        }
        BufferedImage[] arr = flipX ? goblinFlippedFrames : goblinFrames;
        if (arr == null) {
            return null;
        }
        return arr[Math.max(0, (int) (animTime / 0.13f)) & 3];
    }

    /** Returns the animated 128x128 HD Black Market Peddler frame (4 idle frames @ 0.20s). */
    public static BufferedImage blackMarketFrame(float animTime) {
        if (!merchantLoaded) {
            synchronized (WorldSpriteBank.class) {
                if (!merchantLoaded) {
                    BufferedImage raw = readRaw("/assets/npc_black_market_sheet.png");
                    if (raw != null && raw.getHeight() > 0 && raw.getWidth() >= raw.getHeight() * 4) {
                        int sz = raw.getHeight();
                        BufferedImage[] arr = new BufferedImage[4];
                        for (int i = 0; i < 4; i++) {
                            arr[i] = toCompat(raw.getSubimage(i * sz, 0, sz, sz));
                        }
                        merchantFrames = arr;
                    }
                    merchantLoaded = true;
                }
            }
        }
        if (merchantFrames == null) {
            return null;
        }
        return merchantFrames[Math.max(0, (int) (animTime / 0.20f)) & 3];
    }

    private static BufferedImage toCompatFlipped(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = Images.createTranslucent(w, h);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, w, h, w, 0, 0, h, null);
        g.dispose();
        return dst;
    }

    private static void ensurePickupsLoaded() {
        if (!pickupsLoaded) {
            synchronized (WorldSpriteBank.class) {
                if (!pickupsLoaded) {
                    chestImg = loadCompat("/assets/pickup_chest.png");
                    magnetImg = loadCompat("/assets/pickup_magnet.png");
                    coinImg = loadCompat("/assets/icon_gold_coin.png");
                    pickupsLoaded = true;
                }
            }
        }
    }

    private static BufferedImage loadCompat(String path) {
        BufferedImage raw = readRaw(path);
        return raw != null ? toCompat(raw) : null;
    }

    private static BufferedImage readRaw(String path) {
        try (InputStream in = WorldSpriteBank.class.getResourceAsStream(path)) {
            return in != null ? ImageIO.read(in) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static BufferedImage toCompat(BufferedImage src) {
        BufferedImage dst = Images.createTranslucent(src.getWidth(), src.getHeight());
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }
}
