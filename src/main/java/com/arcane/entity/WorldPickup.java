package com.arcane.entity;

import com.arcane.core.World;

/** Abstract collectible world pickup (supply chests, magnet orbs). */
public abstract class WorldPickup extends Entity {
    protected float anim;

    protected WorldPickup(float x, float y, float radius) {
        super(x, y, radius);
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
    }

    /** Applies this pickup's reward when collected by the player. */
    public abstract void collect(World world);
}
