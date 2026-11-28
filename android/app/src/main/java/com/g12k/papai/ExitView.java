package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the house chip and the confirm overlay (big icons plus short words, for a child who cannot read well). */
final class ExitView {
    private static final int BLUE = 0xFF3D7BE0, GREEN = 0xFF3CB44B, ORANGE = 0xFFFF8A3A, WHITE = 0xFFFFFFFF;

    private ExitView() {
    }

    static void draw(Canvas c, Pix px, Game g) {
        if (Exit.chipVisible(g.mode) && !g.exit.open) {
            float[] r = Exit.chipRect(g.viewW, g.safeR);
            px.roundBox(c, r[0], r[1], r[2], r[3], 4, BLUE);
            house(c, px, r[0] + r[2] / 2f, r[1] + 12, 1f);
        }
        if (g.exit.open) overlay(c, px, g);
        else if (g.exit.countdown() > 0) {
            px.text(c, String.valueOf(g.exit.countdown()), g.viewW / 2f, 60, 6, 0xFFFFD23A);
        }
    }

    private static void overlay(Canvas c, Pix px, Game g) {
        int w = g.viewW;
        px.rect(c, 0, 0, w, Game.H, 0xC0141432);
        float[] a = Exit.continueRect(w), b = Exit.leaveRect(w);
        button(c, px, a, GREEN, "CONTINUAR");
        triangle(c, px, a[0] + a[2] / 2f, a[1] + 32, 2f);
        button(c, px, b, ORANGE, "SAIR");
        house(c, px, b[0] + b[2] / 2f, b[1] + 40, 2.5f);
    }

    private static void button(Canvas c, Pix px, float[] r, int color, String word) {
        px.roundBox(c, r[0], r[1], r[2], r[3], 8, color);
        px.text(c, word, r[0] + r[2] / 2f, r[1] + r[3] - 14, 1, WHITE);
    }

    /** A play triangle centered on cx, cy. */
    static void triangle(Canvas c, Pix px, float cx, float cy, float s) {
        px.poly(c, Pix.OUTLINE, cx - 8 * s - 1, cy - 10 * s - 2, cx + 11 * s + 2, cy, cx - 8 * s - 1, cy + 10 * s + 2);
        px.poly(c, WHITE, cx - 8 * s, cy - 10 * s, cx + 11 * s, cy, cx - 8 * s, cy + 10 * s);
    }

    /** A house with its roof top at about cy - 8 s and its floor at cy + 7 s. */
    static void house(Canvas c, Pix px, float cx, float cy, float s) {
        px.box(c, cx - 6 * s, cy - 1 * s, 12 * s, 8 * s, WHITE);
        px.poly(c, Pix.OUTLINE, cx - 9 * s - 1, cy - 1 * s + 1, cx, cy - 8 * s - 2, cx + 9 * s + 1, cy - 1 * s + 1);
        px.poly(c, 0xFFE04A3A, cx - 9 * s, cy - 1 * s, cx, cy - 8 * s, cx + 9 * s, cy - 1 * s);
        px.box(c, cx - 1.5f * s, cy + 3 * s, 3 * s, 4 * s, 0xFF8A5A2B);
    }
}
