package com.arcane.fx;

import com.arcane.system.I18n;

import java.awt.Color;
import java.util.Locale;

/**
 * Unlockable visual hero skins applied via palette tinting in {@link CharacterSpriteBank}.
 * Unlocked by earning achievements.
 */
public enum HeroSkin {
    DEFAULT(null, 0f, PixelUi.PARCHMENT),
    SHADOW_ROBE(new Color(0x4b3575), 0.42f, PixelUi.AMETHYST),
    CRIMSON_ECLIPSE(new Color(0xc93048), 0.42f, PixelUi.CRIMSON),
    FROSTBORN(new Color(0x58d4f0), 0.42f, PixelUi.FROST),
    GOLDEN_ARCHMAGE(new Color(0xf0c248), 0.40f, PixelUi.GOLD);

    private final Color tint;
    private final float strength;
    private final Color accent;

    HeroSkin(Color tint, float strength, Color accent) {
        this.tint = tint;
        this.strength = strength;
        this.accent = accent;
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

    public String displayName() {
        return I18n.t("skin." + name().toLowerCase(Locale.ROOT));
    }

    public HeroSkin next() {
        HeroSkin[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
