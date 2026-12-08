package com.arcane.upgrade;

import com.arcane.entity.Player;

import java.awt.Color;
import java.util.function.Consumer;

/** Passive stat upgrade (max HP, move speed, magnet range, damage, or heal). */
public final class StatBoost implements Upgrade {
    private final String id;
    private final String title;
    private final String description;
    private final String tag;
    private final Color accent;
    private final Consumer<Player> effect;

    public StatBoost(String id, String title, String description, String tag,
                     Color accent, Consumer<Player> effect) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.tag = tag;
        this.accent = accent;
        this.effect = effect;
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
        return tag;
    }

    @Override
    public Color accentColor() {
        return accent;
    }

    @Override
    public void apply(Player player) {
        player.recordPassive(id);
        effect.accept(player);
    }
}
