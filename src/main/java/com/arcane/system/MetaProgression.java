package com.arcane.system;

import com.arcane.core.GameConfig;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Persistent meta-progression store managing Gold, permanent Arcane Shop stat
 * upgrades, unlocked {@link ArenaTheme}s, and preferred {@link CharacterClass}.
 */
public final class MetaProgression {
    /** Permanent passive stats purchasable in the Arcane Shop. */
    public enum MetaStat {
        VITALITY("Arcane Vitality", "+15 Max HP per rank", "meta.vitality"),
        HASTE("Windstride", "+5% Move Speed per rank", "meta.haste"),
        MASTERY("Spell Mastery", "+8% All Damage per rank", "meta.mastery"),
        GREED("Scholar's Greed", "+20% Gold Earned per rank", "meta.greed");

        private final String displayName;
        private final String summary;
        private final String configPrefix;

        MetaStat(String displayName, String summary, String configPrefix) {
            this.displayName = displayName;
            this.summary = summary;
            this.configPrefix = configPrefix;
        }

        public String displayName() {
            return I18n.t(configPrefix + ".name");
        }

        public String summary() {
            return I18n.t(configPrefix + ".summary");
        }

        public String configPrefix() {
            return configPrefix;
        }
    }

    private final Path file;
    private int gold;
    private final Map<MetaStat, Integer> levels = new EnumMap<>(MetaStat.class);
    private final Set<ArenaTheme> unlockedThemes = EnumSet.of(ArenaTheme.OBSIDIAN_SANCTUM);
    private ArenaTheme selectedTheme = ArenaTheme.OBSIDIAN_SANCTUM;
    private CharacterClass selectedClass = CharacterClass.ARCANIST;
    private DifficultyMode selectedDifficulty = DifficultyMode.STANDARD;
    private Language selectedLanguage;

    /** Creates an empty in-memory progression store (zero disk I/O for tests). */
    public static MetaProgression inMemory() {
        return new MetaProgression(null);
    }

    /** Uses the default user-home meta progression file. */
    public MetaProgression() {
        this(Paths.get(System.getProperty("user.home"), ".arcane-survivors-meta.properties"));
    }

    /** Uses an explicit file path (injectable for deterministic persistence tests). */
    public MetaProgression(Path file) {
        this.file = file;
        this.selectedLanguage = (file != null) ? Language.VI : Language.EN;
        for (MetaStat stat : MetaStat.values()) {
            levels.put(stat, 0);
        }
        load();
    }

    public void load() {
        if (file == null || !Files.exists(file)) {
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
            gold = Math.max(0, Integer.parseInt(p.getProperty("gold", "0")));
            for (MetaStat stat : MetaStat.values()) {
                int lv = Math.max(0, Integer.parseInt(p.getProperty("stat." + stat.name(), "0")));
                levels.put(stat, lv);
            }
            unlockedThemes.clear();
            unlockedThemes.add(ArenaTheme.OBSIDIAN_SANCTUM);
            for (ArenaTheme theme : ArenaTheme.values()) {
                if (Boolean.parseBoolean(p.getProperty("theme." + theme.name(), "false"))) {
                    unlockedThemes.add(theme);
                }
            }
            try {
                ArenaTheme savedTheme = ArenaTheme.valueOf(p.getProperty("selectedTheme", ArenaTheme.OBSIDIAN_SANCTUM.name()));
                selectedTheme = unlockedThemes.contains(savedTheme) ? savedTheme : ArenaTheme.OBSIDIAN_SANCTUM;
            } catch (IllegalArgumentException ignored) {
                selectedTheme = ArenaTheme.OBSIDIAN_SANCTUM;
            }
            try {
                selectedClass = CharacterClass.valueOf(p.getProperty("selectedClass", CharacterClass.ARCANIST.name()));
            } catch (IllegalArgumentException ignored) {
                selectedClass = CharacterClass.ARCANIST;
            }
            try {
                selectedDifficulty = DifficultyMode.valueOf(
                        p.getProperty("selectedDifficulty", DifficultyMode.STANDARD.name()));
            } catch (IllegalArgumentException ignored) {
                selectedDifficulty = DifficultyMode.STANDARD;
            }
            try {
                selectedLanguage = Language.valueOf(
                        p.getProperty("selectedLanguage", Language.VI.name()));
            } catch (IllegalArgumentException ignored) {
                selectedLanguage = Language.VI;
            }
        } catch (IOException | NumberFormatException ignored) {
            // Keep safe defaults on malformed file.
        }
    }

    public void save() {
        if (file == null) {
            return;
        }
        Properties p = new Properties();
        p.setProperty("gold", Integer.toString(gold));
        for (MetaStat stat : MetaStat.values()) {
            p.setProperty("stat." + stat.name(), Integer.toString(level(stat)));
        }
        for (ArenaTheme theme : unlockedThemes) {
            p.setProperty("theme." + theme.name(), "true");
        }
        p.setProperty("selectedTheme", selectedTheme.name());
        p.setProperty("selectedClass", selectedClass.name());
        p.setProperty("selectedDifficulty", selectedDifficulty.name());
        p.setProperty("selectedLanguage", selectedLanguage.name());

        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Arcane Survivors Meta Progression");
            }
        } catch (IOException ignored) {
            // Non-fatal if home directory is read-only.
        }
    }

    public void addGold(int amount) {
        if (amount > 0) {
            gold += amount;
            save();
        }
    }

    public int gold() {
        return gold;
    }

    public int level(MetaStat stat) {
        return levels.getOrDefault(stat, 0);
    }

    /** Gold cost for the next rank of {@code stat}, or -1 if already at max rank. */
    public int upgradeCost(MetaStat stat, GameConfig cfg) {
        int lv = level(stat);
        int max = cfg.i("meta.max_level");
        if (lv >= max) {
            return -1;
        }
        return cfg.i(stat.configPrefix() + ".cost") + lv * cfg.i(stat.configPrefix() + ".step");
    }

    /** Purchases one rank of {@code stat} if affordable and below max rank. */
    public boolean buyUpgrade(MetaStat stat, GameConfig cfg) {
        int cost = upgradeCost(stat, cfg);
        if (cost < 0 || gold < cost) {
            return false;
        }
        gold -= cost;
        levels.put(stat, level(stat) + 1);
        save();
        return true;
    }

    public boolean isThemeUnlocked(ArenaTheme theme) {
        return unlockedThemes.contains(theme);
    }

    public int themeCost(ArenaTheme theme, GameConfig cfg) {
        return theme.costKey() == null ? 0 : cfg.i(theme.costKey());
    }

    /** Unlocks {@code theme} using Gold and selects it. */
    public boolean unlockTheme(ArenaTheme theme, GameConfig cfg) {
        if (isThemeUnlocked(theme)) {
            selectedTheme = theme;
            save();
            return true;
        }
        int cost = themeCost(theme, cfg);
        if (gold < cost) {
            return false;
        }
        gold -= cost;
        unlockedThemes.add(theme);
        selectedTheme = theme;
        save();
        return true;
    }

    public void selectTheme(ArenaTheme theme) {
        if (isThemeUnlocked(theme)) {
            selectedTheme = theme;
            save();
        }
    }

    public void selectClass(CharacterClass cls) {
        if (cls != null) {
            selectedClass = cls;
            save();
        }
    }

    public void selectDifficulty(DifficultyMode mode) {
        if (mode != null) {
            selectedDifficulty = mode;
            save();
        }
    }

    public void selectLanguage(Language lang) {
        if (lang != null) {
            selectedLanguage = lang;
            I18n.setLanguage(lang);
            save();
        }
    }

    public ArenaTheme selectedTheme() {
        return selectedTheme;
    }

    public CharacterClass selectedClass() {
        return selectedClass;
    }

    public DifficultyMode selectedDifficulty() {
        return selectedDifficulty;
    }

    public Language selectedLanguage() {
        return selectedLanguage;
    }

    public int hpBonus(GameConfig cfg) {
        return level(MetaStat.VITALITY) * cfg.i("meta.vitality.bonus");
    }

    public float speedMultiplier(GameConfig cfg) {
        return 1f + level(MetaStat.HASTE) * cfg.f("meta.haste.bonus");
    }

    public float damageBonus(GameConfig cfg) {
        return level(MetaStat.MASTERY) * cfg.f("meta.mastery.bonus");
    }

    public float goldMultiplier(GameConfig cfg) {
        return 1f + level(MetaStat.GREED) * cfg.f("meta.greed.bonus");
    }
}
