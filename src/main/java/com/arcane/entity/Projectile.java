package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.weapon.Element;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** A player spell projectile that flies straight and damages enemies it touches. */
public final class Projectile extends Entity {
    private final float vx;
    private final float vy;
    private final int damage;
    private final float knockback;
    private final boolean appliesBurn;
    private final Color beamColor;
    private final String sourceWeaponId;
    private final Color[] trailColors;
    private float life;
    private float anim;
    private int pierce;
    private final List<Enemy> alreadyHit = new ArrayList<>(4);

    /** Backwards-compatible constructor for standard arcane bolts. */
    public Projectile(float x, float y, float vx, float vy, float radius,
                      int damage, float life, int pierce, float knockback) {
        this(x, y, vx, vy, radius, damage, life, pierce, knockback, false, Palette.ARCANE_CYAN);
    }

    /** Full constructor supporting burn status and evolved Void Ray colouring. */
    public Projectile(float x, float y, float vx, float vy, float radius,
                      int damage, float life, int pierce, float knockback,
                      boolean appliesBurn, Color beamColor) {
        this(x, y, vx, vy, radius, damage, life, pierce, knockback, appliesBurn, beamColor, "magic_bolt");
    }

    /** Full constructor with explicit weapon id for per-weapon damage tracking. */
    public Projectile(float x, float y, float vx, float vy, float radius,
                      int damage, float life, int pierce, float knockback,
                      boolean appliesBurn, Color beamColor, String sourceWeaponId) {
        super(x, y, radius);
        this.vx = vx;
        this.vy = vy;
        this.damage = damage;
        this.life = life;
        this.pierce = pierce;
        this.knockback = knockback;
        this.appliesBurn = appliesBurn;
        this.beamColor = beamColor != null ? beamColor : Palette.ARCANE_CYAN;
        this.sourceWeaponId = sourceWeaponId != null ? sourceWeaponId : "magic_bolt";
        this.trailColors = new Color[]{
                new Color(this.beamColor.getRed(), this.beamColor.getGreen(), this.beamColor.getBlue(), 73),
                new Color(this.beamColor.getRed(), this.beamColor.getGreen(), this.beamColor.getBlue(), 51),
                new Color(this.beamColor.getRed(), this.beamColor.getGreen(), this.beamColor.getBlue(), 29)
        };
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

    /** True if this projectile has not already damaged {@code e}. */
    public boolean canHit(Enemy e) {
        return alive && !alreadyHit.contains(e);
    }

    /** Records a hit and uses up pierce. */
    public void registerHit(Enemy e) {
        alreadyHit.add(e);
        if (pierce-- <= 0) {
            kill();
        }
    }

    public int damage() {
        return damage;
    }

    public float knockback() {
        return knockback;
    }

    public boolean appliesBurn() {
        return appliesBurn;
    }

    public String sourceWeaponId() {
        return sourceWeaponId;
    }

    public Element element() {
        return appliesBurn ? Element.FIRE : Element.NONE;
    }

    /** Unit direction x of travel. */
    public float dirX() {
        float len = (float) Math.sqrt(vx * vx + vy * vy);
        return len == 0 ? 0 : vx / len;
    }

    /** Unit direction y of travel. */
    public float dirY() {
        float len = (float) Math.sqrt(vx * vx + vy * vy);
        return len == 0 ? 0 : vy / len;
    }

    @Override
    public void render(Graphics2D g) {
        float dx = dirX();
        float dy = dirY();
        // trail
        for (int i = 3; i >= 1; i--) {
            float t = i * 7f;
            int r = Math.max(1, Math.round(radius * (1f - i * 0.2f)));
            g.setColor(trailColors[i - 1]);
            g.fillOval(Math.round(pos.x - dx * t) - r, Math.round(pos.y - dy * t) - r, r * 2, r * 2);
        }
        GlowCache.draw(g, pos.x, pos.y, beamColor, appliesBurn ? 26 : 22, 0.9f);
        FxSpriteBank.Sheet sheet = beamColor.equals(Palette.ARCANE_VIOLET)
                ? FxSpriteBank.Sheet.VOID_RAY
                : FxSpriteBank.Sheet.MAGIC_BOLT;
        var sprite = FxSpriteBank.frame(sheet, anim);
        if (sprite != null) {
            FxSpriteBank.drawRotated(g, sprite, pos.x, pos.y, Math.atan2(dy, dx));
            return;
        }
        AffineTransform old = g.getTransform();
        g.translate(pos.x, pos.y);
        g.rotate(Math.atan2(dy, dx));
        g.setColor(beamColor);
        g.fill(new Ellipse2D.Float(-radius * 1.5f, -radius * 0.6f, radius * 3f, radius * 1.2f));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(-radius * 0.8f, -radius * 0.3f, radius * 1.6f, radius * 0.6f));
        g.setTransform(old);
    }
}
