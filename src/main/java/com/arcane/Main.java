package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.Game;
import com.arcane.core.GameConfig;
import com.arcane.core.GameLoop;
import com.arcane.core.InputHandler;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.BlackMarketMerchant;
import com.arcane.entity.CursedAltar;
import com.arcane.entity.FusionCore;
import com.arcane.entity.GroundZone;
import com.arcane.entity.MagnetOrb;
import com.arcane.entity.Player;
import com.arcane.entity.SupplyChest;
import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.CrimsonLich;
import com.arcane.entity.enemy.EliteAffix;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.entity.status.BurnEffect;
import com.arcane.entity.status.FreezeEffect;
import com.arcane.entity.status.SlowEffect;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.Palette;
import com.arcane.render.SwingGraphicsRenderer;
import com.arcane.state.PlayingState;
import com.arcane.system.Achievement;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MerchantDeal;
import com.arcane.system.MetaProgression;
import com.arcane.system.SaveManager;
import com.arcane.system.ScoreManager;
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

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Entry point supporting interactive Swing play and deterministic QA screenshot capture. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length >= 2 && "--capture-evidence".equals(args[0])) {
            captureEvidence(Paths.get(args[1]));
            return;
        }
        if (args.length >= 1 && "--bench".equals(args[0])) {
            runBenchmark();
            return;
        }
        GameConfig cfg = GameConfig.loadDefault();
        ScoreManager scores = new ScoreManager();
        MetaProgression meta = new MetaProgression();
        SaveManager saves = new SaveManager();
        SoundManager sound = SoundManager.createEnabled();
        GameSettings settings = new GameSettings();
        InputHandler input = new InputHandler();
        Game game = new Game(cfg, scores, meta, saves, sound, settings, input, new SwingGraphicsRenderer());
        SwingUtilities.invokeLater(() -> new GameLoop(game).start());
    }

    private static void captureEvidence(Path outDir) throws IOException {
        Files.createDirectories(outDir);
        GameConfig cfg = GameConfig.loadDefault();
        Path tempScores = Files.createTempFile("arcane-evidence-scores", ".properties");
        Path tempMeta = Files.createTempFile("arcane-evidence-meta", ".properties");
        Path tempSave = Files.createTempFile("arcane-evidence-save", ".properties");
        try {
            ScoreManager scores = new ScoreManager(tempScores);
            scores.recordRun(185.0f, 142, 7, false);
            MetaProgression meta = new MetaProgression(tempMeta);
            meta.addGold(320);
            meta.buyUpgrade(MetaProgression.MetaStat.VITALITY, cfg);
            meta.buyUpgrade(MetaProgression.MetaStat.MASTERY, cfg);
            meta.buyUpgrade(MetaProgression.MetaStat.REVIVAL, cfg);
            meta.buyUpgrade(MetaProgression.MetaStat.ARMOR, cfg);
            meta.unlockAchievement(Achievement.FIRST_BLOOD);
            meta.unlockAchievement(Achievement.LICH_SLAYER);
            meta.unlockAchievement(Achievement.LEGEND_FORGER);
            for (int k = 0; k < 48; k++) meta.recordEnemyKill(EnemyType.SLIME);
            for (int k = 0; k < 32; k++) meta.recordEnemyKill(EnemyType.BAT);
            for (int k = 0; k < 14; k++) meta.recordEnemyKill(EnemyType.SHADOW_CHARGER);
            for (int k = 0; k < 9; k++) meta.recordEnemyKill(EnemyType.SKULL_MAGE);
            meta.recordEnemyKill(EnemyType.CRIMSON_LICH);
            meta.recordEnemyKill(EnemyType.BOSS_GOLEM);
            SaveManager saves = new SaveManager(tempSave);

            InputHandler input = new InputHandler();
            Game game = new Game(cfg, scores, meta, saves, SoundManager.disabled(),
                    GameSettings.inMemory(), input, new SwingGraphicsRenderer());

            // Seed a dummy snapshot temporarily so Menu shows Continue Run button too
            PlayingState dummy = game.startNewRun(1L);
            saves.save(dummy.world().createSnapshot());
            game.showMenu();

            // 1. Menu screen (v3.0 Pixel-Art UI with 4 Classes, Skin, Co-op, Bestiary, Achievements, Settings)
            for (int i = 0; i < 40; i++) {
                game.update(1f / 60f);
            }
            saveShot(game, outDir.resolve("menu.png"));

            // 2. Shop screens (v4.1 Grand Arcane Emporium — all 4 tabs!)
            meta.addGold(900);
            meta.buyConsumable(com.arcane.system.RunConsumable.FURY_DRAUGHT, cfg);
            meta.buyConsumable(com.arcane.system.RunConsumable.AEGIS_TALISMAN, cfg);
            meta.buyOrToggleCharm(com.arcane.system.StarterCharm.VAMPIRIC_FANG, cfg);

            com.arcane.state.ShopState shopState = new com.arcane.state.ShopState(game);
            game.states().setState(shopState);
            shopState.setActiveTab(com.arcane.state.ShopState.Tab.BLESSINGS);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("shop.png"));

            shopState.setActiveTab(com.arcane.state.ShopState.Tab.CONSUMABLES);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("shop_consumables.png"));

            shopState.setActiveTab(com.arcane.state.ShopState.Tab.CHARMS);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("shop_charms.png"));

            shopState.setActiveTab(com.arcane.state.ShopState.Tab.UNLOCKS);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("shop_unlocks.png"));

            // 2b. New v3.0 Screens: Settings, Bestiary, Achievements
            game.showSettings(null);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("settings.png"));

            game.showBestiary();
            for (int i = 0; i < 10; i++) game.update(1f / 60f);
            saveShot(game, outDir.resolve("bestiary.png"));

            game.showAchievements();
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("achievements.png"));

            // 3. Playing screen (Arcanist in Obsidian Sanctum with Dash afterimages)
            PlayingState play = game.startNewRun(2026L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM);
            World world = play.world();
            Player player = world.player();
            player.addWeapon(new OrbitBlades(cfg));
            player.addWeapon(new ChainLightning(cfg));
            world.setElapsedTime(65f);
            for (int i = 0; i < 16; i++) {
                double a = (i / 16.0) * Math.PI * 2.0;
                float dist = 160f + (i % 3) * 65f;
                EnemyType type = (i % 4 == 0) ? EnemyType.BAT : EnemyType.SLIME;
                Enemy e = world.enemyFactory().create(type,
                        player.x() + (float) Math.cos(a) * dist,
                        player.y() + (float) Math.sin(a) * dist, 1.15f);
                world.spawnEnemy(e);
            }
            input.setDown(KeyEvent.VK_D, true);
            for (int i = 0; i < 82; i++) {
                game.update(1f / 60f);
            }
            input.setDown(KeyEvent.VK_SPACE, true);
            for (int i = 0; i < 8; i++) {
                game.update(1f / 60f);
            }
            input.setDown(KeyEvent.VK_SPACE, false);
            input.setDown(KeyEvent.VK_D, false);
            saveShot(game, outDir.resolve("playing.png"));

            // 4. Paused screen
            game.showPaused(play);
            saveShot(game, outDir.resolve("paused.png"));
            game.resume(play);

            // 5. LevelUp screen (featuring Mythic Weapon Fusion card + 2 other cards)
            MagicBolt mb = (MagicBolt) player.findWeapon("magic_bolt");
            mb.setStateForRestore(5, true);
            ChainLightning cl = (ChainLightning) player.findWeapon("chain_lightning");
            cl.setStateForRestore(5, true);
            player.addFusionCore();
            world.collectXp(world.experience().xpToNextLevel());
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("levelup.png"));
            input.setDown(KeyEvent.VK_1, true);
            game.update(1f / 60f);
            input.setDown(KeyEvent.VK_1, false);

            // 6. Boss Golem encounter screen
            world.setElapsedTime(182f);
            BossGolem boss = (BossGolem) world.enemyFactory().create(
                    EnemyType.BOSS_GOLEM, player.x() + 210f, player.y() + 40f, 1.45f);
            world.spawnBoss(boss);
            world.spawnEnemy(world.enemyFactory().create(
                    EnemyType.SKULL_MAGE, player.x() - 220f, player.y() - 90f, 1.45f));
            for (int i = 0; i < 75; i++) {
                game.update(1f / 60f);
            }
            saveShot(game, outDir.resolve("boss.png"));

            // 7. Victory screen
            world.setElapsedTime(301f);
            boss.takeDamage(999999);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("victory.png"));

            // 8. Frozen Crypt showcase (Blade Dancer + Evolved Void Ray + SupplyChest + MagnetOrb + Statuses)
            PlayingState crypt = game.startNewRun(909L, CharacterClass.BLADE_DANCER, ArenaTheme.FROZEN_CRYPT);
            World cw = crypt.world();
            Player cp = cw.player();
            cp.findWeapon("orbit_blades").evolve();
            var ray = new com.arcane.weapon.MagicBolt(cfg);
            ray.evolve();
            cp.addWeapon(ray);
            cw.addPickup(new SupplyChest(cp.x() + 185f, cp.y() - 65f, 18f, 25, 25));
            cw.addPickup(new MagnetOrb(cp.x() - 160f, cp.y() + 85f, 12f));
            for (int i = 0; i < 12; i++) {
                double a = (i / 12.0) * Math.PI * 2.0;
                Enemy e = cw.enemyFactory().create(i % 2 == 0 ? EnemyType.SLIME : EnemyType.BAT,
                        cp.x() + (float) Math.cos(a) * 190f,
                        cp.y() + (float) Math.sin(a) * 190f, 1.2f);
                if (i % 2 == 0) {
                    e.applyStatus(new BurnEffect(3f, 0.5f, 3));
                } else {
                    e.applyStatus(new SlowEffect(2f, 0.6f));
                }
                cw.spawnEnemy(e);
            }
            for (int i = 0; i < 20; i++) {
                game.update(1f / 60f);
            }
            saveShot(game, outDir.resolve("frozen_crypt.png"));

            // 9. v2.0 Crimson Eclipse chaos showcase (RunicChakram + InfernoMeteor + FrostNova + Altar + Lich + Elites)
            PlayingState chaos = game.startNewRun(2028L, CharacterClass.STORM_CALLER,
                    ArenaTheme.EMBER_RUINS, DifficultyMode.NIGHTMARE);
            World v2 = chaos.world();
            Player vp = v2.player();
            vp.addWeapon(new RunicChakram(cfg));
            vp.addWeapon(new InfernoMeteor(cfg));
            vp.addWeapon(new FrostNova(cfg));
            v2.setElapsedTime(115f);
            v2.addRunGold(45);
            for (int k = 0; k < 56; k++) {
                v2.frenzy().onKill(k % 15 == 0);
            }
            CrimsonLich lich = (CrimsonLich) v2.enemyFactory().create(
                    EnemyType.CRIMSON_LICH, vp.x() + 240f, vp.y() - 75f, 1.35f, 1.15f, 1.25f);
            v2.spawnMiniBoss(lich);
            Enemy eliteCharger = v2.enemyFactory().create(
                    EnemyType.SHADOW_CHARGER, vp.x() - 210f, vp.y() + 60f, 1.35f);
            eliteCharger.makeElite(3.5f, 1.2f);
            v2.spawnEnemy(eliteCharger);
            v2.spawnEnemy(v2.enemyFactory().create(EnemyType.IRON_SENTINEL, vp.x() - 160f, vp.y() - 110f, 1.35f));
            v2.spawnEnemy(v2.enemyFactory().create(EnemyType.VOLATILE_WISP, vp.x() + 145f, vp.y() + 120f, 1.35f));
            v2.addGroundZone(new GroundZone(GroundZone.Kind.LAVA_POOL, vp.x() + 140f, vp.y() + 100f, 58f, 6, 4.0f));
            v2.addGroundZone(new GroundZone(GroundZone.Kind.RED_HAZARD, vp.x() - 180f, vp.y() - 90f, 68f, 22, 0.55f));
            v2.addAltar(new CursedAltar(vp.x() - 250f, vp.y() + 140f, 68f, 3.0f, 40));
            for (int i = 0; i < 18; i++) {
                game.update(1f / 60f);
            }
            saveShot(game, outDir.resolve("v2_chaos.png"));

            // 9b. v3.0 2P Co-op + Legendary Fusion + Elite Affix + FusionCore + Boss Rush showcase
            PlayingState coopPlay = game.startNewRun(3030L, CharacterClass.ARCANIST,
                    ArenaTheme.OBSIDIAN_SANCTUM, DifficultyMode.BOSS_RUSH, true);
            World cw3 = coopPlay.world();
            Player p1 = cw3.player();
            p1.addWeapon(new AstralOblivion(cfg));
            p1.addWeapon(new GlacialMaelstrom(cfg));
            p1.addFusionCore();
            cw3.spawner().spawnBossRushWave(2, 45f, cw3);
            Enemy affixedElite = cw3.enemyFactory().create(EnemyType.IRON_SENTINEL, p1.x() - 180f, p1.y() - 60f, 1.4f);
            affixedElite.makeElite(3.8f, 1.25f, EliteAffix.VAMPIRIC);
            cw3.spawnEnemy(affixedElite);
            cw3.addPickup(new FusionCore(p1.x() + 145f, p1.y() + 75f, 14f));
            for (int i = 0; i < 24; i++) {
                game.update(1f / 60f);
            }
            saveShot(game, outDir.resolve("coop_fusion.png"));

            // 9c. v4.0 Arcane Cataclysm showcase (Golden Overdrive Weather + Treasure Goblin + Black Market + Elemental Reactions)
            PlayingState cataclysm = game.startNewRun(4040L, CharacterClass.STORM_CALLER,
                    ArenaTheme.OBSIDIAN_SANCTUM, DifficultyMode.STANDARD, false);
            World v4 = cataclysm.world();
            v4.addRunGold(85);
            v4.startWeatherEvent(WeatherEvent.GOLDEN_OVERDRIVE);
            v4.spawnTreasureGoblin();
            v4.spawnBlackMarketMerchant();
            Enemy aurElite = v4.enemyFactory().create(EnemyType.SHADOW_CHARGER,
                    v4.player().x() - 170f, v4.player().y() + 45f, 1.5f);
            aurElite.makeElite(4.0f, 1.25f, EliteAffix.EXPLOSIVE);
            v4.spawnEnemy(aurElite);
            Enemy foil = v4.enemyFactory().create(EnemyType.IRON_SENTINEL,
                    v4.player().x() - 110f, v4.player().y() + 75f, 1.5f);
            v4.spawnEnemy(foil);
            foil.applyStatus(new FreezeEffect(3f));
            v4.hurtEnemy(foil, 38, 0f, 0f, true, "inferno_meteor", Element.FIRE);
            for (int i = 0; i < 16; i++) {
                game.update(1f / 60f);
            }
            saveShot(game, outDir.resolve("v4_cataclysm.png"));

            // 9d. v4.0 Black-Market Merchant screen
            game.showMerchant(cataclysm, MerchantDeal.rollDeals(v4));
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("merchant.png"));

            // 10. Game Over screen
            PlayingState losing = game.startNewRun(77L);
            losing.world().setElapsedTime(142f);
            losing.world().runStats().recordDamage("astral_oblivion", 18420);
            losing.world().runStats().recordDamage("frost_nova", 7310);
            losing.world().runStats().recordDamage("ultimate", 4120);
            losing.world().player().addRevive(-losing.world().player().revivesRemaining());
            losing.world().damagePlayer(losing.world().player().maxHp() + 999);
            game.update(1f / 60f);
            saveShot(game, outDir.resolve("gameover.png"));
        } finally {
            Files.deleteIfExists(tempScores);
            Files.deleteIfExists(tempMeta);
            Files.deleteIfExists(tempSave);
        }
    }

    private static void saveShot(Game game, Path file) throws IOException {
        BufferedImage img = new BufferedImage(game.width(), game.height(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        GameLoop.enableQualityHints(g);
        game.render(g);
        g.dispose();
        ImageIO.write(img, "png", file.toFile());
    }

    private static void runBenchmark() {
        GameConfig cfg = GameConfig.loadDefault();
        Game game = new Game(cfg, new ScoreManager(Paths.get(System.getProperty("java.io.tmpdir"), "bench-scores.prop")),
                MetaProgression.inMemory(), SaveManager.inMemory(), SoundManager.disabled(), new InputHandler());
        PlayingState play = game.startNewRun(42L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM);
        World w = play.world();
        Player p = w.player();
        p.addWeapon(new OrbitBlades(cfg));
        p.addWeapon(new ChainLightning(cfg));
        p.addWeapon(new RunicChakram(cfg));
        w.setElapsedTime(185f);

        for (int i = 0; i < 220; i++) {
            double a = (i / 220.0) * Math.PI * 2.0;
            float dist = 120f + (i % 7) * 65f;
            EnemyType t = switch (i % 6) {
                case 0 -> EnemyType.SKULL_MAGE;
                case 1 -> EnemyType.SHADOW_CHARGER;
                case 2 -> EnemyType.IRON_SENTINEL;
                case 3 -> EnemyType.VOLATILE_WISP;
                case 4 -> EnemyType.BAT;
                default -> EnemyType.SLIME;
            };
            w.spawnEnemy(w.enemyFactory().create(t, p.x() + (float) Math.cos(a) * dist,
                    p.y() + (float) Math.sin(a) * dist, 1.4f));
        }
        w.addGroundZone(new GroundZone(GroundZone.Kind.LAVA_POOL, p.x() + 140f, p.y(), 60f, 5, 5f));
        w.addGroundZone(new GroundZone(GroundZone.Kind.RED_HAZARD, p.x() - 180f, p.y(), 68f, 20, 4f));
        for (int i = 0; i < 100; i++) {
            double a = (i / 100.0) * Math.PI * 2.0;
            w.addXpGem(new com.arcane.entity.XpGem(p.x() + (float) Math.cos(a) * 260f,
                    p.y() + (float) Math.sin(a) * 260f, 6f, 1, 420f, i));
        }
        w.particles().burst(p.x(), p.y(), com.arcane.fx.Palette.ARCANE_CYAN, 400, 40f, 220f, 2f, 5f, 3f, w.rng());

        BufferedImage surface = com.arcane.fx.Images.createTranslucent(game.width(), game.height());
        Graphics2D g = surface.createGraphics();
        GameLoop.enableQualityHints(g);

        // Warmup 30 frames (fills SpriteCache / GlowCache / JIT)
        for (int i = 0; i < 30; i++) {
            game.update(1f / 60f);
            game.render(g);
        }

        int frames = 120;
        long tUpdate = 0;
        long tWorld = 0;
        long tHud = 0;
        long tVignette = 0;
        com.arcane.fx.ArenaRenderer vigProbe = new com.arcane.fx.ArenaRenderer();
        vigProbe.renderVignette(g, game.width(), game.height()); // warmup
        for (int i = 0; i < frames; i++) {
            long s0 = System.nanoTime();
            game.update(1f / 60f);
            long s1 = System.nanoTime();
            game.renderer().renderWorld(w, g);
            long s2 = System.nanoTime();
            game.renderer().renderHud(w, game.width(), game.height(), 60, true, g);
            long s3 = System.nanoTime();
            vigProbe.renderVignette(g, game.width(), game.height());
            long s4 = System.nanoTime();
            tUpdate += (s1 - s0);
            tWorld += (s2 - s1);
            tHud += (s3 - s2);
            tVignette += (s4 - s3);
        }
        g.dispose();

        double msUpd = (tUpdate / 1_000_000.0) / frames;
        double msWorld = (tWorld / 1_000_000.0) / frames;
        double msHud = (tHud / 1_000_000.0) / frames;
        double msVig = (tVignette / 1_000_000.0) / frames;
        double avgMs = msUpd + msWorld + msHud;
        System.out.printf(java.util.Locale.ROOT,
                "BENCH: total=%.2f ms (%.1f FPS) | update=%.2f | world=%.2f (vignette=%.2f) | hud=%.2f%n",
                avgMs, 1000.0 / avgMs, msUpd, msWorld, msVig, msHud);
    }
}
