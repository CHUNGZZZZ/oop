package com.arcane.system;

import com.arcane.fx.PixelUi;

import java.awt.Color;
import java.util.Locale;

/** Temporary 20-second arena weather events shaking up mid-run combat tempo. */
public enum WeatherEvent {
    NONE(PixelUi.ASH),
    GOLDEN_OVERDRIVE(PixelUi.GOLD),
    MONSTER_CONVERGENCE(PixelUi.AMETHYST),
    BLOOD_METEOR_STORM(PixelUi.CRIMSON);

    private final Color accent;

    WeatherEvent(Color accent) {
        this.accent = accent;
    }

    public Color accent() {
        return accent;
    }

    public String title() {
        if (this == NONE) {
            return "";
        }
        return I18n.t("weather." + name().toLowerCase(Locale.ROOT) + ".name");
    }

    public String summary() {
        if (this == NONE) {
            return "";
        }
        return I18n.t("weather." + name().toLowerCase(Locale.ROOT) + ".desc");
    }
}
