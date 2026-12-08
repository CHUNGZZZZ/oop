package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.fx.GlowCache;
import com.arcane.fx.Palette;
import com.arcane.fx.WorldSpriteBank;
import com.arcane.system.EventBus;
import com.arcane.system.I18n;
import com.arcane.upgrade.FusionRecipe;
import com.arcane.weapon.Weapon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Golden supply chest that spawns periodically in the arena: restores HP,
 * grants bonus Gold, and triggers an instant weapon evolution if ready.
 */
public final class SupplyChest extends WorldPickup {
    private final int goldReward;
    private final int healAmount;

    public SupplyChest(float x, float y, float radius, int goldReward, int healAmount) {
        super(x, y, radius);
        this.goldReward = goldReward;
        this.healAmount = healAmount;
    }

    @Override
    public void collect(World world) {
        if (!alive) {
            return;
        }
        kill();
        Player p = world.player();
        for (int i = 0; i < world.players().size(); i++) {
            Player pl = world.players().get(i);
            if (!pl.isDead()) {
                pl.heal(healAmount);
            }
        }
        int totalGold = Math.max(1, Math.round(goldReward * world.chestGoldMultiplier()));
        world.addRunGold(totalGold);

        String rewardText = I18n.tf("chest.reward", totalGold, healAmount);
        boolean upgraded = false;
        for (FusionRecipe recipe : FusionRecipe.values()) {
            if (recipe.canFuse(p)) {
                Weapon fused = recipe.applyFusion(p, world.config());
                if (fused != null) {
                    world.events().publish(new EventBus.WeaponEvolvedEvent(fused.name()));
                    rewardText = I18n.tf("banner.fused", fused.name());
                    upgraded = true;
                    break;
                }
            }
        }
        if (!upgraded) {
            for (Weapon w : p.weapons()) {
                if (w.isMaxLevel() && !w.isEvolved() && p.hasPassive(w.requiredPassiveId())) {
                    w.evolve();
                    world.events().publish(new EventBus.WeaponEvolvedEvent(w.evolvedName()));
                    rewardText = I18n.tf("banner.evolved", w.evolvedName());
                    break;
                }
            }
        }
        world.events().publish(new EventBus.ChestOpenedEvent(pos.x, pos.y, rewardText));
    }

    @Override
    public void render(Graphics2D g) {
        float bob = (float) Math.sin(anim * 3.5f) * 2.5f;
        float cy = pos.y + bob;
        GlowCache.draw(g, pos.x, cy, Palette.GOLD, 42, 0.7f);

        g.setColor(Palette.SHADOW);
        g.fill(new Ellipse2D.Float(pos.x - 16, pos.y + 10, 32, 9));

        var sprite = WorldSpriteBank.supplyChest();
        if (sprite != null) {
            g.drawImage(sprite, Math.round(pos.x) - sprite.getWidth() / 2,
                    Math.round(cy) - sprite.getHeight() / 2, null);
            return;
        }

        RoundRectangle2D body = new RoundRectangle2D.Float(pos.x - 15, cy - 11, 30, 22, 6, 6);
        g.setPaint(new GradientPaint(pos.x, cy - 11, new Color(0x8e5624), pos.x, cy + 11, new Color(0x4a280d)));
        g.fill(body);
        g.setColor(Palette.GOLD);
        g.setStroke(new BasicStroke(2f));
        g.draw(body);

        // Golden trim & lock clasp
        g.fill(new Rectangle2D.Float(pos.x - 15, cy - 3, 30, 3.5f));
        g.fill(new RoundRectangle2D.Float(pos.x - 4, cy - 5, 8, 9, 3, 3));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(pos.x - 1.5f, cy - 2, 3, 3));
    }
}
