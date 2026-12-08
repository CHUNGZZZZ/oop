package com.arcane.system;

import com.arcane.entity.CharacterClass;
import com.arcane.fx.HeroSkin;

import java.util.Locale;

/**
 * Unlockable milestones rewarding Hero Skins, Gold bonuses, or the 4th Hero Class.
 */
public enum Achievement {
    FIRST_BLOOD(25, HeroSkin.SHADOW_ROBE, null),
    FRENZY_MASTER(40, HeroSkin.CRIMSON_ECLIPSE, null),
    LICH_SLAYER(45, HeroSkin.FROSTBORN, null),
    GOLEM_BREAKER(60, HeroSkin.GOLDEN_ARCHMAGE, null),
    ALTAR_BRAVE(35, null, null),
    LEGEND_FORGER(80, null, null),
    BOSS_RUSHER(100, null, null),
    NIGHTMARE_SURVIVOR(120, null, CharacterClass.SHADOW_REAPER);

    private final int goldBonus;
    private final HeroSkin rewardSkin;
    private final CharacterClass rewardClass;

    Achievement(int goldBonus, HeroSkin rewardSkin, CharacterClass rewardClass) {
        this.goldBonus = goldBonus;
        this.rewardSkin = rewardSkin;
        this.rewardClass = rewardClass;
    }

    public int goldBonus() {
        return goldBonus;
    }

    public HeroSkin rewardSkin() {
        return rewardSkin;
    }

    public CharacterClass rewardClass() {
        return rewardClass;
    }

    public String title() {
        return I18n.t("ach." + name().toLowerCase(Locale.ROOT) + ".name");
    }

    public String description() {
        return I18n.t("ach." + name().toLowerCase(Locale.ROOT) + ".desc");
    }

    public String rewardSummary() {
        if (rewardClass != null) {
            return "+" + goldBonus + "G + " + rewardClass.displayName();
        }
        if (rewardSkin != null) {
            return "+" + goldBonus + "G + " + rewardSkin.displayName();
        }
        return "+" + goldBonus + "G";
    }
}
