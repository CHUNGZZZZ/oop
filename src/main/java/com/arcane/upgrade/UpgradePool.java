package com.arcane.upgrade;

import com.arcane.core.GameConfig;
import com.arcane.core.Rng;
import com.arcane.entity.Player;
import com.arcane.fx.Palette;
import com.arcane.system.I18n;
import com.arcane.weapon.ChainLightning;
import com.arcane.weapon.FrostNova;
import com.arcane.weapon.InfernoMeteor;
import com.arcane.weapon.MagicBolt;
import com.arcane.weapon.OrbitBlades;
import com.arcane.weapon.RunicChakram;
import com.arcane.weapon.Weapon;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds eligible level-up cards across 6 weapons (capped at {@code weapon.max_slots}),
 * weapon evolutions, and passive stat boosts, drawn deterministically via {@link Rng}.
 */
public final class UpgradePool {
    private final GameConfig cfg;
    private final int defaultCount;
    private final int maxWeaponSlots;

    public UpgradePool(GameConfig cfg) {
        this.cfg = cfg;
        this.defaultCount = cfg.i("upgrade.card_count");
        this.maxWeaponSlots = cfg.i("weapon.max_slots");
    }

    /** Rolls the configured number of distinct upgrade cards. */
    public List<Upgrade> roll(Player player, Rng rng) {
        return roll(player, rng, defaultCount);
    }

    /** Rolls up to {@code count} distinct upgrade cards eligible for {@code player}. */
    public List<Upgrade> roll(Player player, Rng rng, int count) {
        List<Upgrade> fusions = new ArrayList<>();
        for (FusionRecipe recipe : FusionRecipe.values()) {
            if (recipe.canFuse(player)) {
                fusions.add(new WeaponFusion(recipe, cfg));
            }
        }

        List<Upgrade> candidates = new ArrayList<>();
        boolean canUnlockWeapon = player.weapons().size() < maxWeaponSlots;

        addWeaponCandidate(candidates, player, canUnlockWeapon, "magic_bolt",
                I18n.t("weapon.magic_bolt.name"), I18n.t("weapon.magic_bolt.unlock_desc"),
                () -> new MagicBolt(cfg));
        addWeaponCandidate(candidates, player, canUnlockWeapon, "orbit_blades",
                I18n.t("weapon.orbit_blades.name"), I18n.t("weapon.orbit_blades.unlock_desc"),
                () -> new OrbitBlades(cfg));
        addWeaponCandidate(candidates, player, canUnlockWeapon, "chain_lightning",
                I18n.t("weapon.chain_lightning.name"), I18n.t("weapon.chain_lightning.unlock_desc"),
                () -> new ChainLightning(cfg));
        addWeaponCandidate(candidates, player, canUnlockWeapon, "runic_chakram",
                I18n.t("weapon.runic_chakram.name"), I18n.t("weapon.runic_chakram.unlock_desc"),
                () -> new RunicChakram(cfg));
        addWeaponCandidate(candidates, player, canUnlockWeapon, "inferno_meteor",
                I18n.t("weapon.inferno_meteor.name"), I18n.t("weapon.inferno_meteor.unlock_desc"),
                () -> new InfernoMeteor(cfg));
        addWeaponCandidate(candidates, player, canUnlockWeapon, "frost_nova",
                I18n.t("weapon.frost_nova.name"), I18n.t("weapon.frost_nova.unlock_desc"),
                () -> new FrostNova(cfg));

        // Passive stat boosts from GameConfig
        int hpBonus = cfg.i("stat.hp_bonus");
        float speedBonus = cfg.f("stat.speed_bonus");
        float magnetBonus = cfg.f("stat.magnet_bonus");
        float damageBonus = cfg.f("stat.damage_bonus");
        float critChanceBonus = cfg.f("stat.crit_chance_bonus");
        float critDamageBonus = cfg.f("stat.crit_damage_bonus");
        int healAmount = cfg.i("stat.heal");
        String passiveTag = I18n.t("upgrade.tag.passive");

        candidates.add(new StatBoost(
                "stat_hp", I18n.t("stat.hp.name"),
                I18n.tf("stat.hp.desc", hpBonus, hpBonus),
                passiveTag, Palette.HP_RED, p -> p.addMaxHp(hpBonus)));
        candidates.add(new StatBoost(
                "stat_speed", I18n.t("stat.speed.name"),
                I18n.tf("stat.speed.desc", Math.round(speedBonus * 100)),
                passiveTag, Palette.ARCANE_CYAN, p -> p.addSpeedFraction(speedBonus)));
        candidates.add(new StatBoost(
                "stat_magnet", I18n.t("stat.magnet.name"),
                I18n.tf("stat.magnet.desc", Math.round(magnetBonus)),
                passiveTag, Palette.XP_GREEN, p -> p.addMagnet(magnetBonus)));
        candidates.add(new StatBoost(
                "stat_damage", I18n.t("stat.damage.name"),
                I18n.tf("stat.damage.desc", Math.round(damageBonus * 100)),
                passiveTag, Palette.GOLD, p -> p.addDamageFraction(damageBonus)));
        candidates.add(new StatBoost(
                "stat_crit", I18n.t("stat.crit.name"),
                I18n.tf("stat.crit.desc", Math.round(critChanceBonus * 100), Math.round(critDamageBonus * 100)),
                passiveTag, com.arcane.fx.PixelUi.MYTHIC, p -> p.addCrit(critChanceBonus, critDamageBonus)));

        if (player.hp() < player.maxHp()) {
            candidates.add(new StatBoost(
                    "stat_heal", I18n.t("stat.heal.name"),
                    I18n.tf("stat.heal.desc", healAmount),
                    I18n.t("upgrade.tag.restore"), Palette.XP_GREEN, p -> p.heal(healAmount)));
        }

        // Fisher-Yates shuffle driven by seeded Rng
        for (int i = candidates.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Upgrade tmp = candidates.get(i);
            candidates.set(i, candidates.get(j));
            candidates.set(j, tmp);
        }

        // Prioritize Legendary Fusion cards at the front so earned fusions appear immediately
        if (!fusions.isEmpty()) {
            List<Upgrade> merged = new ArrayList<>(fusions.size() + candidates.size());
            merged.addAll(fusions);
            merged.addAll(candidates);
            candidates = merged;
        }

        int n = Math.min(count, candidates.size());
        return new ArrayList<>(candidates.subList(0, n));
    }

    private static void addWeaponCandidate(List<Upgrade> out, Player player, boolean canUnlock,
                                           String id, String title, String unlockDesc,
                                           java.util.function.Supplier<Weapon> factory) {
        Weapon owned = player.findWeapon(id);
        if (owned == null) {
            if (canUnlock) {
                out.add(new WeaponUnlock(id, title, unlockDesc, factory));
            }
        } else if (!owned.isMaxLevel()) {
            out.add(new WeaponLevelUp(owned));
        } else if (!owned.isEvolved() && player.hasPassive(owned.requiredPassiveId())) {
            out.add(new WeaponEvolution(owned));
        }
    }
}
