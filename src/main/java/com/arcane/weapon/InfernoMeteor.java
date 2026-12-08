package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.GroundZone;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Calls down explosive meteors onto enemies, leaving persistent burning lava
 * {@link GroundZone}s; evolves with Empower into Cataclysm.
 */
public final class InfernoMeteor extends Weapon {
    private final int baseDamage;
    private final float baseCooldown;
    private final float cooldownReduction;
    private final float blastRadius;
    private final int zoneDps;
    private final float zoneDuration;
    private final float range;
    private final float retryDelay;
    private static final class MeteorStrike {
        final float x;
        final float y;
        float timer = 0.36f;

        MeteorStrike(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    private final List<Enemy> blastTargets = new ArrayList<>(16);
    private final List<MeteorStrike> strikesFx = new ArrayList<>(8);

    public InfernoMeteor(GameConfig cfg) {
        super(cfg, "inferno_meteor", "Inferno Meteor",
                "Drops fiery meteors leaving burning lava pools.");
        this.baseDamage = cfg.i("meteor.damage");
        this.baseCooldown = cfg.f("meteor.cooldown");
        this.cooldownReduction = cfg.f("meteor.cooldown_reduction_per_level");
        this.blastRadius = cfg.f("meteor.radius");
        this.zoneDps = cfg.i("meteor.zone_dps");
        this.zoneDuration = cfg.f("meteor.zone_duration");
        this.range = cfg.f("meteor.range");
        this.retryDelay = cfg.f("weapon.retry_delay");
    }

    @Override
    public void update(float dt, Player owner, World world) {
        for (int i = strikesFx.size() - 1; i >= 0; i--) {
            MeteorStrike ms = strikesFx.get(i);
            ms.timer -= dt;
            if (ms.timer <= 0f) {
                strikesFx.remove(i);
            }
        }
        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }
        Enemy target = world.findNearestEnemy(owner.x(), owner.y(), range);
        if (target == null) {
            cooldownTimer = retryDelay;
            return;
        }

        int strikes = evolved ? 3 : (level >= 4 ? 2 : 1);
        float radius = blastRadius * (evolved ? 1.35f : (1f + (level - 1) * 0.08f));
        int dmg = scaledDamage(baseDamage, owner);
        int poolDmg = Math.max(2, Math.round(zoneDps * (1f + (level - 1) * 0.2f) * (evolved ? 1.4f : 1f)));

        for (int i = 0; i < strikes; i++) {
            float sx = target.x() + (i == 0 ? 0f : world.rng().range(-110f, 110f));
            float sy = target.y() + (i == 0 ? 0f : world.rng().range(-110f, 110f));

            world.particles().ring(sx, sy, Palette.EMBER, 16, 180f, 5f, 0.38f);
            world.queryEnemies(sx, sy, radius, blastTargets);
            for (int j = 0; j < blastTargets.size(); j++) {
                Enemy e = blastTargets.get(j);
                if (e.isAlive()) {
                    world.hurtEnemy(e, dmg, 0f, 0f, true, id, Element.FIRE);
                }
            }
            world.addGroundZone(new GroundZone(
                    GroundZone.Kind.LAVA_POOL, sx, sy, radius * 0.85f,
                    Math.max(1, poolDmg / 2), zoneDuration));
            strikesFx.add(new MeteorStrike(sx, sy));
        }

        world.playSound(SoundEffect.EXPLOSION);
        float cdScale = evolved ? 0.55f : Math.max(0.55f, 1f - (level - 1) * cooldownReduction);
        cooldownTimer = baseCooldown * cdScale;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        if (strikesFx.isEmpty()) {
            return;
        }
        Composite old = g.getComposite();
        for (int i = 0; i < strikesFx.size(); i++) {
            MeteorStrike ms = strikesFx.get(i);
            float progress = Math.max(0f, Math.min(1f, 1f - Math.max(0f, ms.timer / 0.36f)));
            var img = FxSpriteBank.frameByIndex(FxSpriteBank.Sheet.METEOR, Math.min(3, (int) (progress * 4f)));
            if (img != null) {
                float dropY = ms.y - (1f - progress) * 75f;
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.2f, Math.min(1f, 1f - progress * 0.6f))));
                g.drawImage(img, Math.round(ms.x) - 32, Math.round(dropY) - 32, null);
            }
        }
        g.setComposite(old);
    }

    @Override
    public String nextLevelSummary() {
        return level + 1 == 4
                ? I18n.t("weapon.inferno_meteor.next.4")
                : I18n.t("weapon.inferno_meteor.next.other");
    }

    @Override
    public String requiredPassiveId() {
        return "stat_damage";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.inferno_meteor.evolved_name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.inferno_meteor.evolved_desc");
    }
}
