package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Drawing helpers for the police car stage: the things on the road, the dashboard and its buttons. Only Pix. */
final class PoliceCarArt {
    static final int[] CAR_BODY = {0xFFE5533D, 0xFFF2C230, 0xFF4FB26B, 0xFFF08A2E, 0xFF9B6BD6};
    static final int PANEL = 0xFF3C4250, PANEL_LIGHT = 0xFF59627A, DARK = 0xFF23262E;
    static final int[] BTN_COLOR = {0xFF2D6BE0, 0xFFE03A3A, 0xFF2FB6A8, 0xFFF2C230, 0xFFE8742B};

    private PoliceCarArt() {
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

    static void car(Canvas c, Pix px, float x, float y, float k, int color, float tail) {
        float w = Math.max(3f, 34f * k);
        px.box(c, x - w / 2, y - 13 * k, w, 10 * k, color);
        px.box(c, x - 12 * k, y - 22 * k, 24 * k, 10 * k, PoliceCarArt.mix(color, 0xFFFFFFFF, 0.25f));
        px.rect(c, x - 9 * k, y - 20 * k, 18 * k, 5 * k, 0xFF9FD3F0);
        px.rect(c, x - w / 2, y - 4 * k, 7 * k, 4 * k, DARK);
        px.rect(c, x + w / 2 - 7 * k, y - 4 * k, 7 * k, 4 * k, DARK);
        px.rect(c, x - w / 2 + k, y - 11 * k, 4 * k, 3 * k, 0xFFFF3B30);
        px.rect(c, x + w / 2 - 5 * k, y - 11 * k, 4 * k, 3 * k, 0xFFFF3B30);
    }

    static void tree(Canvas c, Pix px, float x, float y, float k) {
        px.box(c, x - 1.5f * k, y - 12 * k, 3 * k, 12 * k, 0xFF8A5A2B);
        px.ball(c, x, y - 17 * k, 8 * k, 0xFF3F9E4A);
        px.circle(c, x - 3 * k, y - 20 * k, 3 * k, 0xFF5BBF5F);
    }

    static void house(Canvas c, Pix px, float x, float y, float k, int color) {
        px.box(c, x - 14 * k, y - 18 * k, 28 * k, 18 * k, color);
        px.poly(c, 0xFFB5483A, x - 16 * k, y - 18 * k, x + 16 * k, y - 18 * k, x, y - 29 * k);
        px.rect(c, x - 3 * k, y - 9 * k, 6 * k, 9 * k, 0xFF7A4A2B);
        px.rect(c, x + 6 * k, y - 14 * k, 5 * k, 5 * k, 0xFFFFE9A0);
    }

    static void trafficLight(Canvas c, Pix px, float x, float y, float k, boolean red) {
        px.box(c, x - 1 * k, y - 28 * k, 2 * k, 28 * k, 0xFF55595F);
        px.box(c, x - 4.5f * k, y - 44 * k, 9 * k, 18 * k, 0xFF202226);
        px.circle(c, x, y - 39 * k, 3 * k, red ? 0xFFFF3B30 : 0xFF5A1D1A);
        px.circle(c, x, y - 31 * k, 3 * k, red ? 0xFF1D4F2B : 0xFF3DDC6A);
    }

    static void ladder(Canvas c, Pix px, float x, float y, float k, float up) {
        float top = y - 26 * k * up;
        px.line(c, x - 3 * k, y, x - 3 * k, top, Math.max(1f, k * 1.5f), 0xFFC98A45);
        px.line(c, x + 3 * k, y, x + 3 * k, top, Math.max(1f, k * 1.5f), 0xFFC98A45);
        for (float r = y - 4 * k; r > top; r -= 5 * k) px.line(c, x - 3 * k, r, x + 3 * k, r, Math.max(1f, k), 0xFFC98A45);
    }

    /** The cartoon raccoon thief: a masked face, a striped tail, a bag of coins, in a little cart. */
    static void thief(Canvas c, Pix px, float x, float y, float k, float time, boolean gaveUp) {
        float bob = gaveUp ? 0 : (float) Math.sin(time * 14) * k;
        for (int i = 0; i < 4; i++) px.rect(c, x + (10 + i * 3) * k, y - (17 - i * 2) * k + bob, 3 * k, 5 * k, i % 2 == 0 ? 0xFF6D7075 : 0xFF2B2D30);
        px.box(c, x - 14 * k, y - 11 * k + bob, 28 * k, 8 * k, 0xFFB5651D);
        px.ball(c, x - 9 * k, y - 3 * k, 4 * k, DARK);
        px.ball(c, x + 9 * k, y - 3 * k, 4 * k, DARK);
        px.ball(c, x - 2 * k, y - 21 * k + bob, 7 * k, 0xFF9AA0A6);
        px.circle(c, x - 7 * k, y - 28 * k + bob, 2.5f * k, 0xFF6D7075);
        px.circle(c, x + 3 * k, y - 28 * k + bob, 2.5f * k, 0xFF6D7075);
        px.rect(c, x - 8.5f * k, y - 23 * k + bob, 13 * k, 4 * k, 0xFF1E1F22);
        px.rect(c, x - 6.5f * k, y - 22.5f * k + bob, 3 * k, 2.5f * k, Pix.WHITE);
        px.rect(c, x - 1.5f * k, y - 22.5f * k + bob, 3 * k, 2.5f * k, Pix.WHITE);
        px.rect(c, x - 3 * k, y - 18 * k + bob, 2.5f * k, 2 * k, gaveUp ? 0xFFE0606A : 0xFF1E1F22);
        px.ball(c, x + 7 * k, y - 15 * k + bob, 5 * k, gaveUp ? 0xFFD9B54A : 0xFFF2C230);
        px.rect(c, x + 6 * k, y - 16 * k + bob, 2 * k, 2 * k, 0xFFB38A1C);
    }

    static void button(Canvas c, Pix px, int i, float x, float y, boolean on, boolean pulse, float time) {
        float r = PoliceCarStage.BTN_R;
        if (pulse) px.circle(c, x, y, r + 3 + (float) Math.sin(time * 9) * 2, 0xCCFFF3A0);
        int col = BTN_COLOR[i];
        if (i == PoliceCarStage.LIGHTS && on) col = ((int) (time * 4)) % 2 == 0 ? 0xFFFF4040 : 0xFF4B7BFF;
        if (on && i != PoliceCarStage.LIGHTS) col = mix(col, Pix.WHITE, 0.35f);
        px.ball(c, x, y, r, col);
        px.circle(c, x - 4, y - 5, 4, alpha(Pix.WHITE, 90));
        switch (i) {
            case PoliceCarStage.SIREN:
                px.rect(c, x - 6, y + 2, 12, 3, Pix.WHITE);
                px.circle(c, x, y + 2, 5, Pix.WHITE);
                px.rect(c, x - 6, y + 2, 12, 4, Pix.WHITE);
                if (on) {
                    px.line(c, x - 9, y - 3, x - 6, y - 1, 2, 0xFFFFF3A0);
                    px.line(c, x + 9, y - 3, x + 6, y - 1, 2, 0xFFFFF3A0);
                    px.line(c, x, y - 9, x, y - 5, 2, 0xFFFFF3A0);
                }
                break;
            case PoliceCarStage.LIGHTS:
                px.circle(c, x, y, 4, 0xFFFFF3A0);
                for (int a = 0; a < 8; a++) {
                    double ang = a * Math.PI / 4;
                    px.line(c, x + (float) Math.cos(ang) * 6, y + (float) Math.sin(ang) * 6, x + (float) Math.cos(ang) * 9, y + (float) Math.sin(ang) * 9, 1.5f, Pix.WHITE);
                }
                break;
            case PoliceCarStage.WIPERS:
                px.line(c, x - 7, y + 6, x + (on ? 5 : 7), y - (on ? 6 : 1), 2, Pix.WHITE);
                px.line(c, x - 7, y + 6, x - 7, y - 4, 1.5f, alpha(Pix.WHITE, 160));
                px.circle(c, x - 7, y + 6, 2, Pix.WHITE);
                break;
            case PoliceCarStage.HORN:
                px.poly(c, Pix.WHITE, x - 7, y - 2, x - 2, y - 2, x + 4, y - 7, x + 4, y + 7, x - 2, y + 2, x - 7, y + 2);
                px.line(c, x + 7, y - 4, x + 9, y - 6, 1.5f, Pix.WHITE);
                px.line(c, x + 7, y + 4, x + 9, y + 6, 1.5f, Pix.WHITE);
                break;
            default:
                px.rect(c, x - 6, y - 7, 12, 14, Pix.WHITE);
                for (int s = 0; s < 3; s++) px.rect(c, x - 6, y - 5 + s * 4, 12, 2, 0xFFB0B4BA);
                break;
        }
    }

    static void wheel(Canvas c, Pix px, float x, float y, float r, float turn, int stars, Bitmap star) {
        px.circle(c, x, y, r + 1, Pix.OUTLINE);
        px.circle(c, x, y, r, 0xFF2A2A2E);
        px.circle(c, x, y, r - 5, PANEL);
        for (int i = 0; i < 3; i++) {
            double a = turn + Math.PI / 2 + i * Math.PI * 2 / 3;
            px.line(c, x, y, x + (float) Math.cos(a) * (r - 3), y + (float) Math.sin(a) * (r - 3), 4, 0xFF2A2A2E);
        }
        px.ball(c, x, y, 7, 0xFF2D6BE0);
        px.sprite(c, star, x - star.getWidth() / 2f, y - star.getHeight() / 2f, 1);
        px.ball(c, x + (float) Math.sin(turn) * (r - 2), y - (float) Math.cos(turn) * (r - 2), 2.5f, 0xFFE03A3A);
        int skin = 0xFFF6CCA6;
        px.ball(c, x + (float) Math.sin(turn - 1.1) * (r - 2), y - (float) Math.cos(turn - 1.1) * (r - 2), 3.5f, skin);
        px.ball(c, x + (float) Math.sin(turn + 1.1) * (r - 2), y - (float) Math.cos(turn + 1.1) * (r - 2), 3.5f, skin);
    }
}
