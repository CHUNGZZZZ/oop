package com.arcane.entity;

import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.fx.GlowCache;
import com.arcane.fx.SpriteCache;
import com.arcane.fx.WorldSpriteBank;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/** An experience crystal dropped by a defeated enemy; flies to the player when near. */
public final class XpGem extends Entity {
    private final int value;
    private final float pullSpeed;
    private boolean pulled;
    private float anim;

    public XpGem(float x, float y, float radius, int value, float pullSpeed, float phase) {
        super(x, y, radius);
        this.value = value;
        this.pullSpeed = pullSpeed;
        this.anim = phase;
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        if (p == null) {
            return;
        }
        float d = Vector2.dist(pos.x, pos.y, p.x(), p.y());
        if (!pulled && d < p.magnet()) {
            pulled = true;
        }
        if (pulled && d > 0.001f) {
            float step = Math.min(d, pullSpeed * dt * (1f + 300f / Math.max(d, 30f)));
            pos.x += (p.x() - pos.x) / d * step;
            pos.y += (p.y() - pos.y) / d * step;
        }
    }

    public int value() {
        return value;
    }

    /** Immediately pulls this crystal toward the player regardless of magnet radius. */
    public void forcePull() {
        pulled = true;
    }

    @Override
    public void render(Graphics2D g) {
        int tier = value >= 5 ? 2 : (value >= 3 ? 1 : 0);
        float bob = (float) Math.sin(anim * 4f) * 2f;
        BufferedImage sprite = WorldSpriteBank.xpGem(tier);
        if (sprite != null) {
            g.drawImage(sprite, Math.round(pos.x - sprite.getWidth() / 2f),
                    Math.round(pos.y + bob - sprite.getHeight() / 2f), null);
            return;
        }
        int size = tier == 2 ? 64 : (tier == 1 ? 52 : 44);
        String key = "xpgem_t" + tier;
        BufferedImage img = SpriteCache.get(key, size, (sg, sz) -> paintGem(sg, sz, tier, radius));
        g.drawImage(img, Math.round(pos.x - size / 2f), Math.round(pos.y + bob - size / 2f), null);
    }

    private static void paintGem(Graphics2D g, int size, int tier, float baseRadius) {
        Color main;
        Color dark;
        float scale;
        if (tier == 2) {
            main = new Color(0xffd34d);
            dark = new Color(0xb3741a);
            scale = 1.6f;
        } else if (tier == 1) {
            main = new Color(0x6fb8ff);
            dark = new Color(0x1f4fb3);
            scale = 1.25f;
        } else {
            main = new Color(0x6dff9a);
            dark = new Color(0x138a45);
            scale = 1f;
        }
        float s = baseRadius * scale;
        float cx = size / 2f;
        float cy = size / 2f;
        GlowCache.draw(g, cx, cy, main, Math.round(s * 3.0f), 0.55f);

        Path2D d = new Path2D.Float();
        d.moveTo(cx, cy - s * 1.4f);
        d.lineTo(cx + s, cy);
        d.lineTo(cx, cy + s * 1.4f);
        d.lineTo(cx - s, cy);
        d.closePath();
        g.setPaint(new GradientPaint(cx - s, cy - s, main, cx + s, cy + s, dark));
        g.fill(d);

        g.setColor(new Color(255, 255, 255, 200));
        Path2D shine = new Path2D.Float();
        shine.moveTo(cx, cy - s * 1.1f);
        shine.lineTo(cx + s * 0.35f, cy - s * 0.2f);
        shine.lineTo(cx, cy);
        shine.closePath();
        g.fill(shine);
    }
}
