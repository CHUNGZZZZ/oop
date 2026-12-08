package com.arcane.system;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Persists high scores (best survival time, kills, level, victories) to a
 * properties file. The file path is injectable for deterministic tests.
 */
public final class ScoreManager {
    private final Path file;
    private float bestTime;
    private int bestKills;
    private int bestLevel = 1;
    private int victories;

    /** Uses the default user-home record file. */
    public ScoreManager() {
        this(Paths.get(System.getProperty("user.home"), ".arcane-survivors-highscore.properties"));
    }

    /** Uses an explicit file path (useful in tests and isolated runs). */
    public ScoreManager(Path file) {
        this.file = file;
        load();
    }

    /** Loads existing records if the file is present. */
    public void load() {
        if (!Files.exists(file)) {
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
            bestTime = Float.parseFloat(p.getProperty("bestTime", "0"));
            bestKills = Integer.parseInt(p.getProperty("bestKills", "0"));
            bestLevel = Math.max(1, Integer.parseInt(p.getProperty("bestLevel", "1")));
            victories = Integer.parseInt(p.getProperty("victories", "0"));
        } catch (IOException | NumberFormatException ignored) {
            // Keep safe defaults if file is unreadable or malformed.
        }
    }

    /**
     * Records a completed run and saves to disk.
     *
     * @return true if a new best survival time or first/new victory was achieved
     */
    public boolean recordRun(float survivedSec, int kills, int level, boolean victory) {
        boolean newBest = survivedSec > bestTime || (victory && victories == 0);
        if (survivedSec > bestTime) {
            bestTime = survivedSec;
        }
        if (kills > bestKills) {
            bestKills = kills;
        }
        if (level > bestLevel) {
            bestLevel = level;
        }
        if (victory) {
            victories++;
        }
        save();
        return newBest;
    }

    /** Resets all lifetime records back to a fresh profile and persists to disk. */
    public void resetAll() {
        bestTime = 0f;
        bestKills = 0;
        bestLevel = 1;
        victories = 0;
        save();
    }

    private void save() {
        Properties p = new Properties();
        p.setProperty("bestTime", String.format(java.util.Locale.ROOT, "%.2f", bestTime));
        p.setProperty("bestKills", Integer.toString(bestKills));
        p.setProperty("bestLevel", Integer.toString(bestLevel));
        p.setProperty("victories", Integer.toString(victories));
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Arcane Survivors High Scores");
            }
        } catch (IOException ignored) {
            // Non-fatal if user directory is read-only.
        }
    }

    public float bestTime() {
        return bestTime;
    }

    public int bestKills() {
        return bestKills;
    }

    public int bestLevel() {
        return bestLevel;
    }

    public int victories() {
        return victories;
    }
}
