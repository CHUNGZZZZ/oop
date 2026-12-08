package com.arcane.core;

import javax.swing.JFrame;
import javax.swing.WindowConstants;
import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferStrategy;
import java.util.Locale;
import java.util.concurrent.locks.LockSupport;

/**
 * Fixed-timestep (60 UPS) Swing active-rendering loop using a triple-buffered
 * {@link Canvas} with high-precision frame pacing to avoid Windows sleep jitter.
 */
public final class GameLoop implements Runnable {
    private static final float FIXED_DT = 1f / 60f;
    private static final long FRAME_NS = 16_666_667L;
    private static final double STEP_NS = 1_000_000_000.0 / 60.0;
    private static final boolean IS_WINDOWS =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");

    private final Game game;
    private final JFrame frame;
    private final Canvas canvas;
    private volatile boolean running;

    public GameLoop(Game game) {
        this.game = game;
        this.canvas = new Canvas();
        Dimension size = new Dimension(game.width(), game.height());
        canvas.setPreferredSize(size);
        canvas.setMinimumSize(size);
        canvas.setMaximumSize(size);
        canvas.setFocusable(true);
        canvas.setIgnoreRepaint(true);
        canvas.addKeyListener(game.input());
        canvas.addMouseListener(game.input());
        canvas.addMouseMotionListener(game.input());

        this.frame = new JFrame("Arcane Survivors");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(canvas);
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    /** Opens the window and starts the 60 UPS game thread. */
    public void start() {
        frame.setVisible(true);
        initBufferStrategy();
        canvas.requestFocus();
        running = true;
        Thread loopThread = new Thread(this, "arcane-game-loop");
        loopThread.start();
    }

    private void initBufferStrategy() {
        try {
            canvas.createBufferStrategy(3);
        } catch (IllegalStateException | IllegalArgumentException e) {
            canvas.createBufferStrategy(2);
        }
    }

    @Override
    public void run() {
        long lastNs = System.nanoTime();
        double accumulator = 0.0;
        long fpsTimerNs = System.nanoTime();
        int frames = 0;

        while (running) {
            long frameStartNs = System.nanoTime();
            long elapsedNs = Math.min(frameStartNs - lastNs, 100_000_000L);
            lastNs = frameStartNs;
            accumulator += elapsedNs / STEP_NS;

            int substeps = 0;
            while (accumulator >= 1.0 && substeps < 4) {
                game.update(FIXED_DT);
                accumulator -= 1.0;
                substeps++;
            }

            renderFrame();
            frames++;
            long nowNs = System.nanoTime();
            if (nowNs - fpsTimerNs >= 1_000_000_000L) {
                game.setFps(frames);
                frames = 0;
                fpsTimerNs = nowNs;
            }

            // Hybrid high-precision frame pacer avoiding Windows' 15.6 ms Thread.sleep granularity
            long targetNs = frameStartNs + FRAME_NS;
            while (true) {
                long remainingNs = targetNs - System.nanoTime();
                if (remainingNs <= 0L) {
                    break;
                }
                if (remainingNs > 2_000_000L) {
                    LockSupport.parkNanos(500_000L);
                } else {
                    Thread.yield();
                }
            }
        }
    }

    private void renderFrame() {
        BufferStrategy bs = canvas.getBufferStrategy();
        if (bs == null) {
            initBufferStrategy();
            return;
        }
        do {
            do {
                Graphics2D g = (Graphics2D) bs.getDrawGraphics();
                try {
                    enableQualityHints(g);
                    game.render(g);
                } finally {
                    g.dispose();
                }
            } while (bs.contentsRestored());
            bs.show();
        } while (bs.contentsLost());
        if (!IS_WINDOWS) {
            Toolkit.getDefaultToolkit().sync();
        }
    }

    /** Configures hardware-friendly crisp vector and text rendering on {@code g}. */
    public static void enableQualityHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}
