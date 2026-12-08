package com.arcane.entity;

/** Pure collision math, kept free of game state so it is unit-testable. */
public final class CollisionMath {
    private CollisionMath() {
    }

    /** True if two circles touch or overlap. */
    public static boolean circlesOverlap(float ax, float ay, float ar, float bx, float by, float br) {
        float dx = ax - bx;
        float dy = ay - by;
        float r = ar + br;
        return dx * dx + dy * dy <= r * r;
    }
}
