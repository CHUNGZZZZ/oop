package com.arcane.weapon;

import com.arcane.fx.PixelUi;

import java.awt.Color;

/**
 * Elemental affinity carried by weapons, projectiles, and ground zones to drive
 * automatic v4.0 Elemental Reactions (Melt, Superconduct, Overload).
 */
public enum Element {
    NONE(Color.WHITE),
    FIRE(PixelUi.MYTHIC),
    ICE(PixelUi.FROST),
    LIGHTNING(PixelUi.GOLD);

    private final Color color;

    Element(Color color) {
        this.color = color;
    }

    public Color color() {
        return color;
    }
}
