package com.arcane.render;

import com.arcane.core.World;

import java.awt.Graphics2D;

/**
 * Bridge Pattern abstraction decoupling simulation ({@link World}) from the
 * underlying rendering backend (currently {@link SwingGraphicsRenderer}; can be
 * swapped to LibGDX/OpenGL without altering gameplay logic).
 */
public interface GameRenderer {
    /** Draws the arena floor, obstacles, pickups, entities, weapons, and particles. */
    void renderWorld(World world, Graphics2D g);

    /** Draws the screen-space HUD overlay. */
    void renderHud(World world, int width, int height, int fps, boolean muted, Graphics2D g);
}
