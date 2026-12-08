package com.arcane.entity.status;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.Palette;

import java.awt.Color;

/**
 * Deep frost encasement applied by {@link com.arcane.weapon.FrostNova}.
 * Completely halts normal enemies; bosses resist full freeze and receive a chill slow.
 */
public final class FreezeEffect implements StatusEffect {
    private float remaining;

    public FreezeEffect(float duration) {
        this.remaining = duration;
    }

    @Override
    public String id() {
        return "freeze";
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
    public boolean isStunned() {
        return remaining > 0f;
    }

    @Override
    public Color tintColor() {
        return Palette.ARCANE_CYAN;
    }
}
