package com.arcane.entity.enemy;

import com.arcane.core.World;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Player;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Mid-Boss appearing at 90 seconds: orbits mid-range, unleashes rotating
 * 6-orb spiral volleys, and summons Bat packs.
 */
public final class CrimsonLich extends Enemy {
    private final float volleyCooldown;
    private final int projectileDamage;
    private final float projectileSpeed;
    private final float summonCooldown;

    private float volleyTimer;
    private float summonTimer;
    private float spiralOffset;

    public CrimsonLich(float x, float y, float radius, int hp, float speed, int contactDamage, int xp,
                       float volleyCooldown, int projectileDamage, float projectileSpeed, float summonCooldown) {
        super(EnemyType.CRIMSON_LICH, x, y, radius, hp, speed, contactDamage, xp);
        this.volleyCooldown = volleyCooldown;
        this.projectileDamage = projectileDamage;
        this.projectileSpeed = projectileSpeed;
        this.summonCooldown = summonCooldown;
        this.volleyTimer = 1.1f;
        this.summonTimer = 4.0f;
    }

    @Override
    protected float knockbackResist() {
        return 0.15f;
    }

    @Override
    public boolean isMiniBoss() {
        return true;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float dx = p.x() - pos.x;
        float dy = p.y() - pos.y;
        float d = (float) Math.hypot(dx, dy);
        float spd = effectiveSpeed();
        if (d > 260f && d > 1f) {
            pos.x += (dx / d) * spd * dt;
            pos.y += (dy / d) * spd * dt;
        } else if (d > 1f) {
            pos.x += (-dy / d) * spd * 0.7f * dt;
            pos.y += (dx / d) * spd * 0.7f * dt;
        }

        volleyTimer -= dt;
        if (volleyTimer <= 0f) {
            volleyTimer = volleyCooldown;
            spiralOffset += 0.45f;
            for (int i = 0; i < 6; i++) {
                double a = spiralOffset + (i * Math.PI * 2.0) / 6.0;
                float vx = (float) Math.cos(a) * projectileSpeed;
                float vy = (float) Math.sin(a) * projectileSpeed;
                world.addEnemyProjectile(new EnemyProjectile(pos.x, pos.y, vx, vy, 7.5f, projectileDamage, 3.6f));
            }
        }

        summonTimer -= dt;
        if (summonTimer <= 0f) {
            summonTimer = summonCooldown;
            float hpScale = world.spawner().hpMultiplier(world.elapsedTime());
            for (int i = 0; i < 3; i++) {
                double a = i * (Math.PI * 2.0 / 3.0);
                Enemy bat = world.enemyFactory().create(
                        EnemyType.BAT, pos.x + (float) Math.cos(a) * 48f,
                        pos.y + (float) Math.sin(a) * 48f, hpScale);
                world.spawnEnemy(bat);
            }
        }
    }

    @Override
    protected void renderExtra(Graphics2D g) {
        GlowCache.draw(g, pos.x, pos.y, Palette.ARCANE_VIOLET, 54, 0.55f);
    }

    @Override
    public Color burstColor() {
        return Palette.ARCANE_VIOLET;
    }

    @Override
    protected String spriteKey() {
        return "crimson_lich";
    }

    @Override
    protected int spriteSize() {
        return 72;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        Path2D robe = new Path2D.Float();
        robe.moveTo(c - 20, c + 26);
        robe.lineTo(c - 15, c - 12);
        robe.quadTo(c, c - 28, c + 15, c - 12);
        robe.lineTo(c + 20, c + 26);
        robe.quadTo(c + 8, c + 19, c, c + 28);
        robe.quadTo(c - 8, c + 19, c - 20, c + 26);
        robe.closePath();

        g.setPaint(new GradientPaint(c, c - 26, new Color(0xc93b7b), c, c + 26, new Color(0x3a0f3b)));
        g.fill(robe);
        g.setColor(Palette.GOLD);
        g.setStroke(new BasicStroke(2f));
        g.draw(robe);

        // Floating skull & horned crown
        g.setColor(new Color(0xf4eee6));
        g.fill(new Ellipse2D.Float(c - 10, c - 18, 20, 18));
        g.setColor(new Color(0x280d28));
        g.fill(new Ellipse2D.Float(c - 7, c - 12, 5, 5));
        g.fill(new Ellipse2D.Float(c + 2, c - 12, 5, 5));
        g.setColor(Palette.ARCANE_CYAN);
        g.fill(new Ellipse2D.Float(c - 5.5f, c - 10.5f, 2.5f, 2.5f));
        g.fill(new Ellipse2D.Float(c + 3.5f, c - 10.5f, 2.5f, 2.5f));
    }
}
