package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers for the monster hunt: the silly monsters, the puffs, the blaster shots. Pix shapes only. */
final class MonsterArt {
    static final int[] MAIN = {0xFFE8483C, 0xFF3C8CE8, 0xFF48C24A, 0xFFFFD43C, 0xFF9B55D8};

    private MonsterArt() {
    }

    static int mix(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    static int hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        return h & 0x7FFFFFFF;
    }

    static void eye(Canvas c, Pix px, float x, float y, float r, float look) {
        px.ball(c, x, y, r, 0xFFFFFFFF);
        px.circle(c, x + look * r * 0.35f, y + 0.5f, Math.max(1f, r * 0.5f), Pix.OUTLINE);
    }

    static void happyEye(Canvas c, Pix px, float x, float y, float r) {
        px.line(c, x - r, y + 1, x, y - 1, 1.2f, Pix.OUTLINE);
        px.line(c, x, y - 1, x + r, y + 1, 1.2f, Pix.OUTLINE);
    }

    /** One silly monster centered at its position (m.x, m.y). */
    static void monster(Canvas c, Pix px, MonsterStage.Monster m, float time) {
        int main = MAIN[m.color];
        boolean flash = m.hitT > 0 && ((int) (m.hitT * 20)) % 2 == 0;
        if (flash) main = 0xFFFFFFFF;
        int dark = mix(main, 0xFF000000, 0.25f), light = mix(main, 0xFFFFFFFF, 0.45f);
        float r = m.r, x = m.x, y = m.y;
        boolean giggle = m.state == 1;
        float sq = m.state == 2 ? 0.7f : 1f;
        r *= sq;
        switch (m.type) {
            case MonsterStage.SLIME: {
                float w = 1f + 0.08f * (float) Math.sin(m.t * 6);
                px.oval(c, x, y + r * 0.2f, r * 1.25f * w + 1, r * 0.8f + 1, Pix.OUTLINE);
                px.oval(c, x, y + r * 0.2f, r * 1.25f * w, r * 0.8f, main);
                px.circle(c, x, y - r * 0.2f, r * 0.8f + 1, Pix.OUTLINE);
                px.circle(c, x, y - r * 0.2f, r * 0.8f, main);
                px.oval(c, x - r * 0.35f, y - r * 0.5f, r * 0.25f, r * 0.15f, light);
                face(c, px, x, y - r * 0.15f, r, giggle, 2);
                break;
            }
            case MonsterStage.FUZZ: {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 + m.t * 0.5;
                    px.line(c, x, y, x + (float) Math.cos(a) * (r + 3), y + (float) Math.sin(a) * (r + 3), 2f, dark);
                }
                px.ball(c, x, y, r, main);
                px.circle(c, x - r * 0.35f, y - r * 0.45f, r * 0.25f, light);
                if (giggle) happyEye(c, px, x, y - 1, r * 0.4f);
                else eye(c, px, x, y - 1, r * 0.45f + 1, (float) Math.sin(m.t * 2));
                mouth(c, px, x, y + r * 0.5f, r * 0.4f, giggle);
                break;
            }
            case MonsterStage.BAT: {
                float flap = (float) Math.sin(m.t * 14) * 4;
                px.poly(c, Pix.OUTLINE, x - r * 0.5f, y, x - r * 2f, y - r * 0.8f - flap, x - r * 1.6f, y + r * 0.7f);
                px.poly(c, dark, x - r * 0.6f, y, x - r * 1.8f, y - r * 0.7f - flap, x - r * 1.5f, y + r * 0.5f);
                px.poly(c, Pix.OUTLINE, x + r * 0.5f, y, x + r * 2f, y - r * 0.8f - flap, x + r * 1.6f, y + r * 0.7f);
                px.poly(c, dark, x + r * 0.6f, y, x + r * 1.8f, y - r * 0.7f - flap, x + r * 1.5f, y + r * 0.5f);
                px.poly(c, Pix.OUTLINE, x - r * 0.8f, y - r * 0.6f, x - r * 0.6f, y - r * 1.5f, x - r * 0.1f, y - r * 0.8f);
                px.poly(c, Pix.OUTLINE, x + r * 0.8f, y - r * 0.6f, x + r * 0.6f, y - r * 1.5f, x + r * 0.1f, y - r * 0.8f);
                px.ball(c, x, y, r, main);
                face(c, px, x, y, r, giggle, 1);
                break;
            }
            default: {
                float hop = (float) Math.abs(Math.sin(m.t * 4f));
                float sy = 1.1f - hop * 0.25f, sxx = 0.9f + hop * 0.2f;
                px.oval(c, x, y, r * sxx + 1, r * sy + 1, Pix.OUTLINE);
                px.oval(c, x, y, r * sxx, r * sy, main);
                px.oval(c, x - r * 0.3f, y - r * 0.5f, r * 0.22f, r * 0.14f, light);
                px.rect(c, x - 1, y - r * sy - 4, 2, 4, Pix.OUTLINE);
                px.ball(c, x, y - r * sy - 4, 2, dark);
                face(c, px, x, y - r * 0.1f, r, giggle, 2);
            }
        }
    }

    private static void face(Canvas c, Pix px, float x, float y, float r, boolean giggle, int eyes) {
        float er = r * 0.28f + 0.6f;
        if (eyes == 2) {
            if (giggle) {
                happyEye(c, px, x - r * 0.38f, y, er);
                happyEye(c, px, x + r * 0.38f, y, er);
            } else {
                eye(c, px, x - r * 0.38f, y, er, -1);
                eye(c, px, x + r * 0.38f, y, er, -1);
            }
        } else {
            happyOrEye(c, px, x - r * 0.3f, y, er, giggle);
            happyOrEye(c, px, x + r * 0.3f, y, er, giggle);
        }
        mouth(c, px, x, y + r * 0.45f, r * 0.35f, giggle);
    }

    private static void happyOrEye(Canvas c, Pix px, float x, float y, float r, boolean giggle) {
        if (giggle) happyEye(c, px, x, y, r);
        else eye(c, px, x, y, r, -1);
    }

    private static void mouth(Canvas c, Pix px, float x, float y, float w, boolean open) {
        if (open) {
            px.oval(c, x, y, w, w * 0.8f, Pix.OUTLINE);
            px.oval(c, x, y + w * 0.3f, w * 0.5f, w * 0.3f, 0xFFFF7A8A);
        } else {
            px.rect(c, x - w, y, w * 2, 1, Pix.OUTLINE);
            px.rect(c, x - w, y - 1, 1, 1, Pix.OUTLINE);
            px.rect(c, x + w - 1, y - 1, 1, 1, Pix.OUTLINE);
        }
    }

    /** A round puff of smoke that grows and fades into little dots. t is seconds since the POOF. */
    static void puff(Canvas c, Pix px, float x, float y, float t) {
        float k = Math.min(1f, t / 0.6f);
        float r = 4 + k * 9;
        int col = k < 0.6f ? 0xFFFFFFFF : 0xFFE6EEF6;
        if (k < 0.85f) {
            px.circle(c, x - r * 0.6f, y + 1, r * 0.7f, col);
            px.circle(c, x + r * 0.6f, y + 1, r * 0.7f, col);
            px.circle(c, x, y - r * 0.5f, r * 0.8f, col);
            px.circle(c, x, y + r * 0.3f, r * 0.8f, 0xFFF4F8FC);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.4;
            px.rect(c, x + (float) Math.cos(a) * (r + 3 + k * 6), y + (float) Math.sin(a) * (r + 3 + k * 6), 2, 2, 0xFFFFFFFF);
        }
    }

    /** The bubble travelling from the blaster to the tap. t 0..1. */
    static void shot(Canvas c, Pix px, MonsterStage.Shot s) {
        for (int i = 0; i < 4; i++) {
            float k = Math.max(0, s.t - i * 0.07f);
            float x = s.x0 + (s.x1 - s.x0) * k, y = s.y0 + (s.y1 - s.y0) * k;
            float r = 3.2f - i * 0.6f;
            px.circle(c, x, y, r + 1, 0xFF3C8CE8);
            px.circle(c, x, y, r, i == 0 ? 0xFFBFE6FF : 0xFF8CCBFF);
        }
        px.rect(c, s.x0 + (s.x1 - s.x0) * s.t - 1, s.y0 + (s.y1 - s.y0) * s.t - 2, 1, 1, 0xFFFFFFFF);
    }

    static void splash(Canvas c, Pix px, MonsterStage.Splash s) {
        float k = Math.min(1f, s.t / 0.45f);
        float r = s.r * (0.3f + 0.7f * k);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            float rr = r * (i % 2 == 0 ? 1f : 0.7f);
            px.circle(c, s.x + (float) Math.cos(a) * rr, s.y + (float) Math.sin(a) * rr, 2.2f - k, i % 2 == 0 ? 0xFFBFE6FF : 0xFF5AA8F0);
        }
        if (k < 0.5f) px.circle(c, s.x, s.y, r * 0.6f, 0x80BFE6FF);
    }

    /** The power star pickup and the sucking jar pickup. */
    static void pickup(Canvas c, Pix px, MonsterStage.Pickup p, float time) {
        float bob = (float) Math.sin(time * 4 + p.x) * 2;
        float blink = p.life - p.t < 2f && ((int) (time * 8)) % 2 == 0 ? 0 : 1;
        if (blink == 0) return;
        if (p.kind == 0) {
            px.circle(c, p.x, p.y + bob, 10, 0x60FFF1A0);
            px.sprite(c, px.star, p.x - px.star.getWidth(), p.y + bob - px.star.getHeight(), 2);
        } else {
            float x = p.x, y = p.y + bob;
            px.circle(c, x, y, 11, 0x609AD8F6);
            px.roundBox(c, x - 5, y - 6, 10, 13, 3, 0xFFBFE6FF);
            px.box(c, x - 4, y - 9, 8, 3, 0xFFB07A45);
            px.rect(c, x - 3, y, 6, 5, 0xFF9B55D8);
            px.rect(c, x - 3, y - 4, 2, 3, 0xFFFFFFFF);
        }
    }
}
