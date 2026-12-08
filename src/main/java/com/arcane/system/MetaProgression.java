package com.arcane.system;

import com.arcane.core.GameConfig;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.HeroSkin;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Persistent meta-progression store managing Gold, 6 permanent Arcane Shop
 * upgrades (including Revival & Rune Armor), unlocked arenas, hero classes,
 * hero skins, achievements, Bestiary lifetime kills, language, and co-op preference.
 */
public final class MetaProgression {
    /** Permanent passive stats purchasable in Tab 1 of the Grand Arcane Emporium. */
    public enum MetaStat {
        VITALITY("Arcane Vitality", "+18 Max HP per rank", "meta.vitality"),
        HASTE("Windstride", "+5% Move Speed per rank", "meta.haste"),
        MASTERY("Spell Mastery", "+8% All Damage per rank", "meta.mastery"),
        GREED("Scholar's Greed", "+20% Gold Earned per rank", "meta.greed"),
        REVIVAL("Phoenix Revival", "+1 Extra Revive per run", "meta.revival"),
        ARMOR("Rune Armor", "-2 Incoming Damage per rank", "meta.armor"),
        WISDOM("Arcane Wisdom", "+10% XP Gain per rank", "meta.wisdom"),
        PRECISION("Deadly Focus", "+4% Crit & +10% Crit Dmg per rank", "meta.precision"),
        ARSENAL("Runic Forge", "+10% Reaction Dmg & Free Rerolls", "meta.arsenal");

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

        public String capstoneSummary() {
            return I18n.t(configPrefix + ".capstone");
        }

        public String configPrefix() {
            return configPrefix;
        }

        public int maxLevel(GameConfig cfg) {
            if (this == REVIVAL) {
                return cfg.i("meta.revival.max_level");
            }
            return cfg.i("meta.max_level");
        }
    }

    private final Path file;
    private int gold;
    private final Map<MetaStat, Integer> levels = new EnumMap<>(MetaStat.class);
    private final Set<ArenaTheme> unlockedThemes = EnumSet.of(ArenaTheme.OBSIDIAN_SANCTUM);
    private final Set<CharacterClass> unlockedClasses = EnumSet.of(
            CharacterClass.ARCANIST, CharacterClass.BLADE_DANCER, CharacterClass.STORM_CALLER);
    private final Set<HeroSkin> unlockedSkins = EnumSet.of(HeroSkin.DEFAULT);
    private final Set<Achievement> unlockedAchievements = EnumSet.noneOf(Achievement.class);
    private final Map<EnemyType, Integer> bestiaryKills = new EnumMap<>(EnemyType.class);
    private final Map<RunConsumable, Integer> consumableCounts = new EnumMap<>(RunConsumable.class);
    private final Set<RunConsumable> equippedConsumables = EnumSet.noneOf(RunConsumable.class);
    private final Set<StarterCharm> unlockedCharms = EnumSet.noneOf(StarterCharm.class);

    private ArenaTheme selectedTheme = ArenaTheme.OBSIDIAN_SANCTUM;
    private CharacterClass selectedClass = CharacterClass.ARCANIST;
    private HeroSkin selectedSkin = HeroSkin.DEFAULT;
    private StarterCharm selectedCharm;
    private DifficultyMode selectedDifficulty = DifficultyMode.STANDARD;
    private Language selectedLanguage;
    private boolean coopEnabled;

    public static MetaProgression inMemory() {
        return new MetaProgression(null);
    }

    public MetaProgression() {
        this(Paths.get(System.getProperty("user.home"), ".arcane-survivors-meta.properties"));
    }

    public MetaProgression(Path file) {
        this.file = file;
        this.selectedLanguage = (file != null) ? Language.VI : Language.EN;
        for (MetaStat stat : MetaStat.values()) {
            levels.put(stat, 0);
        }
        for (EnemyType t : EnemyType.values()) {
            bestiaryKills.put(t, 0);
        }
        for (RunConsumable item : RunConsumable.values()) {
            consumableCounts.put(item, 0);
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
                levels.put(stat, Math.max(0, Integer.parseInt(p.getProperty("stat." + stat.name(), "0"))));
            }
            unlockedThemes.clear();
            unlockedThemes.add(ArenaTheme.OBSIDIAN_SANCTUM);
            for (ArenaTheme theme : ArenaTheme.values()) {
                if (Boolean.parseBoolean(p.getProperty("theme." + theme.name(), "false"))) {
                    unlockedThemes.add(theme);
                }
            }
            unlockedClasses.clear();
            for (CharacterClass c : CharacterClass.values()) {
                if (c.isDefaultUnlocked() || Boolean.parseBoolean(p.getProperty("class." + c.name(), "false"))) {
                    unlockedClasses.add(c);
                }
            }
            unlockedSkins.clear();
            unlockedSkins.add(HeroSkin.DEFAULT);
            for (HeroSkin sk : HeroSkin.values()) {
                if (sk.isDefaultUnlocked() || Boolean.parseBoolean(p.getProperty("skin." + sk.name(), "false"))) {
                    unlockedSkins.add(sk);
                }
            }
            unlockedAchievements.clear();
            for (Achievement ach : Achievement.values()) {
                if (Boolean.parseBoolean(p.getProperty("ach." + ach.name(), "false"))) {
                    unlockedAchievements.add(ach);
                }
            }
            for (EnemyType t : EnemyType.values()) {
                bestiaryKills.put(t, Math.max(0, Integer.parseInt(p.getProperty("bestiary." + t.name(), "0"))));
            }
            equippedConsumables.clear();
            for (RunConsumable item : RunConsumable.values()) {
                int cnt = Math.max(0, Integer.parseInt(p.getProperty("consumable." + item.name(), "0")));
                consumableCounts.put(item, cnt);
                if (cnt > 0 && Boolean.parseBoolean(p.getProperty("consumable.equip." + item.name(), "false"))) {
                    equippedConsumables.add(item);
                }
            }
            unlockedCharms.clear();
            for (StarterCharm charm : StarterCharm.values()) {
                if (Boolean.parseBoolean(p.getProperty("charm." + charm.name(), "false"))) {
                    unlockedCharms.add(charm);
                }
            }
            try {
                String savedCharm = p.getProperty("selectedCharm", "");
                if (!savedCharm.isEmpty()) {
                    StarterCharm parsed = StarterCharm.valueOf(savedCharm);
                    selectedCharm = unlockedCharms.contains(parsed) ? parsed : null;
                } else {
                    selectedCharm = null;
                }
            } catch (IllegalArgumentException ignored) {
                selectedCharm = null;
            }

            try {
                ArenaTheme savedTheme = ArenaTheme.valueOf(p.getProperty("selectedTheme", ArenaTheme.OBSIDIAN_SANCTUM.name()));
                selectedTheme = unlockedThemes.contains(savedTheme) ? savedTheme : ArenaTheme.OBSIDIAN_SANCTUM;
            } catch (IllegalArgumentException ignored) {
                selectedTheme = ArenaTheme.OBSIDIAN_SANCTUM;
            }
            try {
                CharacterClass savedCls = CharacterClass.valueOf(p.getProperty("selectedClass", CharacterClass.ARCANIST.name()));
                selectedClass = unlockedClasses.contains(savedCls) ? savedCls : CharacterClass.ARCANIST;
            } catch (IllegalArgumentException ignored) {
                selectedClass = CharacterClass.ARCANIST;
            }
            try {
                HeroSkin savedSkin = HeroSkin.valueOf(p.getProperty("selectedSkin", HeroSkin.DEFAULT.name()));
                selectedSkin = unlockedSkins.contains(savedSkin) ? savedSkin : HeroSkin.DEFAULT;
            } catch (IllegalArgumentException ignored) {
                selectedSkin = HeroSkin.DEFAULT;
            }
            try {
                selectedDifficulty = DifficultyMode.valueOf(
                        p.getProperty("selectedDifficulty", DifficultyMode.STANDARD.name()));
            } catch (IllegalArgumentException ignored) {
                selectedDifficulty = DifficultyMode.STANDARD;
            }
            try {
                selectedLanguage = Language.valueOf(p.getProperty("selectedLanguage", Language.VI.name()));
            } catch (IllegalArgumentException ignored) {
                selectedLanguage = Language.VI;
            }
            coopEnabled = Boolean.parseBoolean(p.getProperty("coopEnabled", "false"));
        } catch (IOException | NumberFormatException ignored) {
            // Keep safe defaults.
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
        for (CharacterClass c : unlockedClasses) {
            p.setProperty("class." + c.name(), "true");
        }
        for (HeroSkin sk : unlockedSkins) {
            p.setProperty("skin." + sk.name(), "true");
        }
        for (Achievement ach : unlockedAchievements) {
            p.setProperty("ach." + ach.name(), "true");
        }
        for (EnemyType t : EnemyType.values()) {
            int count = bestiaryKills.getOrDefault(t, 0);
            if (count > 0) {
                p.setProperty("bestiary." + t.name(), Integer.toString(count));
            }
        }
        for (RunConsumable item : RunConsumable.values()) {
            int cnt = consumableCounts.getOrDefault(item, 0);
            if (cnt > 0) {
                p.setProperty("consumable." + item.name(), Integer.toString(cnt));
            }
            if (equippedConsumables.contains(item) && cnt > 0) {
                p.setProperty("consumable.equip." + item.name(), "true");
            }
        }
        for (StarterCharm charm : unlockedCharms) {
            p.setProperty("charm." + charm.name(), "true");
        }
        p.setProperty("selectedCharm", selectedCharm != null ? selectedCharm.name() : "");
        p.setProperty("selectedTheme", selectedTheme.name());
        p.setProperty("selectedClass", selectedClass.name());
        p.setProperty("selectedSkin", selectedSkin.name());
        p.setProperty("selectedDifficulty", selectedDifficulty.name());
        p.setProperty("selectedLanguage", selectedLanguage.name());
        p.setProperty("coopEnabled", Boolean.toString(coopEnabled));

        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Arcane Survivors Meta Progression");
            }
        } catch (IOException ignored) {
            // Non-fatal.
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

    public int upgradeCost(MetaStat stat, GameConfig cfg) {
        int lv = level(stat);
        int max = stat.maxLevel(cfg);
        if (lv >= max) {
            return -1;
        }
        int base = cfg.i(stat.configPrefix() + ".cost");
        if (stat == MetaStat.REVIVAL) {
            return base + lv * cfg.i(stat.configPrefix() + ".step");
        }
        // Exponential/quadratic v4.0 progression curve: makes high ranks meaningful long-term goals
        float scaled = base * (1f + lv * 1.15f + lv * lv * 0.55f);
        return Math.max(base, Math.round(scaled / 5f) * 5);
    }

    /** True when {@code stat} has reached max rank and unlocked its legendary Capstone passive. */
    public boolean hasCapstone(MetaStat stat, GameConfig cfg) {
        return level(stat) >= stat.maxLevel(cfg);
    }

    /** Resets all meta-progression (Gold, Shop ranks, unlocks, achievements, Bestiary) while keeping Language. */
    public void resetAll() {
        gold = 0;
        for (MetaStat stat : MetaStat.values()) {
            levels.put(stat, 0);
        }
        unlockedThemes.clear();
        unlockedThemes.add(ArenaTheme.OBSIDIAN_SANCTUM);
        unlockedClasses.clear();
        for (CharacterClass c : CharacterClass.values()) {
            if (c.isDefaultUnlocked()) {
                unlockedClasses.add(c);
            }
        }
        unlockedSkins.clear();
        unlockedSkins.add(HeroSkin.DEFAULT);
        unlockedAchievements.clear();
        for (EnemyType t : EnemyType.values()) {
            bestiaryKills.put(t, 0);
        }
        for (RunConsumable item : RunConsumable.values()) {
            consumableCounts.put(item, 0);
        }
        equippedConsumables.clear();
        unlockedCharms.clear();
        selectedCharm = null;
        selectedTheme = ArenaTheme.OBSIDIAN_SANCTUM;
        selectedClass = CharacterClass.ARCANIST;
        selectedSkin = HeroSkin.DEFAULT;
        selectedDifficulty = DifficultyMode.STANDARD;
        coopEnabled = false;
        save();
    }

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

    public boolean isClassUnlocked(CharacterClass cls) {
        return unlockedClasses.contains(cls);
    }

    public int classUnlockCost(CharacterClass cls, GameConfig cfg) {
        return cls == CharacterClass.SHADOW_REAPER ? cfg.i("class.shadow_reaper.cost") : 0;
    }

    public boolean unlockClass(CharacterClass cls, GameConfig cfg) {
        if (isClassUnlocked(cls)) {
            selectedClass = cls;
            save();
            return true;
        }
        int cost = classUnlockCost(cls, cfg);
        if (gold < cost) {
            return false;
        }
        gold -= cost;
        unlockedClasses.add(cls);
        selectedClass = cls;
        save();
        return true;
    }

    public boolean isSkinUnlocked(HeroSkin skin) {
        return unlockedSkins.contains(skin);
    }

    /** Buys a shop-exclusive {@link HeroSkin} with Gold (or equips it immediately if already owned). */
    public boolean buyOrSelectShopSkin(HeroSkin skin, GameConfig cfg) {
        if (skin == null) {
            return false;
        }
        if (isSkinUnlocked(skin)) {
            selectedSkin = skin;
            save();
            return true;
        }
        if (!skin.isShopExclusive()) {
            return false;
        }
        int cost = skin.shopCost(cfg);
        if (gold < cost) {
            return false;
        }
        gold -= cost;
        unlockedSkins.add(skin);
        selectedSkin = skin;
        save();
        return true;
    }

    public int consumableCount(RunConsumable item) {
        return item == null ? 0 : consumableCounts.getOrDefault(item, 0);
    }

    public boolean isConsumableEquipped(RunConsumable item) {
        return item != null && consumableCount(item) > 0 && equippedConsumables.contains(item);
    }

    public int equippedConsumablesCount() {
        int n = 0;
        for (RunConsumable item : equippedConsumables) {
            if (consumableCount(item) > 0) {
                n++;
            }
        }
        return n;
    }

    /** Purchases 1 unit of {@code item} (max stockpile 99) and auto-equips it if first stock. */
    public boolean buyConsumable(RunConsumable item, GameConfig cfg) {
        if (item == null) {
            return false;
        }
        int cur = consumableCount(item);
        int cost = item.cost(cfg);
        if (cur >= 99 || gold < cost) {
            return false;
        }
        gold -= cost;
        consumableCounts.put(item, cur + 1);
        if (cur == 0) {
            equippedConsumables.add(item);
        }
        save();
        return true;
    }

    /** Toggles whether {@code item} will be automatically consumed at the start of the next run. */
    public boolean toggleConsumableEquip(RunConsumable item) {
        if (item == null || consumableCount(item) <= 0) {
            return false;
        }
        if (!equippedConsumables.remove(item)) {
            equippedConsumables.add(item);
        }
        save();
        return true;
    }

    /** Consumes 1 unit of every currently equipped consumable at run start and returns the active set. */
    public Set<RunConsumable> consumeEquippedConsumables() {
        Set<RunConsumable> active = EnumSet.noneOf(RunConsumable.class);
        boolean changed = false;
        for (RunConsumable item : RunConsumable.values()) {
            if (equippedConsumables.contains(item)) {
                int cnt = consumableCount(item);
                if (cnt > 0) {
                    active.add(item);
                    int next = cnt - 1;
                    consumableCounts.put(item, next);
                    if (next == 0) {
                        equippedConsumables.remove(item);
                    }
                    changed = true;
                } else {
                    equippedConsumables.remove(item);
                    changed = true;
                }
            }
        }
        if (changed) {
            save();
        }
        return active;
    }

    public boolean isCharmUnlocked(StarterCharm charm) {
        return charm != null && unlockedCharms.contains(charm);
    }

    public StarterCharm selectedCharm() {
        return selectedCharm;
    }

    /**
     * Buys {@code charm} with Gold if locked and equips it; if already unlocked,
     * equips it (or unequips it if already active).
     */
    public boolean buyOrToggleCharm(StarterCharm charm, GameConfig cfg) {
        if (charm == null) {
            return false;
        }
        if (isCharmUnlocked(charm)) {
            selectedCharm = (selectedCharm == charm) ? null : charm;
            save();
            return true;
        }
        int cost = charm.cost(cfg);
        if (gold < cost) {
            return false;
        }
        gold -= cost;
        unlockedCharms.add(charm);
        selectedCharm = charm;
        save();
        return true;
    }

    public void unlockSkin(HeroSkin skin) {
        if (skin != null && unlockedSkins.add(skin)) {
            save();
        }
    }

    public void selectSkin(HeroSkin skin) {
        if (skin != null && unlockedSkins.contains(skin)) {
            selectedSkin = skin;
            save();
        }
    }

    public HeroSkin cycleUnlockedSkin() {
        HeroSkin cur = selectedSkin;
        for (int i = 0; i < HeroSkin.values().length; i++) {
            cur = cur.next();
            if (unlockedSkins.contains(cur)) {
                selectedSkin = cur;
                save();
                return cur;
            }
        }
        return selectedSkin;
    }

    /** Unlocks {@code ach} if not already unlocked, granting Gold, Skin, and Class rewards. */
    public boolean unlockAchievement(Achievement ach) {
        if (ach == null || !unlockedAchievements.add(ach)) {
            return false;
        }
        gold += ach.goldBonus();
        if (ach.rewardSkin() != null) {
            unlockedSkins.add(ach.rewardSkin());
        }
        if (ach.rewardClass() != null) {
            unlockedClasses.add(ach.rewardClass());
        }
        save();
        return true;
    }

    public boolean isAchievementUnlocked(Achievement ach) {
        return unlockedAchievements.contains(ach);
    }

    public Set<Achievement> unlockedAchievements() {
        return Collections.unmodifiableSet(unlockedAchievements);
    }

    /** Records an enemy kill in the persistent Bestiary (batched save at end of run). */
    public void recordEnemyKill(EnemyType type) {
        if (type != null) {
            bestiaryKills.merge(type, 1, Integer::sum);
        }
    }

    public int bestiaryKills(EnemyType type) {
        return bestiaryKills.getOrDefault(type, 0);
    }

    public void selectTheme(ArenaTheme theme) {
        if (isThemeUnlocked(theme)) {
            selectedTheme = theme;
            save();
        }
    }

    public void selectClass(CharacterClass cls) {
        if (cls != null && unlockedClasses.contains(cls)) {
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

    public boolean isCoopEnabled() {
        return coopEnabled;
    }

    public boolean toggleCoop() {
        coopEnabled = !coopEnabled;
        save();
        return coopEnabled;
    }

    public void setCoopEnabled(boolean coop) {
        this.coopEnabled = coop;
        save();
    }

    public ArenaTheme selectedTheme() {
        return selectedTheme;
    }

    public CharacterClass selectedClass() {
        return selectedClass;
    }

    public HeroSkin selectedSkin() {
        return selectedSkin;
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

    public int revivesBonus(GameConfig cfg) {
        return level(MetaStat.REVIVAL);
    }

    public int armorBonus(GameConfig cfg) {
        return level(MetaStat.ARMOR) * cfg.i("meta.armor.bonus");
    }

    public float dashCooldownMultiplier(GameConfig cfg) {
        return Math.max(0.65f, 1f - level(MetaStat.HASTE) * 0.05f);
    }

    public float critChanceBonus(GameConfig cfg) {
        return level(MetaStat.MASTERY) * 0.02f + level(MetaStat.PRECISION) * cfg.f("meta.precision.bonus");
    }

    public float critDamageBonus(GameConfig cfg) {
        return level(MetaStat.PRECISION) * 0.10f;
    }

    public float xpMultiplier(GameConfig cfg) {
        return 1f + level(MetaStat.WISDOM) * cfg.f("meta.wisdom.bonus");
    }

    public float reactionDamageMultiplier(GameConfig cfg) {
        float bonus = level(MetaStat.ARSENAL) * cfg.f("meta.arsenal.bonus");
        if (hasCapstone(MetaStat.ARSENAL, cfg)) {
            bonus += 0.25f;
        }
        return 1f + bonus;
    }

    public int freeRerollsBonus(GameConfig cfg) {
        int lv = level(MetaStat.ARSENAL);
        int base = (lv >= 5 ? 2 : (lv >= 3 ? 1 : 0));
        if (selectedCharm == StarterCharm.GOLDEN_DICE) {
            base += 2;
        }
        return base;
    }

    public float magnetBonus(GameConfig cfg) {
        return level(MetaStat.GREED) * 12f;
    }

    public int startingGoldBonus(GameConfig cfg) {
        return hasCapstone(MetaStat.GREED, cfg) ? 30 : 0;
    }
}
