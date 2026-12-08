package com.arcane.entity;

import com.arcane.core.Vector2;
import com.arcane.core.World;

import java.awt.Graphics2D;

/**
 * Base class of everything that lives in the arena: it has a position, a
 * collision radius, and updates and draws itself (polymorphism through
 * {@link #update} and {@link #render}).
 */
public abstract class Entity {
    protected final Vector2 pos;
    protected final float radius;
    protected boolean alive = true;

    protected Entity(float x, float y, float radius) {
        this.pos = new Vector2(x, y);
        this.radius = radius;
    }

    /** Advances this entity by {@code dt} seconds. */
    public abstract void update(float dt, World world);

    /** Draws this entity in world coordinates. */
    public abstract void render(Graphics2D g);

    /** Circle-vs-circle overlap test. */
    public boolean overlaps(Entity other) {
        return CollisionMath.circlesOverlap(pos.x, pos.y, radius, other.pos.x, other.pos.y, other.radius);
    }

    /** Keeps the entity inside the square arena [0, size]. */
    public void clampTo(float size) {
        pos.x = Math.max(radius, Math.min(size - radius, pos.x));
        pos.y = Math.max(radius, Math.min(size - radius, pos.y));
    }

    public float x() {
        return pos.x;
    }

    public float y() {
        return pos.y;
    }

    public float radius() {
        return radius;
    }

    public boolean isAlive() {
        return alive;
    }

    /** Marks the entity for removal at the end of the tick. */
    public void kill() {
        alive = false;
    }
}
