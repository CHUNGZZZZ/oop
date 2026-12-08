package com.arcane.upgrade;

import com.arcane.entity.Player;

import java.awt.Color;

/**
 * Strategy representing a selectable level-up card that modifies the player
 * (unlocking a weapon, upgrading an existing weapon, or boosting passive stats).
 */
public interface Upgrade {
    String id();

    String title();

    String description();

    /** Short badge shown on the card (e.g. "NEW WEAPON", "LV 3", "PASSIVE"). */
    String tag();

    Color accentColor();

    /** Applies this upgrade to {@code player}. */
    void apply(Player player);
}
