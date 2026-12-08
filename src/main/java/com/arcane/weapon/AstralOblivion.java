package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.entity.Projectile;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.StunEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Legendary Fusion weapon (Void Ray + Thunderstorm + Fusion Core):
 * fires 4 piercing astral rays inflicting Burn while chaining golden lightning
 * across 6 enemies with stun on every volley.
 */
public final class AstralOblivion extends Weapon {
    private static final Stroke ARC_HALO = new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke ARC_CORE = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private static final class Arc {
        final List<Vector2> pts;
        float life = 0.24f;

        Arc(List<Vector2> pts) {
            this.pts = pts;
        }
    }

    private final int baseDamage;
    private final float baseCooldown;
    private final float boltSpeed;
    private final int lightningJumps;
    private final List<Arc> arcs = new ArrayList<>();
    private final List<Enemy> queryBuf = new ArrayList<>(32);

    public AstralOblivion(GameConfig cfg) {
        super(cfg, "astral_oblivion", "Astral Oblivion",
                "Fuses Void Ray & Thunderstorm into piercing beams and chain lightning.");
        this.evolved = true;
        this.level = maxLevel;
        this.baseDamage = cfg.i("fusion.astral.damage");
        this.baseCooldown = cfg.f("fusion.astral.cooldown");
        this.boltSpeed = cfg.f("fusion.astral.bolt_speed");
        this.lightningJumps = cfg.i("fusion.astral.lightning_jumps");
    }

    @Override
    public boolean isLegendary() {
        return true;
    }

    @Override
    public void update(float dt, Player owner, World world) {
        for (int i = arcs.size() - 1; i >= 0; i--) {
            arcs.get(i).life -= dt;
            if (arcs.get(i).life <= 0f) {
                arcs.remove(i);
            }
        }
        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }
        Enemy target = world.findNearestEnemy(owner.x(), owner.y(), 540f);
        if (target == null) {
            cooldownTimer = 0.15f;
            return;
        }

        int dmg = Math.max(1, Math.round(baseDamage * owner.damageMultiplier()));
        double baseAngle = Math.atan2(target.y() - owner.y(), target.x() - owner.x());

        // 1. Fire 4 piercing astral beams
        for (int i = 0; i < 4; i++) {
            double angle = baseAngle + (i - 1.5) * 0.16;
            world.addPlayerProjectile(new Projectile(
                    owner.x(), owner.y(),
                    (float) Math.cos(angle) * boltSpeed, (float) Math.sin(angle) * boltSpeed,
                    7.5f, dmg, 1.8f, 4, 150f, true, PixelUi.AMETHYST, id));
        }

        // 2. Chain golden lightning across 6 enemies
        List<Vector2> pts = new ArrayList<>(lightningJumps + 1);
        pts.add(new Vector2(owner.x(), owner.y()));
        Set<Enemy> visited = new HashSet<>();
        Enemy cur = target;
        int boltDmg = Math.max(1, Math.round(dmg * 1.15f));
        for (int i = 0; i < lightningJumps && cur != null; i++) {
            visited.add(cur);
            pts.add(new Vector2(cur.x(), cur.y()));
            world.hurtEnemy(cur, boltDmg, 0f, 0f, true, id, Element.LIGHTNING);
            if (cur.isAlive()) {
                cur.applyStatus(new StunEffect(0.55f));
            }
            cur = findNext(cur.x(), cur.y(), visited, world);
        }
        arcs.add(new Arc(pts));
        world.playSound(SoundEffect.SHOOT);
        cooldownTimer = baseCooldown;
    }

    private Enemy findNext(float x, float y, Set<Enemy> visited, World world) {
        world.queryEnemies(x, y, 250f, queryBuf);
        Enemy best = null;
        float bestD2 = 250f * 250f;
        for (int i = 0; i < queryBuf.size(); i++) {
            Enemy e = queryBuf.get(i);
            if (!e.isAlive() || visited.contains(e)) {
                continue;
            }
            float d2 = Vector2.dist2(x, y, e.x(), e.y());
            if (d2 <= bestD2) {
                bestD2 = d2;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        if (arcs.isEmpty()) {
            return;
        }
        Composite old = g.getComposite();
        for (int i = 0; i < arcs.size(); i++) {
            Arc a = arcs.get(i);
            float alpha = Math.max(0f, Math.min(1f, a.life / 0.24f));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            for (int p = 0; p + 1 < a.pts.size(); p++) {
                Vector2 u = a.pts.get(p);
                Vector2 v = a.pts.get(p + 1);
                g.setColor(PixelUi.GOLD);
                g.setStroke(ARC_HALO);
                g.draw(new Line2D.Float(u.x, u.y, v.x, v.y));
                g.setColor(Color.WHITE);
                g.setStroke(ARC_CORE);
                g.draw(new Line2D.Float(u.x, u.y, v.x, v.y));
                var sprite = FxSpriteBank.frameByIndex(FxSpriteBank.Sheet.LIGHTNING, p);
                if (sprite != null) {
                    g.drawImage(sprite, Math.round(v.x) - 16, Math.round(v.y) - 48, null);
                }
            }
        }
        g.setComposite(old);
    }

    @Override
    public String nextLevelSummary() {
        return I18n.t("weapon.astral_oblivion.fuse_desc");
    }

    @Override
    public String requiredPassiveId() {
        return "";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.astral_oblivion.name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.astral_oblivion.fuse_desc");
    }
}
