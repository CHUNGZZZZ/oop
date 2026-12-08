package com.arcane.system;

import com.arcane.entity.CharacterClass;
import com.arcane.fx.ArenaTheme;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Caretaker for {@link RunSnapshot} Mementos, persisting suspended runs to disk
 * or in-memory for tests.
 */
public final class SaveManager {
    private final Path file;
    private RunSnapshot memorySnapshot;

    /** Creates an in-memory save manager (zero disk I/O for headless tests). */
    public static SaveManager inMemory() {
        return new SaveManager(null);
    }

    /** Uses the default user-home mid-run save file. */
    public SaveManager() {
        this(Paths.get(System.getProperty("user.home"), ".arcane-survivors-save.properties"));
    }

    /** Uses an explicit path (injectable for unit tests). */
    public SaveManager(Path file) {
        this.file = file;
    }

    /** True if a suspended run snapshot is currently stored. */
    public boolean hasSave() {
        if (file == null) {
            return memorySnapshot != null;
        }
        return Files.exists(file);
    }

    /** Stores {@code snapshot} to disk (or memory when created with {@link #inMemory()}). */
    public void save(RunSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        if (file == null) {
            memorySnapshot = snapshot;
            return;
        }
        Properties p = new Properties();
        p.setProperty("seed", Long.toString(snapshot.seed()));
        p.setProperty("characterClass", snapshot.characterClass().name());
        p.setProperty("arenaTheme", snapshot.arenaTheme().name());
        p.setProperty("difficulty", snapshot.difficulty().name());
        p.setProperty("elapsedTime", String.format(Locale.ROOT, "%.3f", snapshot.elapsedTime()));
        p.setProperty("kills", Integer.toString(snapshot.kills()));
        p.setProperty("runGold", Integer.toString(snapshot.runGold()));
        p.setProperty("bossDefeated", Boolean.toString(snapshot.bossDefeated()));
        p.setProperty("playerX", String.format(Locale.ROOT, "%.2f", snapshot.playerX()));
        p.setProperty("playerY", String.format(Locale.ROOT, "%.2f", snapshot.playerY()));
        p.setProperty("hp", Integer.toString(snapshot.hp()));
        p.setProperty("maxHp", Integer.toString(snapshot.maxHp()));
        p.setProperty("speed", String.format(Locale.ROOT, "%.3f", snapshot.speed()));
        p.setProperty("magnet", String.format(Locale.ROOT, "%.3f", snapshot.magnet()));
        p.setProperty("damageMultiplier", String.format(Locale.ROOT, "%.4f", snapshot.damageMultiplier()));
        p.setProperty("level", Integer.toString(snapshot.level()));
        p.setProperty("xp", Integer.toString(snapshot.xp()));

        StringBuilder wSb = new StringBuilder();
        for (RunSnapshot.WeaponRecord w : snapshot.weapons()) {
            if (wSb.length() > 0) {
                wSb.append(';');
            }
            wSb.append(w.id()).append(':').append(w.level()).append(':').append(w.evolved());
        }
        p.setProperty("weapons", wSb.toString());
        p.setProperty("passives", String.join(",", snapshot.passives()));

        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Arcane Survivors Mid-Run Save");
            }
        } catch (IOException ignored) {
            // Non-fatal if path is read-only.
        }
    }

    /** Loads the stored {@link RunSnapshot}, or null if missing/corrupt. */
    public RunSnapshot load() {
        if (file == null) {
            return memorySnapshot;
        }
        if (!Files.exists(file)) {
            return null;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
            long seed = Long.parseLong(p.getProperty("seed", "1"));
            CharacterClass cls = CharacterClass.valueOf(p.getProperty("characterClass", CharacterClass.ARCANIST.name()));
            ArenaTheme theme = ArenaTheme.valueOf(p.getProperty("arenaTheme", ArenaTheme.OBSIDIAN_SANCTUM.name()));
            DifficultyMode diff = DifficultyMode.valueOf(p.getProperty("difficulty", DifficultyMode.STANDARD.name()));
            float elapsed = Float.parseFloat(p.getProperty("elapsedTime", "0"));
            int kills = Integer.parseInt(p.getProperty("kills", "0"));
            int runGold = Integer.parseInt(p.getProperty("runGold", "0"));
            boolean bossDefeated = Boolean.parseBoolean(p.getProperty("bossDefeated", "false"));
            float px = Float.parseFloat(p.getProperty("playerX", "1500"));
            float py = Float.parseFloat(p.getProperty("playerY", "1500"));
            int hp = Integer.parseInt(p.getProperty("hp", "100"));
            int maxHp = Integer.parseInt(p.getProperty("maxHp", "100"));
            float speed = Float.parseFloat(p.getProperty("speed", "220"));
            float magnet = Float.parseFloat(p.getProperty("magnet", "110"));
            float dmgMult = Float.parseFloat(p.getProperty("damageMultiplier", "1.0"));
            int level = Integer.parseInt(p.getProperty("level", "1"));
            int xp = Integer.parseInt(p.getProperty("xp", "0"));

            List<RunSnapshot.WeaponRecord> weapons = new ArrayList<>();
            String rawW = p.getProperty("weapons", "").trim();
            if (!rawW.isEmpty()) {
                for (String token : rawW.split(";")) {
                    String[] parts = token.split(":");
                    if (parts.length == 3) {
                        weapons.add(new RunSnapshot.WeaponRecord(
                                parts[0],
                                Integer.parseInt(parts[1]),
                                Boolean.parseBoolean(parts[2])));
                    }
                }
            }

            List<String> passives = new ArrayList<>();
            String rawP = p.getProperty("passives", "").trim();
            if (!rawP.isEmpty()) {
                passives.addAll(Arrays.asList(rawP.split(",")));
            }

            return new RunSnapshot(seed, cls, theme, diff, elapsed, kills, runGold, bossDefeated,
                    px, py, hp, maxHp, speed, magnet, dmgMult, level, xp, weapons, passives);
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    /** Removes any stored save once a run ends or is resumed. */
    public void clear() {
        memorySnapshot = null;
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
            }
        }
    }
}
