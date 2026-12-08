package com.arcane;

import com.arcane.core.GameConfig;
import com.arcane.entity.CollisionMath;
import com.arcane.entity.enemy.Enemy;
import com.arcane.entity.enemy.EnemyFactory;
import com.arcane.entity.enemy.EnemyType;
import com.arcane.system.SpatialGrid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollisionTest {
    private final GameConfig cfg = GameConfig.loadDefault();

    @Test
    void circlesOverlapHandlesTouchingAndSeparatedCircles() {
        assertTrue(CollisionMath.circlesOverlap(0f, 0f, 10f, 15f, 0f, 5f));
        assertTrue(CollisionMath.circlesOverlap(0f, 0f, 10f, 5f, 5f, 10f));
        assertFalse(CollisionMath.circlesOverlap(0f, 0f, 10f, 25f, 0f, 10f));
    }

    @Test
    void spatialGridQueriesAcrossCellBoundariesWithoutDuplicates() {
        EnemyFactory factory = new EnemyFactory(cfg);
        SpatialGrid grid = new SpatialGrid(128f);

        // Enemy sits just inside cell (0,0) near boundary (128,128); boss radius reaches further
        Enemy nearCorner = factory.create(EnemyType.SLIME, 127.5f, 127.5f, 1f);
        Enemy acrossEdge = factory.create(EnemyType.BOSS_GOLEM, 145f, 130f, 1f);
        Enemy farAway = factory.create(EnemyType.SLIME, 600f, 600f, 1f);

        grid.insert(nearCorner);
        grid.insert(acrossEdge);
        grid.insert(farAway);

        List<Enemy> hits = new ArrayList<>();
        grid.query(130f, 130f, 8f, hits);

        assertEquals(2, hits.size());
        assertTrue(hits.contains(nearCorner));
        assertTrue(hits.contains(acrossEdge));
        assertFalse(hits.contains(farAway));
    }
}
