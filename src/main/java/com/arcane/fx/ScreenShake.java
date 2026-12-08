package com.arcane.fx;

import com.arcane.core.Camera;
import com.arcane.core.GameConfig;
import com.arcane.core.Rng;

/** Trauma-based camera screen shake that decays smoothly over time. */
public final class ScreenShake {
    private final float maxOffset;
    private float trauma;
    private boolean enabled = true;

    /** Creates a shake controller reading max offset from {@code cfg}. */
    public ScreenShake(GameConfig cfg) {
        this.maxOffset = cfg.f("fx.shake_max_offset");
    }

    /** Enables or disables camera screen shake (driven by GameSettings). */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            trauma = 0f;
        }
    }

    /** Adds trauma in [0, 1], clamped to 1. */
    public void addTrauma(float amount) {
        if (!enabled) {
            return;
        }
        trauma = Math.min(1f, trauma + Math.max(0f, amount));
    }

    /** Decays trauma and writes the resulting jitter offset onto {@code cam}. */
    public void update(float dt, Camera cam, Rng rng) {
        if (!enabled || trauma <= 0f) {
            cam.setShake(0f, 0f);
            return;
        }
        float shake = trauma * trauma;
        float ox = (rng.nextFloat() * 2f - 1f) * maxOffset * shake;
        float oy = (rng.nextFloat() * 2f - 1f) * maxOffset * shake;
        cam.setShake(ox, oy);
        trauma = Math.max(0f, trauma - 1.8f * dt);
    }

    /** Resets active shake immediately. */
    public void clear(Camera cam) {
        trauma = 0f;
        cam.setShake(0f, 0f);
    }
}
