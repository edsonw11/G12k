package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Tappable little animals drawn with Pix shapes only (so the 16 and 32 bit looks come for free): a round bird, a gull and a
 * fish, plus the pop puff that plays when a child taps one. dir is 1 facing right, -1 facing left.
 */
final class WildlifeArt {
    static final int[] BIRD_BODY = {0xFF4A9BE8, 0xFFF2C230, 0xFFE8604A};

    private WildlifeArt() {
    }

    /** A small round bird: pop is 0 while alive and 0..1 along the pop. */
    static void bird(Canvas c, Pix px, float x, float y, float t, int dir, int color, float pop) {
        if (pop > 0f) {
            puff(c, px, x, y, pop);
            return;
        }
        float flap = (float) Math.sin(t * 16f) * 4f;
        px.oval(c, x, y + 8, 5, 1.5f, 0x22000000);
        px.poly(c, Pix.OUTLINE, x - dir * 8, y + 1, x - dir * 3, y - 2, x - dir * 3, y + 3);
        px.poly(c, color, x - dir * 7, y + 1, x - dir * 3, y - 1, x - dir * 3, y + 2);
        px.ball(c, x, y, 5.5f, color);
        px.circle(c, x + dir * 1f, y + 2f, 3.2f, 0xFFFFF3C8);
        px.poly(c, Pix.OUTLINE, x + dir * 5, y - 1, x + dir * 9, y + 0.5f, x + dir * 5, y + 2);
        px.poly(c, 0xFFFF9A2A, x + dir * 5, y - 0.4f, x + dir * 8, y + 0.5f, x + dir * 5, y + 1.4f);
        px.circle(c, x + dir * 2.6f, y - 1.6f, 1.2f, Pix.WHITE);
        px.circle(c, x + dir * 3f, y - 1.6f, 0.6f, Pix.OUTLINE);
        px.poly(c, Pix.OUTLINE, x - dir * 4, y - 1, x - dir * 0.5f, y - 7 - flap, x + dir * 2, y - 1);
        px.poly(c, shade(color), x - dir * 3, y - 1, x - dir * 0.5f, y - 5.5f - flap, x + dir * 1.2f, y - 1);
    }

    /** A gull: white body, grey wings, an orange beak. */
    static void gull(Canvas c, Pix px, float x, float y, float t, int dir, float pop) {
        if (pop > 0f) {
            puff(c, px, x, y, pop);
            return;
        }
        float flap = (float) Math.sin(t * 9f) * 5f;
        px.oval(c, x, y, 6.5f, 3.4f, Pix.OUTLINE);
        px.oval(c, x, y, 5.5f, 2.6f, Pix.WHITE);
        px.ball(c, x + dir * 5.5f, y - 1.5f, 2.6f, Pix.WHITE);
        px.poly(c, 0xFFFF9A2A, x + dir * 8, y - 2, x + dir * 11, y - 1, x + dir * 8, y);
        px.circle(c, x + dir * 6, y - 2.2f, 0.7f, Pix.OUTLINE);
        px.poly(c, Pix.OUTLINE, x - 7, y - 1 + flap * 0.2f, x, y - 8 - flap, x + 7, y - 1 + flap * 0.2f, x, y + 1);
        px.poly(c, 0xFFB8C4D4, x - 5.5f, y - 1 + flap * 0.2f, x, y - 6.5f - flap, x + 5.5f, y - 1 + flap * 0.2f, x, y);
    }

    /** A little fish seen from the side. */
    static void fish(Canvas c, Pix px, float x, float y, float t, int dir, int color, float pop) {
        if (pop > 0f) {
            puff(c, px, x, y, pop);
            return;
        }
        float wag = (float) Math.sin(t * 10f) * 2f;
        px.poly(c, Pix.OUTLINE, x - dir * 5, y, x - dir * 11, y - 5 + wag, x - dir * 11, y + 5 + wag);
        px.poly(c, shade(color), x - dir * 5.5f, y, x - dir * 10, y - 3.6f + wag, x - dir * 10, y + 3.6f + wag);
        px.oval(c, x, y, 7.5f, 5f, Pix.OUTLINE);
        px.oval(c, x, y, 6.5f, 4f, color);
        px.oval(c, x, y + 1.5f, 4.5f, 1.8f, 0x55FFFFFF);
        px.circle(c, x + dir * 4f, y - 1f, 1.3f, Pix.WHITE);
        px.circle(c, x + dir * 4.3f, y - 1f, 0.6f, Pix.OUTLINE);
    }

    /** The pop: a ring of stars growing and fading. t in 0..1. */
    static void puff(Canvas c, Pix px, float x, float y, float t) {
        px.sparkle(c, x, y, t);
        int a = (int) (200 * (1f - t));
        px.circle(c, x, y, 3f + t * 9f, (a / 3 << 24) | 0xFFFFFF);
    }

    static int shade(int color) {
        int r = (color >> 16 & 0xFF) * 3 / 4, g = (color >> 8 & 0xFF) * 3 / 4, b = (color & 0xFF) * 3 / 4;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
