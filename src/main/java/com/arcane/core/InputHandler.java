package com.arcane.core;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.util.Arrays;

/**
 * Collects keyboard and mouse state from the Swing event thread for the game thread.
 * "Pressed" flags last one update tick, so each press is handled exactly once.
 */
public final class InputHandler implements KeyListener, MouseListener, MouseMotionListener {
    private static final int KEY_COUNT = 1024;
    private final boolean[] down = new boolean[KEY_COUNT];
    private final boolean[] pressed = new boolean[KEY_COUNT];
    private boolean clicked;
    private int mouseX;
    private int mouseY;

    /** True while the key is held. */
    public synchronized boolean isDown(int keyCode) {
        return valid(keyCode) && down[keyCode];
    }

    /** True only on the tick the key went down. */
    public synchronized boolean wasPressed(int keyCode) {
        return valid(keyCode) && pressed[keyCode];
    }

    /** True if the mouse was clicked this tick. */
    public synchronized boolean wasClicked() {
        return clicked;
    }

    public synchronized int mouseX() {
        return mouseX;
    }

    public synchronized int mouseY() {
        return mouseY;
    }

    /** Clears one-tick flags; called by the game loop after every update. */
    public synchronized void endFrame() {
        Arrays.fill(pressed, false);
        clicked = false;
    }

    /** Programmatic key state, used by the automated screenshot tour. */
    public synchronized void setDown(int keyCode, boolean isDown) {
        if (!valid(keyCode)) {
            return;
        }
        if (isDown && !down[keyCode]) {
            pressed[keyCode] = true;
        }
        down[keyCode] = isDown;
    }

    private static boolean valid(int keyCode) {
        return keyCode >= 0 && keyCode < KEY_COUNT;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        setDown(e.getKeyCode(), true);
    }

    @Override
    public void keyReleased(KeyEvent e) {
        setDown(e.getKeyCode(), false);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // not used
    }

    @Override
    public synchronized void mousePressed(MouseEvent e) {
        clicked = true;
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public synchronized void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseMoved(e);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        // not used
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        // not used
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        // not used
    }

    @Override
    public void mouseExited(MouseEvent e) {
        // not used
    }
}
