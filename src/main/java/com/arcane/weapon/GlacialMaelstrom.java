package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CollisionMath;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.entity.status.SlowEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Legendary Fusion weapon (Tempest Ring + Absolute Zero + Fusion Core):
 * spins 8 razor frost blades around the player while emitting periodic
 * wide freeze shockwaves that trigger Ice Shatter explosions on frozen kills.
 */
public final class GlacialMaelstrom extends Weapon {
    private static final Stroke RING_STROKE = new BasicStroke(2f);
    private static final Stroke WAVE_STROKE = new BasicStroke(4f);
    private static final int BLADE_COUNT = 8;
    private static final float ORBIT_RADIUS = 112f;

    private final int bladeDamage;
    private final int novaDamage;
    private final float novaCooldown;
    private final float novaRadius;
    private final int shatterDamage;
    private final float shatterRadius;

    private double angle;
    private float waveAnimTimer;
    private final Map<Enemy, Float> bladeHits = new HashMap<>();
    private final List<Enemy> queryBuf = new ArrayList<>(32);

    public GlacialMaelstrom(GameConfig cfg) {
        super(cfg, "glacial_maelstrom", "Glacial Maelstrom",
                "Fuses Tempest Ring & Absolute Zero into 8 frost blades + Ice Shatter pulse.");
        this.evolved = true;
        this.level = maxLevel;
        this.bladeDamage = cfg.i("fusion.glacial.blade_damage");
        this.novaDamage = cfg.i("fusion.glacial.nova_damage");
        this.novaCooldown = cfg.f("fusion.glacial.nova_cooldown");
        this.novaRadius = cfg.f("fusion.glacial.nova_radius");
        this.shatterDamage = cfg.i("fusion.glacial.shatter_damage");
        this.shatterRadius = cfg.f("fusion.glacial.shatter_radius");
    }

    @Override
    public boolean isLegendary() {
        return true;
    }

    @Override
    public void update(float dt, Player owner, World world) {
        angle += 4.6 * dt;
        if (waveAnimTimer > 0f) {
            waveAnimTimer = Math.max(0f, waveAnimTimer - dt);
        }

        // 1. Decay blade contact cooldowns & slice nearby foes
        Iterator<Map.Entry<Enemy, Float>> it = bladeHits.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enemy, Float> entry = it.next();
            float next = entry.getValue() - dt;
            if (next <= 0f || !entry.getKey().isAlive()) {
                it.remove();
            } else {
                entry.setValue(next);
            }
        }

        int bDmg = Math.max(1, Math.round(bladeDamage * owner.damageMultiplier()));
        world.queryEnemies(owner.x(), owner.y(), ORBIT_RADIUS + 34f, queryBuf);
        for (int i = 0; i < BLADE_COUNT; i++) {
            double a = angle + (i * Math.PI * 2.0) / BLADE_COUNT;
            float bx = owner.x() + (float) Math.cos(a) * ORBIT_RADIUS;
            float by = owner.y() + (float) Math.sin(a) * ORBIT_RADIUS;
            for (int j = 0; j < queryBuf.size(); j++) {
                Enemy e = queryBuf.get(j);
                if (!e.isAlive() || bladeHits.containsKey(e)) {
                    continue;
                }
                if (CollisionMath.circlesOverlap(bx, by, 18f, e.x(), e.y(), e.radius())) {
                    float dx = e.x() - owner.x();
                    float dy = e.y() - owner.y();
                    float len = (float) Math.hypot(dx, dy);
                    float kx = len > 0.001f ? (dx / len) * 160f : 0f;
                    float ky = len > 0.001f ? (dy / len) * 160f : 0f;
                    world.hurtEnemy(e, bDmg, kx, ky, true, id, Element.ICE);
                    if (e.isAlive()) {
                        e.applyStatus(new SlowEffect(2.5f * world.theme().freezeSlowMultiplier(), 0.45f));
                    }
                    bladeHits.put(e, 0.25f);
                }
            }
        }

        // 2. Periodic Absolute Zero freeze pulse
        cooldownTimer -= dt;
        if (cooldownTimer <= 0f) {
            world.queryEnemies(owner.x(), owner.y(), novaRadius, queryBuf);
            if (!queryBuf.isEmpty()) {
                int nDmg = Math.max(1, Math.round(novaDamage * owner.damageMultiplier()));
                for (int i = 0; i < queryBuf.size(); i++) {
                    Enemy e = queryBuf.get(i);
                    if (!e.isAlive()) {
                        continue;
                    }
                    world.hurtEnemy(e, nDmg, 0f, 0f, true, id, Element.ICE);
                    if (e.isAlive()) {
                        e.applyStatus(new FreezeEffect(2.4f * world.theme().freezeSlowMultiplier()));
                    }
                }
                waveAnimTimer = 0.35f;
                world.particles().ring(owner.x(), owner.y(), PixelUi.FROST, 24, 250f, 4.5f, 0.35f);
                world.playSound(SoundEffect.SHOOT);
                cooldownTimer = novaCooldown;
            } else {
                cooldownTimer = 0.2f;
            }
        }
    }

    public int shatterDamage(Player owner) {
        return Math.max(1, Math.round(shatterDamage * owner.damageMultiplier()));
    }

    public float shatterRadius() {
        return shatterRadius;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        int ox = Math.round(owner.x());
        int oy = Math.round(owner.y());
        int r = Math.round(ORBIT_RADIUS);

        g.setColor(new Color(87, 191, 214, 55));
        g.setStroke(RING_STROKE);
        g.drawOval(ox - r, oy - r, r * 2, r * 2);

        var bladeSprite = FxSpriteBank.frame(FxSpriteBank.Sheet.TEMPEST_RING, (float) angle * 0.25f);
        for (int i = 0; i < BLADE_COUNT; i++) {
            double a = angle + (i * Math.PI * 2.0) / BLADE_COUNT;
            float bx = owner.x() + (float) Math.cos(a) * ORBIT_RADIUS;
            float by = owner.y() + (float) Math.sin(a) * ORBIT_RADIUS;
            if (bladeSprite != null) {
                FxSpriteBank.drawRotated(g, bladeSprite, bx, by, a + Math.PI / 2.0);
            } else {
                g.setColor(PixelUi.FROST);
                g.fillRect(Math.round(bx) - 6, Math.round(by) - 6, 12, 12);
            }
        }

        if (waveAnimTimer > 0f) {
            float progress = Math.max(0f, Math.min(1f, 1f - (waveAnimTimer / 0.35f)));
            int wr = Math.max(18, Math.round(novaRadius * progress));
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, 1f - progress))));
            var novaSprite = FxSpriteBank.frameByIndex(FxSpriteBank.Sheet.FROST_NOVA, Math.min(3, (int) (progress * 4f)));
            if (novaSprite != null) {
                int s = Math.max(48, Math.round(wr * 1.4f));
                g.drawImage(novaSprite, ox - s / 2, oy - s / 2, s, s, null);
            }
            g.setColor(Color.WHITE);
            g.setStroke(WAVE_STROKE);
            g.drawOval(ox - wr, oy - wr, wr * 2, wr * 2);
            g.setComposite(old);
        }
    }

    @Override
    public String nextLevelSummary() {
        return I18n.t("weapon.glacial_maelstrom.fuse_desc");
    }

    @Override
    public String requiredPassiveId() {
        return "";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.glacial_maelstrom.name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.glacial_maelstrom.fuse_desc");
    }
}
