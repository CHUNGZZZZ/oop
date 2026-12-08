package com.arcane.core;

import com.arcane.audio.SoundManager;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;
import com.arcane.render.GameRenderer;
import com.arcane.render.SwingGraphicsRenderer;
import com.arcane.state.AchievementsState;
import com.arcane.state.BestiaryState;
import com.arcane.state.GameOverState;
import com.arcane.state.GameState;
import com.arcane.state.LevelUpState;
import com.arcane.state.MenuState;
import com.arcane.state.MerchantState;
import com.arcane.state.PausedState;
import com.arcane.state.PlayingState;
import com.arcane.state.SettingsState;
import com.arcane.state.ShopState;
import com.arcane.state.StateManager;
import com.arcane.state.VictoryState;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.I18n;
import com.arcane.system.MerchantDeal;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunSnapshot;
import com.arcane.system.SaveManager;
import com.arcane.system.ScoreManager;
import com.arcane.upgrade.Upgrade;
import com.arcane.upgrade.UpgradePool;

import java.awt.Graphics2D;
import java.util.List;

/**
 * Top-level game coordinator owning configuration, score storage,
 * meta-progression, Memento saves, procedural audio, Bridge renderer, and states.
 */
public final class Game {
    private final GameConfig cfg;
    private final ScoreManager scores;
    private final MetaProgression meta;
    private final SaveManager saves;
    private final SoundManager sound;
    private final GameSettings settings;
    private final InputHandler input;
    private final GameRenderer renderer;
    private final StateManager states = new StateManager();
    private final UpgradePool upgradePool;
    private final int width;
    private final int height;
    private int fps = 60;

    /** Backwards-compatible constructor using in-memory meta/save and silent audio. */
    public Game(GameConfig cfg, ScoreManager scores, InputHandler input) {
        this(cfg, scores, MetaProgression.inMemory(), SaveManager.inMemory(),
                SoundManager.disabled(), input);
    }

    /** Full constructor wiring persistent storage, procedural audio, and Bridge renderer. */
    public Game(GameConfig cfg, ScoreManager scores, MetaProgression meta,
                SaveManager saves, SoundManager sound, InputHandler input) {
        this(cfg, scores, meta, saves, sound, GameSettings.inMemory(), input, new SwingGraphicsRenderer());
    }

    public Game(GameConfig cfg, ScoreManager scores, MetaProgression meta,
                SaveManager saves, SoundManager sound, InputHandler input, GameRenderer renderer) {
        this(cfg, scores, meta, saves, sound, GameSettings.inMemory(), input, renderer);
    }

    public Game(GameConfig cfg, ScoreManager scores, MetaProgression meta,
                SaveManager saves, SoundManager sound, GameSettings settings,
                InputHandler input, GameRenderer renderer) {
        this.cfg = cfg;
        this.scores = scores;
        this.meta = meta;
        this.saves = saves;
        this.sound = sound;
        this.settings = settings != null ? settings : GameSettings.inMemory();
        this.input = input;
        this.renderer = renderer;
        this.upgradePool = new UpgradePool(cfg);
        this.width = cfg.i("window.width");
        this.height = cfg.i("window.height");
        this.sound.setSfxVolume(this.settings.sfxVolume());
        this.sound.setBgmVolume(this.settings.bgmVolume());
        I18n.setLanguage(meta.selectedLanguage());
        this.states.setState(new MenuState(this));
    }

    /** Starts a fresh run using the selected class/theme/difficulty/co-op from {@link MetaProgression}. */
    public PlayingState startNewRun(long seed) {
        return startNewRun(seed, meta.selectedClass(), meta.selectedTheme(),
                meta.selectedDifficulty(), meta.isCoopEnabled());
    }

    /** Starts a fresh run with an explicit class and arena theme (inheriting selected difficulty). */
    public PlayingState startNewRun(long seed, CharacterClass cls, ArenaTheme theme) {
        return startNewRun(seed, cls, theme, meta.selectedDifficulty(), meta.isCoopEnabled());
    }

    /** Starts a fresh run with explicit class, arena theme, and difficulty mode. */
    public PlayingState startNewRun(long seed, CharacterClass cls, ArenaTheme theme, DifficultyMode difficulty) {
        return startNewRun(seed, cls, theme, difficulty, meta.isCoopEnabled());
    }

    /** Starts a fresh run with explicit class, theme, difficulty, and Solo/2P Co-op toggle. */
    public PlayingState startNewRun(long seed, CharacterClass cls, ArenaTheme theme,
                                    DifficultyMode difficulty, boolean coop) {
        World world = new World(cfg, seed, cls, theme, difficulty, meta, sound, settings, coop);
        PlayingState playing = new PlayingState(this, world);
        states.setState(playing);
        return playing;
    }

    /** Resumes a previously saved {@link RunSnapshot} if present. */
    public PlayingState continueSavedRun() {
        RunSnapshot snap = saves.load();
        if (snap == null) {
            return null;
        }
        saves.clear();
        World world = new World(cfg, snap.seed(), snap.characterClass(), snap.arenaTheme(),
                snap.difficulty(), meta, sound, settings, false);
        world.restoreSnapshot(snap);
        PlayingState playing = new PlayingState(this, world);
        states.setState(playing);
        return playing;
    }

    public void showMenu() {
        sound.setBgm(SoundManager.BgmTrack.NONE);
        states.setState(new MenuState(this));
    }

    public void showShop() {
        sound.setBgm(SoundManager.BgmTrack.NONE);
        states.setState(new ShopState(this));
    }

    public void showSettings(GameState returnTo) {
        states.setState(new SettingsState(this, returnTo));
    }

    public void showBestiary() {
        sound.setBgm(SoundManager.BgmTrack.NONE);
        states.setState(new BestiaryState(this));
    }

    public void showAchievements() {
        sound.setBgm(SoundManager.BgmTrack.NONE);
        states.setState(new AchievementsState(this));
    }

    public void showPaused(PlayingState playing) {
        states.setState(new PausedState(this, playing));
    }

    public void showLevelUp(PlayingState playing, List<Upgrade> choices) {
        states.setState(new LevelUpState(this, playing, choices));
    }

    public void showMerchant(PlayingState playing, List<MerchantDeal> deals) {
        states.setState(new MerchantState(this, playing, deals));
    }

    /** Wipes all saved progress (Gold, Shop ranks, Classes, Skins, Bestiary, High Scores & Saves). */
    public void resetAllProgress() {
        meta.resetAll();
        scores.resetAll();
        saves.clear();
    }

    public void resume(PlayingState playing) {
        states.setState(playing);
    }

    public void showGameOver(World world, boolean newBest) {
        sound.setBgm(SoundManager.BgmTrack.NONE);
        states.setState(new GameOverState(this, world, newBest));
    }

    public void showVictory(World world, boolean newBest) {
        sound.setBgm(SoundManager.BgmTrack.NONE);
        states.setState(new VictoryState(this, world, newBest));
    }

    public void update(float dt) {
        states.update(dt);
        input.endFrame();
    }

    public void render(Graphics2D g) {
        states.render(g);
    }

    public void setFps(int fps) {
        this.fps = fps;
    }

    public int fps() {
        return fps;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public GameConfig config() {
        return cfg;
    }

    public ScoreManager scores() {
        return scores;
    }

    public MetaProgression meta() {
        return meta;
    }

    public SaveManager saves() {
        return saves;
    }

    public SoundManager sound() {
        return sound;
    }

    public GameSettings settings() {
        return settings;
    }

    public InputHandler input() {
        return input;
    }

    public GameRenderer renderer() {
        return renderer;
    }

    public UpgradePool upgradePool() {
        return upgradePool;
    }

    public StateManager states() {
        return states;
    }
}
