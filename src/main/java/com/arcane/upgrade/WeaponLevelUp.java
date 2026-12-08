package com.arcane.upgrade;

import com.arcane.entity.Player;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;
import com.arcane.weapon.Weapon;

import java.awt.Color;

/** Advances an already-equipped weapon by one level. */
public final class WeaponLevelUp implements Upgrade {
    private final Weapon weapon;

    public WeaponLevelUp(Weapon weapon) {
        this.weapon = weapon;
    }

    @Override
    public String id() {
        return "levelup_" + weapon.id();
    }

    @Override
    public String title() {
        return weapon.name();
    }

    @Override
    public String description() {
        return weapon.nextLevelSummary();
    }

    @Override
    public String tag() {
        return I18n.tf("upgrade.tag.level", weapon.level() + 1);
    }

    @Override
    public Color accentColor() {
        return Palette.ARCANE_VIOLET;
    }

    @Override
    public void apply(Player player) {
        weapon.levelUp();
    }
}
