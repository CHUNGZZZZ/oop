package com.arcane.system;

import com.arcane.fx.Palette;
import com.arcane.fx.PixelUi;

import java.awt.Color;
import java.util.Locale;

/**
 * Selectable run difficulty scaling monster durability, speed, damage, spawn
 * intensity, gold payout, and whether victory transitions into Endless Surge.
 */
public enum DifficultyMode {
    STANDARD(
            "Standard",
            "Rebalanced v2.0 challenge (5:00 + 3-Phase Boss)",
            1.0f, 1.0f, 1.0f, 1.0f, 1.0f, false, Palette.ARCANE_CYAN
    ),
    NIGHTMARE(
            "Nightmare",
            "1.5x Enemy HP, 1.25x Speed, 1.35x Dmg (+50% Gold)",
            1.50f, 1.25f, 1.35f, 1.25f, 1.50f, false, Palette.HP_RED
    ),
    ENDLESS(
            "Endless Surge",
            "No time cap — escalating chaos & Bosses forever (+35% Gold)",
            1.15f, 1.10f, 1.15f, 1.15f, 1.35f, true, Palette.GOLD
    ),
    BOSS_RUSH(
            "Boss Rush",
            "5 escalating Boss waves with Fusion Core & upgrades between fights (+60% Gold)",
            1.15f, 1.08f, 1.15f, 0.25f, 1.60f, false, PixelUi.MYTHIC
    );

    private final String displayName;
    private final String summary;
    private final float hpMult;
    private final float speedMult;
    private final float damageMult;
    private final float spawnMult;
    private final float goldMult;
    private final boolean endless;
    private final Color accent;

    DifficultyMode(String displayName, String summary, float hpMult, float speedMult,
                   float damageMult, float spawnMult, float goldMult, boolean endless, Color accent) {
        this.displayName = displayName;
        this.summary = summary;
        this.hpMult = hpMult;
        this.speedMult = speedMult;
        this.damageMult = damageMult;
        this.spawnMult = spawnMult;
        this.goldMult = goldMult;
        this.endless = endless;
        this.accent = accent;
    }

    public String displayName() {
        return I18n.t("diff." + name().toLowerCase(Locale.ROOT) + ".name");
    }

    public String summary() {
        return I18n.t("diff." + name().toLowerCase(Locale.ROOT) + ".summary");
    }

    public float hpMultiplier() {
        return hpMult;
    }

    public float speedMultiplier() {
        return speedMult;
    }

    public float damageMultiplier() {
        return damageMult;
    }

    public float spawnMultiplier() {
        return spawnMult;
    }

    public float goldMultiplier() {
        return goldMult;
    }

    public boolean isEndless() {
        return endless;
    }

    public boolean isBossRush() {
        return this == BOSS_RUSH;
    }

    public Color accent() {
        return accent;
    }

    public DifficultyMode next() {
        DifficultyMode[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
