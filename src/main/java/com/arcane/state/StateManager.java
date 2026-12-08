package com.arcane.state;

import java.awt.Graphics2D;

/** Transitions cleanly between {@link GameState} instances. */
public final class StateManager {
    private GameState current;

    /** Switches to {@code next}, calling lifecycle hooks on exit and enter. */
    public void setState(GameState next) {
        if (current != null) {
            current.onExit();
        }
        current = next;
        if (current != null) {
            current.onEnter();
        }
    }

    public void update(float dt) {
        if (current != null) {
            current.update(dt);
        }
    }

    public void render(Graphics2D g) {
        if (current != null) {
            current.render(g);
        }
    }

    public GameState current() {
        return current;
    }
}
