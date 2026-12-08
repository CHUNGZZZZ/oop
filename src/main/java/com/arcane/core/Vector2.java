package com.arcane.core;

/** Mutable 2D vector used for positions and velocities. */
public final class Vector2 {
    public float x;
    public float y;

    /** Creates a vector at (x, y). */
    public Vector2(float x, float y) {
        this.x = x;
        this.y = y;
    }

    /** Sets both components and returns this vector. */
    public Vector2 set(float nx, float ny) {
        this.x = nx;
        this.y = ny;
        return this;
    }

    /** Squared distance between two points; avoids a square root in hot loops. */
    public static float dist2(float ax, float ay, float bx, float by) {
        float dx = ax - bx;
        float dy = ay - by;
        return dx * dx + dy * dy;
    }

    /** Euclidean distance between two points. */
    public static float dist(float ax, float ay, float bx, float by) {
        return (float) Math.sqrt(dist2(ax, ay, bx, by));
    }
}
