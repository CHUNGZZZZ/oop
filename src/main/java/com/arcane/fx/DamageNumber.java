package com.arcane.fx;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;

/** Floating damage or heal number that pops upward and fades out. */
public final class DamageNumber {
    private static final Font NORMAL_FONT = new Font("SansSerif", Font.BOLD, 15);
    private static final Font CRIT_FONT = new Font("SansSerif", Font.BOLD, 19);

    private float x;
    private float y;
    private float vy;
    private final String text;
    private final Color color;
    private final boolean big;
    private float life;
    private final float maxLife;

    /** Creates a floating number at world position {@code (x, y)}. */
    public DamageNumber(float x, float y, String text, Color color, boolean big) {
        this.x = x;
        this.y = y;
        this.vy = -58f;
        this.text = text;
        this.color = color;
        this.big = big;
        this.maxLife = 0.65f;
        this.life = maxLife;
    }

    /** Advances vertical drift and remaining lifetime. */
    public void update(float dt) {
        life -= dt;
        y += vy * dt;
        vy *= Math.max(0f, 1f - 3.0f * dt);
    }

    /** Draws the outlined number in world coordinates. */
    public void render(Graphics2D g) {
        if (life <= 0f) {
            return;
        }
        float alpha = Math.min(1f, (life / maxLife) * 1.6f);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        Text.outlinedCentered(g, text, x, y, big ? CRIT_FONT : NORMAL_FONT, color);
        g.setComposite(old);
    }

    public boolean isAlive() {
        return life > 0f;
    }
}
