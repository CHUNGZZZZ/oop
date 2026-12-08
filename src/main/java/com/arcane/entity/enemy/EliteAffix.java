package com.arcane.entity.enemy;

import com.arcane.core.Rng;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.Color;
import java.util.Locale;

/** Special tactical modifiers rolled on Elite Champions in v3.0. */
public enum EliteAffix {
    NONE(PixelUi.GOLD),
    SWIFT(PixelUi.FROST),
    VAMPIRIC(PixelUi.CRIMSON),
    EXPLOSIVE(PixelUi.MYTHIC),
    FROSTBOUND(new Color(0x70b8ff)),
    TELEPORTER(PixelUi.AMETHYST);

    private static final EliteAffix[] ROLLABLE = {
            SWIFT, VAMPIRIC, EXPLOSIVE, FROSTBOUND, TELEPORTER
    };

    private final Color accent;

    EliteAffix(Color accent) {
        this.accent = accent;
    }

    public Color accent() {
        return accent;
    }

    public String displayName() {
        if (this == NONE) {
            return "";
        }
        return I18n.t("affix." + name().toLowerCase(Locale.ROOT));
    }

    public static EliteAffix randomAffix(Rng rng) {
        return ROLLABLE[rng.nextInt(ROLLABLE.length)];
    }
}
