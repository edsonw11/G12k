package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the weather: sky band, overlay on top of the world, lamp glow and snow caps. Uses only Pix. */
final class WeatherView {
    private static final int NIGHT_TINT = 0x0A1030;

    private static int argb(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Sky gradient band from y 0 to skyH, with stars and moon at night and a sun at sunset. */
    void sky(Canvas c, Pix px, Weather w, int viewW, int skyH) {
        int bands = 12;
        float bh = skyH / (float) bands;
        for (int i = 0; i < bands; i++) {
            int col = mix(w.skyTop(), w.skyBottom(), i / (float) (bands - 1));
            px.rect(c, 0, i * bh, viewW, bh + 1, col);
        }
        if (w.kind == Weather.NIGHT) {
            int s = 0x3C7;
            for (int i = 0; i < 28; i++) {
                s = s * 1103515245 + 12345;
                float sx = ((s >>> 8) & 0xFFFF) / 65535f * viewW;
                s = s * 1103515245 + 12345;
                float sy = ((s >>> 8) & 0xFFFF) / 65535f * skyH * 0.8f;
                px.rect(c, (int) sx, (int) sy, 1, 1, i % 4 == 0 ? 0xFFFFF6B0 : 0xFFFFFFFF);
            }
            float mx = viewW * 0.78f, my = skyH * 0.28f;
            px.ball(c, mx, my, 7, 0xFFFFF3C4);
            px.circle(c, mx + 3, my - 2, 6, w.skyTop());
            px.circle(c, mx - 2, my + 2, 1, 0xFFE3D59A);
        } else if (w.kind == Weather.SUNSET) {
            float sx = viewW * 0.3f, sy = skyH * 0.78f;
            px.circle(c, sx, sy, 13, 0xFFFFD27A);
            px.ball(c, sx, sy, 9, 0xFFFFEE9A);
            px.rect(c, sx - 14, sy + 3, 28, 1, 0xFFFFA45C);
        }
    }

    /** Drawn on top of the world: night tint, rain, snow, lightning and puddle splashes. */
    void overlay(Canvas c, Pix px, Weather w, int viewW, int h, float time) {
        float dark = w.darkness();
        if (dark > 0f) px.rect(c, 0, 0, viewW, h, argb(Math.round(dark * 200), NIGHT_TINT));
        if (w.wet()) {
            float slant = 2f + w.wind() * 14f;
            for (int i = 0; i < w.count; i++) {
                float rx = w.x[i] * viewW, ry = w.y[i] * h;
                px.line(c, rx, ry, rx + slant, ry + 4, 1, 0xCCA8D4FF);
            }
            for (int i = 0; i < 6; i++) {
                float t = (time * 2.2f + i * 0.37f) % 1f;
                float sx = (i * 61 + (int) (time * 2.2f + i * 0.37f) * 29) % viewW;
                float sy = h - 2 - (i % 3) * 3;
                px.rect(c, sx - t * 3, sy - t * 2, 1, 1, 0xB0CDE8FF);
                px.rect(c, sx + t * 3, sy - t * 2, 1, 1, 0xB0CDE8FF);
            }
        } else if (w.snowy()) {
            for (int i = 0; i < w.count; i++) {
                float sz = w.size[i];
                px.rect(c, (int) (w.x[i] * viewW), (int) (w.y[i] * h), sz, sz, 0xFFFFFFFF);
            }
        }
        float f = w.flash();
        if (f > 0f) px.rect(c, 0, 0, viewW, h, argb(Math.round(f * 170), 0xFFFFFF));
    }

    /** A soft yellow glow, only at night, in storms and (a little) at sunset. */
    void lampGlow(Canvas c, Pix px, Weather w, float x, float y) {
        if (w.kind != Weather.NIGHT && w.kind != Weather.STORM) return;
        px.circle(c, x, y, 16, 0x1CFFE27A);
        px.circle(c, x, y, 11, 0x2CFFE27A);
        px.circle(c, x, y, 6, 0x50FFF0A0);
    }

    /** A white strip on top of a roof or the ground when it snows. */
    void snowCap(Canvas c, Pix px, Weather w, float x, float y, float width) {
        if (!w.snowy()) return;
        px.rect(c, x - 1, y - 2, width + 2, 3, 0xFFFFFFFF);
        px.rect(c, x, y + 1, width, 1, 0xFFC9DDF0);
    }
}
