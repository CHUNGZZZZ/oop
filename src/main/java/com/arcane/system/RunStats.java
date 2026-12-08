package com.arcane.system;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tracks per-weapon damage dealt during a single run for the end-of-run
 * damage breakdown chart.
 */
public final class RunStats {
    private final Map<String, Integer> damageByWeapon = new HashMap<>();
    private int totalDamage;

    public void recordDamage(String sourceId, int amount) {
        if (amount <= 0) {
            return;
        }
        String key = (sourceId == null || sourceId.isBlank()) ? "other" : sourceId;
        damageByWeapon.merge(key, amount, Integer::sum);
        totalDamage += amount;
    }

    public int totalDamage() {
        return totalDamage;
    }

    public int damageFor(String sourceId) {
        return damageByWeapon.getOrDefault(sourceId, 0);
    }

    /** Returns entries sorted from highest damage to lowest. */
    public List<Map.Entry<String, Integer>> sortedBreakdown() {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(damageByWeapon.entrySet());
        list.sort(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry::getKey));
        return list;
    }
}
