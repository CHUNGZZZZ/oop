package com.arcane.weapon;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.system.I18n;

import java.awt.Graphics2D;

/**
 * Base class of all automatic player weapons. Subclasses share cooldown
 * management, level progression, and data-driven damage scaling while overriding
 * firing and custom world-space rendering.
 */
public abstract class Weapon {
    protected final String id;
    protected final String name;
    protected final String description;
    protected final int maxLevel;
    protected final float levelDamageGrowth;
    protected int level = 1;
    protected boolean evolved;
    protected float cooldownTimer;

    protected Weapon(GameConfig cfg, String id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.maxLevel = cfg.i("weapon.max_level");
        this.levelDamageGrowth = cfg.f("weapon.level_damage_growth");
    }

    /** Advances cooldowns and triggers weapon effects. */
    public abstract void update(float dt, Player owner, World world);

    /** Draws weapon visuals attached to the player (orbital blades, lightning arcs). */
    public abstract void render(Graphics2D g, Player owner);

    /** Concise description of what upgrading to {@code level + 1} grants. */
    public abstract String nextLevelSummary();

    /** Passive upgrade id required alongside max level to evolve this weapon. */
    public abstract String requiredPassiveId();

    /** Title of the evolved ultimate form. */
    public abstract String evolvedName();

    /** Summary of the evolved form's enhanced power. */
    public abstract String evolvedDescription();

    /** Increments level up to {@code maxLevel}. */
    public void levelUp() {
        if (level < maxLevel) {
            level++;
        }
    }

    /** Transforms this weapon into its ultimate evolved form. */
    public void evolve() {
        this.level = maxLevel;
        this.evolved = true;
    }

    /** Restores exact level and evolution state from a saved snapshot. */
    public void setStateForRestore(int savedLevel, boolean savedEvolved) {
        this.level = Math.max(1, Math.min(maxLevel, savedLevel));
        this.evolved = savedEvolved;
        if (this.evolved) {
            this.level = maxLevel;
        }
    }

    /** Computes damage scaled by weapon level, evolution tier, and player multiplier. */
    protected int scaledDamage(int baseDamage, Player owner) {
        float levelScale = 1f + (level - 1) * levelDamageGrowth;
        float evoScale = evolved ? 1.35f : 1f;
        return Math.max(1, Math.round(baseDamage * levelScale * evoScale * owner.damageMultiplier()));
    }

    public String id() {
        return id;
    }

    public String name() {
        return evolved ? evolvedName() : I18n.t("weapon." + id + ".name");
    }

    public boolean isEvolved() {
        return evolved;
    }

    /** True for Mythic Fusion weapons forged from 2 evolved weapons + 1 Fusion Core. */
    public boolean isLegendary() {
        return false;
    }

    public String description() {
        return I18n.t("weapon." + id + ".desc");
    }

    public int level() {
        return level;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public boolean isMaxLevel() {
        return level >= maxLevel;
    }
}
