package com.arcane.entity.enemy;

import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.GroundZone;
import com.arcane.entity.Player;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.system.EventBus;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * 3-Phase Boss Golem:
 * - Phase 1 (>65% HP): pursues & executes targeted Seismic Leap slams.
 * - Phase 2 (30%-65% HP): adds 8-way Magma Nova fireballs on impact + Wisp summons.
 * - Phase 3 (<=30% HP, Enraged): faster movement, shorter cooldowns, 12-way double nova.
 */
public final class BossGolem extends Enemy {
    private static final Stroke TELEGRAPH_STROKE = new BasicStroke(2.5f);

    private enum Action { CHASE, WINDUP, LEAP }

    private final int slamDamage;
    private final float slamRadius;
    private final float slamCooldown;
    private final float slamWindup;
    private final float leapSpeed;
    private final int gemCount;

    private Action action = Action.CHASE;
    private float cooldownTimer;
    private float windupTimer;
    private float leapTargetX;
    private float leapTargetY;
    private float novaAngleOffset;

    public BossGolem(float x, float y, float radius, int hp, float speed, int contactDamage, int xp,
                     int slamDamage, float slamRadius, float slamCooldown, float slamWindup,
                     float leapSpeed, int gemCount) {
        super(EnemyType.BOSS_GOLEM, x, y, radius, hp, speed, contactDamage, xp);
        this.slamDamage = slamDamage;
        this.slamRadius = slamRadius;
        this.slamCooldown = slamCooldown;
        this.slamWindup = slamWindup;
        this.leapSpeed = leapSpeed;
        this.gemCount = gemCount;
        this.cooldownTimer = slamCooldown * 0.6f;
    }

    @Override
    protected float knockbackResist() {
        return 0.1f;
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    @Override
    public Color burstColor() {
        return Palette.GOLD;
    }

    public int gemCount() {
        return gemCount;
    }

    /** Current combat phase (1, 2, or 3) based on remaining HP percentage. */
    public int phase() {
        float ratio = maxHp > 0 ? (float) hp / maxHp : 1f;
        if (ratio <= 0.30f) {
            return 3;
        }
        if (ratio <= 0.65f) {
            return 2;
        }
        return 1;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        int curPhase = phase();
        float cdScale = curPhase == 3 ? 0.65f : (curPhase == 2 ? 0.85f : 1.0f);

        switch (action) {
            case CHASE -> {
                float d = Vector2.dist(pos.x, pos.y, p.x(), p.y());
                if (d > 1f) {
                    float spd = effectiveSpeed() * (curPhase == 3 ? 1.3f : 1.0f);
                    pos.x += (p.x() - pos.x) / d * spd * dt;
                    pos.y += (p.y() - pos.y) / d * spd * dt;
                }
                cooldownTimer -= dt;
                if (cooldownTimer <= 0f) {
                    action = Action.WINDUP;
                    windupTimer = slamWindup * cdScale;
                    // Lock onto player location for Seismic Leap if beyond close range
                    if (d > slamRadius * 0.85f) {
                        leapTargetX = p.x();
                        leapTargetY = p.y();
                    } else {
                        leapTargetX = pos.x;
                        leapTargetY = pos.y;
                    }
                }
            }
            case WINDUP -> {
                windupTimer -= dt;
                if (windupTimer <= 0f) {
                    if (Vector2.dist(pos.x, pos.y, leapTargetX, leapTargetY) > 24f) {
                        action = Action.LEAP;
                    } else {
                        executeSlam(world, curPhase, cdScale);
                    }
                }
            }
            case LEAP -> {
                float dx = leapTargetX - pos.x;
                float dy = leapTargetY - pos.y;
                float d = (float) Math.hypot(dx, dy);
                float step = leapSpeed * (curPhase == 3 ? 1.25f : 1f) * dt;
                if (d <= step + 8f) {
                    pos.x = leapTargetX;
                    pos.y = leapTargetY;
                    executeSlam(world, curPhase, cdScale);
                } else {
                    pos.x += (dx / d) * step;
                    pos.y += (dy / d) * step;
                }
            }
        }
    }

    private void executeSlam(World world, int curPhase, float cdScale) {
        action = Action.CHASE;
        cooldownTimer = slamCooldown * cdScale;
        var players = world.players();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (!p.isDead() && Vector2.dist(pos.x, pos.y, p.x(), p.y()) <= slamRadius + p.radius()) {
                world.damagePlayer(p, slamDamage);
            }
        }
        world.events().publish(new EventBus.BossSlamEvent(pos.x, pos.y, slamRadius));

        if (curPhase >= 2) {
            int count = curPhase == 3 ? 12 : 8;
            novaAngleOffset += 0.3f;
            for (int i = 0; i < count; i++) {
                double a = novaAngleOffset + (i * Math.PI * 2.0) / count;
                float vx = (float) Math.cos(a) * 245f;
                float vy = (float) Math.sin(a) * 245f;
                world.addEnemyProjectile(new EnemyProjectile(pos.x, pos.y, vx, vy, 8f, 14, 3.2f));
            }
            world.addGroundZone(new GroundZone(GroundZone.Kind.RED_HAZARD, pos.x, pos.y, 72f, 22, 1.05f));
            if (world.enemies().size() < 360) {
                float hpScale = world.spawner().hpMultiplier(world.elapsedTime());
                Enemy wisp = world.enemyFactory().create(
                        EnemyType.VOLATILE_WISP, pos.x + 65f, pos.y - 35f, hpScale);
                world.spawnEnemy(wisp);
            }
        }
    }

    @Override
    protected void renderExtra(Graphics2D g) {
        int curPhase = phase();
        GlowCache.draw(g, pos.x, pos.y, curPhase == 3 ? Palette.HP_RED : Palette.EMBER, 78, curPhase == 3 ? 0.7f : 0.45f);
        if (action == Action.WINDUP || action == Action.LEAP) {
            float tx = leapTargetX;
            float ty = leapTargetY;
            int r = Math.round(slamRadius);
            g.setColor(new Color(255, 70, 40, 42));
            g.fillOval(Math.round(tx) - r, Math.round(ty) - r, r * 2, r * 2);
            g.setColor(new Color(255, 110, 50, 195));
            g.setStroke(TELEGRAPH_STROKE);
            g.drawOval(Math.round(tx) - r, Math.round(ty) - r, r * 2, r * 2);

            if (action == Action.WINDUP) {
                float progress = 1f - Math.max(0f, windupTimer / slamWindup);
                int inner = Math.round(slamRadius * progress);
                g.setColor(new Color(255, 190, 70, 160));
                g.drawOval(Math.round(tx) - inner, Math.round(ty) - inner, inner * 2, inner * 2);
            }
        }
    }

    @Override
    protected String spriteKey() {
        return phase() == 3 ? "boss_golem_enraged" : "boss_golem";
    }

    @Override
    protected int spriteSize() {
        return 108;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        boolean enraged = "boss_golem_enraged".equals(spriteKey());

        Path2D body = new Path2D.Float();
        body.moveTo(c - 32, c + 30);
        body.lineTo(c - 42, c - 4);
        body.lineTo(c - 26, c - 36);
        body.lineTo(c - 10, c - 44);
        body.lineTo(c + 10, c - 44);
        body.lineTo(c + 26, c - 36);
        body.lineTo(c + 42, c - 4);
        body.lineTo(c + 32, c + 30);
        body.lineTo(c + 12, c + 38);
        body.lineTo(c - 12, c + 38);
        body.closePath();

        g.setPaint(new GradientPaint(c, c - 44,
                enraged ? new Color(0x6e2638) : new Color(0x4a3d52),
                c, c + 38,
                enraged ? new Color(0x2d0b14) : new Color(0x1f1926)));
        g.fill(body);
        g.setColor(enraged ? Palette.HP_RED : new Color(0x0c0910));
        g.setStroke(new BasicStroke(2.6f));
        g.draw(body);

        g.setColor(enraged ? Palette.HP_RED : Palette.EMBER);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(c - 24, c - 14, c - 6, c - 2));
        g.draw(new Line2D.Float(c + 24, c - 14, c + 6, c - 2));
        g.draw(new Line2D.Float(c, c + 4, c - 10, c + 24));
        g.draw(new Line2D.Float(c, c + 4, c + 12, c + 22));

        g.setColor(enraged ? Palette.EMBER : Palette.GOLD);
        g.fill(new Ellipse2D.Float(c - 9, c - 6, 18, 18));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(c - 4, c - 1, 8, 8));

        g.setColor(enraged ? Palette.HP_RED : new Color(0xffe17d));
        g.fill(new Ellipse2D.Float(c - 14, c - 26, 7, 5));
        g.fill(new Ellipse2D.Float(c + 7, c - 26, 7, 5));
    }
}
