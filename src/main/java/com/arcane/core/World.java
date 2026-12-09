package com.arcane.core;

import com.arcane.audio.SoundEffect;
import com.arcane.audio.SoundManager;
import com.arcane.entity.BlackMarketMerchant;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.CursedAltar;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Entity;
import com.arcane.entity.FusionCore;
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
import com.arcane.entity.enemy.EliteAffix;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyFactory;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.enemy.TreasureGoblin;
import com.arcane.entity.enemy.VolatileWisp;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.entity.status.StunEffect;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.DamageNumber;
import com.arcane.fx.HeroSkin;
import com.arcane.fx.Palette;
import com.arcane.fx.ParticleSystem;
import com.arcane.fx.PixelUi;
import com.arcane.fx.ScreenShake;
import com.arcane.render.GameRenderer;
import com.arcane.render.SwingGraphicsRenderer;
import com.arcane.system.Achievement;
import com.arcane.system.CollisionSystem;
import com.arcane.system.DifficultyMode;
import com.arcane.system.EventBus;
import com.arcane.system.ExperienceSystem;
import com.arcane.system.FrenzySystem;
import com.arcane.system.GameSettings;
import com.arcane.system.I18n;
import com.arcane.system.MerchantDeal;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunConsumable;
import com.arcane.system.RunSnapshot;
import com.arcane.system.RunStats;
import com.arcane.system.StarterCharm;
import com.arcane.system.WaveSpawner;
import com.arcane.system.WeatherEvent;
import com.arcane.weapon.AstralOblivion;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.Element;
import com.arcane.weapon.FrostNova;
import com.arcane.weapon.GlacialMaelstrom;
import com.arcane.weapon.InfernoMeteor;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.OrbitBlades;
import com.arcane.weapon.RunicChakram;
import com.arcane.weapon.SolarEclipse;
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
    private final GameSettings settings;
    private final RunStats runStats = new RunStats();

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
    private final float fusionCoreRadius;
    private final float fusionCoreEliteDropChance;
    private final float eliteAuraRadius;
    private final float meltMult;
    private final float superconductRadius;
    private final float overloadRadius;
    private final float goblinInterval;
    private final float merchantInterval;
    private final float merchantDuration;
    private final float merchantRadius;
    private final float weatherInterval;
    private final float weatherDuration;

    private final Player player;
    private final Player player2;
    private final List<Player> players;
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
    private final List<Enemy> reactionBuf = new ArrayList<>(24);

    private BossGolem activeBoss;
    private CrimsonLich activeMiniBoss;
    private float elapsedTime;
    private float chestTimer;
    private float altarTimer;
    private float goblinTimer;
    private float merchantTimer;
    private float weatherCooldownTimer;
    private float weatherRemaining;
    private float weatherMeteorTick;
    private float monsterMergeTick;
    private WeatherEvent activeWeather = WeatherEvent.NONE;
    private WeatherEvent nextWeather = WeatherEvent.GOLDEN_OVERDRIVE;
    private int iceShatterDepth;
    private float hitStopTimer;
    private float xpElixirTimer;
    private float goblinGoldMult = 1f;
    private float merchantDiscount = 1f;
    private int freeRerollsRemaining;
    private int vampiricKillCounter;
    private final java.util.Set<RunConsumable> activeConsumables;
    private List<MerchantDeal> pendingMerchantDeals;
    private int kills;
    private int runGold;
    private boolean bossDefeated;

    private String bannerText;
    private Color bannerColor = Palette.GOLD;
    private float bannerTimer;
    private String achievementToastText;
    private float achievementToastTimer;

    /** Backwards-compatible constructor using Arcanist, Obsidian Sanctum, Standard, and silent audio. */
    public World(GameConfig cfg, long seed) {
        this(cfg, seed, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), false);
    }

    /** Constructor inheriting selected difficulty from {@link MetaProgression}. */
    public World(GameConfig cfg, long seed, CharacterClass cls, ArenaTheme theme,
                 MetaProgression meta, SoundManager sound) {
        this(cfg, seed, cls, theme,
                meta != null ? meta.selectedDifficulty() : DifficultyMode.STANDARD,
                meta, sound, GameSettings.inMemory(), false);
    }

    /** Constructor wiring class, theme, difficulty mode, meta bonuses, and audio (Solo). */
    public World(GameConfig cfg, long seed, CharacterClass cls, ArenaTheme theme,
                 DifficultyMode difficulty, MetaProgression meta, SoundManager sound) {
        this(cfg, seed, cls, theme, difficulty, meta, sound, GameSettings.inMemory(), false);
    }

    /** Full constructor wiring settings and optional 2-Player Local Co-op. */
    public World(GameConfig cfg, long seed, CharacterClass cls, ArenaTheme theme,
                 DifficultyMode difficulty, MetaProgression meta, SoundManager sound,
                 GameSettings settings, boolean coop) {
        this.cfg = cfg;
        this.seed = seed;
        this.rng = new Rng(seed);
        this.theme = theme != null ? theme : ArenaTheme.OBSIDIAN_SANCTUM;
        this.difficulty = difficulty != null ? difficulty : DifficultyMode.STANDARD;
        this.meta = meta != null ? meta : MetaProgression.inMemory();
        this.sound = sound != null ? sound : SoundManager.disabled();
        this.settings = settings != null ? settings : GameSettings.inMemory();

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
        this.fusionCoreRadius = cfg.f("fusion_core.radius");
        this.fusionCoreEliteDropChance = cfg.f("fusion_core.elite_drop_chance");
        this.eliteAuraRadius = cfg.f("elite.aura_radius");
        this.meltMult = cfg.f("reaction.melt_mult");
        this.superconductRadius = cfg.f("reaction.superconduct_radius");
        this.overloadRadius = cfg.f("reaction.overload_radius");
        this.goblinInterval = cfg.f("goblin.spawn_interval");
        this.merchantInterval = cfg.f("merchant.spawn_interval");
        this.merchantDuration = cfg.f("merchant.duration");
        this.merchantRadius = cfg.f("merchant.radius");
        this.weatherInterval = cfg.f("weather.interval");
        this.weatherDuration = cfg.f("weather.duration");
        this.chestTimer = chestInterval;
        this.altarTimer = altarInterval;
        this.goblinTimer = this.meta.hasCapstone(MetaProgression.MetaStat.GREED, cfg)
                ? goblinInterval * 0.55f : goblinInterval;
        this.merchantTimer = merchantInterval;
        this.weatherCooldownTimer = weatherInterval;

        float start = arenaSize / 2f;
        this.player = new Player(cfg, cls, this.meta, start - (coop ? 36f : 0f), start,
                1, this.meta.selectedSkin());
        this.player.addWeapon(cls.createStarterWeapon(cfg));
        this.player.applyArenaPerks(this.theme);
        if (coop) {
            CharacterClass p2Class = pickPartnerClass(cls);
            this.player2 = new Player(cfg, p2Class, this.meta, start + 36f, start, 2, HeroSkin.DEFAULT);
            this.player2.addWeapon(p2Class.createStarterWeapon(cfg));
            this.player2.applyArenaPerks(this.theme);
            this.players = List.of(player, player2);
        } else {
            this.player2 = null;
            this.players = List.of(player);
        }
        addRunGold(this.meta.startingGoldBonus(cfg));
        this.camera = new Camera(cfg.i("window.width"), cfg.i("window.height"));
        this.camera.follow(start, start, arenaSize);

        this.enemyFactory = new EnemyFactory(cfg);
        this.spawner = new WaveSpawner(cfg, enemyFactory, this.difficulty);
        this.collisions = new CollisionSystem(cfg);
        this.experience = new ExperienceSystem(cfg);
        this.frenzy = new FrenzySystem(cfg);
        this.shake = new ScreenShake(cfg);
        this.shake.setEnabled(this.settings.screenShake());

        this.freeRerollsRemaining = this.meta.freeRerollsBonus(cfg);
        this.activeConsumables = this.meta.consumeEquippedConsumables();
        applyShopLoadoutBonuses(start);

        generateObstacles(start, start);
        wireEvents();
    }

    private void applyShopLoadoutBonuses(float start) {
        if (activeConsumables.contains(RunConsumable.FURY_DRAUGHT)) {
            frenzy.addFury(cfg.f("fury.max"));
        }
        if (activeConsumables.contains(RunConsumable.FORGED_CORE)) {
            player.addFusionCore();
        }
        if (activeConsumables.contains(RunConsumable.AEGIS_TALISMAN)) {
            for (int i = 0; i < players.size(); i++) {
                players.get(i).addAegisShields(3);
            }
        }
        if (activeConsumables.contains(RunConsumable.XP_ELIXIR)) {
            xpElixirTimer = 90f;
        }
        if (activeConsumables.contains(RunConsumable.GOBLIN_LURE)) {
            goblinTimer = Math.min(goblinTimer, 15f);
            goblinGoldMult = 1.5f;
        }
        if (activeConsumables.contains(RunConsumable.BLACK_MARKET_PASS)) {
            merchantTimer = Math.min(merchantTimer, 20f);
            merchantDiscount = 0.70f;
        }
        if (meta.hasCapstone(MetaProgression.MetaStat.WISDOM, cfg)) {
            experience.addXp(experience.xpToNextLevel());
        }
        if (meta.hasCapstone(MetaProgression.MetaStat.ARSENAL, cfg)) {
            float cx = Math.min(arenaSize - 80f, start + 92f);
            pickups.add(new SupplyChest(cx, start, chestRadius, chestGold, chestHeal));
        }
    }

    private CharacterClass pickPartnerClass(CharacterClass p1Class) {
        return switch (p1Class) {
            case ARCANIST -> CharacterClass.BLADE_DANCER;
            case BLADE_DANCER -> CharacterClass.STORM_CALLER;
            case STORM_CALLER -> CharacterClass.ARCANIST;
            case SHADOW_REAPER -> CharacterClass.BLADE_DANCER;
        };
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
            if (e.enemy() instanceof TreasureGoblin gob) {
                if (!gob.hasEscaped()) {
                    kills++;
                    int gobGold = Math.max(10, Math.round(cfg.i("goblin.gold_reward")
                            * meta.goldMultiplier(cfg) * theme.goldMultiplier() * weatherGoldMultiplier()
                            * goblinGoldMult * chestGoldMultiplier()));
                    addRunGold(gobGold);
                    sound.play(SoundEffect.VICTORY);
                    particles.ring(e.x(), e.y(), PixelUi.GOLD, 28, 220f, 5f, 0.5f);
                    for (int i = 0; i < 8; i++) {
                        double a = (i / 8.0) * Math.PI * 2.0;
                        gems.add(new XpGem(e.x() + (float) Math.cos(a) * 24f,
                                e.y() + (float) Math.sin(a) * 24f, gemRadius, 5, gemPullSpeed, i));
                    }
                    if (rng.nextFloat() < 0.50f) {
                        pickups.add(new FusionCore(e.x(), e.y(), fusionCoreRadius));
                    }
                    showBanner(I18n.tf("banner.goblin_killed", gobGold), PixelUi.GOLD, 2.8f);
                }
                return;
            }

            kills++;
            meta.recordEnemyKill(e.enemy().type());
            boolean eliteOrBoss = e.enemy().isElite() || e.isBoss() || e.enemy().isMiniBoss();
            frenzy.onKill(eliteOrBoss);
            if (meta.selectedCharm() == StarterCharm.STORM_BATTERY) {
                frenzy.addFury(eliteOrBoss ? 3f : 0.75f);
            }
            if (meta.selectedCharm() == StarterCharm.VAMPIRIC_FANG) {
                vampiricKillCounter++;
                if (vampiricKillCounter >= 15) {
                    vampiricKillCounter = 0;
                    for (int pi = 0; pi < players.size(); pi++) {
                        Player pl = players.get(pi);
                        if (!pl.isDead()) {
                            pl.heal(3);
                        }
                    }
                }
            }
            if (eliteOrBoss) {
                requestHitStop(0.038f);
                if (player.hasVitalityCapstone()) {
                    for (int pi = 0; pi < players.size(); pi++) {
                        Player pl = players.get(pi);
                        if (!pl.isDead()) {
                            pl.heal(Math.max(8, Math.round(pl.maxHp() * 0.12f)));
                        }
                    }
                }
            }
            int mergeMult = e.enemy().mergeTier() >= 4 ? 5
                    : (e.enemy().mergeTier() == 3 ? 3 : (e.enemy().mergeTier() == 2 ? 2 : 1));
            addRunGold(goldFor(e.enemy().type()) * mergeMult);
            if (e.enemy().mergeTier() >= Enemy.MAX_MERGE_TIER && rng.nextFloat() < 0.50f) {
                pickups.add(new FusionCore(e.x(), e.y(), fusionCoreRadius));
            }
            particles.burst(e.x(), e.y(), e.enemy().burstColor(), e.isBoss() ? 40 : 12,
                    50f, e.isBoss() ? 260f : 160f, 2.5f, e.isBoss() ? 7f : 4.5f, 0.45f, rng);

            if (kills >= 50) {
                unlockAchievement(Achievement.FIRST_BLOOD);
            }
            if (frenzy.rank() == FrenzySystem.Rank.S) {
                unlockAchievement(Achievement.FRENZY_MASTER);
            }
            if (e.enemy().type() == EnemyType.CRIMSON_LICH) {
                unlockAchievement(Achievement.LICH_SLAYER);
            }
            if (e.enemy().type() == EnemyType.BOSS_GOLEM) {
                unlockAchievement(Achievement.GOLEM_BREAKER);
            }

            if (e.enemy() instanceof VolatileWisp wisp && !wisp.hasDetonated()) {
                wisp.detonate(this);
            }

            // Elite Affix death effects (Explosive burst / Frostbound icy shards)
            if (e.enemy().isElite()) {
                if (e.enemy().affix() == EliteAffix.EXPLOSIVE) {
                    float blastR = 96f;
                    sound.play(SoundEffect.EXPLOSION);
                    particles.ring(e.x(), e.y(), PixelUi.MYTHIC, 22, 220f, 5f, 0.35f);
                    int blastDmg = Math.max(12, e.enemy().contactDamage() * 2);
                    for (int pi = 0; pi < players.size(); pi++) {
                        Player pl = players.get(pi);
                        if (!pl.isDead() && Vector2.dist(e.x(), e.y(), pl.x(), pl.y()) <= blastR + pl.radius()) {
                            damagePlayer(pl, blastDmg);
                        }
                    }
                } else if (e.enemy().affix() == EliteAffix.FROSTBOUND) {
                    for (int s = 0; s < 4; s++) {
                        double a = s * (Math.PI / 2.0) + Math.PI / 4.0;
                        addEnemyProjectile(new EnemyProjectile(
                                e.x(), e.y(),
                                (float) Math.cos(a) * 210f, (float) Math.sin(a) * 210f,
                                6.5f, Math.max(8, e.enemy().contactDamage()), 2.4f));
                    }
                }
            }

            if (e.enemy().isFrozen()) {
                triggerIceShatterIfOwned(e.enemy(), e.x(), e.y());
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
                pickups.add(new SupplyChest(e.x() - 22f, e.y(), chestRadius, chestGold * 2, chestHeal));
                pickups.add(new FusionCore(e.x() + 26f, e.y(), fusionCoreRadius));
            } else {
                if (e.enemy() == activeMiniBoss) {
                    activeMiniBoss = null;
                }
                gems.add(new XpGem(e.x(), e.y(), gemRadius, e.xpValue(), gemPullSpeed, rng.range(0f, 6f)));
                if (e.enemy().isMiniBoss()) {
                    pickups.add(new SupplyChest(e.x() - 18f, e.y(), chestRadius, chestGold, chestHeal));
                    pickups.add(new FusionCore(e.x() + 22f, e.y(), fusionCoreRadius));
                } else if (e.enemy().isElite()) {
                    pickups.add(new SupplyChest(e.x(), e.y(), chestRadius, chestGold, chestHeal));
                    if (rng.nextFloat() < fusionCoreEliteDropChance) {
                        pickups.add(new FusionCore(e.x() + 24f, e.y() - 10f, fusionCoreRadius));
                    }
                } else if (e.enemy().type() == EnemyType.SKULL_MAGE && rng.nextFloat() < magnetDropChance) {
                    pickups.add(new MagnetOrb(e.x(), e.y(), magnetRadius));
                }
            }
        });

        events.subscribe(EventBus.PlayerDamagedEvent.class, e -> {
            frenzy.onPlayerHit();
            sound.play(SoundEffect.HURT);
            shake.addTrauma(cfg.f("fx.shake_hit"));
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
            if (player2 != null) {
                scaleCoopPartnerOnLevelUp(e.newLevel());
            }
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
            if (player.fusionsCrafted() > 0) {
                unlockAchievement(Achievement.LEGEND_FORGER);
            }
        });
    }

    private void triggerIceShatterIfOwned(Enemy dead, float x, float y) {
        for (int pi = 0; pi < players.size(); pi++) {
            Player pl = players.get(pi);
            Weapon gm = pl.findWeapon("glacial_maelstrom");
            if (gm instanceof GlacialMaelstrom mael) {
                doIceShatter(dead, x, y, mael.shatterRadius(), mael.shatterDamage(pl), "glacial_maelstrom");
                return;
            }
            Weapon nova = pl.findWeapon("frost_nova");
            if (nova instanceof FrostNova fn && fn.isEvolved()) {
                doIceShatter(dead, x, y, fn.shatterRadius(), fn.shatterDamage(pl), "frost_nova");
                return;
            }
        }
    }

    private void doIceShatter(Enemy dead, float x, float y, float sr, int sDmg, String sourceId) {
        if (iceShatterDepth >= 4) {
            return;
        }
        iceShatterDepth++;
        try {
            particles.ring(x, y, Palette.ARCANE_CYAN, 18, 210f, 4.5f, 0.35f);
            List<Enemy> targets = new ArrayList<>(16);
            queryEnemies(x, y, sr, targets);
            for (int i = 0; i < targets.size(); i++) {
                Enemy near = targets.get(i);
                if (near != dead && near.isAlive()) {
                    hurtEnemy(near, sDmg, 0f, 0f, true, sourceId);
                }
            }
        } finally {
            iceShatterDepth--;
        }
    }

    private void scaleCoopPartnerOnLevelUp(int newLevel) {
        if (player2 == null) {
            return;
        }
        player2.addMaxHp(8);
        player2.addDamageFraction(0.06f);
        if (!player2.weapons().isEmpty()) {
            Weapon primary = player2.weapons().get(0);
            if (!primary.isMaxLevel()) {
                primary.levelUp();
            } else if (!primary.isEvolved()) {
                primary.evolve();
            }
        }
        if (newLevel == 4 && !player2.hasWeapon("frost_nova")) {
            player2.addWeapon(new FrostNova(cfg));
        } else if (newLevel == 7 && !player2.hasWeapon("inferno_meteor")) {
            player2.addWeapon(new InfernoMeteor(cfg));
        }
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
        float mult = meta.goldMultiplier(cfg) * difficulty.goldMultiplier()
                * frenzy.rank().rewardMultiplier() * theme.goldMultiplier() * weatherGoldMultiplier();
        return Math.max(1, Math.round(base * mult));
    }

    /** Advances the simulation by {@code dt} seconds. */
    public void update(float dt) {
        if (isGameOver() || isVictory()) {
            return;
        }
        elapsedTime += dt;
        if (xpElixirTimer > 0f) {
            xpElixirTimer = Math.max(0f, xpElixirTimer - dt);
        }
        shake.setEnabled(settings.screenShake());
        if (bannerTimer > 0f) {
            bannerTimer = Math.max(0f, bannerTimer - dt);
        }
        if (achievementToastTimer > 0f) {
            achievementToastTimer = Math.max(0f, achievementToastTimer - dt);
        }
        if (player.fusionsCrafted() > 0) {
            unlockAchievement(Achievement.LEGEND_FORGER);
        }

        frenzy.update(dt);

        if (!difficulty.isBossRush()) {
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

            goblinTimer -= dt;
            if (goblinTimer <= 0f) {
                goblinTimer = meta.hasCapstone(MetaProgression.MetaStat.GREED, cfg)
                        ? goblinInterval * 0.55f : goblinInterval;
                spawnTreasureGoblin();
            }

            merchantTimer -= dt;
            if (merchantTimer <= 0f) {
                merchantTimer = merchantInterval;
                spawnBlackMarketMerchant();
            }

            updateWeather(dt);
        }

        spawner.update(dt, elapsedTime, this);
        updateEliteCommanderAuras();
        for (int i = 0; i < players.size(); i++) {
            Player pl = players.get(i);
            pl.update(dt, this);
            pl.updateWeapons(dt, this);
        }
        updateCoopState(dt);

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

        followPlayersCamera();
        shake.update(dt, camera, rng);
    }

    private void updateCoopState(float dt) {
        if (player2 == null) {
            return;
        }
        // Downed teammate revival when surviving partner stands inside the golden circle
        if (player.isDead() && !player2.isDead()) {
            if (Vector2.dist(player.x(), player.y(), player2.x(), player2.y()) <= 64f) {
                if (player.advanceCoopRevive(dt)) {
                    sound.play(SoundEffect.LEVEL_UP);
                    particles.ring(player.x(), player.y(), PixelUi.JADE, 22, 200f, 5f, 0.45f);
                    showBanner(I18n.t("banner.coop_revived"), PixelUi.JADE, 2.4f);
                }
            } else {
                player.decayCoopRevive(dt);
            }
        } else if (player2.isDead() && !player.isDead()) {
            if (Vector2.dist(player.x(), player.y(), player2.x(), player2.y()) <= 64f) {
                if (player2.advanceCoopRevive(dt)) {
                    sound.play(SoundEffect.LEVEL_UP);
                    particles.ring(player2.x(), player2.y(), PixelUi.JADE, 22, 200f, 5f, 0.45f);
                    showBanner(I18n.t("banner.coop_revived"), PixelUi.JADE, 2.4f);
                }
            } else {
                player2.decayCoopRevive(dt);
            }
        } else if (!player.isDead() && !player2.isDead()) {
            // Soft screen-tether so neither co-op player can walk off-screen
            float maxDx = camera.width() - 160f;
            float maxDy = camera.height() - 150f;
            float dx = player2.x() - player.x();
            float dy = player2.y() - player.y();
            if (Math.abs(dx) > maxDx) {
                float excess = (Math.abs(dx) - maxDx) * 0.5f * Math.signum(dx);
                player.setPosition(player.x() + excess, player.y());
                player2.setPosition(player2.x() - excess, player2.y());
            }
            if (Math.abs(dy) > maxDy) {
                float excess = (Math.abs(dy) - maxDy) * 0.5f * Math.signum(dy);
                player.setPosition(player.x(), player.y() + excess);
                player2.setPosition(player2.x(), player2.y() - excess);
            }
        }
    }

    private void followPlayersCamera() {
        if (player2 == null) {
            camera.follow(player.x(), player.y(), arenaSize);
            return;
        }
        if (!player.isDead() && !player2.isDead()) {
            camera.follow((player.x() + player2.x()) * 0.5f, (player.y() + player2.y()) * 0.5f, arenaSize);
        } else if (!player.isDead()) {
            camera.follow(player.x(), player.y(), arenaSize);
        } else {
            camera.follow(player2.x(), player2.y(), arenaSize);
        }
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

    /** Spawns a fleeing Golden Treasure Goblin near the player. */
    public TreasureGoblin spawnTreasureGoblin() {
        double a = rng.nextFloat() * Math.PI * 2.0;
        float dist = rng.range(240f, 340f);
        float margin = 140f;
        float gx = Math.max(margin, Math.min(arenaSize - margin, player.x() + (float) Math.cos(a) * dist));
        float gy = Math.max(margin, Math.min(arenaSize - margin, player.y() + (float) Math.sin(a) * dist));
        int hp = Math.round(cfg.i("goblin.hp") * Math.max(1f, spawner.hpMultiplier(elapsedTime) * 0.7f));
        TreasureGoblin gob = new TreasureGoblin(gx, gy, hp, cfg.f("goblin.speed"), cfg.f("goblin.lifetime"));
        spawnEnemy(gob);
        sound.play(SoundEffect.CHEST);
        showBanner(I18n.t("banner.goblin_spawn"), PixelUi.GOLD, 2.8f);
        return gob;
    }

    /** Spawns the timed Black-Market Peddler near the player. */
    public BlackMarketMerchant spawnBlackMarketMerchant() {
        double a = rng.nextFloat() * Math.PI * 2.0;
        float dist = rng.range(220f, 360f);
        float margin = 120f;
        float mx = Math.max(margin, Math.min(arenaSize - margin, player.x() + (float) Math.cos(a) * dist));
        float my = Math.max(margin, Math.min(arenaSize - margin, player.y() + (float) Math.sin(a) * dist));
        BlackMarketMerchant peddler = new BlackMarketMerchant(mx, my, merchantRadius, merchantDuration);
        pickups.add(peddler);
        sound.play(SoundEffect.LEVEL_UP);
        showBanner(I18n.t("banner.merchant_spawn"), PixelUi.AMETHYST, 2.8f);
        return peddler;
    }

    public void openBlackMarket() {
        this.pendingMerchantDeals = MerchantDeal.rollDeals(this);
        sound.play(SoundEffect.CHEST);
    }

    public List<MerchantDeal> consumePendingMerchantDeals() {
        List<MerchantDeal> out = pendingMerchantDeals;
        pendingMerchantDeals = null;
        return out;
    }

    /** Activates an arena weather event immediately (alternating automatically during runs). */
    public void startWeatherEvent(WeatherEvent event) {
        this.activeWeather = event != null ? event : WeatherEvent.NONE;
        this.weatherRemaining = (this.activeWeather == WeatherEvent.NONE) ? 0f : weatherDuration;
        this.weatherMeteorTick = 0.6f;
        if (this.activeWeather != WeatherEvent.NONE) {
            sound.play(SoundEffect.WARNING);
            showBanner(this.activeWeather.title() + " — " + this.activeWeather.summary(),
                    this.activeWeather.accent(), 3.2f);
        }
    }

    private void updateWeather(float dt) {
        if (activeWeather != WeatherEvent.NONE) {
            weatherRemaining -= dt;
            if (activeWeather == WeatherEvent.BLOOD_METEOR_STORM) {
                weatherMeteorTick -= dt;
                if (weatherMeteorTick <= 0f) {
                    weatherMeteorTick = 0.95f;
                    float margin = 90f;
                    float hx = Math.max(margin, Math.min(arenaSize - margin, player.x() + rng.range(-260f, 260f)));
                    float hy = Math.max(margin, Math.min(arenaSize - margin, player.y() + rng.range(-200f, 200f)));
                    groundZones.add(new GroundZone(GroundZone.Kind.RED_HAZARD, hx, hy,
                            78f, 26, 1.0f, "other", true));
                }
            } else if (activeWeather == WeatherEvent.MONSTER_CONVERGENCE) {
                updateMonsterMerges(dt);
            }
            if (weatherRemaining <= 0f) {
                activeWeather = WeatherEvent.NONE;
                weatherRemaining = 0f;
            }
        } else {
            weatherCooldownTimer -= dt;
            if (weatherCooldownTimer <= 0f) {
                weatherCooldownTimer = weatherInterval;
                startWeatherEvent(nextWeather);
                nextWeather = switch (nextWeather) {
                    case GOLDEN_OVERDRIVE -> WeatherEvent.MONSTER_CONVERGENCE;
                    case MONSTER_CONVERGENCE -> WeatherEvent.BLOOD_METEOR_STORM;
                    default -> WeatherEvent.GOLDEN_OVERDRIVE;
                };
            }
        }
    }

    private void updateMonsterMerges(float dt) {
        // Gently pull nearby same-type, same-tier regular monsters toward each other during Convergence
        for (int i = 0; i < enemies.size(); i++) {
            Enemy a = enemies.get(i);
            if (!a.canMerge()) {
                continue;
            }
            for (int j = i + 1; j < enemies.size(); j++) {
                Enemy b = enemies.get(j);
                if (!b.canMerge() || a.type() != b.type() || a.mergeTier() != b.mergeTier()) {
                    continue;
                }
                float dx = b.x() - a.x();
                float dy = b.y() - a.y();
                float d2 = dx * dx + dy * dy;
                if (d2 > 1f && d2 <= 145f * 145f) {
                    float d = (float) Math.sqrt(d2);
                    float pull = 48f * dt;
                    a.nudge((dx / d) * pull, (dy / d) * pull);
                    b.nudge(-(dx / d) * pull, -(dy / d) * pull);
                    break;
                }
            }
        }
        monsterMergeTick -= dt;
        if (monsterMergeTick <= 0f) {
            monsterMergeTick = 0.22f;
            processMonsterMergesNow();
        }
    }

    /** Merges touching same-type, same-tier regular enemies (1->2->3->4); returns merge count. */
    public int processMonsterMergesNow() {
        int merges = 0;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy a = enemies.get(i);
            if (!a.canMerge()) {
                continue;
            }
            for (int j = i + 1; j < enemies.size(); j++) {
                Enemy b = enemies.get(j);
                if (!b.canMerge() || a.type() != b.type() || a.mergeTier() != b.mergeTier()) {
                    continue;
                }
                float mergeDist = (a.radius() + b.radius()) * 1.65f;
                if (Vector2.dist2(a.x(), a.y(), b.x(), b.y()) <= mergeDist * mergeDist) {
                    if (a.absorbMerge(b)) {
                        merges++;
                        Color col = a.mergeTier() >= 4 ? PixelUi.CRIMSON
                                : (a.mergeTier() == 3 ? PixelUi.MYTHIC : PixelUi.AMETHYST);
                        particles.ring(a.x(), a.y(), col, 16, 175f, 4.5f, 0.35f);
                        sound.play(SoundEffect.EVOLVE);
                        if (settings.showDamageNumbers()) {
                            damageNumbers.add(new DamageNumber(a.x(), a.y() - a.radius() - 18f,
                                    I18n.tf("monster.merged", a.mergeTier()), col, true));
                        }
                        break;
                    }
                }
            }
        }
        return merges;
    }

    private void updateEliteCommanderAuras() {
        float auraR2 = eliteAuraRadius * eliteAuraRadius;
        for (int i = 0; i < enemies.size(); i++) {
            enemies.get(i).setCommanderBuffed(false);
        }
        for (int i = 0; i < enemies.size(); i++) {
            Enemy src = enemies.get(i);
            if (!src.isAlive() || !src.isElite()) {
                continue;
            }
            for (int j = 0; j < enemies.size(); j++) {
                Enemy ally = enemies.get(j);
                if (ally != src && ally.isAlive() && !ally.isElite() && !ally.isTreasureGoblin()) {
                    if (Vector2.dist2(src.x(), src.y(), ally.x(), ally.y()) <= auraR2) {
                        ally.setCommanderBuffed(true);
                    }
                }
            }
        }
    }

    public WeatherEvent activeWeather() {
        return activeWeather;
    }

    public float weatherRemainingRatio() {
        return weatherDuration <= 0f ? 0f : Math.max(0f, Math.min(1f, weatherRemaining / weatherDuration));
    }

    public float weatherWeaponSpeedMultiplier() {
        return activeWeather == WeatherEvent.GOLDEN_OVERDRIVE ? 1.50f : 1.0f;
    }

    public float weatherSpawnMultiplier() {
        return activeWeather == WeatherEvent.GOLDEN_OVERDRIVE ? 1.50f : 1.0f;
    }

    public float weatherGoldMultiplier() {
        return activeWeather == WeatherEvent.GOLDEN_OVERDRIVE ? 2.00f : 1.0f;
    }

    public float weatherXpMultiplier() {
        return activeWeather == WeatherEvent.BLOOD_METEOR_STORM ? 1.50f : 1.0f;
    }

    /** Queues a crisp micro hit-stop pause on boss/elite slay or ultimate triggers. */
    public void requestHitStop(float seconds) {
        this.hitStopTimer = Math.max(this.hitStopTimer, seconds);
    }

    /** Advances active hit-stop timer (called by {@link com.arcane.state.PlayingState}). */
    public boolean tickHitStop(float dt) {
        if (hitStopTimer <= 0f || isGameOver() || isVictory()) {
            return false;
        }
        hitStopTimer = Math.max(0f, hitStopTimer - dt);
        return true;
    }

    /**
     * Triggers the equipped wizard class's active [Q] Ultimate for Player 1 if Fury is full.
     *
     * @return true if the ultimate fired
     */
    public boolean triggerClassUltimate() {
        return triggerClassUltimate(player);
    }

    /** Triggers {@code actor}'s class Ultimate if shared Fury is full and {@code actor} is alive. */
    public boolean triggerClassUltimate(Player actor) {
        if (actor == null || actor.isDead() || !frenzy.consumeUltimate()) {
            return false;
        }
        sound.play(SoundEffect.ULTIMATE);
        shake.addTrauma(0.55f);
        requestHitStop(0.035f);

        switch (actor.characterClass()) {
            case ARCANIST -> {
                List<Enemy> targets = new ArrayList<>(24);
                queryEnemies(actor.x(), actor.y(), 380f, targets);
                int dmg = Math.max(60, Math.round(175 * actor.damageMultiplier()));
                for (int i = 0; i < targets.size(); i++) {
                    Enemy e = targets.get(i);
                    float dx = e.x() - actor.x();
                    float dy = e.y() - actor.y();
                    float d = (float) Math.hypot(dx, dy);
                    float kx = d > 1f ? (dx / d) * 290f : 0f;
                    float ky = d > 1f ? (dy / d) * 290f : 0f;
                    hurtEnemy(e, dmg, kx, ky, true, "ultimate", Element.ICE);
                    if (e.isAlive()) {
                        e.applyStatus(new FreezeEffect(3.0f));
                    }
                }
                particles.ring(actor.x(), actor.y(), Palette.ARCANE_CYAN, 36, 380f, 6f, 0.45f);
                particles.ring(actor.x(), actor.y(), Palette.ARCANE_VIOLET, 24, 260f, 5f, 0.45f);
                showBanner(I18n.t("banner.ult.arcanist"), Palette.ARCANE_CYAN, 2.2f);
            }
            case BLADE_DANCER -> {
                actor.activateTempest(3.5f);
                particles.ring(actor.x(), actor.y(), Palette.XP_GREEN, 28, 250f, 5f, 0.4f);
                showBanner(I18n.t("banner.ult.blade"), Palette.XP_GREEN, 2.2f);
            }
            case STORM_CALLER -> {
                List<Enemy> targets = new ArrayList<>(24);
                queryEnemies(actor.x(), actor.y(), 460f, targets);
                int dmg = Math.max(50, Math.round(140 * actor.damageMultiplier()));
                int count = Math.min(12, targets.size());
                for (int i = 0; i < count; i++) {
                    Enemy e = targets.get(i);
                    hurtEnemy(e, dmg, 0f, 0f, true, "ultimate");
                    if (e.isAlive()) {
                        e.applyStatus(new StunEffect(0.8f));
                    }
                    particles.ring(e.x(), e.y(), Palette.GOLD, 12, 160f, 4f, 0.3f);
                }
                particles.ring(actor.x(), actor.y(), Palette.GOLD, 32, 320f, 5.5f, 0.45f);
                showBanner(I18n.t("banner.ult.storm"), Palette.GOLD, 2.2f);
            }
            case SHADOW_REAPER -> {
                List<Enemy> targets = new ArrayList<>(24);
                queryEnemies(actor.x(), actor.y(), 340f, targets);
                int dmg = Math.max(60, Math.round(165 * actor.damageMultiplier()));
                for (int i = 0; i < targets.size(); i++) {
                    Enemy e = targets.get(i);
                    hurtEnemy(e, dmg, 0f, 0f, true, "ultimate");
                }
                actor.heal(Math.max(10, Math.round(actor.maxHp() * 0.15f)));
                particles.ring(actor.x(), actor.y(), PixelUi.AMETHYST, 36, 350f, 6f, 0.45f);
                particles.ring(actor.x(), actor.y(), PixelUi.CRIMSON, 24, 240f, 5f, 0.45f);
                showBanner(I18n.t("banner.ult.reaper"), PixelUi.AMETHYST, 2.2f);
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

    /** Applies damage + knockback to {@code e} (deterministic internal helper; no Crit/Reaction). */
    public void hurtEnemy(Enemy e, int amount, float kx, float ky, boolean big) {
        hurtEnemy(e, amount, kx, ky, big, "other", Element.NONE, false, false);
    }

    /** Applies damage + knockback to {@code e}, attributing dealt damage to {@code sourceWeaponId}. */
    public void hurtEnemy(Enemy e, int amount, float kx, float ky, boolean big, String sourceWeaponId) {
        hurtEnemy(e, amount, kx, ky, big, sourceWeaponId, Element.NONE, false, false);
    }

    /** Applies elemental damage from weapons, rolling Crit & triggering v4.0 Elemental Reactions. */
    public void hurtEnemy(Enemy e, int amount, float kx, float ky, boolean big,
                          String sourceWeaponId, Element element) {
        hurtEnemy(e, amount, kx, ky, big, sourceWeaponId, element, true, false);
    }

    private void hurtEnemy(Enemy e, int amount, float kx, float ky, boolean big,
                           String sourceWeaponId, Element element, boolean allowCrit, boolean inReaction) {
        if (!e.isAlive() || amount <= 0) {
            return;
        }
        boolean crit = false;
        if (allowCrit && rng.nextFloat() < player.effectiveCritChance(frenzy)) {
            crit = true;
            amount = Math.max(1, Math.round(amount * player.critMultiplier()));
        }
        if (!inReaction && element != null && element != Element.NONE) {
            amount = processElementalReactions(e, amount, element, sourceWeaponId);
        }

        int before = e.hp();
        if (kx != 0f || ky != 0f) {
            e.applyKnockback(kx, ky);
        }
        e.takeDamage(amount);
        int dealt = Math.max(0, before - e.hp());
        runStats.recordDamage(sourceWeaponId, dealt);

        if (crit && !inReaction && dealt > 0) {
            if (player.hasPrecisionCapstone()) {
                player.reduceDashCooldown(0.25f);
                frenzy.addFury(3f);
            }
            if (player.hasMasteryCapstone()) {
                int splashDmg = Math.max(1, Math.round(dealt * 0.35f));
                List<Enemy> splashTargets = new ArrayList<>(12);
                queryEnemies(e.x(), e.y(), 65f, splashTargets);
                for (int i = 0; i < splashTargets.size(); i++) {
                    Enemy near = splashTargets.get(i);
                    if (near != e && near.isAlive()) {
                        hurtEnemy(near, splashDmg, 0f, 0f, false, sourceWeaponId, Element.NONE, false, true);
                    }
                }
            }
        }

        if (settings.showDamageNumbers()) {
            Color color = crit ? PixelUi.MYTHIC : (big ? Palette.GOLD : Color.WHITE);
            String label = crit ? (dealt + "!") : Integer.toString(dealt);
            damageNumbers.add(new DamageNumber(e.x(), e.y() - e.radius() - 4f, label, color, big || crit));
        }
    }

    /** Applies projectile damage with directional shield attenuation (no Crit/Reaction). */
    public void hurtEnemyFromProjectile(Enemy e, int amount, float srcX, float srcY, float kx, float ky) {
        hurtEnemyFromProjectile(e, amount, srcX, srcY, kx, ky, "magic_bolt", Element.NONE, false);
    }

    /** Applies projectile damage with weapon attribution (no Crit/Reaction). */
    public void hurtEnemyFromProjectile(Enemy e, int amount, float srcX, float srcY,
                                        float kx, float ky, String sourceWeaponId) {
        hurtEnemyFromProjectile(e, amount, srcX, srcY, kx, ky, sourceWeaponId, Element.NONE, false);
    }

    /** Applies elemental projectile damage with Crit & Elemental Reaction support. */
    public void hurtEnemyFromProjectile(Enemy e, int amount, float srcX, float srcY,
                                        float kx, float ky, String sourceWeaponId, Element element) {
        hurtEnemyFromProjectile(e, amount, srcX, srcY, kx, ky, sourceWeaponId, element, true);
    }

    private void hurtEnemyFromProjectile(Enemy e, int amount, float srcX, float srcY,
                                         float kx, float ky, String sourceWeaponId,
                                         Element element, boolean allowCrit) {
        if (!e.isAlive() || amount <= 0) {
            return;
        }
        boolean crit = false;
        if (allowCrit && rng.nextFloat() < player.effectiveCritChance(frenzy)) {
            crit = true;
            amount = Math.max(1, Math.round(amount * player.critMultiplier()));
        }
        if (allowCrit && element != null && element != Element.NONE) {
            amount = processElementalReactions(e, amount, element, sourceWeaponId);
        }

        int before = e.hp();
        if (kx != 0f || ky != 0f) {
            e.applyKnockback(kx, ky);
        }
        e.takeProjectileDamage(amount, srcX, srcY, this);
        int dealt = Math.max(0, before - e.hp());
        runStats.recordDamage(sourceWeaponId, dealt);

        if (crit && dealt > 0) {
            if (player.hasPrecisionCapstone()) {
                player.reduceDashCooldown(0.25f);
                frenzy.addFury(3f);
            }
            if (player.hasMasteryCapstone()) {
                int splashDmg = Math.max(1, Math.round(dealt * 0.35f));
                List<Enemy> splashTargets = new ArrayList<>(12);
                queryEnemies(e.x(), e.y(), 65f, splashTargets);
                for (int i = 0; i < splashTargets.size(); i++) {
                    Enemy near = splashTargets.get(i);
                    if (near != e && near.isAlive()) {
                        hurtEnemy(near, splashDmg, 0f, 0f, false, sourceWeaponId, Element.NONE, false, true);
                    }
                }
            }
        }

        if (settings.showDamageNumbers()) {
            Color color = crit ? PixelUi.MYTHIC : (dealt < amount ? Palette.TEXT_DIM : Color.WHITE);
            String label = crit ? (dealt + "!") : Integer.toString(dealt);
            damageNumbers.add(new DamageNumber(e.x(), e.y() - e.radius() - 4f, label, color, crit));
        }
    }

    private int processElementalReactions(Enemy target, int amount, Element element, String sourceWeaponId) {
        float rxMult = theme.reactionDamageMultiplier() * meta.reactionDamageMultiplier(cfg)
                * (meta.selectedCharm() == StarterCharm.FROSTHEART_SEAL ? 1.40f : 1f);
        // 1. MELT: Fire + Chill/Freeze OR Ice + Burn -> 2.0x hit damage
        if ((element == Element.FIRE && target.isChilledOrFrozen())
                || (element == Element.ICE && target.isBurning())) {
            int boosted = Math.max(amount + 1, Math.round(amount * meltMult * rxMult));
            particles.burst(target.x(), target.y(), Color.WHITE, 8, 50f, 150f, 2f, 4f, 0.32f, rng);
            if (settings.showDamageNumbers()) {
                damageNumbers.add(new DamageNumber(target.x(), target.y() - target.radius() - 34f,
                        I18n.t("reaction.melt"), PixelUi.MYTHIC, true));
            }
            return boosted;
        }
        // 2. SUPERCONDUCT: Lightning + Chill/Freeze -> AoE stun shockwave
        if (element == Element.LIGHTNING && target.isChilledOrFrozen()) {
            particles.ring(target.x(), target.y(), PixelUi.FROST, 18, 220f, 4.5f, 0.35f);
            int aoEDmg = Math.max(12, Math.round(amount * 0.65f * rxMult));
            List<Enemy> scTargets = new ArrayList<>(16);
            queryEnemies(target.x(), target.y(), superconductRadius, scTargets);
            for (int i = 0; i < scTargets.size(); i++) {
                Enemy near = scTargets.get(i);
                if (near != target && near.isAlive()) {
                    hurtEnemy(near, aoEDmg, 0f, 0f, false, sourceWeaponId, Element.NONE, false, true);
                    if (near.isAlive()) {
                        near.applyStatus(new StunEffect(0.6f));
                    }
                }
            }
            if (settings.showDamageNumbers()) {
                damageNumbers.add(new DamageNumber(target.x(), target.y() - target.radius() - 34f,
                        I18n.t("reaction.superconduct"), PixelUi.FROST, true));
            }
        }
        // 3. OVERLOAD: Lightning + Burn OR Fire + Stun -> Plasma explosion + knockback
        if ((element == Element.LIGHTNING && target.isBurning())
                || (element == Element.FIRE && target.isStunned())) {
            particles.ring(target.x(), target.y(), PixelUi.MYTHIC, 22, 240f, 5f, 0.38f);
            int aoEDmg = Math.max(18, Math.round(amount * 0.85f * rxMult));
            List<Enemy> ovTargets = new ArrayList<>(16);
            queryEnemies(target.x(), target.y(), overloadRadius, ovTargets);
            for (int i = 0; i < ovTargets.size(); i++) {
                Enemy near = ovTargets.get(i);
                if (near.isAlive()) {
                    float dx = near.x() - target.x();
                    float dy = near.y() - target.y();
                    float d = (float) Math.hypot(dx, dy);
                    float kx = d > 1f ? (dx / d) * 210f : 0f;
                    float ky = d > 1f ? (dy / d) * 210f : 0f;
                    hurtEnemy(near, aoEDmg, kx, ky, true, sourceWeaponId, Element.NONE, false, true);
                }
            }
            if (settings.showDamageNumbers()) {
                damageNumbers.add(new DamageNumber(target.x(), target.y() - target.radius() - 34f,
                        I18n.t("reaction.overload"), PixelUi.CRIMSON, true));
            }
        }
        return amount;
    }

    /** Hurts Player 1 if not invulnerable and notifies listeners. */
    public void damagePlayer(int amount) {
        damagePlayer(player, amount);
    }

    /** Hurts {@code target}, automatically triggering Phoenix Revive if lethal and revives remain. */
    public void damagePlayer(Player target, int amount) {
        if (target == null || amount <= 0 || target.isInvulnerable() || target.isDead()) {
            return;
        }
        if (target.consumeAegisShield()) {
            target.grantInvulnerability(0.55f);
            sound.play(SoundEffect.DASH);
            particles.ring(target.x(), target.y(), PixelUi.FROST, 20, 190f, 4.5f, 0.35f);
            if (settings.showDamageNumbers()) {
                damageNumbers.add(new DamageNumber(target.x(), target.y() - 28f,
                        I18n.t("hud.aegis_block"), PixelUi.FROST, true));
            }
            return;
        }
        int before = target.hp();
        target.takeDamage(amount);
        int dealt = Math.max(0, before - target.hp());
        if (target.isDead() && target.tryPhoenixRevive()) {
            sound.play(SoundEffect.ULTIMATE);
            shake.addTrauma(0.6f);
            if (target.hasRevivalCapstone()) {
                target.activatePhoenixWrath(10.0f);
            }
            particles.ring(target.x(), target.y(), PixelUi.MYTHIC, 34, 290f, 6f, 0.5f);
            particles.ring(target.x(), target.y(), PixelUi.GOLD, 24, 210f, 5f, 0.45f);
            List<Enemy> novaTargets = new ArrayList<>(24);
            queryEnemies(target.x(), target.y(), 240f, novaTargets);
            int novaDmg = Math.max(50, Math.round(95 * target.damageMultiplier()));
            for (int i = 0; i < novaTargets.size(); i++) {
                Enemy en = novaTargets.get(i);
                float dx = en.x() - target.x();
                float dy = en.y() - target.y();
                float d = (float) Math.hypot(dx, dy);
                float kx = d > 1f ? (dx / d) * 320f : 0f;
                float ky = d > 1f ? (dy / d) * 320f : 0f;
                hurtEnemy(en, novaDmg, kx, ky, true, "phoenix_revive");
            }
            showBanner(I18n.t("banner.phoenix_revive"), PixelUi.MYTHIC, 2.8f);
            return;
        }
        if (!target.isDead() && target.hasArmorCapstone() && dealt > 0) {
            particles.ring(target.x(), target.y(), PixelUi.FROST, 16, 175f, 4f, 0.3f);
            List<Enemy> thornTargets = new ArrayList<>(16);
            queryEnemies(target.x(), target.y(), 115f, thornTargets);
            int thornDmg = Math.max(25, Math.round(35 * target.damageMultiplier()));
            for (int i = 0; i < thornTargets.size(); i++) {
                Enemy en = thornTargets.get(i);
                float dx = en.x() - target.x();
                float dy = en.y() - target.y();
                float d = (float) Math.hypot(dx, dy);
                float kx = d > 1f ? (dx / d) * 240f : 0f;
                float ky = d > 1f ? (dy / d) * 240f : 0f;
                hurtEnemy(en, thornDmg, kx, ky, true, "other", Element.NONE, false, true);
            }
        }
        if (!target.isDead() && dealt > 0 && meta.selectedCharm() == StarterCharm.FROSTHEART_SEAL) {
            particles.ring(target.x(), target.y(), PixelUi.FROST, 18, 185f, 4.5f, 0.32f);
            List<Enemy> frostTargets = new ArrayList<>(16);
            queryEnemies(target.x(), target.y(), 125f, frostTargets);
            for (int i = 0; i < frostTargets.size(); i++) {
                Enemy en = frostTargets.get(i);
                if (en.isAlive()) {
                    en.applyStatus(new FreezeEffect(1.2f));
                }
            }
        }
        if (settings.showDamageNumbers()) {
            damageNumbers.add(new DamageNumber(target.x(), target.y() - 26f, "-" + dealt, Palette.HP_RED, true));
        }
        particles.burst(target.x(), target.y(), Palette.HP_RED, 12, 60f, 180f, 2f, 4.5f, 0.35f, rng);
        events.publish(new EventBus.PlayerDamagedEvent(dealt, target.hp()));
    }

    /** Awards a mythic Fusion Core pickup to the player's inventory. */
    public void collectFusionCore(float x, float y) {
        player.addFusionCore();
        sound.play(SoundEffect.EVOLVE);
        particles.ring(x, y, PixelUi.MYTHIC, 24, 210f, 5f, 0.45f);
        showBanner(I18n.t("banner.core_found"), PixelUi.MYTHIC, 2.6f);
    }

    /** Intermission reward between Boss Rush waves: clears bullets, drops Core + Chest, grants bonus levels. */
    public void grantBossRushIntermission(int clearedWave) {
        enemyProjectiles.clear();
        float margin = 90f;
        float cx = Math.max(margin, Math.min(arenaSize - margin, player.x() + 72f));
        float sx = Math.max(margin, Math.min(arenaSize - margin, player.x() - 72f));
        pickups.add(new FusionCore(cx, player.y(), fusionCoreRadius));
        pickups.add(new SupplyChest(sx, player.y(), chestRadius, chestGold * 2, chestHeal));
        for (int i = 0; i < players.size(); i++) {
            Player pl = players.get(i);
            if (!pl.isDead()) {
                pl.heal(Math.max(20, Math.round(pl.maxHp() * 0.35f)));
            }
        }
        collectXp(experience.xpToNextLevel() * 2);
        sound.play(SoundEffect.VICTORY);
        showBanner(I18n.tf("banner.boss_rush_clear", clearedWave), PixelUi.GOLD, 3.0f);
    }

    /** Unlocks an {@link Achievement} if not yet earned, triggering a live pixel toast. */
    public void unlockAchievement(Achievement ach) {
        if (meta.unlockAchievement(ach)) {
            sound.play(SoundEffect.EVOLVE);
            achievementToastText = I18n.tf("banner.ach_unlocked", ach.title(), ach.rewardSummary());
            achievementToastTimer = 3.8f;
        }
    }

    /** Returns the closest living player to {@code (x, y)}, or P1 if all are dead. */
    public Player nearestLivingPlayer(float x, float y) {
        if (player2 == null) {
            return player;
        }
        if (player.isDead() && !player2.isDead()) {
            return player2;
        }
        if (player2.isDead() && !player.isDead()) {
            return player;
        }
        float d1 = Vector2.dist2(x, y, player.x(), player.y());
        float d2 = Vector2.dist2(x, y, player2.x(), player2.y());
        return d2 < d1 ? player2 : player;
    }

    public boolean hasLivingPlayer() {
        for (int i = 0; i < players.size(); i++) {
            if (!players.get(i).isDead()) {
                return true;
            }
        }
        return false;
    }

    /** Adds XP from a collected gem (scaled by Frenzy, Arena perk & Weather) and publishes LevelUpEvents. */
    public void collectXp(int amount) {
        sound.play(SoundEffect.GEM);
        float xpMult = frenzy.rank().rewardMultiplier() * theme.xpMultiplier() * weatherXpMultiplier()
                * meta.xpMultiplier(cfg) * (xpElixirTimer > 0f ? 1.5f : 1f);
        int scaled = amount > 0 ? Math.max(1, Math.round(amount * xpMult)) : 0;
        int gained = experience.addXp(scaled);
        for (int i = 0; i < gained; i++) {
            events.publish(new EventBus.LevelUpEvent(experience.level()));
        }
    }

    public int freeRerollsRemaining() {
        return freeRerollsRemaining;
    }

    public boolean consumeFreeReroll() {
        if (freeRerollsRemaining <= 0) {
            return false;
        }
        freeRerollsRemaining--;
        return true;
    }

    public float merchantDiscount() {
        return merchantDiscount;
    }

    public float chestGoldMultiplier() {
        return meta.selectedCharm() == StarterCharm.GOLDEN_DICE ? 1.30f : 1f;
    }

    public float xpElixirTimer() {
        return xpElixirTimer;
    }

    public java.util.Set<RunConsumable> activeConsumables() {
        return java.util.Collections.unmodifiableSet(activeConsumables);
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
            case "astral_oblivion" -> new AstralOblivion(cfg);
            case "glacial_maelstrom" -> new GlacialMaelstrom(cfg);
            case "solar_eclipse" -> new SolarEclipse(cfg);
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
        if (!hasLivingPlayer()) {
            return false;
        }
        if (difficulty.isBossRush()) {
            return spawner.isBossRushComplete();
        }
        return !difficulty.isEndless() && elapsedTime >= winTime && bossDefeated;
    }

    public boolean isGameOver() {
        return !hasLivingPlayer();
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

    public Player player2() {
        return player2;
    }

    public List<Player> players() {
        return players;
    }

    public boolean isCoop() {
        return player2 != null;
    }

    public MetaProgression meta() {
        return meta;
    }

    public GameSettings settings() {
        return settings;
    }

    public RunStats runStats() {
        return runStats;
    }

    public String achievementToastText() {
        return achievementToastText;
    }

    public float achievementToastTimer() {
        return achievementToastTimer;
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
