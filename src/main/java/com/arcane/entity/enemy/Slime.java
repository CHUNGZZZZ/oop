package com.arcane.entity.enemy;

import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Slow gelatinous crimson slime that relentlessly chases the player. */
public final class Slime extends Enemy {
    public Slime(float x, float y, float radius, int hp, float speed, int damage, int xp) {
        super(EnemyType.SLIME, x, y, radius, hp, speed, damage, xp);
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float d = Vector2.dist(pos.x, pos.y, p.x(), p.y());
        if (d > 1f) {
            float hop = 0.85f + 0.25f * Math.abs((float) Math.sin(anim * 5f));
            float spd = effectiveSpeed();
            pos.x += (p.x() - pos.x) / d * spd * hop * dt;
            pos.y += (p.y() - pos.y) / d * spd * hop * dt;
        }
    }

    @Override
    public Color burstColor() {
        return Palette.BLOOD;
    }

    @Override
    protected String spriteKey() {
        return "slime";
    }

    @Override
    protected int spriteSize() {
        return 36;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        Path2D blob = new Path2D.Float();
        blob.moveTo(c - 13, c + 8);
        blob.curveTo(c - 14, c - 9, c - 6, c - 13, c, c - 12);
        blob.curveTo(c + 7, c - 13, c + 14, c - 9, c + 13, c + 8);
        blob.quadTo(c, c + 12, c - 13, c + 8);
        blob.closePath();

        g.setPaint(new GradientPaint(c, c - 12, new Color(0xff5a4e), c, c + 10, new Color(0x8a151b)));
        g.fill(blob);
        g.setColor(new Color(0x3a070a));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(blob);

        // Specular sheen
        g.setColor(new Color(255, 220, 210, 155));
        g.fill(new Ellipse2D.Float(c - 8, c - 9, 7, 4));

        // Glowing angry eyes
        g.setColor(new Color(0xffe17d));
        g.fill(new Ellipse2D.Float(c - 7, c - 2, 4.5f, 4.5f));
        g.fill(new Ellipse2D.Float(c + 2.5f, c - 2, 4.5f, 4.5f));
        g.setColor(new Color(0x2b0505));
        g.fill(new Ellipse2D.Float(c - 5.5f, c - 0.5f, 2f, 2f));
        g.fill(new Ellipse2D.Float(c + 4f, c - 0.5f, 2f, 2f));
    }
}
