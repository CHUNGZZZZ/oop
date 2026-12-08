package com.arcane.state;

import com.arcane.audio.SoundEffect;
import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.HeroSkin;
import com.arcane.fx.PixelUi;
import com.arcane.fx.Text;
import com.arcane.fx.UiIconBank;
import com.arcane.fx.WorldSpriteBank;
import com.arcane.system.I18n;
import com.arcane.system.MetaProgression;
import com.arcane.system.RunConsumable;
import com.arcane.system.StarterCharm;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Handcrafted pixel-art v4.1 Grand Arcane Emporium organized into 4 clean tabs (27 items total):
 * <ul>
 *   <li>Tab 1 — Permanent Blessings (9 stats with rank pips & max-rank Capstones)</li>
 *   <li>Tab 2 — Pre-Run Consumables / Elixirs (6 stackable items with stockpile & Equip toggle)</li>
 *   <li>Tab 3 — Starter Charms (6 permanent build-defining charms, equip 1 active)</li>
 *   <li>Tab 4 — Arenas, Secret Hero & Shop-Exclusive Skins (2 Arenas + Shadow Reaper + 3 Skins)</li>
 * </ul>
 */
public final class ShopState implements GameState {
    /** Selectable Shop category tabs. */
    public enum Tab {
        BLESSINGS("shop.tab.blessings", PixelUi.FROST),
        CONSUMABLES("shop.tab.consumables", PixelUi.JADE),
        CHARMS("shop.tab.charms", PixelUi.MYTHIC),
        UNLOCKS("shop.tab.unlocks", PixelUi.AMETHYST);

        private final String labelKey;
        private final Color accent;

        Tab(String labelKey, Color accent) {
            this.labelKey = labelKey;
            this.accent = accent;
        }

        public String label() {
            return I18n.t(labelKey);
        }

        public Color accent() {
            return accent;
        }
    }

    private static final HeroSkin[] SHOP_SKINS = {
            HeroSkin.VOID_MONARCH, HeroSkin.SOLAR_KNIGHT, HeroSkin.EMERALD_SAGE
    };

    private static final Font TITLE_FONT = PixelUi.bold(30);
    private static final Font GOLD_FONT = PixelUi.bold(16);
    private static final Font TAB_FONT = PixelUi.bold(13);
    private static final Font ITEM_FONT = PixelUi.bold(15);
    private static final Font DESC_FONT = PixelUi.regular(12);
    private static final Font SMALL_FONT = PixelUi.bold(11);
    private static final Font COST_FONT = PixelUi.bold(12);

    private static final int CARD_W = 382;
    private static final int STAT_H = 148;
    private static final int BIG_H = 224;
    private static final int GAP_X = 16;
    private static final int STAT_GAP_Y = 12;
    private static final int BIG_GAP_Y = 16;
    private static final int TAB_Y = 92;
    private static final int TAB_H = 36;
    private static final int STAT_START_Y = 144;
    private static final int BIG_START_Y = 152;

    private final Game game;
    private Tab activeTab = Tab.BLESSINGS;
    private int hoveredCard = -1;
    private int hoveredTab = -1;
    private int hoveredConsumableToggle = -1;

    public ShopState(Game game) {
        this.game = game;
    }

    public void setActiveTab(Tab tab) {
        if (tab != null) {
            this.activeTab = tab;
        }
    }

    public Tab activeTab() {
        return activeTab;
    }

    @Override
    public void update(float dt) {
        InputHandler in = game.input();
        int mx = in.mouseX();
        int my = in.mouseY();
        hoveredTab = tabAt(mx, my);
        hoveredCard = cardAt(mx, my);
        hoveredConsumableToggle = (activeTab == Tab.CONSUMABLES) ? consumableToggleAt(mx, my) : -1;

        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_B)) {
            game.showMenu();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_Q) || in.wasPressed(KeyEvent.VK_LEFT)) {
            cycleTab(-1);
            return;
        }
        if (in.wasPressed(KeyEvent.VK_E) || in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_TAB)) {
            cycleTab(1);
            return;
        }
        if (in.wasPressed(KeyEvent.VK_F1)) activeTab = Tab.BLESSINGS;
        else if (in.wasPressed(KeyEvent.VK_F2)) activeTab = Tab.CONSUMABLES;
        else if (in.wasPressed(KeyEvent.VK_F3)) activeTab = Tab.CHARMS;
        else if (in.wasPressed(KeyEvent.VK_F4)) activeTab = Tab.UNLOCKS;

        int numKey = pressedDigit(in);
        if (numKey >= 0) {
            boolean shift = in.isDown(KeyEvent.VK_SHIFT);
            if (activeTab == Tab.CONSUMABLES && shift) {
                toggleConsumable(numKey);
            } else {
                activateItem(numKey);
            }
            return;
        }

        if (in.wasClicked()) {
            if (hoveredTab >= 0) {
                activeTab = Tab.values()[hoveredTab];
                game.sound().play(SoundEffect.DASH);
            } else if (backBounds().contains(mx, my) || bottomBackBounds().contains(mx, my)) {
                game.showMenu();
            } else if (activeTab == Tab.CONSUMABLES && hoveredConsumableToggle >= 0) {
                toggleConsumable(hoveredConsumableToggle);
            } else if (hoveredCard >= 0) {
                activateItem(hoveredCard);
            }
        }
    }

    private void cycleTab(int dir) {
        Tab[] tabs = Tab.values();
        activeTab = tabs[(activeTab.ordinal() + dir + tabs.length) % tabs.length];
        game.sound().play(SoundEffect.DASH);
    }

    private static int pressedDigit(InputHandler in) {
        for (int i = 0; i < 9; i++) {
            if (in.wasPressed(KeyEvent.VK_1 + i)) {
                return i;
            }
        }
        return -1;
    }

    private void activateItem(int idx) {
        switch (activeTab) {
            case BLESSINGS -> {
                MetaProgression.MetaStat[] stats = MetaProgression.MetaStat.values();
                if (idx >= 0 && idx < stats.length && game.meta().buyUpgrade(stats[idx], game.config())) {
                    game.sound().play(SoundEffect.CHEST);
                }
            }
            case CONSUMABLES -> {
                RunConsumable[] items = RunConsumable.values();
                if (idx >= 0 && idx < items.length && game.meta().buyConsumable(items[idx], game.config())) {
                    game.sound().play(SoundEffect.CHEST);
                }
            }
            case CHARMS -> {
                StarterCharm[] charms = StarterCharm.values();
                if (idx >= 0 && idx < charms.length && game.meta().buyOrToggleCharm(charms[idx], game.config())) {
                    game.sound().play(SoundEffect.EVOLVE);
                }
            }
            case UNLOCKS -> {
                if (idx == 0 && game.meta().unlockTheme(ArenaTheme.FROZEN_CRYPT, game.config())) {
                    game.sound().play(SoundEffect.CHEST);
                } else if (idx == 1 && game.meta().unlockTheme(ArenaTheme.EMBER_RUINS, game.config())) {
                    game.sound().play(SoundEffect.CHEST);
                } else if (idx == 2 && game.meta().unlockClass(CharacterClass.SHADOW_REAPER, game.config())) {
                    game.sound().play(SoundEffect.EVOLVE);
                } else if (idx >= 3 && idx < 3 + SHOP_SKINS.length) {
                    if (game.meta().buyOrSelectShopSkin(SHOP_SKINS[idx - 3], game.config())) {
                        game.sound().play(SoundEffect.EVOLVE);
                    }
                }
            }
        }
    }

    private void toggleConsumable(int idx) {
        RunConsumable[] items = RunConsumable.values();
        if (idx >= 0 && idx < items.length && game.meta().toggleConsumableEquip(items[idx])) {
            game.sound().play(SoundEffect.DASH);
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        int cx = w / 2;
        int mx = game.input().mouseX();
        int my = game.input().mouseY();

        PixelUi.drawBackdrop(g, w, h, PixelUi.BG_DARK);

        // Header: Back button, Title, Gold Plaque, and Active Loadout summary pill
        Rectangle back = backBounds();
        PixelUi.drawButton(g, back.x, back.y, back.width, back.height,
                I18n.t("settings.back"), COST_FONT, PixelUi.BORDER_LIGHT,
                back.contains(mx, my), false);

        PixelUi.drawTitle(g, I18n.t("shop.title"), cx, 40, TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);

        int gpW = 230;
        PixelUi.drawPanel(g, cx - gpW / 2, 50, gpW, 30, PixelUi.PANEL_INSET, PixelUi.GOLD_DARK, false);
        var coin = WorldSpriteBank.goldCoin();
        if (coin != null) {
            g.drawImage(coin, cx - gpW / 2 + 12, 56, 18, 18, null);
        }
        PixelUi.drawCentered(g, I18n.tf("shop.gold", game.meta().gold()), cx + 8, 70, GOLD_FONT, PixelUi.GOLD);

        // Top-right Loadout summary plaque (Equipped Charm + Equipped Elixirs count)
        int loW = 310;
        PixelUi.drawPanel(g, w - loW - 24, 18, loW, 34, PixelUi.PANEL_INSET, PixelUi.BORDER_STONE, false);
        StarterCharm ch = game.meta().selectedCharm();
        String charmName = ch != null ? ch.displayName() : I18n.t("shop.none");
        String loadoutText = I18n.tf("shop.loadout_summary", charmName, game.meta().equippedConsumablesCount());
        PixelUi.drawCentered(g, loadoutText, w - loW / 2 - 24, 39, SMALL_FONT,
                (ch != null || game.meta().equippedConsumablesCount() > 0) ? PixelUi.GOLD : PixelUi.ASH);

        // 4 Category Tabs
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Rectangle tb = tabBounds(i);
            boolean sel = tabs[i] == activeTab;
            boolean hov = hoveredTab == i;
            PixelUi.drawButton(g, tb.x, tb.y, tb.width, tb.height,
                    tabs[i].label(), TAB_FONT,
                    sel ? tabs[i].accent() : PixelUi.BORDER_STONE,
                    hov || sel, sel);
        }

        // Tab Body
        switch (activeTab) {
            case BLESSINGS -> renderBlessingsTab(g, w);
            case CONSUMABLES -> renderConsumablesTab(g, w, mx, my);
            case CHARMS -> renderCharmsTab(g, w);
            case UNLOCKS -> renderUnlocksTab(g, w);
        }

        // Bottom Back Button + Tab hint
        Rectangle botBack = bottomBackBounds();
        PixelUi.drawButton(g, botBack.x, botBack.y, botBack.width, botBack.height,
                I18n.t("shop.back"), COST_FONT, PixelUi.FROST, botBack.contains(mx, my), false);
        PixelUi.drawCentered(g, I18n.t("shop.tab_hint"), cx, h - 14, SMALL_FONT, PixelUi.ASH);
    }

    private void renderBlessingsTab(Graphics2D g, int w) {
        MetaProgression.MetaStat[] stats = MetaProgression.MetaStat.values();
        int startX = gridStartX(w);
        for (int i = 0; i < stats.length; i++) {
            int col = i % 3;
            int row = i / 3;
            int x = startX + col * (CARD_W + GAP_X);
            int y = STAT_START_Y + row * (STAT_H + STAT_GAP_Y);
            drawStatCard(g, stats[i], i, x, y, hoveredCard == i);
        }
    }

    private void renderConsumablesTab(Graphics2D g, int w, int mx, int my) {
        RunConsumable[] items = RunConsumable.values();
        int startX = gridStartX(w);
        for (int i = 0; i < items.length; i++) {
            int col = i % 3;
            int row = i / 3;
            int x = startX + col * (CARD_W + GAP_X);
            int y = BIG_START_Y + row * (BIG_H + BIG_GAP_Y);
            drawConsumableCard(g, items[i], i, x, y, hoveredCard == i, mx, my);
        }
    }

    private void renderCharmsTab(Graphics2D g, int w) {
        StarterCharm[] charms = StarterCharm.values();
        int startX = gridStartX(w);
        for (int i = 0; i < charms.length; i++) {
            int col = i % 3;
            int row = i / 3;
            int x = startX + col * (CARD_W + GAP_X);
            int y = BIG_START_Y + row * (BIG_H + BIG_GAP_Y);
            drawCharmCard(g, charms[i], i, x, y, hoveredCard == i);
        }
    }

    private void renderUnlocksTab(Graphics2D g, int w) {
        int startX = gridStartX(w);
        int row0 = BIG_START_Y;
        int row1 = BIG_START_Y + BIG_H + BIG_GAP_Y;
        drawArenaCard(g, ArenaTheme.FROZEN_CRYPT, 1, startX, row0, hoveredCard == 0);
        drawArenaCard(g, ArenaTheme.EMBER_RUINS, 2, startX + (CARD_W + GAP_X), row0, hoveredCard == 1);
        drawReaperCard(g, startX + 2 * (CARD_W + GAP_X), row0, hoveredCard == 2);
        for (int i = 0; i < SHOP_SKINS.length; i++) {
            drawSkinCard(g, SHOP_SKINS[i], 4 + i, startX + i * (CARD_W + GAP_X), row1, hoveredCard == (3 + i));
        }
    }

    private void drawStatCard(Graphics2D g, MetaProgression.MetaStat st, int idx, int x, int y, boolean hov) {
        int lv = game.meta().level(st);
        int maxLv = st.maxLevel(game.config());
        int cost = game.meta().upgradeCost(st, game.config());
        boolean affordable = cost >= 0 && game.meta().gold() >= cost;
        boolean maxed = cost < 0;

        Color border = maxed ? PixelUi.JADE : (hov ? PixelUi.PARCHMENT
                : (affordable ? PixelUi.FROST : PixelUi.BORDER_STONE));
        PixelUi.drawPanel(g, x, y, CARD_W, STAT_H,
                hov ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL, border, true);

        drawIconBox(g, UiIconBank.shopIcon(st), x + 12, y + 12, 46, PixelUi.BORDER_STONE);

        int tx = x + 68;
        PixelUi.drawText(g, st.displayName(), tx, y + 25, ITEM_FONT, PixelUi.PARCHMENT);
        PixelUi.drawText(g, st.summary(), tx, y + 43, DESC_FONT, PixelUi.ASH);
        PixelUi.drawText(g, I18n.tf("shop.rank", lv, maxLv), tx, y + 60, COST_FONT, PixelUi.AMETHYST);

        int pipAreaW = CARD_W - 24;
        int pipGap = 6;
        int pipW = (pipAreaW - (maxLv - 1) * pipGap) / Math.max(1, maxLv);
        for (int r = 0; r < maxLv; r++) {
            int px = x + 12 + r * (pipW + pipGap);
            g.setColor(PixelUi.BORDER_INK);
            g.fillRect(px, y + 71, pipW, 9);
            g.setColor(r < lv ? PixelUi.JADE : PixelUi.PANEL_INSET);
            g.fillRect(px + 1, y + 72, pipW - 2, 7);
        }

        String capText = I18n.tf(maxed ? "shop.capstone_on" : "shop.capstone_preview", st.capstoneSummary());
        PixelUi.drawCentered(g, capText, x + CARD_W / 2, y + 102, DESC_FONT,
                maxed ? PixelUi.GOLD : PixelUi.BORDER_LIGHT);

        String costLabel = maxed ? I18n.t("shop.maxed") : I18n.tf("shop.cost_item", idx + 1, cost);
        Color costCol = maxed ? PixelUi.JADE : (affordable ? PixelUi.GOLD : PixelUi.ASH);
        PixelUi.drawCentered(g, costLabel, x + CARD_W / 2, y + STAT_H - 12, COST_FONT, costCol);
    }

    private void drawConsumableCard(Graphics2D g, RunConsumable item, int idx, int x, int y,
                                    boolean hov, int mx, int my) {
        int stock = game.meta().consumableCount(item);
        boolean equipped = game.meta().isConsumableEquipped(item);
        int cost = item.cost(game.config());
        boolean affordable = game.meta().gold() >= cost;

        Color border = equipped ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (stock > 0 ? PixelUi.JADE : item.accent()));
        PixelUi.drawPanel(g, x, y, CARD_W, BIG_H,
                hov ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL, border, true);

        drawIconBox(g, UiIconBank.consumableIcon(item), x + 14, y + 14, 48, item.accent());

        int tx = x + 74;
        PixelUi.drawText(g, item.displayName(), tx, y + 32, ITEM_FONT, item.accent());
        String stockTxt = I18n.tf("shop.stock", stock);
        PixelUi.drawText(g, stockTxt, tx, y + 54, COST_FONT, stock > 0 ? PixelUi.JADE : PixelUi.ASH);
        if (equipped) {
            PixelUi.drawText(g, I18n.t("shop.equipped_badge"), x + CARD_W - 118, y + 54, SMALL_FONT, PixelUi.GOLD);
        }

        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(item.description(), g.getFontMetrics(), CARD_W - 30);
        for (int l = 0; l < Math.min(4, lines.size()); l++) {
            PixelUi.drawCentered(g, lines.get(l), x + CARD_W / 2, y + 88 + l * 19, DESC_FONT, PixelUi.PARCHMENT);
        }

        Rectangle buyBtn = consumableBuyBounds(x, y);
        Rectangle togBtn = consumableToggleBounds(x, y);
        PixelUi.drawButton(g, buyBtn.x, buyBtn.y, buyBtn.width, buyBtn.height,
                I18n.tf("shop.buy_btn", idx + 1, cost), COST_FONT,
                affordable ? PixelUi.GOLD : PixelUi.BORDER_STONE,
                buyBtn.contains(mx, my), false);

        String togText = stock <= 0 ? I18n.t("shop.empty_stock")
                : I18n.t(equipped ? "shop.bring_on" : "shop.bring_off");
        Color togColor = stock <= 0 ? PixelUi.BORDER_STONE : (equipped ? PixelUi.JADE : PixelUi.BORDER_LIGHT);
        PixelUi.drawButton(g, togBtn.x, togBtn.y, togBtn.width, togBtn.height,
                togText, COST_FONT, togColor, stock > 0 && togBtn.contains(mx, my), equipped);
    }

    private void drawCharmCard(Graphics2D g, StarterCharm charm, int idx, int x, int y, boolean hov) {
        boolean unlocked = game.meta().isCharmUnlocked(charm);
        boolean equipped = game.meta().selectedCharm() == charm;
        int cost = charm.cost(game.config());
        boolean affordable = !unlocked && game.meta().gold() >= cost;

        Color border = equipped ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (unlocked ? PixelUi.JADE : charm.accent()));
        PixelUi.drawPanel(g, x, y, CARD_W, BIG_H,
                hov ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL, border, true);

        drawIconBox(g, UiIconBank.charmIcon(charm), x + 14, y + 14, 48, charm.accent());

        int tx = x + 74;
        PixelUi.drawText(g, charm.displayName(), tx, y + 32, ITEM_FONT, charm.accent());
        String status = equipped ? I18n.t("shop.equipped_status")
                : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
        Color stCol = equipped ? PixelUi.GOLD : (unlocked ? PixelUi.JADE : PixelUi.ASH);
        PixelUi.drawText(g, status, tx, y + 54, COST_FONT, stCol);

        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(charm.description(), g.getFontMetrics(), CARD_W - 30);
        for (int l = 0; l < Math.min(4, lines.size()); l++) {
            PixelUi.drawCentered(g, lines.get(l), x + CARD_W / 2, y + 90 + l * 19, DESC_FONT, PixelUi.PARCHMENT);
        }

        String action = equipped ? I18n.tf("shop.unequip_charm", idx + 1)
                : (unlocked ? I18n.tf("shop.equip_charm", idx + 1)
                : I18n.tf("shop.unlock_arena", idx + 1, cost));
        Color btnCol = equipped ? PixelUi.GOLD : (unlocked ? PixelUi.JADE
                : (affordable ? PixelUi.GOLD : PixelUi.BORDER_STONE));
        PixelUi.drawButton(g, x + 22, y + BIG_H - 48, CARD_W - 44, 36,
                action, COST_FONT, btnCol, hov, equipped);
    }

    private void drawArenaCard(Graphics2D g, ArenaTheme t, int keyNum, int x, int y, boolean hov) {
        boolean unlocked = game.meta().isThemeUnlocked(t);
        boolean selected = game.meta().selectedTheme() == t;
        int cost = game.meta().themeCost(t, game.config());
        boolean affordable = !unlocked && game.meta().gold() >= cost;

        Color border = selected ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (unlocked ? PixelUi.JADE : t.pillarAccent()));
        PixelUi.drawPanel(g, x, y, CARD_W, BIG_H, t.floorColor(), border, true);

        int cx = x + CARD_W / 2;
        PixelUi.drawPanel(g, cx - 84, y + 16, 168, 22, PixelUi.PANEL_INSET, t.pillarAccent(), false);
        PixelUi.drawCentered(g, I18n.t("shop.tag_arena"), cx, y + 31, SMALL_FONT, t.pillarAccent());

        PixelUi.drawCentered(g, t.displayName(), cx, y + 66, ITEM_FONT, PixelUi.PARCHMENT);
        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(t.perkSummary(), g.getFontMetrics(), CARD_W - 36);
        for (int l = 0; l < Math.min(3, lines.size()); l++) {
            PixelUi.drawCentered(g, lines.get(l), cx, y + 96 + l * 19, DESC_FONT, PixelUi.GOLD);
        }
        String status = selected ? I18n.t("shop.selected")
                : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
        PixelUi.drawCentered(g, status, cx, y + 150, COST_FONT, unlocked ? PixelUi.JADE : PixelUi.ASH);

        String action = unlocked
                ? I18n.tf(selected ? "shop.active_arena" : "shop.select_arena", keyNum)
                : I18n.tf("shop.unlock_arena", keyNum, cost);
        PixelUi.drawButton(g, x + 26, y + BIG_H - 48, CARD_W - 52, 36, action, COST_FONT,
                unlocked ? PixelUi.JADE : (affordable ? PixelUi.GOLD : PixelUi.BORDER_STONE),
                hov, selected);
    }

    private void drawReaperCard(Graphics2D g, int x, int y, boolean hov) {
        CharacterClass reaper = CharacterClass.SHADOW_REAPER;
        boolean unlocked = game.meta().isClassUnlocked(reaper);
        boolean selected = game.meta().selectedClass() == reaper;
        int cost = game.meta().classUnlockCost(reaper, game.config());
        boolean affordable = !unlocked && game.meta().gold() >= cost;

        Color border = selected ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (unlocked ? PixelUi.JADE : PixelUi.CRIMSON));
        PixelUi.drawPanel(g, x, y, CARD_W, BIG_H, PixelUi.PANEL_FILL, border, true);

        int box = 68;
        PixelUi.drawPanel(g, x + 16, y + 22, box, box, PixelUi.PANEL_INSET, PixelUi.CRIMSON, false);
        var portrait = CharacterSpriteBank.portrait(reaper);
        if (portrait != null) {
            CharacterSpriteBank.drawSprite(g, portrait, x + 16 + box / 2f, y + 22 + box / 2f, 56, 1f);
        }

        int tx = x + 96;
        PixelUi.drawText(g, I18n.t("shop.tag_hero"), tx, y + 32, SMALL_FONT, PixelUi.CRIMSON);
        PixelUi.drawText(g, reaper.displayName(), tx, y + 54, ITEM_FONT, PixelUi.PARCHMENT);
        String status = selected ? I18n.t("shop.selected")
                : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
        PixelUi.drawText(g, status, tx, y + 76, COST_FONT, unlocked ? PixelUi.JADE : PixelUi.ASH);

        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(I18n.t("shop.reaper_desc"), g.getFontMetrics(), CARD_W - 34);
        for (int l = 0; l < Math.min(3, lines.size()); l++) {
            PixelUi.drawCentered(g, lines.get(l), x + CARD_W / 2, y + 116 + l * 19, DESC_FONT, PixelUi.ASH);
        }

        String action = unlocked
                ? I18n.tf(selected ? "shop.active_arena" : "shop.select_arena", 3)
                : I18n.tf("shop.unlock_arena", 3, cost);
        PixelUi.drawButton(g, x + 26, y + BIG_H - 48, CARD_W - 52, 36, action, COST_FONT,
                unlocked ? PixelUi.JADE : (affordable ? PixelUi.CRIMSON : PixelUi.BORDER_STONE),
                hov, selected);
    }

    private void drawSkinCard(Graphics2D g, HeroSkin skin, int keyNum, int x, int y, boolean hov) {
        boolean unlocked = game.meta().isSkinUnlocked(skin);
        boolean selected = game.meta().selectedSkin() == skin;
        int cost = skin.shopCost(game.config());
        boolean affordable = !unlocked && game.meta().gold() >= cost;

        Color border = selected ? PixelUi.GOLD : (hov ? PixelUi.PARCHMENT
                : (unlocked ? PixelUi.JADE : skin.accent()));
        PixelUi.drawPanel(g, x, y, CARD_W, BIG_H, PixelUi.PANEL_FILL, border, true);

        int box = 68;
        PixelUi.drawPanel(g, x + 16, y + 22, box, box, PixelUi.PANEL_INSET, skin.accent(), false);
        var portrait = CharacterSpriteBank.portrait(game.meta().selectedClass(), skin);
        if (portrait != null) {
            CharacterSpriteBank.drawSprite(g, portrait, x + 16 + box / 2f, y + 22 + box / 2f, 56, 1f);
        }

        int tx = x + 96;
        PixelUi.drawText(g, I18n.t("shop.tag_skin"), tx, y + 32, SMALL_FONT, skin.accent());
        PixelUi.drawText(g, skin.displayName(), tx, y + 54, ITEM_FONT, PixelUi.PARCHMENT);
        String status = selected ? I18n.t("shop.selected")
                : (unlocked ? I18n.t("shop.unlocked") : I18n.t("shop.locked"));
        PixelUi.drawText(g, status, tx, y + 76, COST_FONT, unlocked ? PixelUi.JADE : PixelUi.ASH);

        g.setFont(DESC_FONT);
        List<String> lines = Text.wrap(I18n.t("shop.skin_desc"), g.getFontMetrics(), CARD_W - 34);
        for (int l = 0; l < Math.min(3, lines.size()); l++) {
            PixelUi.drawCentered(g, lines.get(l), x + CARD_W / 2, y + 116 + l * 19, DESC_FONT, PixelUi.ASH);
        }

        String action = unlocked
                ? I18n.tf(selected ? "shop.active_arena" : "shop.select_arena", keyNum)
                : I18n.tf("shop.unlock_arena", keyNum, cost);
        PixelUi.drawButton(g, x + 26, y + BIG_H - 48, CARD_W - 52, 36, action, COST_FONT,
                unlocked ? PixelUi.JADE : (affordable ? skin.accent() : PixelUi.BORDER_STONE),
                hov, selected);
    }

    private static void drawIconBox(Graphics2D g, java.awt.image.BufferedImage icon,
                                    int x, int y, int box, Color border) {
        PixelUi.drawPanel(g, x, y, box, box, PixelUi.PANEL_INSET, border, false);
        if (icon != null) {
            Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(icon, x + 6, y + 6, box - 12, box - 12, null);
            if (oldInterp != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
            }
        }
    }

    private int gridStartX(int w) {
        return (w - (3 * CARD_W + 2 * GAP_X)) / 2;
    }

    private Rectangle backBounds() {
        return new Rectangle(24, 18, 150, 34);
    }

    private Rectangle bottomBackBounds() {
        return new Rectangle(game.width() / 2 - 150, 646, 300, 36);
    }

    private Rectangle tabBounds(int idx) {
        int tabW = 286;
        int gap = 12;
        int totalW = 4 * tabW + 3 * gap;
        int sx = (game.width() - totalW) / 2;
        return new Rectangle(sx + idx * (tabW + gap), TAB_Y, tabW, TAB_H);
    }

    private static Rectangle consumableBuyBounds(int cardX, int cardY) {
        return new Rectangle(cardX + 14, cardY + BIG_H - 48, 174, 36);
    }

    private static Rectangle consumableToggleBounds(int cardX, int cardY) {
        return new Rectangle(cardX + 194, cardY + BIG_H - 48, 174, 36);
    }

    private int tabAt(int mx, int my) {
        for (int i = 0; i < Tab.values().length; i++) {
            if (tabBounds(i).contains(mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private int cardAt(int mx, int my) {
        int startX = gridStartX(game.width());
        int count = (activeTab == Tab.BLESSINGS) ? MetaProgression.MetaStat.values().length : 6;
        int cardH = (activeTab == Tab.BLESSINGS) ? STAT_H : BIG_H;
        int gapY = (activeTab == Tab.BLESSINGS) ? STAT_GAP_Y : BIG_GAP_Y;
        int startY = (activeTab == Tab.BLESSINGS) ? STAT_START_Y : BIG_START_Y;
        for (int i = 0; i < count; i++) {
            int col = i % 3;
            int row = i / 3;
            int x = startX + col * (CARD_W + GAP_X);
            int y = startY + row * (cardH + gapY);
            if (mx >= x && mx <= x + CARD_W && my >= y && my <= y + cardH) {
                return i;
            }
        }
        return -1;
    }

    private int consumableToggleAt(int mx, int my) {
        int startX = gridStartX(game.width());
        for (int i = 0; i < RunConsumable.values().length; i++) {
            int col = i % 3;
            int row = i / 3;
            int x = startX + col * (CARD_W + GAP_X);
            int y = BIG_START_Y + row * (BIG_H + BIG_GAP_Y);
            if (consumableToggleBounds(x, y).contains(mx, my)) {
                return i;
            }
        }
        return -1;
    }
}
