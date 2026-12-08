package com.arcane.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Manages real 16-bit PCM WAV sound effects (13 cues) and seamless looping BGM
 * tracks (battle & boss), falling back cleanly to procedural PCM synthesis if
 * audio resources or host audio hardware are unavailable.
 */
public final class SoundManager {
    public enum BgmTrack { NONE, BATTLE, BOSS }

    private static final float SAMPLE_RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private static final int CLIP_POOL_SIZE = 2;

    private final boolean enabled;
    private volatile boolean muted;
    private volatile int sfxVolume = 100;
    private volatile int bgmVolume = 75;
    private volatile BgmTrack activeBgm = BgmTrack.NONE;

    private final Object audioLock = new Object();
    private final BlockingQueue<SoundEffect> sfxQueue;
    private final Map<SoundEffect, Long> lastPlayedNs = new EnumMap<>(SoundEffect.class);
    private final Map<SoundEffect, Clip[]> wavClips = new EnumMap<>(SoundEffect.class);
    private final Map<SoundEffect, Integer> clipCursor = new EnumMap<>(SoundEffect.class);
    private Clip bgmBattleClip;
    private Clip bgmBossClip;

    private int gemCombo;
    private long lastGemNs;

    private SoundManager(boolean enabled) {
        this.enabled = enabled;
        this.muted = !enabled;
        if (enabled) {
            this.sfxQueue = new LinkedBlockingQueue<>(32);
            Thread worker = new Thread(this::audioLoop, "arcane-audio");
            worker.setDaemon(true);
            worker.start();
        } else {
            this.sfxQueue = null;
        }
    }

    /** Creates an active audio manager backed by a daemon mixer thread. */
    public static SoundManager createEnabled() {
        return new SoundManager(true);
    }

    /** Creates a silent no-op sound manager (for headless tests and screenshots). */
    public static SoundManager disabled() {
        return new SoundManager(false);
    }

    /** Verifies all 13 SFX WAVs and 2 BGM WAVs exist on the classpath (no audio hardware needed). */
    public static boolean hasAllWavAssets() {
        for (SoundEffect fx : SoundEffect.values()) {
            try (InputStream in = SoundManager.class.getResourceAsStream(sfxPath(fx))) {
                if (in == null) {
                    return false;
                }
            } catch (IOException e) {
                return false;
            }
        }
        for (String bgm : new String[]{"/assets/audio/bgm_battle.wav", "/assets/audio/bgm_boss.wav"}) {
            try (InputStream in = SoundManager.class.getResourceAsStream(bgm)) {
                if (in == null) {
                    return false;
                }
            } catch (IOException e) {
                return false;
            }
        }
        return true;
    }

    /** Toggles mute state (pausing/resuming active BGM) and returns the new muted status. */
    public boolean toggleMute() {
        muted = !muted;
        if (enabled) {
            syncBgmPlayback();
        }
        return muted;
    }

    public boolean isMuted() {
        return muted;
    }

    /** Sets SFX volume percentage (0..100) and updates preloaded SFX clips immediately. */
    public void setSfxVolume(int pct) {
        this.sfxVolume = Math.max(0, Math.min(100, pct));
        float gainDb = volumeToGainDb(this.sfxVolume, -3.5f);
        synchronized (audioLock) {
            for (Clip[] pool : wavClips.values()) {
                for (Clip c : pool) {
                    applyGain(c, gainDb);
                }
            }
        }
    }

    /** Sets BGM volume percentage (0..100) and updates looping BGM clips immediately. */
    public void setBgmVolume(int pct) {
        this.bgmVolume = Math.max(0, Math.min(100, pct));
        float gainDb = volumeToGainDb(this.bgmVolume, -10.0f);
        synchronized (audioLock) {
            applyGain(bgmBattleClip, gainDb);
            applyGain(bgmBossClip, gainDb);
        }
        if (enabled) {
            syncBgmPlayback();
        }
    }

    public int sfxVolume() {
        return sfxVolume;
    }

    public int bgmVolume() {
        return bgmVolume;
    }

    private static float volumeToGainDb(int pct, float baseDb) {
        if (pct <= 0) {
            return -80f;
        }
        return baseDb + (float) (20.0 * Math.log10(pct / 100.0));
    }

    private static void applyGain(Clip clip, float gainDb) {
        if (clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), gainDb));
            gain.setValue(clamped);
        }
    }

    /** Switches background music mode (no-op if unchanged or disabled). */
    public void setBgm(BgmTrack track) {
        if (!enabled || track == null || track == activeBgm) {
            return;
        }
        activeBgm = track;
        syncBgmPlayback();
    }

    /** Plays {@code effect} if enabled, unmuted, and past its per-cue cooldown. */
    public void play(SoundEffect effect) {
        if (!enabled || muted || sfxVolume <= 0 || sfxQueue == null || effect == null) {
            return;
        }
        synchronized (audioLock) {
            long now = System.nanoTime();
            long minIntervalNs = minIntervalNs(effect);
            Long prev = lastPlayedNs.get(effect);
            if (prev != null && now - prev < minIntervalNs) {
                return;
            }
            lastPlayedNs.put(effect, now);
        }
        sfxQueue.offer(effect);
    }

    private void syncBgmPlayback() {
        synchronized (audioLock) {
            if (muted || bgmVolume <= 0 || activeBgm == BgmTrack.NONE) {
                stopClip(bgmBattleClip);
                stopClip(bgmBossClip);
                return;
            }
            if (activeBgm == BgmTrack.BATTLE) {
                stopClip(bgmBossClip);
                loopClip(bgmBattleClip);
            } else {
                stopClip(bgmBattleClip);
                loopClip(bgmBossClip);
            }
        }
    }

    private static void stopClip(Clip c) {
        if (c != null && c.isRunning()) {
            c.stop();
        }
    }

    private static void loopClip(Clip c) {
        if (c != null && !c.isRunning()) {
            c.setFramePosition(0);
            c.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    private static String sfxPath(SoundEffect effect) {
        return switch (effect) {
            case SHOOT -> "/assets/audio/sfx_shoot.wav";
            case GEM -> "/assets/audio/sfx_gem.wav";
            case LEVEL_UP -> "/assets/audio/sfx_level_up.wav";
            case DASH -> "/assets/audio/sfx_dash.wav";
            case HURT -> "/assets/audio/sfx_hurt.wav";
            case BOSS_SLAM -> "/assets/audio/sfx_boss_slam.wav";
            case EVOLVE -> "/assets/audio/sfx_evolve.wav";
            case CHEST -> "/assets/audio/sfx_chest.wav";
            case ULTIMATE -> "/assets/audio/sfx_ultimate.wav";
            case EXPLOSION -> "/assets/audio/sfx_explosion.wav";
            case WARNING -> "/assets/audio/sfx_warning.wav";
            case VICTORY -> "/assets/audio/sfx_victory.wav";
            case GAME_OVER -> "/assets/audio/sfx_game_over.wav";
        };
    }

    private void preloadWavAudio() {
        for (SoundEffect fx : SoundEffect.values()) {
            byte[] wavBytes = readResourceBytes(sfxPath(fx));
            if (wavBytes == null) {
                continue;
            }
            Clip[] pool = new Clip[CLIP_POOL_SIZE];
            boolean ok = true;
            for (int i = 0; i < CLIP_POOL_SIZE; i++) {
                Clip c = openClip(wavBytes, -3.5f);
                if (c == null) {
                    ok = false;
                    break;
                }
                pool[i] = c;
            }
            if (ok) {
                synchronized (audioLock) {
                    wavClips.put(fx, pool);
                    clipCursor.put(fx, 0);
                }
            }
        }
        byte[] battleWav = readResourceBytes("/assets/audio/bgm_battle.wav");
        Clip battle = battleWav != null ? openClip(battleWav, volumeToGainDb(bgmVolume, -10.0f)) : null;
        byte[] bossWav = readResourceBytes("/assets/audio/bgm_boss.wav");
        Clip boss = bossWav != null ? openClip(bossWav, volumeToGainDb(bgmVolume, -10.0f)) : null;
        synchronized (audioLock) {
            bgmBattleClip = battle;
            bgmBossClip = boss;
        }
        syncBgmPlayback();
    }

    private static byte[] readResourceBytes(String path) {
        try (InputStream in = SoundManager.class.getResourceAsStream(path)) {
            return in != null ? in.readAllBytes() : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static Clip openClip(byte[] wavBytes, float gainDb) {
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wavBytes))) {
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), gainDb));
                gain.setValue(clamped);
            }
            return clip;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException | IllegalArgumentException | SecurityException e) {
            return null;
        }
    }

    private static long minIntervalNs(SoundEffect effect) {
        return switch (effect) {
            case SHOOT -> 95_000_000L;
            case GEM -> 55_000_000L;
            case HURT -> 120_000_000L;
            default -> 40_000_000L;
        };
    }

    private void audioLoop() {
        preloadWavAudio();
        SourceDataLine synthLine = null;
        try {
            synthLine = AudioSystem.getSourceDataLine(FORMAT);
            synthLine.open(FORMAT, 4096);
            synthLine.start();
        } catch (LineUnavailableException | SecurityException | IllegalArgumentException ignored) {
            synthLine = null;
        }

        try {
            while (true) {
                SoundEffect effect = sfxQueue.take();
                Clip clip = null;
                synchronized (audioLock) {
                    Clip[] pool = wavClips.get(effect);
                    if (pool != null && pool.length > 0) {
                        int idx = clipCursor.getOrDefault(effect, 0);
                        clip = pool[idx];
                        clipCursor.put(effect, (idx + 1) % pool.length);
                    }
                }
                if (clip != null) {
                    try {
                        if (clip.isRunning()) {
                            clip.stop();
                        }
                        clip.setFramePosition(0);
                        clip.start();
                    } catch (RuntimeException ignored) {
                        // Ignore transient mixer/device state errors
                    }
                    continue;
                }
                if (synthLine != null) {
                    byte[] pcm = synthesize(effect, System.nanoTime());
                    if (pcm != null) {
                        synthLine.write(pcm, 0, pcm.length);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (synthLine != null) {
                synthLine.close();
            }
        }
    }

    private byte[] synthesize(SoundEffect effect, long nowNs) {
        return switch (effect) {
            case SHOOT -> sweep(560, 220, 0.08f, 0.18f, Wave.TRIANGLE);
            case GEM -> {
                if (nowNs - lastGemNs > 900_000_000L) {
                    gemCombo = 0;
                } else {
                    gemCombo = Math.min(12, gemCombo + 1);
                }
                lastGemNs = nowNs;
                float baseFreq = 520f + gemCombo * 38f;
                yield sweep(baseFreq, baseFreq * 1.28f, 0.06f, 0.16f, Wave.SINE);
            }
            case DASH -> sweep(240, 720, 0.11f, 0.22f, Wave.NOISE_SWEEP);
            case HURT -> sweep(190, 75, 0.14f, 0.28f, Wave.SQUARE);
            case BOSS_SLAM -> sweep(120, 38, 0.34f, 0.38f, Wave.NOISE_SWEEP);
            case LEVEL_UP -> chord(new float[]{440f, 554.37f, 659.25f, 880f}, 0.07f, 0.22f);
            case EVOLVE -> chord(new float[]{523.25f, 659.25f, 783.99f, 1046.5f}, 0.085f, 0.25f);
            case CHEST -> chord(new float[]{587.33f, 739.99f, 880f}, 0.075f, 0.22f);
            case ULTIMATE -> chord(new float[]{330f, 440f, 659.25f, 880f, 1174.66f}, 0.065f, 0.28f);
            case EXPLOSION -> sweep(160, 42, 0.24f, 0.34f, Wave.NOISE_SWEEP);
            case WARNING -> chord(new float[]{293.66f, 220f, 293.66f}, 0.09f, 0.22f);
            case VICTORY -> chord(new float[]{523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f}, 0.11f, 0.26f);
            case GAME_OVER -> chord(new float[]{392f, 349.23f, 293.66f, 220f}, 0.14f, 0.24f);
        };
    }

    private enum Wave {
        SINE, TRIANGLE, SQUARE, NOISE_SWEEP
    }

    private static byte[] sweep(float fStart, float fEnd, float seconds, float volume, Wave wave) {
        int samples = Math.max(1, Math.round(SAMPLE_RATE * seconds));
        byte[] buf = new byte[samples * 2];
        double phase = 0.0;
        long seed = 1337L;
        for (int i = 0; i < samples; i++) {
            float t = i / (float) samples;
            float freq = fStart + (fEnd - fStart) * t;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double raw = switch (wave) {
                case SINE -> Math.sin(phase);
                case TRIANGLE -> 2.0 * Math.abs(2.0 * ((phase / (2.0 * Math.PI)) % 1.0) - 1.0) - 1.0;
                case SQUARE -> Math.sin(phase) >= 0 ? 0.6 : -0.6;
                case NOISE_SWEEP -> {
                    seed = seed * 6364136223846793005L + 1L;
                    double noise = ((seed >> 33) & 0xffff) / 32768.0 - 1.0;
                    yield 0.65 * Math.sin(phase) + 0.35 * noise;
                }
            };
            float env = (1f - t) * Math.min(1f, i / (SAMPLE_RATE * 0.008f));
            short val = (short) Math.max(-32767, Math.min(32767, raw * env * volume * 32767));
            buf[i * 2] = (byte) (val & 0xff);
            buf[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return buf;
    }

    private static byte[] chord(float[] freqs, float noteSec, float volume) {
        int perNote = Math.max(1, Math.round(SAMPLE_RATE * noteSec));
        byte[] out = new byte[freqs.length * perNote * 2];
        for (int n = 0; n < freqs.length; n++) {
            byte[] seg = sweep(freqs[n], freqs[n] * 1.02f, noteSec, volume, Wave.TRIANGLE);
            System.arraycopy(seg, 0, out, n * perNote * 2, seg.length);
        }
        return out;
    }
}
