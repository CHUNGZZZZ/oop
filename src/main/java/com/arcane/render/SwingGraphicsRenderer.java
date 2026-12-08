package com.arcane.render;

import com.arcane.core.Camera;
import com.arcane.core.World;
import com.arcane.entity.BlackMarketMerchant;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.CursedAltar;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Entity;
import com.arcane.entity.FusionCore;
import com.arcane.entity.GroundZone;
import com.arcane.entity.Obstacle;
import com.arcane.entity.Player;
import com.arcane.entity.Projectile;
import com.arcane.entity.SupplyChest;
import com.arcane.entity.WorldPickup;
import com.arcane.entity.XpGem;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.TreasureGoblin;
import com.arcane.fx.ArenaRenderer;
import com.arcane.fx.DamageNumber;
import com.arcane.fx.HudRenderer;
import com.arcane.fx.Palette;
import com.arcane.fx.PixelUi;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.List;

/**
 * Java Swing / {@link Graphics2D} concrete implementation of {@link GameRenderer}.
 */
public final class SwingGraphicsRenderer implements GameRenderer {
    private static final Polygon OFFSCREEN_ARROW = new Polygon(
            new int[]{10, -7, -3, -7},
            new int[]{0, -7, 0, 7},
            4);
    private static final Color ARROW_OUTLINE = new Color(35, 18, 12);
    private static final Stroke ARROW_STROKE = new BasicStroke(1.5f);

    private final ArenaRenderer arenaRenderer = new ArenaRenderer();
    private final HudRenderer hudRenderer = new HudRenderer();

    @Override
    public void renderWorld(World world, Graphics2D g) {
        Camera cam = world.camera();
        g.setColor(world.theme().voidColor());
        g.fillRect(0, 0, cam.width(), cam.height());

        AffineTransform base = g.getTransform();
        g.translate(-cam.left(), -cam.top());

        // Cached sprites and floor tiles do not need per-pixel AA rasterization
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        arenaRenderer.renderFloor(g, cam, world.arenaSize(), world.theme());

        List<GroundZone> groundZones = world.groundZones();
        for (int i = 0; i < groundZones.size(); i++) {
            GroundZone gz = groundZones.get(i);
            if (cam.isVisible(gz.x(), gz.y(), gz.radius() + 24)) {
                gz.render(g);
            }
        }

        List<CursedAltar> altars = world.altars();
        for (int i = 0; i < altars.size(); i++) {
            CursedAltar altar = altars.get(i);
            if (cam.isVisible(altar.x(), altar.y(), altar.radius() + 40)) {
                altar.render(g);
            }
        }

        List<Obstacle> obstacles = world.obstacles();
        for (int i = 0; i < obstacles.size(); i++) {
            Obstacle ob = obstacles.get(i);
            if (cam.isVisible(ob.x(), ob.y(), ob.radius() + 24)) {
                ob.render(g, world.theme());
            }
        }

        List<XpGem> gems = world.gems();
        for (int i = 0; i < gems.size(); i++) {
            XpGem gem = gems.get(i);
            if (cam.isVisible(gem.x(), gem.y(), 32)) {
                gem.render(g);
            }
        }

        List<WorldPickup> pickups = world.pickups();
        for (int i = 0; i < pickups.size(); i++) {
            WorldPickup pk = pickups.get(i);
            if (cam.isVisible(pk.x(), pk.y(), 48)) {
                pk.render(g);
            }
        }

        List<Enemy> enemies = world.enemies();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (cam.isVisible(e.x(), e.y(), e.radius() + 180)) {
                e.render(g);
            }
        }

        world.particles().render(g, cam);

        // Render players & their orbiting/active weapons (1 in Solo, 2 in Local Co-op)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        List<Player> players = world.players();
        for (int i = 0; i < players.size(); i++) {
            Player pl = players.get(i);
            pl.renderWeapons(g);
            pl.render(g);
            if (world.isCoop()) {
                String tag = pl.playerIndex() == 1 ? "P1" : "P2";
                Color tagCol = pl.playerIndex() == 1 ? PixelUi.FROST : PixelUi.JADE;
                PixelUi.drawCentered(g, tag, Math.round(pl.x()), Math.round(pl.y() - 32f),
                        PixelUi.bold(11), tagCol);
            }
        }

        List<ChakramProjectile> chakrams = world.chakrams();
        for (int i = 0; i < chakrams.size(); i++) {
            ChakramProjectile ch = chakrams.get(i);
            if (cam.isVisible(ch.x(), ch.y(), ch.radius() + 36)) {
                ch.render(g);
            }
        }

        List<Projectile> playerProjectiles = world.playerProjectiles();
        for (int i = 0; i < playerProjectiles.size(); i++) {
            Projectile p = playerProjectiles.get(i);
            if (cam.isVisible(p.x(), p.y(), 40)) {
                p.render(g);
            }
        }

        List<EnemyProjectile> enemyProjectiles = world.enemyProjectiles();
        for (int i = 0; i < enemyProjectiles.size(); i++) {
            EnemyProjectile ep = enemyProjectiles.get(i);
            if (cam.isVisible(ep.x(), ep.y(), 40)) {
                ep.render(g);
            }
        }

        List<DamageNumber> damageNumbers = world.damageNumbers();
        for (int i = 0; i < damageNumbers.size(); i++) {
            damageNumbers.get(i).render(g);
        }

        g.setTransform(base);
        arenaRenderer.renderVignette(g, cam.width(), cam.height());
        renderOffscreenPointers(g, world, cam);
    }

    @Override
    public void renderHud(World world, int width, int height, int fps, boolean muted, Graphics2D g) {
        hudRenderer.render(g, width, height, world, fps, muted);
    }

    private static void renderOffscreenPointers(Graphics2D g, World world, Camera cam) {
        List<WorldPickup> pickups = world.pickups();
        for (int i = 0; i < pickups.size(); i++) {
            WorldPickup pk = pickups.get(i);
            if (pk instanceof SupplyChest) {
                drawPointerIfOffscreen(g, pk, cam, Palette.GOLD);
            } else if (pk instanceof FusionCore) {
                drawPointerIfOffscreen(g, pk, cam, PixelUi.MYTHIC);
            } else if (pk instanceof BlackMarketMerchant) {
                drawPointerIfOffscreen(g, pk, cam, PixelUi.AMETHYST);
            }
        }
        List<Enemy> enemies = world.enemies();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (e instanceof TreasureGoblin) {
                drawPointerIfOffscreen(g, e, cam, PixelUi.GOLD);
            }
        }
        List<CursedAltar> altars = world.altars();
        for (int i = 0; i < altars.size(); i++) {
            CursedAltar altar = altars.get(i);
            if (!altar.isCompleted()) {
                drawPointerIfOffscreen(g, altar, cam, Palette.ARCANE_VIOLET);
            }
        }
    }

    private static void drawPointerIfOffscreen(Graphics2D g, Entity target, Camera cam, Color fill) {
        if (!target.isAlive() || cam.isVisible(target.x(), target.y(), 18)) {
            return;
        }
        float cx = cam.width() / 2f;
        float cy = cam.height() / 2f;
        float dx = target.x() - (cam.left() + cx);
        float dy = target.y() - (cam.top() + cy);
        double angle = Math.atan2(dy, dx);
        float margin = 44f;
        float ax = Math.max(margin, Math.min(cam.width() - margin, cx + (float) Math.cos(angle) * (cx - margin)));
        float ay = Math.max(92f, Math.min(cam.height() - margin, cy + (float) Math.sin(angle) * (cy - margin)));

        AffineTransform old = g.getTransform();
        g.translate(ax, ay);
        g.rotate(angle);
        g.setColor(fill);
        g.fillPolygon(OFFSCREEN_ARROW);
        g.setColor(ARROW_OUTLINE);
        g.setStroke(ARROW_STROKE);
        g.drawPolygon(OFFSCREEN_ARROW);
        g.setTransform(old);
    }
}
