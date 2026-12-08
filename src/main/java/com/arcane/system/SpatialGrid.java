package com.arcane.system;

import com.arcane.entity.CollisionMath;
import com.arcane.entity.enemy.Enemy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spatial hash grid partitioning the arena into fixed square cells so circle
 * queries touch only nearby enemies instead of scanning the entire horde.
 */
public final class SpatialGrid {
    private static final float DEFAULT_CELL_SIZE = 128f;

    private final float cellSize;
    private final Map<Long, List<Enemy>> cells = new HashMap<>();
    private final List<List<Enemy>> listPool = new ArrayList<>();
    private int usedLists;
    private float maxRadius;

    /** Creates a grid with the default 128px cell size. */
    public SpatialGrid() {
        this(DEFAULT_CELL_SIZE);
    }

    /** Creates a grid with a custom {@code cellSize} in pixels. */
    public SpatialGrid(float cellSize) {
        if (cellSize <= 0f) {
            throw new IllegalArgumentException("cellSize must be positive");
        }
        this.cellSize = cellSize;
    }

    /** Empties all cells while retaining backing lists for zero-GC rebuilds. */
    public void clear() {
        for (int i = 0; i < usedLists; i++) {
            listPool.get(i).clear();
        }
        cells.clear();
        usedLists = 0;
        maxRadius = 0f;
    }

    /** Inserts an alive enemy into the single cell containing its centre. */
    public void insert(Enemy enemy) {
        if (enemy == null || !enemy.isAlive()) {
            return;
        }
        int cx = cellCoord(enemy.x());
        int cy = cellCoord(enemy.y());
        long key = pack(cx, cy);
        List<Enemy> bucket = cells.get(key);
        if (bucket == null) {
            bucket = borrowList();
            cells.put(key, bucket);
        }
        bucket.add(enemy);
        if (enemy.radius() > maxRadius) {
            maxRadius = enemy.radius();
        }
    }

    /**
     * Finds every alive enemy whose circle overlaps {@code (x, y, radius)} and
     * appends them to {@code out}. Clears {@code out} first.
     */
    public void query(float x, float y, float radius, List<Enemy> out) {
        out.clear();
        float expand = radius + maxRadius;
        int minX = cellCoord(x - expand);
        int maxX = cellCoord(x + expand);
        int minY = cellCoord(y - expand);
        int maxY = cellCoord(y + expand);

        for (int cy = minY; cy <= maxY; cy++) {
            for (int cx = minX; cx <= maxX; cx++) {
                List<Enemy> bucket = cells.get(pack(cx, cy));
                if (bucket == null) {
                    continue;
                }
                for (int i = 0; i < bucket.size(); i++) {
                    Enemy e = bucket.get(i);
                    if (e.isAlive() && CollisionMath.circlesOverlap(x, y, radius, e.x(), e.y(), e.radius())) {
                        out.add(e);
                    }
                }
            }
        }
    }

    private List<Enemy> borrowList() {
        if (usedLists < listPool.size()) {
            return listPool.get(usedLists++);
        }
        List<Enemy> list = new ArrayList<>(8);
        listPool.add(list);
        usedLists++;
        return list;
    }

    private int cellCoord(float v) {
        return (int) Math.floor(v / cellSize);
    }

    private static long pack(int cx, int cy) {
        return ((long) cx << 32) | (cy & 0xffffffffL);
    }
}
