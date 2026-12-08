package com.arcane.upgrade;

import com.arcane.core.GameConfig;
import com.arcane.entity.Player;
import com.arcane.weapon.AstralOblivion;
import com.arcane.weapon.GlacialMaelstrom;
import com.arcane.weapon.SolarEclipse;
import com.arcane.weapon.Weapon;

import java.util.function.Function;

/**
 * Defines the 3 Legendary Fusion recipes combining 2 evolved weapons + 1 rare
 * {@link com.arcane.entity.FusionCore} into 1 mythic weapon (freeing 1 weapon slot).
 */
public enum FusionRecipe {
    ASTRAL_OBLIVION("magic_bolt", "chain_lightning", "astral_oblivion", AstralOblivion::new),
    GLACIAL_MAELSTROM("orbit_blades", "frost_nova", "glacial_maelstrom", GlacialMaelstrom::new),
    SOLAR_ECLIPSE("runic_chakram", "inferno_meteor", "solar_eclipse", SolarEclipse::new);

    private final String firstWeaponId;
    private final String secondWeaponId;
    private final String resultWeaponId;
    private final Function<GameConfig, Weapon> factory;

    FusionRecipe(String firstWeaponId, String secondWeaponId, String resultWeaponId,
                 Function<GameConfig, Weapon> factory) {
        this.firstWeaponId = firstWeaponId;
        this.secondWeaponId = secondWeaponId;
        this.resultWeaponId = resultWeaponId;
        this.factory = factory;
    }

    public String firstWeaponId() {
        return firstWeaponId;
    }

    public String secondWeaponId() {
        return secondWeaponId;
    }

    public String resultWeaponId() {
        return resultWeaponId;
    }

    public Weapon createWeapon(GameConfig cfg) {
        return factory.apply(cfg);
    }

    /** True if {@code player} holds both evolved ingredients, >= 1 Fusion Core, and lacks the result. */
    public boolean canFuse(Player player) {
        if (player == null || player.fusionCores() <= 0) {
            return false;
        }
        if (player.findWeapon(resultWeaponId) != null) {
            return false;
        }
        Weapon w1 = player.findWeapon(firstWeaponId);
        Weapon w2 = player.findWeapon(secondWeaponId);
        return w1 != null && w1.isEvolved() && w2 != null && w2.isEvolved();
    }

    /** Executes fusion: consumes 1 core, removes 2 evolved weapons, equips the Legendary weapon. */
    public Weapon applyFusion(Player player, GameConfig cfg) {
        if (!canFuse(player)) {
            return null;
        }
        player.consumeFusionCore();
        player.removeWeapon(firstWeaponId);
        player.removeWeapon(secondWeaponId);
        Weapon legendary = createWeapon(cfg);
        player.addWeapon(legendary);
        player.recordFusionCrafted();
        return legendary;
    }
}
