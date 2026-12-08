package com.arcane.system;

import com.arcane.entity.enemy.BossGolem;
import com.arcane.entity.enemy.Enemy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight synchronous Observer / pub-sub bus connecting gameplay events
 * (enemy death, player damage, boss slam, level up) to FX, XP, and scoring.
 */
public final class EventBus {
    /** Typed event callback. */
    @FunctionalInterface
    public interface Listener<T> {
        void onEvent(T event);
    }

    /** Fired once when an enemy dies. */
    public record EnemyKilledEvent(Enemy enemy, float x, float y, int xpValue, boolean isBoss) {}

    /** Fired when the player takes damage. */
    public record PlayerDamagedEvent(int amount, int remainingHp) {}

    /** Fired when the Boss Golem completes a ground slam. */
    public record BossSlamEvent(float x, float y, float radius) {}

    /** Fired when the Boss Golem enters the arena. */
    public record BossSpawnedEvent(BossGolem boss) {}

    /** Fired when the player reaches a new experience level. */
    public record LevelUpEvent(int newLevel) {}

    /** Fired when the player collects a golden supply chest. */
    public record ChestOpenedEvent(float x, float y, String rewardText) {}

    /** Fired when a magnet orb pulls every XP crystal on the map. */
    public record MagnetTriggeredEvent(float x, float y) {}

    /** Fired when a weapon evolves into its ultimate form. */
    public record WeaponEvolvedEvent(String newName) {}

    private final Map<Class<?>, List<Listener<?>>> listeners = new HashMap<>();

    /** Registers {@code listener} for events of {@code eventType}. */
    public <T> void subscribe(Class<T> eventType, Listener<T> listener) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
    }

    /** Delivers {@code event} to every registered listener for its concrete type. */
    @SuppressWarnings("unchecked")
    public <T> void publish(T event) {
        List<Listener<?>> list = listeners.get(event.getClass());
        if (list == null) {
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            ((Listener<T>) list.get(i)).onEvent(event);
        }
    }
}
