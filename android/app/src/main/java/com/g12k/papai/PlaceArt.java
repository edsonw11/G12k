package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the scenery of a PlaceTheme with Canvas primitives (through Pix): a sky tint, a far skyline, a ground tint with
 * water waves or fog, and small props on the strip behind the sidewalk. Every shape grows and changes color with the weight
 * 0..1 (see PlaceTheme.weight), so the place fades in and out smoothly. Static and allocation free: it is called every frame.
 */
final class PlaceArt {
    static final int LAYER_SKY = 0, LAYER_FAR = 1, LAYER_GROUND = 2, LAYER_MID = 3;
    /** The skyline base and the top of the sidewalk strip, in virtual pixels. */
    private static final float HORIZON = 124f, STRIP_TOP = 122f, STRIP_BASE = 146f, STRIP_END = 150f;
    private static final int NIGHT = 0xFF101830, DARK_GREEN = 0xFF2E7A3E, LEAF = 0xFF3FA34D, TRUNK = 0xFF8A5A2B;
    private static final int[] TULIP_HEADS = {0xFFE8384F, 0xFFFFD84A, 0xFFFF8FC0};
    private static final float[] LEAF_DX = {-9, -5, 0, 5, 9}, LEAF_DY = {2, -3, -5, -3, 2};

    private PlaceArt() {
    }

    /**
     * Draws one layer of the place. w is the weight (0 draws nothing), viewW the screen width, cam the camera,
     * city the color of the pale skyline the far layer fades from.
     */
    static void draw(Canvas c, Pix px, PlaceTheme t, int layer, float w, float viewW, float cam, boolean night, int city) {
        if (w <= 0.01f) return;
        switch (layer) {
            case LAYER_SKY: sky(c, px, t, w, viewW, night); break;
            case LAYER_FAR: far(c, px, t, w, viewW, cam, night, city); break;
            case LAYER_GROUND: ground(c, px, t, w, viewW, cam, night); break;
            default: mid(c, px, t, w, viewW, cam, night); break;
        }
    }

    // ------------------------------------------------------------------ helpers

    static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int dim(int color, boolean night) {
        return night ? mix(color, NIGHT, 0.5f) : color;
    }

    /** The color with an alpha from a strength 0..1. */
    private static int alpha(int color, float a) {
        int v = Math.max(0, Math.min(255, Math.round(a * 255)));
        return (v << 24) | (color & 0xFFFFFF);
    }

    /** A stable pseudo random 0..1 for an index. */
    static float rnd(int k) {
        int h = k * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65536f;
    }

    private static void tri(Canvas c, Pix px, int color, float x1, float y1, float x2, float y2, float x3, float y3) {
        px.path.reset();
        px.path.moveTo(x1, y1);
        px.path.lineTo(x2, y2);
        px.path.lineTo(x3, y3);
        px.path.close();
        px.p.setColor(color);
        c.drawPath(px.path, px.p);
    }

    private static void quad(Canvas c, Pix px, int color, float x1, float y1, float x2, float y2, float x3, float y3,
                             float x4, float y4) {
        px.path.reset();
        px.path.moveTo(x1, y1);
        px.path.lineTo(x2, y2);
        px.path.lineTo(x3, y3);
        px.path.lineTo(x4, y4);
        px.path.close();
        px.p.setColor(color);
        c.drawPath(px.path, px.p);
    }

    private static void pent(Canvas c, Pix px, int color, float x1, float y1, float x2, float y2, float x3, float y3,
                             float x4, float y4, float x5, float y5) {
        px.path.reset();
        px.path.moveTo(x1, y1);
        px.path.lineTo(x2, y2);
        px.path.lineTo(x3, y3);
        px.path.lineTo(x4, y4);
        px.path.lineTo(x5, y5);
        px.path.close();
        px.p.setColor(color);
        c.drawPath(px.path, px.p);
    }

    // ------------------------------------------------------------------ sky and ground

    private static void sky(Canvas c, Pix px, PlaceTheme t, float w, float vw, boolean night) {
        px.rect(c, 0, 0, vw, HORIZON, alpha(dim(t.sky, night), t.skyAlpha * w * (night ? 0.6f : 1f)));
    }

    private static void ground(Canvas c, Pix px, PlaceTheme t, float w, float vw, float cam, boolean night) {
        px.rect(c, 0, STRIP_TOP, vw, STRIP_END - STRIP_TOP, alpha(dim(t.ground, night), t.groundAlpha * w));
        if (t.water) {
            float off = cam * 0.6f;
            int wave = alpha(dim(0xFFFFFFFF, night), 0.55f * w);
            for (int k = (int) Math.floor(off / 13f) - 1; k < off / 13f + vw / 13f + 2; k++) {
                float x = k * 13f - off + rnd(k) * 6f;
                float y = 128f + Math.floorMod(k * 7, 5) * 4f;
                px.rect(c, x, y, 5, 1, wave);
            }
        }
        if (t.fog) {
            int fog = dim(0xFFFFFFFF, night);
            px.rect(c, 0, 84, vw, 14, alpha(fog, 0.10f * w));
            px.rect(c, 0, 98, vw, 14, alpha(fog, 0.18f * w));
            px.rect(c, 0, 112, vw, 22, alpha(fog, 0.30f * w));
        }
    }

    // ------------------------------------------------------------------ far layer

    private static void far(Canvas c, Pix px, PlaceTheme t, float w, float vw, float cam, boolean night, int city) {
        float off = cam * Game.LANDMARK_PARALLAX;
        int main = mix(city, dim(t.farMain, night), w);
        int acc = mix(city, dim(t.farAccent, night), w);
        float b = HORIZON;
        switch (t.far) {
            case PlaceTheme.FAR_TOWERS: {
                final float p = 14;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (16 + rnd(k) * 30) * w;
                    px.rect(c, x, b - h, 12, h, k % 2 == 0 ? main : mix(main, acc, 0.3f));
                    if (w > 0.6f) {
                        for (float yy = b - h + 3; yy < b - 4; yy += 5) {
                            px.rect(c, x + 2, yy, 2, 2, acc);
                            px.rect(c, x + 7, yy, 2, 2, acc);
                        }
                    }
                    if (k % 7 == 0) px.rect(c, x + 5, b - h - 7 * w, 1, 7 * w, main);
                }
                break;
            }
            case PlaceTheme.FAR_ROOFS: {
                final float p = 18;
                int roofDark = mix(main, 0xFF2B1D1A, 0.25f);
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (10 + rnd(k) * 6) * w, rh = 7 * w;
                    px.rect(c, x, b - h, 17, h, acc);
                    quad(c, px, main, x - 1, b - h, x + 3, b - h - rh, x + 14, b - h - rh, x + 18, b - h);
                    px.rect(c, x + 11, b - h - rh - 3 * w, 2, 4 * w, roofDark);
                    if (w > 0.6f) {
                        px.rect(c, x + 4, b - h + 3, 2, 3, mix(acc, main, 0.5f));
                        px.rect(c, x + 11, b - h + 3, 2, 3, mix(acc, main, 0.5f));
                    }
                }
                break;
            }
            case PlaceTheme.FAR_LONDON: {
                final float p = 16;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (12 + rnd(k) * 10) * w;
                    if (Math.floorMod(k, 9) == 0) {
                        px.rect(c, x + 4, b - 40 * w, 7, 40 * w, acc);
                        tri(c, px, main, x + 3, b - 40 * w, x + 7.5f, b - 50 * w, x + 12, b - 40 * w);
                        continue;
                    }
                    px.rect(c, x, b - h, 15, h, main);
                    px.rect(c, x + 3, b - h - 4 * w, 2, 4 * w, main);
                    px.rect(c, x + 10, b - h - 4 * w, 2, 4 * w, main);
                    if (w > 0.6f) {
                        px.rect(c, x + 3, b - h + 3, 3, 3, acc);
                        px.rect(c, x + 9, b - h + 3, 3, 3, acc);
                    }
                }
                break;
            }
            case PlaceTheme.FAR_DUNES: {
                final float p = 48;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (12 + rnd(k) * 14) * w;
                    tri(c, px, main, x - 6, b, x + 22, b - h, x + 54, b);
                    tri(c, px, acc, x + 22, b - h, x + 54, b, x + 22, b);
                }
                break;
            }
            case PlaceTheme.FAR_MOUNTAINS: {
                final float p = 44;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (20 + rnd(k) * 22) * w;
                    pent(c, px, main, x - 4, b, x + 8, b - h * 0.65f, x + 22, b - h, x + 36, b - h * 0.6f, x + 48, b);
                    quad(c, px, acc, x + 22, b - h, x + 36, b - h * 0.6f, x + 48, b, x + 22, b);
                }
                break;
            }
            case PlaceTheme.FAR_HILLS: {
                final float p = 56;
                int cyp = mix(main, DARK_GREEN, 0.6f);
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (8 + rnd(k) * 10) * w;
                    pent(c, px, k % 2 == 0 ? main : acc, x - 4, b, x + 8, b - h * 0.8f, x + 28, b - h, x + 46, b - h * 0.7f, x + 60, b);
                    px.rect(c, x + 14, b - h * 0.9f - 5 * w, 2, 6 * w, cyp);
                }
                break;
            }
            case PlaceTheme.FAR_PAGODAS: {
                final float p = 36;
                int blossom = mix(city, dim(0xFFFFB0CC, night), w);
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off;
                    if (Math.floorMod(k, 2) == 1) {
                        px.circle(c, x + 8, b - 6 * w, 7 * w, blossom);
                        px.circle(c, x + 16, b - 4 * w, 5 * w, blossom);
                        continue;
                    }
                    float cx = x + 6;
                    for (int i = 0; i < 3; i++) {
                        float bw = 14 - i * 3.5f, yb = b - i * 8 * w;
                        px.rect(c, cx - bw / 2 + 1, yb - 6 * w, bw - 2, 6 * w, acc);
                        quad(c, px, main, cx - bw / 2 - 2, yb - 6 * w, cx - bw / 2 + 1, yb - 9 * w, cx + bw / 2 - 1, yb - 9 * w,
                                cx + bw / 2 + 2, yb - 6 * w);
                    }
                    px.rect(c, cx, b - 30 * w, 1, 6 * w, main);
                }
                break;
            }
            case PlaceTheme.FAR_DOMES: {
                final float p = 22;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (10 + rnd(k) * 8) * w;
                    px.circle(c, x + 9, b - h, 7 * w, main);
                    px.rect(c, x, b - h, 18, h, acc);
                    px.rect(c, x + 9, b - h - 11 * w, 1, 5 * w, main);
                }
                break;
            }
            case PlaceTheme.FAR_HARBOR: {
                final float p = 64;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (14 + rnd(k) * 10) * w;
                    pent(c, px, main, x - 6, b, x + 10, b - h * 0.8f, x + 30, b - h, x + 50, b - h * 0.6f, x + 70, b);
                }
                final float q = 14;
                for (int k = (int) Math.floor(off / q) - 1; k < off / q + vw / q + 2; k++) {
                    float x = k * q - off, h = (4 + rnd(k + 99) * 7) * w;
                    px.rect(c, x, b - h, 10, h, acc);
                }
                break;
            }
            case PlaceTheme.FAR_WARM: {
                final float p = 17;
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off, h = (9 + rnd(k) * 9) * w;
                    px.rect(c, x, b - h, 16, h, k % 2 == 0 ? main : acc);
                    if (w > 0.6f) px.rect(c, x + 6, b - h + 3, 3, 4, mix(main, 0xFF2B1D1A, 0.3f));
                    if (Math.floorMod(k, 6) == 0) {
                        px.rect(c, x + 5, b - h - 18 * w, 6, 18 * w, acc);
                        tri(c, px, main, x + 5, b - h - 18 * w, x + 8, b - h - 30 * w, x + 11, b - h - 18 * w);
                    }
                }
                break;
            }
            case PlaceTheme.FAR_FLAT: {
                final float p = 22;
                int tree = mix(city, dim(0xFF4C9A4C, night), w);
                for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
                    float x = k * p - off;
                    if (Math.floorMod(k, 3) == 2) {
                        px.circle(c, x + 5, b - 5 * w, 4 * w, tree);
                        continue;
                    }
                    px.rect(c, x, b - 7 * w, 10, 7 * w, acc);
                    tri(c, px, main, x - 1, b - 7 * w, x + 5, b - 12 * w, x + 11, b - 7 * w);
                }
                break;
            }
            default:
                break;
        }
    }

    // ------------------------------------------------------------------ mid props

    private static void mid(Canvas c, Pix px, PlaceTheme t, float w, float vw, float cam, boolean night) {
        float off = cam * 0.5f;
        float s = w, gy = STRIP_BASE;
        float p = 44;
        switch (t.mid) {
            case PlaceTheme.MID_TULIPS: p = 6; break;
            case PlaceTheme.MID_BOATS: p = 80; break;
            case PlaceTheme.MID_AVENUE: p = 48; break;
            case PlaceTheme.MID_BUS: p = 70; break;
            case PlaceTheme.MID_TAXIS: p = 40; break;
            default: break;
        }
        if (t.mid == PlaceTheme.MID_NONE) return;
        for (int k = (int) Math.floor(off / p) - 1; k < off / p + vw / p + 2; k++) {
            float r = rnd(k * 3 + 1);
            if (t.mid != PlaceTheme.MID_TULIPS && t.mid != PlaceTheme.MID_AVENUE && r > 0.75f) continue;
            float x = k * p - off + (t.mid == PlaceTheme.MID_TULIPS ? 0 : rnd(k * 5 + 2) * 14f);
            switch (t.mid) {
                case PlaceTheme.MID_TAXIS: {
                    int yellow = dim(0xFFFFD21F, night);
                    px.roundBox(c, x, gy - 7 * s, 16 * s, 5 * s, 1.5f, yellow);
                    px.roundBox(c, x + 4 * s, gy - 10 * s, 8 * s, 4 * s, 1f, yellow);
                    px.rect(c, x + 5 * s, gy - 9 * s, 6 * s, 2 * s, dim(0xFF9FD8F0, night));
                    px.circle(c, x + 4 * s, gy - 2 * s, 2 * s, Pix.OUTLINE);
                    px.circle(c, x + 12 * s, gy - 2 * s, 2 * s, Pix.OUTLINE);
                    break;
                }
                case PlaceTheme.MID_PALMS:
                    px.line(c, x, gy, x + 2 * s, gy - 18 * s, 2, dim(TRUNK, night));
                    for (int i = 0; i < 5; i++) {
                        px.line(c, x + 2 * s, gy - 18 * s, x + 2 * s + LEAF_DX[i] * s, gy - 18 * s + LEAF_DY[i] * s - 2 * s, 3, dim(LEAF, night));
                    }
                    break;
                case PlaceTheme.MID_CYPRESS:
                    px.oval(c, x, gy - 12 * s, 4.5f * s, 13 * s, Pix.OUTLINE);
                    px.oval(c, x, gy - 12 * s, 3.5f * s, 12 * s, dim(DARK_GREEN, night));
                    break;
                case PlaceTheme.MID_CHERRY: {
                    int pink = dim(0xFFFFA8C8, night);
                    px.rect(c, x, gy - 10 * s, 3 * s, 10 * s, dim(TRUNK, night));
                    px.circle(c, x + 1.5f * s, gy - 14 * s, 8 * s, Pix.OUTLINE);
                    px.circle(c, x - 4 * s, gy - 11 * s, 6 * s, Pix.OUTLINE);
                    px.circle(c, x + 7 * s, gy - 11 * s, 6 * s, Pix.OUTLINE);
                    px.circle(c, x + 1.5f * s, gy - 14 * s, 7 * s, pink);
                    px.circle(c, x - 4 * s, gy - 11 * s, 5 * s, pink);
                    px.circle(c, x + 7 * s, gy - 11 * s, 5 * s, pink);
                    break;
                }
                case PlaceTheme.MID_BUS: {
                    px.roundBox(c, x, gy - 16 * s, 24 * s, 15 * s, 2f, dim(0xFFE03A3A, night));
                    for (int i = 0; i < 4; i++) {
                        px.rect(c, x + 2 * s + i * 5.5f * s, gy - 14 * s, 4 * s, 4 * s, dim(0xFFCDEBFF, night));
                        px.rect(c, x + 2 * s + i * 5.5f * s, gy - 8 * s, 4 * s, 4 * s, dim(0xFFCDEBFF, night));
                    }
                    px.circle(c, x + 5 * s, gy - 1 * s, 2.5f * s, Pix.OUTLINE);
                    px.circle(c, x + 19 * s, gy - 1 * s, 2.5f * s, Pix.OUTLINE);
                    break;
                }
                case PlaceTheme.MID_CAFE: {
                    px.rect(c, x, gy - 12 * s, 1, 12 * s, dim(TRUNK, night));
                    tri(c, px, dim(0xFFE0504D, night), x - 8 * s, gy - 12 * s, x + 8 * s, gy - 12 * s, x, gy - 19 * s);
                    tri(c, px, dim(0xFFFFFFFF, night), x - 3 * s, gy - 12 * s, x + 3 * s, gy - 12 * s, x, gy - 19 * s);
                    px.box(c, x - 5 * s, gy - 5 * s, 10 * s, 2 * s, dim(0xFFFFF6DE, night));
                    px.rect(c, x - 3 * s, gy - 3 * s, 1, 3 * s, Pix.OUTLINE);
                    px.rect(c, x + 3 * s, gy - 3 * s, 1, 3 * s, Pix.OUTLINE);
                    px.rect(c, x - 10 * s, gy - 5 * s, 2 * s, 5 * s, dim(0xFF3B3F46, night));
                    break;
                }
                case PlaceTheme.MID_TULIPS: {
                    int head = dim(TULIP_HEADS[Math.floorMod(k / 8, 3)], night);
                    px.rect(c, x, gy - 6 * s, 1, 6 * s, dim(LEAF, night));
                    px.circle(c, x + 0.5f, gy - 7 * s, 2.2f * s, head);
                    px.rect(c, x + 3, gy - 14 * s, 1, 6 * s, dim(LEAF, night));
                    px.circle(c, x + 3.5f, gy - 15 * s, 2.2f * s, head);
                    break;
                }
                case PlaceTheme.MID_BOATS: {
                    quad(c, px, dim(0xFF9C5B2E, night), x, gy - 4 * s, x + 14 * s, gy - 4 * s, x + 11 * s, gy, x + 3 * s, gy);
                    px.rect(c, x + 7 * s, gy - 18 * s, 1, 14 * s, Pix.OUTLINE);
                    tri(c, px, dim(0xFFFFFFFF, night), x + 8 * s, gy - 18 * s, x + 8 * s, gy - 5 * s, x + 15 * s, gy - 5 * s);
                    tri(c, px, dim(0xFFFFF0C8, night), x + 6 * s, gy - 16 * s, x + 6 * s, gy - 5 * s, x + 1 * s, gy - 5 * s);
                    break;
                }
                case PlaceTheme.MID_PINES:
                    px.rect(c, x - 1, gy - 3 * s, 2, 3 * s, dim(TRUNK, night));
                    tri(c, px, dim(DARK_GREEN, night), x - 7 * s, gy - 2 * s, x + 7 * s, gy - 2 * s, x, gy - 11 * s);
                    tri(c, px, dim(LEAF, night), x - 5 * s, gy - 8 * s, x + 5 * s, gy - 8 * s, x, gy - 16 * s);
                    break;
                case PlaceTheme.MID_GARDEN:
                    px.circle(c, x, gy - 4 * s, 6 * s, Pix.OUTLINE);
                    px.circle(c, x, gy - 4 * s, 5 * s, dim(LEAF, night));
                    px.circle(c, x - 2 * s, gy - 6 * s, 1.3f * s, dim(0xFFFF8FC0, night));
                    px.circle(c, x + 2 * s, gy - 3 * s, 1.3f * s, dim(0xFFFFD84A, night));
                    px.oval(c, x + 12 * s, gy - 8 * s, 3 * s, 8 * s, dim(DARK_GREEN, night));
                    break;
                default: {
                    // avenue: lamps and round trees take turns
                    if (Math.floorMod(k, 2) == 0) {
                        px.rect(c, x, gy - 18 * s, 2, 18 * s, dim(0xFF3B3F46, night));
                        px.rect(c, x - 1, gy - 21 * s, 4 * s, 3 * s, dim(0xFFFFE680, night));
                    } else {
                        px.rect(c, x, gy - 8 * s, 3 * s, 8 * s, dim(TRUNK, night));
                        px.circle(c, x + 1.5f * s, gy - 13 * s, 7 * s, Pix.OUTLINE);
                        px.circle(c, x + 1.5f * s, gy - 13 * s, 6 * s, dim(LEAF, night));
                    }
                    break;
                }
            }
        }
    }
}
