package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the big smiling mouth, the teeth (dirty or shining), the foam bubbles and the toothbrush that follows the finger. */
final class TeethBonusView implements BonusView {
    private static final int LIP = 0xFFE0606A, MOUTH = 0xFF6A1F2B, TONGUE = 0xFFF08A96, TOOTH = 0xFFFFFFFF;
    private static final int[] DIRT = {0, 0xFFE8DC8A, 0xFFC9B54A, 0xFF8FA040};

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        TeethBonus b = (TeethBonus) bonus;
        float cx = b.cx;
        // face and mouth
        px.ball(c, cx, 96, 74, 0xFFF6CCA6);
        px.oval(c, cx, 96, 58, 34, Pix.OUTLINE);
        px.oval(c, cx, 96, 57, 33, LIP);
        px.oval(c, cx, 96, 50, 27, MOUTH);
        px.oval(c, cx, 112, 24, 8, TONGUE);
        for (int i = 0; i < b.dirt.length; i++) {
            float x = b.toothX(i), y = b.toothY(i);
            px.box(c, x + 1, y, TeethBonus.TOOTH_W - 2, TeethBonus.TOOTH_H, TOOTH);
            int d = b.dirt[i];
            if (d > 0) {
                px.rect(c, x + 3, y + 3, 4 + d, 3 + d, DIRT[d]);
                if (d > 1) px.rect(c, x + 8, y + 8, 3, 3, DIRT[d]);
            } else if (b.shine[i] > 0) {
                px.sparkle(c, x + TeethBonus.TOOTH_W / 2, y + TeethBonus.TOOTH_H / 2, 1 - b.shine[i] / 0.6f);
            }
        }
        // foam
        for (float[] bub : b.bubbles) px.ball(c, bub[0], bub[1], 2 + (0.8f - bub[2]) * 3, 0xEEFFFFFF);
        // the toothbrush: handle down and to the right of the bristles, which sit at the finger
        float bx = b.brushX, by = b.brushY;
        px.poly(c, Pix.OUTLINE, bx + 4, by - 1, bx + 34, by + 15, bx + 31, by + 20, bx + 1, by + 4);
        px.poly(c, 0xFF3DA9F5, bx + 5, by, bx + 33, by + 15, bx + 31, by + 18, bx + 2, by + 3);
        px.box(c, bx - 7, by - 5, 12, 6, 0xFF3DA9F5);
        for (int k = 0; k < 4; k++) px.rect(c, bx - 6 + k * 3, by - 10, 2, 5, 0xFFFFFFFF);
        if (b.showHint()) {
            int i = b.firstDirty();
            if (i >= 0) {
                float hx = b.toothX(i) + TeethBonus.TOOTH_W / 2 + (float) Math.sin(b.time * 8) * 6;
                px.hand(c, hx, b.toothY(i) + TeethBonus.TOOTH_H / 2);
            }
        }
    }
}
