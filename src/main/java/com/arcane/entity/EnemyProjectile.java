package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** A fireball shot by an enemy; it hurts the player on contact. */
public final class EnemyProjectile extends Entity {
    private final float vx;
    private final float vy;
    private final int damage;
    private float life;
    private float anim;

    public EnemyProjectile(float x, float y, float vx, float vy, float radius, int damage, float life) {
        super(x, y, radius);
        this.vx = vx;
        this.vy = vy;
        this.damage = damage;
        this.life = life;
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
        pos.x += vx * dt;
        pos.y += vy * dt;
        life -= dt;
        if (life <= 0f) {
            kill();
        }
    }

    public int damage() {
        return damage;
    }

    @Override
    public void render(Graphics2D g) {
        float pulse = 1f + 0.15f * (float) Math.sin(anim * 20);
        GlowCache.draw(g, pos.x, pos.y, Palette.EMBER, (int) (24 * pulse), 0.85f);
        var sprite = FxSpriteBank.frame(FxSpriteBank.Sheet.ENEMY_EMBER, anim);
        if (sprite != null) {
            g.drawImage(sprite, Math.round(pos.x) - 8, Math.round(pos.y) - 8, null);
            return;
        }
        float r = radius * pulse;
        g.setColor(new Color(0xff7a2a));
        g.fill(new Ellipse2D.Float(pos.x - r, pos.y - r, r * 2, r * 2));
        g.setColor(new Color(0xffe2a0));
        g.fill(new Ellipse2D.Float(pos.x - r * 0.5f, pos.y - r * 0.5f, r, r));
    }
}
