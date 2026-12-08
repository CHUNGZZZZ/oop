package com.arcane.entity;

import com.arcane.core.GameConfig;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.OrbitBlades;
import com.arcane.weapon.RunicChakram;
import com.arcane.weapon.Weapon;

import java.awt.Color;

/**
 * Selectable wizard classes with distinct base stats, visual robe palettes,
 * and starting weapons.
 */
public enum CharacterClass {
    ARCANIST(
            "Arcanist",
            "Balanced spellcaster. Starts with Magic Bolt.",
            "class.arcanist",
            "magic_bolt",
            new Color(0x7b4dff),
            new Color(0x2b1675),
            Palette.ARCANE_CYAN
    ),
    BLADE_DANCER(
            "Blade Dancer",
            "High speed duelist. Starts with Orbit Blades.",
            "class.blade_dancer",
            "orbit_blades",
            new Color(0x1ec8b5),
            new Color(0x0b4c57),
            Palette.XP_GREEN
    ),
    STORM_CALLER(
            "Storm Caller",
            "Fragile tempest mage (+20% dmg). Starts with Chain Lightning.",
            "class.storm_caller",
            "chain_lightning",
            new Color(0xff9f3b),
            new Color(0x6b2814),
            Palette.GOLD
    ),
    SHADOW_REAPER(
            "Shadow Reaper",
            "Fast eclipse assassin (+15% dmg). Starts with Runic Chakram.",
            "class.shadow_reaper",
            "runic_chakram",
            new Color(0xc93b4b),
            new Color(0x281024),
            new Color(0xf08c3a)
    );

    private final String displayName;
    private final String tagline;
    private final String configPrefix;
    private final String starterWeaponId;
    private final Color robeTop;
    private final Color robeBottom;
    private final Color accent;

    CharacterClass(String displayName, String tagline, String configPrefix,
                   String starterWeaponId, Color robeTop, Color robeBottom, Color accent) {
        this.displayName = displayName;
        this.tagline = tagline;
        this.configPrefix = configPrefix;
        this.starterWeaponId = starterWeaponId;
        this.robeTop = robeTop;
        this.robeBottom = robeBottom;
        this.accent = accent;
    }

    public String displayName() {
        return I18n.t(configPrefix + ".name");
    }

    public String tagline() {
        return I18n.t(configPrefix + ".tagline");
    }

    public String configPrefix() {
        return configPrefix;
    }

    public String starterWeaponId() {
        return starterWeaponId;
    }

    public Color robeTop() {
        return robeTop;
    }

    public Color robeBottom() {
        return robeBottom;
    }

    public Color accent() {
        return accent;
    }

    public boolean isDefaultUnlocked() {
        return this != SHADOW_REAPER;
    }

    /** Creates this class's starter {@link Weapon} from {@code cfg}. */
    public Weapon createStarterWeapon(GameConfig cfg) {
        return switch (starterWeaponId) {
            case "orbit_blades" -> new OrbitBlades(cfg);
            case "chain_lightning" -> new ChainLightning(cfg);
            case "runic_chakram" -> new RunicChakram(cfg);
            default -> new MagicBolt(cfg);
        };
    }
}
