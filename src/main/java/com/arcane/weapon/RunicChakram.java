package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.system.I18n;

import java.awt.Graphics2D;

/**
 * Throws piercing Runic Chakrams that curve back to the moving wizard; evolves
 * with Swift Boots into Blood Moon Glaive.
 */
public final class RunicChakram extends Weapon {
    private final int baseDamage;
    private final float baseCooldown;
    private final float cooldownReduction;
    private final float speed;
    private final float maxDist;
    private final float bladeRadius;
    private final float knockback;
    private final float retryDelay;

    public RunicChakram(GameConfig cfg) {
        super(cfg, "runic_chakram", "Runic Chakram",
                "Throws returning blades that slice enemies both ways.");
        this.baseDamage = cfg.i("chakram.damage");
        this.baseCooldown = cfg.f("chakram.cooldown");
        this.cooldownReduction = cfg.f("chakram.cooldown_reduction_per_level");
        this.speed = cfg.f("chakram.speed");
        this.maxDist = cfg.f("chakram.max_dist");
        this.bladeRadius = cfg.f("chakram.radius");
        this.knockback = cfg.f("chakram.knockback");
        this.retryDelay = cfg.f("weapon.retry_delay");
    }

    @Override
    public void update(float dt, Player owner, World world) {
        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }
        Enemy target = world.findNearestEnemy(owner.x(), owner.y(), maxDist + 140f);
        if (target == null) {
            cooldownTimer = retryDelay;
            return;
        }

        double baseAngle = Math.atan2(target.y() - owner.y(), target.x() - owner.x());
        int count = evolved ? 3 : (level >= 5 ? 3 : (level >= 3 ? 2 : 1));
        int dmg = scaledDamage(baseDamage, owner);
        float r = evolved ? bladeRadius * 1.45f : bladeRadius;
        float dist = evolved ? maxDist * 1.2f : maxDist;

        for (int i = 0; i < count; i++) {
            double offset = (i - (count - 1) / 2.0) * 0.42;
            double a = baseAngle + offset;
            world.addChakram(new ChakramProjectile(
                    owner.x(), owner.y(),
                    (float) Math.cos(a), (float) Math.sin(a),
                    r, speed, dist, dmg, knockback, evolved));
        }
        world.playSound(SoundEffect.SHOOT);

        float cdScale = evolved ? 0.55f : Math.max(0.55f, 1f - (level - 1) * cooldownReduction);
        cooldownTimer = baseCooldown * cdScale;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        // Rendered by ChakramProjectile instances in the entity pass.
    }

    @Override
    public String nextLevelSummary() {
        int next = level + 1;
        return (next == 3 || next == maxLevel)
                ? I18n.t("weapon.runic_chakram.next.count")
                : I18n.t("weapon.runic_chakram.next.other");
    }

    @Override
    public String requiredPassiveId() {
        return "stat_speed";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.runic_chakram.evolved_name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.runic_chakram.evolved_desc");
    }
}
