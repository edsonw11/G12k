package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers of the bottle climb for the big corner button. */
final class BottleStageArt {
    private BottleStageArt() {
    }

    /** Starts the landing squash around the feet (k 0..1); pair it with squashEnd. */
    static void squashBegin(Canvas c, float cx, float feet, float k) {
        c.save();
        c.scale(1 + 0.18f * k, 1 - 0.2f * k, cx, feet);
    }

    static void squashEnd(Canvas c) {
        c.restore();
    }

    /** The big round button: a blue JUMP button (up arrow and PULAR) or, at a ladder, a green climb button (SUBIR). */
    static void jumpButton(Canvas c, Pix px, float cx, float cy, float r, float t, boolean climb, boolean glow) {
        float pulse = glow ? (float) Math.sin(t * 14) * 1.5f : 0;
        px.ball(c, cx, cy, r + 1 + pulse, Pix.OUTLINE);
        px.ball(c, cx, cy, r - 0.5f + pulse, climb ? 0xFF5BD36B : 0xFF3FA7FF);
        px.ball(c, cx - 3, cy - 6, 4, climb ? 0xFF8CE69A : 0xFF7CC4FF);
        float ay = cy - 6;
        px.poly(c, Pix.OUTLINE, cx, ay - 9, cx + 8, ay, cx + 4, ay, cx + 4, ay + 6, cx - 4, ay + 6, cx - 4, ay, cx - 8, ay);
        px.poly(c, 0xFFFFFFFF, cx, ay - 7, cx + 6, ay - 1, cx + 3, ay - 1, cx + 3, ay + 5, cx - 3, ay + 5, cx - 3, ay - 1, cx - 6, ay - 1);
        px.text(c, climb ? "SUBIR" : "PULAR", cx, cy + 3, 1, 0xFFFFFFFF);
    }

    /** The big round DOWN button (orange, down arrow and DESCER); dim when going down is not possible, bright and pulsing when a toy comes close. */
    static void downButton(Canvas c, Pix px, float cx, float cy, float r, float t, boolean enabled, boolean glow) {
        float pulse = glow ? (float) Math.sin(t * 14) * 1.5f : 0;
        px.ball(c, cx, cy, r + 1 + pulse, Pix.OUTLINE);
        px.ball(c, cx, cy, r - 0.5f + pulse, enabled ? 0xFFFF9A3C : 0xFFB9A58F);
        px.ball(c, cx - 3, cy - 6, 4, enabled ? 0xFFFFC27D : 0xFFD3C4B3);
        float ay = cy - 5;
        px.poly(c, Pix.OUTLINE, cx, ay + 9, cx + 8, ay, cx + 4, ay, cx + 4, ay - 6, cx - 4, ay - 6, cx - 4, ay, cx - 8, ay);
        px.poly(c, 0xFFFFFFFF, cx, ay + 7, cx + 6, ay + 1, cx + 3, ay + 1, cx + 3, ay - 5, cx - 3, ay - 5, cx - 3, ay + 1, cx - 6, ay + 1);
        px.text(c, "DESCER", cx, cy + 6, 1, 0xFFFFFFFF);
    }
}
