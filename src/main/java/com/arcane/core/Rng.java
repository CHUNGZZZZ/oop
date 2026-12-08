package com.arcane.core;

import java.util.Random;

/** Seeded random source injected into systems so runs and tests are reproducible. */
public final class Rng {
    private final Random random;

    /** Creates a generator with a fixed seed. */
    public Rng(long seed) {
        this.random = new Random(seed);
    }

    /** Uniform float in [0, 1). */
    public float nextFloat() {
        return random.nextFloat();
    }

    /** Uniform float in [min, max). */
    public float range(float min, float max) {
        return min + (max - min) * random.nextFloat();
    }

    /** Uniform int in [0, bound). */
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }
}
