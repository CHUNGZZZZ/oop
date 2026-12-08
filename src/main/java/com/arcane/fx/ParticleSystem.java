package com.arcane.fx;

import com.arcane.core.Camera;
import com.arcane.core.Rng;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;

/**
 * Object-pooled particle emitter for bursts, sparks, and shockwave rings with
 * quantized {@link AlphaComposite} buckets and integer fills for zero hot-loop GC.
 */
public final class ParticleSystem {
    private static final int POOL_SIZE = 600;
    private static final int ALPHA_STEPS = 8;
    private static final AlphaComposite[] COMPOSITES = new AlphaComposite[ALPHA_STEPS + 1];

    static {
        for (int i = 0; i <= ALPHA_STEPS; i++) {
            COMPOSITES[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / (float) ALPHA_STEPS);
        }
    }

    private final Particle[] pool = new Particle[POOL_SIZE];
    private int cursor;

    /** Allocates the fixed particle pool. */
    public ParticleSystem() {
        for (int i = 0; i < POOL_SIZE; i++) {
            pool[i] = new Particle();
        }
    }

    /** Emits {@code count} particles bursting outward from {@code (x, y)}. */
    public void burst(float x, float y, Color color, int count, float minSpeed, float maxSpeed,
                      float minSize, float maxSize, float life, Rng rng) {
        for (int i = 0; i < count; i++) {
            double angle = rng.nextFloat() * Math.PI * 2.0;
            float speed = rng.range(minSpeed, maxSpeed);
            float size = rng.range(minSize, maxSize);
            float ttl = life * rng.range(0.7f, 1.2f);
            spawn(x, y, (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed, size, ttl, 3.2f, color);
        }
    }

    /** Emits an expanding ring of particles (used for boss slams and level-ups). */
    public void ring(float x, float y, Color color, int count, float speed, float size, float life) {
        for (int i = 0; i < count; i++) {
            double angle = (i / (double) count) * Math.PI * 2.0;
            spawn(x, y, (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed, size, life, 1.8f, color);
        }
    }

    private void spawn(float x, float y, float vx, float vy, float size, float life, float drag, Color color) {
        Particle p = pool[cursor];
        cursor = (cursor + 1) % POOL_SIZE;
        p.init(x, y, vx, vy, size, life, drag, color);
    }

    /** Updates all active particles. */
    public void update(float dt) {
        for (int i = 0; i < POOL_SIZE; i++) {
            if (pool[i].active) {
                pool[i].update(dt);
            }
        }
    }

    /** Renders visible active particles in world coordinates without allocating shapes. */
    public void render(Graphics2D g, Camera cam) {
        Composite old = g.getComposite();
        int lastBucket = -1;
        for (int i = 0; i < POOL_SIZE; i++) {
            Particle p = pool[i];
            if (!p.active || !cam.isVisible(p.x, p.y, p.size * 2)) {
                continue;
            }
            float t = Math.max(0f, Math.min(1f, p.life / p.maxLife));
            int bucket = Math.max(1, Math.round(t * ALPHA_STEPS));
            if (bucket != lastBucket) {
                g.setComposite(COMPOSITES[bucket]);
                lastBucket = bucket;
            }
            int r = Math.max(1, Math.round(p.size * (0.4f + 0.6f * t)));
            g.setColor(p.color);
            g.fillRect(Math.round(p.x) - r, Math.round(p.y) - r, r * 2, r * 2);
        }
        g.setComposite(old);
    }

    /** Counts currently active particles (useful for diagnostics/tests). */
    public int activeCount() {
        int c = 0;
        for (int i = 0; i < POOL_SIZE; i++) {
            if (pool[i].active) {
                c++;
            }
        }
        return c;
    }
}
