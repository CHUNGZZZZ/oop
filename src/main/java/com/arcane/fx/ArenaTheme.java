package com.arcane.fx;

import com.arcane.system.I18n;

import java.awt.Color;
import java.util.Locale;

/**
 * Unlockable arena environments sharing identical world rules while varying
 * floor, grid, rune sigil, boundary wall, and pillar visual palettes.
 */
public enum ArenaTheme {
    OBSIDIAN_SANCTUM(
            "Obsidian Sanctum",
            null,
            new Color(0x07080f),
            new Color(0x0d0f1a),
            new Color(36, 42, 74, 110),
            new Color(68, 76, 130, 120),
            new Color(85, 70, 160, 48),
            new Color(0x9b6bff),
            new Color(0x282d4a),
            new Color(0x4fe3ff)
    ),
    FROZEN_CRYPT(
            "Frozen Crypt",
            "theme.frozen_crypt.cost",
            new Color(0x040b14),
            new Color(0x0a1626),
            new Color(45, 95, 135, 110),
            new Color(88, 168, 220, 125),
            new Color(120, 220, 255, 55),
            new Color(0x69e2ff),
            new Color(0x1f3d56),
            new Color(0xaef2ff)
    ),
    EMBER_RUINS(
            "Ember Ruins",
            "theme.ember_ruins.cost",
            new Color(0x120706),
            new Color(0x1c0d0c),
            new Color(92, 42, 34, 115),
            new Color(165, 72, 46, 125),
            new Color(255, 115, 45, 55),
            new Color(0xff6a1f),
            new Color(0x42211d),
            new Color(0xffcf4a)
    );

    private final String displayName;
    private final String costKey;
    private final Color voidColor;
    private final Color floorColor;
    private final Color gridMinor;
    private final Color gridMajor;
    private final Color runeTint;
    private final Color wallColor;
    private final Color pillarFill;
    private final Color pillarAccent;

    ArenaTheme(String displayName, String costKey, Color voidColor, Color floorColor,
               Color gridMinor, Color gridMajor, Color runeTint, Color wallColor,
               Color pillarFill, Color pillarAccent) {
        this.displayName = displayName;
        this.costKey = costKey;
        this.voidColor = voidColor;
        this.floorColor = floorColor;
        this.gridMinor = gridMinor;
        this.gridMajor = gridMajor;
        this.runeTint = runeTint;
        this.wallColor = wallColor;
        this.pillarFill = pillarFill;
        this.pillarAccent = pillarAccent;
    }

    public String displayName() {
        return I18n.t("theme." + name().toLowerCase(Locale.ROOT));
    }

    /** Localized gameplay passive perk for this arena environment. */
    public String perkSummary() {
        return I18n.t("theme." + name().toLowerCase(Locale.ROOT) + ".perk");
    }

    public float xpMultiplier() {
        return this == OBSIDIAN_SANCTUM ? 1.10f : 1.0f;
    }

    public float freezeSlowMultiplier() {
        return this == FROZEN_CRYPT ? 1.30f : 1.0f;
    }

    public float reactionDamageMultiplier() {
        return this == FROZEN_CRYPT ? 1.25f : 1.0f;
    }

    public float critChanceBonus() {
        return this == EMBER_RUINS ? 0.10f : 0.0f;
    }

    public float critDamageBonus() {
        return this == EMBER_RUINS ? 0.25f : 0.0f;
    }

    public float goldMultiplier() {
        return this == EMBER_RUINS ? 1.25f : 1.0f;
    }

    public String costKey() {
        return costKey;
    }

    public boolean isDefaultUnlocked() {
        return costKey == null;
    }

    public Color voidColor() {
        return voidColor;
    }

    public Color floorColor() {
        return floorColor;
    }

    public Color gridMinor() {
        return gridMinor;
    }

    public Color gridMajor() {
        return gridMajor;
    }

    public Color runeTint() {
        return runeTint;
    }

    public Color wallColor() {
        return wallColor;
    }

    public Color pillarFill() {
        return pillarFill;
    }

    public Color pillarAccent() {
        return pillarAccent;
    }

    public ArenaTheme next() {
        ArenaTheme[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
