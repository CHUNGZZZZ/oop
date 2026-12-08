package com.arcane.fx;

import com.arcane.core.GameConfig;
import com.arcane.system.I18n;

import java.awt.Color;
import java.util.Locale;

/**
 * Unlockable visual hero skins applied via palette tinting in {@link CharacterSpriteBank}.
 * Unlocked either by earning achievements or purchasing exclusive skins in the Arcane Shop.
 */
public enum HeroSkin {
    DEFAULT(null, 0f, PixelUi.PARCHMENT, null),
    SHADOW_ROBE(new Color(0x4b3575), 0.42f, PixelUi.AMETHYST, null),
    CRIMSON_ECLIPSE(new Color(0xc93048), 0.42f, PixelUi.CRIMSON, null),
    FROSTBORN(new Color(0x58d4f0), 0.42f, PixelUi.FROST, null),
    GOLDEN_ARCHMAGE(new Color(0xf0c248), 0.40f, PixelUi.GOLD, null),
    VOID_MONARCH(new Color(0x321c78), 0.48f, PixelUi.AMETHYST, "skin.void_monarch.cost"),
    SOLAR_KNIGHT(new Color(0xf27d1e), 0.46f, PixelUi.MYTHIC, "skin.solar_knight.cost"),
    EMERALD_SAGE(new Color(0x1fb36b), 0.45f, PixelUi.JADE, "skin.emerald_sage.cost");

    private final Color tint;
    private final float strength;
    private final Color accent;
    private final String shopCostKey;

    HeroSkin(Color tint, float strength, Color accent, String shopCostKey) {
        this.tint = tint;
        this.strength = strength;
        this.accent = accent;
        this.shopCostKey = shopCostKey;
    }

    public Color tint() {
        return tint;
    }

    public float strength() {
        return strength;
    }

    public Color accent() {
        return accent;
    }

    public boolean isDefaultUnlocked() {
        return this == DEFAULT;
    }

    public boolean isShopExclusive() {
        return shopCostKey != null;
    }

    public int shopCost(GameConfig cfg) {
        return shopCostKey == null ? 0 : cfg.i(shopCostKey);
    }

    public String displayName() {
        return I18n.t("skin." + name().toLowerCase(Locale.ROOT));
    }

    public HeroSkin next() {
        HeroSkin[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
