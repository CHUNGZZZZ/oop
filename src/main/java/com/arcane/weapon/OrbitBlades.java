package com.arcane.weapon;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CollisionMath;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.SlowEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Summons glowing arcane crescent blades that revolve continuously around the
 * wizard, slicing and knocking back nearby monsters.
 */
public final class OrbitBlades extends Weapon {
    private final int baseDamage;
    private final int baseBlades;
    private final float baseRadius;
    private final float radiusPerLevel;
    private final float bladeRadius;
    private final float spinSpeed;
    private final float hitCooldown;
    private final float knockback;
    private final float slowFactor;
    private final float slowDuration;

    private float angle;
    private final Map<Enemy, Float> enemyCooldowns = new WeakHashMap<>();
    private final List<Enemy> queryBuffer = new ArrayList<>();

    public OrbitBlades(GameConfig cfg) {
        super(cfg, "orbit_blades", "Orbit Blades",
                "Spinning arcane blades slice and chill foes around you.");
        this.baseDamage = cfg.i("orbit.damage");
        this.baseBlades = cfg.i("orbit.blades");
        this.baseRadius = cfg.f("orbit.radius");
        this.radiusPerLevel = cfg.f("orbit.radius_per_level");
        this.bladeRadius = cfg.f("orbit.blade_radius");
        this.spinSpeed = cfg.f("orbit.spin");
        this.hitCooldown = cfg.f("orbit.hit_cooldown");
        this.knockback = cfg.f("orbit.knockback");
        this.slowFactor = cfg.f("status.slow.factor");
        this.slowDuration = cfg.f("status.slow.duration");
    }

    @Override
    public void update(float dt, Player owner, World world) {
        float evoMult = evolved ? 1.45f : 1f;
        angle += (spinSpeed + (level - 1) * 0.35f) * evoMult * dt;

        // Tick per-enemy hit cooldowns
        Iterator<Map.Entry<Enemy, Float>> it = enemyCooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enemy, Float> entry = it.next();
            float rem = entry.getValue() - dt;
            if (rem <= 0f || !entry.getKey().isAlive()) {
                it.remove();
            } else {
                entry.setValue(rem);
            }
        }

        int count = bladeCount();
        float orbitR = orbitRadius();
        int dmg = scaledDamage(baseDamage, owner);
        world.queryEnemies(owner.x(), owner.y(), orbitR + bladeRadius + 40f, queryBuffer);

        for (int i = 0; i < count; i++) {
            double a = angle + (i * Math.PI * 2.0) / count;
            float bx = owner.x() + (float) Math.cos(a) * orbitR;
            float by = owner.y() + (float) Math.sin(a) * orbitR;

            for (int j = 0; j < queryBuffer.size(); j++) {
                Enemy e = queryBuffer.get(j);
                if (!e.isAlive() || enemyCooldowns.containsKey(e)) {
                    continue;
                }
                if (CollisionMath.circlesOverlap(bx, by, bladeRadius, e.x(), e.y(), e.radius())) {
                    float dx = e.x() - owner.x();
                    float dy = e.y() - owner.y();
                    float len = (float) Math.hypot(dx, dy);
                    float kx = len > 0.001f ? (dx / len) * knockback : 0f;
                    float ky = len > 0.001f ? (dy / len) * knockback : 0f;
                    world.hurtEnemy(e, dmg, kx, ky, evolved, id, Element.ICE);
                    float slowDur = slowDuration * world.theme().freezeSlowMultiplier();
                    e.applyStatus(new SlowEffect(slowDur, evolved ? slowFactor * 0.8f : slowFactor));
                    enemyCooldowns.put(e, evolved ? hitCooldown * 0.7f : hitCooldown);
                }
            }
        }
    }

    private int bladeCount() {
        return evolved ? 7 : (baseBlades + (level - 1));
    }

    private float orbitRadius() {
        return baseRadius + (level - 1) * radiusPerLevel + (evolved ? 18f : 0f);
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        float orbitR = orbitRadius();
        g.setColor(new Color(79, 227, 255, 42));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Ellipse2D.Float(owner.x() - orbitR, owner.y() - orbitR, orbitR * 2f, orbitR * 2f));

        int count = bladeCount();
        for (int i = 0; i < count; i++) {
            double a = angle + (i * Math.PI * 2.0) / count;
            float bx = owner.x() + (float) Math.cos(a) * orbitR;
            float by = owner.y() + (float) Math.sin(a) * orbitR;

            GlowCache.draw(g, bx, by, evolved ? Palette.ARCANE_VIOLET : Palette.ARCANE_CYAN, 24, 0.75f);

            FxSpriteBank.Sheet sheet = evolved
                    ? FxSpriteBank.Sheet.TEMPEST_RING
                    : FxSpriteBank.Sheet.ORBIT_BLADE;
            var sprite = FxSpriteBank.frame(sheet, (float) angle * 0.25f);
            if (sprite != null) {
                FxSpriteBank.drawRotated(g, sprite, bx, by, a + Math.PI / 2.0);
                continue;
            }

            AffineTransform old = g.getTransform();
            g.translate(bx, by);
            g.rotate(a + Math.PI / 2.0);
            Path2D blade = new Path2D.Float();
            blade.moveTo(-12, 5);
            blade.quadTo(0, -14, 14, 0);
            blade.quadTo(1, -4, -12, 5);
            blade.closePath();
            g.setPaint(new GradientPaint(-10, -10, Color.WHITE, 12, 4,
                    evolved ? Palette.ARCANE_VIOLET : Palette.ARCANE_CYAN));
            g.fill(blade);
            g.setColor(new Color(0x0b3a5c));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(blade);
            g.setTransform(old);
        }
    }

    @Override
    public String nextLevelSummary() {
        return I18n.t("weapon.orbit_blades.next");
    }

    @Override
    public String requiredPassiveId() {
        return "stat_speed";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.orbit_blades.evolved_name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.orbit_blades.evolved_desc");
    }
}
