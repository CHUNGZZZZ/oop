package com.arcane.upgrade;

import com.arcane.core.GameConfig;
import com.arcane.entity.Player;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.Color;

/**
 * Upgrade card forging two evolved weapons + one rare Fusion Core into a
 * single Legendary weapon, freeing up an extra weapon slot.
 */
public final class WeaponFusion implements Upgrade {
    private final FusionRecipe recipe;
    private final GameConfig cfg;

    public WeaponFusion(FusionRecipe recipe, GameConfig cfg) {
        this.recipe = recipe;
        this.cfg = cfg;
    }

    public FusionRecipe recipe() {
        return recipe;
    }

    @Override
    public String id() {
        return "fuse_" + recipe.resultWeaponId();
    }

    @Override
    public String title() {
        return I18n.t("weapon." + recipe.resultWeaponId() + ".name");
    }

    @Override
    public String description() {
        return I18n.t("weapon." + recipe.resultWeaponId() + ".fuse_desc");
    }

    @Override
    public String tag() {
        return I18n.t("upgrade.tag.fusion");
    }

    @Override
    public Color accentColor() {
        return PixelUi.MYTHIC;
    }

    @Override
    public void apply(Player player) {
        recipe.applyFusion(player, cfg);
    }
}
