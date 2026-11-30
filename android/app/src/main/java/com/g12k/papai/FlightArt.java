package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Drawing helpers of the flight: the aircraft, the obstacles and the scenery pieces. Pix shapes only. */
final class FlightArt {
    private static final int[] WALL = {0xFFE4806A, 0xFF7FA6D8, 0xFFE9C46A, 0xFF9BC4A0, 0xFFB69BD3, 0xFFD9D9E0};
    private static final int LIGHT = 0xFFFFF2A0, DARK = 0xFF3C4A63;

    private FlightArt() {
    }

    static int hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7FFFFFFF;
    }

    /** The wall color of a gate building variant. */
    static int wallColor(int variant) {
        return WALL[variant % WALL.length];
    }

    /**
     * A building with windows that are fixed by its seed (the world position of the gate, never the screen position, so
     * nothing flickers while it scrolls). On some there is an antenna with a steady red light. mood tints the wall and
     * decides when windows may change (only at night, and very rarely, see WindowLights).
     */
    static void building(Canvas c, Pix px, float x, float top, float w, float h, int variant, int seed, SceneTheme.Mood mood, float t) {
        float base = FlightStage.GY + 3f;
        float night = ScenicArt.amount(mood, SceneTheme.NIGHT);
        if (variant % 3 == 0) {
            px.rect(c, x + w / 2 - 0.5f, top - 9, 1, 9, Pix.OUTLINE);
            px.rect(c, x + w / 2 - 1.5f, top - 11, 3, 3, 0xFFE84040);
            if (night > 0.05f) px.circle(c, x + w / 2, top - 9.5f, 4, ScenicArt.alpha(0x55FF4040, night));
        }
        px.box(c, x, top, w, base - top, ScenicArt.tint(WALL[variant % WALL.length], mood));
        px.rect(c, x, top, w, 3, 0x33000000);
        int row = 0;
        for (float wy = top + 6; wy < base - 8; wy += 7, row++) {
            int col = 0;
            for (float wx = x + 3; wx < x + w - 4; wx += 6, col++) {
                boolean lit = WindowLights.lit(seed + variant, col, row, mood.night(), t);
                px.rect(c, wx, wy, 3, 4, lit ? ScenicArt.mix(0xFFF6E7A0, 0xFFFFE070, night) : ScenicArt.mix(0xFF9DB8D8, DARK, night));
            }
        }
    }

    static void tree(Canvas c, Pix px, float x, float top, float h, int variant) {
        float base = FlightStage.GY + 3f;
        float r = 10f;
        px.box(c, x - 2, top + r, 4, base - top - r, 0xFF8A5A32);
        px.ball(c, x - 5, top + r + 3, r - 2, 0xFF2F8A3C);
        px.ball(c, x + 5, top + r + 3, r - 2, 0xFF2F8A3C);
        px.ball(c, x, top + r - 2, r, variant % 2 == 0 ? 0xFF3FA84A : 0xFF4DB555);
        px.circle(c, x - 3, top + r - 5, 3, 0xFF6BCB6B);
    }

    static void palm(Canvas c, Pix px, float x, float top, float h, float t) {
        float base = FlightStage.GY + 3f;
        float sway = (float) Math.sin(t * 1.5f + x * 0.05f) * 1.5f;
        px.line(c, x, base, x + 3 + sway, top + 6, 4, Pix.OUTLINE);
        px.line(c, x, base, x + 3 + sway, top + 6, 2, 0xFFB98A4E);
        float cx = x + 3 + sway, cy = top + 6;
        int[] ex = {-14, -9, 0, 9, 14};
        int[] ey = {6, -1, -6, -1, 6};
        for (int i = 0; i < 5; i++) {
            px.line(c, cx, cy, cx + ex[i], cy + ey[i], 4, Pix.OUTLINE);
        }
        for (int i = 0; i < 5; i++) {
            px.line(c, cx, cy, cx + ex[i], cy + ey[i], 2, 0xFF2FA04A);
        }
        px.ball(c, cx - 1, cy + 2, 2, 0xFF8A5A32);
        px.ball(c, cx + 2, cy + 2, 2, 0xFF8A5A32);
    }

    static void silo(Canvas c, Pix px, float x, float top, float w) {
        float base = FlightStage.GY + 3f;
        px.box(c, x, top + 5, w, base - top - 5, 0xFFC9CFD8);
        px.rect(c, x + 2, top + 8, 2, base - top - 10, 0xFFE8ECF2);
        px.oval(c, x + w / 2, top + 6, w / 2 + 1, 6, Pix.OUTLINE);
        px.oval(c, x + w / 2, top + 6, w / 2, 5, 0xFFB04A3A);
    }

    static void barn(Canvas c, Pix px, float x, float top, float w) {
        float base = FlightStage.GY + 3f;
        px.box(c, x, top + 7, w, base - top - 7, 0xFFC8473A);
        px.poly(c, Pix.OUTLINE, x - 2, top + 8, x + w / 2, top - 2, x + w + 2, top + 8);
        px.poly(c, 0xFF8A2F2A, x, top + 7, x + w / 2, top, x + w, top + 7);
        px.rect(c, x + w / 2 - 5, base - 14, 10, 14, 0xFFF3E6D0);
        px.line(c, x + w / 2 - 5, base - 14, x + w / 2 + 5, base, 1, 0xFF8A2F2A);
        px.line(c, x + w / 2 + 5, base - 14, x + w / 2 - 5, base, 1, 0xFF8A2F2A);
    }

    static void peak(Canvas c, Pix px, float x, float top, float h, float halfBase) {
        float base = FlightStage.GY + 3f;
        px.poly(c, Pix.OUTLINE, x - halfBase - 1, base, x, top - 1, x + halfBase + 1, base);
        px.poly(c, 0xFF8F9BB8, x - halfBase, base, x, top, x + halfBase, base);
        px.poly(c, 0xFF7482A3, x, top, x + halfBase, base, x + halfBase * 0.3f, base);
        float sw = halfBase * 0.32f;
        px.poly(c, 0xFFFFFFFF, x, top, x + sw, top + h * 0.28f, x, top + h * 0.2f, x - sw, top + h * 0.28f);
    }

    static void bird(Canvas c, Pix px, float x, float y, float t, boolean gull) {
        int col = gull ? 0xFFFFFFFF : 0xFF4A4A6A;
        float flap = (float) Math.sin(t * 12) * 3f;
        px.line(c, x - 6, y - flap, x, y + 1, 3, Pix.OUTLINE);
        px.line(c, x + 6, y - flap, x, y + 1, 3, Pix.OUTLINE);
        px.line(c, x - 6, y - flap, x, y + 1, 1.5f, col);
        px.line(c, x + 6, y - flap, x, y + 1, 1.5f, col);
        px.ball(c, x, y + 1, 2, col);
        px.rect(c, x - 4, y + 1, 2, 1, 0xFFF5B342);
    }

    static void balloon(Canvas c, Pix px, float x, float y, int variant) {
        int a = new int[]{0xFFE8503A, 0xFF3DA9F5, 0xFFF5B342, 0xFF8E5BD3}[variant % 4];
        px.ball(c, x, y - 4, 9, a);
        px.rect(c, x - 2, y - 12, 4, 16, 0xFFFFFFFF);
        px.rect(c, x - 8, y - 5, 16, 2, 0xFFFFFFFF);
        px.line(c, x - 6, y + 4, x - 3, y + 7, 1, Pix.OUTLINE);
        px.line(c, x + 6, y + 4, x + 3, y + 7, 1, Pix.OUTLINE);
        px.box(c, x - 3, y + 7, 6, 4, 0xFFB98A4E);
    }

    static void kite(Canvas c, Pix px, float x, float y, int variant, float groundY, float t) {
        int a = new int[]{0xFFE8503A, 0xFFF5B342, 0xFF3DA9F5, 0xFF59C36A}[variant % 4];
        px.line(c, x, y + 6, x + 6, y + 22, 1, 0xFFFFFFFF);
        px.line(c, x + 6, y + 22, x - 4, groundY, 1, 0xFFFFFFFF);
        px.poly(c, Pix.OUTLINE, x, y - 8, x + 7, y, x, y + 7, x - 7, y);
        px.poly(c, a, x, y - 6, x + 5, y, x, y + 5, x - 5, y);
        px.line(c, x, y - 6, x, y + 5, 1, 0xFFFFFFFF);
        px.rect(c, x + 5 + (float) Math.sin(t * 6) * 1.5f, y + 14, 3, 3, a);
    }

    static void storm(Canvas c, Pix px, FlightStage.Obj o, float sx) {
        int body = o.warning() || o.bolt() ? 0xFF8C8FA8 : 0xFF646889;
        if (o.warning() && ((int) (o.age * 10) % 2 == 0)) body = 0xFFF2F2FF;
        px.ball(c, sx - 10, o.y + 1, 8, body);
        px.ball(c, sx + 10, o.y + 1, 8, body);
        px.ball(c, sx, o.y - 3, 10, body);
        px.rect(c, sx - 14, o.y + 1, 28, 6, body);
        if (o.warning()) px.text(c, "!", sx, o.y - 4, 1, 0xFFFFE04A);
        if (o.bolt()) {
            float y0 = o.y + 8;
            float y1 = y0 + o.len;
            px.poly(c, 0xFFFFE04A, sx + 2, y0, sx - 3, y0 + o.len * 0.5f, sx, y0 + o.len * 0.5f, sx - 2, y1,
                    sx + 4, y0 + o.len * 0.45f, sx + 1, y0 + o.len * 0.45f);
        }
    }

    static void cow(Canvas c, Pix px, float x, float y) {
        px.box(c, x - 6, y - 5, 12, 6, 0xFFFFFFFF);
        px.rect(c, x - 3, y - 4, 3, 3, 0xFF2B1D1A);
        px.rect(c, x + 2, y - 3, 3, 3, 0xFF2B1D1A);
        px.box(c, x + 5, y - 7, 4, 4, 0xFFFFFFFF);
        px.rect(c, x - 5, y + 1, 2, 3, Pix.OUTLINE);
        px.rect(c, x + 3, y + 1, 2, 3, Pix.OUTLINE);
    }

    static void umbrella(Canvas c, Pix px, float x, float y, int variant) {
        int a = new int[]{0xFFE8503A, 0xFF3DA9F5, 0xFFF5B342, 0xFF59C36A}[variant % 4];
        px.rect(c, x, y - 8, 1, 9, Pix.OUTLINE);
        px.poly(c, Pix.OUTLINE, x - 8, y - 6, x, y - 12, x + 9, y - 6);
        px.poly(c, a, x - 7, y - 7, x, y - 11, x + 8, y - 7);
        px.rect(c, x - 2, y - 10, 2, 3, 0xFFFFFFFF);
    }

    static void bush(Canvas c, Pix px, float x, float y, int variant) {
        px.ball(c, x - 3, y, 3, 0xFF3FA84A);
        px.ball(c, x + 3, y, 3, 0xFF2F8A3C);
        if (variant % 2 == 0) px.rect(c, x, y - 3, 2, 2, 0xFFE8503A);
    }

    static void car(Canvas c, Pix px, float x, float y, int variant) {
        int a = new int[]{0xFFE8503A, 0xFF3DA9F5, 0xFFF5B342, 0xFFFFFFFF}[variant % 4];
        px.box(c, x - 7, y - 4, 14, 4, a);
        px.box(c, x - 4, y - 7, 8, 3, a);
        px.rect(c, x - 3, y - 6, 6, 2, 0xFFBFE6F5);
        px.ball(c, x - 4, y + 1, 1.5f, 0xFF2B1D1A);
        px.ball(c, x + 4, y + 1, 1.5f, 0xFF2B1D1A);
    }

    static void bubbleFruit(Canvas c, Pix px, float x, float y, int variant, float t) {
        float bob = (float) Math.sin(t * 3 + x) * 1.5f;
        px.circle(c, x, y + bob, 8, Pix.OUTLINE);
        px.circle(c, x, y + bob, 7, 0x88DFF4FF);
        px.sprite(c, px.fruit[variant % 4], x - px.fruit[variant % 4].getWidth() / 2f, y + bob - px.fruit[variant % 4].getHeight() / 2f, 1);
        px.rect(c, x - 4, y + bob - 5, 2, 2, 0xFFFFFFFF);
    }

    static void goldStar(Canvas c, Pix px, float x, float y, float t) {
        float s = 1f + 0.15f * (float) Math.sin(t * 8);
        px.sparkle(c, x, y, (t * 0.7f) % 1f);
        px.sprite(c, px.star, x - px.star.getWidth() * s / 2f, y - px.star.getHeight() / 2f, 1);
        px.sprite(c, px.star, x - px.star.getWidth() / 2f, y - px.star.getHeight() / 2f, 2);
    }

    private static void head(Canvas c, Pix px, Bitmap b, float x, float y, float w, float h) {
        c.save();
        c.clipRect(x, y, x + w, y + h);
        px.sprite(c, b, x + w / 2f - b.getWidth() / 2f, y - 1, 1);
        c.restore();
    }

    private static Bitmap[] heads(Pix px, Game g) {
        if (g.companion == Game.C_TRIO) return new Bitmap[]{px.kid0, px.comp[Game.C_PEDRO][0], px.comp[Game.C_BIA][0]};
        return new Bitmap[]{px.kid0, px.comp[g.companion][0]};
    }

    /** A friendly little passenger plane facing right: white with a colored stripe, heads in the windows. */
    static void plane(Canvas c, Pix px, Game g, float x, float y, float tilt, boolean wheels, int stripe, float t) {
        c.save();
        c.rotate((float) Math.toDegrees(tilt), x, y);
        float sp = (float) (t * 40);
        // tail fin, wing behind, body
        px.poly(c, Pix.OUTLINE, x - 21, y - 12, x - 15, y - 12, x - 11, y - 3, x - 21, y - 3);
        px.poly(c, stripe, x - 20, y - 11, x - 16, y - 11, x - 13, y - 4, x - 20, y - 4);
        px.oval(c, x, y, 21, 8, Pix.OUTLINE);
        px.oval(c, x, y, 20, 7, 0xFFFFFFFF);
        px.rect(c, x - 19, y + 2, 38, 3, stripe);
        px.poly(c, Pix.OUTLINE, x - 6, y + 4, x + 5, y + 4, x - 3, y + 13, x - 11, y + 13);
        px.poly(c, 0xFFE6ECF2, x - 6, y + 4, x + 3, y + 4, x - 4, y + 12, x - 10, y + 12);
        Bitmap[] hs = heads(px, g);
        float wx = x - 3 - (hs.length - 1) * 4.5f;
        for (int i = 0; i < hs.length; i++) {
            float bx = wx + i * 9f;
            px.rect(c, bx - 1, y - 6, 10, 9, Pix.OUTLINE);
            px.rect(c, bx, y - 5, 8, 7, 0xFFBFE6F5);
            head(c, px, hs[i], bx, y - 5, 8, 7);
        }
        // nose spinner and propeller blur
        px.ball(c, x + 21, y + 1, 2, 0xFFE8503A);
        float pr = 6f * Math.abs((float) Math.cos(sp));
        px.rect(c, x + 22, y + 1 - pr, 2, pr * 2, 0x99FFFFFF);
        if (wheels) {
            px.ball(c, x - 9, y + 9, 2.5f, 0xFF2B1D1A);
            px.ball(c, x + 9, y + 9, 2.5f, 0xFF2B1D1A);
        }
        c.restore();
    }

    /** A round colorful helicopter facing right with a spinning rotor. */
    static void helicopter(Canvas c, Pix px, Game g, float x, float y, float tilt, boolean skids, int color, float t) {
        c.save();
        c.rotate((float) Math.toDegrees(tilt), x, y);
        // tail
        px.line(c, x - 10, y - 1, x - 26, y - 5, 5, Pix.OUTLINE);
        px.line(c, x - 10, y - 1, x - 26, y - 5, 3, color);
        px.rect(c, x - 28, y - 11, 3, 8, Pix.OUTLINE);
        px.rect(c, x - 27, y - 10, 1, 6, 0xFFFFFFFF);
        float tr = 5f * Math.abs((float) Math.sin(t * 50));
        px.rect(c, x - 33, y - 7 - tr / 2, 2, tr + 2, 0x99FFFFFF);
        // body
        px.ball(c, x, y, 12, color);
        px.oval(c, x, y + 6, 11, 4, 0x33FFFFFF);
        px.rect(c, x - 12, y + 3, 24, 2, 0xFFFFFFFF);
        Bitmap[] hs = heads(px, g);
        float ww = hs.length > 2 ? 7f : 8f;
        float bx0 = x - ww * hs.length / 2f;
        for (int i = 0; i < hs.length; i++) {
            float bx = bx0 + i * ww;
            px.rect(c, bx - 0.5f, y - 7, ww + 1, 9, Pix.OUTLINE);
            px.rect(c, bx, y - 6, ww - 1, 7, 0xFFBFE6F5);
            head(c, px, hs[i], bx, y - 6, ww - 1, 7);
        }
        // rotor
        px.rect(c, x - 1, y - 15, 2, 4, Pix.OUTLINE);
        float len = 26f * Math.abs((float) Math.cos(t * 28));
        px.line(c, x - len, y - 16, x + len, y - 16, 3, Pix.OUTLINE);
        px.line(c, x - len, y - 16, x + len, y - 16, 1.5f, 0xFFDDE3EC);
        // skids
        px.line(c, x - 11, y + 15, x + 12, y + 15, 2, Pix.OUTLINE);
        px.line(c, x - 6, y + 11, x - 7, y + 15, 1, Pix.OUTLINE);
        px.line(c, x + 6, y + 11, x + 7, y + 15, 1, Pix.OUTLINE);
        c.restore();
    }

    /** A big arrow pointing up (dir -1) or down (dir 1). */
    static void arrow(Canvas c, Pix px, float x, float y, int dir, float pulse) {
        float s = 1f + 0.12f * pulse;
        float h = 9 * s, w = 10 * s;
        float tip = y + dir * h;
        px.poly(c, Pix.OUTLINE, x - w - 1, y - dir * 2 - dir, x + w + 1, y - dir * 2 - dir, x, tip + dir);
        px.poly(c, 0xFFFFE04A, x - w, y - dir * 2, x + w, y - dir * 2, x, tip);
        px.rect(c, x - 3, Math.min(y - dir * 2, y - dir * 10), 6, 8, 0xFFFFE04A);
    }
}
