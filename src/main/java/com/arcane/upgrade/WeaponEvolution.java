package com.arcane.upgrade;

import com.arcane.entity.Player;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;
import com.arcane.weapon.Weapon;

import java.awt.Color;

/**
 * Transforms a Lv.5 weapon paired with its matching passive stat into its
 * ultimate evolved form.
 */
public final class WeaponEvolution implements Upgrade {
    private final Weapon weapon;

    public WeaponEvolution(Weapon weapon) {
        this.weapon = weapon;
    }

    @Override
    public String id() {
        return "evolve_" + weapon.id();
    }

    @Override
    public String title() {
        return weapon.evolvedName();
    }

    @Override
    public String description() {
        return weapon.evolvedDescription();
    }

    @Override
    public String tag() {
        return I18n.t("upgrade.tag.evolve");
    }

    @Override
    public Color accentColor() {
        return Palette.GOLD;
    }

    @Override
    public void apply(Player player) {
        weapon.evolve();
    }
}
