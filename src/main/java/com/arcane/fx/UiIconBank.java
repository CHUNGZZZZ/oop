package com.arcane.fx;

import com.arcane.system.MetaProgression;
import com.arcane.system.RunConsumable;
import com.arcane.system.StarterCharm;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads and VRAM-caches Part 5 32x32 UI icons for all 6 weapons,
 * 5 passive/heal upgrades, and 4 Arcane Shop permanent blessings.
 */
public final class UiIconBank {
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private UiIconBank() {
    }

    /** Returns the 32x32 icon for any Upgrade id (unlock/levelup/evolve/stat), or null. */
    public static BufferedImage upgradeIcon(String upgradeId) {
        if (upgradeId == null) {
            return null;
        }
        if (upgradeId.contains("astral_oblivion")) {
            return load("/assets/icon_weapon_chain_lightning.png");
        }
        if (upgradeId.contains("glacial_maelstrom")) {
            return load("/assets/icon_weapon_frost_nova.png");
        }
        if (upgradeId.contains("solar_eclipse")) {
            return load("/assets/icon_weapon_inferno_meteor.png");
        }
        if (upgradeId.contains("magic_bolt")) {
            return load("/assets/icon_weapon_magic_bolt.png");
        }
        if (upgradeId.contains("orbit_blades")) {
            return load("/assets/icon_weapon_orbit_blades.png");
        }
        if (upgradeId.contains("chain_lightning")) {
            return load("/assets/icon_weapon_chain_lightning.png");
        }
        if (upgradeId.contains("runic_chakram")) {
            return load("/assets/icon_weapon_runic_chakram.png");
        }
        if (upgradeId.contains("inferno_meteor")) {
            return load("/assets/icon_weapon_inferno_meteor.png");
        }
        if (upgradeId.contains("frost_nova")) {
            return load("/assets/icon_weapon_frost_nova.png");
        }
        return switch (upgradeId) {
            case "stat_hp" -> load("/assets/icon_passive_vitality.png");
            case "stat_speed" -> load("/assets/icon_passive_swift.png");
            case "stat_magnet" -> load("/assets/icon_passive_magnet.png");
            case "stat_damage", "stat_crit" -> load("/assets/icon_passive_empower.png");
            case "stat_heal" -> load("/assets/icon_passive_heal.png");
            default -> null;
        };
    }

    /** Returns the 32x32 icon for a weapon id, or null. */
    public static BufferedImage weaponIcon(String weaponId) {
        if (weaponId == null) {
            return null;
        }
        return switch (weaponId) {
            case "astral_oblivion" -> load("/assets/icon_weapon_chain_lightning.png");
            case "glacial_maelstrom" -> load("/assets/icon_weapon_frost_nova.png");
            case "solar_eclipse" -> load("/assets/icon_weapon_inferno_meteor.png");
            default -> load("/assets/icon_weapon_" + weaponId + ".png");
        };
    }

    /** Returns the 32x32 icon for an Arcane Shop permanent stat, or null. */
    public static BufferedImage shopIcon(MetaProgression.MetaStat stat) {
        if (stat == null) {
            return null;
        }
        return switch (stat) {
            case VITALITY -> load("/assets/icon_shop_vitality.png");
            case HASTE -> load("/assets/icon_shop_haste.png");
            case MASTERY -> load("/assets/icon_shop_mastery.png");
            case GREED -> load("/assets/icon_shop_greed.png");
            case REVIVAL -> load("/assets/icon_passive_heal.png");
            case ARMOR -> load("/assets/icon_passive_vitality.png");
            case WISDOM -> load("/assets/icon_passive_magnet.png");
            case PRECISION -> load("/assets/icon_passive_empower.png");
            case ARSENAL -> load("/assets/icon_weapon_runic_chakram.png");
        };
    }

    /** Returns the 32x32 icon for a pre-run consumable item. */
    public static BufferedImage consumableIcon(RunConsumable item) {
        if (item == null) {
            return null;
        }
        return switch (item) {
            case FURY_DRAUGHT -> load("/assets/icon_weapon_chain_lightning.png");
            case FORGED_CORE -> load("/assets/icon_weapon_orbit_blades.png");
            case AEGIS_TALISMAN -> load("/assets/icon_passive_vitality.png");
            case XP_ELIXIR -> load("/assets/icon_passive_magnet.png");
            case GOBLIN_LURE -> load("/assets/icon_shop_greed.png");
            case BLACK_MARKET_PASS -> load("/assets/icon_shop_mastery.png");
        };
    }

    /** Returns the 32x32 icon for a permanent Starter Charm. */
    public static BufferedImage charmIcon(StarterCharm charm) {
        if (charm == null) {
            return null;
        }
        return switch (charm) {
            case VAMPIRIC_FANG -> load("/assets/icon_passive_heal.png");
            case STORM_BATTERY -> load("/assets/icon_weapon_chain_lightning.png");
            case GLASS_CANNON -> load("/assets/icon_passive_empower.png");
            case FROSTHEART_SEAL -> load("/assets/icon_weapon_frost_nova.png");
            case GOLDEN_DICE -> load("/assets/icon_shop_greed.png");
            case TITAN_BULWARK -> load("/assets/icon_shop_vitality.png");
        };
    }

    private static synchronized BufferedImage load(String path) {
        if (CACHE.containsKey(path)) {
            return CACHE.get(path);
        }
        BufferedImage compat = null;
        try (InputStream in = UiIconBank.class.getResourceAsStream(path)) {
            if (in != null) {
                BufferedImage raw = ImageIO.read(in);
                if (raw != null) {
                    compat = Images.createTranslucent(raw.getWidth(), raw.getHeight());
                    Graphics2D g = compat.createGraphics();
                    g.drawImage(raw, 0, 0, null);
                    g.dispose();
                }
            }
        } catch (IOException ignored) {
            compat = null;
        }
        CACHE.put(path, compat);
        return compat;
    }
}
