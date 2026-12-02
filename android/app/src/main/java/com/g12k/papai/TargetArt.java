package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Drawing helpers of the "pop it" screens: floating targets (balloon, cartoon cloud monster, robot drone, enemy drone),
 * the cannon shots, confetti, hearts and the FIRE button. Pix shapes only (the 32 bit canvas upgrades them by itself).
 * Everything is cartoon: nothing bleeds, nothing is hurt, targets burst into confetti and stars.
 */
final class TargetArt {
    static final int[] CONFETTI = {0xFFE8503A, 0xFF3DA9F5, 0xFFF5B342, 0xFF59C36A, 0xFFB55FE0};
    private static final int WHITE = 0xFFFFFFFF, INK = 0xFF1C3A8A, NAVY = 0xFF2B3A67;
    private static final int[] BODY = {0xFFE8503A, 0xFF3DA9F5, 0xFFF5B342, 0xFF59C36A, 0xFFB55FE0, 0xFFF06FA8};

    private TargetArt() {
    }

    /** A target at screen x, y: its body, then its label (a letter on the body, or a word tag under it). */
    static void target(Canvas c, Pix px, PopTarget t, float sx, float time) {
        if (t.popped) return;
        float wob = t.wobble > 0f ? (float) Math.sin(time * 45f) * 2.5f * t.wobble / PopTarget.WOBBLE_T : 0f;
        float x = sx + wob, y = t.y;
        int color = t.item == null ? 0xFFD9453A : BODY[Math.abs(t.item.id.hashCode()) % BODY.length];
        switch (t.kind) {
            case PopTarget.BALLOON:
                balloon(c, px, x, y, color);
                break;
            case PopTarget.CLOUD:
                cloud(c, px, x, y, time);
                break;
            case PopTarget.DRONE:
                drone(c, px, x, y, color, time, false);
                break;
            default:
                drone(c, px, x, y, 0xFFD9453A, time, true);
        }
        if (t.item != null) label(c, px, t, x, y);
    }

    private static void label(Canvas c, Pix px, PopTarget t, float x, float y) {
        PopTargetRules.Item it = t.item;
        if (it.sub.isEmpty()) {
            if (t.kind == PopTarget.BALLOON) {
                px.text(c, it.label, x, y - 8f, 2, WHITE);
            } else {
                float ty = y + t.hh + 1f;
                px.roundBox(c, x - 9, ty, 18, 18, 4, 0xFFFDF3D8);
                px.text(c, it.label, x, ty + 2, 2, NAVY);
            }
            return;
        }
        int w = Math.max(Pix.textWidth(it.label, 1), Pix.textWidth(it.sub, 1)) + 5;
        float ty = y + t.hh + 1f;
        px.roundBox(c, x - w / 2f, ty, w, 17, 3, 0xFFFDF3D8);
        px.text(c, it.label, x, ty + 2, 1, NAVY);
        px.text(c, it.sub, x, ty + 9.5f, 1, 0xFFD9453A);
    }

    static void balloon(Canvas c, Pix px, float x, float y, int color) {
        px.line(c, x, y + 12, x - 2, y + 18, 1, Pix.OUTLINE);
        px.poly(c, Pix.OUTLINE, x - 3, y + 13, x + 3, y + 13, x, y + 10);
        px.poly(c, color, x - 2, y + 12, x + 2, y + 12, x, y + 10);
        px.oval(c, x, y - 1, 12.5f, 14.5f, Pix.OUTLINE);
        px.oval(c, x, y - 1, 11.5f, 13.5f, color);
        px.oval(c, x - 4, y - 7, 3f, 4.5f, 0x88FFFFFF);
    }

    static void cloud(Canvas c, Pix px, float x, float y, float t) {
        int body = 0xFF8EA2D6, light = 0xFFB9C8EC;
        px.ball(c, x - 9, y + 2, 8, body);
        px.ball(c, x + 9, y + 2, 8, body);
        px.ball(c, x, y - 3, 10, body);
        px.ball(c, x - 4, y - 5, 4, light);
        float blink = (t * 1.3f) % 3f < 0.12f ? 0.4f : 1.6f;
        px.oval(c, x - 5, y - 2, 2f, blink, WHITE);
        px.oval(c, x + 5, y - 2, 2f, blink, WHITE);
        px.rect(c, x - 5, y - 1, 1, 1, Pix.OUTLINE);
        px.rect(c, x + 5, y - 1, 1, 1, Pix.OUTLINE);
        px.rect(c, x - 3, y + 4, 6, 2, Pix.OUTLINE);
        px.rect(c, x - 2, y + 4, 2, 2, WHITE);
        px.rect(c, x + 1, y + 4, 2, 2, WHITE);
        px.line(c, x - 8, y - 9, x - 5, y - 6, 2, Pix.OUTLINE);
        px.line(c, x + 8, y - 9, x + 5, y - 6, 2, Pix.OUTLINE);
    }

    static void drone(Canvas c, Pix px, float x, float y, int color, float t, boolean enemy) {
        float len = 12f * Math.abs((float) Math.cos(t * 30f));
        px.rect(c, x - 1, y - 11, 2, 4, Pix.OUTLINE);
        px.line(c, x - len, y - 12, x + len, y - 12, 3, Pix.OUTLINE);
        px.line(c, x - len, y - 12, x + len, y - 12, 1.5f, 0xFFDDE3EC);
        px.box(c, x - 14, y - 8, 28, 17, color);
        px.rect(c, x - 14, y + 5, 28, 2, 0x33000000);
        px.rect(c, x - 11, y - 5, 22, 9, 0xFF22304D);
        float look = (float) Math.sin(t * 2f) * 1.5f;
        px.ball(c, x - 5 + look, y - 1, 2.5f, enemy ? 0xFFFFE04A : 0xFF7FE3FF);
        px.ball(c, x + 5 + look, y - 1, 2.5f, enemy ? 0xFFFFE04A : 0xFF7FE3FF);
        if (enemy) {
            px.line(c, x - 9, y - 6, x - 2, y - 3, 1.5f, Pix.OUTLINE);
            px.line(c, x + 9, y - 6, x + 2, y - 3, 1.5f, Pix.OUTLINE);
        }
        px.line(c, x - 14, y - 8, x - 17, y - 14, 1, Pix.OUTLINE);
        px.ball(c, x - 17, y - 15, 1.5f, enemy ? 0xFFFFE04A : 0xFF59C36A);
    }

    /** A cannon shot at screen x, y: confetti ball, water balloon or star missile. */
    static void shot(Canvas c, Pix px, PopShooter.Shot s, float sx, float time) {
        float x = sx, y = s.y;
        switch (s.kind) {
            case PopShooter.CONFETTI:
                px.ball(c, x, y, 3.5f, 0xFFFFFFFF);
                for (int i = 0; i < 4; i++) {
                    float a = time * 14f + i * 1.6f;
                    px.rect(c, x + (float) Math.cos(a) * 3.5f - 1, y + (float) Math.sin(a) * 3.5f - 1, 2, 2, CONFETTI[(i + (int) (time * 10)) % 5]);
                }
                break;
            case PopShooter.WATER:
                px.oval(c, x, y, 4.5f, 5.5f, Pix.OUTLINE);
                px.oval(c, x, y, 3.5f, 4.5f, 0xFF4FB8F5);
                px.oval(c, x - 1.2f, y - 1.6f, 1.2f, 1.6f, 0xCCFFFFFF);
                break;
            default:
                px.line(c, x - 12, y, x - 3, y, 3, 0x66FFE04A);
                star(c, px, x, y, 5f, 0xFFFFE04A, time * 6f);
        }
    }

    static void star(Canvas c, Pix px, float x, float y, float r, int color, float rot) {
        float[] big = new float[20];
        for (int i = 0; i < 10; i++) {
            float rr = i % 2 == 0 ? r : r * 0.45f;
            double a = rot + i * Math.PI / 5 - Math.PI / 2;
            big[i * 2] = x + (float) Math.cos(a) * rr;
            big[i * 2 + 1] = y + (float) Math.sin(a) * rr;
        }
        float[] out = new float[20];
        for (int i = 0; i < 20; i += 2) {
            out[i] = x + (big[i] - x) * 1.25f;
            out[i + 1] = y + (big[i + 1] - y) * 1.25f;
        }
        px.poly(c, Pix.OUTLINE, out);
        px.poly(c, color, big);
    }

    /** An enemy foam ball: a soft puffy bubble (cartoon, it only costs a heart). */
    static void foam(Canvas c, Pix px, PopShooter.Foam f) {
        px.ball(c, f.x, f.y, 3.5f, 0xFFFF8A5C);
        px.ball(c, f.x - 1, f.y - 1, 1.3f, 0xFFFFD2B8);
    }

    static void bit(Canvas c, Pix px, PopShooter.Bit b, float sx) {
        float u = 1f - b.age / 0.9f;
        if (b.star) star(c, px, sx, b.y, 2.5f + 2f * u, 0xFFFFE04A, b.age * 8f);
        else px.rect(c, sx - 1, b.y - 1, 2.5f, 2.5f * (0.5f + u), CONFETTI[b.color % 5]);
    }

    /** A heart with its center at x, y. full false draws an empty outline (a lost heart). */
    static void heart(Canvas c, Pix px, float x, float y, float r, boolean full) {
        int col = full ? 0xFFE8344A : 0xFF5A4A57;
        px.ball(c, x - r * 0.5f, y - r * 0.3f, r * 0.6f, col);
        px.ball(c, x + r * 0.5f, y - r * 0.3f, r * 0.6f, col);
        px.poly(c, Pix.OUTLINE, x - r * 1.15f, y - r * 0.05f, x + r * 1.15f, y - r * 0.05f, x, y + r * 1.25f);
        px.poly(c, col, x - r * 1.0f, y - r * 0.1f, x + r * 1.0f, y - r * 0.1f, x, y + r * 1.05f);
        px.ball(c, x - r * 0.5f, y - r * 0.3f, r * 0.6f, col);
        px.ball(c, x + r * 0.5f, y - r * 0.3f, r * 0.6f, col);
        if (full) px.rect(c, x - r * 0.85f, y - r * 0.75f, r * 0.4f, r * 0.3f, 0xAAFFFFFF);
    }

    /** The row of hearts: lit ones, then empty ones. A just lost heart shakes while flash > 0. */
    static void hearts(Canvas c, Pix px, float x, float y, int shown, int max, float flash, float time) {
        for (int i = 0; i < max; i++) {
            float dx = flash > 0f && i == shown ? (float) Math.sin(time * 50f) * 1.5f : 0f;
            heart(c, px, x + i * 11f + dx, y, 3.6f, i < shown);
        }
    }

    /** The goal counter: a small target icon (rings) and the number of targets still to hit, digits only. */
    static void goalCounter(Canvas c, Pix px, float x, float y, int remaining) {
        px.ball(c, x, y, 5f, Pix.OUTLINE);
        px.ball(c, x, y, 4f, 0xFFD9453A);
        px.ball(c, x, y, 2.6f, WHITE);
        px.ball(c, x, y, 1.3f, 0xFFD9453A);
        px.text(c, "" + remaining, x + 13f, y - 3.5f, 1, WHITE);
    }

    /** The big FIRE button for the right thumb: a round orange button with a star. */
    static void fireButton(Canvas c, Pix px, float x, float y, float w, float h, boolean pressed, boolean ready, float time) {
        float cx = x + w / 2f, cy = y + h / 2f, r = Math.min(w, h) / 2f + 1f;
        px.ball(c, cx, cy + 2, r, 0xFF9A3B12);
        px.ball(c, cx, cy + (pressed ? 2 : 0), r, ready ? 0xFFFF8A2B : 0xFFC9803F);
        px.oval(c, cx - 5, cy - 8 + (pressed ? 2 : 0), 6f, 3f, 0x55FFFFFF);
        float pulse = ready ? 1f + 0.08f * (float) Math.sin(time * 6f) : 0.85f;
        star(c, px, cx, cy - 3 + (pressed ? 2 : 0), 7f * pulse, 0xFFFFE04A, 0f);
        px.text(c, "TIRO", cx, cy + 7 + (pressed ? 2 : 0), 1, WHITE);
    }

    /** The prompt banner at the top: what to pop. pips 0..3 are the hits of this round. */
    static void banner(Canvas c, Pix px, String text, float x, float y, int hits, int total) {
        int w = Pix.textWidth(text, 1) + 10;
        px.roundBox(c, x, y, w, 12, 3, 0xDD2F3E6B);
        px.text(c, text, x + w / 2f, y + 2.5f, 1, WHITE);
        for (int i = 0; i < total; i++) star(c, px, x + 5 + i * 9, y + 17, 3.2f, i < hits ? 0xFFFFE04A : 0xFF6A7494, 0f);
    }

    static float bannerWidth(String text) {
        return Pix.textWidth(text, 1) + 10;
    }
}
