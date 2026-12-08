package com.arcane.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Pure-Java procedural PCM synthesizer using {@code javax.sound.sampled}.
 * Runs synthesis on a single daemon audio thread with per-effect cooldowns and
 * graceful fallback when audio hardware is unavailable or muted.
 */
public final class SoundManager {
    private static final float SAMPLE_RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private final boolean enabled;
    private volatile boolean muted;
    private final BlockingQueue<byte[]> queue;
    private final Map<SoundEffect, Long> lastPlayedNs = new EnumMap<>(SoundEffect.class);
    private int gemCombo;
    private long lastGemNs;

    private SoundManager(boolean enabled) {
        this.enabled = enabled;
        this.muted = !enabled;
        if (enabled) {
            this.queue = new LinkedBlockingQueue<>(24);
            Thread worker = new Thread(this::audioLoop, "arcane-audio");
            worker.setDaemon(true);
            worker.start();
        } else {
            this.queue = null;
        }
    }

    /** Creates an active audio synthesizer backed by a daemon mixer thread. */
    public static SoundManager createEnabled() {
        return new SoundManager(true);
    }

    /** Creates a silent no-op sound manager (for headless tests and screenshots). */
    public static SoundManager disabled() {
        return new SoundManager(false);
    }

    /** Toggles mute state and returns the new muted status. */
    public boolean toggleMute() {
        muted = !muted;
        return muted;
    }

    public boolean isMuted() {
        return muted;
    }

    /** Plays {@code effect} if enabled, unmuted, and past its per-cue cooldown. */
    public void play(SoundEffect effect) {
        if (!enabled || muted || queue == null || effect == null) {
            return;
        }
        long now = System.nanoTime();
        long minIntervalNs = minIntervalNs(effect);
        Long prev = lastPlayedNs.get(effect);
        if (prev != null && now - prev < minIntervalNs) {
            return;
        }
        lastPlayedNs.put(effect, now);

        byte[] pcm = synthesize(effect, now);
        if (pcm != null) {
            queue.offer(pcm);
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

    private void audioLoop() {
        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT, 4096);
            line.start();
            while (true) {
                byte[] data = queue.take();
                line.write(data, 0, data.length);
            }
        } catch (LineUnavailableException | SecurityException | IllegalArgumentException e) {
            // Audio device unavailable (e.g. headless CI) — degrade silently.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
