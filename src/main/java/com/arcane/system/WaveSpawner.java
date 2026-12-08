package com.arcane.system;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Camera;
import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.core.World;
import com.arcane.entity.GroundZone;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.CrimsonLich;
import com.arcane.entity.enemy.EliteAffix;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyFactory;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.Palette;
import com.arcane.fx.PixelUi;

/**
 * Wave Director governing escalating monster spawns, 6 unlockable enemy
 * archetypes, scheduled Ring Ambushes, Elite Champions, Sky Meteor Hazards,
 * the 90s Mid-Boss Crimson Lich, and the 3-Phase Boss Golem (plus Endless loops).
 */
public final class WaveSpawner {
    private final EnemyFactory factory;
    private final DifficultyMode difficulty;
    private final float winTime;
    private final float rateStart;
    private final float rateEnd;
    private final float hpGrowthPerMin;
    private final float hpGrowthQuad;
    private final float speedGrowthPerMin;
    private final float speedGrowthCap;
    private final float damageGrowthPerMin;
    private final float batTime;
    private final float chargerTime;
    private final float wispTime;
    private final float skullTime;
    private final float sentinelTime;
    private final float lichSpawnTime;
    private final float bossSpawnTime;
    private final int maxEnemies;
    private final float spawnDistMin;
    private final float spawnDistMax;
    private final int batSwarmSize;

    private final int weightSlime;
    private final int weightBat;
    private final int weightCharger;
    private final int weightWisp;
    private final int weightSkull;
    private final int weightSentinel;

    private final float ringInterval;
    private final int ringCount;
    private final float eliteInterval;
    private final float hazardInterval;
    private final int hazardDamage;
    private final float hazardRadius;
    private final float hazardWindup;

    private float spawnBudget;
    private float ringTimer;
    private float eliteTimer;
    private float hazardTimer;
    private boolean lichSpawned;
    private boolean bossSpawned;
    private float nextEndlessBossTime;
    private int bossRushWave;
    private float bossRushIntermission = 1.2f;
    private boolean bossRushComplete;
    private boolean bossRushWaveActive;

    public WaveSpawner(GameConfig cfg, EnemyFactory factory) {
        this(cfg, factory, DifficultyMode.STANDARD);
    }

    public WaveSpawner(GameConfig cfg, EnemyFactory factory, DifficultyMode difficulty) {
        this.factory = factory;
        this.difficulty = difficulty != null ? difficulty : DifficultyMode.STANDARD;
        this.winTime = cfg.f("win.time");
        this.rateStart = cfg.f("spawner.rate_start");
        this.rateEnd = cfg.f("spawner.rate_end");
        this.hpGrowthPerMin = cfg.f("spawner.hp_growth_per_min");
        this.hpGrowthQuad = cfg.f("spawner.hp_growth_quad");
        this.speedGrowthPerMin = cfg.f("spawner.speed_growth_per_min");
        this.speedGrowthCap = cfg.f("spawner.speed_growth_cap");
        this.damageGrowthPerMin = cfg.f("spawner.damage_growth_per_min");
        this.batTime = cfg.f("spawner.bat_time");
        this.chargerTime = cfg.f("spawner.charger_time");
        this.wispTime = cfg.f("spawner.wisp_time");
        this.skullTime = cfg.f("spawner.skull_time");
        this.sentinelTime = cfg.f("spawner.sentinel_time");
        this.lichSpawnTime = cfg.f("lich.spawn_time");
        this.bossSpawnTime = cfg.f("boss.spawn_time");
        this.nextEndlessBossTime = this.bossSpawnTime * 2f;
        this.maxEnemies = cfg.i("spawner.max_enemies");
        this.spawnDistMin = cfg.f("spawner.spawn_dist_min");
        this.spawnDistMax = cfg.f("spawner.spawn_dist_max");
        this.batSwarmSize = cfg.i("bat.swarm_size");

        this.weightSlime = cfg.i("spawner.weight_slime");
        this.weightBat = cfg.i("spawner.weight_bat");
        this.weightCharger = cfg.i("spawner.weight_charger");
        this.weightWisp = cfg.i("spawner.weight_wisp");
        this.weightSkull = cfg.i("spawner.weight_skull");
        this.weightSentinel = cfg.i("spawner.weight_sentinel");

        this.ringInterval = cfg.f("event.ring_interval");
        this.ringCount = cfg.i("event.ring_count");
        this.eliteInterval = cfg.f("event.elite_interval");
        this.hazardInterval = cfg.f("event.hazard_interval");
        this.hazardDamage = cfg.i("event.hazard_damage");
        this.hazardRadius = cfg.f("event.hazard_radius");
        this.hazardWindup = cfg.f("event.hazard_windup");

        this.ringTimer = this.ringInterval;
        this.eliteTimer = this.eliteInterval;
        this.hazardTimer = this.hazardInterval;
    }

    /** Enemies spawned per second at {@code elapsedSec}, scaled by difficulty. */
    public float spawnRate(float elapsedSec) {
        float norm = winTime <= 0f ? 1f : Math.max(0f, elapsedSec / winTime);
        float progress = difficulty.isEndless() ? norm : Math.min(1f, norm);
        float base = rateStart + (rateEnd - rateStart) * (float) Math.pow(progress, 1.25);
        return base * difficulty.spawnMultiplier();
    }

    /** Quadratic enemy HP scaling factor scaled by difficulty. */
    public float hpMultiplier(float elapsedSec) {
        float min = Math.max(0f, elapsedSec / 60f);
        return (1f + hpGrowthPerMin * min + hpGrowthQuad * min * min) * difficulty.hpMultiplier();
    }

    /** Progressive monster speed scaling over time (capped so late game stays fair). */
    public float speedMultiplier(float elapsedSec) {
        float min = Math.max(0f, elapsedSec / 60f);
        float bonus = Math.min(speedGrowthCap, min * speedGrowthPerMin);
        return (1f + bonus) * difficulty.speedMultiplier();
    }

    /** Progressive monster contact/projectile damage scaling over time. */
    public float damageMultiplier(float elapsedSec) {
        float min = Math.max(0f, elapsedSec / 60f);
        return (1f + min * damageGrowthPerMin) * difficulty.damageMultiplier();
    }

    /** Chooses an unlocked regular enemy archetype using configured weights. */
    public EnemyType pickType(float elapsedSec, Rng rng) {
        boolean allowBat = elapsedSec >= batTime;
        boolean allowCharger = elapsedSec >= chargerTime;
        boolean allowWisp = elapsedSec >= wispTime;
        boolean allowSkull = elapsedSec >= skullTime;
        boolean allowSentinel = elapsedSec >= sentinelTime;

        int total = weightSlime
                + (allowBat ? weightBat : 0)
                + (allowCharger ? weightCharger : 0)
                + (allowWisp ? weightWisp : 0)
                + (allowSkull ? weightSkull : 0)
                + (allowSentinel ? weightSentinel : 0);

        int roll = rng.nextInt(total);
        if (roll < weightSlime) {
            return EnemyType.SLIME;
        }
        roll -= weightSlime;
        if (allowBat) {
            if (roll < weightBat) {
                return EnemyType.BAT;
            }
            roll -= weightBat;
        }
        if (allowCharger) {
            if (roll < weightCharger) {
                return EnemyType.SHADOW_CHARGER;
            }
            roll -= weightCharger;
        }
        if (allowWisp) {
            if (roll < weightWisp) {
                return EnemyType.VOLATILE_WISP;
            }
            roll -= weightWisp;
        }
        if (allowSkull) {
            if (roll < weightSkull) {
                return EnemyType.SKULL_MAGE;
            }
            roll -= weightSkull;
        }
        return allowSentinel ? EnemyType.IRON_SENTINEL : EnemyType.SLIME;
    }

    /** Advances spawn timers, director events, Boss Rush gauntlet, Mid-Boss, and Boss Golem spawns. */
    public void update(float dt, float elapsedSec, World world) {
        if (difficulty.isBossRush()) {
            updateBossRush(dt, elapsedSec, world);
            return;
        }
        float hpScale = hpMultiplier(elapsedSec);
        float spdScale = speedMultiplier(elapsedSec);
        float dmgScale = damageMultiplier(elapsedSec);

        // 1. Mid-Boss Crimson Lich at 90s
        if (!lichSpawned && elapsedSec >= lichSpawnTime) {
            lichSpawned = true;
            float[] pos = pickSpawnPosition(world, 450f);
            CrimsonLich lich = (CrimsonLich) factory.create(
                    EnemyType.CRIMSON_LICH, pos[0], pos[1], hpScale, spdScale, dmgScale);
            world.spawnMiniBoss(lich);
        }

        // 2. Main Boss Golem at 180s (and recurring bosses in Endless Surge)
        if (!bossSpawned && elapsedSec >= bossSpawnTime
                && world.activeBoss() == null && !world.isBossDefeated()) {
            bossSpawned = true;
            float[] pos = pickSpawnPosition(world, 460f);
            BossGolem boss = (BossGolem) factory.create(
                    EnemyType.BOSS_GOLEM, pos[0], pos[1], hpScale, spdScale, dmgScale);
            world.spawnBoss(boss);
        } else if (difficulty.isEndless() && elapsedSec >= nextEndlessBossTime
                && world.activeBoss() == null) {
            nextEndlessBossTime += bossSpawnTime;
            float[] pos = pickSpawnPosition(world, 460f);
            BossGolem boss = (BossGolem) factory.create(
                    EnemyType.BOSS_GOLEM, pos[0], pos[1], hpScale * 1.25f, spdScale, dmgScale);
            world.spawnBoss(boss);
        }

        // 3. Scheduled Ring Ambush (360-degree surround)
        ringTimer -= dt;
        if (ringTimer <= 0f) {
            ringTimer = ringInterval;
            triggerRingAmbush(world, elapsedSec);
        }

        // 4. Scheduled Elite Champion
        eliteTimer -= dt;
        if (eliteTimer <= 0f) {
            eliteTimer = eliteInterval;
            spawnEliteChampion(world, elapsedSec);
        }

        // 5. Telegraphed Sky Meteor Hazards after 60s
        if (elapsedSec >= 60f) {
            hazardTimer -= dt;
            if (hazardTimer <= 0f) {
                hazardTimer = hazardInterval;
                spawnMeteorHazards(world);
            }
        }

        // 6. Continuous escalating spawns
        spawnBudget += dt * spawnRate(elapsedSec) * world.weatherSpawnMultiplier();
        while (spawnBudget >= 1.0f) {
            spawnBudget -= 1.0f;
            if (world.enemies().size() >= maxEnemies) {
                break;
            }
            EnemyType type = pickType(elapsedSec, world.rng());
            int count = type == EnemyType.BAT ? batSwarmSize : 1;
            float[] origin = pickSpawnPosition(world, 0f);
            for (int i = 0; i < count && world.enemies().size() < maxEnemies; i++) {
                float ox = origin[0] + (i == 0 ? 0f : world.rng().range(-42f, 42f));
                float oy = origin[1] + (i == 0 ? 0f : world.rng().range(-42f, 42f));
                Enemy e = factory.create(type, ox, oy, hpScale, spdScale, dmgScale);
                e.clampTo(world.arenaSize());
                world.spawnEnemy(e);
            }
        }
    }

    private void updateBossRush(float dt, float elapsedSec, World world) {
        if (bossRushComplete) {
            return;
        }
        if (bossRushWaveActive) {
            boolean anyBossAlive = false;
            var enemies = world.enemies();
            for (int i = 0; i < enemies.size(); i++) {
                Enemy e = enemies.get(i);
                if (e.isAlive() && (e.isBoss() || e.isMiniBoss())) {
                    anyBossAlive = true;
                    break;
                }
            }
            if (!anyBossAlive) {
                bossRushWaveActive = false;
                if (bossRushWave >= 5) {
                    bossRushComplete = true;
                    return;
                }
                world.grantBossRushIntermission(bossRushWave);
                bossRushIntermission = 3.5f;
            }
            return;
        }

        bossRushIntermission -= dt;
        if (bossRushIntermission <= 0f) {
            spawnBossRushWave(bossRushWave + 1, elapsedSec, world);
        }
    }

    /** Spawns Boss Rush wave {@code waveNum} (1..5). */
    public void spawnBossRushWave(int waveNum, float elapsedSec, World world) {
        this.bossRushWave = waveNum;
        this.bossRushWaveActive = true;
        float hpScale = Math.max(1f, hpMultiplier(elapsedSec)) * (0.95f + waveNum * 0.22f);
        float spdScale = speedMultiplier(elapsedSec);
        float dmgScale = damageMultiplier(elapsedSec);

        switch (waveNum) {
            case 1 -> {
                float[] p = pickSpawnPosition(world, 420f);
                world.spawnMiniBoss((CrimsonLich) factory.create(EnemyType.CRIMSON_LICH, p[0], p[1], hpScale, spdScale, dmgScale));
            }
            case 2 -> {
                float[] p = pickSpawnPosition(world, 440f);
                world.spawnBoss((BossGolem) factory.create(EnemyType.BOSS_GOLEM, p[0], p[1], hpScale * 0.9f, spdScale, dmgScale));
            }
            case 3 -> {
                for (int i = 0; i < 2; i++) {
                    float[] p = pickSpawnPosition(world, 440f);
                    CrimsonLich lich = (CrimsonLich) factory.create(EnemyType.CRIMSON_LICH, p[0], p[1], hpScale * 0.95f, spdScale, dmgScale);
                    if (i == 0) {
                        world.spawnMiniBoss(lich);
                    } else {
                        world.spawnEnemy(lich);
                    }
                }
                spawnEliteChampion(world, elapsedSec);
            }
            case 4 -> {
                float[] p1 = pickSpawnPosition(world, 440f);
                float[] p2 = pickSpawnPosition(world, 420f);
                world.spawnBoss((BossGolem) factory.create(EnemyType.BOSS_GOLEM, p1[0], p1[1], hpScale, spdScale, dmgScale));
                world.spawnMiniBoss((CrimsonLich) factory.create(EnemyType.CRIMSON_LICH, p2[0], p2[1], hpScale * 0.9f, spdScale, dmgScale));
            }
            default -> {
                float[] p = pickSpawnPosition(world, 460f);
                world.spawnBoss((BossGolem) factory.create(EnemyType.BOSS_GOLEM, p[0], p[1], hpScale * 1.25f, spdScale * 1.1f, dmgScale * 1.15f));
                for (int i = 0; i < 2; i++) {
                    float[] ep = pickSpawnPosition(world, 380f);
                    Enemy guard = factory.create(EnemyType.SHADOW_CHARGER, ep[0], ep[1], hpScale, spdScale, dmgScale);
                    guard.makeElite(3.8f, 1.3f, EliteAffix.randomAffix(world.rng()));
                    world.spawnEnemy(guard);
                }
            }
        }
        world.showBanner(I18n.tf("banner.boss_rush_wave", waveNum, 5), PixelUi.MYTHIC, 3.0f);
    }

    public int bossRushWave() {
        return bossRushWave;
    }

    public boolean isBossRushComplete() {
        return bossRushComplete;
    }

    /** Spawns a 360-degree closing ring of monsters around the player. */
    public void triggerRingAmbush(World world, float elapsedSec) {
        Player p = world.player();
        float hpScale = hpMultiplier(elapsedSec);
        float spdScale = speedMultiplier(elapsedSec);
        float dmgScale = damageMultiplier(elapsedSec);
        float size = world.arenaSize();

        for (int i = 0; i < ringCount && world.enemies().size() < maxEnemies; i++) {
            double a = (i / (double) ringCount) * Math.PI * 2.0;
            float x = Math.max(40f, Math.min(size - 40f, p.x() + (float) Math.cos(a) * 430f));
            float y = Math.max(40f, Math.min(size - 40f, p.y() + (float) Math.sin(a) * 430f));
            EnemyType t = (i % 3 == 0 && elapsedSec >= chargerTime) ? EnemyType.SHADOW_CHARGER : EnemyType.SLIME;
            world.spawnEnemy(factory.create(t, x, y, hpScale, spdScale, dmgScale));
        }
        world.playSound(SoundEffect.WARNING);
        world.showBanner(I18n.t("banner.ring_ambush"), Palette.HP_RED, 2.6f);
    }

    private void spawnEliteChampion(World world, float elapsedSec) {
        float hpScale = hpMultiplier(elapsedSec);
        float spdScale = speedMultiplier(elapsedSec);
        float dmgScale = damageMultiplier(elapsedSec);
        float[] pos = pickSpawnPosition(world, 470f);
        EnemyType type = pickType(elapsedSec, world.rng());
        Enemy elite = factory.create(type, pos[0], pos[1], hpScale, spdScale, dmgScale);
        EliteAffix affix = EliteAffix.randomAffix(world.rng());
        elite.makeElite(4.5f, 1.35f, affix);
        world.spawnEnemy(elite);
        world.playSound(SoundEffect.WARNING);
        world.showBanner(I18n.tf("banner.elite_affix", affix.displayName()), affix.accent(), 2.6f);
    }

    private void spawnMeteorHazards(World world) {
        Player p = world.player();
        float size = world.arenaSize();
        for (int i = 0; i < 2; i++) {
            float hx = Math.max(80f, Math.min(size - 80f, p.x() + world.rng().range(-190f, 190f)));
            float hy = Math.max(80f, Math.min(size - 80f, p.y() + world.rng().range(-190f, 190f)));
            world.addGroundZone(new GroundZone(
                    GroundZone.Kind.RED_HAZARD, hx, hy, hazardRadius, hazardDamage, hazardWindup));
        }
    }

    public boolean isBossSpawned() {
        return bossSpawned;
    }

    public boolean isLichSpawned() {
        return lichSpawned;
    }

    private float[] pickSpawnPosition(World world, float fixedDist) {
        Player p = world.player();
        Rng rng = world.rng();
        float dist = fixedDist > 0f ? fixedDist : rng.range(spawnDistMin, spawnDistMax);
        double angle = rng.nextFloat() * Math.PI * 2.0;
        float margin = 48f;
        float size = world.arenaSize();
        float x = Math.max(margin, Math.min(size - margin, p.x() + (float) Math.cos(angle) * dist));
        float y = Math.max(margin, Math.min(size - margin, p.y() + (float) Math.sin(angle) * dist));
        return new float[]{x, y};
    }
}
