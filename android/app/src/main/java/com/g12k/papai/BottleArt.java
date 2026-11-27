package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers for the bottle climb: the milk bottle, the toys that roll down, the pillow, the ladders and planks. */
final class BottleArt {
    static final int WOOD = 0xFFD99A55, WOOD_DARK = 0xFFA9682F, WOOD_LIGHT = 0xFFF0C07E;
    static final int RAIL = 0xFFE5484D, RUNG = 0xFFFFD23F;
    static final int MILK = 0xFFFFFFFF, GLASS = 0xFFDDEFFF, NIPPLE = 0xFFF2B36B, CAP = 0xFF5CC8F0;
    static final int[] BALL_COLORS = {0xFFE5484D, 0xFF3DA9F5, 0xFF5BD36B, 0xFFB07CF0};

    private BottleArt() {
    }

    /** A big milk bottle standing with its bottom at (cx, bottom). Height 18 at scale 1. */
    static void bottle(Canvas c, Pix px, float cx, float bottom, int scale) {
        float s = scale;
        float w = 9 * s, h = 12 * s;
        px.roundBox(c, cx - w / 2, bottom - h, w, h, 2 * s, GLASS);
        px.rect(c, cx - w / 2 + s, bottom - h + 3 * s, w - 2 * s, h - 4 * s, MILK);
        px.rect(c, cx - w / 2 + 2 * s, bottom - h + 5 * s, s, 4 * s, 0xFFE8F2FF);
        // heart label
        px.rect(c, cx - s, bottom - h / 2, s, s, 0xFFF07090);
        px.rect(c, cx + s, bottom - h / 2, s, s, 0xFFF07090);
        px.rect(c, cx - s, bottom - h / 2 + s, 3 * s, s, 0xFFF07090);
        px.rect(c, cx, bottom - h / 2 + 2 * s, s, s, 0xFFF07090);
        // cap ring and nipple
        px.box(c, cx - w / 2 - s / 2, bottom - h - 2 * s, w + s, 2 * s, CAP);
        px.roundBox(c, cx - 2 * s, bottom - h - 6 * s, 4 * s, 4 * s, 2 * s, NIPPLE);
    }

    /** A toy ball with a stripe that turns as it rolls. */
    static void ball(Canvas c, Pix px, float cx, float cy, float r, int color, float spin) {
        px.ball(c, cx, cy, r, color);
        float a = spin;
        float sx = (float) Math.cos(a) * (r - 1.5f), sy = (float) Math.sin(a) * (r - 1.5f);
        px.line(c, cx - sx, cy - sy, cx + sx, cy + sy, 2, 0xFFFFFFFF);
        px.rect(c, cx - r / 2, cy - r / 2 - 1, 2, 2, 0xAAFFFFFF);
    }

    static void orange(Canvas c, Pix px, float cx, float cy, float r, float spin) {
        px.ball(c, cx, cy, r, 0xFFFF9A1F);
        px.rect(c, cx - r / 2, cy - r / 2, 2, 1, 0xFFFFC870);
        float lx = cx + (float) Math.cos(spin) * (r - 1), ly = cy + (float) Math.sin(spin) * (r - 1);
        px.rect(c, lx - 1, ly - 1, 3, 2, 0xFF3FA34D);
    }

    /** A rubber duck facing dir. */
    static void duck(Canvas c, Pix px, float cx, float cy, int dir) {
        px.oval(c, cx, cy + 1, 6, 4, Pix.OUTLINE);
        px.oval(c, cx, cy + 1, 5, 3, 0xFFFFD23F);
        px.ball(c, cx + dir * 3, cy - 3, 2.5f, 0xFFFFD23F);
        px.rect(c, cx + dir * 5 - (dir < 0 ? 2 : 0), cy - 3, 3, 2, 0xFFFF8A1F);
        px.rect(c, cx + dir * 3, cy - 4, 1, 1, Pix.OUTLINE);
        px.rect(c, cx - dir * 3 - 1, cy - 1, 2, 2, 0xFFF2B800);
    }

    /** A wind-up toy car with a turning key on its back. */
    static void car(Canvas c, Pix px, float cx, float cy, int dir, float t) {
        px.roundBox(c, cx - 6, cy - 3, 12, 5, 2, 0xFF3DA9F5);
        px.box(c, cx - 3 + dir, cy - 6, 6, 3, 0xFFBEE6FF);
        px.ball(c, cx - 4, cy + 3, 1.6f, 0xFF333344);
        px.ball(c, cx + 4, cy + 3, 1.6f, 0xFF333344);
        float kx = cx - dir * 7;
        boolean open = ((int) (t * 8)) % 2 == 0;
        px.rect(c, kx - (dir > 0 ? 1 : 0), cy - 1, 2, 1, 0xFFB0B0B0);
        px.rect(c, kx - dir * 2 - 1, cy - (open ? 3 : 2), 2, open ? 5 : 3, 0xFFB0B0B0);
    }

    /** A fluffy pillow lying on a plank (bottom at y) or swinging in a hand. */
    static void pillow(Canvas c, Pix px, float cx, float bottom, float w, float h) {
        px.roundBox(c, cx - w / 2, bottom - h, w, h, 3, 0xFFF3E6FF);
        px.rect(c, cx - w / 2 + 2, bottom - h + 2, w - 4, 1, 0xFFFFFFFF);
        px.rect(c, cx - w / 2 - 1, bottom - h - 1, 2, 2, 0xFFC9A8F0);
        px.rect(c, cx + w / 2 - 1, bottom - h - 1, 2, 2, 0xFFC9A8F0);
        px.rect(c, cx - w / 2 - 1, bottom - 1, 2, 2, 0xFFC9A8F0);
        px.rect(c, cx + w / 2 - 1, bottom - 1, 2, 2, 0xFFC9A8F0);
    }

    /** A toy ladder from the bottom y down on the screen to the top y. */
    static void ladder(Canvas c, Pix px, float cx, float top, float bottom) {
        px.box(c, cx - 7, top - 2, 2, bottom - top + 2, RAIL);
        px.box(c, cx + 5, top - 2, 2, bottom - top + 2, RAIL);
        for (float y = bottom - 5; y > top; y -= 6) px.rect(c, cx - 5, y, 10, 2, RUNG);
    }

    /** A tilted plank whose top follows the floor heights at its two ends. */
    static void plank(Canvas c, Pix px, float xa, float ya, float xb, float yb) {
        px.poly(c, Pix.OUTLINE, xa - 1, ya - 1, xb + 1, yb - 1, xb + 1, yb + 6, xa - 1, ya + 6);
        px.poly(c, WOOD, xa, ya, xb, yb, xb, yb + 5, xa, ya + 5);
        px.line(c, xa, ya + 1, xb, yb + 1, 1, WOOD_LIGHT);
        px.line(c, xa, ya + 4, xb, yb + 4, 1, WOOD_DARK);
        // nails every 40 pixels
        for (float x = xa + 10; x < xb - 4; x += 40) {
            float y = ya + (yb - ya) * (x - xa) / (xb - xa);
            px.rect(c, x, y + 2, 1, 1, WOOD_DARK);
        }
    }

    /** Small yellow stars turning around a head: dizzy. */
    static void dizzy(Canvas c, Pix px, float cx, float cy, float t) {
        for (int i = 0; i < 3; i++) {
            double a = t * 7 + i * 2.1;
            float sx = cx + (float) Math.cos(a) * 8, sy = cy + (float) Math.sin(a) * 3;
            px.sprite(c, px.star, sx - 3, sy - 3, 1);
        }
    }

    /** A big round button with an arrow pointing up. */
    static void upButton(Canvas c, Pix px, float cx, float cy, float r, float t) {
        float pulse = (float) Math.sin(t * 6) * 1.2f;
        px.ball(c, cx, cy, r + pulse, 0xFF5BD36B);
        px.poly(c, Pix.OUTLINE, cx, cy - 9, cx + 8, cy, cx + 4, cy, cx + 4, cy + 8, cx - 4, cy + 8, cx - 4, cy, cx - 8, cy);
        px.poly(c, 0xFFFFFFFF, cx, cy - 7, cx + 6, cy - 1, cx + 3, cy - 1, cx + 3, cy + 7, cx - 3, cy + 7, cx - 3, cy - 1, cx - 6, cy - 1);
    }

    /** A big arrow pointing left (dir -1) or right (dir 1). */
    static void arrow(Canvas c, Pix px, float cx, float cy, int dir, int color) {
        float d = dir;
        px.poly(c, Pix.OUTLINE, cx + d * 13, cy, cx, cy - 12, cx, cy - 5, cx - d * 12, cy - 5, cx - d * 12, cy + 5, cx, cy + 5, cx, cy + 12);
        px.poly(c, color, cx + d * 11, cy, cx + d, cy - 10, cx + d, cy - 4, cx - d * 11, cy - 4, cx - d * 11, cy + 4, cx + d, cy + 4, cx + d, cy + 10);
    }
}
