package com.arcane.entity.enemy;

import com.arcane.core.GameConfig;

/**
 * Factory creating all 8 enemy archetypes from {@link GameConfig} values scaled
 * by HP, speed, and damage multipliers (driven by time & {@link com.arcane.system.DifficultyMode}).
 */
public final class EnemyFactory {
    private final GameConfig cfg;

    public EnemyFactory(GameConfig cfg) {
        this.cfg = cfg;
    }

    /** Backwards-compatible factory scaling only HP. */
    public Enemy create(EnemyType type, float x, float y, float hpMultiplier) {
        return create(type, x, y, hpMultiplier, 1f, 1f);
    }

    /** Full factory scaling HP, movement speed, and damage. */
    public Enemy create(EnemyType type, float x, float y, float hpMultiplier,
                        float speedMultiplier, float damageMultiplier) {
        float hpScale = Math.max(0.1f, hpMultiplier);
        float spdScale = Math.max(0.25f, speedMultiplier);
        float dmgScale = Math.max(0.25f, damageMultiplier);

        return switch (type) {
            case SLIME -> new Slime(
                    x, y,
                    cfg.f("slime.radius"),
                    Math.max(1, Math.round(cfg.i("slime.hp") * hpScale)),
                    cfg.f("slime.speed") * spdScale,
                    Math.max(1, Math.round(cfg.i("slime.damage") * dmgScale)),
                    cfg.i("slime.xp")
            );
            case BAT -> new Bat(
                    x, y,
                    cfg.f("bat.radius"),
                    Math.max(1, Math.round(cfg.i("bat.hp") * hpScale)),
                    cfg.f("bat.speed") * spdScale,
                    Math.max(1, Math.round(cfg.i("bat.damage") * dmgScale)),
                    cfg.i("bat.xp"),
                    (x + y) * 0.02f
            );
            case SHADOW_CHARGER -> new ShadowCharger(
                    x, y,
                    cfg.f("charger.radius"),
                    Math.max(1, Math.round(cfg.i("charger.hp") * hpScale)),
                    cfg.f("charger.speed") * spdScale,
                    cfg.f("charger.dash_speed") * spdScale,
                    cfg.f("charger.trigger_range"),
                    cfg.f("charger.windup"),
                    cfg.f("charger.dash_duration"),
                    cfg.f("charger.cooldown"),
                    Math.max(1, Math.round(cfg.i("charger.damage") * dmgScale)),
                    cfg.i("charger.xp")
            );
            case VOLATILE_WISP -> new VolatileWisp(
                    x, y,
                    cfg.f("wisp.radius"),
                    Math.max(1, Math.round(cfg.i("wisp.hp") * hpScale)),
                    cfg.f("wisp.speed") * spdScale,
                    Math.max(1, Math.round(cfg.i("wisp.damage") * dmgScale)),
                    cfg.f("wisp.explode_radius"),
                    Math.max(1, Math.round(cfg.i("wisp.explode_damage") * dmgScale)),
                    cfg.i("wisp.chain_damage"),
                    cfg.f("wisp.fuse"),
                    cfg.i("wisp.xp")
            );
            case SKULL_MAGE -> new SkullMage(
                    x, y,
                    cfg.f("skull.radius"),
                    Math.max(1, Math.round(cfg.i("skull.hp") * hpScale)),
                    cfg.f("skull.speed") * spdScale,
                    Math.max(1, Math.round(cfg.i("skull.damage") * dmgScale)),
                    cfg.i("skull.xp"),
                    cfg.f("skull.range"),
                    cfg.f("skull.fire_cooldown"),
                    Math.max(1, Math.round(cfg.i("skull.projectile_damage") * dmgScale)),
                    cfg.f("skull.projectile_speed") * spdScale
            );
            case IRON_SENTINEL -> new IronSentinel(
                    x, y,
                    cfg.f("sentinel.radius"),
                    Math.max(1, Math.round(cfg.i("sentinel.hp") * hpScale)),
                    cfg.f("sentinel.speed") * spdScale,
                    cfg.f("sentinel.armor_reduction"),
                    Math.max(1, Math.round(cfg.i("sentinel.damage") * dmgScale)),
                    cfg.i("sentinel.xp")
            );
            case CRIMSON_LICH -> new CrimsonLich(
                    x, y,
                    cfg.f("lich.radius"),
                    Math.max(1, Math.round(cfg.i("lich.hp") * hpScale)),
                    cfg.f("lich.speed") * spdScale,
                    Math.max(1, Math.round(cfg.i("lich.damage") * dmgScale)),
                    cfg.i("lich.xp"),
                    cfg.f("lich.volley_cooldown"),
                    Math.max(1, Math.round(cfg.i("lich.projectile_damage") * dmgScale)),
                    cfg.f("lich.projectile_speed") * spdScale,
                    cfg.f("lich.summon_cooldown")
            );
            case BOSS_GOLEM -> new BossGolem(
                    x, y,
                    cfg.f("boss.radius"),
                    Math.max(1, Math.round(cfg.i("boss.hp") * hpScale)),
                    cfg.f("boss.speed") * spdScale,
                    Math.max(1, Math.round(cfg.i("boss.damage") * dmgScale)),
                    cfg.i("boss.xp"),
                    Math.max(1, Math.round(cfg.i("boss.slam_damage") * dmgScale)),
                    cfg.f("boss.slam_radius"),
                    cfg.f("boss.slam_cooldown"),
                    cfg.f("boss.slam_windup"),
                    cfg.f("boss.leap_speed") * spdScale,
                    cfg.i("boss.gem_count")
            );
        };
    }
}
