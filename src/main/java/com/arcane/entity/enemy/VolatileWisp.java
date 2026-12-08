package com.arcane.entity.enemy;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Unstable ember spirit that fuses near the player or upon death, detonating
 * in an AoE blast that can chain-damage nearby enemies if kited skilfully.
 */
public final class VolatileWisp extends Enemy {
    private static final Stroke RING_STROKE = new BasicStroke(2.2f);

    private final float explodeRadius;
    private final int playerExplosionDamage;
    private final int chainEnemyDamage;
    private final float fuseTime;

    private boolean priming;
    private float fuseTimer;
    private boolean detonated;

    public VolatileWisp(float x, float y, float radius, int hp, float speed, int contactDamage,
                        float explodeRadius, int playerExplosionDamage, int chainEnemyDamage,
                        float fuseTime, int xp) {
        super(EnemyType.VOLATILE_WISP, x, y, radius, hp, speed, contactDamage, xp);
        this.explodeRadius = explodeRadius;
        this.playerExplosionDamage = playerExplosionDamage;
        this.chainEnemyDamage = chainEnemyDamage;
        this.fuseTime = fuseTime;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float d = Vector2.dist(pos.x, pos.y, p.x(), p.y());

        if (!priming) {
            if (d <= radius + p.radius() + 34f) {
                priming = true;
                fuseTimer = fuseTime;
            } else if (d > 1f) {
                float spd = effectiveSpeed();
                pos.x += (p.x() - pos.x) / d * spd * dt;
                pos.y += (p.y() - pos.y) / d * spd * dt;
            }
            return;
        }

        fuseTimer -= dt;
        if (fuseTimer <= 0f) {
            detonate(world);
            kill();
        }
    }

    /** Triggers AoE detonation hurting nearby monsters and (if close) the player. */
    public void detonate(World world) {
        if (detonated || world == null) {
            return;
        }
        detonated = true;
        world.playSound(SoundEffect.EXPLOSION);
        world.particles().ring(pos.x, pos.y, Palette.EMBER, 18, 210f, 5f, 0.35f);

        var players = world.players();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (!p.isDead() && Vector2.dist(pos.x, pos.y, p.x(), p.y()) <= explodeRadius + p.radius()) {
                world.damagePlayer(p, playerExplosionDamage);
            }
        }

        List<Enemy> nearby = new ArrayList<>();
        world.queryEnemies(pos.x, pos.y, explodeRadius, nearby);
        for (int i = 0; i < nearby.size(); i++) {
            Enemy other = nearby.get(i);
            if (other != this && other.isAlive()) {
                world.hurtEnemy(other, chainEnemyDamage, 0f, 0f, true);
            }
        }
    }

    public boolean isPriming() {
        return priming;
    }

    public boolean hasDetonated() {
        return detonated;
    }

    @Override
    protected void renderExtra(Graphics2D g) {
        if (priming) {
            int r = Math.round(explodeRadius);
            g.setColor(new Color(255, 110, 30, 55));
            g.fillOval(Math.round(pos.x) - r, Math.round(pos.y) - r, r * 2, r * 2);
            g.setColor(Palette.EMBER);
            g.setStroke(RING_STROKE);
            g.drawOval(Math.round(pos.x) - r, Math.round(pos.y) - r, r * 2, r * 2);
        }
    }

    @Override
    public Color burstColor() {
        return Palette.EMBER;
    }

    @Override
    protected String spriteKey() {
        return "volatile_wisp";
    }

    @Override
    protected int spriteSize() {
        return 36;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        GlowCache.draw(g, c, c, Palette.EMBER, 16, 0.9f);
        g.setColor(new Color(0xff6b21));
        g.fill(new Ellipse2D.Float(c - 9, c - 9, 18, 18));
        g.setColor(new Color(0xfff0a0));
        g.fill(new Ellipse2D.Float(c - 4.5f, c - 4.5f, 9, 9));
    }
}
