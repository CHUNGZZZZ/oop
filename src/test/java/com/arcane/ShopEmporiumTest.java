package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.SupplyChest;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.HeroSkin;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MerchantDeal;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunConsumable;
import com.arcane.system.StarterCharm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v4.1 Grand Arcane Emporium: 9 Blessings, 6 Consumables, 6 Charms, 3 Shop Skins & Reset. */
final class ShopEmporiumTest {
    @Test
    void newBlessingsGrantWisdomLv2StartPrecisionCritAndArsenalChestRerolls() {
        GameConfig cfg = GameConfig.loadDefault();
        MetaProgression meta = MetaProgression.inMemory();
        meta.addGold(50000);

        for (int i = 0; i < 5; i++) {
            assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.WISDOM, cfg));
            assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.PRECISION, cfg));
            assertTrue(meta.buyUpgrade(MetaProgression.MetaStat.ARSENAL, cfg));
        }
        assertTrue(meta.hasCapstone(MetaProgression.MetaStat.WISDOM, cfg));
        assertTrue(meta.hasCapstone(MetaProgression.MetaStat.PRECISION, cfg));
        assertTrue(meta.hasCapstone(MetaProgression.MetaStat.ARSENAL, cfg));
        assertEquals(2, meta.freeRerollsBonus(cfg));
        assertTrue(meta.xpMultiplier(cfg) >= 1.49f);
        assertTrue(meta.reactionDamageMultiplier(cfg) >= 1.74f);

        World world = new World(cfg, 4101L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, meta, SoundManager.disabled(), GameSettings.inMemory(), false);

        // WISDOM capstone starts run at Lv.2 with a pending upgrade pick
        assertEquals(2, world.experience().level());
        assertTrue(world.experience().pendingLevelUps() >= 1);

        // ARSENAL capstone spawns a SupplyChest right beside player + grants 2 free rerolls
        assertTrue(world.pickups().stream().anyMatch(pk -> pk instanceof SupplyChest));
        assertEquals(2, world.freeRerollsRemaining());
        assertTrue(world.consumeFreeReroll());
        assertEquals(1, world.freeRerollsRemaining());
    }

    @Test
    void consumablesStockpileToggleConsumeOnRunStartAndApplyEffects(@TempDir Path tempDir) {
        GameConfig cfg = GameConfig.loadDefault();
        Path metaFile = tempDir.resolve("emporium-meta.properties");
        MetaProgression meta = new MetaProgression(metaFile);
        meta.addGold(5000);

        assertTrue(meta.buyConsumable(RunConsumable.FURY_DRAUGHT, cfg));
        assertTrue(meta.buyConsumable(RunConsumable.FURY_DRAUGHT, cfg));
        assertTrue(meta.buyConsumable(RunConsumable.FORGED_CORE, cfg));
        assertTrue(meta.buyConsumable(RunConsumable.AEGIS_TALISMAN, cfg));
        assertTrue(meta.buyConsumable(RunConsumable.BLACK_MARKET_PASS, cfg));
        assertTrue(meta.buyConsumable(RunConsumable.XP_ELIXIR, cfg));
        assertEquals(2, meta.consumableCount(RunConsumable.FURY_DRAUGHT));
        assertTrue(meta.isConsumableEquipped(RunConsumable.FURY_DRAUGHT));

        // Toggle XP_ELIXIR off so it is NOT consumed when run starts
        assertTrue(meta.toggleConsumableEquip(RunConsumable.XP_ELIXIR));
        assertFalse(meta.isConsumableEquipped(RunConsumable.XP_ELIXIR));

        // Verify disk reload preserves counts and equip toggles
        MetaProgression reloaded = new MetaProgression(metaFile);
        assertEquals(2, reloaded.consumableCount(RunConsumable.FURY_DRAUGHT));
        assertTrue(reloaded.isConsumableEquipped(RunConsumable.AEGIS_TALISMAN));
        assertFalse(reloaded.isConsumableEquipped(RunConsumable.XP_ELIXIR));

        World world = new World(cfg, 4102L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, reloaded, SoundManager.disabled(), GameSettings.inMemory(), false);

        // Stock decremented by 1 for equipped items; XP_ELIXIR untouched
        assertEquals(1, reloaded.consumableCount(RunConsumable.FURY_DRAUGHT));
        assertTrue(reloaded.isConsumableEquipped(RunConsumable.FURY_DRAUGHT));
        assertEquals(0, reloaded.consumableCount(RunConsumable.FORGED_CORE));
        assertFalse(reloaded.isConsumableEquipped(RunConsumable.FORGED_CORE));
        assertEquals(1, reloaded.consumableCount(RunConsumable.XP_ELIXIR));

        // Gameplay effects active!
        assertTrue(world.frenzy().isUltimateReady(), "Fury Draught should start run at 100% Fury");
        assertEquals(1, world.player().fusionCores(), "Forged Core should grant +1 FusionCore");
        assertEquals(3, world.player().aegisShields(), "Aegis Talisman should grant 3 Aegis shields");
        assertEquals(0f, world.xpElixirTimer(), 0.001f, "Unequipped XP Elixir must not activate");

        // Aegis shields completely absorb incoming damage
        int hpBefore = world.player().hp();
        world.damagePlayer(world.player(), 50);
        assertEquals(hpBefore, world.player().hp());
        assertEquals(2, world.player().aegisShields());

        // Black Market Pass applies 30% discount to Gold deals
        List<MerchantDeal> deals = MerchantDeal.rollDeals(world);
        assertTrue(deals.get(0).goldCost() < 25, "Black Market Pass must discount 25G deal");
    }

    @Test
    void starterCharmsAndShopSkinsPersistApplyEffectsAndResetCleanly(@TempDir Path tempDir) {
        GameConfig cfg = GameConfig.loadDefault();
        Path metaFile = tempDir.resolve("charms-meta.properties");
        MetaProgression meta = new MetaProgression(metaFile);
        meta.addGold(5000);

        assertTrue(meta.buyOrToggleCharm(StarterCharm.GLASS_CANNON, cfg));
        assertEquals(StarterCharm.GLASS_CANNON, meta.selectedCharm());
        assertTrue(meta.buyOrSelectShopSkin(HeroSkin.VOID_MONARCH, cfg));
        assertTrue(meta.isSkinUnlocked(HeroSkin.VOID_MONARCH));
        assertEquals(HeroSkin.VOID_MONARCH, meta.selectedSkin());

        MetaProgression reloaded = new MetaProgression(metaFile);
        assertEquals(StarterCharm.GLASS_CANNON, reloaded.selectedCharm());
        assertEquals(HeroSkin.VOID_MONARCH, reloaded.selectedSkin());

        World glassWorld = new World(cfg, 4103L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, reloaded, SoundManager.disabled(), GameSettings.inMemory(), false);
        assertEquals(Math.round(cfg.i("class.arcanist.hp") * 0.75f), glassWorld.player().maxHp());
        assertTrue(glassWorld.player().damageMultiplier() >= cfg.f("class.arcanist.damage") + 0.34f);

        // Switch to FROSTHEART_SEAL and verify attackers freeze on player hit
        assertTrue(reloaded.buyOrToggleCharm(StarterCharm.FROSTHEART_SEAL, cfg));
        World frostWorld = new World(cfg, 4104L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, reloaded, SoundManager.disabled(), GameSettings.inMemory(), false);
        Enemy slime = frostWorld.enemyFactory().create(EnemyType.SLIME,
                frostWorld.player().x() + 40f, frostWorld.player().y(), 1f);
        frostWorld.spawnEnemy(slime);
        frostWorld.damagePlayer(frostWorld.player(), 5);
        assertTrue(slime.isFrozen(), "Frostheart Seal should freeze nearby enemies when player is hit");

        // Full progress reset clears all v4.1 items too
        reloaded.resetAll();
        assertNull(reloaded.selectedCharm());
        assertFalse(reloaded.isCharmUnlocked(StarterCharm.GLASS_CANNON));
        assertFalse(reloaded.isSkinUnlocked(HeroSkin.VOID_MONARCH));
        assertEquals(HeroSkin.DEFAULT, reloaded.selectedSkin());
        assertEquals(0, reloaded.equippedConsumablesCount());
    }
}
