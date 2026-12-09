package com.arcane;

import com.arcane.audio.SoundManager;
import com.arcane.core.GameConfig;
import com.arcane.core.World;
import com.arcane.entity.CharacterClass;
import com.arcane.entity.FusionCore;
import com.arcane.entity.Player;
import com.arcane.entity.enemy.Enemy;
import com.arcane.fx.ArenaTheme;
import com.arcane.system.DifficultyMode;
import com.arcane.system.GameSettings;
import com.arcane.system.MetaProgression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies v3.0 2-Player Local Co-op partner revival and 5-Wave Boss Rush gauntlet. */
final class CoopAndBossRushTest {
    @Test
    void coopPartnerRevivesDownedAllyAndGameEndsOnlyWhenBothDead() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 404L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.STANDARD, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), true);

        assertTrue(world.isCoop());
        assertEquals(2, world.players().size());
        Player p1 = world.player();
        Player p2 = world.player2();
        assertNotNull(p2);
        assertNotEquals(p1.characterClass(), p2.characterClass());

        // Knock down P1 while P2 is alive -> NOT game over!
        world.damagePlayer(p1, p1.maxHp() + 500);
        assertTrue(p1.isDead());
        assertFalse(world.isGameOver(), "Co-op continues while P2 is still alive");

        // Move P2 onto P1's revive circle and wait 2.6 seconds
        p2.setPosition(p1.x() + 10f, p1.y());
        for (int i = 0; i < 160; i++) {
            world.update(1f / 60f);
        }
        assertFalse(p1.isDead(), "P2 standing on downed P1 for 2.5s should revive P1");
        assertTrue(p1.hp() >= p1.maxHp() / 2 - 2);
        assertTrue(p1.isInvulnerable(), "Revived Co-op teammate must gain 3.0s invulnerability");

        // After 2.5s (150 frames), P1 must STILL be invulnerable (full 3.0s protection)
        for (int i = 0; i < 150; i++) {
            world.update(1f / 60f);
        }
        assertTrue(p1.isInvulnerable(), "Revived teammate should remain invulnerable past 2.5s (until 3.0s)");

        // Advance past 3.0s (total > 3.2s) to clear i-frames, then kill both players
        for (int i = 0; i < 45; i++) {
            world.update(1f / 60f);
        }
        assertFalse(p1.isInvulnerable());
        world.damagePlayer(p1, p1.maxHp() + 500);
        world.damagePlayer(p2, p2.maxHp() + 500);
        assertTrue(world.isGameOver(), "Game ends when both players fall");
    }

    @Test
    void bossRushProgressesThroughFiveWavesAndWinsOnWaveFive() {
        GameConfig cfg = GameConfig.loadDefault();
        World world = new World(cfg, 505L, CharacterClass.ARCANIST, ArenaTheme.OBSIDIAN_SANCTUM,
                DifficultyMode.BOSS_RUSH, MetaProgression.inMemory(), SoundManager.disabled(),
                GameSettings.inMemory(), false);

        // Advance past initial 1.2s intermission -> Wave 1 spawns Crimson Lich
        for (int i = 0; i < 90; i++) {
            world.update(1f / 60f);
        }
        assertEquals(1, world.spawner().bossRushWave());
        assertNotNull(world.activeMiniBoss());

        // Defeat Wave 1 boss -> intermission spawns FusionCore + SupplyChest + XP
        world.activeMiniBoss().takeDamage(999999);
        world.update(1f / 60f);
        boolean hasCore = world.pickups().stream().anyMatch(pk -> pk instanceof FusionCore);
        assertTrue(hasCore, "Boss Rush intermission should drop a FusionCore");
        assertFalse(world.isVictory());

        // Fast-forward through Waves 2..5
        for (int expectedWave = 2; expectedWave <= 5; expectedWave++) {
            world.player().heal(world.player().maxHp());
            world.player().grantInvulnerability(5.0f);
            for (int f = 0; f < 240 && world.spawner().bossRushWave() < expectedWave; f++) {
                world.update(1f / 60f);
            }
            assertFalse(world.isGameOver(), "AFK test player should stay alive during Boss Rush intermission");
            assertEquals(expectedWave, world.spawner().bossRushWave());
            // Eliminate all bosses in this wave
            for (Enemy e : List.copyOf(world.enemies())) {
                if (e.isBoss() || e.isMiniBoss()) {
                    e.takeDamage(999999);
                }
            }
            world.update(1f / 60f);
        }

        assertTrue(world.spawner().isBossRushComplete());
        assertTrue(world.isVictory(), "Clearing Wave 5 in Boss Rush triggers Victory");
    }
}
