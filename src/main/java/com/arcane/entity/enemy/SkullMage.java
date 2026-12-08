package com.arcane.entity.enemy;

import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Ranged cultist skull that keeps distance and launches ember orbs at the player. */
public final class SkullMage extends Enemy {
    private final float preferredRange;
    private final float fireCooldown;
    private final int projectileDamage;
    private final float projectileSpeed;
    private float fireTimer;

    public SkullMage(float x, float y, float radius, int hp, float speed, int contactDamage,
                     int xp, float preferredRange, float fireCooldown, int projectileDamage, float projectileSpeed) {
        super(EnemyType.SKULL_MAGE, x, y, radius, hp, speed, contactDamage, xp);
        this.preferredRange = preferredRange;
        this.fireCooldown = fireCooldown;
        this.projectileDamage = projectileDamage;
        this.projectileSpeed = projectileSpeed;
        this.fireTimer = fireCooldown * 0.6f;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float dx = p.x() - pos.x;
        float dy = p.y() - pos.y;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        float spd = effectiveSpeed();
        if (d > preferredRange) {
            pos.x += (dx / d) * spd * dt;
            pos.y += (dy / d) * spd * dt;
        } else if (d < preferredRange * 0.65f && d > 1f) {
            pos.x -= (dx / d) * spd * 0.7f * dt;
            pos.y -= (dy / d) * spd * 0.7f * dt;
        } else if (d > 1f) {
            // Subtle strafing
            pos.x += (-dy / d) * spd * 0.4f * dt;
            pos.y += (dx / d) * spd * 0.4f * dt;
        }

        fireTimer -= dt;
        if (fireTimer <= 0f && d <= preferredRange * 1.35f && d > 1f) {
            fireTimer = fireCooldown;
            float leadT = Math.min(0.55f, d / Math.max(1f, projectileSpeed));
            float aimX = p.x() + p.velocityX() * leadT;
            float aimY = p.y() + p.velocityY() * leadT;
            double baseAngle = Math.atan2(aimY - pos.y, aimX - pos.x);
            for (int k = -1; k <= 1; k++) {
                double angle = baseAngle + k * 0.22;
                float vx = (float) Math.cos(angle) * projectileSpeed;
                float vy = (float) Math.sin(angle) * projectileSpeed;
                world.addEnemyProjectile(new EnemyProjectile(pos.x, pos.y, vx, vy, 6.5f, projectileDamage, 3.0f));
            }
        }
    }

    @Override
    public Color burstColor() {
        return Palette.EMBER;
    }

    @Override
    protected String spriteKey() {
        return "skull_mage";
    }

    @Override
    protected int spriteSize() {
        return 42;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;

        // Hooded cloak
        Path2D cloak = new Path2D.Float();
        cloak.moveTo(c - 12, c + 15);
        cloak.lineTo(c - 9, c - 6);
        cloak.quadTo(c, c - 17, c + 9, c - 6);
        cloak.lineTo(c + 12, c + 15);
        cloak.quadTo(c + 4, c + 12, c, c + 16);
        cloak.quadTo(c - 4, c + 12, c - 12, c + 15);
        cloak.closePath();
        g.setPaint(new GradientPaint(c, c - 14, new Color(0x9b2c44), c, c + 15, new Color(0x2a0f25)));
        g.fill(cloak);
        g.setColor(new Color(0x160714));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(cloak);

        // Ivory skull
        g.setColor(new Color(0xe8e2d5));
        g.fill(new Ellipse2D.Float(c - 7, c - 11, 14, 13));
        g.fill(new java.awt.geom.Rectangle2D.Float(c - 4, c - 1, 8, 5));
        g.setColor(new Color(0x281e24));
        g.draw(new Ellipse2D.Float(c - 7, c - 11, 14, 13));

        // Glowing ember eye sockets
        g.setColor(new Color(0x1f0c14));
        g.fill(new Ellipse2D.Float(c - 5, c - 7, 4, 4));
        g.fill(new Ellipse2D.Float(c + 1, c - 7, 4, 4));
        g.setColor(Palette.EMBER);
        g.fill(new Ellipse2D.Float(c - 4, c - 6, 2, 2));
        g.fill(new Ellipse2D.Float(c + 2, c - 6, 2, 2));
    }
}
