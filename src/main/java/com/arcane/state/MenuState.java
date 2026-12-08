package com.arcane.state;

import com.arcane.core.Game;
import com.arcane.core.InputHandler;
import com.arcane.core.Rng;
import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;
import com.arcane.fx.CharacterSpriteBank;
import com.arcane.fx.HeroSkin;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.PixelUi;
import com.arcane.fx.Text;
import com.arcane.system.DifficultyMode;
import com.arcane.system.I18n;
import com.arcane.system.Language;
import com.arcane.system.ScoreManager;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Handcrafted retro pixel-art title screen featuring 4 Character Classes
 * (including unlockable Shadow Reaper), unlockable Hero Skins, 1P/2P Co-op
 * toggle, Difficulty & Boss Rush modes, Arena themes, Shop, Bestiary,
 * Achievements, Settings, Language switch, and Hall of Records.
 */
public final class MenuState implements GameState {
    private static final Font TITLE_FONT = PixelUi.bold(44);
    private static final Font SUB_FONT = PixelUi.bold(14);
    private static final Font CLS_FONT = PixelUi.bold(15);
    private static final Font DESC_FONT = PixelUi.regular(12);
    private static final Font BTN_FONT = PixelUi.bold(16);
    private static final Font SMALL_BTN = PixelUi.bold(13);
    private static final Font INFO_FONT = PixelUi.bold(13);
    private static final Font HINT_FONT = PixelUi.regular(12);

    private static final int CARD_W = 290;
    private static final int CARD_H = 204;
    private static final int CARD_GAP = 16;
    private static final int CARD_Y = 142;

    private final Game game;
    private final int[] starX = new int[56];
    private final int[] starY = new int[56];
    private final float[] starPhase = new float[56];
    private float time;
    private int hoveredClass = -1;

    public MenuState(Game game) {
        this.game = game;
        Rng rng = new Rng(42L);
        int w = game.width();
        int h = game.height();
        for (int i = 0; i < starX.length; i++) {
            starX[i] = Math.round(rng.range(8f, w - 8f));
            starY[i] = Math.round(rng.range(8f, h - 8f));
            starPhase[i] = rng.range(0f, 6.28f);
        }
    }

    @Override
    public void update(float dt) {
        time += dt;
        InputHandler in = game.input();
        int mx = in.mouseX();
        int my = in.mouseY();
        hoveredClass = classAt(mx, my);

        if (in.wasPressed(KeyEvent.VK_1)) {
            selectClassIfUnlocked(CharacterClass.ARCANIST);
        } else if (in.wasPressed(KeyEvent.VK_2)) {
            selectClassIfUnlocked(CharacterClass.BLADE_DANCER);
        } else if (in.wasPressed(KeyEvent.VK_3)) {
            selectClassIfUnlocked(CharacterClass.STORM_CALLER);
        } else if (in.wasPressed(KeyEvent.VK_4)) {
            selectClassIfUnlocked(CharacterClass.SHADOW_REAPER);
        } else if (in.wasPressed(KeyEvent.VK_K)) {
            game.meta().cycleUnlockedSkin();
        } else if (in.wasPressed(KeyEvent.VK_P)) {
            game.meta().toggleCoop();
        } else if (in.wasPressed(KeyEvent.VK_T)) {
            cycleUnlockedTheme();
        } else if (in.wasPressed(KeyEvent.VK_D)) {
            game.meta().selectDifficulty(game.meta().selectedDifficulty().next());
        } else if (in.wasPressed(KeyEvent.VK_L)) {
            toggleLanguage();
        } else if (in.wasPressed(KeyEvent.VK_S)) {
            game.showShop();
        } else if (in.wasPressed(KeyEvent.VK_B)) {
            game.showBestiary();
        } else if (in.wasPressed(KeyEvent.VK_A)) {
            game.showAchievements();
        } else if (in.wasPressed(KeyEvent.VK_O)) {
            game.showSettings(this);
        } else if (in.wasPressed(KeyEvent.VK_C) && game.saves().hasSave()) {
            game.continueSavedRun();
        } else if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) {
            game.startNewRun(System.nanoTime());
        } else if (in.wasClicked()) {
            handleClick(mx, my);
        }
    }

    private void handleClick(int mx, int my) {
        if (hoveredClass >= 0) {
            CharacterClass clicked = CharacterClass.values()[hoveredClass];
            if (game.meta().isClassUnlocked(clicked)) {
                game.meta().selectClass(clicked);
            } else {
                game.showShop();
            }
            return;
        }
        if (skinBtn().contains(mx, my)) {
            game.meta().cycleUnlockedSkin();
        } else if (coopBtn().contains(mx, my)) {
            game.meta().toggleCoop();
        } else if (langBtn().contains(mx, my)) {
            toggleLanguage();
        } else if (modeBtn().contains(mx, my)) {
            game.meta().selectDifficulty(game.meta().selectedDifficulty().next());
        } else if (arenaBtn().contains(mx, my)) {
            cycleUnlockedTheme();
        } else if (playBtn().contains(mx, my)) {
            game.startNewRun(System.nanoTime());
        } else if (shopBtn().contains(mx, my)) {
            game.showShop();
        } else if (game.saves().hasSave() && continueBtn().contains(mx, my)) {
            game.continueSavedRun();
        } else if (bestiaryBtn().contains(mx, my)) {
            game.showBestiary();
        } else if (achievementsBtn().contains(mx, my)) {
            game.showAchievements();
        } else if (settingsBtn().contains(mx, my)) {
            game.showSettings(this);
        }
    }

    private void selectClassIfUnlocked(CharacterClass cls) {
        if (game.meta().isClassUnlocked(cls)) {
            game.meta().selectClass(cls);
        }
    }

    private void toggleLanguage() {
        Language next = game.meta().selectedLanguage().next();
        game.meta().selectLanguage(next);
    }

    private void cycleUnlockedTheme() {
        ArenaTheme cur = game.meta().selectedTheme();
        for (int i = 0; i < ArenaTheme.values().length; i++) {
            cur = cur.next();
            if (game.meta().isThemeUnlocked(cur)) {
                game.meta().selectTheme(cur);
                return;
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        int w = game.width();
        int h = game.height();
        int cx = w / 2;
        int mx = game.input().mouseX();
        int my = game.input().mouseY();
        ArenaTheme theme = game.meta().selectedTheme();
        HeroSkin skin = game.meta().selectedSkin();

        PixelUi.drawBackdrop(g, w, h, PixelUi.BG_DARK);

        // Crisp 2x2 pixel stars (retro matte dungeon sky)
        for (int i = 0; i < starX.length; i++) {
            boolean bright = Math.sin(time * 2.2f + starPhase[i]) > 0.25;
            g.setColor(bright ? PixelUi.BORDER_LIGHT : PixelUi.BORDER_SHADOW);
            int sz = (i % 4 == 0) ? 3 : 2;
            g.fillRect(starX[i], starY[i], sz, sz);
        }

        // Top utility strip: Skin, 1P/2P Co-op, Language
        Rectangle skinR = skinBtn();
        PixelUi.drawButton(g, skinR.x, skinR.y, skinR.width, skinR.height,
                I18n.tf("menu.skin_btn", skin.displayName()), SMALL_BTN,
                skin.accent(), skinR.contains(mx, my), false);

        Rectangle coopR = coopBtn();
        boolean coop = game.meta().isCoopEnabled();
        PixelUi.drawButton(g, coopR.x, coopR.y, coopR.width, coopR.height,
                I18n.t(coop ? "menu.coop_2p" : "menu.coop_1p"), SMALL_BTN,
                coop ? PixelUi.JADE : PixelUi.FROST, coopR.contains(mx, my), false);

        // Active Shop Loadout pill (Charm + Equipped Consumables count)
        var charm = game.meta().selectedCharm();
        int eqCnt = game.meta().equippedConsumablesCount();
        if (charm != null || eqCnt > 0) {
            Rectangle loR = loadoutPill();
            String cName = charm != null ? charm.displayName() : I18n.t("shop.none");
            PixelUi.drawPanel(g, loR.x, loR.y, loR.width, loR.height, PixelUi.PANEL_INSET, PixelUi.GOLD_DARK, false);
            PixelUi.drawCentered(g, I18n.tf("shop.loadout_summary", cName, eqCnt),
                    loR.x + loR.width / 2, loR.y + 21, SMALL_BTN, PixelUi.GOLD);
        }

        Rectangle langR = langBtn();
        PixelUi.drawButton(g, langR.x, langR.y, langR.width, langR.height,
                I18n.tf("menu.lang_pill", game.meta().selectedLanguage().nativeName()),
                SMALL_BTN, PixelUi.GOLD, langR.contains(mx, my), false);

        // Retro Title + subtitle + pixel divider
        PixelUi.drawTitle(g, "ARCANE SURVIVORS", cx, 92, TITLE_FONT, PixelUi.GOLD, PixelUi.GOLD_DARK);
        PixelUi.drawCentered(g, I18n.t("menu.subtitle"), cx, 118, SUB_FONT, PixelUi.ASH);
        g.setColor(PixelUi.BORDER_STONE);
        g.fillRect(36, 128, w - 72, 2);

        // 4 Hero Class cards
        CharacterClass[] classes = CharacterClass.values();
        int totalW = classes.length * CARD_W + (classes.length - 1) * CARD_GAP;
        int startX = (w - totalW) / 2;
        CharacterClass selectedCls = game.meta().selectedClass();

        for (int i = 0; i < classes.length; i++) {
            CharacterClass cls = classes[i];
            boolean unlocked = game.meta().isClassUnlocked(cls);
            boolean sel = unlocked && cls == selectedCls;
            boolean hov = hoveredClass == i;
            int x = startX + i * (CARD_W + CARD_GAP);

            Color border = sel ? PixelUi.GOLD : (!unlocked ? PixelUi.BORDER_SHADOW
                    : (hov ? PixelUi.PARCHMENT : PixelUi.BORDER_STONE));
            Color fill = sel ? PixelUi.PANEL_HOVER : PixelUi.PANEL_FILL;
            PixelUi.drawPanel(g, x, CARD_Y, CARD_W, CARD_H, fill, border, true);

            // Portrait pedestal
            int pBox = 76;
            int pbx = x + (CARD_W - pBox) / 2;
            int pby = CARD_Y + 12;
            PixelUi.drawPanel(g, pbx, pby, pBox, pBox, PixelUi.PANEL_INSET,
                    sel ? cls.accent() : PixelUi.BORDER_SHADOW, false);

            BufferedImage portrait = CharacterSpriteBank.portrait(cls, unlocked ? skin : HeroSkin.DEFAULT);
            if (portrait != null) {
                Composite old = g.getComposite();
                if (!unlocked) {
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.30f));
                }
                CharacterSpriteBank.drawSprite(g, portrait, pbx + pBox / 2f, pby + pBox / 2f, 64, 1f);
                g.setComposite(old);
            }

            int cardCx = x + CARD_W / 2;
            PixelUi.drawCentered(g, "[" + (i + 1) + "] " + cls.displayName(),
                    cardCx, CARD_Y + 110, CLS_FONT,
                    !unlocked ? PixelUi.ASH : (sel ? PixelUi.GOLD : PixelUi.PARCHMENT));

            g.setFont(DESC_FONT);
            List<String> lines = Text.wrap(cls.tagline(), g.getFontMetrics(), CARD_W - 28);
            for (int l = 0; l < Math.min(2, lines.size()); l++) {
                PixelUi.drawCentered(g, lines.get(l), cardCx, CARD_Y + 132 + l * 16, DESC_FONT, PixelUi.ASH);
            }

            if (!unlocked) {
                PixelUi.drawCentered(g, I18n.t("menu.class_locked"),
                        cardCx, CARD_Y + CARD_H - 16, INFO_FONT, PixelUi.CRIMSON);
            } else if (sel) {
                PixelUi.drawCentered(g, I18n.t("menu.selected"),
                        cardCx, CARD_Y + CARD_H - 16, INFO_FONT, PixelUi.GOLD);
            }
        }

        // Mode & Arena selector strip
        DifficultyMode diff = game.meta().selectedDifficulty();
        Rectangle modeR = modeBtn();
        PixelUi.drawButton(g, modeR.x, modeR.y, modeR.width, modeR.height,
                I18n.tf("menu.mode_pill", diff.displayName().toUpperCase(), diff.summary()),
                SMALL_BTN, diff.accent(), modeR.contains(mx, my), false);

        Rectangle arenaR = arenaBtn();
        PixelUi.drawButton(g, arenaR.x, arenaR.y, arenaR.width, arenaR.height,
                I18n.tf("menu.arena_btn", theme.displayName()),
                SMALL_BTN, theme.pillarAccent(), arenaR.contains(mx, my), false);

        // Primary Action Row: Continue (if save), PLAY, Shop
        if (game.saves().hasSave()) {
            Rectangle contR = continueBtn();
            PixelUi.drawButton(g, contR.x, contR.y, contR.width, contR.height,
                    I18n.t("menu.continue"), BTN_FONT, PixelUi.JADE, contR.contains(mx, my), false);
        }

        Rectangle playR = playBtn();
        PixelUi.drawButton(g, playR.x, playR.y, playR.width, playR.height,
                I18n.t("menu.start"), BTN_FONT, PixelUi.GOLD, playR.contains(mx, my), true);

        Rectangle shopR = shopBtn();
        PixelUi.drawButton(g, shopR.x, shopR.y, shopR.width, shopR.height,
                I18n.tf("menu.shop", game.meta().gold()), BTN_FONT,
                PixelUi.MYTHIC, shopR.contains(mx, my), false);

        // Secondary Feature Row: Bestiary, Achievements, Settings
        Rectangle bestR = bestiaryBtn();
        PixelUi.drawButton(g, bestR.x, bestR.y, bestR.width, bestR.height,
                I18n.t("menu.bestiary"), SMALL_BTN, PixelUi.FROST, bestR.contains(mx, my), false);

        Rectangle achR = achievementsBtn();
        PixelUi.drawButton(g, achR.x, achR.y, achR.width, achR.height,
                I18n.tf("menu.achievements", game.meta().unlockedAchievements().size(),
                        com.arcane.system.Achievement.values().length),
                SMALL_BTN, PixelUi.AMETHYST, achR.contains(mx, my), false);

        Rectangle setR = settingsBtn();
        PixelUi.drawButton(g, setR.x, setR.y, setR.width, setR.height,
                I18n.t("menu.settings"), SMALL_BTN, PixelUi.BORDER_LIGHT, setR.contains(mx, my), false);

        // Hall of Records Footer Stone Panel
        int recY = 542;
        int recH = 154;
        PixelUi.drawPanel(g, 36, recY, w - 72, recH, PixelUi.PANEL_FILL, PixelUi.BORDER_STONE, true);

        ScoreManager scores = game.scores();
        PixelUi.drawCentered(g, I18n.t("menu.records"), cx, recY + 28, INFO_FONT, PixelUi.GOLD);
        String bestSummary = scores.bestTime() > 0f
                ? I18n.tf("menu.best_summary",
                        HudRenderer.formatTime(scores.bestTime()), scores.bestKills(),
                        scores.bestLevel(), scores.victories(), game.meta().gold())
                : I18n.tf("menu.default_summary", game.meta().gold());
        PixelUi.drawCentered(g, bestSummary, cx, recY + 58, INFO_FONT, PixelUi.PARCHMENT);
        PixelUi.drawCentered(g, I18n.t(coop ? "menu.controls_coop" : "menu.controls"),
                cx, recY + 92, HINT_FONT, PixelUi.ASH);
        PixelUi.drawCentered(g, I18n.t("menu.fusion_tip"), cx, recY + 122, HINT_FONT, PixelUi.MYTHIC);
    }

    private Rectangle skinBtn() {
        return new Rectangle(36, 14, 240, 34);
    }

    private Rectangle coopBtn() {
        return new Rectangle(288, 14, 210, 34);
    }

    private Rectangle loadoutPill() {
        return new Rectangle(512, 14, 520, 34);
    }

    private Rectangle langBtn() {
        return new Rectangle(game.width() - 226, 14, 190, 34);
    }

    private Rectangle modeBtn() {
        return new Rectangle(36, 362, 780, 42);
    }

    private Rectangle arenaBtn() {
        return new Rectangle(830, 362, game.width() - 866, 42);
    }

    private Rectangle continueBtn() {
        return new Rectangle(game.width() / 2 - 430, 418, 230, 48);
    }

    private Rectangle playBtn() {
        return new Rectangle(game.width() / 2 - 180, 418, 360, 48);
    }

    private Rectangle shopBtn() {
        return new Rectangle(game.width() / 2 + 200, 418, 230, 48);
    }

    private Rectangle bestiaryBtn() {
        return new Rectangle(game.width() / 2 - 385, 480, 240, 42);
    }

    private Rectangle achievementsBtn() {
        return new Rectangle(game.width() / 2 - 120, 480, 240, 42);
    }

    private Rectangle settingsBtn() {
        return new Rectangle(game.width() / 2 + 145, 480, 240, 42);
    }

    private int classAt(int mx, int my) {
        int count = CharacterClass.values().length;
        int totalW = count * CARD_W + (count - 1) * CARD_GAP;
        int startX = (game.width() - totalW) / 2;
        for (int i = 0; i < count; i++) {
            int x = startX + i * (CARD_W + CARD_GAP);
            if (mx >= x && mx <= x + CARD_W && my >= CARD_Y && my <= CARD_Y + CARD_H) {
                return i;
            }
        }
        return -1;
    }
}
