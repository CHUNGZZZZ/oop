package com.arcane.entity;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Vector2;
import com.arcane.core.World;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.fx.WorldSpriteBank;
import com.arcane.system.Achievement;
import com.arcane.system.I18n;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;

/**
 * Risk/Reward Cursed Challenge Altar: stand inside the purple ritual circle
 * for {@code chargeTime} seconds to summon an Elite ambush and earn Gold + a bonus level.
 */
public final class CursedAltar extends Entity {
    private static final Stroke RING_STROKE = new BasicStroke(2.5f);
    private static final Stroke ARC_STROKE = new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private final float chargeTime;
    private final int goldReward;
    private float progress;
    private float anim;
    private boolean completed;

    public CursedAltar(float x, float y, float radius, float chargeTime, int goldReward) {
        super(x, y, radius);
        this.chargeTime = Math.max(0.5f, chargeTime);
        this.goldReward = goldReward;
    }

    @Override
    public void update(float dt, World world) {
        anim += dt;
        if (completed || !alive) {
            return;
        }
        boolean inside = false;
        var players = world.players();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (!p.isDead() && Vector2.dist(pos.x, pos.y, p.x(), p.y()) <= radius + p.radius() * 0.5f) {
                inside = true;
                break;
            }
        }
        if (inside) {
            progress += dt;
            if (progress >= chargeTime) {
                completeRitual(world);
            }
        } else if (progress > 0f) {
            progress = Math.max(0f, progress - dt * 0.35f);
        }
    }

    /** Completes the ritual: spawns an Elite + ambush pack and awards Gold + bonus level. */
    public void completeRitual(World world) {
        if (completed) {
            return;
        }
        completed = true;
        kill();

        float hpScale = world.spawner().hpMultiplier(world.elapsedTime());
        float spdScale = world.difficulty().speedMultiplier();
        float dmgScale = world.difficulty().damageMultiplier();

        // Summon 1 Elite Champion + 8 fast minions
        Enemy elite = world.enemyFactory().create(EnemyType.SHADOW_CHARGER, pos.x + 260f, pos.y, hpScale, spdScale, dmgScale);
        elite.makeElite(4.5f, 1.3f);
        world.spawnEnemy(elite);

        for (int i = 0; i < 8; i++) {
            double a = (i / 8.0) * Math.PI * 2.0;
            Enemy bat = world.enemyFactory().create(EnemyType.BAT,
                    pos.x + (float) Math.cos(a) * 240f,
                    pos.y + (float) Math.sin(a) * 240f, hpScale, spdScale, dmgScale);
            world.spawnEnemy(bat);
        }

        world.addRunGold(goldReward);
        world.collectXp(world.experience().xpToNextLevel());
        world.unlockAchievement(Achievement.ALTAR_BRAVE);
        world.playSound(SoundEffect.EVOLVE);
        world.particles().ring(pos.x, pos.y, Palette.ARCANE_VIOLET, 28, 220f, 5f, 0.5f);
        world.showBanner(I18n.tf("banner.altar_clear", goldReward), Palette.ARCANE_VIOLET, 3.0f);
    }

    public float chargeRatio() {
        return Math.max(0f, Math.min(1f, progress / chargeTime));
    }

    public boolean isCompleted() {
        return completed;
    }

    @Override
    public void render(Graphics2D g) {
        int cx = Math.round(pos.x);
        int cy = Math.round(pos.y);
        int r = Math.round(radius);

        GlowCache.draw(g, pos.x, pos.y, Palette.ARCANE_VIOLET, r + 24, 0.45f);

        g.setColor(new Color(140, 75, 255, 34));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(Palette.ARCANE_VIOLET);
        g.setStroke(RING_STROKE);
        g.drawOval(cx - r, cy - r, r * 2, r * 2);

        var shrine = WorldSpriteBank.cursedAltarFrame(anim);
        if (shrine != null) {
            g.drawImage(shrine, cx - shrine.getWidth() / 2, cy - shrine.getHeight() / 2, null);
        } else {
            g.setColor(new Color(32, 22, 54));
            g.fillOval(cx - 14, cy - 14, 28, 28);
            g.setColor(Palette.GOLD);
            g.drawOval(cx - 14, cy - 14, 28, 28);
            g.fillOval(cx - 5, cy - 5, 10, 10);
        }

        float ratio = chargeRatio();
        if (ratio > 0f) {
            g.setColor(Palette.GOLD);
            g.setStroke(ARC_STROKE);
            g.draw(new Arc2D.Float(pos.x - r, pos.y - r, r * 2f, r * 2f, 90f, -360f * ratio, Arc2D.OPEN));
        }
    }
}
