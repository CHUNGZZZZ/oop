package com.arcane.system;

import com.arcane.core.GameConfig;
import com.arcane.fx.PixelUi;

import java.awt.Color;
import java.util.Locale;

/**
 * Stackable pre-run consumables sold in Tab 2 of the Grand Arcane Emporium.
 * Players can stockpile multiple units and toggle which ones are equipped for the next run;
 * equipped consumables automatically spend 1 stock when a run begins.
 */
public enum RunConsumable {
    FURY_DRAUGHT("consumable.fury_draught.cost", PixelUi.MYTHIC),
    FORGED_CORE("consumable.forged_core.cost", PixelUi.GOLD),
    AEGIS_TALISMAN("consumable.aegis_talisman.cost", PixelUi.FROST),
    XP_ELIXIR("consumable.xp_elixir.cost", PixelUi.JADE),
    GOBLIN_LURE("consumable.goblin_lure.cost", PixelUi.GOLD),
    BLACK_MARKET_PASS("consumable.black_market_pass.cost", PixelUi.AMETHYST);

    private final String costKey;
    private final Color accent;

    RunConsumable(String costKey, Color accent) {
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
        return I18n.t("consumable." + name().toLowerCase(Locale.ROOT) + ".name");
    }

    public String description() {
        return I18n.t("consumable." + name().toLowerCase(Locale.ROOT) + ".desc");
    }
}
