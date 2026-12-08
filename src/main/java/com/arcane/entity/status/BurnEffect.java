package com.arcane.entity.status;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.Palette;

import java.awt.Color;

/** Periodic fire damage-over-time applied by higher-tier arcane bolts. */
public final class BurnEffect implements StatusEffect {
    private float remaining;
    private final float tickInterval;
    private final int damagePerTick;
    private float tickTimer;

    public BurnEffect(float duration, float tickInterval, int damagePerTick) {
        this.remaining = duration;
        this.tickInterval = Math.max(0.1f, tickInterval);
        this.damagePerTick = Math.max(1, damagePerTick);
        this.tickTimer = this.tickInterval;
    }

    @Override
    public String id() {
        return "burn";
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
        tickTimer -= dt;
        if (tickTimer <= 0f && target.isAlive()) {
            tickTimer += tickInterval;
            world.hurtEnemy(target, damagePerTick, 0f, 0f, false);
            world.particles().burst(target.x(), target.y(), Palette.EMBER, 4, 25f, 70f, 2f, 3.5f, 0.25f, world.rng());
        }
    }

    @Override
    public Color tintColor() {
        return Palette.EMBER;
    }
}
