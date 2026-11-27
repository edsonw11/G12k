package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Drawing helpers of the boat trip: the boats and the family, the sea creatures, the obstacles and the scenery. Pix shapes only. */
final class BoatArt {
    static final int RED = 0xFFE8503A, WHITE = 0xFFFFFFFF, FOAM = 0xFFE4F6FF;
    private static final int SKIN = 0xFFF6CCA6;

    private BoatArt() {
    }

    static int hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7FFFFFFF;
    }

    /** A polygon with a 1 pixel dark outline. */
    static void poly(Canvas c, Pix px, int color, float... xy) {
        float[] o = new float[xy.length];
        float[][] d = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (float[] dd : d) {
            for (int i = 0; i < xy.length; i += 2) {
                o[i] = xy[i] + dd[0];
                o[i + 1] = xy[i + 1] + dd[1];
            }
            px.poly(c, Pix.OUTLINE, o);
        }
        px.poly(c, color, xy);
    }

    // ---- the family ----

    private static Bitmap[] heads(Pix px, Game g) {
        if (g.companion == Game.C_TRIO) return new Bitmap[]{px.comp[Game.C_PEDRO][0], px.comp[Game.C_BIA][0], px.kid0};
        return new Bitmap[]{px.comp[g.companion][0], px.kid0};
    }

    /** The family standing behind the rail: heads and bodies above it. x is the centre, rail the y of the hull top. */
    static void family(Canvas c, Pix px, Game g, float x, float rail, float t, boolean waving) {
        Bitmap[] hs = heads(px, g);
        float gap = 11f;
        float x0 = x - (hs.length - 1) * gap / 2f;
        for (int i = 0; i < hs.length; i++) {
            Bitmap b = hs[i];
            float bx = x0 + i * gap - b.getWidth() / 2f;
            float by = rail + 4 - b.getHeight() + (float) Math.sin(t * 2.3f + i) * 0.6f;
            px.sprite(c, b, bx, by, 1);
            if (i == hs.length - 1 && waving) {
                float hx = bx + b.getWidth() + 2 + (float) Math.sin(t * 14f) * 2f;
                float hy = by + 1;
                px.line(c, bx + b.getWidth() - 2, by + 12, hx, hy + 2, 3, Pix.OUTLINE);
                px.line(c, bx + b.getWidth() - 2, by + 12, hx, hy + 2, 1.5f, SKIN);
                px.ball(c, hx, hy, 1.5f, SKIN);
            }
        }
    }

    // ---- the boats: x is the centre, wl the waterline ----

    static final class Seat {
        float x, rail;
    }

    static Seat seat(int boat, float x, float wl) {
        Seat s = new Seat();
        switch (boat) {
            case BoatStage.SPEEDBOAT:
                s.x = x - 3;
                s.rail = wl - 9;
                break;
            case BoatStage.SAILBOAT:
                s.x = x + 9;
                s.rail = wl - 8;
                break;
            default:
                s.x = x + 14;
                s.rail = wl - 19;
        }
        return s;
    }

    static void speedboat(Canvas c, Pix px, float x, float wl, float t) {
        float y0 = wl - 9;
        // outboard engine and spray
        px.box(c, x - 24, y0 + 1, 4, 8, 0xFF3C4A63);
        for (int i = 0; i < 5; i++) {
            float k = (t * 3f + i * 0.21f) % 1f;
            px.circle(c, x - 26 - k * 14, wl + 1 - (float) Math.sin(k * Math.PI) * 6, 3 - k * 2, 0xCCFFFFFF);
        }
        poly(c, px, WHITE, x - 21, y0, x + 12, y0, x + 24, y0 - 3, x + 15, wl + 2, x - 19, wl + 2);
        px.rect(c, x - 18, wl - 3, 32, 2, RED);
        px.poly(c, RED, x + 12, y0, x + 22, y0 - 2, x + 21, y0 + 2, x + 13, y0 + 2);
        // seats and windscreen
        px.rect(c, x - 14, y0 - 2, 6, 3, 0xFF3C4A63);
        poly(c, px, 0xFF9FD8F0, x + 6, y0, x + 13, y0 - 7, x + 15, y0 - 7, x + 13, y0);
        // bow spray
        for (int i = 0; i < 3; i++) {
            float k = (t * 4f + i * 0.33f) % 1f;
            px.circle(c, x + 22 + k * 4, wl - k * 5, 2.5f - k, 0xDDFFFFFF);
        }
    }

    static void sailboat(Canvas c, Pix px, float x, float wl, float t, float wind) {
        float y0 = wl - 7;
        float bil = 2f + wind * 2f;
        float mx = x - 8;
        // mast, flag and the big sail behind the mast (the family stands in front of it)
        px.rect(c, mx - 1, wl - 48, 2, 41, Pix.OUTLINE);
        poly(c, px, WHITE, mx - 1, wl - 45, mx - 1, wl - 10, mx - 17 - bil, wl - 10);
        px.poly(c, RED, mx - 1, wl - 45, mx - 1, wl - 33, mx - 7 - bil * 0.5f, wl - 33);
        px.poly(c, RED, mx, wl - 48, mx - 8 - bil, wl - 47 + (float) Math.sin(t * 9) * 1.5f, mx, wl - 44);
        // hull
        poly(c, px, 0xFF2F6DB5, x - 20, y0, x + 24, y0, x + 17, wl + 2, x - 15, wl + 2);
        px.rect(c, x - 19, y0 + 1, 42, 2, WHITE);
        px.rect(c, x - 15, wl - 1, 30, 1, 0xFF214E86);
        // wind lines
        for (int i = 0; i < 3; i++) {
            float k = (t * 0.7f + i * 0.33f) % 1f;
            px.rect(c, x + 8 + k * 14, wl - 46 + i * 7, 6 + wind * 3, 1, 0x99FFFFFF);
        }
    }

    static void ferry(Canvas c, Pix px, float x, float wl, float t) {
        // smoke
        for (int i = 0; i < 4; i++) {
            float k = (t * 0.5f + i * 0.25f) % 1f;
            px.circle(c, x - 15 - k * 18, wl - 40 - k * 14, 2 + k * 3, (int) (0x99 * (1 - k)) << 24 | 0xDDDDDD);
        }
        // funnel
        px.box(c, x - 17, wl - 40, 7, 10, RED);
        px.rect(c, x - 17, wl - 37, 7, 2, 0xFF2B1D1A);
        // upper cabin
        px.box(c, x - 22, wl - 31, 26, 8, WHITE);
        for (int i = 0; i < 5; i++) px.rect(c, x - 20 + i * 5, wl - 29, 3, 3, 0xFF9FD8F0);
        // main deck cabin with windows
        px.box(c, x - 26, wl - 23, 35, 12, 0xFFF3F3F3);
        for (int i = 0; i < 7; i++) px.rect(c, x - 24 + i * 5, wl - 21, 3, 4, ((int) (t * 0.5f) + i) % 5 == 0 ? 0xFFFFE680 : 0xFF9FD8F0);
        // front deck with rail (the family stands here)
        px.box(c, x + 9, wl - 20, 20, 2, 0xFFC9CED6);
        px.rect(c, x + 9, wl - 18, 1, 6, Pix.OUTLINE);
        // hull
        poly(c, px, 0xFF2D3F63, x - 30, wl - 12, x + 30, wl - 12, x + 24, wl + 3, x - 28, wl + 3);
        px.rect(c, x - 29, wl - 9, 55, 2, RED);
        for (int i = 0; i < 9; i++) px.ball(c, x - 25 + i * 6, wl - 3, 1, 0xFF9FD8F0);
    }

    // ---- obstacles ----

    static void buoy(Canvas c, Pix px, float x, float wl, float t) {
        float b = (float) Math.sin(t * 3) * 1f;
        px.oval(c, x, wl + 1, 6, 2, 0x66FFFFFF);
        poly(c, px, RED, x - 5, wl + b, x + 5, wl + b, x + 2, wl - 11 + b, x - 2, wl - 11 + b);
        px.rect(c, x - 4, wl - 6 + b, 8, 2, WHITE);
        px.ball(c, x, wl - 13 + b, 1.5f, 0xFFFFE04A);
    }

    static void log(Canvas c, Pix px, float x, float wl, float t) {
        float b = (float) Math.sin(t * 2 + x) * 1.2f;
        px.roundBox(c, x - 11, wl - 5 + b, 22, 6, 2, 0xFF8A5A33);
        px.rect(c, x - 8, wl - 3 + b, 14, 1, 0xFF6B4423);
        px.ball(c, x + 10, wl - 2 + b, 2, 0xFFC99A62);
        px.oval(c, x, wl + 2, 11, 1.5f, 0x66FFFFFF);
    }

    static void rock(Canvas c, Pix px, float x, float wl, boolean crab, float t) {
        poly(c, px, 0xFF8C93A0, x - 10, wl + 2, x - 6, wl - 8, x + 2, wl - 11, x + 9, wl - 5, x + 11, wl + 2);
        px.poly(c, 0xFFB3BAC6, x - 5, wl - 7, x + 2, wl - 10, x + 4, wl - 6, x - 3, wl - 5);
        px.oval(c, x, wl + 2, 12, 2, 0xAAFFFFFF);
        if (crab) crab(c, px, x + 1, wl - 12, t);
    }

    static void crab(Canvas c, Pix px, float x, float y, float t) {
        float w = (float) Math.sin(t * 8) * 1.5f;
        px.oval(c, x, y, 4.5f, 3, Pix.OUTLINE);
        px.oval(c, x, y, 3.5f, 2, 0xFFE8503A);
        px.ball(c, x - 4, y - 5 + w, 1.6f, 0xFFE8503A);
        px.ball(c, x + 4, y - 5 - w, 1.6f, 0xFFE8503A);
        px.rect(c, x - 2, y - 4, 1, 2, Pix.OUTLINE);
        px.rect(c, x + 1, y - 4, 1, 2, Pix.OUTLINE);
        px.rect(c, x - 2, y - 5, 1, 1, WHITE);
        px.rect(c, x + 1, y - 5, 1, 1, WHITE);
    }

    static void whale(Canvas c, Pix px, float x, float wl, float t) {
        float b = (float) Math.sin(t * 1.6f) * 1f;
        // tail
        poly(c, px, 0xFF4F7FB0, x - 20, wl - 6 + b, x - 30, wl - 16 + b, x - 26, wl - 4 + b, x - 32, wl - 2 + b, x - 20, wl - 1 + b);
        // body
        px.oval(c, x, wl - 3 + b, 25, 10, Pix.OUTLINE);
        px.oval(c, x, wl - 3 + b, 24, 9, 0xFF5E92C6);
        px.oval(c, x + 3, wl + b, 18, 5, 0xFFB9D6EE);
        // sleepy eye and zzz
        px.rect(c, x + 12, wl - 6 + b, 4, 1, Pix.OUTLINE);
        float z = (t * 0.8f) % 1f;
        px.text(c, "Z", x + 22 + z * 5, wl - 16 - z * 12 + b, 1, 0xFFFFFFFF);
        // fountain
        float f = 0.5f + 0.5f * (float) Math.sin(t * 3f);
        for (int i = 0; i < 6; i++) {
            float k = (t * 1.4f + i * 0.17f) % 1f;
            float a = (i - 2.5f) * 0.5f;
            px.circle(c, x - 2 + a * 9 * k, wl - 12 + b - (float) Math.sin(k * Math.PI) * (10 + 6 * f), 1.6f, 0xFFC8ECFF);
        }
        px.rect(c, x - 3, wl - 14 + b, 2, 4, 0xFFC8ECFF);
        px.oval(c, x, wl + 5, 26, 2, 0xAAFFFFFF);
    }

    // ---- pickups ----

    static void chest(Canvas c, Pix px, float x, float wl, float t) {
        float b = (float) Math.sin(t * 2.5f) * 1.2f;
        px.oval(c, x, wl + 1, 10, 2, 0x66FFFFFF);
        px.box(c, x - 8, wl - 8 + b, 16, 8, 0xFF9A6234);
        px.round(c, x - 8, wl - 12 + b, 16, 5, 3, 0xFFB57A45);
        px.rect(c, x - 8, wl - 9 + b, 16, 1, 0xFF6B4423);
        px.rect(c, x - 1, wl - 11 + b, 2, 9, 0xFFFFD84A);
        px.rect(c, x - 2, wl - 6 + b, 4, 3, 0xFFFFD84A);
        px.sparkle(c, x + 5, wl - 12 + b, (t * 0.8f) % 1f);
    }

    static void bottle(Canvas c, Pix px, float x, float wl, float t) {
        float b = (float) Math.sin(t * 2.2f) * 1.5f;
        c.save();
        c.rotate(-25f + (float) Math.sin(t * 2.2f) * 8f, x, wl - 5 + b);
        px.roundBox(c, x - 3, wl - 9 + b, 6, 9, 2, 0xFFA6E6C8);
        px.rect(c, x - 1, wl - 12 + b, 2, 3, 0xFFA6E6C8);
        px.rect(c, x - 1, wl - 14 + b, 2, 2, 0xFFB57A45);
        px.rect(c, x - 1, wl - 7 + b, 2, 5, 0xFFFFF3C4);
        c.restore();
        px.sprite(c, px.star, x - 3, wl - 22 + b, 1);
    }

    // ---- friends ----

    static void dolphin(Canvas c, Pix px, float x, float y, float t, float rise, boolean rising) {
        // rise 0..1 jump height; when low only a fin shows
        if (rise < 0.08f) {
            px.poly(c, 0xFF6F8FB8, x - 3, y + 1, x + 1, y - 5, x + 3, y + 1);
            px.oval(c, x, y + 2, 9, 1.5f, 0xAAFFFFFF);
            return;
        }
        c.save();
        c.rotate(rising ? -30f : 30f, x, y);
        poly(c, px, 0xFF6F8FB8, x - 8, y, x - 15, y - 6, x - 13, y + 1, x - 15, y + 6);
        px.oval(c, x, y, 10, 4.5f, Pix.OUTLINE);
        px.oval(c, x, y, 9, 3.5f, 0xFF6F8FB8);
        px.oval(c, x + 1, y + 1.5f, 7, 1.8f, 0xFFDDEBF7);
        px.poly(c, 0xFF6F8FB8, x - 3, y - 3, x, y - 8, x + 2, y - 3);
        px.rect(c, x + 8, y, 5, 2, 0xFF6F8FB8);
        px.rect(c, x + 4, y - 2, 1, 1, Pix.OUTLINE);
        c.restore();
    }

    static void gull(Canvas c, Pix px, float x, float y, float t) {
        float f = (float) Math.sin(t * 10f) * 4f;
        px.line(c, x, y, x - 7, y - 3 - f, 2, Pix.OUTLINE);
        px.line(c, x, y, x + 7, y - 3 - f, 2, Pix.OUTLINE);
        px.line(c, x, y, x - 6, y - 3 - f, 1, WHITE);
        px.line(c, x, y, x + 6, y - 3 - f, 1, WHITE);
        px.oval(c, x, y, 4, 2.5f, Pix.OUTLINE);
        px.oval(c, x, y, 3.2f, 1.8f, WHITE);
        px.rect(c, x + 3, y - 1, 3, 1, 0xFFFFB02E);
    }

    static void turtle(Canvas c, Pix px, float x, float y, float t) {
        float p = (float) Math.sin(t * 3f) * 1.2f;
        px.oval(c, x, y + 2, 10, 2, 0x88FFFFFF);
        px.oval(c, x, y - 2, 9, 5.5f, Pix.OUTLINE);
        px.oval(c, x, y - 2, 8, 4.5f, 0xFF4FA860);
        px.rect(c, x - 3, y - 5, 2, 2, 0xFF7ACB82);
        px.rect(c, x + 1, y - 4, 3, 2, 0xFF7ACB82);
        px.ball(c, x + 10, y - 3, 2.5f, 0xFF9BD67A);
        px.rect(c, x + 10, y - 4, 1, 1, Pix.OUTLINE);
        px.rect(c, x - 5, y + 1, 4, 2 + p, 0xFF9BD67A);
        px.rect(c, x + 3, y + 1, 4, 2 - p, 0xFF9BD67A);
    }

    static void fish(Canvas c, Pix px, float x, float y, boolean up) {
        c.save();
        c.rotate(up ? -35f : 35f, x, y);
        poly(c, px, 0xFFFF9A3C, x - 5, y, x - 9, y - 3, x - 9, y + 3);
        px.oval(c, x, y, 6, 3, Pix.OUTLINE);
        px.oval(c, x, y, 5, 2.2f, 0xFFFFB347);
        px.rect(c, x + 2, y - 1, 1, 1, Pix.OUTLINE);
        c.restore();
    }

    static void wave(Canvas c, Pix px, float x, float t) {
        float y0 = 112f;
        px.oval(c, x, 148, 13, 34, 0x552B7FC0);
        px.oval(c, x, 148, 9, 26, 0x552B7FC0);
        for (int i = 0; i < 5; i++) {
            float yy = y0 + i * 14 + (float) Math.sin(t * 4 + i) * 1.5f;
            px.oval(c, x, yy, 10 - Math.abs(i - 2) * 2, 2, 0xDDFFFFFF);
        }
    }

    // ---- scenery ----

    static void cloud(Canvas c, Pix px, float x, float y, float s) {
        px.oval(c, x, y, 16 * s, 5 * s, 0xDDFFFFFF);
        px.oval(c, x + 8 * s, y - 3 * s, 9 * s, 5 * s, 0xDDFFFFFF);
        px.oval(c, x - 7 * s, y - 2 * s, 7 * s, 4 * s, 0xDDFFFFFF);
    }

    static void palm(Canvas c, Pix px, float x, float base, float h, float t) {
        float sway = (float) Math.sin(t * 1.5f + x * 0.1f) * 1.2f;
        px.line(c, x, base, x + 2 + sway, base - h, 3, Pix.OUTLINE);
        px.line(c, x, base, x + 2 + sway, base - h, 1.5f, 0xFF9A6A3C);
        float tx = x + 2 + sway, ty = base - h;
        for (int i = -2; i <= 2; i++) {
            float ex = tx + i * 5.5f, ey = ty + 3 + Math.abs(i) * 1.8f;
            px.line(c, tx, ty, ex, ey, 3, Pix.OUTLINE);
            px.line(c, tx, ty, ex, ey, 1.6f, 0xFF3FA05A);
        }
        px.ball(c, tx - 1, ty + 2, 1.2f, 0xFF7A4A2A);
    }

    static void island(Canvas c, Pix px, float x, float base, int variant, float t) {
        float w = 30 + variant * 6;
        px.oval(c, x, base + 1, w + 4, 6, 0xAAFFFFFF);
        px.oval(c, x, base - 2, w, 8, Pix.OUTLINE);
        px.oval(c, x, base - 2, w - 1, 7, 0xFFEBCF8E);
        px.oval(c, x, base - 5, w - 7, 5, 0xFF5EBB6A);
        palm(c, px, x - w * 0.35f, base - 6, 18 + variant * 2, t);
        if (variant > 0) palm(c, px, x + w * 0.3f, base - 6, 14 + variant * 2, t + 1);
        if (variant > 2) palm(c, px, x + 3, base - 7, 20, t + 2);
        if (variant == 1) px.ball(c, x + 4, base - 3, 2, 0xFFD96F6F);
    }

    static void lighthouse(Canvas c, Pix px, float x, float base, float t) {
        px.oval(c, x, base, 18, 5, Pix.OUTLINE);
        px.oval(c, x, base, 17, 4, 0xFF8C93A0);
        poly(c, px, WHITE, x - 6, base - 1, x + 6, base - 1, x + 4, base - 40, x - 4, base - 40);
        for (int i = 0; i < 3; i++) {
            float y = base - 8 - i * 12;
            px.poly(c, RED, x - 5.3f + i * 0.5f, y, x + 5.3f - i * 0.5f, y, x + 4.9f - i * 0.5f, y - 6, x - 4.9f + i * 0.5f, y - 6);
        }
        px.box(c, x - 6, base - 43, 12, 3, 0xFF3C4A63);
        px.box(c, x - 3, base - 50, 6, 7, 0xFFFFF2A0);
        poly(c, px, RED, x - 5, base - 50, x, base - 56, x + 5, base - 50);
        boolean on = (int) (t * 2) % 2 == 0;
        if (on) {
            px.poly(c, 0x66FFF2A0, x + 3, base - 48, x + 40, base - 56, x + 40, base - 40);
            px.poly(c, 0x66FFF2A0, x - 3, base - 48, x - 40, base - 56, x - 40, base - 40);
        }
    }

    /** The Statue of Liberty on its island. x centre, base the water line at its foot. */
    static void statue(Canvas c, Pix px, float x, float base, float t) {
        int green = 0xFF6BBF9E, dark = 0xFF4E9A7E, stone = 0xFFB8B2A5, stoneDark = 0xFF8F897C, gold = 0xFFFFD84A;
        // island and fort
        px.oval(c, x, base + 1, 44, 6, 0xAAFFFFFF);
        px.oval(c, x, base - 1, 40, 6, Pix.OUTLINE);
        px.oval(c, x, base - 1, 39, 5, 0xFF5EBB6A);
        poly(c, px, stone, x - 24, base - 1, x + 24, base - 1, x + 18, base - 9, x - 18, base - 9);
        px.rect(c, x - 18, base - 5, 36, 1, stoneDark);
        // pedestal
        float pt = base - 28;
        px.box(c, x - 11, pt, 22, 19, stone);
        px.rect(c, x - 11, pt + 8, 22, 1, stoneDark);
        px.box(c, x - 13, pt - 2, 26, 3, 0xFFCFC9BC);
        for (int i = 0; i < 3; i++) px.rect(c, x - 7 + i * 6, pt + 11, 3, 5, stoneDark);
        // robe
        poly(c, px, green, x - 8, pt - 1, x + 8, pt - 1, x + 6, pt - 14, x + 5, pt - 25, x - 5, pt - 25, x - 7, pt - 14);
        px.rect(c, x - 3, pt - 14, 1, 13, dark);
        px.rect(c, x + 1, pt - 12, 1, 11, dark);
        px.rect(c, x + 4, pt - 8, 1, 7, dark);
        // tablet in the left hand (the right side of the picture)
        px.line(c, x + 5, pt - 21, x + 9, pt - 17, 3, Pix.OUTLINE);
        px.line(c, x + 5, pt - 21, x + 9, pt - 17, 1.5f, green);
        px.box(c, x + 6, pt - 25, 7, 10, 0xFF8FD3B4);
        px.rect(c, x + 8, pt - 22, 3, 1, dark);
        px.rect(c, x + 8, pt - 19, 3, 1, dark);
        // raised right arm (the left side of the picture) and the torch
        px.line(c, x - 4, pt - 22, x - 10, pt - 46, 4, Pix.OUTLINE);
        px.line(c, x - 4, pt - 22, x - 10, pt - 46, 2.4f, green);
        px.box(c, x - 13, pt - 50, 6, 4, gold);
        px.rect(c, x - 11.5f, pt - 53, 3, 3, 0xFFB8861F);
        float fl = (float) Math.sin(t * 12f) * 1.2f;
        poly(c, px, 0xFFFF8A2A, x - 13, pt - 53, x - 8, pt - 53, x - 10.5f, pt - 61 - fl);
        px.poly(c, 0xFFFFE04A, x - 12, pt - 53, x - 9, pt - 53, x - 10.5f, pt - 58 - fl);
        // head and crown with rays
        for (int i = -3; i <= 3; i++) {
            double a = Math.toRadians(-90 + i * 24);
            float ex = x + (float) Math.cos(a) * 9, ey = pt - 31 + (float) Math.sin(a) * 9;
            px.line(c, x, pt - 31, ex, ey, 3, Pix.OUTLINE);
        }
        for (int i = -3; i <= 3; i++) {
            double a = Math.toRadians(-90 + i * 24);
            float ex = x + (float) Math.cos(a) * 8.5f, ey = pt - 31 + (float) Math.sin(a) * 8.5f;
            px.line(c, x, pt - 31, ex, ey, 1.4f, green);
        }
        px.ball(c, x, pt - 29, 4, green);
        px.rect(c, x - 4, pt - 32, 8, 2, dark);
        px.rect(c, x - 2, pt - 29, 1, 1, Pix.OUTLINE);
        px.rect(c, x + 1, pt - 29, 1, 1, Pix.OUTLINE);
    }

    /** A skyscraper: x left edge, base the foot y. */
    static void tower(Canvas c, Pix px, float x, float base, float w, float h, int variant, float t) {
        int[] walls = {0xFF7C8FB4, 0xFF9AA8C4, 0xFF6C7BA0, 0xFFB3BDD4, 0xFF8B97B8};
        int wall = walls[variant % walls.length];
        px.box(c, x, base - h, w, h, wall);
        if (variant % 3 == 0) {
            px.box(c, x + w * 0.2f, base - h - 8, w * 0.6f, 8, wall);
            px.rect(c, x + w / 2f - 0.5f, base - h - 17, 1, 9, Pix.OUTLINE);
        } else if (variant % 3 == 1) {
            px.poly(c, wall, x, base - h, x + w / 2f, base - h - 8, x + w, base - h);
            px.rect(c, x + w / 2f - 0.5f, base - h - 14, 1, 7, Pix.OUTLINE);
        }
        for (float wy = base - h + 4; wy < base - 4; wy += 6) {
            for (float wx = x + 3; wx < x + w - 3; wx += 5) {
                boolean lit = BoatArt.hash((int) (wx * 7 + wy * 13)) % 4 == 0;
                px.rect(c, wx, wy, 2, 3, lit ? 0xFFFFF2A0 : 0xFFC8DDF2);
            }
        }
    }
}
