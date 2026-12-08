package com.arcane.fx;

import com.arcane.core.Camera;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Stroke;

/**
 * Renders the arena stone grid, floor rune accents, glowing arena boundary,
 * and a fast 4-edge gradient vignette.
 */
public final class ArenaRenderer {
    private static final int TILE = 80;

    private static final Stroke STROKE_THIN = new BasicStroke(1f);
    private static final Stroke STROKE_MED = new BasicStroke(1.5f);
    private static final Stroke STROKE_WALL = new BasicStroke(3f);
    private static final Stroke STROKE_WALL_GLOW = new BasicStroke(12f);

    /** Renders the visible portion of the {@code arenaSize} floor and walls in Obsidian Sanctum. */
    public void renderFloor(Graphics2D g, Camera cam, float arenaSize) {
        renderFloor(g, cam, arenaSize, ArenaTheme.OBSIDIAN_SANCTUM);
    }

    /** Renders the visible portion of the {@code arenaSize} floor and walls using {@code theme}. */
    public void renderFloor(Graphics2D g, Camera cam, float arenaSize, ArenaTheme theme) {
        int size = Math.round(arenaSize);
        int left = Math.max(0, (int) Math.floor(cam.left()) - TILE);
        int top = Math.max(0, (int) Math.floor(cam.top()) - TILE);
        int right = Math.min(size, (int) Math.ceil(cam.left() + cam.width()) + TILE);
        int bottom = Math.min(size, (int) Math.ceil(cam.top() + cam.height()) + TILE);

        // Arena floor surface inside walls (only visible rect)
        g.setColor(theme.floorColor());
        g.fillRect(left, top, Math.max(0, right - left), Math.max(0, bottom - top));

        int startCol = Math.max(0, left / TILE);
        int endCol = Math.min(size / TILE, (right + TILE - 1) / TILE);
        int startRow = Math.max(0, top / TILE);
        int endRow = Math.min(size / TILE, (bottom + TILE - 1) / TILE);

        var tileImg = WorldSpriteBank.floorTile(theme);
        if (tileImg != null) {
            for (int row = startRow; row < endRow; row++) {
                int y = row * TILE;
                for (int col = startCol; col < endCol; col++) {
                    g.drawImage(tileImg, col * TILE, y, null);
                }
            }
        } else {
            // Procedural fallback stone runes + grid lines
            g.setStroke(STROKE_MED);
            g.setColor(theme.runeTint());
            for (int row = startRow; row < endRow; row++) {
                int cy = row * TILE + TILE / 2;
                for (int col = startCol; col < endCol; col++) {
                    int h = (col * 73856093) ^ (row * 19349663);
                    if ((h & 7) == 0) {
                        int cx = col * TILE + TILE / 2;
                        g.drawOval(cx - 16, cy - 16, 32, 32);
                        g.drawLine(cx - 10, cy, cx + 10, cy);
                        g.drawLine(cx, cy - 10, cx, cy + 10);
                    }
                }
            }

            g.setStroke(STROKE_THIN);
            g.setColor(theme.gridMinor());
            for (int col = startCol; col <= endCol; col++) {
                if (col % 4 != 0) {
                    int x = col * TILE;
                    g.drawLine(x, top, x, bottom);
                }
            }
            for (int row = startRow; row <= endRow; row++) {
                if (row % 4 != 0) {
                    int y = row * TILE;
                    g.drawLine(left, y, right, y);
                }
            }

            g.setStroke(STROKE_MED);
            g.setColor(theme.gridMajor());
            for (int col = startCol; col <= endCol; col++) {
                if (col % 4 == 0) {
                    int x = col * TILE;
                    g.drawLine(x, top, x, bottom);
                }
            }
            for (int row = startRow; row <= endRow; row++) {
                if (row % 4 == 0) {
                    int y = row * TILE;
                    g.drawLine(left, y, right, y);
                }
            }
        }

        // Glowing arena boundary (only draw if near an edge)
        if (left <= TILE || top <= TILE || right >= size - TILE || bottom >= size - TILE) {
            Color wall = theme.wallColor();
            g.setColor(new Color(wall.getRed(), wall.getGreen(), wall.getBlue(), 65));
            g.setStroke(STROKE_WALL_GLOW);
            g.drawRect(0, 0, size, size);
            g.setColor(wall);
            g.setStroke(STROKE_WALL);
            g.drawRect(0, 0, size, size);
        }
    }

    private GradientPaint topVig;
    private GradientPaint bottomVig;
    private GradientPaint leftVig;
    private GradientPaint rightVig;
    private int cachedW;
    private int cachedH;

    /** Draws a fast 4-edge gradient vignette without touching the centre of the viewport. */
    public void renderVignette(Graphics2D g, int width, int height) {
        if (topVig == null || cachedW != width || cachedH != height) {
            cachedW = width;
            cachedH = height;
            Color edge = new Color(3, 4, 10, 170);
            Color clear = new Color(3, 4, 10, 0);
            int band = 85;
            topVig = new GradientPaint(0, 0, edge, 0, band, clear);
            bottomVig = new GradientPaint(0, height, edge, 0, height - band, clear);
            leftVig = new GradientPaint(0, 0, edge, band, 0, clear);
            rightVig = new GradientPaint(width, 0, edge, width - band, 0, clear);
        }
        int band = 85;
        g.setPaint(topVig);
        g.fillRect(0, 0, width, band);
        g.setPaint(bottomVig);
        g.fillRect(0, height - band, width, band);
        g.setPaint(leftVig);
        g.fillRect(0, 0, band, height);
        g.setPaint(rightVig);
        g.fillRect(width - band, 0, band, height);
    }
}
