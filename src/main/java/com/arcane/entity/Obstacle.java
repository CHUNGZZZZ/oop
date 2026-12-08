package com.arcane.entity;

import com.arcane.fx.ArenaTheme;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.fx.SpriteCache;
import com.arcane.fx.WorldSpriteBank;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/**
 * Indestructible arcane rune pillar providing tactical cover against enemy
 * projectiles and shaping pathing in the arena.
 */
public final class Obstacle {
    private final float x;
    private final float y;
    private final float radius;

    public Obstacle(float x, float y, float radius) {
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public float radius() {
        return radius;
    }

    /** Renders the pixel-art (or fallback octagon) stone pillar sprite for {@code theme}. */
    public void render(Graphics2D g, ArenaTheme theme) {
        BufferedImage sprite = WorldSpriteBank.pillar(theme);
        if (sprite != null) {
            g.setColor(Palette.SHADOW);
            g.fillOval(Math.round(x - radius * 1.05f), Math.round(y + radius * 0.4f),
                    Math.round(radius * 2.1f), Math.round(radius * 0.8f));
            g.drawImage(sprite, Math.round(x - sprite.getWidth() / 2f),
                    Math.round(y - sprite.getHeight() / 2f), null);
            return;
        }
        int size = Math.max(96, Math.round(radius * 3.6f));
        String key = "pillar_" + theme.name() + "_" + Math.round(radius);
        BufferedImage img = SpriteCache.get(key, size, (sg, sz) -> paintPillar(sg, sz, radius, theme));
        g.drawImage(img, Math.round(x - size / 2f), Math.round(y - size / 2f), null);
    }

    private static void paintPillar(Graphics2D g, int size, float r, ArenaTheme theme) {
        float cx = size / 2f;
        float cy = size / 2f;

        g.setColor(Palette.SHADOW);
        g.fill(new Ellipse2D.Float(cx - r * 1.15f, cy + r * 0.45f, r * 2.3f, r * 0.85f));

        GlowCache.draw(g, cx, cy, theme.pillarAccent(), Math.round(r * 1.55f), 0.25f);

        Path2D oct = octagon(cx, cy, r);
        g.setColor(theme.pillarFill());
        g.fill(oct);
        g.setColor(new Color(10, 12, 22, 220));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(oct);

        Path2D inner = octagon(cx, cy - 4f, r * 0.72f);
        g.setColor(theme.pillarFill().brighter());
        g.fill(inner);
        g.setColor(theme.pillarAccent());
        g.setStroke(new BasicStroke(1.6f));
        g.draw(inner);
        g.draw(new Ellipse2D.Float(cx - r * 0.28f, cy - 4f - r * 0.28f, r * 0.56f, r * 0.56f));
    }

    private static Path2D octagon(float cx, float cy, float r) {
        Path2D p = new Path2D.Float();
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8.0 + i * Math.PI / 4.0;
            float px = cx + (float) Math.cos(a) * r;
            float py = cy + (float) Math.sin(a) * r;
            if (i == 0) {
                p.moveTo(px, py);
            } else {
                p.lineTo(px, py);
            }
        }
        p.closePath();
        return p;
    }
}
