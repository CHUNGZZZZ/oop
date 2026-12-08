package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.BurnEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.weapon.Element;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.HashSet;
import java.util.Set;

/**
 * Boomerang blade thrown by {@link com.arcane.weapon.RunicChakram}: flies out
 * to {@code maxDist} and curves back to the player, hitting enemies once per pass.
 */
public final class ChakramProjectile extends Entity {
    private static final Stroke BLADE_STROKE = new BasicStroke(2.5f);

    private float dirX;
    private float dirY;
    private final float speed;
    private final float maxDist;
    private final int damage;
    private final float knockback;
    private final boolean evolved;
    private final String sourceWeaponId;

    private float traveled;
    private boolean returning;
    private float spin;
    private float anim;
    private final Set<Enemy> hitThisPass = new HashSet<>();

    public ChakramProjectile(float x, float y, float dirX, float dirY, float radius,
                             float speed, float maxDist, int damage, float knockback, boolean evolved) {
        this(x, y, dirX, dirY, radius, speed, maxDist, damage, knockback, evolved, "runic_chakram");
    }

    public ChakramProjectile(float x, float y, float dirX, float dirY, float radius,
                             float speed, float maxDist, int damage, float knockback,
                             boolean evolved, String sourceWeaponId) {
        super(x, y, radius);
        this.dirX = dirX;
        this.dirY = dirY;
        this.speed = speed;
        this.maxDist = maxDist;
        this.damage = damage;
        this.knockback = knockback;
        this.evolved = evolved;
        this.sourceWeaponId = sourceWeaponId != null ? sourceWeaponId : "runic_chakram";
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
        spin += (evolved ? 18f : 13f) * dt;
        if (!returning) {
            float step = speed * dt;
            pos.x += dirX * step;
            pos.y += dirY * step;
            traveled += step;
            if (traveled >= maxDist) {
                returning = true;
                hitThisPass.clear();
            }
        } else {
            Player p = world.nearestLivingPlayer(pos.x, pos.y);
            float dx = p.x() - pos.x;
            float dy = p.y() - pos.y;
            float d = (float) Math.hypot(dx, dy);
            if (d <= p.radius() + radius) {
                kill();
                return;
            }
            float step = speed * 1.15f * dt;
            pos.x += (dx / d) * step;
            pos.y += (dy / d) * step;
        }
    }

    public boolean canHit(Enemy e) {
        return alive && !hitThisPass.contains(e);
    }

    /** Registers a hit and applies Blood Moon Glaive pull + Burn if evolved. */
    public void onHit(Enemy e, World world) {
        hitThisPass.add(e);
        float kx = evolved ? (pos.x - e.x()) * 1.2f : dirX * knockback;
        float ky = evolved ? (pos.y - e.y()) * 1.2f : dirY * knockback;
        world.hurtEnemy(e, damage, kx, ky, evolved, sourceWeaponId,
                evolved ? Element.FIRE : Element.NONE);
        if (evolved && e.isAlive()) {
            e.applyStatus(new BurnEffect(2.5f, 0.5f, Math.max(2, damage / 4)));
        }
    }

    public boolean isReturning() {
        return returning;
    }

    @Override
    public void render(Graphics2D g) {
        Color c = evolved ? Palette.HP_RED : Palette.GOLD;
        GlowCache.draw(g, pos.x, pos.y, c, Math.round(radius * 1.9f), 0.7f);

        FxSpriteBank.Sheet sheet = evolved
                ? FxSpriteBank.Sheet.BLOOD_GLAIVE
                : FxSpriteBank.Sheet.CHAKRAM;
        var sprite = FxSpriteBank.frame(sheet, anim);
        if (sprite != null) {
            FxSpriteBank.drawRotated(g, sprite, pos.x, pos.y, spin);
            return;
        }

        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(spin);

        int r = Math.round(radius);
        g.setColor(c);
        g.setStroke(BLADE_STROKE);
        g.drawOval(-r, -r, r * 2, r * 2);
        g.setColor(Color.WHITE);
        g.drawLine(-r - 3, 0, r + 3, 0);
        g.drawLine(0, -r - 3, 0, r + 3);
        g.setTransform(old);
    }
}
