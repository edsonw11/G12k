package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers for the rope bridge: planks, posts, crabs, gulls, fish, turtles, palm trees, feathers and coin rings. */
final class BridgeArt {
    static final int WOOD = 0xFFC98A4A, WOOD_LIGHT = 0xFFE3AB6A, WOOD_DARK = 0xFF7A4A22, ROPE = 0xFFF0D9A0, ROPE_DARK = 0xFFB8935A;
    static final int SAND = 0xFFF2D58C, SAND_DARK = 0xFFD9B766, LEAF = 0xFF3DAA55, LEAF_DARK = 0xFF2A8043, TRUNK = 0xFF9A6A3A;
    static final int WATER = 0xFF3A9AD9, WATER_LIGHT = 0xFF74CBF5, WATER_DEEP = 0xFF2A78B8;
    static final int CRAB = 0xFFE5484D, CRAB_DARK = 0xFFB52E36, WHITE = 0xFFFFFFFF, GOLD = 0xFFFFD23F;

    private BridgeArt() {
    }

    /** One deck plank, 8 wide. cracked draws the dark crack lines, shake adds a tremble. */
    static void plank(Canvas c, Pix px, float x, float y, boolean cracked, float shake) {
        x += shake;
        px.box(c, x, y, 8, 4, WOOD);
        px.rect(c, x + 1, y + 1, 6, 1, WOOD_LIGHT);
        if (cracked) {
            px.rect(c, x + 3, y, 1, 2, Pix.OUTLINE);
            px.rect(c, x + 4, y + 2, 1, 2, Pix.OUTLINE);
            px.rect(c, x + 2, y + 3, 1, 1, Pix.OUTLINE);
            px.rect(c, x + 6, y + 1, 1, 2, 0xFFE5484D);
        }
    }

    /** A moving plank: a lighter board with a gold stripe that turns red while it tilts down (tilt 0..1). */
    static void movingPlank(Canvas c, Pix px, float x, float y, float tilt) {
        px.box(c, x, y, 8, 4, WOOD_LIGHT);
        px.rect(c, x + 1, y + 1, 6, 1, tilt > 0.05f ? CRAB : GOLD);
        px.rect(c, x + 1, y + 3, 6, 1, WOOD);
    }

    /** The halfway flag: a pole with a bright pennant. */
    static void flag(Canvas c, Pix px, float x, float deckY) {
        px.rect(c, x, deckY - 30, 2, 32, WHITE);
        px.box(c, x + 2, deckY - 30, 12, 8, GOLD);
        px.rect(c, x + 4, deckY - 28, 8, 2, WHITE);
    }

    static void post(Canvas c, Pix px, float x, float deckY) {
        px.box(c, x, deckY - 20, 4, 26, WOOD_DARK);
        px.rect(c, x + 1, deckY - 19, 1, 22, WOOD);
    }

    /** A rope segment between two points (1 pixel thick). */
    static void rope(Canvas c, Pix px, float x1, float y1, float x2, float y2) {
        px.line(c, x1, y1 + 1, x2, y2 + 1, 1, ROPE_DARK);
        px.line(c, x1, y1, x2, y2, 1, ROPE);
    }

    /** A crab standing at (cx, bottom), waving one claw. */
    static void crab(Canvas c, Pix px, float cx, float bottom, float time, float seed) {
        float wave = (float) Math.sin(time * 7 + seed) > 0 ? 1 : 0;
        px.oval(c, cx, bottom - 3, 5, 3, CRAB);
        px.rect(c, cx - 4, bottom - 1, 1, 2, CRAB_DARK);
        px.rect(c, cx - 1, bottom, 1, 1, CRAB_DARK);
        px.rect(c, cx + 2, bottom, 1, 1, CRAB_DARK);
        px.rect(c, cx - 3, bottom - 8, 1, 3, Pix.OUTLINE);
        px.rect(c, cx + 2, bottom - 8, 1, 3, Pix.OUTLINE);
        px.rect(c, cx - 3, bottom - 7, 1, 2, WHITE);
        px.rect(c, cx + 2, bottom - 7, 1, 2, WHITE);
        // claws: the right one goes up and down
        px.box(c, cx - 8, bottom - 6, 3, 3, CRAB);
        px.box(c, cx + 5, bottom - 6 - wave * 4, 3, 3, CRAB);
    }

    /** A seagull in flight, wings up or down. */
    static void gull(Canvas c, Pix px, float cx, float cy, float time) {
        boolean up = ((int) (time * 5)) % 2 == 0;
        px.oval(c, cx, cy, 5, 2.5f, WHITE);
        px.rect(c, cx + 4, cy - 2, 3, 3, WHITE);
        px.rect(c, cx + 7, cy - 1, 2, 1, GOLD);
        px.rect(c, cx + 5, cy - 2, 1, 1, Pix.OUTLINE);
        if (up) {
            px.poly(c, 0xFFE8EEF5, cx - 4, cy - 1, cx, cy - 1, cx - 7, cy - 8);
            px.poly(c, 0xFFE8EEF5, cx + 1, cy - 1, cx + 4, cy - 1, cx - 1, cy - 8);
        } else {
            px.poly(c, 0xFFE8EEF5, cx - 4, cy, cx + 3, cy, cx - 9, cy + 4);
        }
        px.rect(c, cx - 7, cy, 3, 1, 0xFF8A97A6);
    }

    static void feather(Canvas c, Pix px, float cx, float cy, float t) {
        float sway = (float) Math.sin(t * 5) * 2;
        px.poly(c, WHITE, cx + sway - 1, cy - 4, cx + sway + 2, cy - 1, cx + sway - 1, cy + 4, cx + sway - 3, cy);
        px.rect(c, cx + sway - 1, cy - 3, 1, 6, 0xFFBFD6EA);
    }

    /** A friendly fish facing dir (1 right, -1 left), tilted by ang: tail up or down. */
    static void fish(Canvas c, Pix px, float cx, float cy, int dir, float vy, int body) {
        float tilt = vy > 15 ? -2 : vy < -15 ? 2 : 0;
        px.oval(c, cx, cy, 7, 4, body);
        px.poly(c, body, cx - dir * 6, cy, cx - dir * 11, cy - 4 + tilt, cx - dir * 11, cy + 4 + tilt);
        px.rect(c, cx - 1, cy + 2, 3, 1, 0xFFFFFFFF);
        px.rect(c, cx + dir * 4, cy - 2, 2, 2, WHITE);
        px.rect(c, cx + dir * 5, cy - 2, 1, 1, Pix.OUTLINE);
        px.rect(c, cx + dir * 5, cy + 1, 2, 1, 0xFFB52E36);
    }

    /** A turtle at the water line: green shell and head. */
    static void turtle(Canvas c, Pix px, float cx, float cy) {
        px.oval(c, cx, cy, 10, 5, 0xFF3E9E4E);
        px.rect(c, cx - 6, cy - 3, 12, 1, 0xFF6AD07A);
        px.rect(c, cx - 3, cy - 4, 2, 3, 0xFF2A7A38);
        px.rect(c, cx + 2, cy - 4, 2, 3, 0xFF2A7A38);
        px.box(c, cx + 9, cy - 3, 5, 5, 0xFF9AD35A);
        px.rect(c, cx + 12, cy - 2, 1, 1, Pix.OUTLINE);
        px.box(c, cx - 7, cy + 3, 4, 3, 0xFF9AD35A);
        px.box(c, cx + 3, cy + 3, 4, 3, 0xFF9AD35A);
    }

    /** A gold ring that hangs in the air with a coin in it. */
    static void ring(Canvas c, Pix px, float cx, float cy, float time) {
        float p = (float) Math.sin(time * 6) * 0.6f;
        px.ball(c, cx, cy, 7 + p, GOLD);
        px.ball(c, cx, cy, 5 + p, 0xFFFFF2B0);
        px.sprite(c, px.coin, cx - 3, cy - 3, 1);
    }

    static void palm(Canvas c, Pix px, float x, float groundY, float height) {
        for (int i = 0; i < height; i += 2) {
            float lean = (float) Math.sin(i / height * 1.6f) * 4;
            px.rect(c, x + lean, groundY - i - 2, 3, 3, i % 4 == 0 ? TRUNK : 0xFF7E5428);
        }
        float tx = x + (float) Math.sin(1.6f) * 4 + 1, ty = groundY - height;
        px.poly(c, LEAF, tx, ty, tx - 14, ty + 3, tx - 9, ty - 4);
        px.poly(c, LEAF_DARK, tx, ty, tx + 14, ty + 3, tx + 9, ty - 4);
        px.poly(c, LEAF, tx, ty, tx - 5, ty - 9, tx + 5, ty - 9);
        px.poly(c, LEAF_DARK, tx, ty, tx - 12, ty + 8, tx - 13, ty + 2);
        px.poly(c, LEAF, tx, ty, tx + 12, ty + 8, tx + 13, ty + 2);
        px.ball(c, tx - 2, ty + 3, 2, 0xFF7E5428);
        px.ball(c, tx + 2, ty + 3, 2, 0xFF7E5428);
    }

    static void cloud(Canvas c, Pix px, float x, float y, float s) {
        px.oval(c, x, y, 12 * s, 4 * s, WHITE);
        px.oval(c, x - 5 * s, y - 3 * s, 6 * s, 4 * s, WHITE);
        px.oval(c, x + 4 * s, y - 4 * s, 7 * s, 4 * s, WHITE);
    }

    /** A tap arrow pointing up. */
    static void upArrow(Canvas c, Pix px, float cx, float y, int color) {
        px.poly(c, Pix.OUTLINE, cx - 7, y + 8, cx + 7, y + 8, cx, y - 2);
        px.poly(c, color, cx - 5, y + 7, cx + 5, y + 7, cx, y + 1);
        px.rect(c, cx - 2, y + 7, 4, 6, color);
    }
}
