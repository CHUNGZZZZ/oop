package com.arcane.system;

import com.arcane.core.GameConfig;
import com.arcane.fx.PixelUi;

import java.awt.Color;
import java.util.Locale;

/**
 * Permanent build-defining Starter Charms purchasable in Tab 3 of the Grand Arcane Emporium.
 * Once unlocked, the player may equip one Charm at a time for free before starting a run.
 */
public enum StarterCharm {
    VAMPIRIC_FANG("charm.vampiric_fang.cost", PixelUi.CRIMSON),
    STORM_BATTERY("charm.storm_battery.cost", PixelUi.FROST),
    GLASS_CANNON("charm.glass_cannon.cost", PixelUi.MYTHIC),
    FROSTHEART_SEAL("charm.frostheart_seal.cost", PixelUi.FROST),
    GOLDEN_DICE("charm.golden_dice.cost", PixelUi.GOLD),
    TITAN_BULWARK("charm.titan_bulwark.cost", PixelUi.JADE);

    private final String costKey;
    private final Color accent;

    StarterCharm(String costKey, Color accent) {
        this.costKey = costKey;
        this.accent = accent;
    }

    public int cost(GameConfig cfg) {
        return cfg.i(costKey);
    }

    public Color accent() {
        return accent;
    }

    public String displayName() {
        return I18n.t("charm." + name().toLowerCase(Locale.ROOT) + ".name");
    }

    public String description() {
        return I18n.t("charm." + name().toLowerCase(Locale.ROOT) + ".desc");
    }
}
