package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.fx.WorldSpriteBank;
import com.arcane.system.EventBus;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;

/** Rare arcane magnet orb that pulls every XP crystal on the entire arena toward the player. */
public final class MagnetOrb extends WorldPickup {
    public MagnetOrb(float x, float y, float radius) {
        super(x, y, radius);
    }

    @Override
    public void collect(World world) {
        if (!alive) {
            return;
        }
        kill();
        world.magnetizeAllGems();
        world.events().publish(new EventBus.MagnetTriggeredEvent(pos.x, pos.y));
    }

    @Override
    public void render(Graphics2D g) {
        float bob = (float) Math.sin(anim * 4.5f) * 2.5f;
        float cy = pos.y + bob;
        GlowCache.draw(g, pos.x, cy, Palette.ARCANE_CYAN, 28, 0.75f);

        var sprite = WorldSpriteBank.magnetOrb();
        if (sprite != null) {
            g.drawImage(sprite, Math.round(pos.x) - sprite.getWidth() / 2,
                    Math.round(cy) - sprite.getHeight() / 2, null);
            return;
        }

        g.setColor(new Color(16, 26, 48));
        g.fill(new Ellipse2D.Float(pos.x - radius, cy - radius, radius * 2, radius * 2));
        g.setColor(Palette.ARCANE_CYAN);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(new Ellipse2D.Float(pos.x - radius, cy - radius, radius * 2, radius * 2));

        // Inner horseshoe magnet U-arc
        g.setColor(Palette.HP_RED);
        g.draw(new Arc2D.Float(pos.x - 6, cy - 5, 12, 11, 180, 180, Arc2D.OPEN));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(pos.x - 7, cy - 5, 3, 4));
        g.fill(new Ellipse2D.Float(pos.x + 4, cy - 5, 3, 4));
    }
}
