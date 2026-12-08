package com.arcane.core;

/** Top-down camera that centres on a target and carries a screen-shake offset. */
public final class Camera {
    private final int width;
    private final int height;
    private float x;
    private float y;
    private float shakeX;
    private float shakeY;

    /** Creates a camera with the given viewport size in pixels. */
    public Camera(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** Centres the view on (tx, ty), keeping a small margin past the arena edge. */
    public void follow(float tx, float ty, float arenaSize) {
        float margin = 120f;
        x = clamp(tx - width / 2f, -margin, arenaSize - width + margin);
        y = clamp(ty - height / 2f, -margin, arenaSize - height + margin);
    }

    /** Sets the shake offset applied on top of the follow position. */
    public void setShake(float sx, float sy) {
        shakeX = sx;
        shakeY = sy;
    }

    /** World x of the left screen edge, including shake. */
    public float left() {
        return x + shakeX;
    }

    /** World y of the top screen edge, including shake. */
    public float top() {
        return y + shakeY;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** True if a point (with margin) is inside the viewport. */
    public boolean isVisible(float px, float py, float margin) {
        return px + margin >= left() && px - margin <= left() + width
                && py + margin >= top() && py - margin <= top() + height;
    }

    private static float clamp(float v, float min, float max) {
        if (min > max) {
            return (min + max) / 2f;
        }
        return Math.max(min, Math.min(max, v));
    }
}
