package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers for the fine cutscene: the cars, the police officer, the tow truck, houses, trees and bubbles. Only Pix. */
final class FineArt {
    static final int SKIN = 0xFFF6CCA6, GLASS = 0xFF9FD3F0, DARK = 0xFF2A2A2E, HUB = 0xFFB8BDC6, DECK = 0xFF4A4F5A;
    static final int RED = 0xFFD6453B, RED_DARK = 0xFFA82F2A, GREEN = 0xFFA0CE78, GREEN_DARK = 0xFF76A456;
    static final int UNIFORM = 0xFF3A6FD8, CAP = 0xFF2B4FA8;

    private FineArt() {
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = 0;
        for (int sh = 0; sh <= 16; sh += 8) {
            int ca = (a >> sh) & 255, cb = (b >> sh) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << sh;
        }
        return 0xFF000000 | r;
    }

    static int alpha(int color, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
    }

    /** A filled polygon with a 1 pixel outline. */
    static void polyOut(Canvas c, Pix px, int color, float... xy) {
        px.poly(c, color, xy);
        int n = xy.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            px.line(c, xy[i * 2], xy[i * 2 + 1], xy[j * 2], xy[j * 2 + 1], 1f, Pix.OUTLINE);
        }
    }

    private static void wheel(Canvas c, Pix px, float x, float y, float r) {
        px.ball(c, x, y, r, DARK);
        px.circle(c, x, y, r * 0.45f, HUB);
    }

    /** An open door: a dark opening and the door panel swung forward. */
    private static void openDoor(Canvas c, Pix px, float x, float y, float w, float h, int color) {
        px.rect(c, x, y, w, h, 0xFF2A1A18);
        polyOut(c, px, color, x + w, y, x + w + 5, y + 2, x + w + 5, y + h + 2, x + w, y + h);
    }

    /** The game's own picture of a car, 60 long, bottom on y: the car on the road is the car that is towed. */
    private static boolean own(Canvas c, Pix px, android.graphics.Bitmap b, float x, float y) {
        if (b == null) return false;
        float h = 60f * b.getHeight() / b.getWidth();
        c.drawBitmap(b, null, new android.graphics.RectF(x, y - h, x + 60, y), null);
        return true;
    }

    /** The family pickup, facing right. x is the left end, y the ground. Length 60. */
    static void pickup(Canvas c, Pix px, float x, float y, boolean doorOpen) {
        if (own(c, px, px.truckSide, x, y)) {
            if (doorOpen) openDoor(c, px, x + 34, y - 23, 8, 10, 0xFFBEC6CE);
            return;
        }
        px.roundBox(c, x, y - 12, 60, 8, 2, RED);
        px.box(c, x + 1, y - 17, 25, 5, RED_DARK);
        px.rect(c, x + 2, y - 16, 23, 3, 0xFF6E2420);
        polyOut(c, px, RED, x + 28, y - 12, x + 31, y - 25, x + 45, y - 25, x + 51, y - 12);
        polyOut(c, px, GLASS, x + 32, y - 13, x + 34, y - 23, x + 43, y - 23, x + 47, y - 13);
        px.rect(c, x + 38.5f, y - 23, 1, 10, RED_DARK);
        if (doorOpen) openDoor(c, px, x + 34, y - 23, 8, 10, RED);
        px.rect(c, x + 57, y - 10, 3, 3, 0xFFFFF3A0);
        px.rect(c, x, y - 10, 2, 3, 0xFFFF9A3B);
        px.rect(c, x + 22, y - 8, 4, 1, RED_DARK);
        wheel(c, px, x + 11, y - 4.5f, 4.5f);
        wheel(c, px, x + 48, y - 4.5f, 4.5f);
    }

    /** The small round green car, facing right. x is the left end, y the ground. Length about 60. */
    static void classicCar(Canvas c, Pix px, float x, float y, boolean doorOpen) {
        if (own(c, px, px.classicCarSide, x, y)) {
            if (doorOpen) openDoor(c, px, x + 32, y - 24, 8, 10, 0xFFA0CE78);
            return;
        }
        float s = 0.94f;
        px.ball(c, x + 30 * s, y - 17 * s, 17 * s, GREEN);
        px.roundBox(c, x + 1 * s, y - 18 * s, 62 * s, 11 * s, 3, GREEN);
        px.circle(c, x + 30 * s, y - 20 * s, 15 * s, GREEN);
        px.rect(c, x + 4, y - 17, 54, 9, GREEN);
        polyOut(c, px, GLASS, x + 18 * s, y - 29 * s, x + 29 * s, y - 31 * s, x + 29 * s, y - 19 * s, x + 14 * s, y - 19 * s);
        polyOut(c, px, GLASS, x + 32 * s, y - 31 * s, x + 42 * s, y - 28 * s, x + 46 * s, y - 19 * s, x + 32 * s, y - 19 * s);
        px.rect(c, x + 3 * s, y - 10 * s, 58 * s, 1, GREEN_DARK);
        if (doorOpen) openDoor(c, px, x + 31, y - 18, 8, 10, GREEN);
        px.ball(c, x + 59 * s, y - 16 * s, 2.5f, 0xFFFFF0A0);
        px.rect(c, x + 1, y - 14, 2, 3, 0xFFFF4636);
        wheel(c, px, x + 14 * s, y - 6, 5.5f);
        wheel(c, px, x + 50 * s, y - 6, 5.5f);
    }

    /** The police car, facing right. Length 50. flash is 0 or 1: which half of the light bar is red. */
    static void police(Canvas c, Pix px, float x, float y, boolean lights, int flash, boolean doorOpen) {
        px.roundBox(c, x, y - 12, 50, 8, 2, 0xFFF4F4F8);
        px.rect(c, x + 1, y - 9, 48, 3, 0xFF2D6BE0);
        polyOut(c, px, 0xFFF4F4F8, x + 11, y - 12, x + 15, y - 22, x + 34, y - 22, x + 40, y - 12);
        polyOut(c, px, GLASS, x + 16, y - 13, x + 18, y - 21, x + 25, y - 21, x + 25, y - 13);
        polyOut(c, px, GLASS, x + 27, y - 13, x + 27, y - 21, x + 33, y - 21, x + 37, y - 13);
        if (doorOpen) openDoor(c, px, x + 21, y - 12, 10, 9, 0xFFF4F4F8);
        int a = lights && flash == 0 ? 0xFFFF3030 : 0xFF8A2020, b = lights && flash == 1 ? 0xFF3C7CFF : 0xFF22408A;
        px.box(c, x + 19, y - 26, 6, 4, a);
        px.box(c, x + 25, y - 26, 6, 4, b);
        if (lights) {
            px.circle(c, x + 22, y - 25, 9, alpha(flash == 0 ? 0xFFFF3030 : 0xFF3C7CFF, 90));
            px.circle(c, x + 28, y - 25, 9, alpha(flash == 0 ? 0xFF3C7CFF : 0xFFFF3030, 90));
        }
        px.rect(c, x + 46, y - 10, 4, 3, 0xFFFFF3A0);
        px.rect(c, x, y - 10, 2, 3, 0xFFFF4636);
        px.rect(c, x + 36, y - 8, 5, 2, 0xFFF2C230);
        wheel(c, px, x + 10, y - 4.5f, 4.5f);
        wheel(c, px, x + 40, y - 4.5f, 4.5f);
    }

    /** The tow truck, facing right, boom out to the left. x is the left end of the body, y the ground. */
    static void tow(Canvas c, Pix px, float x, float y, int color, float time) {
        boolean on = ((int) (time * 6)) % 2 == 0;
        px.roundBox(c, x, y - 12, 62, 8, 2, color);
        px.box(c, x + 1, y - 15, 34, 3, DECK);
        for (int i = 0; i < 5; i++) px.rect(c, x + 2 + i * 4, y - 11, 2, 3, i % 2 == 0 ? 0xFF2B2B2B : Pix.WHITE);
        polyOut(c, px, color, x + 38, y - 12, x + 40, y - 26, x + 54, y - 26, x + 60, y - 12);
        polyOut(c, px, GLASS, x + 42, y - 13, x + 43, y - 24, x + 52, y - 24, x + 56, y - 13);
        px.line(c, x + 8, y - 15, x - 12, y - 30, 4f, Pix.OUTLINE);
        px.line(c, x + 8, y - 15, x - 12, y - 30, 2f, DECK);
        px.line(c, x + 22, y - 15, x - 2, y - 27, 1.5f, DECK);
        px.ball(c, x - 12, y - 30, 2, HUB);
        int lamp = on ? 0xFFFF9A1F : 0xFFFFE08A;
        px.box(c, x + 44, y - 30, 7, 4, lamp);
        px.circle(c, x + 47.5f, y - 28, on ? 9 : 6, alpha(0xFFFF9A1F, on ? 110 : 60));
        px.rect(c, x + 59, y - 10, 3, 3, 0xFFFFF3A0);
        wheel(c, px, x + 12, y - 5, 5f);
        wheel(c, px, x + 50, y - 5, 5f);
    }

    static void cable(Canvas c, Pix px, float x1, float y1, float x2, float y2, float lower) {
        if (lower <= 0.01f) return;
        px.line(c, x1, y1, x2, y2, 1.5f, Pix.OUTLINE);
        px.ball(c, x2, y2 + 1, 1.8f, HUB);
    }

    private static float rx(float x, int dir, float dx, float w) {
        return dir > 0 ? x + dx : x - dx - w;
    }

    /** The friendly police officer. x is the center, feet the ground, dir 1 faces right. */
    static void officer(Canvas c, Pix px, float x, float feet, int dir, int pose, float time, boolean mustache) {
        float s = (float) Math.sin(time * 14f);
        boolean walk = pose == FineStage.POSE_WALK;
        px.oval(c, x, feet, 7, 2, 0x33000000);
        float la = walk ? s * 2f : 0f;
        px.box(c, rx(x, dir, -3.5f + la, 3), feet - 11, 3, 9, 0xFF263A6B);
        px.box(c, rx(x, dir, 0.5f - la, 3), feet - 11, 3, 9, 0xFF1B2A55);
        px.rect(c, rx(x, dir, -4f + la, 5), feet - 2, 5, 2, Pix.OUTLINE);
        px.rect(c, rx(x, dir, 0f - la, 5), feet - 2, 5, 2, Pix.OUTLINE);
        px.box(c, x - 5, feet - 22, 10, 11, UNIFORM);
        px.rect(c, x - 5, feet - 14, 10, 2, Pix.OUTLINE);
        px.rect(c, rx(x, dir, 1.5f, 2), feet - 19, 2, 2, 0xFFF2C230);
        // arm
        float hx, hy;
        switch (pose) {
            case FineStage.POSE_WRITE:
                hx = 8f;
                hy = feet - 16f;
                break;
            case FineStage.POSE_HAND:
                hx = 11f;
                hy = feet - 19f;
                break;
            case FineStage.POSE_WAVE:
                hx = 7f;
                hy = feet - 31f + s * 2f;
                break;
            default:
                hx = 1f + (walk ? s * 3f : 0f);
                hy = feet - 12f;
                break;
        }
        float sx = x + dir * 1f, sy = feet - 20f;
        px.line(c, sx, sy, x + dir * hx, hy, 4f, Pix.OUTLINE);
        px.line(c, sx, sy, x + dir * hx, hy, 2.5f, UNIFORM);
        if (pose == FineStage.POSE_WRITE) {
            px.box(c, rx(x, dir, hx, 6), hy - 6, 6, 9, Pix.WHITE);
            px.rect(c, rx(x, dir, hx + 1, 4), hy - 3, 4, 1, 0xFFB0B4BA);
            px.rect(c, rx(x, dir, hx + 1, 4), hy - 1, 4, 1, 0xFFB0B4BA);
            float wob = (float) Math.sin(time * 30f);
            px.line(c, x + dir * (hx + 1), hy, x + dir * (hx + 4 + wob * 1.5f), hy - 7, 1.5f, 0xFFF2C230);
        }
        px.ball(c, x + dir * hx, hy, 1.6f, SKIN);
        // head and cap
        px.ball(c, x + dir * 0.5f, feet - 27, 5, SKIN);
        px.box(c, x - 6, feet - 36, 12, 4, CAP);
        px.rect(c, rx(x, dir, 4f, 6), feet - 33, 6, 2, 0xFF1B2A55);
        px.rect(c, rx(x, dir, 1f, 2), feet - 35, 2, 2, 0xFFF2C230);
        px.rect(c, rx(x, dir, 2.5f, 1), feet - 28, 1, 2, Pix.OUTLINE);
        px.rect(c, rx(x, dir, 2f, 3), feet - 24, 3, 1, 0xFFB5483A);
        if (mustache) px.rect(c, rx(x, dir, 1.5f, 4), feet - 25.5f, 4, 1.5f, 0xFF5A3A22);
    }

    static void ticket(Canvas c, Pix px, float x, float y) {
        px.box(c, x - 3, y - 4, 6, 8, Pix.WHITE);
        px.rect(c, x - 2, y - 3, 4, 1, 0xFFE03A3A);
        px.rect(c, x - 2, y - 1, 4, 1, 0xFFB0B4BA);
        px.rect(c, x - 2, y + 1, 3, 1, 0xFFB0B4BA);
    }

    static void house(Canvas c, Pix px, float x, float y, float w, float h, int color, int roof) {
        px.box(c, x - w / 2, y - h, w, h, color);
        px.poly(c, roof, x - w / 2 - 2, y - h, x + w / 2 + 2, y - h, x, y - h - 10);
        px.rect(c, x - 3, y - 9, 6, 9, 0xFF7A4A2B);
        px.rect(c, x + w / 2 - 9, y - h + 5, 5, 5, 0xFFFFE9A0);
        px.rect(c, x - w / 2 + 4, y - h + 5, 5, 5, 0xFFFFE9A0);
    }

    static void tree(Canvas c, Pix px, float x, float y, float k) {
        px.box(c, x - 1.5f * k, y - 11 * k, 3 * k, 11 * k, 0xFF8A5A2B);
        px.ball(c, x, y - 16 * k, 7 * k, 0xFF3F9E4A);
        px.circle(c, x - 2.5f * k, y - 19 * k, 2.5f * k, 0xFF5BBF5F);
    }

    /** A dark speech bubble with white text, its tail pointing down at ax. */
    static void bubble(Canvas c, Pix px, String text, float ax, float top, int viewW) {
        float w = Pix.textWidth(text, 1) + 8;
        float x = Math.max(2, Math.min(viewW - w - 2, ax - w / 2));
        px.roundBox(c, x, top, w, 12, 3, 0xFF26324F);
        float tx = Math.max(x + 4, Math.min(x + w - 4, ax));
        px.poly(c, Pix.OUTLINE, tx - 3, top + 11, tx + 3, top + 11, tx, top + 17);
        px.poly(c, 0xFF26324F, tx - 2, top + 11, tx + 2, top + 11, tx, top + 15);
        px.text(c, text, x + w / 2, top + 3, 1, Pix.WHITE);
    }
}
