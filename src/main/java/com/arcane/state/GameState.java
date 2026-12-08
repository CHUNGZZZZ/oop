package com.arcane.state;

import java.awt.Graphics2D;

/** State pattern interface for screens and active gameplay modes. */
public interface GameState {
    default void onEnter() {
    }

    default void onExit() {
    }

    void update(float dt);

    void render(Graphics2D g);
}
