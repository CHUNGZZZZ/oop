package com.arcane.entity;

/** Anything that has hit points and can be hurt. */
public interface Damageable {
    /** Removes {@code amount} hit points (ignored if already dead or invulnerable). */
    void takeDamage(int amount);

    /** True once hit points reach zero. */
    boolean isDead();
}
