package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.StunEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Calls down instant arcane lightning on the nearest monster and arcs across
 * multiple nearby foes, leaving jagged glowing bolts briefly on screen.
 */
public final class ChainLightning extends Weapon {
    private static final class Arc {
        final List<Vector2> points;
        final boolean storm;
        float life = 0.22f;
        final float maxLife = 0.22f;

        Arc(List<Vector2> points, boolean storm) {
            this.points = points;
            this.storm = storm;
        }
    }

    private final int baseDamage;
    private final int baseBounces;
    private final float baseCooldown;
    private final float cooldownReduction;
    private final float range;
    private final float jumpRange;
    private final float retryDelay;
    private final float stunDuration;

    private final List<Arc> activeArcs = new ArrayList<>();
    private final List<Enemy> queryBuffer = new ArrayList<>();

    public ChainLightning(GameConfig cfg) {
        super(cfg, "chain_lightning", "Chain Lightning",
                "Strikes a foe, stuns briefly, and chains to nearby monsters.");
        this.baseDamage = cfg.i("chain.damage");
        this.baseBounces = cfg.i("chain.bounces");
        this.baseCooldown = cfg.f("chain.cooldown");
        this.cooldownReduction = cfg.f("chain.cooldown_reduction_per_level");
        this.range = cfg.f("chain.range");
        this.jumpRange = cfg.f("chain.jump");
        this.retryDelay = cfg.f("weapon.retry_delay");
        this.stunDuration = cfg.f("status.stun.duration");
    }

    @Override
    public void update(float dt, Player owner, World world) {
        Iterator<Arc> it = activeArcs.iterator();
        while (it.hasNext()) {
            Arc arc = it.next();
            arc.life -= dt;
            if (arc.life <= 0f) {
                it.remove();
            }
        }

        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }

        Enemy first = world.findNearestEnemy(owner.x(), owner.y(), range);
        if (first == null) {
            cooldownTimer = retryDelay;
            return;
        }

        int totalHits = 1 + (evolved ? 9 : (baseBounces + (level - 1)));
        int dmg = scaledDamage(baseDamage, owner);
        List<Vector2> chainPoints = new ArrayList<>(totalHits + 1);
        chainPoints.add(new Vector2(owner.x(), owner.y() - 16f));

        Set<Enemy> visited = new HashSet<>();
        Enemy current = first;
        for (int i = 0; i < totalHits && current != null; i++) {
            visited.add(current);
            chainPoints.add(new Vector2(current.x(), current.y()));
            world.hurtEnemy(current, dmg, 0f, 0f, i == 0 || evolved, id, Element.LIGHTNING);
            current.applyStatus(new StunEffect(evolved ? stunDuration * 1.4f : stunDuration));
            world.particles().burst(current.x(), current.y(),
                    evolved ? Palette.GOLD : Palette.ARCANE_CYAN, 6, 40f, 140f, 2f, 4f, 0.25f, world.rng());
            current = findNextTarget(current.x(), current.y(), visited, world);
        }

        activeArcs.add(new Arc(chainPoints, evolved));
        world.playSound(SoundEffect.SHOOT);
        float cdScale = evolved ? 0.42f : Math.max(0.5f, 1f - (level - 1) * cooldownReduction);
        cooldownTimer = baseCooldown * cdScale;
    }

    private Enemy findNextTarget(float x, float y, Set<Enemy> visited, World world) {
        world.queryEnemies(x, y, jumpRange, queryBuffer);
        Enemy best = null;
        float bestDist2 = jumpRange * jumpRange;
        for (int i = 0; i < queryBuffer.size(); i++) {
            Enemy e = queryBuffer.get(i);
            if (!e.isAlive() || visited.contains(e)) {
                continue;
            }
            float d2 = Vector2.dist2(x, y, e.x(), e.y());
            if (d2 <= bestDist2) {
                bestDist2 = d2;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        if (activeArcs.isEmpty()) {
            return;
        }
        Composite oldComp = g.getComposite();
        for (int i = 0; i < activeArcs.size(); i++) {
            Arc arc = activeArcs.get(i);
            float alpha = Math.max(0f, arc.life / arc.maxLife);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            for (int p = 0; p + 1 < arc.points.size(); p++) {
                drawJaggedSegment(g, arc.points.get(p), arc.points.get(p + 1), p, arc.storm);
                var boltSprite = FxSpriteBank.frameByIndex(FxSpriteBank.Sheet.LIGHTNING, p);
                if (boltSprite != null) {
                    Vector2 target = arc.points.get(p + 1);
                    g.drawImage(boltSprite, Math.round(target.x) - 16, Math.round(target.y) - 48, null);
                }
            }
        }
        g.setComposite(oldComp);
    }

    private static void drawJaggedSegment(Graphics2D g, Vector2 a, Vector2 b, int seedOffset, boolean storm) {
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        float len = (float) Math.hypot(dx, dy);
        if (len < 1f) {
            return;
        }
        float nx = -dy / len;
        float ny = dx / len;
        int steps = 4;
        float prevX = a.x;
        float prevY = a.y;
        Color halo = storm ? new Color(255, 207, 74, 140) : new Color(100, 220, 255, 110);
        for (int s = 1; s <= steps; s++) {
            float t = s / (float) steps;
            float jitter = s == steps ? 0f : (((s + seedOffset) % 2 == 0) ? 11f : -11f);
            float nextX = a.x + dx * t + nx * jitter;
            float nextY = a.y + dy * t + ny * jitter;

            g.setColor(halo);
            g.setStroke(new BasicStroke(storm ? 7.5f : 6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Float(prevX, prevY, nextX, nextY));

            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Float(prevX, prevY, nextX, nextY));

            prevX = nextX;
            prevY = nextY;
        }
    }

    @Override
    public String nextLevelSummary() {
        return I18n.t("weapon.chain_lightning.next");
    }

    @Override
    public String requiredPassiveId() {
        return "stat_magnet";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.chain_lightning.evolved_name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.chain_lightning.evolved_desc");
    }
}
