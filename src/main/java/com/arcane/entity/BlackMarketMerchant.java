package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.fx.PixelUi;
import com.arcane.fx.WorldSpriteBank;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;

/**
 * Timed Black-Market Peddler pickup: touching opens the mid-run
 * {@link com.arcane.state.MerchantState} shop before departing after {@code duration}s.
 */
public final class BlackMarketMerchant extends WorldPickup {
    private static final Stroke RING_STROKE = new BasicStroke(2f);

    private final float maxDuration;
    private float remaining;

    public BlackMarketMerchant(float x, float y, float radius, float duration) {
        super(x, y, radius);
        this.maxDuration = Math.max(2f, duration);
        this.remaining = this.maxDuration;
    }

    @Override
    public void update(float dt, World world) {
        super.update(dt, world);
        remaining -= dt;
        if (remaining <= 0f) {
            kill();
        }
    }

    @Override
    public void collect(World world) {
        if (!alive) {
            return;
        }
        kill();
        world.openBlackMarket();
    }

    @Override
    public void render(Graphics2D g) {
        int cx = Math.round(pos.x);
        int cy = Math.round(pos.y);
        float bob = (float) Math.sin(anim * 3.2f) * 2.5f;
        int gy = Math.round(cy + bob);

        g.setColor(new Color(0, 0, 0, 120));
        g.fillOval(cx - 18, cy + 12, 36, 10);

        g.setColor(PixelUi.AMETHYST);
        g.setStroke(RING_STROKE);
        g.drawOval(cx - 26, cy - 26, 52, 52);

        var sprite = WorldSpriteBank.blackMarketFrame(anim);
        if (sprite != null) {
            com.arcane.fx.CharacterSpriteBank.drawSprite(g, sprite, pos.x, pos.y - 4f, 56, 1f);
        } else {
            // Fallback hooded pixel peddler + glowing lantern
            g.setColor(PixelUi.BORDER_INK);
            g.fillRect(cx - 13, gy - 16, 26, 30);
            g.setColor(new Color(0x47266b));
            g.fillRect(cx - 11, gy - 14, 22, 26);
            g.setColor(PixelUi.GOLD);
            g.fillRect(cx - 11, gy + 2, 22, 3);
            g.setColor(PixelUi.FROST);
            g.fillRect(cx - 5, gy - 7, 3, 3);
            g.fillRect(cx + 2, gy - 7, 3, 3);
            var coin = WorldSpriteBank.goldCoin();
            if (coin != null) {
                g.drawImage(coin, cx + 10, gy - 16, 14, 14, null);
            }
        }

        PixelUi.drawBar(g, cx - 20, cy - 36, 40, 5, Math.max(0f, remaining / maxDuration),
                PixelUi.AMETHYST, PixelUi.BG_DARK, 0);
    }
}
