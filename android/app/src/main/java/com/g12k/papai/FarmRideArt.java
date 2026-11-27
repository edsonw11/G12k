package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers for the farm ride stage: vehicles, farm animals, buildings, road things. Pix shapes only. */
final class FarmRideArt {
    static final int WOOD = 0xFFB8793F, WOOD_DARK = 0xFF8A5A33, WOOD_LIGHT = 0xFFD9A066, SKIN = 0xFFF6CCA6;
    static final int GREEN = 0xFF3FA84A, GREEN_DARK = 0xFF2E8A3A, RED = 0xFFD8453A, GREY = 0xFF9AA0A8, DARK = 0xFF3A2E2A;
    static final int YELLOW = 0xFFFFD43B, WHITE = 0xFFFFFFFF;

    private FarmRideArt() {
    }

    static int hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7fffffff;
    }

    // ---------------------------------------------------------------- wheels and cart

    static void wheel(Pix px, Canvas c, float cx, float cy, float r, float phase, int rim, int hub) {
        px.ball(c, cx, cy, r, rim);
        px.circle(c, cx, cy, r * 0.62f, hub);
        for (int i = 0; i < 4; i++) {
            double a = phase + i * Math.PI / 4;
            float dx = (float) Math.cos(a) * r * 0.62f, dy = (float) Math.sin(a) * r * 0.62f;
            px.line(c, cx - dx, cy - dy, cx + dx, cy + dy, 1, Pix.OUTLINE);
        }
        px.circle(c, cx, cy, Math.max(1.2f, r * 0.2f), Pix.OUTLINE);
    }

    /** The back of the wooden cart (inside rail), drawn before the passengers. x is the cart center. */
    static void cartBack(Pix px, Canvas c, float x, float base) {
        px.box(c, x - 18, base - 20, 36, 4, WOOD_DARK);
        px.rect(c, x - 18, base - 16, 36, 7, 0xFF6B4226);
    }

    /** The near side planks of the cart and its wheels, drawn after the passengers so they sit inside. */
    static void cartFront(Pix px, Canvas c, float x, float base, float phase) {
        px.box(c, x - 18, base - 17, 36, 9, WOOD);
        for (int i = 0; i < 3; i++) px.rect(c, x - 16, base - 14 + i * 2.5f, 32, 1, WOOD_DARK);
        px.rect(c, x - 18, base - 17, 2, 9, WOOD_DARK);
        px.rect(c, x + 16, base - 17, 2, 9, WOOD_DARK);
        wheel(px, c, x - 10, base - 6, 6, phase, WOOD_DARK, WOOD_LIGHT);
        wheel(px, c, x + 10, base - 6, 6, phase, WOOD_DARK, WOOD_LIGHT);
        px.rect(c, x + 17, base - 14, 3, 2, Pix.OUTLINE);
    }

    // ---------------------------------------------------------------- horse

    /** A galloping horse. x is the body center, v is 0..1 how fast it goes. Harness lines go back to the cart front at cartX. */
    static void horse(Pix px, Canvas c, float x, float base, float cartX, float phase, float time, float v) {
        float amp = 0.35f + 0.65f * v;
        float bob = (float) Math.sin(phase * 2) * 1.2f * amp;
        float by = base - 19 + bob;
        int body = 0xFFA0602F, dark = 0xFF3A2218;
        // far legs first
        leg(px, c, x - 8, by + 4, base, phase + 1.6f, amp, 0xFF84501F);
        leg(px, c, x + 9, by + 4, base, phase + 2.4f, amp, 0xFF84501F);
        // tail
        float tw = (float) Math.sin(time * 9) * 2.2f;
        px.line(c, x - 10, by - 2, x - 17 + tw, by + 5, 4, Pix.OUTLINE);
        px.line(c, x - 10, by - 2, x - 17 + tw, by + 5, 2, dark);
        px.line(c, x - 12, by - 1, x - 18 + tw, by + 9, 1, dark);
        // body
        px.oval(c, x, by, 12, 7, Pix.OUTLINE);
        px.oval(c, x, by, 11, 6, body);
        px.oval(c, x - 1, by + 3, 8, 2, 0xFFC07A44);
        // neck and head
        px.poly(c, Pix.OUTLINE, x + 4, by - 6, x + 10, by - 16, x + 17, by - 15, x + 14, by - 2);
        px.poly(c, body, x + 5, by - 5, x + 10, by - 14, x + 15, by - 14, x + 12, by - 3);
        px.poly(c, Pix.OUTLINE, x + 11, by - 17, x + 19, by - 18, x + 25, by - 12, x + 24, by - 9, x + 16, by - 11);
        px.poly(c, body, x + 12, by - 16, x + 19, by - 17, x + 24, by - 12, x + 23, by - 10, x + 16, by - 12);
        px.rect(c, x + 22, by - 12, 2, 2, 0xFFE0A070);
        px.rect(c, x + 17, by - 15, 1.5f, 1.5f, Pix.OUTLINE);
        px.poly(c, dark, x + 12, by - 17, x + 13, by - 21, x + 15, by - 17);
        // mane
        for (int i = 0; i < 4; i++) {
            float mw = (float) Math.sin(time * 10 + i * 0.9f) * 1.6f;
            px.line(c, x + 11 - i * 1.3f, by - 17 + i * 3.2f, x + 6 - i * 1.3f + mw, by - 15 + i * 3.2f, 2, dark);
        }
        // near legs
        leg(px, c, x - 5, by + 4, base, phase, amp, body);
        leg(px, c, x + 6, by + 4, base, phase + 0.8f, amp, body);
        // harness: collar, saddle pad, shafts and traces back to the cart
        px.box(c, x + 6, by - 8, 4, 8, RED);
        px.box(c, x - 4, by - 7, 7, 2, RED);
        px.line(c, cartX + 16, base - 14, x + 7, by - 1, 4, Pix.OUTLINE);
        px.line(c, cartX + 16, base - 14, x + 7, by - 1, 2, WOOD_LIGHT);
        px.line(c, cartX + 16, base - 18, x + 8, by - 5, 1, DARK);
        px.line(c, x - 2, by - 5, x + 8, by - 5, 1, DARK);
    }

    private static void leg(Pix px, Canvas c, float hx, float hy, float base, float phase, float amp, int color) {
        float sw = (float) Math.sin(phase) * 6f * amp;
        float lift = Math.max(0f, (float) Math.cos(phase)) * 4f * amp;
        float fx = hx + sw, fy = base - lift;
        px.line(c, hx, hy, fx, fy, 4, Pix.OUTLINE);
        px.line(c, hx, hy, fx, fy, 2, color);
        px.rect(c, fx - 1.5f, fy - 1.5f, 3, 2, 0xFF3A2218);
    }

    // ---------------------------------------------------------------- oxen

    /** Two oxen with a yoke: x is the near ox center. The cart pole goes from the cart front to the yoke. */
    static void oxen(Pix px, Canvas c, float x, float base, float cartX, float phase, float time) {
        ox(px, c, x + 7, base - 3, phase + 1.5f, time, 0xFF8A6A4A, 0xFF6E5238);
        ox(px, c, x, base, phase, time, 0xFFC9A57A, 0xFFA8845A);
        float yx0 = x + 4, yy0 = base - 28, yx1 = x + 15, yy1 = base - 33;
        px.line(c, cartX + 16, base - 14, x + 8, yy0 + 1, 4, Pix.OUTLINE);
        px.line(c, cartX + 16, base - 14, x + 8, yy0 + 1, 2, WOOD_LIGHT);
        px.line(c, yx0, yy0, yx1, yy1, 5, Pix.OUTLINE);
        px.line(c, yx0, yy0, yx1, yy1, 3, WOOD);
        px.rect(c, yx0 + 1, yy0 - 1, 1.5f, 6, DARK);
        px.rect(c, yx1 - 3, yy1 - 1, 1.5f, 6, DARK);
    }

    private static void ox(Pix px, Canvas c, float x, float base, float phase, float time, int body, int shade) {
        float bob = (float) Math.sin(phase * 2) * 0.8f;
        float by = base - 17 + bob;
        float s1 = (float) Math.sin(phase) * 3f, s2 = (float) Math.sin(phase + 3.1f) * 3f;
        for (int i = 0; i < 4; i++) {
            float lx = x - 8 + i * 5.2f + (i % 2 == 0 ? s1 : s2);
            px.rect(c, lx - 1.5f, by + 3, 4, base - by - 3, Pix.OUTLINE);
            px.rect(c, lx - 0.5f, by + 3, 2, base - by - 3, i < 2 ? shade : body);
        }
        float tw = (float) Math.sin(time * 4) * 1.5f;
        px.line(c, x - 11, by - 3, x - 14 + tw, by + 6, 1, Pix.OUTLINE);
        px.rect(c, x - 15 + tw, by + 5, 3, 3, DARK);
        px.oval(c, x, by, 12, 8, Pix.OUTLINE);
        px.oval(c, x, by, 11, 7, body);
        px.oval(c, x + 6, by - 7, 5, 3.5f, Pix.OUTLINE);
        px.oval(c, x + 6, by - 7, 4, 2.6f, body);
        px.oval(c, x - 2, by + 3, 7, 2.5f, shade);
        // head with horns
        px.oval(c, x + 15, by + 1, 6.5f, 5.5f, Pix.OUTLINE);
        px.oval(c, x + 15, by + 1, 5.5f, 4.5f, body);
        px.rect(c, x + 18, by + 1, 4, 4, 0xFFE8C0A0);
        px.rect(c, x + 19.5f, by + 2.5f, 1, 1, Pix.OUTLINE);
        px.rect(c, x + 15, by - 2, 1.5f, 1.5f, Pix.OUTLINE);
        px.line(c, x + 13, by - 3, x + 11, by - 8, 3, Pix.OUTLINE);
        px.line(c, x + 13, by - 3, x + 11, by - 8, 1, 0xFFFFF2D8);
        px.line(c, x + 17, by - 3, x + 19, by - 8, 3, Pix.OUTLINE);
        px.line(c, x + 17, by - 3, x + 19, by - 8, 1, 0xFFFFF2D8);
    }

    // ---------------------------------------------------------------- tractor

    /** The green tractor center at x. The driver (drawn by the view) sits at driverX, driverY (feet). */
    static void tractor(Pix px, Canvas c, float x, float base, float cartX, float phase, float time, float v) {
        // hitch bar to the trailer
        px.line(c, cartX + 17, base - 9, x - 12, base - 9, 4, Pix.OUTLINE);
        px.line(c, cartX + 17, base - 9, x - 12, base - 9, 2, GREY);
        float shake = (float) Math.sin(time * 40) * 0.5f * v;
        // exhaust pipe and smoke
        px.box(c, x + 12, base - 33 + shake, 3, 11, 0xFF6A6F78);
        for (int i = 0; i < 4; i++) {
            float k = (time * 1.4f + i * 0.25f) % 1f;
            int a = (int) ((1f - k) * 200);
            px.circle(c, x + 13.5f - k * 16 - i, base - 36 - k * 14, 2 + k * 3.5f, (a << 24) | 0xE8E8EC);
        }
        // big back wheel and small front wheel
        wheel(px, c, x - 6, base - 11, 11, phase * 0.6f, 0xFF2B2B2B, YELLOW);
        // body, hood, grill, headlight
        px.box(c, x - 2, base - 24 + shake, 30, 12, GREEN);
        px.rect(c, x - 2, base - 24 + shake, 30, 3, GREEN_DARK);
        px.box(c, x + 24, base - 22 + shake, 5, 9, 0xFFD8DCE4);
        for (int i = 0; i < 3; i++) px.rect(c, x + 25, base - 21 + i * 3 + shake, 3, 1, 0xFF6A6F78);
        px.ball(c, x + 29, base - 19 + shake, 1.8f, 0xFFFFF29A);
        // fender over the big wheel and the seat
        px.box(c, x - 18, base - 24, 24, 3, GREEN);
        px.box(c, x - 13, base - 29, 10, 4, RED);
        wheel(px, c, x + 22, base - 6, 6, phase * 1.1f, 0xFF2B2B2B, YELLOW);
        px.rect(c, x + 8, base - 12, 12, 3, 0xFF6A6F78);
    }

    /** Drawn after the driver: a steering wheel in front of the driver and the mud guard over the wheel. */
    static void tractorFront(Pix px, Canvas c, float x, float base) {
        px.line(c, x + 2, base - 31, x + 6, base - 25, 1, Pix.OUTLINE);
        px.line(c, x + 1, base - 32, x + 5, base - 32, 2, 0xFF6A6F78);
        px.box(c, x - 18, base - 24, 22, 2, GREEN);
    }

    // ---------------------------------------------------------------- farm animals (face right; flip with the helper)

    static void flipStart(Canvas c, float cx, boolean flip) {
        c.save();
        if (flip) c.scale(-1, 1, cx, 0);
    }

    static void flipEnd(Canvas c) {
        c.restore();
    }

    static void cow(Pix px, Canvas c, float x, float base, float time) {
        float graze = (float) Math.max(0, Math.sin(time * 1.3f + x)) * 3f;
        for (int i = 0; i < 4; i++) {
            float lx = x - 8 + (i % 2) * 4 + (i / 2) * 9;
            px.rect(c, lx - 1, base - 7, 3, 7, Pix.OUTLINE);
            px.rect(c, lx, base - 7, 1.5f, 6, i % 2 == 0 ? 0xFFEAEAEA : WHITE);
            px.rect(c, lx, base - 1, 1.5f, 1, DARK);
        }
        px.oval(c, x, base - 11, 11, 6.5f, Pix.OUTLINE);
        px.oval(c, x, base - 11, 10, 5.5f, WHITE);
        px.oval(c, x - 3, base - 12, 3.2f, 2.4f, 0xFF3A3F4A);
        px.oval(c, x + 4, base - 9, 2.8f, 2f, 0xFF3A3F4A);
        px.oval(c, x, base - 7, 4, 1.8f, 0xFFF2A0A8);
        px.line(c, x - 10, base - 14, x - 12, base - 6, 1, Pix.OUTLINE);
        px.box(c, x + 8, base - 16 + graze, 8, 7, WHITE);
        px.rect(c, x + 12, base - 12 + graze, 4, 3, 0xFFF2A0A8);
        px.rect(c, x + 10, base - 14 + graze, 1.5f, 1.5f, Pix.OUTLINE);
        px.rect(c, x + 8, base - 18 + graze, 2, 2, DARK);
        px.rect(c, x + 14, base - 18 + graze, 2, 2, 0xFFFFF2D8);
    }

    static void pig(Pix px, Canvas c, float x, float base, float time) {
        float trot = (float) Math.sin(time * 5 + x) * 1.2f;
        for (int i = 0; i < 4; i++) {
            float lx = x - 6 + (i % 2) * 3 + (i / 2) * 8 + (i % 2 == 0 ? trot : -trot);
            px.rect(c, lx - 1, base - 4, 3, 4, Pix.OUTLINE);
            px.rect(c, lx, base - 4, 1.5f, 3, 0xFFE88AA0);
        }
        px.oval(c, x, base - 8, 9, 6, Pix.OUTLINE);
        px.oval(c, x, base - 8, 8, 5, 0xFFF4A6BA);
        px.ball(c, x + 8, base - 9, 4, 0xFFF4A6BA);
        px.box(c, x + 11, base - 9, 3, 4, 0xFFE88AA0);
        px.rect(c, x + 12, base - 8, 1, 1, Pix.OUTLINE);
        px.rect(c, x + 8, base - 11, 1.5f, 1.5f, Pix.OUTLINE);
        px.poly(c, 0xFFE88AA0, x + 5, base - 12, x + 8, base - 15, x + 9, base - 11);
        px.line(c, x - 8, base - 10, x - 11, base - 12, 1, 0xFFE88AA0);
        px.line(c, x - 11, base - 12, x - 9, base - 14, 1, 0xFFE88AA0);
    }

    static void sheep(Pix px, Canvas c, float x, float base, float time) {
        for (int i = 0; i < 4; i++) {
            float lx = x - 6 + i * 4;
            px.rect(c, lx - 1, base - 6, 3, 6, Pix.OUTLINE);
            px.rect(c, lx, base - 6, 1.5f, 5, 0xFF4A3F3A);
        }
        float[][] puffs = {{-6, -10, 5}, {0, -12, 5.5f}, {6, -10, 5}, {-2, -8, 5}, {3, -8, 5}};
        for (float[] p : puffs) px.circle(c, x + p[0], base + p[1], p[2] + 1, Pix.OUTLINE);
        for (float[] p : puffs) px.circle(c, x + p[0], base + p[1], p[2], 0xFFF4F0E4);
        float nod = (float) Math.sin(time * 2 + x) * 1f;
        px.ball(c, x + 10, base - 10 + nod, 3.5f, 0xFF4A3F3A);
        px.rect(c, x + 11, base - 11 + nod, 1.2f, 1.2f, WHITE);
        px.rect(c, x + 7, base - 14 + nod, 2, 3, 0xFF4A3F3A);
    }

    /** A chicken on the road. fly is the seconds since it was scared, or -1. dir is 1 or -1. */
    static void chicken(Pix px, Canvas c, float x, float base, float fly, float dir, float time) {
        float y = base, flap = 0;
        if (fly >= 0) {
            x += dir * fly * 55;
            y -= fly * 34 - fly * fly * 10;
            flap = (float) Math.sin(time * 40) * 3.5f;
            if (fly > 1.5f) return;
        }
        float step = fly < 0 ? (float) Math.sin(time * 9 + x) * 1.5f : 0;
        flipStart(c, x, dir < 0);
        px.line(c, x - 1, y - 4, x - 1 + step, y, 1, 0xFFE8A030);
        px.line(c, x + 2, y - 4, x + 2 - step, y, 1, 0xFFE8A030);
        px.poly(c, Pix.OUTLINE, x - 6, y - 10, x - 3, y - 6, x - 5, y - 4);
        px.oval(c, x, y - 6, 5.5f, 4.5f, Pix.OUTLINE);
        px.oval(c, x, y - 6, 4.5f, 3.5f, WHITE);
        px.oval(c, x - 1, y - 5.5f, 2.5f, 2f, 0xFFE8E0D0);
        px.ball(c, x + 4, y - 10, 2.5f, WHITE);
        px.rect(c, x + 3, y - 14, 2, 2, 0xFFE03030);
        px.poly(c, 0xFFE8A030, x + 6, y - 10.5f, x + 9, y - 9.5f, x + 6, y - 8.5f);
        px.rect(c, x + 4, y - 10.5f, 1, 1, Pix.OUTLINE);
        if (fly >= 0) {
            px.line(c, x - 1, y - 7, x - 5, y - 13 + flap, 3, Pix.OUTLINE);
            px.line(c, x - 1, y - 7, x - 5, y - 13 + flap, 1, WHITE);
        }
        flipEnd(c);
    }

    // ---------------------------------------------------------------- scenery

    static void barn(Pix px, Canvas c, float x, float base) {
        px.box(c, x - 22, base - 26, 44, 26, 0xFFC8402F);
        px.poly(c, Pix.OUTLINE, x - 25, base - 25, x - 14, base - 40, x + 14, base - 40, x + 25, base - 25);
        px.poly(c, 0xFF8A3A2A, x - 23, base - 26, x - 13, base - 38, x + 13, base - 38, x + 23, base - 26);
        px.box(c, x - 8, base - 17, 16, 17, 0xFFE8D8C0);
        px.line(c, x - 8, base - 17, x + 8, base, 1, 0xFFC8402F);
        px.line(c, x + 8, base - 17, x - 8, base, 1, 0xFFC8402F);
        px.box(c, x - 4, base - 33, 8, 5, 0xFFFFF2D8);
    }

    static void windmill(Pix px, Canvas c, float x, float base, float time) {
        px.poly(c, Pix.OUTLINE, x - 9, base + 1, x - 4, base - 35, x + 4, base - 35, x + 9, base + 1);
        px.poly(c, 0xFFE8D8C0, x - 8, base, x - 3, base - 34, x + 3, base - 34, x + 8, base);
        px.rect(c, x - 2, base - 10, 4, 10, WOOD_DARK);
        float cy = base - 36;
        for (int i = 0; i < 4; i++) {
            double a = time * 1.2 + i * Math.PI / 2;
            float ex = x + (float) Math.cos(a) * 17, ey = cy + (float) Math.sin(a) * 17;
            px.line(c, x, cy, ex, ey, 4, Pix.OUTLINE);
            px.line(c, x, cy, ex, ey, 2, WHITE);
        }
        px.ball(c, x, cy, 2.5f, WOOD_DARK);
    }

    static void tree(Pix px, Canvas c, float x, float base, boolean apples, int seed) {
        px.box(c, x - 2, base - 16, 4, 16, WOOD_DARK);
        px.ball(c, x, base - 24, 10, GREEN);
        px.ball(c, x - 7, base - 19, 6, GREEN);
        px.ball(c, x + 7, base - 19, 6, GREEN);
        px.circle(c, x - 3, base - 27, 4, 0xFF5CC25A);
        if (apples) {
            for (int i = 0; i < 4; i++) {
                float ax = x - 8 + (hash(seed + i) % 17), ay = base - 27 + (hash(seed + i + 7) % 12);
                px.ball(c, ax, ay, 1.6f, RED);
            }
        }
    }

    static void bush(Pix px, Canvas c, float x, float base) {
        px.ball(c, x - 4, base - 4, 4.5f, GREEN_DARK);
        px.ball(c, x + 3, base - 5, 5.5f, GREEN);
    }

    static void hayBale(Pix px, Canvas c, float x, float base) {
        px.roundBox(c, x - 8, base - 12, 16, 12, 4, 0xFFE8C040);
        px.rect(c, x - 3, base - 12, 1, 12, 0xFFB8902A);
        px.rect(c, x + 3, base - 12, 1, 12, 0xFFB8902A);
        px.rect(c, x - 6, base - 8, 12, 1, 0xFFF4DC80);
    }

    static void sunflower(Pix px, Canvas c, float x, float base, float time) {
        float sw = (float) Math.sin(time * 1.5f + x) * 1.2f;
        px.line(c, x, base, x + sw, base - 13, 2, GREEN_DARK);
        px.rect(c, x - 4, base - 6, 4, 1.5f, GREEN);
        px.ball(c, x + sw, base - 15, 4.5f, YELLOW);
        px.circle(c, x + sw, base - 15, 2.4f, 0xFF6B4226);
    }

    static void pond(Pix px, Canvas c, float x, float base, float time) {
        px.oval(c, x, base - 3, 26, 6, Pix.OUTLINE);
        px.oval(c, x, base - 3, 25, 5, 0xFF5AB8E8);
        px.oval(c, x - 6, base - 4, 8, 1.4f, 0xFF9AD8F6);
        px.oval(c, x + 12, base - 2, 5, 1.2f, 0xFF3A98C8);
        px.oval(c, x + 8, base - 4, 4, 1.8f, GREEN);
        float bob = (float) Math.sin(time * 2) * 0.8f;
        px.oval(c, x - 10, base - 6 + bob, 4, 2.5f, WHITE);
        px.ball(c, x - 7, base - 8 + bob, 1.8f, WHITE);
        px.rect(c, x - 5.5f, base - 8 + bob, 2, 1, 0xFFF0A030);
    }

    static void fence(Pix px, Canvas c, float x, float base) {
        px.rect(c, x - 0.5f, base - 11, 3, 11, Pix.OUTLINE);
        px.rect(c, x, base - 10, 2, 10, WOOD_LIGHT);
        px.rect(c, x - 1, base - 9, 21, 3, Pix.OUTLINE);
        px.rect(c, x, base - 8, 19, 1, WOOD_LIGHT);
        px.rect(c, x - 1, base - 4, 21, 3, Pix.OUTLINE);
        px.rect(c, x, base - 3, 19, 1, WOOD_LIGHT);
    }

    // ---------------------------------------------------------------- road things

    static void mud(Pix px, Canvas c, float x, float base, boolean used) {
        px.oval(c, x, base, 15, 4.2f, Pix.OUTLINE);
        px.oval(c, x, base, 14, 3.4f, 0xFF6B4A2E);
        px.oval(c, x - 3, base - 1, 7, 1.2f, 0xFF8A6440);
        if (!used) {
            px.circle(c, x + 6, base, 1.2f, 0xFF8A6440);
            px.circle(c, x - 8, base + 1, 1, 0xFF8A6440);
        }
    }

    static void rock(Pix px, Canvas c, float x, float base, boolean big) {
        float s = big ? 1.5f : 1f;
        px.poly(c, Pix.OUTLINE, x - 8 * s, base + 1, x - 6 * s, base - 8 * s, x, base - 11 * s, x + 6 * s, base - 8 * s, x + 9 * s, base + 1);
        px.poly(c, 0xFF9AA0A8, x - 7 * s, base, x - 5 * s, base - 7 * s, x, base - 10 * s, x + 5 * s, base - 7 * s, x + 8 * s, base);
        px.poly(c, 0xFFC4CAD0, x - 4 * s, base - 5 * s, x - 1 * s, base - 8.5f * s, x + 2 * s, base - 5 * s);
    }

    static void log(Pix px, Canvas c, float x, float base) {
        px.roundBox(c, x - 10, base - 7, 20, 8, 3, WOOD_DARK);
        px.rect(c, x - 6, base - 5, 10, 1, WOOD);
        px.ball(c, x + 10, base - 3, 3.5f, WOOD_LIGHT);
        px.circle(c, x + 10, base - 3, 1.4f, WOOD);
    }

    static void carrot(Pix px, Canvas c, float x, float y) {
        px.poly(c, Pix.OUTLINE, x - 3, y - 4, x + 3, y - 4, x, y + 6);
        px.poly(c, 0xFFF28C28, x - 2, y - 3.5f, x + 2, y - 3.5f, x, y + 4);
        px.rect(c, x - 3, y - 7, 2, 3, 0xFF4CB85A);
        px.rect(c, x, y - 8, 2, 4, 0xFF4CB85A);
    }

    static void egg(Pix px, Canvas c, float x, float y) {
        px.oval(c, x, y + 4, 6, 2.2f, 0xFFE8C040);
        px.oval(c, x, y, 3.8f, 4.8f, Pix.OUTLINE);
        px.oval(c, x, y, 2.9f, 3.9f, 0xFFFFF8E8);
        px.rect(c, x - 1.5f, y - 2, 1, 1, WHITE);
    }

    /** The gate across the road: posts at x-13 and x+13, the panel shrinks while it opens (open 0..1). */
    static void gate(Pix px, Canvas c, float x, float base, float open) {
        float w = 22 * (1f - open) + 2;
        px.box(c, x - 14, base - 26, 3, 28, WOOD_DARK);
        px.box(c, x + 12, base - 26, 3, 28, WOOD_DARK);
        px.box(c, x - 11, base - 21, w, 3, WOOD_LIGHT);
        px.box(c, x - 11, base - 13, w, 3, WOOD_LIGHT);
        px.box(c, x - 11, base - 5, w, 3, WOOD_LIGHT);
        if (w > 6) px.line(c, x - 11, base - 5, x - 11 + w, base - 21, 1, WOOD_DARK);
        px.rect(c, x + 12, base - 17, 3, 2, 0xFFD8DCE4);
    }

    /** The farmer waits beside the gate and waves, raising the arm when the gate opens. */
    static void farmer(Pix px, Canvas c, float x, float base, float time, boolean glad) {
        float wave = (float) Math.sin(time * 8) * 3;
        px.box(c, x - 4, base - 12, 8, 11, 0xFF3A6FD8);
        px.rect(c, x - 3, base - 14, 6, 3, 0xFFE8E0D0);
        px.rect(c, x - 3, base - 2, 3, 3, DARK);
        px.rect(c, x + 1, base - 2, 3, 3, DARK);
        px.ball(c, x, base - 18, 4, SKIN);
        px.rect(c, x - 1.5f, base - 19, 1, 1, Pix.OUTLINE);
        px.rect(c, x + 1, base - 19, 1, 1, Pix.OUTLINE);
        px.rect(c, x - 1, base - 16, 2, 1, 0xFFC0603A);
        px.rect(c, x - 7, base - 23, 14, 2, 0xFFE8C040);
        px.rect(c, x - 4, base - 27, 8, 4, 0xFFE8C040);
        px.rect(c, x - 4, base - 24, 8, 1, RED);
        if (glad) {
            px.line(c, x + 4, base - 11, x + 8 + wave * 0.3f, base - 20 + wave * 0.3f, 2, 0xFF3A6FD8);
            px.circle(c, x + 8 + wave * 0.3f, base - 21 + wave * 0.3f, 1.6f, SKIN);
        } else {
            px.line(c, x - 4, base - 10, x - 7, base - 4, 2, 0xFF3A6FD8);
        }
    }

    /** The bell button picture, centered at cx, cy. */
    static void bell(Pix px, Canvas c, float cx, float cy, float swing) {
        px.ball(c, cx, cy, 14, 0xFF4A5A8A);
        float sw = swing * 2;
        px.poly(c, Pix.OUTLINE, cx - 9, cy + 7, cx - 6, cy - 3, cx - 3, cy - 8, cx + 3, cy - 8, cx + 6, cy - 3, cx + 9, cy + 7);
        px.poly(c, YELLOW, cx - 8, cy + 6, cx - 5, cy - 2, cx - 2, cy - 7, cx + 2, cy - 7, cx + 5, cy - 2, cx + 8, cy + 6);
        px.rect(c, cx - 5, cy - 4, 2, 6, 0xFFFFF29A);
        px.rect(c, cx - 1.5f, cy - 11, 3, 3, 0xFFD8A020);
        px.ball(c, cx + sw, cy + 9, 2, 0xFFD8A020);
    }
}
