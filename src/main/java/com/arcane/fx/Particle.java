package com.arcane.fx;

import java.awt.Color;

/** Pooled particle instance reused by {@link ParticleSystem}. */
public final class Particle {
    float x;
    float y;
    float vx;
    float vy;
    float size;
    float life;
    float maxLife;
    float drag;
    Color color = Palette.ARCANE_CYAN;
    boolean active;

    /** Activates this particle with new motion and colour parameters. */
    void init(float x, float y, float vx, float vy, float size, float life, float drag, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.life = life;
        this.maxLife = life;
        this.drag = drag;
        this.color = color;
        this.active = true;
    }

    /** Advances position and velocity damping; deactivates when expired. */
    void update(float dt) {
        if (!active) {
            return;
        }
        life -= dt;
        if (life <= 0f) {
            active = false;
            return;
        }
        float damp = Math.max(0f, 1f - drag * dt);
        vx *= damp;
        vy *= damp;
        x += vx * dt;
        y += vy * dt;
    }
}
