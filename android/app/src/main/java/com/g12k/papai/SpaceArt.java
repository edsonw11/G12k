package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;

/** Drawing helpers of the space trip: the rocket ship with the family in the glass dome, robots, meteors, planets, aliens. Pix shapes only. */
final class SpaceArt {
    static final int[] ROBOT = {0xFF7CC8F0, 0xFFFFA0C8, 0xFFA8E86A};
    private static final Rect SRC = new Rect(), DST = new Rect();

    private SpaceArt() {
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
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7FFFFFFF;
    }

    // ---------------------------------------------------------------- the ship

    /** Head and shoulders of a sprite (the top rows), centered at cx, with the cut at the bottom edge y. */
    static void bust(Canvas c, Pix px, Bitmap b, float cx, float bottom, int rows) {
        int h = Math.min(rows, b.getHeight());
        SRC.set(0, 0, b.getWidth(), h);
        DST.set(Math.round(cx - b.getWidth() / 2f), Math.round(bottom - h), Math.round(cx - b.getWidth() / 2f) + b.getWidth(), Math.round(bottom));
        c.drawBitmap(b, SRC, DST, px.bmp);
    }

    /**
     * The rocket ship centered at x,y, nose to the right at tilt 0. tilt is in degrees (positive is nose down),
     * flipX is 1 or -1 (or in between while it turns around). The family sits upright inside a round glass dome.
     * small draws the buddy ship (the dog inside).
     */
    static void ship(Canvas c, Pix px, Game g, float x, float y, float tilt, float flipX, float time, float flame, boolean small) {
        c.save();
        c.translate(x, y);
        if (small) c.scale(0.55f, 0.55f);
        c.rotate(tilt);
        float fx = flipX < 0 ? -1f : 1f;
        c.save();
        c.scale(flipX, 1f);
        float f = 3f + (float) Math.abs(Math.sin(time * 30)) * 4f * flame;
        if (flame > 0) { // flame behind the tail
            px.poly(c, 0xFFFF8A2A, -24, -4, -30 - f, 0, -24, 4);
            px.poly(c, 0xFFFFE14A, -24, -2.2f, -27 - f * 0.6f, 0, -24, 2.2f);
        }
        // tail fins
        px.poly(c, Pix.OUTLINE, -26, -14, -10, -7, -18, 0);
        px.poly(c, 0xFFE8483C, -25, -12.5f, -12, -6.5f, -18, -1);
        px.poly(c, Pix.OUTLINE, -26, 14, -10, 7, -18, 0);
        px.poly(c, 0xFFE8483C, -25, 12.5f, -12, 6.5f, -18, 1);
        // body and nose
        px.oval(c, -2, 0, 24, 10, Pix.OUTLINE);
        px.oval(c, -2, 0, 23, 9, 0xFFEAF0FA);
        px.poly(c, Pix.OUTLINE, 14, -8, 30, 0, 14, 8);
        px.poly(c, 0xFFE8483C, 14, -7, 28, 0, 14, 7);
        px.oval(c, -2, 4, 21, 3.5f, 0xFFB8C6E0);
        px.rect(c, -12, -1, 24, 2, 0xFF3C8CE8);
        for (int i = 0; i < 3; i++) px.circle(c, -14 + i * 5, 5, 1.2f, 0xFFFFD43C);
        c.restore();
        // the family: upright, whatever the tilt
        float dx = 4 * fx, dy = -7;
        c.save();
        c.translate(dx, dy);
        c.rotate(-tilt);
        px.circle(c, 0, 0, 13f, Pix.OUTLINE);
        px.circle(c, 0, 0, 12f, 0xFF86C8F0);
        if (small) {
            if (px.dog0 != null) bust(c, px, px.dog0, 0, 8, 14);
        } else {
            family(c, px, g);
        }
        // glass: the cut at the bottom is hidden by the hull rim
        px.circle(c, 0, 0, 12f, 0x2CCFF3FF);
        px.line(c, -8, -6, -4, -9.5f, 1.6f, 0xB0FFFFFF);
        px.circle(c, -9.5f, -3.5f, 1f, 0xB0FFFFFF);
        c.restore();
        c.restore();
    }

    private static void family(Canvas c, Pix px, Game g) {
        float bottom = 7f;
        if (g.companion == Game.C_TRIO) {
            bust(c, px, px.comp[Game.C_PEDRO][0], -7, bottom, 13);
            bust(c, px, px.comp[Game.C_BIA][0], 7, bottom, 13);
            bust(c, px, px.kid0, 0, bottom + 1, 13);
        } else {
            bust(c, px, px.comp[g.companion][0], -5, bottom, 13);
            bust(c, px, px.kid0, 5, bottom + 1, 13);
        }
    }

    static void shield(Canvas c, Pix px, float x, float y, float t, float left) {
        float r = 19 + (float) Math.sin(t * 8);
        int a = left < 2 && ((int) (t * 8)) % 2 == 0 ? 0x30 : 0x55;
        px.circle(c, x, y, r + 1, 0x70FFFFFF);
        px.circle(c, x, y, r, (a << 24) | 0x7FD8FF);
        px.line(c, x - r * 0.6f, y - r * 0.5f, x - r * 0.3f, y - r * 0.8f, 1.5f, 0xB0FFFFFF);
    }

    static void laser(Canvas c, Pix px, SpaceStage.Shot s, float facing) {
        px.line(c, s.x - facing * 9, s.y - s.vy * 0.05f, s.x, s.y, 2f, 0xFF8AE8FF);
        px.line(c, s.x - facing * 6, s.y - s.vy * 0.03f, s.x, s.y, 1f, 0xFFFFFFFF);
        px.sprite(c, px.star, s.x - 3, s.y - 3, 1);
    }

    // ---------------------------------------------------------------- creatures and rocks

    static void robot(Canvas c, Pix px, SpaceStage.Robot r) {
        int main = ROBOT[r.color];
        if (r.hitT > 0 && ((int) (r.hitT * 20)) % 2 == 0) main = 0xFFFFFFFF;
        int dark = mix(main, 0xFF000000, 0.3f);
        float sw = (float) Math.sin(r.t * 4.4f) * 2f;
        float x = r.x, y = r.y;
        // antennas with balls
        px.line(c, x - 3, y - 6, x - 5 + sw, y - 13, 1.2f, Pix.OUTLINE);
        px.line(c, x + 3, y - 6, x + 5 + sw, y - 13, 1.2f, Pix.OUTLINE);
        px.ball(c, x - 5 + sw, y - 14, 1.8f, 0xFFFFD43C);
        px.ball(c, x + 5 + sw, y - 14, 1.8f, 0xFFFF6A8A);
        // little arms and a propeller foot
        px.line(c, x - 8, y + 1, x - 12, y + 4 + sw, 2f, dark);
        px.line(c, x + 8, y + 1, x + 12, y + 4 - sw, 2f, dark);
        px.rect(c, x - 3, y + 7, 6, 3, Pix.OUTLINE);
        px.rect(c, x - 6 + (float) Math.sin(r.t * 30) * 2f, y + 10, 12, 1, 0xFFB8C0CC);
        // round body, a round window and a silly face
        px.ball(c, x, y, 8, main);
        px.oval(c, x - 3, y - 4, 3, 1.6f, mix(main, 0xFFFFFFFF, 0.5f));
        px.ball(c, x, y - 0.5f, 4.6f, 0xFF1D2B44);
        px.circle(c, x - 1.6f, y - 1.5f, 1.4f, 0xFFFFFFFF);
        px.circle(c, x + 1.8f, y - 1.5f, 1.4f, 0xFFFFFFFF);
        px.circle(c, x - 1.4f, y - 1.3f, 0.6f, Pix.OUTLINE);
        px.circle(c, x + 2f, y - 1.3f, 0.6f, Pix.OUTLINE);
        px.rect(c, x - 1.5f, y + 1.5f, 3, 1, 0xFFFF8AA0);
        px.rect(c, x - 6, y + 4, 12, 1, dark);
    }

    static void bubble(Canvas c, Pix px, SpaceStage.Bubble b) {
        float wob = 1f + 0.12f * (float) Math.sin(b.t * 9);
        px.circle(c, b.x, b.y, 4.6f * wob, 0xFF4A8AC8);
        px.circle(c, b.x, b.y, 3.8f * wob, 0x90D8F4FF);
        px.circle(c, b.x - 1.2f, b.y - 1.2f, 1f, 0xFFFFFFFF);
    }

    static void meteor(Canvas c, Pix px, SpaceStage.Meteor m, int seed) {
        float r = m.r;
        boolean flash = m.hitT > 0;
        int base = flash ? 0xFFFFFFFF : 0xFF9A7C66, dark = 0xFF6E5646, light = 0xFFC2A48A;
        int n = 9;
        float[] pts = new float[n * 2];
        float[] inner = new float[n * 2];
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + m.rot;
            float rr = r * (0.82f + (hash(seed * 31 + i) % 30) / 100f);
            pts[i * 2] = m.x + (float) Math.cos(a) * (rr + 1);
            pts[i * 2 + 1] = m.y + (float) Math.sin(a) * (rr + 1);
            inner[i * 2] = m.x + (float) Math.cos(a) * rr;
            inner[i * 2 + 1] = m.y + (float) Math.sin(a) * rr;
        }
        px.poly(c, Pix.OUTLINE, pts);
        px.poly(c, base, inner);
        px.circle(c, m.x - r * 0.3f, m.y - r * 0.3f, r * 0.35f, light);
        px.circle(c, m.x + r * 0.35f, m.y + r * 0.2f, r * 0.28f, dark);
        if (m.big) px.circle(c, m.x - r * 0.1f, m.y + r * 0.5f, r * 0.2f, dark);
    }

    static void comet(Canvas c, Pix px, SpaceStage.Comet k, float time, float facing) {
        float w = facing * 1f;
        for (int i = 0; i < 8; i++) {
            float len = i * 8f;
            float a = 1f - i / 8f;
            int col = ((int) (a * 0xA0) << 24) | (i < 3 ? 0xCFF4FF : 0x7FC0FF);
            px.circle(c, k.x + w * len, k.y + k.vy / Math.max(1f, k.vx) * len * 0.2f * w, 4.5f - i * 0.45f, col);
        }
        px.ball(c, k.x, k.y, 5, 0xFFEFFFFF);
        px.circle(c, k.x - 1.5f, k.y - 1.5f, 1.8f, 0xFFFFFFFF);
        if (((int) (time * 10)) % 2 == 0) px.sprite(c, px.star, k.x - 3, k.y - 11, 1);
    }

    static void warn(Canvas c, Pix px, float x, float y, float time) {
        if (((int) (time * 6)) % 2 == 0) return;
        px.box(c, x - 6, y - 8, 12, 14, 0xFFFFD43C);
        px.text(c, "!", x, y - 5, 1, 0xFFE8483C);
    }

    static void star(Canvas c, Pix px, SpaceStage.Star s) {
        float bob = (float) Math.sin(s.t * 6) * 1.2f;
        px.circle(c, s.x, s.y + bob, 6.5f, 0x30FFE27A);
        px.sprite(c, px.star, s.x - 3, s.y - 3 + bob, 1);
    }

    static void power(Canvas c, Pix px, SpaceStage.Power p, Game g) {
        float bob = (float) Math.sin(p.t * 5) * 1.5f;
        px.circle(c, p.x, p.y + bob, 12f, 0x30FFFFFF);
        if (p.kind == 0) {
            px.ball(c, p.x, p.y + bob, 8f, 0xFF5AC8FF);
            px.circle(c, p.x - 2.5f, p.y - 2.5f + bob, 2.4f, 0xFFFFFFFF);
            px.text(c, "+", p.x, p.y - 3 + bob, 1, 0xFFFFFFFF);
        } else {
            px.ball(c, p.x, p.y + bob, 8f, 0xFFD070E8);
            px.text(c, "2", p.x, p.y - 3 + bob, 1, 0xFFFFFFFF);
        }
    }

    static void puff(Canvas c, Pix px, SpaceStage.Puff p) {
        float k = Math.min(1f, p.t / 0.8f);
        if (p.kind == 0) {
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7 + 0.4;
                float r = 3 + k * 16;
                px.sprite(c, px.star, p.x + (float) Math.cos(a) * r - 3, p.y + (float) Math.sin(a) * r - 3, 1);
            }
            px.circle(c, p.x, p.y, 8 * (1 - k), 0xCCFFFFFF);
        } else if (p.kind == 1) {
            px.sparkle(c, p.x, p.y, k);
        } else {
            px.circle(c, p.x, p.y - k * 8, 3 + k * 5, ((int) ((1 - k) * 0xB0) << 24) | 0xE8E8E8);
        }
    }

    // ---------------------------------------------------------------- planets and big things

    static void planet(Canvas c, Pix px, int kind, float x, float y, float r, float time) {
        switch (kind) {
            case SpaceStage.SATURN: {
                px.circle(c, x, y, r + 1, Pix.OUTLINE);
                px.circle(c, x, y, r, 0xFFF0C878);
                px.rect(c, x - r * 0.9f, y - r * 0.3f, r * 1.8f, r * 0.18f, 0xFFD8A458);
                px.rect(c, x - r * 0.8f, y + r * 0.3f, r * 1.6f, r * 0.14f, 0xFFD8A458);
                px.oval(c, x - r * 0.3f, y - r * 0.5f, r * 0.3f, r * 0.15f, 0xFFFFE8B0);
                px.oval(c, x, y, r * 1.75f + 1, r * 0.4f + 1, Pix.OUTLINE);
                px.oval(c, x, y, r * 1.75f, r * 0.4f, 0xFFB8E0F0);
                px.oval(c, x, y, r * 1.3f, r * 0.28f, 0xFF6E5A8A);
                // the front of the ring over the planet
                px.rect(c, x - r * 1.5f, y + 1, r * 3f, 2, 0x00000000);
                break;
            }
            case SpaceStage.MARS: {
                px.circle(c, x, y, r + 1, Pix.OUTLINE);
                px.circle(c, x, y, r, 0xFFE8603C);
                px.circle(c, x - r * 0.3f, y - r * 0.3f, r * 0.3f, 0xFFC84828);
                px.circle(c, x + r * 0.4f, y + r * 0.25f, r * 0.22f, 0xFFC84828);
                px.circle(c, x - r * 0.1f, y + r * 0.5f, r * 0.14f, 0xFFB03C20);
                px.oval(c, x - r * 0.4f, y - r * 0.55f, r * 0.28f, r * 0.14f, 0xFFFFA080);
                px.rect(c, x - r * 0.25f, y - r + 1, r * 0.5f, 2, 0xFFFFFFFF);
                break;
            }
            case SpaceStage.JUPITER: {
                px.circle(c, x, y, r + 1, Pix.OUTLINE);
                px.circle(c, x, y, r, 0xFFF0D0A0);
                for (int i = 0; i < 5; i++) {
                    float by = y - r * 0.7f + i * r * 0.35f;
                    float hw = (float) Math.sqrt(Math.max(0, r * r - (by - y) * (by - y)));
                    px.rect(c, x - hw + 1, by, hw * 2 - 2, r * 0.16f, i % 2 == 0 ? 0xFFC8804A : 0xFFE8A868);
                }
                px.oval(c, x + r * 0.3f, y + r * 0.2f, r * 0.26f, r * 0.15f, 0xFFD8483C);
                px.oval(c, x - r * 0.4f, y - r * 0.55f, r * 0.25f, r * 0.12f, 0xFFFFF0D8);
                break;
            }
            default: {
                px.circle(c, x, y, r + 1, Pix.OUTLINE);
                px.circle(c, x, y, r, 0xFFA8E4F8);
                px.circle(c, x - r * 0.3f, y - r * 0.2f, r * 0.5f, 0xFFC8F2FF);
                px.poly(c, 0xFFFFFFFF, x - r * 0.4f, y + r * 0.1f, x - r * 0.2f, y - r * 0.3f, x, y + r * 0.1f);
                px.poly(c, 0xFFFFFFFF, x + r * 0.1f, y + r * 0.4f, x + r * 0.3f, y, x + r * 0.5f, y + r * 0.4f);
                px.oval(c, x - r * 0.4f, y - r * 0.55f, r * 0.25f, r * 0.12f, 0xFFFFFFFF);
                break;
            }
        }
    }

    static void moon(Canvas c, Pix px, float x, float y, float r) {
        px.circle(c, x, y, r + 1, Pix.OUTLINE);
        px.circle(c, x, y, r, 0xFFC8C8D0);
        px.circle(c, x - r * 0.35f, y - r * 0.25f, r * 0.24f, 0xFF9C9CAA);
        px.circle(c, x + r * 0.3f, y + r * 0.3f, r * 0.3f, 0xFF9C9CAA);
        px.circle(c, x + r * 0.35f, y - r * 0.4f, r * 0.14f, 0xFF9C9CAA);
        px.circle(c, x - r * 0.2f, y + r * 0.5f, r * 0.12f, 0xFFAEAEBC);
        px.circle(c, x - r * 0.3f, y - r * 0.2f, r * 0.1f, 0xFFB8B8C4);
        px.oval(c, x - r * 0.45f, y - r * 0.6f, r * 0.2f, r * 0.1f, 0xFFF0F0F8);
    }

    static void sun(Canvas c, Pix px, float x, float y, float r, float time) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + time * 0.3;
            px.line(c, x + (float) Math.cos(a) * (r + 2), y + (float) Math.sin(a) * (r + 2), x + (float) Math.cos(a) * (r + 7 + (i % 2) * 3), y + (float) Math.sin(a) * (r + 7 + (i % 2) * 3), 2f, 0xFFFFC83C);
        }
        px.circle(c, x, y, r + 1, Pix.OUTLINE);
        px.circle(c, x, y, r, 0xFFFFD43C);
        px.circle(c, x - r * 0.25f, y - r * 0.25f, r * 0.55f, 0xFFFFE87A);
        px.circle(c, x - r * 0.3f, y - 1, 1.5f, Pix.OUTLINE);
        px.circle(c, x + r * 0.3f, y - 1, 1.5f, Pix.OUTLINE);
        px.line(c, x - r * 0.3f, y + r * 0.3f, x, y + r * 0.45f, 1.2f, Pix.OUTLINE);
        px.line(c, x, y + r * 0.45f, x + r * 0.3f, y + r * 0.3f, 1.2f, Pix.OUTLINE);
    }

    /** The Earth from space: blue ball, green lands, white clouds. */
    static void earth(Canvas c, Pix px, float x, float y, float r) {
        if (r < 2) return;
        px.circle(c, x, y, r + 1, Pix.OUTLINE);
        px.circle(c, x, y, r, 0xFF3C7CE0);
        px.circle(c, x - r * 0.3f, y - r * 0.2f, r * 0.34f, 0xFF4CB04A);
        px.circle(c, x - r * 0.05f, y - r * 0.38f, r * 0.2f, 0xFF4CB04A);
        px.circle(c, x + r * 0.4f, y + r * 0.25f, r * 0.28f, 0xFF4CB04A);
        px.circle(c, x - r * 0.35f, y + r * 0.5f, r * 0.16f, 0xFF4CB04A);
        px.oval(c, x + r * 0.2f, y - r * 0.4f, r * 0.3f, r * 0.08f, 0xFFFFFFFF);
        px.oval(c, x - r * 0.4f, y + r * 0.1f, r * 0.26f, r * 0.07f, 0xFFFFFFFF);
        px.oval(c, x + r * 0.1f, y + r * 0.62f, r * 0.3f, r * 0.07f, 0xFFFFFFFF);
        px.circle(c, x - r * 0.55f, y - r * 0.5f, r * 0.12f, 0x80FFFFFF);
    }

    static void station(Canvas c, Pix px, float x, float y, float time) {
        px.box(c, x - 26, y - 3, 14, 6, 0xFF3C6CC8);
        px.box(c, x + 12, y - 3, 14, 6, 0xFF3C6CC8);
        px.rect(c, x - 22, y - 3, 1, 6, 0xFF8AB4F0);
        px.rect(c, x + 16, y - 3, 1, 6, 0xFF8AB4F0);
        px.box(c, x - 12, y - 1.5f, 24, 3, 0xFFB8C0CC);
        px.ball(c, x, y, 8, 0xFFE8EEF8);
        px.rect(c, x - 8, y - 1, 16, 2, 0xFF8A94A8);
        px.circle(c, x, y, 3.5f, 0xFF86C8F0);
        px.line(c, x, y - 8, x, y - 15, 1f, Pix.OUTLINE);
        px.circle(c, x, y - 16, 1.5f, ((int) (time * 3)) % 2 == 0 ? 0xFFFF4040 : 0xFF7A2020);
        px.circle(c, x - 5, y + 5, 1f, ((int) (time * 4)) % 2 == 0 ? 0xFF7CF0A0 : 0xFF2A5A3A);
    }

    // ---------------------------------------------------------------- the galaxy

    static void alien(Canvas c, Pix px, float x, float feet, int variant, float time) {
        int[] col = {0xFF7CE06A, 0xFFFF9AC8, 0xFFFFD04A};
        int main = col[variant % 3];
        int dark = mix(main, 0xFF000000, 0.3f);
        float bob = (float) Math.abs(Math.sin(time * 4 + variant)) * 2f;
        float y = feet - 9 - bob;
        px.line(c, x - 2, y - 7, x - 4, y - 13, 1.2f, Pix.OUTLINE);
        px.ball(c, x - 4, y - 14, 1.6f, 0xFFFFFFFF);
        px.line(c, x + 2, y - 7, x + 4, y - 13, 1.2f, Pix.OUTLINE);
        px.ball(c, x + 4, y - 14, 1.6f, 0xFFFFFFFF);
        px.rect(c, x - 3, y + 6, 2, 3, dark);
        px.rect(c, x + 1, y + 6, 2, 3, dark);
        px.ball(c, x, y, 7, main);
        // a waving arm, the other arm down
        float wave = (float) Math.sin(time * 9 + variant * 1.7f) * 3f;
        px.line(c, x + 6, y, x + 10 + wave, y - 8, 2f, dark);
        px.line(c, x - 6, y + 1, x - 10, y + 4, 2f, dark);
        px.circle(c, x - 2.5f, y - 1, 2.4f, 0xFFFFFFFF);
        px.circle(c, x + 2.5f, y - 1, 2.4f, 0xFFFFFFFF);
        px.circle(c, x - 2.2f, y - 0.8f, 1.1f, Pix.OUTLINE);
        px.circle(c, x + 2.8f, y - 0.8f, 1.1f, Pix.OUTLINE);
        px.line(c, x - 2.5f, y + 3, x, y + 4.2f, 1f, Pix.OUTLINE);
        px.line(c, x, y + 4.2f, x + 2.5f, y + 3, 1f, Pix.OUTLINE);
    }

    /** A colorful spiral galaxy with the alien planet, aliens and the space gate. k is the fade-in 0..1. */
    static void galaxy(Canvas c, Pix px, int w, float k, float time) {
        int[] cols = {0x40FF5AC8, 0x409B55F8, 0x4050C8FF, 0x40FFB84A};
        float cx = w * 0.62f, cy = 86;
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 9; j++) {
                double a = j * 0.55 + i * Math.PI / 2 + time * 0.12;
                float r = 8 + j * 9;
                int col = (((int) (((cols[i] >>> 24) & 255) * k)) << 24) | (cols[i] & 0xFFFFFF);
                px.circle(c, cx + (float) Math.cos(a) * r * 1.5f, cy + (float) Math.sin(a) * r * 0.8f, 6 + j * 0.6f, col);
            }
        }
        px.circle(c, cx, cy, 14, (((int) (0x90 * k)) << 24) | 0xFFF2B0);
        px.circle(c, cx, cy, 7, (((int) (0xC0 * k)) << 24) | 0xFFFFFF);
    }

    static void alienPlanet(Canvas c, Pix px, float x, float y, float r) {
        px.circle(c, x, y, r + 1, Pix.OUTLINE);
        px.circle(c, x, y, r, 0xFF9B55D8);
        px.circle(c, x - r * 0.3f, y - r * 0.4f, r * 0.22f, 0xFF7CE06A);
        px.circle(c, x + r * 0.35f, y - r * 0.2f, r * 0.16f, 0xFFFF9AC8);
        px.circle(c, x - r * 0.1f, y + r * 0.4f, r * 0.24f, 0xFF7CE06A);
        px.oval(c, x - r * 0.4f, y - r * 0.8f, r * 0.3f, r * 0.12f, 0xFFD8B0FF);
    }

    /** The space gate: a big ring of lights. */
    static void gate(Canvas c, Pix px, float x, float y, float time) {
        px.oval(c, x, y, 16, 44, Pix.OUTLINE);
        px.oval(c, x, y, 15, 43, 0xFF7C8CC8);
        px.oval(c, x, y, 9, 36, 0xFF1A1440);
        px.oval(c, x, y, 6, 30, 0xFF4A3A9A);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            boolean on = ((int) (time * 5) + i) % 2 == 0;
            px.circle(c, x + (float) Math.cos(a) * 12.5f, y + (float) Math.sin(a) * 40f, 1.8f, on ? 0xFFFFE14A : 0xFFFF6A8A);
        }
    }

    static void saucer(Canvas c, Pix px, float x, float y, float time) {
        px.oval(c, x, y, 22, 6, Pix.OUTLINE);
        px.oval(c, x, y, 21, 5, 0xFFB8C0CC);
        px.circle(c, x, y - 4, 8, Pix.OUTLINE);
        px.circle(c, x, y - 4, 7, 0xFF9AE8FF);
        px.oval(c, x, y + 2, 14, 3, 0xFF8A94A8);
        for (int i = 0; i < 5; i++) px.circle(c, x - 16 + i * 8, y + 1, 1.3f, ((int) (time * 6) + i) % 2 == 0 ? 0xFFFFE14A : 0xFFFF6A8A);
    }

    // ---------------------------------------------------------------- back on Earth

    static void cloud(Canvas c, Pix px, float x, float y, float s) {
        px.oval(c, x, y, 16 * s, 5 * s, 0xFFFFFFFF);
        px.oval(c, x - 8 * s, y - 3 * s, 8 * s, 5 * s, 0xFFFFFFFF);
        px.oval(c, x + 6 * s, y - 4 * s, 9 * s, 6 * s, 0xFFFFFFFF);
    }

    static void city(Canvas c, Pix px, int w, float top, int variant) {
        int[] wall = {0xFFE4806A, 0xFF7FA6D8, 0xFFE9C46A, 0xFF9BC4A0, 0xFFB69BD3, 0xFFD9D9E0};
        for (int i = 0; i * 22 < w + 22; i++) {
            int h = 22 + hash(i * 7 + variant) % 34;
            float x = i * 22 - 4;
            float bt = top + 4 - h;
            px.box(c, x, bt, 18, h, wall[hash(i + variant) % wall.length]);
            for (float wy = bt + 4; wy < top - 2; wy += 7) {
                for (float wx = x + 3; wx < x + 15; wx += 6) px.rect(c, wx, wy, 3, 4, hash((int) (wx * 3 + wy * 11)) % 3 != 0 ? 0xFFFFF2A0 : 0xFF3C4A63);
            }
        }
        px.rect(c, 0, top, w, 40, 0xFF6CCB5A);
        px.rect(c, 0, top - 1, w, 1, Pix.OUTLINE);
        px.rect(c, 0, top + 14, w, 30, 0xFF58B648);
    }

    static void parachute(Canvas c, Pix px, float x, float y) {
        px.line(c, x - 18, y, x - 3, y + 26, 1f, Pix.OUTLINE);
        px.line(c, x + 18, y, x + 3, y + 26, 1f, Pix.OUTLINE);
        px.poly(c, Pix.OUTLINE, x - 20, y + 1, x - 14, y - 12, x - 4, y - 17, x + 4, y - 17, x + 14, y - 12, x + 20, y + 1);
        px.poly(c, 0xFFE8483C, x - 19, y, x - 13, y - 11, x - 4, y - 16, x + 4, y - 16, x + 13, y - 11, x + 19, y);
        px.poly(c, 0xFFFFFFFF, x - 6, y, x - 4, y - 16, x + 4, y - 16, x + 6, y);
        px.oval(c, x - 10, y, 5, 2, 0xFFFFD43C);
        px.oval(c, x + 10, y, 5, 2, 0xFFFFD43C);
    }
}
