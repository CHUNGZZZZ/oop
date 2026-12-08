package com.arcane.entity;

import com.arcane.core.World;
import com.arcane.fx.PixelUi;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Rare mythic reagent dropped by Mid-Bosses, Bosses, and Elite Champions.
 * Required alongside two evolved weapons to forge a Legendary Fusion weapon.
 */
public final class FusionCore extends WorldPickup {
    private static final Color CORE_OUTER = new Color(0xc45a1c);
    private static final Color CORE_MID = PixelUi.MYTHIC;
    private static final Color CORE_INNER = PixelUi.GOLD;
    private static final Color CORE_SPEC = new Color(0xfff4d6);

    public FusionCore(float x, float y, float radius) {
        super(x, y, radius);
    }

    @Override
    public void collect(World world) {
        if (!alive) {
            return;
        }
        kill();
        world.collectFusionCore(pos.x, pos.y);
    }

    @Override
    public void render(Graphics2D g) {
        int cx = Math.round(pos.x);
        int bob = Math.round((float) Math.sin(anim * 5.0f) * 3f);
        int cy = Math.round(pos.y) + bob;

        // Ground shadow
        g.setColor(new Color(0, 0, 0, 100));
        g.fillRect(cx - 8, Math.round(pos.y) + 10, 16, 4);

        // Crisp pixel-art stepped mythic prism (zero blur, pure retro silhouette)
        g.setColor(PixelUi.BORDER_INK);
        g.fillRect(cx - 4, cy - 12, 8, 24);
        g.fillRect(cx - 8, cy - 8, 16, 16);
        g.fillRect(cx - 10, cy - 4, 20, 8);

        g.setColor(CORE_OUTER);
        g.fillRect(cx - 2, cy - 10, 4, 20);
        g.fillRect(cx - 6, cy - 6, 12, 12);
        g.fillRect(cx - 8, cy - 2, 16, 4);

        g.setColor(CORE_MID);
        g.fillRect(cx - 4, cy - 6, 8, 12);
        g.fillRect(cx - 6, cy - 2, 12, 4);

        g.setColor(CORE_INNER);
        g.fillRect(cx - 2, cy - 4, 4, 8);
        g.fillRect(cx - 4, cy - 2, 8, 4);

        // Blinking core glint
        if (((int) (anim * 6f)) % 2 == 0) {
            g.setColor(CORE_SPEC);
            g.fillRect(cx - 2, cy - 2, 4, 4);
        }
    }
}
