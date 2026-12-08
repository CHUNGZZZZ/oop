package com.arcane.upgrade;

import com.arcane.entity.Player;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;
import com.arcane.weapon.Weapon;

import java.awt.Color;
import java.util.function.Supplier;

/** Unlocks a new automatic weapon on the player. */
public final class WeaponUnlock implements Upgrade {
    private final String id;
    private final String title;
    private final String description;
    private final Supplier<Weapon> factory;

    public WeaponUnlock(String id, String title, String description, Supplier<Weapon> factory) {
        this.id = "unlock_" + id;
        this.title = title;
        this.description = description;
        this.factory = factory;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public String description() {
        return description;
    }

    @Override
    public String tag() {
        return I18n.t("upgrade.tag.new_weapon");
    }

    @Override
    public Color accentColor() {
        return Palette.ARCANE_CYAN;
    }

    @Override
    public void apply(Player player) {
        player.addWeapon(factory.get());
    }
}
