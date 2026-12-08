package com.arcane.weapon;

import com.arcane.audio.SoundEffect;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.fx.FxSpriteBank;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;

/**
 * Emits an expanding frost shockwave around the wizard that freezes and knocks
 * back nearby enemies; evolves with Arcane Vitality into Absolute Zero,
 * shattering frozen enemies on death.
 */
public final class FrostNova extends Weapon {
    private static final Stroke WAVE_STROKE = new BasicStroke(4f);

    private final int baseDamage;
    private final float baseCooldown;
    private final float cooldownReduction;
    private final float baseRadius;
    private final float freezeDuration;
    private final int shatterDamage;
    private final float shatterRadius;
    private final float knockback;
    private final float retryDelay;

    private float waveAnimTimer;
    private float waveMaxRadius;
    private final List<Enemy> queryBuffer = new ArrayList<>(32);

    public FrostNova(GameConfig cfg) {
        super(cfg, "frost_nova", "Frost Nova",
                "Emits a freezing shockwave around you.");
        this.baseDamage = cfg.i("nova.damage");
        this.baseCooldown = cfg.f("nova.cooldown");
        this.cooldownReduction = cfg.f("nova.cooldown_reduction_per_level");
        this.baseRadius = cfg.f("nova.radius");
        this.freezeDuration = cfg.f("nova.freeze_duration");
        this.shatterDamage = cfg.i("nova.shatter_damage");
        this.shatterRadius = cfg.f("nova.shatter_radius");
        this.knockback = cfg.f("nova.knockback");
        this.retryDelay = cfg.f("weapon.retry_delay");
    }

    @Override
    public void update(float dt, Player owner, World world) {
        if (waveAnimTimer > 0f) {
            waveAnimTimer = Math.max(0f, waveAnimTimer - dt);
        }
        cooldownTimer -= dt;
        if (cooldownTimer > 0f) {
            return;
        }

        float radius = baseRadius * (1f + (level - 1) * 0.1f) * (evolved ? 1.3f : 1f);
        world.queryEnemies(owner.x(), owner.y(), radius, queryBuffer);
        if (queryBuffer.isEmpty()) {
            cooldownTimer = retryDelay;
            return;
        }

        int dmg = scaledDamage(baseDamage, owner);
        float fDur = (freezeDuration + (level - 1) * 0.15f + (evolved ? 0.5f : 0f))
                * world.theme().freezeSlowMultiplier();
        for (int i = 0; i < queryBuffer.size(); i++) {
            Enemy e = queryBuffer.get(i);
            if (!e.isAlive()) {
                continue;
            }
            float dx = e.x() - owner.x();
            float dy = e.y() - owner.y();
            float d = (float) Math.hypot(dx, dy);
            float kx = d > 0.001f ? (dx / d) * knockback : 0f;
            float ky = d > 0.001f ? (dy / d) * knockback : 0f;
            world.hurtEnemy(e, dmg, kx, ky, evolved, id, Element.ICE);
            if (e.isAlive()) {
                e.applyStatus(new FreezeEffect(fDur));
            }
        }

        waveMaxRadius = radius;
        waveAnimTimer = 0.35f;
        world.particles().ring(owner.x(), owner.y(), Palette.ARCANE_CYAN, 20, 220f, 4f, 0.35f);
        world.playSound(SoundEffect.SHOOT);

        float cdScale = evolved ? 0.55f : Math.max(0.55f, 1f - (level - 1) * cooldownReduction);
        cooldownTimer = baseCooldown * cdScale;
    }

    public int shatterDamage(Player owner) {
        return Math.max(1, Math.round(shatterDamage * owner.damageMultiplier()));
    }

    public float shatterRadius() {
        return shatterRadius;
    }

    @Override
    public void render(Graphics2D g, Player owner) {
        if (waveAnimTimer <= 0f) {
            return;
        }
        float progress = 1f - (waveAnimTimer / 0.35f);
        int r = Math.max(12, Math.round(waveMaxRadius * progress));
        float alpha = Math.max(0f, 1f - progress);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        var novaSprite = FxSpriteBank.frameByIndex(FxSpriteBank.Sheet.FROST_NOVA, Math.min(3, (int) (progress * 4f)));
        if (novaSprite != null) {
            int size = Math.max(48, Math.round(r * 1.45f));
            g.drawImage(novaSprite, Math.round(owner.x()) - size / 2, Math.round(owner.y()) - size / 2, size, size, null);
        }
        g.setColor(evolved ? Color.WHITE : Palette.ARCANE_CYAN);
        g.setStroke(WAVE_STROKE);
        g.drawOval(Math.round(owner.x()) - r, Math.round(owner.y()) - r, r * 2, r * 2);
        g.setComposite(old);
    }

    @Override
    public String nextLevelSummary() {
        return I18n.t("weapon.frost_nova.next");
    }

    @Override
    public String requiredPassiveId() {
        return "stat_hp";
    }

    @Override
    public String evolvedName() {
        return I18n.t("weapon.frost_nova.evolved_name");
    }

    @Override
    public String evolvedDescription() {
        return I18n.t("weapon.frost_nova.evolved_desc");
    }
}
