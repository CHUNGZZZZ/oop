package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.GroundZone;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.PixelUi;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Legendary Fusion weapon (Blood Moon Glaive + Cataclysm + Fusion Core):
 * hurls 4 massive returning eclipse glaives while calling down 2 scorching
 * meteor craters with persistent lava pools on every volley.
 */
public final class SolarEclipse extends Weapon {
    private static final class MeteorFx {
        final float x;
        final float y;
        float timer = 0.36f;

        MeteorFx(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    private final int glaiveDamage;
    private final int meteorDamage;
    private final float baseCooldown;
    private final int lavaDps;
    private final float lavaDuration;
    private final List<Enemy> queryBuf = new ArrayList<>(24);
    private final List<MeteorFx> meteors = new ArrayList<>(6);

    public SolarEclipse(GameConfig cfg) {
        super(cfg, "solar_eclipse", "Solar Eclipse",
                "Fuses Blood Moon Glaive & Cataclysm into 4 returning glaives + twin meteors.");
        this.evolved = true;
        this.level = maxLevel;
        this.glaiveDamage = cfg.i("fusion.eclipse.glaive_damage");
        this.meteorDamage = cfg.i("fusion.eclipse.meteor_damage");
        this.baseCooldown = cfg.f("fusion.eclipse.cooldown");
        this.lavaDps = cfg.i("fusion.eclipse.lava_dps");
        this.lavaDuration = cfg.f("fusion.eclipse.lava_duration");
    }

    @Override
    public boolean isLegendary() {
        return true;
    }

    @Override
    public void update(float dt, Player owner, World world) {
        for (int i = meteors.size() - 1; i >= 0; i--) {
            meteors.get(i).timer -= dt;
            if (meteors.get(i).timer <= 0f) {
                meteors.remove(i);
            }
        }
        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }
        Enemy target = world.findNearestEnemy(owner.x(), owner.y(), 500f);
        if (target == null) {
            cooldownTimer = 0.15f;
            return;
        }

        int gDmg = Math.max(1, Math.round(glaiveDamage * owner.damageMultiplier()));
        int mDmg = Math.max(1, Math.round(meteorDamage * owner.damageMultiplier()));
        double baseAngle = Math.atan2(target.y() - owner.y(), target.x() - owner.x());

        // 1. Throw 4 evolved Eclipse Glaives
        for (int i = 0; i < 4; i++) {
            double a = baseAngle + (i - 1.5) * 0.45;
            world.addChakram(new ChakramProjectile(
                    owner.x(), owner.y(), (float) Math.cos(a), (float) Math.sin(a),
                    21f, 520f, 390f, gDmg, 110f, true, id));
        }

        // 2. Call down 2 Cataclysmic Meteors leaving Lava Pools
        for (int s = 0; s < 2; s++) {
            float sx = target.x() + (s == 0 ? 0f : world.rng().range(-115f, 115f));
            float sy = target.y() + (s == 0 ? 0f : world.rng().range(-115f, 115f));
            world.particles().ring(sx, sy, PixelUi.MYTHIC, 18, 200f, 5f, 0.38f);
            world.queryEnemies(sx, sy, 98f, queryBuf);
            for (int j = 0; j < queryBuf.size(); j++) {
                Enemy e = queryBuf.get(j);
                if (e.isAlive()) {
                    world.hurtEnemy(e, mDmg, 0f, 0f, true, id, Element.FIRE);
                }
            }
            world.addGroundZone(new GroundZone(
                    GroundZone.Kind.LAVA_POOL, sx, sy, 82f,
                    Math.max(4, lavaDps / 2), lavaDuration, id));
            meteors.add(new MeteorFx(sx, sy));
        }

        world.playSound(SoundEffect.EXPLOSION);
        cooldownTimer = baseCooldown;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        if (meteors.isEmpty()) {
            return;
        }
        Composite old = g.getComposite();
        for (int i = 0; i < meteors.size(); i++) {
            MeteorFx m = meteors.get(i);
            float progress = Math.max(0f, Math.min(1f, 1f - Math.max(0f, m.timer / 0.36f)));
            var img = FxSpriteBank.frameByIndex(FxSpriteBank.Sheet.METEOR, Math.min(3, (int) (progress * 4f)));
            if (img != null) {
                float dropY = m.y - (1f - progress) * 80f;
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.2f, Math.min(1f, 1f - progress * 0.55f))));
                g.drawImage(img, Math.round(m.x) - 32, Math.round(dropY) - 32, null);
            }
        }
        g.setComposite(old);
    }

    @Override
    public String nextLevelSummary() {
        return I18n.t("weapon.solar_eclipse.fuse_desc");
    }

    @Override
    public String requiredPassiveId() {
        return "";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.solar_eclipse.name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.solar_eclipse.fuse_desc");
    }
}
