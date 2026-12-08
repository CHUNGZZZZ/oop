package com.arcane.entity.status;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;

import java.awt.Color;

/**
 * Strategy / Decorator status effect attached to an {@link Enemy} (burn DoT,
 * chill slow, stun). Multiple distinct effects stack on one enemy; applying an
 * already active effect refreshes its duration.
 */
public interface StatusEffect {
    String id();

    float remaining();

    void refresh(float duration);

    /** Advances timers and applies periodic effects on {@code target}. */
    void tick(float dt, Enemy target, World world);

    /** Multiplier applied to the enemy's base movement speed. */
    default float speedMultiplier() {
        return 1f;
    }

    /** True while the enemy cannot move or execute attacks. */
    default boolean isStunned() {
        return false;
    }

    Color tintColor();

    default boolean isExpired() {
        return remaining() <= 0f;
    }
}
