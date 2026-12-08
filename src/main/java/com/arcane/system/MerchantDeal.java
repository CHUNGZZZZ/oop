package com.arcane.system;

import com.arcane.audio.SoundEffect;
import com.arcane.core.World;
import com.arcane.entity.Player;
import com.arcane.fx.PixelUi;
import com.arcane.weapon.Weapon;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Mid-run offer rolled by the {@link com.arcane.entity.BlackMarketMerchant}:
 * 2 Gold deals + 1 risky Blood Pact (trading 25% current HP for high-tier power).
 */
public final class MerchantDeal {
    private final String id;
    private final String title;
    private final String description;
    private final int goldCost;
    private final float hpCostFraction;
    private final Color accent;
    private final Consumer<World> effect;
    private boolean sold;

    public MerchantDeal(String id, String title, String description,
                        int goldCost, float hpCostFraction, Color accent, Consumer<World> effect) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.goldCost = Math.max(0, goldCost);
        this.hpCostFraction = Math.max(0f, hpCostFraction);
        this.accent = accent;
        this.effect = effect;
    }

    public boolean isBloodPact() {
        return hpCostFraction > 0f;
    }

    public boolean canAfford(World world) {
        if (sold || world == null) {
            return false;
        }
        if (isBloodPact()) {
            return world.player().hp() > 15;
        }
        return world.runGold() >= goldCost;
    }

    /** Executes the trade (deducting run Gold or sacrificing current HP). */
    public boolean purchase(World world) {
        if (!canAfford(world)) {
            return false;
        }
        if (isBloodPact()) {
            if (!world.player().sacrificeHpFraction(hpCostFraction)) {
                return false;
            }
            world.playSound(SoundEffect.EVOLVE);
        } else {
            if (!world.spendRunGold(goldCost)) {
                return false;
            }
            world.playSound(SoundEffect.CHEST);
        }
        sold = true;
        if (effect != null) {
            effect.accept(world);
        }
        return true;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public int goldCost() {
        return goldCost;
    }

    public float hpCostFraction() {
        return hpCostFraction;
    }

    public Color accent() {
        return accent;
    }

    public boolean isSold() {
        return sold;
    }

    /** Builds 3 tempting mid-run deals (2 Gold deals + 1 Crimson Blood Pact). */
    public static List<MerchantDeal> rollDeals(World world) {
        List<MerchantDeal> deals = new ArrayList<>(3);

        int forgeCost = Math.max(5, Math.round(25 * world.merchantDiscount()));
        int elixirCost = Math.max(5, Math.round(30 * world.merchantDiscount()));

        // Deal 1 (25G, or discounted with Black Market Pass): Upgrade a random weapon immediately (or +20% all dmg)
        deals.add(new MerchantDeal(
                "forge_weapon",
                I18n.t("merchant.deal.forge.name"),
                I18n.t("merchant.deal.forge.desc"),
                forgeCost, 0f, PixelUi.GOLD, w -> {
                    Player p = w.player();
                    for (Weapon wp : p.weapons()) {
                        if (!wp.isMaxLevel()) {
                            wp.levelUp();
                            return;
                        }
                    }
                    p.addDamageFraction(0.20f);
                }));

        // Deal 2 (30G, or discounted): Crit Elixir OR Aegis Shield + Full Heal
        if (world.rng().nextFloat() < 0.5f) {
            deals.add(new MerchantDeal(
                    "elixir_crit",
                    I18n.t("merchant.deal.crit.name"),
                    I18n.t("merchant.deal.crit.desc"),
                    elixirCost, 0f, PixelUi.FROST, w -> w.player().addCrit(0.12f, 0.25f)));
        } else {
            deals.add(new MerchantDeal(
                    "aegis_draught",
                    I18n.t("merchant.deal.aegis.name"),
                    I18n.t("merchant.deal.aegis.desc"),
                    elixirCost, 0f, PixelUi.JADE, w -> {
                        for (Player pl : w.players()) {
                            if (!pl.isDead()) {
                                pl.heal(pl.maxHp());
                                pl.grantInvulnerability(4.0f);
                            }
                        }
                    }));
        }

        // Deal 3 (Blood Pact: 25% HP): Fusion Core, Blood Precision, or +2 Levels
        int roll = world.rng().nextInt(3);
        if (roll == 0) {
            deals.add(new MerchantDeal(
                    "pact_core",
                    I18n.t("merchant.deal.pact_core.name"),
                    I18n.t("merchant.deal.pact_core.desc"),
                    0, 0.25f, PixelUi.CRIMSON, w -> w.player().addFusionCore()));
        } else if (roll == 1) {
            deals.add(new MerchantDeal(
                    "pact_precision",
                    I18n.t("merchant.deal.pact_crit.name"),
                    I18n.t("merchant.deal.pact_crit.desc"),
                    0, 0.25f, PixelUi.CRIMSON, w -> w.player().addCrit(0.18f, 0.35f)));
        } else {
            deals.add(new MerchantDeal(
                    "pact_tome",
                    I18n.t("merchant.deal.pact_tome.name"),
                    I18n.t("merchant.deal.pact_tome.desc"),
                    0, 0.25f, PixelUi.CRIMSON,
                    w -> w.collectXp(w.experience().xpToNextLevel() * 2)));
        }
        return deals;
    }
}
