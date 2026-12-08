package com.arcane.entity.status;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.Palette;

import java.awt.Color;

/** Frost chill applied by Orbit Blades, reducing enemy movement speed. */
public final class SlowEffect implements StatusEffect {
    private float remaining;
    private final float factor;

    public SlowEffect(float duration, float factor) {
        this.remaining = duration;
        this.factor = Math.max(0.1f, Math.min(1f, factor));
    }

    @Override
    public String id() {
        return "slow";
    }

    @Override
    public float remaining() {
        return remaining;
    }

    @Override
    public void refresh(float duration) {
        remaining = Math.max(remaining, duration);
    }

    @Override
    public void tick(float dt, Enemy target, World world) {
        remaining -= dt;
    }

    @Override
    public float speedMultiplier() {
        return factor;
    }

    @Override
    public Color tintColor() {
        return Palette.ARCANE_CYAN;
    }
}
