package com.arcane.entity;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.BurnEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.Palette;
import com.arcane.weapon.Element;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;

/**
 * Timed AoE ground circle supporting both friendly burning lava pools (from
 * {@link com.arcane.weapon.InfernoMeteor}) and telegraphed sky meteor hazards
 * from the wave director.
 */
public final class GroundZone extends Entity {
    public enum Kind { LAVA_POOL, RED_HAZARD }

    private static final Stroke STROKE = new BasicStroke(2.2f);
    private final Kind kind;
    private final int damage;
    private final float maxDuration;
    private final String sourceWeaponId;
    private final boolean hurtsEnemies;
    private float remaining;
    private float tickTimer;
    private float anim;
    private final List<Enemy> hitBuffer = new ArrayList<>(16);

    public GroundZone(Kind kind, float x, float y, float radius, int damage, float duration) {
        this(kind, x, y, radius, damage, duration, "inferno_meteor", false);
    }

    public GroundZone(Kind kind, float x, float y, float radius, int damage, float duration, String sourceWeaponId) {
        this(kind, x, y, radius, damage, duration, sourceWeaponId, false);
    }

    public GroundZone(Kind kind, float x, float y, float radius, int damage, float duration,
                      String sourceWeaponId, boolean hurtsEnemies) {
        super(x, y, radius);
        this.kind = kind;
        this.damage = Math.max(1, damage);
        this.maxDuration = Math.max(0.1f, duration);
        this.sourceWeaponId = sourceWeaponId != null ? sourceWeaponId : "inferno_meteor";
        this.hurtsEnemies = hurtsEnemies;
        this.remaining = this.maxDuration;
        this.tickTimer = 0.25f;
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
        remaining -= dt;
        if (kind == Kind.LAVA_POOL) {
            tickTimer -= dt;
            if (tickTimer <= 0f) {
                tickTimer += 0.5f;
                world.queryEnemies(pos.x, pos.y, radius, hitBuffer);
                for (int i = 0; i < hitBuffer.size(); i++) {
                    Enemy e = hitBuffer.get(i);
                    if (e.isAlive()) {
                        world.hurtEnemy(e, damage, 0f, 0f, false, sourceWeaponId, Element.FIRE);
                        e.applyStatus(new BurnEffect(2.0f, 0.5f, Math.max(2, damage / 2)));
                    }
                }
            }
            if (remaining <= 0f) {
                kill();
            }
        } else {
            if (remaining <= 0f) {
                kill();
                world.playSound(SoundEffect.EXPLOSION);
                world.particles().ring(pos.x, pos.y, Palette.HP_RED, 18, 190f, 4.5f, 0.35f);
                var players = world.players();
                for (int i = 0; i < players.size(); i++) {
                    Player p = players.get(i);
                    if (!p.isDead() && Vector2.dist(pos.x, pos.y, p.x(), p.y()) <= radius + p.radius() * 0.6f) {
                        world.damagePlayer(p, damage);
                    }
                }
                if (hurtsEnemies) {
                    world.queryEnemies(pos.x, pos.y, radius, hitBuffer);
                    int blastEnemyDmg = Math.max(90, damage * 4);
                    for (int i = 0; i < hitBuffer.size(); i++) {
                        Enemy e = hitBuffer.get(i);
                        if (e.isAlive()) {
                            world.hurtEnemy(e, blastEnemyDmg, 0f, 0f, true, "other", Element.FIRE);
                        }
                    }
                }
            }
        }
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void render(Graphics2D g) {
        int cx = Math.round(pos.x);
        int cy = Math.round(pos.y);
        int r = Math.round(radius);

        if (kind == Kind.LAVA_POOL) {
            float fade = Math.max(0.25f, Math.min(1f, remaining / maxDuration));
            var sprite = FxSpriteBank.frame(FxSpriteBank.Sheet.LAVA_POOL, anim);
            if (sprite != null) {
                Composite old = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f * fade));
                g.drawImage(sprite, cx - r, cy - r, r * 2, r * 2, null);
                g.setComposite(old);
                return;
            }
            int alphaFill = Math.round(65 * fade);
            int alphaEdge = Math.round(170 * fade);
            g.setColor(new Color(255, 95, 25, alphaFill));
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            g.setColor(new Color(255, 165, 50, alphaEdge));
            g.setStroke(STROKE);
            g.drawOval(cx - r, cy - r, r * 2, r * 2);
        } else {
            float progress = 1f - Math.max(0f, remaining / maxDuration);
            g.setColor(new Color(255, 45, 70, 42));
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            g.setColor(Palette.HP_RED);
            g.setStroke(STROKE);
            g.drawOval(cx - r, cy - r, r * 2, r * 2);

            int inner = Math.max(4, Math.round(r * progress));
            g.setColor(new Color(255, 190, 90, 175));
            g.drawOval(cx - inner, cy - inner, inner * 2, inner * 2);
        }
    }
}
