package com.arcane.core;

import com.arcane.audio.SoundEffect;
import com.arcane.audio.SoundManager;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.CursedAltar;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Entity;
import com.arcane.entity.GroundZone;
import com.arcane.entity.MagnetOrb;
import com.arcane.entity.Obstacle;
import com.arcane.entity.Player;
import com.arcane.entity.Projectile;
import com.arcane.entity.SupplyChest;
import com.arcane.entity.WorldPickup;
import com.arcane.entity.XpGem;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.CrimsonLich;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyFactory;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.enemy.VolatileWisp;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.entity.status.StunEffect;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.DamageNumber;
import com.arcane.fx.Palette;
import com.arcane.fx.ParticleSystem;
import com.arcane.fx.ScreenShake;
import com.arcane.render.GameRenderer;
import com.arcane.render.SwingGraphicsRenderer;
import com.arcane.system.CollisionSystem;
import com.arcane.system.DifficultyMode;
import com.arcane.system.EventBus;
import com.arcane.system.ExperienceSystem;
import com.arcane.system.FrenzySystem;
import com.arcane.system.I18n;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunSnapshot;
import com.arcane.system.WaveSpawner;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.FrostNova;
import com.arcane.weapon.InfernoMeteor;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.OrbitBlades;
import com.arcane.weapon.RunicChakram;
import com.arcane.weapon.Weapon;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Owns the active arena simulation: entities, obstacles, ground zones,
 * returning chakrams, cursed altars, frenzy/ultimate, spawner, collisions, XP,
 * FX, audio cues, camera, and Memento snapshot creation.
 */
public final class World {
    private final GameConfig cfg;
    private final long seed;
    private final Rng rng;
    private final EventBus events = new EventBus();
    private final ArenaTheme theme;
    private final DifficultyMode difficulty;
    private final MetaProgression meta;
    private final SoundManager sound;

    private final float arenaSize;
    private final float winTime;
    private final float gemPullSpeed;
    private final float gemRadius;
    private final float chestInterval;
    private final int chestGold;
    private final int chestHeal;
    private final float chestRadius;
    private final float magnetDropChance;
    private final float magnetRadius;
    private final float altarInterval;
    private final float altarChargeTime;
    private final float altarRadius;
    private final int altarGoldReward;

    private final Player player;
    private final Camera camera;
    private final EnemyFactory enemyFactory;
    private final WaveSpawner spawner;
    private final CollisionSystem collisions;
    private final ExperienceSystem experience;
    private final FrenzySystem frenzy;
    private final ParticleSystem particles = new ParticleSystem();
    private final ScreenShake shake;
    private final GameRenderer fallbackRenderer = new SwingGraphicsRenderer();

    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<GroundZone> groundZones = new ArrayList<>();
    private final List<CursedAltar> altars = new ArrayList<>();
    private final List<WorldPickup> pickups = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> playerProjectiles = new ArrayList<>();
    private final List<ChakramProjectile> chakrams = new ArrayList<>();
    private final List<EnemyProjectile> enemyProjectiles = new ArrayList<>();
    private final List<XpGem> gems = new ArrayList<>();
    private final List<DamageNumber> damageNumbers = new ArrayList<>();
    private final List<Enemy> scratchEnemies = new ArrayList<>(32);

    private BossGolem activeBoss;
    private CrimsonLich activeMiniBoss;
    private float elapsedTime;
    private float chestTimer;
    private float altarTimer;
    private int kills;
    private int runGold;
    private boolean bossDefeated;

    private String bannerText;
    private Color bannerColor = Palette.GOLD;
    private float bannerTimer;

    /** Backwards-compatible constructor using Arcanist, Obsidian Sanctum, Standard, and silent audio. */
    public World(GameConfig cfg, long seed) {
        this(cfg, seed, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled());
    }

    /** Constructor inheriting selected difficulty from {@link MetaProgression}. */
    public World(GameConfig cfg, long seed, CharacterClass cls, ArenaTheme theme,
                 MetaProgression meta, SoundManager sound) {
        this(cfg, seed, cls, theme,
                meta != null ? meta.selectedDifficulty() : DifficultyMode.STANDARD,
                meta, sound);
    }

    /** Full constructor wiring class, theme, difficulty mode, meta bonuses, and audio. */
    public World(GameConfig cfg, long seed, CharacterClass cls, ArenaTheme theme,
                 DifficultyMode difficulty, MetaProgression meta, SoundManager sound) {
        this.cfg = cfg;
        this.seed = seed;
        this.rng = new Rng(seed);
        this.theme = theme != null ? theme : ArenaTheme.OBSIDIAN_SANCTUM;
        this.difficulty = difficulty != null ? difficulty : DifficultyMode.STANDARD;
        this.meta = meta != null ? meta : MetaProgression.inMemory();
        this.sound = sound != null ? sound : SoundManager.disabled();

        this.arenaSize = cfg.f("arena.size");
        this.winTime = cfg.f("win.time");
        this.gemPullSpeed = cfg.f("gem.pull_speed");
        this.gemRadius = cfg.f("gem.radius");
        this.chestInterval = cfg.f("chest.spawn_interval");
        this.chestGold = cfg.i("chest.gold_reward");
        this.chestHeal = cfg.i("chest.heal_amount");
        this.chestRadius = cfg.f("chest.radius");
        this.magnetDropChance = cfg.f("magnet_orb.drop_chance");
        this.magnetRadius = cfg.f("magnet_orb.radius");
        this.altarInterval = cfg.f("altar.spawn_interval");
        this.altarChargeTime = cfg.f("altar.charge_time");
        this.altarRadius = cfg.f("altar.radius");
        this.altarGoldReward = cfg.i("altar.gold_reward");
        this.chestTimer = chestInterval;
        this.altarTimer = altarInterval;

        float start = arenaSize / 2f;
        this.player = new Player(cfg, cls, this.meta, start, start);
        this.player.addWeapon(cls.createStarterWeapon(cfg));
        this.camera = new Camera(cfg.i("window.width"), cfg.i("window.height"));
        this.camera.follow(player.x(), player.y(), arenaSize);

        this.enemyFactory = new EnemyFactory(cfg);
        this.spawner = new WaveSpawner(cfg, enemyFactory, this.difficulty);
        this.collisions = new CollisionSystem(cfg);
        this.experience = new ExperienceSystem(cfg);
        this.frenzy = new FrenzySystem(cfg);
        this.shake = new ScreenShake(cfg);

        generateObstacles(start, start);
        wireEvents();
    }

    private void generateObstacles(float safeX, float safeY) {
        int count = cfg.i("arena.pillar_count");
        float pillarR = cfg.f("arena.pillar_radius");
        float safeR = cfg.f("arena.pillar_safe_radius");
        float edgeMargin = 150f;
        Rng layoutRng = new Rng(seed ^ 0x9e3779b97f4a7c15L);

        int attempts = 0;
        while (obstacles.size() < count && attempts < count * 12) {
            attempts++;
            float x = layoutRng.range(edgeMargin, arenaSize - edgeMargin);
            float y = layoutRng.range(edgeMargin, arenaSize - edgeMargin);
            if (Vector2.dist(x, y, safeX, safeY) < safeR) {
                continue;
            }
            boolean tooClose = false;
            for (int i = 0; i < obstacles.size(); i++) {
                Obstacle other = obstacles.get(i);
                if (Vector2.dist(x, y, other.x(), other.y()) < pillarR * 4.5f) {
                    tooClose = true;
                    break;
                }
            }
            if (!tooClose) {
                obstacles.add(new Obstacle(x, y, pillarR));
            }
        }
    }

    private void wireEvents() {
        events.subscribe(EventBus.EnemyKilledEvent.class, e -> {
            kills++;
            boolean eliteOrBoss = e.enemy().isElite() || e.isBoss() || e.enemy().isMiniBoss();
            frenzy.onKill(eliteOrBoss);
            addRunGold(goldFor(e.enemy().type()));
            particles.burst(e.x(), e.y(), e.enemy().burstColor(), e.isBoss() ? 40 : 12,
                    50f, e.isBoss() ? 260f : 160f, 2.5f, e.isBoss() ? 7f : 4.5f, 0.45f, rng);

            if (e.enemy() instanceof VolatileWisp wisp && !wisp.hasDetonated()) {
                wisp.detonate(this);
            }

            if (e.enemy().isFrozen()) {
                Weapon nova = player.findWeapon("frost_nova");
                if (nova instanceof FrostNova fn && fn.isEvolved()) {
                    float sr = fn.shatterRadius();
                    int sDmg = fn.shatterDamage(player);
                    particles.ring(e.x(), e.y(), Palette.ARCANE_CYAN, 18, 210f, 4.5f, 0.35f);
                    queryEnemies(e.x(), e.y(), sr, scratchEnemies);
                    for (int i = 0; i < scratchEnemies.size(); i++) {
                        Enemy near = scratchEnemies.get(i);
                        if (near != e.enemy() && near.isAlive()) {
                            hurtEnemy(near, sDmg, 0f, 0f, true);
                        }
                    }
                }
            }

            if (e.isBoss() && e.enemy() instanceof BossGolem boss) {
                bossDefeated = true;
                activeBoss = null;
                shake.addTrauma(cfg.f("fx.shake_boss"));
                int count = boss.gemCount();
                for (int i = 0; i < count; i++) {
                    double a = (i / (double) count) * Math.PI * 2.0;
                    float gx = e.x() + (float) Math.cos(a) * 32f;
                    float gy = e.y() + (float) Math.sin(a) * 32f;
                    gems.add(new XpGem(gx, gy, gemRadius, e.xpValue(), gemPullSpeed, rng.range(0f, 6f)));
                }
                pickups.add(new SupplyChest(e.x(), e.y(), chestRadius, chestGold * 2, chestHeal));
            } else {
                if (e.enemy() == activeMiniBoss) {
                    activeMiniBoss = null;
                }
                gems.add(new XpGem(e.x(), e.y(), gemRadius, e.xpValue(), gemPullSpeed, rng.range(0f, 6f)));
                if (e.enemy().isElite() || e.enemy().isMiniBoss()) {
                    pickups.add(new SupplyChest(e.x(), e.y(), chestRadius, chestGold, chestHeal));
                } else if (e.enemy().type() == EnemyType.SKULL_MAGE && rng.nextFloat() < magnetDropChance) {
                    pickups.add(new MagnetOrb(e.x(), e.y(), magnetRadius));
                }
            }
        });

        events.subscribe(EventBus.PlayerDamagedEvent.class, e -> {
            frenzy.onPlayerHit();
            sound.play(SoundEffect.HURT);
            shake.addTrauma(cfg.f("fx.shake_hit"));
            damageNumbers.add(new DamageNumber(player.x(), player.y() - 26f, "-" + e.amount(), Palette.HP_RED, true));
            particles.burst(player.x(), player.y(), Palette.HP_RED, 12, 60f, 180f, 2f, 4.5f, 0.35f, rng);
        });

        events.subscribe(EventBus.BossSlamEvent.class, e -> {
            sound.play(SoundEffect.BOSS_SLAM);
            shake.addTrauma(cfg.f("fx.shake_boss"));
            particles.ring(e.x(), e.y(), Palette.EMBER, 28, 240f, 5.5f, 0.45f);
        });

        events.subscribe(EventBus.BossSpawnedEvent.class, e ->
                showBanner(I18n.t("banner.boss"), Palette.EMBER, 3.2f));

        events.subscribe(EventBus.LevelUpEvent.class, e -> {
            sound.play(SoundEffect.LEVEL_UP);
            particles.ring(player.x(), player.y(), Palette.XP_GREEN, 20, 180f, 4f, 0.45f);
        });

        events.subscribe(EventBus.ChestOpenedEvent.class, e -> {
            sound.play(SoundEffect.CHEST);
            particles.ring(e.x(), e.y(), Palette.GOLD, 22, 190f, 5f, 0.5f);
            showBanner(e.rewardText(), Palette.GOLD, 2.6f);
        });

        events.subscribe(EventBus.MagnetTriggeredEvent.class, e -> {
            sound.play(SoundEffect.CHEST);
            particles.ring(e.x(), e.y(), Palette.ARCANE_CYAN, 24, 240f, 4.5f, 0.45f);
            showBanner(I18n.t("banner.magnet"), Palette.ARCANE_CYAN, 2.0f);
        });

        events.subscribe(EventBus.WeaponEvolvedEvent.class, e -> {
            sound.play(SoundEffect.EVOLVE);
            showBanner(I18n.tf("banner.evolved", e.newName().toUpperCase()), Palette.GOLD, 3.0f);
        });
    }

    private int goldFor(EnemyType type) {
        int base = switch (type) {
            case SLIME -> cfg.i("gold.per_slime");
            case BAT -> cfg.i("gold.per_bat");
            case SHADOW_CHARGER -> cfg.i("gold.per_charger");
            case VOLATILE_WISP -> cfg.i("gold.per_wisp");
            case SKULL_MAGE -> cfg.i("gold.per_skull");
            case IRON_SENTINEL -> cfg.i("gold.per_sentinel");
            case CRIMSON_LICH -> cfg.i("gold.per_lich");
            case BOSS_GOLEM -> cfg.i("gold.per_boss");
        };
        float mult = meta.goldMultiplier(cfg) * difficulty.goldMultiplier() * frenzy.rank().rewardMultiplier();
        return Math.max(1, Math.round(base * mult));
    }

    /** Advances the simulation by {@code dt} seconds. */
    public void update(float dt) {
        if (isGameOver() || isVictory()) {
            return;
        }
        elapsedTime += dt;
        if (bannerTimer > 0f) {
            bannerTimer = Math.max(0f, bannerTimer - dt);
        }

        frenzy.update(dt);

        chestTimer -= dt;
        if (chestTimer <= 0f) {
            chestTimer = chestInterval;
            spawnSupplyChestNearPlayer();
        }

        altarTimer -= dt;
        if (altarTimer <= 0f) {
            altarTimer = altarInterval;
            if (altars.size() < 2) {
                spawnCursedAltarNearPlayer();
            }
        }

        spawner.update(dt, elapsedTime, this);
        player.update(dt, this);
        player.updateWeapons(dt, this);

        for (int i = 0; i < groundZones.size(); i++) {
            groundZones.get(i).update(dt, this);
        }
        for (int i = 0; i < altars.size(); i++) {
            altars.get(i).update(dt, this);
        }
        for (int i = 0; i < pickups.size(); i++) {
            pickups.get(i).update(dt, this);
        }
        for (int i = 0; i < enemies.size(); i++) {
            enemies.get(i).update(dt, this);
        }
        for (int i = 0; i < playerProjectiles.size(); i++) {
            playerProjectiles.get(i).update(dt, this);
        }
        for (int i = 0; i < chakrams.size(); i++) {
            chakrams.get(i).update(dt, this);
        }
        for (int i = 0; i < enemyProjectiles.size(); i++) {
            enemyProjectiles.get(i).update(dt, this);
        }
        for (int i = 0; i < gems.size(); i++) {
            gems.get(i).update(dt, this);
        }

        collisions.resolve(this);

        particles.update(dt);
        for (int i = damageNumbers.size() - 1; i >= 0; i--) {
            DamageNumber dn = damageNumbers.get(i);
            dn.update(dt);
            if (!dn.isAlive()) {
                damageNumbers.remove(i);
            }
        }

        pruneDead(groundZones);
        pruneDead(altars);
        pruneDead(enemies);
        pruneDead(playerProjectiles);
        pruneDead(chakrams);
        pruneDead(enemyProjectiles);
        pruneDead(gems);
        pruneDead(pickups);

        camera.follow(player.x(), player.y(), arenaSize);
        shake.update(dt, camera, rng);
    }

    private void spawnSupplyChestNearPlayer() {
        double a = rng.nextFloat() * Math.PI * 2.0;
        float dist = rng.range(240f, 440f);
        float margin = 90f;
        float cx = Math.max(margin, Math.min(arenaSize - margin, player.x() + (float) Math.cos(a) * dist));
        float cy = Math.max(margin, Math.min(arenaSize - margin, player.y() + (float) Math.sin(a) * dist));
        pickups.add(new SupplyChest(cx, cy, chestRadius, chestGold, chestHeal));
    }

    /** Spawns a glowing Cursed Challenge Altar within mid-range of the player. */
    public CursedAltar spawnCursedAltarNearPlayer() {
        double a = rng.nextFloat() * Math.PI * 2.0;
        float dist = rng.range(340f, 520f);
        float margin = 120f;
        float ax = Math.max(margin, Math.min(arenaSize - margin, player.x() + (float) Math.cos(a) * dist));
        float ay = Math.max(margin, Math.min(arenaSize - margin, player.y() + (float) Math.sin(a) * dist));
        CursedAltar altar = new CursedAltar(ax, ay, altarRadius, altarChargeTime, altarGoldReward);
        altars.add(altar);
        showBanner(I18n.t("banner.altar_spawn"), Palette.ARCANE_VIOLET, 3.0f);
        sound.play(SoundEffect.WARNING);
        return altar;
    }

    /**
     * Triggers the equipped wizard class's active [Q] Ultimate if Fury is full.
     *
     * @return true if the ultimate fired
     */
    public boolean triggerClassUltimate() {
        if (!frenzy.consumeUltimate() || player.isDead()) {
            return false;
        }
        sound.play(SoundEffect.ULTIMATE);
        shake.addTrauma(0.55f);

        switch (player.characterClass()) {
            case ARCANIST -> {
                queryEnemies(player.x(), player.y(), 320f, scratchEnemies);
                int dmg = Math.max(40, Math.round(120 * player.damageMultiplier()));
                for (int i = 0; i < scratchEnemies.size(); i++) {
                    Enemy e = scratchEnemies.get(i);
                    float dx = e.x() - player.x();
                    float dy = e.y() - player.y();
                    float d = (float) Math.hypot(dx, dy);
                    float kx = d > 1f ? (dx / d) * 260f : 0f;
                    float ky = d > 1f ? (dy / d) * 260f : 0f;
                    hurtEnemy(e, dmg, kx, ky, true);
                    if (e.isAlive()) {
                        e.applyStatus(new FreezeEffect(2.4f));
                    }
                }
                particles.ring(player.x(), player.y(), Palette.ARCANE_CYAN, 36, 360f, 6f, 0.45f);
                particles.ring(player.x(), player.y(), Palette.ARCANE_VIOLET, 24, 240f, 5f, 0.45f);
                showBanner(I18n.t("banner.ult.arcanist"), Palette.ARCANE_CYAN, 2.2f);
            }
            case BLADE_DANCER -> {
                player.activateTempest(3.5f);
                particles.ring(player.x(), player.y(), Palette.XP_GREEN, 28, 250f, 5f, 0.4f);
                showBanner(I18n.t("banner.ult.blade"), Palette.XP_GREEN, 2.2f);
            }
            case STORM_CALLER -> {
                queryEnemies(player.x(), player.y(), 460f, scratchEnemies);
                int dmg = Math.max(50, Math.round(140 * player.damageMultiplier()));
                int count = Math.min(12, scratchEnemies.size());
                for (int i = 0; i < count; i++) {
                    Enemy e = scratchEnemies.get(i);
                    hurtEnemy(e, dmg, 0f, 0f, true);
                    if (e.isAlive()) {
                        e.applyStatus(new StunEffect(0.8f));
                    }
                    particles.ring(e.x(), e.y(), Palette.GOLD, 12, 160f, 4f, 0.3f);
                }
                particles.ring(player.x(), player.y(), Palette.GOLD, 32, 320f, 5.5f, 0.45f);
                showBanner(I18n.t("banner.ult.storm"), Palette.GOLD, 2.2f);
            }
        }
        return true;
    }

    /** Renders the world via the fallback Bridge renderer (used by {@link com.arcane.state.EndState}). */
    public void render(Graphics2D g) {
        fallbackRenderer.renderWorld(this, g);
    }

    /** Registers and adds a regular enemy to the arena. */
    public void spawnEnemy(Enemy enemy) {
        enemy.setOnDeath(dead -> events.publish(
                new EventBus.EnemyKilledEvent(dead, dead.x(), dead.y(), dead.xpValue(), dead.isBoss())));
        enemies.add(enemy);
    }

    /** Registers the 90s Mid-Boss Crimson Lich encounter. */
    public void spawnMiniBoss(CrimsonLich lich) {
        this.activeMiniBoss = lich;
        spawnEnemy(lich);
        sound.play(SoundEffect.WARNING);
        showBanner(I18n.t("banner.miniboss"), Palette.ARCANE_VIOLET, 3.2f);
    }

    /** Registers the active Boss Golem encounter. */
    public void spawnBoss(BossGolem boss) {
        this.activeBoss = boss;
        spawnEnemy(boss);
        sound.play(SoundEffect.WARNING);
        events.publish(new EventBus.BossSpawnedEvent(boss));
    }

    /** Applies damage + knockback to {@code e} and spawns a floating damage number. */
    public void hurtEnemy(Enemy e, int amount, float kx, float ky, boolean big) {
        if (!e.isAlive() || amount <= 0) {
            return;
        }
        if (kx != 0f || ky != 0f) {
            e.applyKnockback(kx, ky);
        }
        Color color = big ? Palette.GOLD : Color.WHITE;
        damageNumbers.add(new DamageNumber(e.x(), e.y() - e.radius() - 4f, Integer.toString(amount), color, big));
        e.takeDamage(amount);
    }

    /** Applies projectile damage with directional shield attenuation (for {@link com.arcane.entity.enemy.IronSentinel}). */
    public void hurtEnemyFromProjectile(Enemy e, int amount, float srcX, float srcY, float kx, float ky) {
        if (!e.isAlive() || amount <= 0) {
            return;
        }
        int before = e.hp();
        if (kx != 0f || ky != 0f) {
            e.applyKnockback(kx, ky);
        }
        e.takeProjectileDamage(amount, srcX, srcY, this);
        int dealt = Math.max(0, before - e.hp());
        Color color = dealt < amount ? Palette.TEXT_DIM : Color.WHITE;
        damageNumbers.add(new DamageNumber(e.x(), e.y() - e.radius() - 4f, Integer.toString(dealt), color, false));
    }

    /** Hurts the player if not invulnerable and notifies listeners. */
    public void damagePlayer(int amount) {
        if (amount <= 0 || player.isInvulnerable() || player.isDead()) {
            return;
        }
        player.takeDamage(amount);
        events.publish(new EventBus.PlayerDamagedEvent(amount, player.hp()));
    }

    /** Adds XP from a collected gem (scaled by Combat Frenzy) and publishes LevelUpEvents. */
    public void collectXp(int amount) {
        sound.play(SoundEffect.GEM);
        int scaled = amount > 0 ? Math.max(1, Math.round(amount * frenzy.rank().rewardMultiplier())) : 0;
        int gained = experience.addXp(scaled);
        for (int i = 0; i < gained; i++) {
            events.publish(new EventBus.LevelUpEvent(experience.level()));
        }
    }

    /** Forces every XP crystal in the arena to fly toward the player. */
    public void magnetizeAllGems() {
        for (int i = 0; i < gems.size(); i++) {
            gems.get(i).forcePull();
        }
    }

    /** Adds Gold earned during the current run. */
    public void addRunGold(int baseAmount) {
        if (baseAmount > 0) {
            runGold += baseAmount;
        }
    }

    /** Spends run Gold (e.g. Level-Up card Reroll); returns false if insufficient Gold. */
    public boolean spendRunGold(int cost) {
        if (cost < 0 || runGold < cost) {
            return false;
        }
        runGold -= cost;
        return true;
    }

    /** Plays a sound cue through the world's {@link SoundManager}. */
    public void playSound(SoundEffect effect) {
        sound.play(effect);
    }

    /** Shows a temporary banner message at the top of the viewport. */
    public void showBanner(String text, Color color, float duration) {
        this.bannerText = text;
        this.bannerColor = color;
        this.bannerTimer = duration;
    }

    /** Captures a Memento {@link RunSnapshot} of the current run state. */
    public RunSnapshot createSnapshot() {
        List<RunSnapshot.WeaponRecord> wRecs = new ArrayList<>();
        for (Weapon w : player.weapons()) {
            wRecs.add(new RunSnapshot.WeaponRecord(w.id(), w.level(), w.isEvolved()));
        }
        List<String> passiveList = new ArrayList<>(player.passives());
        return new RunSnapshot(
                seed, player.characterClass(), theme, difficulty,
                elapsedTime, kills, runGold, bossDefeated,
                player.x(), player.y(), player.hp(), player.maxHp(),
                player.speed(), player.magnet(), player.damageMultiplier(),
                experience.level(), experience.xp(), wRecs, passiveList);
    }

    /** Restores world state from a {@link RunSnapshot} Memento. */
    public void restoreSnapshot(RunSnapshot snap) {
        this.elapsedTime = snap.elapsedTime();
        this.kills = snap.kills();
        this.runGold = snap.runGold();
        this.bossDefeated = snap.bossDefeated();

        player.setPosition(snap.playerX(), snap.playerY());
        player.restoreStats(snap.hp(), snap.maxHp(), snap.speed(), snap.magnet(), snap.damageMultiplier());
        for (String pid : snap.passives()) {
            player.recordPassive(pid);
        }

        for (RunSnapshot.WeaponRecord rec : snap.weapons()) {
            Weapon w = player.findWeapon(rec.id());
            if (w == null) {
                w = createWeaponById(rec.id());
                if (w != null) {
                    player.addWeapon(w);
                }
            }
            if (w != null) {
                w.setStateForRestore(rec.level(), rec.evolved());
            }
        }

        experience.restoreState(snap.level(), snap.xp());
        camera.follow(player.x(), player.y(), arenaSize);
    }

    private Weapon createWeaponById(String id) {
        return switch (id) {
            case "magic_bolt" -> new MagicBolt(cfg);
            case "orbit_blades" -> new OrbitBlades(cfg);
            case "chain_lightning" -> new ChainLightning(cfg);
            case "runic_chakram" -> new RunicChakram(cfg);
            case "inferno_meteor" -> new InfernoMeteor(cfg);
            case "frost_nova" -> new FrostNova(cfg);
            default -> null;
        };
    }

    /** Finds the closest alive enemy to {@code (x, y)} within {@code maxRange}, or null. */
    public Enemy findNearestEnemy(float x, float y, float maxRange) {
        Enemy best = null;
        float bestDist2 = maxRange * maxRange;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (!e.isAlive()) {
                continue;
            }
            float d2 = Vector2.dist2(x, y, e.x(), e.y());
            if (d2 <= bestDist2) {
                bestDist2 = d2;
                best = e;
            }
        }
        return best;
    }

    /** Populates {@code out} with alive enemies within {@code radius} of {@code (x, y)}. */
    public void queryEnemies(float x, float y, float radius, List<Enemy> out) {
        out.clear();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (!e.isAlive()) {
                continue;
            }
            float r = radius + e.radius();
            if (Vector2.dist2(x, y, e.x(), e.y()) <= r * r) {
                out.add(e);
            }
        }
    }

    public void addObstacle(Obstacle obstacle) {
        obstacles.add(obstacle);
    }

    public void addGroundZone(GroundZone zone) {
        groundZones.add(zone);
    }

    public void addAltar(CursedAltar altar) {
        altars.add(altar);
    }

    public void addPickup(WorldPickup pickup) {
        pickups.add(pickup);
    }

    public void addPlayerProjectile(Projectile p) {
        playerProjectiles.add(p);
    }

    public void addChakram(ChakramProjectile chakram) {
        chakrams.add(chakram);
    }

    public void addEnemyProjectile(EnemyProjectile p) {
        enemyProjectiles.add(p);
    }

    public void addXpGem(XpGem gem) {
        gems.add(gem);
    }

    /** Sets elapsed survival time (used by spawner/win tests and evidence capture). */
    public void setElapsedTime(float seconds) {
        this.elapsedTime = Math.max(0f, seconds);
    }

    public boolean isVictory() {
        return !player.isDead() && !difficulty.isEndless() && elapsedTime >= winTime && bossDefeated;
    }

    public boolean isGameOver() {
        return player.isDead();
    }

    private static <T extends Entity> void pruneDead(List<T> list) {
        for (int i = list.size() - 1; i >= 0; i--) {
            if (!list.get(i).isAlive()) {
                list.remove(i);
            }
        }
    }

    public GameConfig config() {
        return cfg;
    }

    public long seed() {
        return seed;
    }

    public Rng rng() {
        return rng;
    }

    public EventBus events() {
        return events;
    }

    public ArenaTheme theme() {
        return theme;
    }

    public DifficultyMode difficulty() {
        return difficulty;
    }

    public float arenaSize() {
        return arenaSize;
    }

    public float winTime() {
        return winTime;
    }

    public float elapsedTime() {
        return elapsedTime;
    }

    public int kills() {
        return kills;
    }

    public int runGold() {
        return runGold;
    }

    public boolean isBossDefeated() {
        return bossDefeated;
    }

    public BossGolem activeBoss() {
        return activeBoss;
    }

    public CrimsonLich activeMiniBoss() {
        return activeMiniBoss;
    }

    public Player player() {
        return player;
    }

    public Camera camera() {
        return camera;
    }

    public EnemyFactory enemyFactory() {
        return enemyFactory;
    }

    public WaveSpawner spawner() {
        return spawner;
    }

    public ExperienceSystem experience() {
        return experience;
    }

    public FrenzySystem frenzy() {
        return frenzy;
    }

    public ParticleSystem particles() {
        return particles;
    }

    public String bannerText() {
        return bannerText;
    }

    public Color bannerColor() {
        return bannerColor;
    }

    public float bannerTimer() {
        return bannerTimer;
    }

    public List<Obstacle> obstacles() {
        return Collections.unmodifiableList(obstacles);
    }

    public List<GroundZone> groundZones() {
        return Collections.unmodifiableList(groundZones);
    }

    public List<CursedAltar> altars() {
        return Collections.unmodifiableList(altars);
    }

    public List<WorldPickup> pickups() {
        return Collections.unmodifiableList(pickups);
    }

    public List<Enemy> enemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Projectile> playerProjectiles() {
        return Collections.unmodifiableList(playerProjectiles);
    }

    public List<ChakramProjectile> chakrams() {
        return Collections.unmodifiableList(chakrams);
    }

    public List<EnemyProjectile> enemyProjectiles() {
        return Collections.unmodifiableList(enemyProjectiles);
    }

    public List<XpGem> gems() {
        return Collections.unmodifiableList(gems);
    }

    public List<DamageNumber> damageNumbers() {
        return Collections.unmodifiableList(damageNumbers);
    }
}
