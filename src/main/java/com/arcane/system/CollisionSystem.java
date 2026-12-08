package com.arcane.system;

import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.ChakramProjectile;
import com.arcane.entity.CollisionMath;
import com.arcane.entity.EnemyProjectile;
import com.arcane.entity.Obstacle;
import com.arcane.entity.Player;
import com.arcane.entity.Projectile;
import com.arcane.entity.WorldPickup;
import com.arcane.entity.XpGem;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.status.BurnEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * Resolves all entity, chakram, obstacle, and pickup collisions each tick
 * using a {@link SpatialGrid} for fast enemy proximity queries.
 */
public final class CollisionSystem {
    private final SpatialGrid grid = new SpatialGrid();
    private final List<Enemy> candidates = new ArrayList<>(32);
    private final float burnDuration;
    private final float burnTick;
    private final int burnDps;

    public CollisionSystem(GameConfig cfg) {
        this.burnDuration = cfg.f("status.burn.duration");
        this.burnTick = cfg.f("status.burn.tick");
        this.burnDps = cfg.i("status.burn.dps");
    }

    /** Rebuilds the spatial grid and resolves collisions for {@code world}. */
    public void resolve(World world) {
        List<Enemy> enemies = world.enemies();
        grid.clear();
        for (int i = 0; i < enemies.size(); i++) {
            grid.insert(enemies.get(i));
        }

        // 1. Player projectiles vs enemies (with directional armor + Burn status)
        List<Projectile> projectiles = world.playerProjectiles();
        for (int i = 0; i < projectiles.size(); i++) {
            Projectile p = projectiles.get(i);
            if (!p.isAlive()) {
                continue;
            }
            grid.query(p.x(), p.y(), p.radius(), candidates);
            for (int j = 0; j < candidates.size(); j++) {
                Enemy e = candidates.get(j);
                if (!p.canHit(e)) {
                    continue;
                }
                p.registerHit(e);
                world.hurtEnemyFromProjectile(e, p.damage(), p.x(), p.y(),
                        p.dirX() * p.knockback(), p.dirY() * p.knockback());
                if (p.appliesBurn() && e.isAlive()) {
                    int tickDmg = Math.max(1, Math.round(burnDps * burnTick));
                    e.applyStatus(new BurnEffect(burnDuration, burnTick, tickDmg));
                }
                if (!p.isAlive()) {
                    break;
                }
            }
        }

        // 2. Returning Runic Chakrams vs enemies
        List<ChakramProjectile> chakrams = world.chakrams();
        for (int i = 0; i < chakrams.size(); i++) {
            ChakramProjectile c = chakrams.get(i);
            if (!c.isAlive()) {
                continue;
            }
            grid.query(c.x(), c.y(), c.radius(), candidates);
            for (int j = 0; j < candidates.size(); j++) {
                Enemy e = candidates.get(j);
                if (c.canHit(e)) {
                    c.onHit(e, world);
                }
            }
        }

        // 3. Gentle enemy separation
        for (int i = 0; i < enemies.size(); i++) {
            Enemy a = enemies.get(i);
            if (!a.isAlive()) {
                continue;
            }
            grid.query(a.x(), a.y(), a.radius(), candidates);
            for (int j = 0; j < candidates.size(); j++) {
                Enemy b = candidates.get(j);
                if (a == b || !b.isAlive()) {
                    continue;
                }
                float dx = a.x() - b.x();
                float dy = a.y() - b.y();
                float dist = (float) Math.hypot(dx, dy);
                float minDist = a.radius() + b.radius();
                if (dist > 0.001f && dist < minDist) {
                    float push = (minDist - dist) * 0.25f;
                    a.nudge((dx / dist) * push, (dy / dist) * push);
                }
            }
        }

        // 4. Stone pillars (Obstacles): push player & enemies out
        Player player = world.player();
        List<Obstacle> obstacles = world.obstacles();
        for (int i = 0; i < obstacles.size(); i++) {
            Obstacle ob = obstacles.get(i);
            pushPlayerFromObstacle(player, ob);
            grid.query(ob.x(), ob.y(), ob.radius(), candidates);
            for (int j = 0; j < candidates.size(); j++) {
                pushEnemyFromObstacle(candidates.get(j), ob);
            }
        }

        // 5. Enemies vs player contact damage
        if (!player.isDead() && !player.isInvulnerable()) {
            grid.query(player.x(), player.y(), player.radius(), candidates);
            for (int i = 0; i < candidates.size(); i++) {
                Enemy e = candidates.get(i);
                if (e.isAlive()) {
                    world.damagePlayer(e.contactDamage());
                    break;
                }
            }
        }

        // 6. Enemy projectiles vs obstacles & player
        List<EnemyProjectile> enemyProjectiles = world.enemyProjectiles();
        for (int i = 0; i < enemyProjectiles.size(); i++) {
            EnemyProjectile ep = enemyProjectiles.get(i);
            if (!ep.isAlive()) {
                continue;
            }
            boolean blocked = false;
            for (int k = 0; k < obstacles.size(); k++) {
                Obstacle ob = obstacles.get(k);
                if (CollisionMath.circlesOverlap(ep.x(), ep.y(), ep.radius(), ob.x(), ob.y(), ob.radius())) {
                    ep.kill();
                    blocked = true;
                    break;
                }
            }
            if (!blocked && CollisionMath.circlesOverlap(
                    ep.x(), ep.y(), ep.radius(), player.x(), player.y(), player.radius())) {
                ep.kill();
                world.damagePlayer(ep.damage());
            }
        }

        // 7. XP gems vs player pickup
        List<XpGem> gems = world.gems();
        for (int i = 0; i < gems.size(); i++) {
            XpGem gem = gems.get(i);
            if (!gem.isAlive()) {
                continue;
            }
            if (CollisionMath.circlesOverlap(gem.x(), gem.y(), gem.radius() + 6f, player.x(), player.y(), player.radius())) {
                gem.kill();
                world.collectXp(gem.value());
            }
        }

        // 8. World pickups (SupplyChest, MagnetOrb) vs player
        List<WorldPickup> pickups = world.pickups();
        for (int i = 0; i < pickups.size(); i++) {
            WorldPickup pk = pickups.get(i);
            if (!pk.isAlive()) {
                continue;
            }
            if (CollisionMath.circlesOverlap(pk.x(), pk.y(), pk.radius(), player.x(), player.y(), player.radius())) {
                pk.collect(world);
            }
        }
    }

    private static void pushPlayerFromObstacle(Player p, Obstacle ob) {
        float dx = p.x() - ob.x();
        float dy = p.y() - ob.y();
        float minDist = p.radius() + ob.radius();
        float d2 = dx * dx + dy * dy;
        if (d2 >= minDist * minDist) {
            return;
        }
        float d = (float) Math.sqrt(d2);
        if (d < 0.001f) {
            p.setPosition(ob.x() + minDist, ob.y());
        } else {
            p.setPosition(ob.x() + (dx / d) * minDist, ob.y() + (dy / d) * minDist);
        }
    }

    private static void pushEnemyFromObstacle(Enemy e, Obstacle ob) {
        float dx = e.x() - ob.x();
        float dy = e.y() - ob.y();
        float minDist = e.radius() + ob.radius();
        float d2 = dx * dx + dy * dy;
        if (d2 >= minDist * minDist) {
            return;
        }
        float d = (float) Math.sqrt(d2);
        if (d < 0.001f) {
            e.nudge(minDist, 0f);
        } else {
            float push = minDist - d;
            e.nudge((dx / d) * push, (dy / d) * push);
        }
    }

    public SpatialGrid grid() {
        return grid;
    }
}
