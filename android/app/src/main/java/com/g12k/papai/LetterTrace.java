package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracing a big letter with a finger: the letter is a set of dots (the lit pixels of its 5x7 shape); dragging a finger near a
 * dot lights it. The trace is complete when most dots are lit, so a small child never has to be exact. Pure rules, no
 * Android classes.
 */
final class LetterTrace {
    static final float NEED = 0.85f;

    final char letter;
    final float cell, radius;
    final float[] x, y;
    final boolean[] lit;
    int litCount;

    /** The letter drawn with its top left corner at left, top; cell is the size of one pixel of the shape in virtual pixels. */
    LetterTrace(char letter, float left, float top, float cell) {
        this.letter = letter;
        this.cell = cell;
        this.radius = cell * 1.1f;
        String[] rows = LetterShapes.rows(letter);
        List<float[]> pts = new ArrayList<>();
        if (rows != null) {
            // the order of a pen: down the left side first, then across (good enough for a hint hand)
            for (int col = 0; col < LetterShapes.W; col++) {
                for (int row = 0; row < LetterShapes.H; row++) {
                    if (rows[row].charAt(col) == '#') pts.add(new float[]{left + (col + 0.5f) * cell, top + (row + 0.5f) * cell});
                }
            }
        }
        x = new float[pts.size()];
        y = new float[pts.size()];
        lit = new boolean[pts.size()];
        for (int i = 0; i < pts.size(); i++) {
            x[i] = pts.get(i)[0];
            y[i] = pts.get(i)[1];
        }
    }

    int size() {
        return x.length;
    }

    /** A finger at fx, fy: lights every dot within the radius. Returns how many were newly lit. */
    int touch(float fx, float fy) {
        int n = 0;
        for (int i = 0; i < x.length; i++) {
            if (lit[i]) continue;
            float dx = fx - x[i], dy = fy - y[i];
            if (dx * dx + dy * dy <= radius * radius) {
                lit[i] = true;
                litCount++;
                n++;
            }
        }
        return n;
    }

    /** A finger moving from one point to the next: every point of the segment counts, so a fast stroke leaves no gaps. */
    int stroke(float x0, float y0, float x1, float y1) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(1, (int) (len / (radius * 0.5f)));
        int n = 0;
        for (int s = 0; s <= steps; s++) {
            float t = s / (float) steps;
            n += touch(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t);
        }
        return n;
    }

    float fraction() {
        return x.length == 0 ? 1f : litCount / (float) x.length;
    }

    boolean complete() {
        return x.length == 0 || fraction() >= NEED;
    }

    /** The first dot not lit yet, for the hint hand: index or -1. */
    int next() {
        for (int i = 0; i < x.length; i++) if (!lit[i]) return i;
        return -1;
    }

    /** Lights every dot (the help of the tests). */
    void lightAll() {
        for (int i = 0; i < x.length; i++) lit[i] = true;
        litCount = x.length;
    }
}
