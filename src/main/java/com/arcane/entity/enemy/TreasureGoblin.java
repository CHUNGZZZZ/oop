package com.arcane.entity.enemy;

import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;
import com.arcane.fx.PixelUi;
import com.arcane.fx.WorldSpriteBank;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;

/**
 * Rare Treasure Goblin dynamic event enemy: flees from players for {@code lifetime}
 * seconds and bursts into Gold, XP crystals, and an optional Fusion Core if slain in time.
 */
public final class TreasureGoblin extends Enemy {
    private static final Stroke RING_STROKE = new BasicStroke(2f);

    private final float maxLifetime;
    private float lifeRemaining;
    private float facing = 1f;
    private boolean escaped;

    public TreasureGoblin(float x, float y, int hp, float speed, float lifetime) {
        super(EnemyType.SLIME, x, y, 16f, hp, speed, 0, 18);
        this.maxLifetime = Math.max(2f, lifetime);
        this.lifeRemaining = this.maxLifetime;
    }

    @Override
    public boolean isTreasureGoblin() {
        return true;
    }

    public boolean hasEscaped() {
        return escaped;
    }

    public float timeRemainingRatio() {
        return Math.max(0f, Math.min(1f, lifeRemaining / maxLifetime));
    }

    @Override
    protected void behave(float dt, World world) {
        lifeRemaining -= dt;
        if (lifeRemaining <= 0f) {
            escaped = true;
            world.particles().burst(pos.x, pos.y, PixelUi.GOLD, 16, 45f, 160f, 2f, 4.5f, 0.45f, world.rng());
            kill();
            return;
        }
        Player p = world.nearestLivingPlayer(pos.x, pos.y);
        float dx = pos.x - p.x();
        float dy = pos.y - p.y();

        // Gentle inward wall avoidance steering so goblin stays in playable arena
        float margin = 220f;
        float size = world.arenaSize();
        if (pos.x < margin) dx += 180f;
        if (pos.x > size - margin) dx -= 180f;
        if (pos.y < margin) dy += 180f;
        if (pos.y > size - margin) dy -= 180f;

        float d = (float) Math.hypot(dx, dy);
        if (d > 1f) {
            float spd = effectiveSpeed();
            float vx = (dx / d) * spd;
            pos.x += vx * dt;
            pos.y += (dy / d) * spd * dt;
            if (Math.abs(vx) > 2f) {
                facing = Math.signum(vx);
            }
        }
    }

    @Override
    public Color burstColor() {
        return PixelUi.GOLD;
    }

    @Override
    protected String spriteKey() {
        return "treasure_goblin";
    }

    @Override
    protected int spriteSize() {
        return 36;
    }

    @Override
    protected void paintSprite(Graphics2D g, int size) {
        // Fallback pixel sprite is drawn in render() override below
    }

    @Override
    public void render(Graphics2D g) {
        int cx = Math.round(pos.x);
        int cy = Math.round(pos.y);
        float bob = (float) Math.sin(anim * 12f) * 2f;

        g.setColor(Palette.SHADOW);
        g.fillOval(cx - 14, cy + 10, 28, 8);

        g.setColor(PixelUi.GOLD);
        g.setStroke(RING_STROKE);
        g.drawOval(cx - 22, cy - 22, 44, 44);

        var sprite = WorldSpriteBank.treasureGoblinFrame(anim, facing < 0f);
        if (sprite != null) {
            com.arcane.fx.CharacterSpriteBank.drawSprite(g, sprite, pos.x, pos.y - 4f, 52, facing);
        } else {
            int gy = Math.round(cy + bob);
            g.setColor(PixelUi.BORDER_INK);
            g.fillRect(cx - 12, gy - 12, 24, 24);
            g.setColor(new Color(0x458f44));
            g.fillRect(cx - 10, gy - 10, 18, 18);
            g.fillRect(cx - 14, gy - 8, 4, 4);
            g.fillRect(cx + 8, gy - 8, 4, 4);
            g.setColor(PixelUi.GOLD);
            g.fillRect(cx - 6, gy - 5, 3, 3);
            g.fillRect(cx + 2, gy - 5, 3, 3);
            g.setColor(PixelUi.MYTHIC);
            g.fillRect(cx - 13, gy - 2, 10, 12);
            var coin = WorldSpriteBank.goldCoin();
            if (coin != null) {
                g.drawImage(coin, cx + 2, gy - 14, 14, 14, null);
            }
        }

        // Countdown & HP bar
        PixelUi.drawBar(g, cx - 18, cy - 34, 36, 5, timeRemainingRatio(),
                PixelUi.GOLD, PixelUi.BG_DARK, 0);
        if (hp < maxHp && hp > 0) {
            PixelUi.drawBar(g, cx - 18, cy - 28, 36, 4, (float) hp / maxHp,
                    PixelUi.CRIMSON, PixelUi.BG_DARK, 0);
        }
    }
}
