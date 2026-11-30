package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Backdrop scenery shared by the stage views (helicopter, boat, dive, farm ride): parallax layers whose pieces come from the
 * SceneTheme lists, so a stage can only show what belongs to its place. Pix shapes only (they get their 32 bit look from the
 * canvas). Building windows come from WindowLights: fixed per building, never blinking.
 */
final class ScenicArt {
    private static final int[][] SKY = {
            {0xFF63BEF2, 0xFF5A4C9E, 0xFF0E1B48},
            {0xFF86D0F6, 0xFFD9648C, 0xFF1A2E66},
            {0xFFB2E3FA, 0xFFFFB06A, 0xFF34508C}};
    private static final int[] FAR = {0xFF9DB4D2, 0xFF8C6A96, 0xFF263560};
    private static final int[] CLOUD = {0xCCFFFFFF, 0xCCFFC9C0, 0x669AAAD8};
    private static final int[] WALLS = {0xFFE4806A, 0xFF7FA6D8, 0xFFE9C46A, 0xFF9BC4A0, 0xFFB69BD3, 0xFFD9D9E0};
    private static final int SUNSET_TINT = 0xFFE08A6A, NIGHT_TINT = 0xFF18224A;
    private static final int LIT_DAY = 0xFFF6E7A0, LIT_NIGHT = 0xFFFFE070, DARK_DAY = 0xFF9DB8D8, DARK_NIGHT = 0xFF1F2A4F;

    private ScenicArt() {
    }

    // ------------------------------------------------------------------ colors

    static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        int al = Math.round(((a >>> 24) & 255) * (1 - t) + ((b >>> 24) & 255) * t);
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    static int alpha(int color, float a) {
        return (Math.round(Math.max(0f, Math.min(1f, a)) * ((color >>> 24) & 255)) << 24) | (color & 0xFFFFFF);
    }

    /** How much of a chapter is in the blend, 0..1. */
    static float amount(SceneTheme.Mood m, int chapter) {
        return (m.from == chapter ? 1f - m.u : 0f) + (m.to == chapter ? m.u : 0f);
    }

    static int pal(int[] p, SceneTheme.Mood m) {
        return mix(p[m.from], p[m.to], m.u);
    }

    /** A daytime color seen at sunset or at night. */
    static int tint(int color, SceneTheme.Mood m) {
        int c = mix(color, SUNSET_TINT, 0.25f * amount(m, SceneTheme.SUNSET));
        return mix(c, NIGHT_TINT, 0.6f * amount(m, SceneTheme.NIGHT));
    }

    // ------------------------------------------------------------------ the helicopter sky

    /** Three sky bands, the sun or the moon, stars at night, a sunset glow, drifting clouds and birds. */
    static void heliSky(Canvas c, Pix px, SceneTheme.Mood m, int w, float dist, float t) {
        float night = amount(m, SceneTheme.NIGHT), sunset = amount(m, SceneTheme.SUNSET);
        px.rect(c, 0, 0, w, 60, mix(SKY[0][m.from], SKY[0][m.to], m.u));
        px.rect(c, 0, 60, w, 40, mix(SKY[1][m.from], SKY[1][m.to], m.u));
        px.rect(c, 0, 100, w, 80, mix(SKY[2][m.from], SKY[2][m.to], m.u));
        if (sunset > 0.01f) px.rect(c, 0, 126, w, 30, alpha(0xFFFFD27A, 0.45f * sunset));
        // stars: fixed spots, no twinkle
        if (night > 0.05f) {
            for (int i = 0; i < 26; i++) {
                int h = WindowLights.hash(i, 5, 1);
                float x = ((h % w) - dist * 0.02f) % w;
                if (x < 0) x += w;
                px.rect(c, x, 14 + (h >> 8) % 70, (h >> 4) % 3 == 0 ? 2 : 1, 1, alpha(0xFFFFFFFF, night * 0.9f));
            }
        }
        // the sun sinks while the day turns to sunset, then the moon comes
        float sunA = 1f - night;
        if (sunA > 0.02f) {
            float sy = 38f + 76f * sunset;
            px.circle(c, w - 52, sy, 11, alpha(mix(0xFFFFE680, 0xFFFF9A4A, sunset), sunA));
        }
        if (night > 0.02f) {
            px.circle(c, w - 58, 36, 9, alpha(0xFFF4F1D8, night));
            px.circle(c, w - 55, 34, 8, alpha(SKY[0][SceneTheme.NIGHT], night));
        }
        // clouds: two layers that also drift by themselves
        int cloud = pal(CLOUD, m);
        cloudLayer(c, px, w, dist * 0.06f + t * 2.5f, 130f, 18, 6, 22, 52, cloud);
        cloudLayer(c, px, w, dist * 0.12f + t * 5f, 90f, 24, 7, 40, 40, cloud);
        birds(c, px, w, t, 1f - night);
    }

    private static void cloudLayer(Canvas c, Pix px, int w, float off, float cell, float rx, float ry, int y0, int span, int color) {
        for (int i = (int) Math.floor(off / cell) - 1; i < off / cell + w / cell + 2; i++) {
            int h = WindowLights.hash(i, (int) cell, 7);
            float x = i * cell - off + h % 40;
            float y = y0 + (h >> 6) % span;
            px.oval(c, x, y, rx, ry, color);
            px.oval(c, x + rx * 0.5f, y - ry * 0.7f, rx * 0.55f, ry, color);
        }
    }

    /** Small flocks of birds crossing the sky, wings flapping. */
    static void birds(Canvas c, Pix px, int w, float t, float vis) {
        if (vis < 0.05f) return;
        int col = alpha(0xFF3A2E2A, vis);
        for (int f = 0; f < 2; f++) {
            float lead = ((t * (13f + f * 4f) + f * 170f) % (w + 120)) - 60;
            float y0 = 44 + f * 26 + (float) Math.sin(t * 0.7f + f) * 4;
            for (int b = 0; b < 4; b++) {
                float x = lead - b * 11f, y = y0 + Math.abs(b - 1.5f) * 4f;
                float fl = (float) Math.sin(t * 9f + b * 1.3f + f) * 2.2f;
                px.line(c, x - 4, y + fl, x, y, 1, col);
                px.line(c, x, y, x + 4, y + fl, 1, col);
            }
        }
    }

    // ------------------------------------------------------------------ generic parallax layer

    /** Draws one layer of a stage: a piece in every cell of `cell` pixels, the kind picked from the SceneTheme list. */
    static void layer(Canvas c, Pix px, int stage, int layer, int w, float cam, float par, float cell, float base, float scale,
                      float t, SceneTheme.Mood m, boolean skipSome) {
        float off = cam * par;
        for (int i = (int) Math.floor(off / cell) - 1; i * cell - off < w + cell; i++) {
            int h = WindowLights.hash(i, layer, stage + 31);
            if (skipSome && h % 3 == 0) continue;
            int kind = SceneTheme.pick(stage, layer, h >> 4);
            float x = i * cell - off + (h >> 9) % 14;
            if (x < -cell * 1.6f || x > w + cell) continue;
            piece(c, px, stage, layer, kind, x, base, WindowLights.hash(i, layer, 77), scale, t, m);
        }
    }

    /** One scenery piece with its foot at (x, base). scale below 1 puts it far away. */
    static void piece(Canvas c, Pix px, int stage, int layer, int kind, float x, float base, int seed, float scale, float t,
                      SceneTheme.Mood m) {
        c.save();
        c.translate(x, base);
        c.scale(scale, scale);
        switch (kind) {
            case SceneTheme.B_SKYSCRAPER:
            case SceneTheme.B_TOWER:
                if (layer == SceneTheme.LAYER_FAR) farTower(c, px, kind, seed, m, t);
                else tower(c, px, seed, m, t);
                break;
            case SceneTheme.B_BLOCK: block(c, px, seed, m, t); break;
            case SceneTheme.B_HOUSES: houses(c, px, seed, m, t); break;
            case SceneTheme.B_SHOPS: shop(c, px, seed, m, t); break;
            case SceneTheme.N_ISLAND: BoatArt.island(c, px, 0, 0, seed % 3, t); break;
            case SceneTheme.N_LIGHTHOUSE: lighthouse(c, px, t); break;
            case SceneTheme.N_SAILBOAT: sailboat(c, px, seed, t); break;
            case SceneTheme.N_SANDBAR: sandbar(c, px, seed, t); break;
            case SceneTheme.N_PALM_SHORE: shore(c, px, seed, t); break;
            case SceneTheme.N_ROCKS:
                if (stage == SceneTheme.DIVE) deepRocks(c, px, seed);
                else seaRocks(c, px, seed);
                break;
            case SceneTheme.N_BUOY_FAR: BoatArt.buoy(c, px, 0, (float) Math.sin(t * 1.6f + seed) * 0.8f, t + seed); break;
            case SceneTheme.N_CORAL: coral(c, px, seed, t); break;
            case SceneTheme.N_KELP: kelp(c, px, seed, t); break;
            case SceneTheme.N_FISH_SCHOOL: school(c, px, seed, t); break;
            case SceneTheme.F_HILL: treeLine(c, px, seed); break;
            case SceneTheme.F_WINDMILL: FarmRideArt.windmill(px, c, 0, 0, t); break;
            case SceneTheme.F_SILO: silo(c, px, seed); break;
            case SceneTheme.F_BARN: FarmRideArt.barn(px, c, 0, 0); break;
            case SceneTheme.F_COW_FAR: cowsFar(c, px, seed, t); break;
            case SceneTheme.F_TRACTOR: tractorFar(c, px, seed, t); break;
            case SceneTheme.F_TREE: FarmRideArt.tree(px, c, 0, 0, seed % 4 == 0, seed); break;
            case SceneTheme.F_HAY: FarmRideArt.hayBale(px, c, 0, 0); FarmRideArt.hayBale(px, c, 14, 0); break;
            case SceneTheme.F_FIELD: crops(c, px, seed); break;
            case SceneTheme.F_FENCE:
                for (int i = 0; i < 3; i++) FarmRideArt.fence(px, c, i * 20f, 0);
                break;
            default: break;
        }
        c.restore();
    }

    // ------------------------------------------------------------------ city pieces (helicopter)

    private static void windows(Canvas c, Pix px, int seed, int cols, int rows, float x0, float y0, float dx, float dy, float ww, float wh,
                                SceneTheme.Mood m, float t) {
        float night = amount(m, SceneTheme.NIGHT);
        for (int r = 0; r < rows; r++) {
            for (int q = 0; q < cols; q++) {
                boolean lit = WindowLights.lit(seed, q, r, m.night(), t);
                int col = lit ? mix(LIT_DAY, LIT_NIGHT, night) : mix(DARK_DAY, DARK_NIGHT, night);
                px.rect(c, x0 + q * dx, y0 + r * dy, ww, wh, col);
            }
        }
    }

    /** A block of flats, base at y 0 going up. */
    private static void block(Canvas c, Pix px, int seed, SceneTheme.Mood m, float t) {
        int h = WindowLights.hash(seed, 3, 9);
        float w = 26 + h % 9, bh = 34 + (h >> 4) % 38;
        int wall = tint(WALLS[(h >> 9) % WALLS.length], m);
        px.box(c, 0, -bh, w, bh, wall);
        px.rect(c, 0, -bh, w, 3, 0x33000000);
        int cols = (int) ((w - 4) / 7);
        windows(c, px, seed, cols, (int) ((bh - 8) / 9), 4, -bh + 6, 7, 9, 4, 5, m, t);
        if (h % 3 == 0) { // a water tank on the roof
            px.box(c, w * 0.3f, -bh - 7, 9, 7, tint(0xFF8A5A32, m));
            px.rect(c, w * 0.3f + 1, -bh - 1, 1, 2, Pix.OUTLINE);
        }
    }

    /** A narrow tower with a stepped top and a steady red light on the antenna. */
    private static void tower(Canvas c, Pix px, int seed, SceneTheme.Mood m, float t) {
        int h = WindowLights.hash(seed, 4, 9);
        float w = 20, bh = 62 + (h >> 4) % 36;
        int wall = tint(0xFF7C93B6, m);
        px.box(c, 0, -bh, w, bh, wall);
        px.box(c, 4, -bh - 8, w - 8, 8, wall);
        px.rect(c, w / 2f - 0.5f, -bh - 18, 1, 10, Pix.OUTLINE);
        px.rect(c, w / 2f - 1.5f, -bh - 20, 3, 3, 0xFFE84040);
        float night = amount(m, SceneTheme.NIGHT);
        if (night > 0.05f) px.circle(c, w / 2f, -bh - 18.5f, 4, alpha(0x55FF4040, night));
        windows(c, px, seed, 3, (int) ((bh - 8) / 8), 3, -bh + 5, 6, 8, 3, 4, m, t);
    }

    /** A row of low houses with flat roofs and chimneys. */
    private static void houses(Canvas c, Pix px, int seed, SceneTheme.Mood m, float t) {
        for (int i = 0; i < 3; i++) {
            int h = WindowLights.hash(seed, i, 12);
            float hh = 18 + h % 9, x = i * 14f;
            px.box(c, x, -hh, 14, hh, tint(WALLS[(h >> 5) % WALLS.length], m));
            px.rect(c, x, -hh, 14, 2, 0x33000000);
            if (h % 2 == 0) px.rect(c, x + 9, -hh - 4, 3, 4, tint(0xFF9A5A44, m));
            windows(c, px, WindowLights.hash(seed, i, 13), 2, 2, x + 3, -hh + 5, 6, 8, 3, 4, m, t);
        }
    }

    /** A low shop with a striped awning at street level. */
    private static void shop(Canvas c, Pix px, int seed, SceneTheme.Mood m, float t) {
        int h = WindowLights.hash(seed, 6, 2);
        px.box(c, 0, -17, 22, 17, tint(0xFFFFE0B0, m));
        int awn = tint(h % 2 == 0 ? 0xFFE04848 : 0xFF4A7BE0, m);
        px.rect(c, -1, -14, 24, 4, awn);
        for (int i = 0; i < 6; i++) px.rect(c, i * 4, -14, 2, 4, tint(0xFFFFFFFF, m));
        px.rect(c, 3, -9, 6, 9, tint(0xFF6A4228, m));
        windows(c, px, seed, 1, 1, 13, -9, 6, 8, 6, 6, m, t);
    }

    /** A far skyline silhouette: one flat color, a few tiny windows that only show at night. */
    private static void farTower(Canvas c, Pix px, int kind, int seed, SceneTheme.Mood m, float t) {
        int h = WindowLights.hash(seed, 8, 3);
        float w = 14 + h % 9, bh = kind == SceneTheme.B_TOWER ? 70 + (h >> 4) % 36 : 44 + (h >> 4) % 44;
        int col = pal(FAR, m);
        px.rect(c, 0, -bh, w, bh, col);
        if (kind == SceneTheme.B_TOWER) px.poly(c, col, 0, -bh, w / 2f, -bh - 12, w, -bh);
        else if (h % 2 == 0) px.rect(c, w / 2f - 0.5f, -bh - 7, 1, 7, col);
        float night = amount(m, SceneTheme.NIGHT);
        if (night > 0.05f) {
            int rows = (int) (bh / 8) - 1, cols = (int) (w / 5);
            for (int r = 0; r < rows; r++) {
                for (int q = 0; q < cols; q++) {
                    if (WindowLights.lit(seed, q, r, true, t)) px.rect(c, 2 + q * 5, -bh + 4 + r * 8, 2, 3, alpha(LIT_NIGHT, night * 0.8f));
                }
            }
        }
    }

    // ------------------------------------------------------------------ sea pieces

    private static void lighthouse(Canvas c, Pix px, float t) {
        BoatArt.lighthouse(c, px, 0, 0, t);
    }

    private static void sailboat(Canvas c, Pix px, int seed, float t) {
        float bob = (float) Math.sin(t * 1.4f + seed) * 0.8f;
        float dx = (float) Math.sin(t * 0.3f + seed) * 6f;
        px.poly(c, Pix.OUTLINE, dx - 8, bob, dx + 8, bob, dx + 5, bob + 5, dx - 5, bob + 5);
        px.poly(c, seed % 2 == 0 ? 0xFFE8503A : 0xFF3D7BE0, dx - 7, bob + 1, dx + 7, bob + 1, dx + 4.5f, bob + 4, dx - 4.5f, bob + 4);
        px.rect(c, dx, bob - 15, 1, 15, Pix.OUTLINE);
        px.poly(c, 0xFFFFFFFF, dx + 1.5f, bob - 15, dx + 9, bob - 2, dx + 1.5f, bob - 2);
        px.poly(c, 0xFFEAF2FA, dx - 1.5f, bob - 11, dx - 7, bob - 2, dx - 1.5f, bob - 2);
    }

    private static void sandbar(Canvas c, Pix px, int seed, float t) {
        px.oval(c, 0, 0, 34, 4, 0xAAFFFFFF);
        px.oval(c, 0, -1, 32, 4, Pix.OUTLINE);
        px.oval(c, 0, -1, 31, 3, 0xFFF0D58C);
        BoatArt.palm(c, px, -8, -2, 14 + seed % 5, t);
    }

    /** A shore strip on the horizon: sand, green and two or three palms. */
    private static void shore(Canvas c, Pix px, int seed, float t) {
        px.oval(c, 0, 0, 46, 4, 0xAAFFFFFF);
        px.oval(c, 0, -2, 44, 5, Pix.OUTLINE);
        px.oval(c, 0, -2, 43, 4, 0xFFF0D58C);
        px.oval(c, 6, -5, 26, 4, 0xFF5EBB6A);
        BoatArt.palm(c, px, -16, -4, 20, t);
        BoatArt.palm(c, px, 4, -5, 25 + seed % 4, t + 1);
        BoatArt.palm(c, px, 22, -4, 17, t + 2);
    }

    private static void seaRocks(Canvas c, Pix px, int seed) {
        px.oval(c, 0, 0, 14, 3, 0xAAFFFFFF);
        px.oval(c, 0, -3, 9, 6, Pix.OUTLINE);
        px.oval(c, 0, -3, 8, 5, 0xFF8C93A0);
        px.oval(c, 9, -2, 6, 4, 0xFF7B8290);
    }

    private static void deepRocks(Canvas c, Pix px, int seed) {
        px.oval(c, 0, 0, 34, 20 + seed % 12, 0xFF1B64A8);
        px.oval(c, 14, 0, 18, 28 + seed % 10, 0xFF195A9A);
    }

    // ------------------------------------------------------------------ under water pieces

    private static void coral(Canvas c, Pix px, int seed, float t) {
        int[] cols = {0xFFFF7BA8, 0xFFFF9A4A, 0xFFB57AE0, 0xFFFFC94A};
        int col = cols[(seed >> 3) & 3];
        int dark = DiveArt.shade(col);
        for (int i = -1; i <= 1; i++) {
            float h = 10 + ((seed >> (i + 6)) & 7) * 2;
            float sway = (float) Math.sin(t * 1.1f + i + seed) * 1.2f;
            px.line(c, i * 6, 0, i * 6 + sway, -h, 4, dark);
            px.line(c, i * 6, 0, i * 6 + sway, -h, 2.4f, col);
            px.line(c, i * 6 + sway, -h * 0.6f, i * 6 + sway + 4, -h * 0.9f, 2, col);
        }
    }

    private static void kelp(Canvas c, Pix px, int seed, float t) {
        for (int i = 0; i < 3; i++) {
            float h = 40 + ((seed >> (i * 3)) & 15) * 2;
            float px0 = i * 5f, prevX = px0, prevY = 0;
            for (int s = 1; s <= 6; s++) {
                float y = -h * s / 6f;
                float x = px0 + (float) Math.sin(t * 0.9f + s * 0.7f + i * 2 + seed) * (1.5f + s * 0.7f);
                px.line(c, prevX, prevY, x, y, 3, i == 1 ? 0xFF1E8A6A : 0xFF2AA070);
                prevX = x;
                prevY = y;
            }
        }
    }

    /** A school of little far away fish swimming slowly to the right. */
    private static void school(Canvas c, Pix px, int seed, float t) {
        int col = 0xAA1E5A9A;
        float drift = (t * 6f + seed % 50) % 60f - 30f;
        for (int i = 0; i < 5; i++) {
            float x = drift + (i % 3) * 7 - i * 2, y = -(i * 5) % 17 - 20 + (float) Math.sin(t * 1.3f + i) * 1.5f;
            px.oval(c, x, y, 3.5f, 1.8f, col);
            px.poly(c, col, x - 3, y, x - 6, y - 2, x - 6, y + 2);
        }
    }

    // ------------------------------------------------------------------ farm pieces

    private static void treeLine(Canvas c, Pix px, int seed) {
        px.oval(c, 0, 4, 46, 10, 0xFF86C46C);
        for (int i = -3; i <= 3; i++) px.circle(c, i * 8, -3 - (seed >> (i + 4) & 3), 5, 0xFF4E9E4A);
    }

    private static void silo(Canvas c, Pix px, int seed) {
        px.box(c, -6, -34, 12, 34, 0xFFC9CFD8);
        px.rect(c, -4, -32, 2, 30, 0xFFE8ECF2);
        px.oval(c, 0, -34, 7, 5, Pix.OUTLINE);
        px.oval(c, 0, -34, 6, 4, 0xFFB04A3A);
        px.box(c, 9, -16, 14, 16, 0xFFC8473A);
    }

    private static void cowsFar(Canvas c, Pix px, int seed, float t) {
        for (int i = 0; i < 3; i++) {
            float x = i * 11f + (float) Math.sin(t * 0.2f + i + seed) * 2f;
            px.oval(c, x, -3, 4.5f, 2.5f, 0xFFFFFFFF);
            px.oval(c, x - 1, -3.5f, 1.6f, 1.2f, 0xFF3A2E2A);
            px.rect(c, x - 3, -1, 1, 2, 0xFF3A2E2A);
            px.rect(c, x + 2, -1, 1, 2, 0xFF3A2E2A);
            px.circle(c, x + 4.5f, -4, 1.6f, 0xFFFFFFFF);
        }
    }

    /** A small tractor working the field, going slowly to and fro. */
    private static void tractorFar(Canvas c, Pix px, int seed, float t) {
        float dx = (float) Math.sin(t * 0.25f + seed) * 10f;
        px.box(c, dx - 8, -9, 10, 6, 0xFF3FA05A);
        px.box(c, dx - 3, -14, 6, 5, 0xFF2F7A44);
        px.circle(c, dx + 6, -3, 4, Pix.OUTLINE);
        px.circle(c, dx + 6, -3, 2.6f, 0xFF3C4A63);
        px.circle(c, dx - 6, -3, 2.6f, Pix.OUTLINE);
        px.circle(c, dx - 6, -3, 1.6f, 0xFF3C4A63);
    }

    private static void crops(Canvas c, Pix px, int seed) {
        int[] cols = {0xFFE0C04A, 0xFF4FA83F, 0xFF9A6A3A, 0xFF8FD060};
        px.rect(c, 0, -8, 56, 8, cols[(seed >> 2) & 3]);
        for (int r = 0; r < 3; r++) px.rect(c, 0, -7 + r * 3, 56, 1, 0x55000000);
    }
}
