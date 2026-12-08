package com.arcane.entity.enemy;

import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Fast nocturnal bat that swarms the player with slight weaving motion. */
public final class Bat extends Enemy {
    private final float phaseOffset;

    public Bat(float x, float y, float radius, int hp, float speed, int damage, int xp, float phaseOffset) {
        super(EnemyType.BAT, x, y, radius, hp, speed, damage, xp);
        this.phaseOffset = phaseOffset;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float dx = p.x() - pos.x;
        float dy = p.y() - pos.y;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d > 1f) {
            float nx = dx / d;
            float ny = dy / d;
            float weave = (float) Math.sin(anim * 6f + phaseOffset) * 0.25f;
            float spd = effectiveSpeed();
            pos.x += (nx - ny * weave) * spd * dt;
            pos.y += (ny + nx * weave) * spd * dt;
        }
    }

    @Override
    public Color burstColor() {
        return Palette.ARCANE_VIOLET;
    }

    @Override
    protected String spriteKey() {
        return ((int) (anim * 12) % 2 == 0) ? "bat_up" : "bat_down";
    }

    @Override
    protected int spriteSize() {
        return 36;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        boolean wingsUp = "bat_up".equals(spriteKey());
        float wy = wingsUp ? -7f : 4f;

        // Bat wings
        Path2D wings = new Path2D.Float();
        wings.moveTo(c, c - 2);
        wings.quadTo(c - 10, c + wy - 4, c - 16, c + wy);
        wings.quadTo(c - 11, c + 4, c - 5, c + 4);
        wings.lineTo(c + 5, c + 4);
        wings.quadTo(c + 11, c + 4, c + 16, c + wy);
        wings.quadTo(c + 10, c + wy - 4, c, c - 2);
        wings.closePath();

        g.setColor(new Color(0x52216b));
        g.fill(wings);
        g.setColor(new Color(0x1e092b));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(wings);

        // Ears + body
        Path2D body = new Path2D.Float();
        body.moveTo(c - 5, c + 4);
        body.lineTo(c - 5, c - 7);
        body.lineTo(c - 2, c - 4);
        body.lineTo(c + 2, c - 4);
        body.lineTo(c + 5, c - 7);
        body.lineTo(c + 5, c + 4);
        body.quadTo(c, c + 8, c - 5, c + 4);
        body.closePath();
        g.setColor(new Color(0x7d329e));
        g.fill(body);
        g.setColor(new Color(0x210a30));
        g.draw(body);

        // Red eyes
        g.setColor(new Color(0xff3e55));
        g.fill(new Ellipse2D.Float(c - 3.8f, c - 2, 2.6f, 2.6f));
        g.fill(new Ellipse2D.Float(c + 1.2f, c - 2, 2.6f, 2.6f));
    }
}
