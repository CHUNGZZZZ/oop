package com.arcane.system;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Persistent player preferences: separate SFX/BGM volumes (0..100%),
 * screen shake toggle, and floating damage numbers toggle.
 */
public final class GameSettings {
    private final Path file;
    private int sfxVolume = 100;
    private int bgmVolume = 75;
    private boolean screenShake = true;
    private boolean showDamageNumbers = true;

    public static GameSettings inMemory() {
        return new GameSettings(null);
    }

    public GameSettings() {
        this(Paths.get(System.getProperty("user.home"), ".arcane-survivors-settings.properties"));
    }

    public GameSettings(Path file) {
        this.file = file;
        load();
    }

    public void load() {
        if (file == null || !Files.exists(file)) {
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
            sfxVolume = clampPct(Integer.parseInt(p.getProperty("sfxVolume", "100")));
            bgmVolume = clampPct(Integer.parseInt(p.getProperty("bgmVolume", "75")));
            screenShake = Boolean.parseBoolean(p.getProperty("screenShake", "true"));
            showDamageNumbers = Boolean.parseBoolean(p.getProperty("showDamageNumbers", "true"));
        } catch (IOException | NumberFormatException ignored) {
            // Keep safe defaults.
        }
    }

    public void save() {
        if (file == null) {
            return;
        }
        Properties p = new Properties();
        p.setProperty("sfxVolume", Integer.toString(sfxVolume));
        p.setProperty("bgmVolume", Integer.toString(bgmVolume));
        p.setProperty("screenShake", Boolean.toString(screenShake));
        p.setProperty("showDamageNumbers", Boolean.toString(showDamageNumbers));
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Arcane Survivors Settings");
            }
        } catch (IOException ignored) {
            // Non-fatal.
        }
    }

    public int sfxVolume() {
        return sfxVolume;
    }

    public int bgmVolume() {
        return bgmVolume;
    }

    public boolean screenShake() {
        return screenShake;
    }

    public boolean showDamageNumbers() {
        return showDamageNumbers;
    }

    public void setSfxVolume(int pct) {
        this.sfxVolume = clampPct(pct);
        save();
    }

    public void setBgmVolume(int pct) {
        this.bgmVolume = clampPct(pct);
        save();
    }

    public void adjustSfxVolume(int delta) {
        setSfxVolume(sfxVolume + delta);
    }

    public void adjustBgmVolume(int delta) {
        setBgmVolume(bgmVolume + delta);
    }

    public boolean toggleScreenShake() {
        screenShake = !screenShake;
        save();
        return screenShake;
    }

    public boolean toggleDamageNumbers() {
        showDamageNumbers = !showDamageNumbers;
        save();
        return showDamageNumbers;
    }

    private static int clampPct(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
