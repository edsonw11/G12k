package com.g12k.papai;

import android.graphics.Canvas;

/** Pixel art for the final boss: DOUTOR PARAFUSO and his flying machine, the umbrella escape, the school gate and padlock. */
final class BossArt {
    static final int METAL = 0xFF9AA8BA, METAL_L = 0xFFC9D3E0, METAL_D = 0xFF5E6B80;
    static final int RED = 0xFFE0443A, RED_L = 0xFFFF7A5C, RED_D = 0xFF9C2A24;
    static final int SKIN = 0xFFF6CCA6, SKIN_ANGRY = 0xFFF29A86, COAT = 0xFFF4F4F0, COAT_D = 0xFFC8CCD4;
    static final int MOUSTACHE = 0xFFB4B4BE, MOUSTACHE_L = 0xFFDADAE2, GOGGLE = 0xFF6A4424, LENS = 0xFF8FE0FF;
    static final int BRASS = 0xFFE8B23C, BRASS_D = 0xFFA87420, SWEAT = 0xFF7FD4FF, YELLOW = 0xFFFFE14A;

    static final int ARM_IDLE = 0, ARM_UP = 1, ARM_HOLD = 2, ARM_SLAM = 3;

    private BossArt() {
    }

    /**
     * The whole boss: machine centered at x,y (about 76 px wide with the propellers). angry: phase 3 red; hurt: sweat and
     * worried eyebrows; laugh: open mouth; arm pose for the telegraphs; side the arm that holds a toy (-1 or 1).
     */
    static void boss(Canvas c, Pix px, float x, float y, float t, boolean angry, boolean hurt, boolean laugh, int pose,
                     int side, boolean broken) {
        int body = angry ? RED : METAL, bodyL = angry ? RED_L : METAL_L, bodyD = angry ? RED_D : METAL_D;
        // the big screw mast behind the man, turning
        px.rect(c, x - 4, y - 44, 8, 40, Pix.OUTLINE);
        px.rect(c, x - 3, y - 43, 6, 38, BRASS);
        float off = (t * 10) % 4;
        for (int i = 0; i < 10; i++) {
            float ly = y - 43 + i * 4 + off;
            if (ly < y - 6) px.line(c, x - 3, ly + 1.5f, x + 3, ly, 1, BRASS_D);
        }
        px.roundBox(c, x - 10, y - 50, 20, 6, 2, BRASS);
        px.rect(c, x - 1, y - 50, 2, 6, BRASS_D);
        if (!broken) {
            float w = 14 * (float) Math.abs(Math.cos(t * 9));
            px.line(c, x - w, y - 52, x + w, y - 52, 2, METAL_D);
        }
        // propellers on posts
        for (int s = -1; s <= 1; s += 2) {
            float hx = x + s * 31, hy = y - 4;
            if (broken && s == 1) {
                px.line(c, x + 26, y + 6, x + 34, y + 2, 2, Pix.OUTLINE);
                continue;
            }
            px.line(c, hx, y + 6, hx, hy, 2, Pix.OUTLINE);
            px.ball(c, hx, hy, 2, bodyD);
            float w = 2 + 9 * (float) Math.abs(Math.cos(t * 23 + s));
            px.line(c, hx - w, hy - 2, hx + w, hy - 2, 2, Pix.OUTLINE);
            px.line(c, hx - w + 1, hy - 2, hx + w - 1, hy - 2, 1, METAL_L);
        }
        man(c, px, x, y - 6, t, angry, hurt, laugh, true);
        // the bowl
        px.oval(c, x, y + 10, 37, 15, Pix.OUTLINE);
        px.oval(c, x, y + 10, 36, 14, body);
        px.oval(c, x, y + 6, 33, 7, bodyL);
        px.oval(c, x, y + 7, 30, 5, body);
        px.rect(c, x - 34, y + 12, 68, 2, bodyD);
        for (int i = -3; i <= 3; i++) px.circle(c, x + i * 9, y + 17, 1, bodyD);
        boolean on = ((int) (t * 4)) % 2 == 0;
        px.ball(c, x - 16, y + 10, 2.5f, on ? YELLOW : 0xFF8A7A30);
        px.ball(c, x + 16, y + 10, 2.5f, on ? 0xFF8A7A30 : YELLOW);
        // nozzle and flame
        px.box(c, x - 6, y + 23, 12, 4, bodyD);
        if (!broken) {
            float fl = 4 + (float) Math.abs(Math.sin(t * 30)) * 4;
            px.poly(c, 0xFFFF9F43, x - 5, y + 27, x + 5, y + 27, x, y + 27 + fl + 3);
            px.poly(c, YELLOW, x - 3, y + 27, x + 3, y + 27, x, y + 27 + fl);
        }
        // two mechanical arms
        for (int s = -1; s <= 1; s += 2) {
            if (broken && s == -1) continue;
            float sx = x + s * 28, sy = y + 14, ex, ey, hx, hy;
            int p = pose == ARM_HOLD && s != side ? ARM_IDLE : pose;
            switch (p) {
                case ARM_UP:
                    ex = x + s * 44;
                    ey = y + 2;
                    hx = x + s * 42;
                    hy = y - 14;
                    break;
                case ARM_HOLD:
                    ex = x + s * 36;
                    ey = y + 26;
                    hx = x + s * 23;
                    hy = y + 19;
                    break;
                case ARM_SLAM:
                    ex = x + s * 44;
                    ey = y + 30;
                    hx = x + s * 42;
                    hy = y + 50;
                    break;
                default:
                    float sw = (float) Math.sin(t * 3 + s) * 2;
                    ex = x + s * 40;
                    ey = y + 24 + sw;
                    hx = x + s * 38;
                    hy = y + 34 + sw;
                    break;
            }
            arm(c, px, sx, sy, ex, ey, hx, hy, bodyD);
        }
    }

    private static void arm(Canvas c, Pix px, float sx, float sy, float ex, float ey, float hx, float hy, int color) {
        px.line(c, sx, sy, ex, ey, 5, Pix.OUTLINE);
        px.line(c, ex, ey, hx, hy, 5, Pix.OUTLINE);
        px.line(c, sx, sy, ex, ey, 3, color);
        px.line(c, ex, ey, hx, hy, 3, color);
        px.ball(c, sx, sy, 2.5f, METAL_L);
        px.ball(c, ex, ey, 2.5f, METAL_L);
        // pincer claw
        float dx = hx - ex, dy = hy - ey;
        float len = (float) Math.max(1, Math.sqrt(dx * dx + dy * dy));
        float ux = dx / len, uy = dy / len;
        px.line(c, hx, hy, hx + ux * 5 - uy * 4, hy + uy * 5 + ux * 4, 2, Pix.OUTLINE);
        px.line(c, hx, hy, hx + ux * 5 + uy * 4, hy + uy * 5 - ux * 4, 2, Pix.OUTLINE);
        px.ball(c, hx, hy, 2, BRASS);
    }

    /** The doctor himself: bald head, round goggles, angry eyebrows, huge curly moustache, lab coat. x,y is the chin area. */
    static void man(Canvas c, Pix px, float x, float y, float t, boolean angry, boolean hurt, boolean laugh, boolean seated) {
        // lab coat
        px.roundBox(c, x - 12, y - 2, 24, seated ? 14 : 16, 3, COAT);
        px.poly(c, COAT_D, x - 4, y - 2, x + 4, y - 2, x, y + 6);
        px.poly(c, RED, x - 1.5f, y + 1, x + 1.5f, y + 1, x + 2, y + 8, x - 2, y + 8);
        px.rect(c, x - 9, y + 5, 4, 3, COAT_D);
        // head
        float hy = y - 11;
        px.ball(c, x, hy, 10, angry ? SKIN_ANGRY : SKIN);
        px.rect(c, x - 6, hy - 8, 4, 2, 0xFFFFFFFF);
        px.ball(c, x - 10, hy + 1, 3, MOUSTACHE);
        px.ball(c, x + 10, hy + 1, 3, MOUSTACHE);
        // goggles
        px.rect(c, x - 10, hy - 3, 20, 2, Pix.OUTLINE);
        for (int s = -1; s <= 1; s += 2) {
            px.ball(c, x + s * 4.5f, hy - 2, 4, GOGGLE);
            px.circle(c, x + s * 4.5f, hy - 2, 2.6f, LENS);
            px.circle(c, x + s * 4.5f, hy - 2, 1f, Pix.OUTLINE);
            px.rect(c, x + s * 4.5f - 2, hy - 4, 1, 1, 0xFFFFFFFF);
        }
        // eyebrows: angry slant in, worried slant out when hurt
        for (int s = -1; s <= 1; s += 2) {
            float outer = hurt ? hy - 7 : hy - 10, inner = hurt ? hy - 10 : hy - 6.5f;
            px.line(c, x + s * 9, outer, x + s * 2, inner, 3, Pix.OUTLINE);
            px.line(c, x + s * 9, outer, x + s * 2, inner, 1.5f, 0xFF8A8A94);
        }
        // mouth
        if (laugh) {
            float o = 2.5f + (float) Math.abs(Math.sin(t * 18)) * 1.5f;
            px.oval(c, x, hy + 7, 4.5f, o + 0.5f, Pix.OUTLINE);
            px.oval(c, x, hy + 7, 3.5f, o, 0xFF7A1F2B);
            px.rect(c, x - 2, hy + 7 + o - 2, 4, 1.5f, 0xFFF08A96);
        } else if (hurt) {
            px.oval(c, x, hy + 8, 2.5f, 2, Pix.OUTLINE);
        } else {
            px.line(c, x - 3, hy + 8, x + 3, hy + 7, 1, Pix.OUTLINE);
        }
        // the huge curly moustache
        for (int s = -1; s <= 1; s += 2) {
            px.oval(c, x + s * 5.5f, hy + 4, 7, 3.5f, Pix.OUTLINE);
            px.oval(c, x + s * 5.5f, hy + 4, 6, 2.6f, MOUSTACHE);
            px.oval(c, x + s * 4.5f, hy + 3, 3.5f, 1.2f, MOUSTACHE_L);
            float wig = (float) Math.sin(t * (laugh ? 20 : 4)) * 1;
            px.ball(c, x + s * 12.5f, hy + 1.5f + wig, 2.2f, MOUSTACHE);
            px.circle(c, x + s * 12.5f, hy + 1.5f + wig, 0.9f, MOUSTACHE_L);
        }
        // sweat when hurt, steam when angry
        if (hurt) {
            float d = (t * 20) % 8;
            px.ball(c, x + 11, hy - 6 + d, 1.4f, SWEAT);
            px.ball(c, x - 12, hy - 2 + (d + 4) % 8, 1.2f, SWEAT);
        }
        if (angry && ((int) (t * 3)) % 2 == 0) {
            px.ball(c, x - 9, hy - 14 - (t * 10) % 4, 2, 0xEEFFFFFF);
            px.ball(c, x + 9, hy - 15 - (t * 10 + 2) % 4, 2, 0xEEFFFFFF);
        }
    }

    /** The doctor floating away under a striped umbrella, shaking his fist. */
    static void umbrellaMan(Canvas c, Pix px, float x, float y, float t) {
        float sway = (float) Math.sin(t * 2.5f) * 3;
        float ux = x + sway, uy = y - 30;
        // canopy: a striped dome with a scalloped rim
        dome(c, px, ux, uy, 21, 12, Pix.OUTLINE);
        dome(c, px, ux, uy, 20, 11, RED);
        for (int i = -1; i <= 1; i += 2) px.poly(c, 0xFFFFFFFF, ux + i * 3, uy - 10, ux + i * 10, uy - 8, ux + i * 13, uy, ux + i * 6, uy);
        for (int i = -2; i <= 2; i++) px.ball(c, ux + i * 8, uy, 2.5f, i % 2 == 0 ? RED : 0xFFFFFFFF);
        px.rect(c, ux - 1, uy - 13, 2, 3, Pix.OUTLINE);
        px.line(c, ux, uy, ux, y - 6, 1.5f, Pix.OUTLINE);
        // legs dangling
        float kick = (float) Math.sin(t * 6) * 2;
        px.line(c, x - 3, y + 12, x - 4 - kick, y + 20, 2, Pix.OUTLINE);
        px.line(c, x + 3, y + 12, x + 4 + kick, y + 20, 2, Pix.OUTLINE);
        man(c, px, x, y, t, true, false, false, false);
        // arm up to the umbrella, other arm shaking the fist
        px.line(c, x - 10, y + 2, ux - 1, y - 6, 2, COAT_D);
        float fist = (float) Math.sin(t * 16) * 3;
        px.line(c, x + 11, y + 2, x + 17, y - 6 + fist, 2, COAT_D);
        px.ball(c, x + 18, y - 7 + fist, 2.5f, SKIN);
    }

    /** The upper half of an ellipse, flat side down. */
    static void dome(Canvas c, Pix px, float cx, float cy, float rx, float ry, int color) {
        int n = 12;
        float[] xy = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI + Math.PI * i / n;
            xy[i * 2] = cx + (float) Math.cos(a) * rx;
            xy[i * 2 + 1] = cy + (float) Math.sin(a) * ry;
        }
        px.poly(c, color, xy);
    }

    /** The broken machine on the ground (or spinning when spin is set): bent, smoking, missing parts. */
    static void brokenMachine(Canvas c, Pix px, float x, float y, float spin, float t) {
        float rx = spin > 0 ? 8 + 28 * (float) Math.abs(Math.cos(spin)) : 36;
        px.oval(c, x, y + 4, rx + 1, 13, Pix.OUTLINE);
        px.oval(c, x, y + 4, rx, 12, METAL_D);
        px.oval(c, x, y, rx - 3, 5, METAL);
        if (spin <= 0) {
            px.rect(c, x - 30, y + 6, 60, 2, Pix.OUTLINE);
            px.line(c, x - 2, y - 4, x + 6, y - 20, 3, BRASS_D);
            px.roundBox(c, x + 2, y - 24, 12, 4, 1, BRASS);
            px.line(c, x - 20, y, x - 30, y - 10, 2, Pix.OUTLINE);
            px.ball(c, x - 31, y - 11, 2, METAL_L);
            px.ball(c, x + 18, y + 4, 2, ((int) (t * 6)) % 2 == 0 ? 0xFFFF6040 : 0xFF602020);
        } else {
            px.ball(c, x - rx * 0.5f * (float) Math.cos(spin), y + 4, 2.5f, YELLOW);
        }
    }

    /** The school behind the arena. */
    static void school(Canvas c, Pix px, int viewW, float ground, float t) {
        float w = Math.min(220, viewW - 50), x0 = (viewW - w) / 2f, top = 62, h = ground - 26 - top;
        px.box(c, x0, top, w, h, 0xFFF3C977);
        px.poly(c, Pix.OUTLINE, x0 - 7, top + 1, viewW / 2f, top - 25, x0 + w + 7, top + 1);
        px.poly(c, 0xFFD9573F, x0 - 5, top, viewW / 2f, top - 23, x0 + w + 5, top);
        px.ball(c, viewW / 2f, top - 9, 7, 0xFFFFFFFF);
        px.line(c, viewW / 2f, top - 9, viewW / 2f, top - 14, 1, Pix.OUTLINE);
        float a = t * 0.5f;
        px.line(c, viewW / 2f, top - 9, viewW / 2f + (float) Math.cos(a) * 4, top - 9 + (float) Math.sin(a) * 4, 1, Pix.OUTLINE);
        int cols = Math.max(3, (int) (w / 34));
        float step = w / cols;
        for (int r = 0; r < 2; r++) {
            for (int i = 0; i < cols; i++) {
                float wx = x0 + i * step + step / 2 - 7;
                if (r == 1 && i == cols / 2) continue;
                px.box(c, wx, top + 8 + r * 24, 14, 12, 0xFF9FD8F5);
                px.rect(c, wx + 6, top + 8 + r * 24, 2, 12, 0xFFFFFFFF);
            }
        }
        px.box(c, viewW / 2f - 9, top + h - 22, 18, 22, 0xFF8A5A3A);
        px.text(c, "ESCOLA", viewW / 2f, top + h - 31, 1, 0xFF2E6FD8);
    }

    /** The fence and the school gate, with a giant padlock until he is defeated. */
    static void gate(Canvas c, Pix px, int viewW, float ground, boolean broken, float t) {
        float fy = ground - 26;
        boolean hd = c instanceof HdCanvas;
        if (hd) { // 32 bits: soft rails behind the pointed pickets
            px.rail(c, 0, fy + 3.5f, viewW, 3, 0xFF3A5E80);
            px.rail(c, 0, fy + 17.5f, viewW, 3, 0xFF3A5E80);
        } else {
            px.rect(c, 0, fy + 4, viewW, 2, Pix.OUTLINE);
            px.rect(c, 0, fy + 18, viewW, 2, Pix.OUTLINE);
        }
        for (float x = 3; x < viewW; x += 8) {
            if (Math.abs(x - viewW / 2f) < 24) continue;
            px.picket(c, x, fy, 3, 26, 0xFF4E7FA8);
        }
        float gx = viewW / 2f;
        px.box(c, gx - 26, fy - 8, 4, 34, 0xFF3A5E80);
        px.box(c, gx + 22, fy - 8, 4, 34, 0xFF3A5E80);
        if (!broken) {
            for (float x = gx - 20; x < gx + 21; x += 5) px.box(c, x, fy - 4, 2, 30, 0xFF5E92BE);
            px.rect(c, gx - 21, fy + 8, 42, 2, Pix.OUTLINE);
            px.rect(c, gx - 1, fy - 4, 2, 30, Pix.OUTLINE);
            // chain and the giant padlock
            for (int i = -4; i <= 4; i++) px.ball(c, gx + i * 3, fy + 9 + Math.abs(i) * 0.5f, 1.3f, 0xFFB0B0B8);
            float bob = (float) Math.sin(t * 2) * 0.5f;
            px.oval(c, gx, fy + 6 + bob, 7, 7, Pix.OUTLINE);
            px.oval(c, gx, fy + 6 + bob, 5, 5, 0xFFB0B0B8);
            px.oval(c, gx, fy + 6 + bob, 3, 3, 0xFF8FD3FF);
            px.roundBox(c, gx - 9, fy + 8 + bob, 18, 15, 3, BRASS);
            px.rect(c, gx - 7, fy + 10 + bob, 3, 11, 0xFFF5D27A);
            px.ball(c, gx, fy + 14 + bob, 2, Pix.OUTLINE);
            px.rect(c, gx - 0.5f, fy + 15 + bob, 1, 4, Pix.OUTLINE);
        } else {
            // the gate swung open, padlock pieces on the ground
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 3; i++) px.box(c, gx + s * (22 - i * 2) - 1, fy - 4, 1, 30, 0xFF5E92BE);
            }
            px.roundBox(c, gx - 16, ground - 7, 9, 6, 2, BRASS);
            px.roundBox(c, gx + 6, ground - 6, 8, 5, 2, BRASS);
            px.line(c, gx - 4, ground - 3, gx + 2, ground - 6, 2, 0xFFB0B0B8);
        }
    }

    /** A big toy ball with a stripe, spinning: the slow projectile of the first phase. */
    static void toyBall(Canvas c, Pix px, float x, float y, float t) {
        px.ball(c, x, y, 8, 0xFFE0443A);
        float w = 6 * (float) Math.abs(Math.cos(t * 6));
        px.oval(c, x, y, Math.max(1, w), 7.5f, 0xFFFFFFFF);
        px.circle(c, x - 3, y - 4, 2, 0xFFFF9A8A);
    }

    /** A big gear with eight fat teeth, turning: the falling projectile of the second phase. */
    static void bigGear(Canvas c, Pix px, float x, float y, float t) {
        for (int i = 0; i < 8; i++) {
            double an = t * 4 + i * Math.PI / 4;
            px.ball(c, x + (float) Math.cos(an) * 8, y + (float) Math.sin(an) * 8, 2.6f, METAL_D);
        }
        px.ball(c, x, y, 7, METAL);
        px.circle(c, x, y, 3, BRASS);
        px.circle(c, x, y, 1.2f, Pix.OUTLINE);
    }

    /** The landing ring on the ground: where it will land, filling up as it gets close (k 0..1). */
    static void ring(Canvas c, Pix px, float x, float groundY, float radius, float k, boolean on) {
        px.oval(c, x, groundY + 4, radius + 1.5f, radius * 0.26f + 1.5f, Pix.OUTLINE);
        px.oval(c, x, groundY + 4, radius, radius * 0.26f, on ? 0xFFFFE14A : 0xFFFFFFFF);
        px.oval(c, x, groundY + 4, Math.max(1, radius * k), Math.max(0.5f, radius * 0.26f * k), 0xFFE0443A);
    }

    /** A round yellow warning sign with a big exclamation mark. */
    static void warningSign(Canvas c, Pix px, float x, float y) {
        px.ball(c, x, y, 9, YELLOW);
        px.rect(c, x - 1.5f, y - 6, 3, 8, Pix.OUTLINE);
        px.rect(c, x - 1.5f, y + 4, 3, 3, Pix.OUTLINE);
    }
}
