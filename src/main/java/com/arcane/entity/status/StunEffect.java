package com.arcane.entity.status;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.Palette;

import java.awt.Color;

/**
 * Brief paralysis applied by Chain Lightning. Bosses shrug off full stun and
 * instead receive a partial slow.
 */
public final class StunEffect implements StatusEffect {
    private float remaining;

    public StunEffect(float duration) {
        this.remaining = duration;
    }

    @Override
    public String id() {
        return "stun";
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
        return Palette.GOLD;
    }
}
