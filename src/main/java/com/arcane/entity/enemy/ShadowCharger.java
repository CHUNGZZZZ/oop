package com.arcane.entity.enemy;

import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Predatory hound that locks onto the player with a crimson laser sight before
 * lunging at high dash speed, punishing straight-line kiting.
 */
public final class ShadowCharger extends Enemy {
    private static final Stroke LASER_OUTER = new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke LASER_CORE = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private enum State { CHASE, WINDUP, LUNGE }

    private final float dashSpeed;
    private final float triggerRange;
    private final float windupTime;
    private final float dashDuration;
    private final float cooldown;

    private State state = State.CHASE;
    private float stateTimer;
    private float cooldownTimer;
    private float dirX = 1f;
    private float dirY;

    public ShadowCharger(float x, float y, float radius, int hp, float speed, float dashSpeed,
                         float triggerRange, float windupTime, float dashDuration, float cooldown,
                         int damage, int xp) {
        super(EnemyType.SHADOW_CHARGER, x, y, radius, hp, speed, damage, xp);
        this.dashSpeed = dashSpeed;
        this.triggerRange = triggerRange;
        this.windupTime = windupTime;
        this.dashDuration = dashDuration;
        this.cooldown = cooldown;
        this.cooldownTimer = 0.6f;
    }

    @Override
    protected void behave(float dt, World world) {
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        if (cooldownTimer > 0f) {
            cooldownTimer -= dt;
        }

        switch (state) {
            case CHASE -> {
                float dx = p.x() - pos.x;
                float dy = p.y() - pos.y;
                float d = (float) Math.hypot(dx, dy);
                if (d > 1f) {
                    dirX = dx / d;
                    dirY = dy / d;
                    float spd = effectiveSpeed();
                    pos.x += dirX * spd * dt;
                    pos.y += dirY * spd * dt;
                }
                if (d <= triggerRange && cooldownTimer <= 0f) {
                    state = State.WINDUP;
                    stateTimer = windupTime;
                }
            }
            case WINDUP -> {
                stateTimer -= dt;
                if (stateTimer <= 0f) {
                    state = State.LUNGE;
                    stateTimer = dashDuration;
                }
            }
            case LUNGE -> {
                float slowScale = speed > 0f ? Math.max(0.4f, effectiveSpeed() / speed) : 1f;
                pos.x += dirX * dashSpeed * slowScale * dt;
                pos.y += dirY * dashSpeed * slowScale * dt;
                stateTimer -= dt;
                if (stateTimer <= 0f) {
                    state = State.CHASE;
                    cooldownTimer = cooldown;
                }
            }
        }
    }

    public boolean isLunging() {
        return state == State.LUNGE;
    }

    public boolean isWindingUp() {
        return state == State.WINDUP;
    }

    @Override
    protected void renderExtra(Graphics2D g) {
        if (state == State.WINDUP) {
            int x1 = Math.round(pos.x);
            int y1 = Math.round(pos.y);
            int x2 = Math.round(pos.x + dirX * (dashSpeed * dashDuration));
            int y2 = Math.round(pos.y + dirY * (dashSpeed * dashDuration));
            g.setColor(new Color(255, 50, 75, 95));
            g.setStroke(LASER_OUTER);
            g.drawLine(x1, y1, x2, y2);
            g.setColor(new Color(255, 210, 220, 225));
            g.setStroke(LASER_CORE);
            g.drawLine(x1, y1, x2, y2);
        }
    }

    @Override
    public Color burstColor() {
        return Palette.HP_RED;
    }

    @Override
    protected String spriteKey() {
        return "shadow_charger";
    }

    @Override
    protected int spriteSize() {
        return 40;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        float c = size / 2f;
        Path2D body = new Path2D.Float();
        body.moveTo(c - 14, c + 10);
        body.lineTo(c - 12, c - 8);
        body.lineTo(c - 7, c - 15);
        body.lineTo(c - 2, c - 8);
        body.lineTo(c + 2, c - 8);
        body.lineTo(c + 7, c - 15);
        body.lineTo(c + 12, c - 8);
        body.lineTo(c + 14, c + 10);
        body.lineTo(c, c + 6);
        body.closePath();

        g.setPaint(new GradientPaint(c, c - 14, new Color(0x521536), c, c + 10, new Color(0x1f081a)));
        g.fill(body);
        g.setColor(Palette.HP_RED);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(body);

        // Glowing crimson fangs & eyes
        g.setColor(new Color(0xff4264));
        g.fill(new Ellipse2D.Float(c - 7, c - 5, 4.5f, 3.5f));
        g.fill(new Ellipse2D.Float(c + 2.5f, c - 5, 4.5f, 3.5f));
    }
}
