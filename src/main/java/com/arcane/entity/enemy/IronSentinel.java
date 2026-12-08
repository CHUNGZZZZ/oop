package com.arcane.entity.enemy;

import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;

/**
 * Heavy armored vanguard bearing a directional energy shield that halves
 * frontal direct projectile damage and resists knockback.
 */
public final class IronSentinel extends Enemy {
    private static final Stroke SHIELD_STROKE = new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private final float armorReduction;
    private float facingX = -1f;
    private float facingY;

    public IronSentinel(float x, float y, float radius, int hp, float speed,
                        float armorReduction, int damage, int xp) {
        super(EnemyType.IRON_SENTINEL, x, y, radius, hp, speed, damage, xp);
        this.armorReduction = armorReduction;
    }

    @Override
    protected float knockbackResist() {
        return 0.20f;
    }

    @Override
    protected int filterDamage(int amount, boolean isProjectile, float srcX, float srcY) {
        if (!isProjectile) {
            return amount;
        }
        float dx = srcX - pos.x;
        float dy = srcY - pos.y;
        float len = (float) Math.hypot(dx, dy);
        if (len > 0.001f) {
            float dot = (dx / len) * facingX + (dy / len) * facingY;
            if (dot > 0.15f) {
                return Math.max(1, Math.round(amount * (1f - armorReduction)));
            }
        }
        return amount;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float dx = p.x() - pos.x;
        float dy = p.y() - pos.y;
        float d = (float) Math.hypot(dx, dy);
        if (d > 1f) {
            facingX = dx / d;
            facingY = dy / d;
            float spd = effectiveSpeed();
            pos.x += facingX * spd * dt;
            pos.y += facingY * spd * dt;
        }
    }

    @Override
    protected void renderExtra(Graphics2D g) {
        double angleDeg = Math.toDegrees(Math.atan2(-facingY, facingX));
        g.setColor(Palette.ARCANE_CYAN);
        g.setStroke(SHIELD_STROKE);
        float sr = radius + 4f;
        g.draw(new Arc2D.Float(pos.x - sr, pos.y - sr, sr * 2f, sr * 2f, (float) (angleDeg - 55), 110f, Arc2D.OPEN));
    }

    @Override
    public Color burstColor() {
        return Palette.TEXT_DIM;
    }

    @Override
    protected String spriteKey() {
        return "iron_sentinel";
    }

    @Override
    protected int spriteSize() {
        return 48;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        Path2D armor = new Path2D.Float();
        armor.moveTo(c - 15, c + 14);
        armor.lineTo(c - 17, c - 6);
        armor.lineTo(c - 9, c - 17);
        armor.lineTo(c + 9, c - 17);
        armor.lineTo(c + 17, c - 6);
        armor.lineTo(c + 15, c + 14);
        armor.closePath();

        g.setPaint(new GradientPaint(c, c - 17, new Color(0x6c7b99), c, c + 14, new Color(0x272e3f)));
        g.fill(armor);
        g.setColor(new Color(0x10131d));
        g.setStroke(new BasicStroke(2f));
        g.draw(armor);

        // Helmet visor slit
        g.setColor(new Color(0x141824));
        g.fillRect(Math.round(c - 8), Math.round(c - 9), 16, 4);
        g.setColor(Palette.ARCANE_CYAN);
        g.fillRect(Math.round(c - 6), Math.round(c - 8), 12, 2);
    }
}
