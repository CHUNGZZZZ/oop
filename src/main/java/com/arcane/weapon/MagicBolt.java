package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.entity.Projectile;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Starter weapon that automatically launches glowing arcane bolts at the
 * closest enemy inside its detection range.
 */
public final class MagicBolt extends Weapon {
    private final int baseDamage;
    private final float baseCooldown;
    private final float cooldownReduction;
    private final float speed;
    private final float range;
    private final float life;
    private final float boltRadius;
    private final float knockback;
    private final float retryDelay;

    public MagicBolt(GameConfig cfg) {
        super(cfg, "magic_bolt", "Magic Bolt",
                "Fires arcane bolts at the nearest foe.");
        this.baseDamage = cfg.i("bolt.damage");
        this.baseCooldown = cfg.f("bolt.cooldown");
        this.cooldownReduction = cfg.f("bolt.cooldown_reduction_per_level");
        this.speed = cfg.f("bolt.speed");
        this.range = cfg.f("bolt.range");
        this.life = cfg.f("bolt.life");
        this.boltRadius = cfg.f("bolt.radius");
        this.knockback = cfg.f("bolt.knockback");
        this.retryDelay = cfg.f("weapon.retry_delay");
    }

    @Override
    public void update(float dt, Player owner, World world) {
        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }
        Enemy target = world.findNearestEnemy(owner.x(), owner.y(), range);
        if (target == null) {
            cooldownTimer = retryDelay;
            return;
        }

        float dx = target.x() - owner.x();
        float dy = target.y() - owner.y();
        double baseAngle = Math.atan2(dy, dx);
        int count = projectileCount();
        int pierce = evolved ? 3 : (level >= maxLevel ? 1 : 0);
        int dmg = scaledDamage(baseDamage, owner);
        boolean burn = evolved || level >= 3;
        Color beamColor = evolved ? Palette.ARCANE_VIOLET : Palette.ARCANE_CYAN;
        float r = evolved ? boltRadius * 1.25f : boltRadius;
        float spd = evolved ? speed * 1.25f : speed;

        float spread = 0.16f;
        for (int i = 0; i < count; i++) {
            double offset = (i - (count - 1) / 2.0) * spread;
            double angle = baseAngle + offset;
            float vx = (float) Math.cos(angle) * spd;
            float vy = (float) Math.sin(angle) * spd;
            world.addPlayerProjectile(new Projectile(
                    owner.x(), owner.y(), vx, vy, r, dmg, life, pierce, knockback, burn, beamColor));
        }
        world.playSound(SoundEffect.SHOOT);

        float cdScale = evolved ? 0.38f : Math.max(0.45f, 1f - (level - 1) * cooldownReduction);
        cooldownTimer = baseCooldown * cdScale;
    }

    private int projectileCount() {
        if (evolved || level >= 5) {
            return 3;
        }
        if (level >= 3) {
            return 2;
        }
        return 1;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        // Projectiles render themselves in the entity pass.
    }

    @Override
    public String nextLevelSummary() {
        return (level + 1 == 3)
                ? I18n.t("weapon.magic_bolt.next.3")
                : I18n.t("weapon.magic_bolt.next.other");
    }

    @Override
    public String requiredPassiveId() {
        return "stat_damage";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.magic_bolt.evolved_name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.magic_bolt.evolved_desc");
    }
}
