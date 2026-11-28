package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the far away landmarks (see Landmarks) with Pix. Colors are mixed toward the sky so they read as background.
 * Local coordinates: x to the right from the left edge, "up" is the height above the base line (the shapes are written
 * with y up and converted when drawn).
 */
final class LandmarkArt {
    static final int SKY = 0xFF4EC0CA;
    private static final int LIGHT = 0xFFFFE066;

    /** One reused painter: drawing runs on the UI thread only, so no object is made per frame. */
    private static final LandmarkArt SHARED = new LandmarkArt();
    private Canvas cv;
    private Pix px;
    private boolean night;

    private LandmarkArt() {
    }

    /** Draws landmark id with its left edge at x and its base on groundY, scaled by k. */
    static void draw(Canvas c, Pix px, int id, float x, float groundY, float k, boolean night) {
        if (id < 0 || id >= Landmarks.COUNT) return;
        c.save();
        c.translate(x, groundY);
        c.scale(k, k);
        LandmarkArt a = SHARED;
        a.cv = c;
        a.px = px;
        a.night = night;
        switch (id) {
            case Landmarks.EIFFEL_TOWER: a.eiffel(); break;
            case Landmarks.COLOSSEUM: a.colosseum(); break;
            case Landmarks.STATUE_OF_LIBERTY: a.liberty(); break;
            case Landmarks.NEW_YORK_SKYLINE: a.skyline(); break;
            case Landmarks.BIG_BEN: a.bigBen(); break;
            case Landmarks.PYRAMIDS: a.pyramids(); break;
            case Landmarks.SUGARLOAF: a.sugarloaf(); break;
            case Landmarks.LEANING_TOWER_PISA: a.pisa(); break;
            case Landmarks.SYDNEY_OPERA: a.sydney(); break;
            case Landmarks.TAJ_MAHAL: a.taj(); break;
            case Landmarks.GREAT_WALL: a.wall(); break;
            case Landmarks.MOUNT_FUJI: a.fuji(); break;
            case Landmarks.SAGRADA_FAMILIA: a.sagrada(); break;
            case Landmarks.ARC_DE_TRIOMPHE: a.arc(); break;
            case Landmarks.WINDMILLS_HOLLAND: a.windmills(); break;
            default: a.goldenGate(); break;
        }
        c.restore();
    }

    // helpers

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Far away color: 25 percent toward the sky, darker at night. */
    private int col(int rgb) {
        int f = mix(rgb, SKY, 0.25f);
        return night ? mix(f, 0xFF101830, 0.45f) : f;
    }

    private void fill(float x, float yb, float w, float h, int color) {
        px.rect(cv, x, -(yb + h), w, h, col(color));
    }

    private void box(float x, float yb, float w, float h, int color) {
        px.rect(cv, x - 1, -(yb + h) - 1, w + 2, h + 2, Pix.OUTLINE);
        px.rect(cv, x, -(yb + h), w, h, col(color));
    }

    private void ball(float cx, float cy, float r, int color) {
        px.circle(cv, cx, -cy, r + 1, Pix.OUTLINE);
        px.circle(cv, cx, -cy, r, col(color));
    }

    private void oval(float cx, float cy, float rx, float ry, int color) {
        px.oval(cv, cx, -cy, rx + 1, ry + 1, Pix.OUTLINE);
        px.oval(cv, cx, -cy, rx, ry, col(color));
    }

    private void line(float x1, float y1, float x2, float y2, float w, int color) {
        px.line(cv, x1, -y1, x2, -y2, w, col(color));
    }

    /** A thick line with a 1 px outline. */
    private void bar(float x1, float y1, float x2, float y2, float w, int color) {
        px.line(cv, x1, -y1, x2, -y2, w + 2, Pix.OUTLINE);
        px.line(cv, x1, -y1, x2, -y2, w, col(color));
    }

    private float[] flip(float[] p) {
        float[] q = new float[p.length];
        for (int i = 0; i < p.length; i += 2) {
            q[i] = p[i];
            q[i + 1] = -p[i + 1];
        }
        return q;
    }

    /** Filled polygon with a dark outline (points x, up). */
    private void poly(int color, float... p) {
        float[] q = flip(p);
        px.poly(cv, col(color), q);
        for (int i = 0; i < q.length; i += 2) {
            int j = (i + 2) % q.length;
            px.line(cv, q[i], q[i + 1], q[j], q[j + 1], 1, Pix.OUTLINE);
        }
    }

    private void polyFill(int color, float... p) {
        px.poly(cv, col(color), flip(p));
    }

    private float[] mirror(float[] p, float width) {
        float[] q = new float[p.length];
        for (int i = 0; i < p.length; i += 2) {
            q[i] = width - p[i];
            q[i + 1] = p[i + 1];
        }
        return q;
    }

    private void hill(float cx, float rx, float h, int color) {
        int n = 16;
        float[] p = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * i / n;
            p[i * 2] = cx + rx * (float) Math.cos(a);
            p[i * 2 + 1] = h * (float) Math.sin(a);
        }
        poly(color, p);
    }

    /** A small light, only visible at night. */
    private void lamp(float x, float yb) {
        if (night) px.rect(cv, x, -yb - 1, 1, 1, LIGHT);
    }

    private void lamp2(float x, float yb, float w, float h) {
        if (night) px.rect(cv, x, -(yb + h), w, h, LIGHT);
    }

    private static boolean lit(float x, float y) {
        return ((int) (x * 7 + y * 13)) % 3 != 0;
    }

    /** A window: yellow when lit at night, else the given color. */
    private void win(float x, float yb, float w, float h, int color) {
        if (night && lit(x, yb)) px.rect(cv, x, -(yb + h), w, h, LIGHT);
        else fill(x, yb, w, h, color);
    }

    /** A pyramid: base from x0 to x1, apex height h, with stone stripes and a shaded right side. */
    private void pyramid(float x0, float x1, float h, int color, int shade) {
        float ax = (x0 + x1) / 2;
        polyFill(shade, ax, 0, x1, 0, ax, h);
        polyFill(color, x0, 0, ax, 0, ax, h);
        polyFill(shade, ax, 0, x1, 0, ax, h);
        float[] o = {x0, 0, x1, 0, ax, h};
        float[] q = flip(o);
        for (int i = 0; i < q.length; i += 2) {
            int j = (i + 2) % q.length;
            px.line(cv, q[i], q[i + 1], q[j], q[j + 1], 1, Pix.OUTLINE);
        }
        px.line(cv, ax, -h, ax, 0, 1, col(mix(shade, 0xFF000000, 0.2f)));
        for (float y = 5; y < h - 2; y += 5) {
            float hw = (x1 - x0) / 2 * (1 - y / h);
            line(ax - hw + 1, y, ax + hw - 1, y, 1, mix(shade, 0xFF000000, 0.18f));
        }
    }

    // landmarks

    private void eiffel() {
        int iron = 0xFF8A6A48, dark = 0xFF5B4330;
        float[] leg = {3, 0, 10, 0, 19, 28, 14, 28};
        poly(iron, leg);
        poly(iron, mirror(leg, 50));
        for (float yy : new float[] {8, 16, 22}) {
            float xo = 3 + 11 * yy / 28, xi = 10 + 9 * yy / 28;
            line(xo, yy, xi, yy, 1, dark);
            line(50 - xo, yy, 50 - xi, yy, 1, dark);
        }
        for (int i = 0; i <= 12; i++) {
            double a = Math.PI * i / 12;
            if (i > 0) {
                double b = Math.PI * (i - 1) / 12;
                bar((float) (25 - 14 * Math.cos(b)), (float) (14 * Math.sin(b)) + 1,
                        (float) (25 - 14 * Math.cos(a)), (float) (14 * Math.sin(a)) + 1, 1.5f, dark);
            }
        }
        box(11, 28, 28, 3, iron);
        poly(iron, 14, 31, 36, 31, 30, 60, 20, 60);
        line(15, 32, 29, 59, 1, dark);
        line(35, 32, 21, 59, 1, dark);
        line(17, 45, 33, 45, 1, dark);
        line(17, 38, 33, 38, 1, dark);
        box(17, 60, 16, 3, iron);
        poly(iron, 20, 63, 30, 63, 27, 80, 23, 80);
        line(21, 64, 28, 79, 1, dark);
        line(29, 64, 22, 79, 1, dark);
        box(21, 80, 8, 2, iron);
        poly(iron, 23, 82, 27, 82, 25, 90);
        for (float lx : new float[] {13, 19, 25, 31, 37}) lamp(lx, 31);
        lamp(21, 63);
        lamp(29, 63);
        lamp(25, 90);
    }

    private static final float[] COL_TOP = {54, 44, 62, 32, 70, 34, 80, 20, 90, 16};

    private static float colTop(float x) {
        if (x <= COL_TOP[0]) return 44;
        for (int i = 0; i + 3 < COL_TOP.length; i += 2) {
            if (x <= COL_TOP[i + 2]) {
                float t = (x - COL_TOP[i]) / (COL_TOP[i + 2] - COL_TOP[i]);
                return COL_TOP[i + 1] + (COL_TOP[i + 3] - COL_TOP[i + 1]) * t;
            }
        }
        return 16;
    }

    private void colosseum() {
        int stone = 0xFFD8B27A, dark = 0xFF6B4E30;
        poly(stone, 0, 0, 90, 0, 90, 16, 80, 20, 70, 34, 62, 32, 54, 44, 0, 44);
        int[] tierY = {3, 17, 31};
        int[] tierH = {10, 10, 8};
        for (int t = 0; t < 3; t++) {
            for (float x = 3; x + 4 <= 88; x += 7) {
                if (tierY[t] + tierH[t] > colTop(x + 4) - 2) continue;
                fill(x, tierY[t], 4, tierH[t] - 2, dark);
                oval(x + 2, tierY[t] + tierH[t] - 2, 2, 2, dark);
                if (night && lit(x, tierY[t])) lamp2(x + 1, tierY[t] + 1, 2, 3);
            }
            if (t < 2) line(1, tierY[t] + tierH[t] + 2, 53, tierY[t] + tierH[t] + 2, 1, 0xFFA88652);
        }
        for (float x = 55; x < 88; x += 7) {
            float top = colTop(x + 2) - 3;
            if (top > 6) line(x, 2, x, Math.min(top, 14), 1, 0xFFA88652);
        }
    }

    private void liberty() {
        int stone = 0xFFB8B0A0, green = 0xFF5FB59A, dg = 0xFF3F8F78;
        box(9, 0, 22, 5, stone);
        box(13, 5, 14, 16, stone);
        box(11, 21, 18, 3, stone);
        line(16, 8, 16, 18, 1, 0xFF8F8878);
        line(24, 8, 24, 18, 1, 0xFF8F8878);
        poly(green, 15, 24, 25, 24, 24, 52, 16, 52);
        line(18, 26, 18, 50, 1, dg);
        line(22, 26, 22, 48, 1, dg);
        bar(16, 47, 13, 44, 2, green);
        box(8, 40, 6, 9, green);
        line(9, 46, 13, 46, 1, dg);
        bar(24, 50, 29, 66, 3, green);
        box(27, 66, 4, 2, 0xFF8A7050);
        polyFill(0xFFFFD84A, 27, 68, 31, 68, 29, 76);
        if (night) {
            px.circle(cv, 29, -72, 3, 0x66FFE066);
            px.circle(cv, 29, -72, 1.5f, LIGHT);
        }
        ball(20, 57, 4, green);
        for (int a = 30; a <= 150; a += 30) {
            double r = Math.toRadians(a);
            bar(20 + 3 * (float) Math.cos(r), 57 + 3 * (float) Math.sin(r), 20 + 8 * (float) Math.cos(r), 57 + 8 * (float) Math.sin(r), 1, green);
        }
    }

    private void skyline() {
        int[][] b = {{0, 10, 26, 0xFF8D9AA8}, {9, 9, 34, 0xFF7E8CA0}, {17, 10, 22, 0xFF9AA6B4}, {26, 8, 40, 0xFF7A8798},
            {58, 10, 30, 0xFF8D9AA8}, {66, 9, 44, 0xFF7E8CA0}, {74, 12, 28, 0xFF9AA6B4}, {85, 8, 38, 0xFF7A8798},
            {92, 8, 24, 0xFF8D9AA8}};
        for (int[] s : b) {
            box(s[0], 0, s[1], s[2], s[3]);
            for (int yy = 3; yy < s[2] - 2; yy += 4) for (int xx = s[0] + 2; xx < s[0] + s[1] - 1; xx += 3) win(xx, yy, 1, 2, 0xFFD7ECF5);
        }
        box(35, 0, 22, 36, 0xFFB8A58A);
        box(38, 36, 16, 12, 0xFFB8A58A);
        box(41, 48, 10, 10, 0xFFB8A58A);
        poly(0xFFC9B79A, 43, 58, 49, 58, 46, 70);
        poly(0xFFC9B79A, 44, 58, 48, 58, 46, 64);
        for (int yy = 3; yy < 34; yy += 4) for (int xx = 37; xx < 55; xx += 3) win(xx, yy, 1, 2, 0xFFFFF0C0);
        for (int yy = 38; yy < 56; yy += 4) for (int xx = 40; xx < 52; xx += 3) win(xx, yy, 1, 2, 0xFFFFF0C0);
        lamp(46, 70);
        box(14, 22, 2, 5, 0xFF8D9AA8);
        box(28, 40, 2, 6, 0xFF7A8798);
    }

    private void bigBen() {
        int stone = 0xFFD6B26E, dark = 0xFF6B4E30;
        box(0, 0, 15, 16, 0xFFC9A55F);
        box(29, 0, 15, 12, 0xFFC9A55F);
        for (float x = 2; x < 13; x += 4) win(x, 4, 2, 5, 0xFF6B4E30);
        for (float x = 31; x < 42; x += 4) win(x, 3, 2, 4, 0xFF6B4E30);
        poly(0xFF5A7A8A, 0, 16, 15, 16, 7, 22);
        box(14, 0, 16, 40, stone);
        fill(17, 8, 2, 7, dark);
        fill(25, 8, 2, 7, dark);
        fill(17, 22, 2, 7, dark);
        fill(25, 22, 2, 7, dark);
        lamp2(17, 22, 2, 7);
        lamp2(25, 22, 2, 7);
        box(13, 40, 18, 18, stone);
        ball(22, 49, 6, night ? 0xFFFFE890 : 0xFFFFFFFF);
        px.line(cv, 22, -49, 22, -53.5f, 1, Pix.OUTLINE);
        px.line(cv, 22, -49, 25, -47.5f, 1, Pix.OUTLINE);
        box(14, 58, 16, 8, stone);
        fill(17, 59, 2, 6, dark);
        fill(25, 59, 2, 6, dark);
        poly(0xFF5A7A8A, 13, 66, 31, 66, 22, 80);
        lamp(22, 80);
    }

    private void pyramids() {
        int sand = 0xFFE3C57E, shade = 0xFFC9A55F;
        pyramid(30, 94, 50, sand, shade);
        pyramid(0, 44, 34, sand, shade);
        box(88, 0, 16, 6, shade);
        box(101, 0, 7, 3, shade);
        box(99, 6, 5, 7, sand);
        fill(99, 6, 1, 7, 0xFF3F6FA0);
        fill(103, 6, 1, 7, 0xFF3F6FA0);
        fill(101, 9, 1, 1, 0xFF2B1D1A);
        lamp(102, 10);
        lamp(47, 3);
    }

    /** Sugarloaf Mountain: the tall round rock, the small hill beside it and the cable car line between them. */
    private void sugarloaf() {
        int rock = 0xFF7F8C8D, green = 0xFF4FAE5A;
        hill(11, 11, 34, green);
        hill(34, 14, 70, rock);
        poly(0xFF5FA86A, 22, 0, 46, 0, 45, 18, 40, 30, 30, 26, 24, 12);
        ball(14, 30, 2.5f, 0xFF3E8E48);
        ball(7, 26, 2f, 0xFF3E8E48);
        line(12, 34, 33, 69, 1, 0xFF2B1D1A);
        box(21, 47, 4, 3, 0xFFE8503A);
        box(0, 0, 50, 3, 0xFF2FA6D8);
        lamp(12, 34);
        lamp(34, 69);
        lamp(23, 48);
    }

    private void pisa() {
        int stone = 0xFFEDE4D0, dark = 0xFF8F8470;
        box(27, 0, 13, 14, 0xFFE0D5BC);
        for (float x = 29; x < 39; x += 3) fill(x, 2, 1, 7, dark);
        poly(0xFFB5523B, 26, 14, 41, 14, 38, 18, 29, 18);
        for (int i = 0; i < 6; i++) {
            float x = 10 + i * 1.5f;
            box(x, i * 8, 13, 8, stone);
            for (int j = 0; j < 4; j++) fill(x + 2 + j * 3, i * 8 + 2, 1, 4, dark);
            lamp2(x + 3, i * 8 + 3, 1, 2);
        }
        float bx = 10 + 9;
        box(bx + 2, 48, 9, 8, stone);
        fill(bx + 4, 50, 1, 4, dark);
        fill(bx + 7, 50, 1, 4, dark);
        box(bx + 3, 56, 7, 4, 0xFFB5523B);
        lamp(bx + 6, 53);
    }

    private void shell(float x0, float w, float h, boolean flipX, float base) {
        int n = 8;
        float[] p = new float[(n + 2) * 2];
        for (int j = 0; j <= n; j++) {
            float t = j / (float) n;
            float xx = x0 + w * t;
            p[j * 2] = flipX ? 2 * x0 - xx : xx;
            p[j * 2 + 1] = base + h * (1 - (1 - t) * (1 - t));
        }
        float xb = x0 + w * 0.82f;
        p[(n + 1) * 2] = flipX ? 2 * x0 - xb : xb;
        p[(n + 1) * 2 + 1] = base;
        poly(0xFFF6F2EA, p);
        float tipx = p[n * 2], tipy = p[n * 2 + 1];
        line(x0 + (flipX ? -w * 0.2f : w * 0.2f), base + 1, tipx, tipy - 1, 1, 0xFFC8D4E0);
        line(x0 + (flipX ? -w * 0.5f : w * 0.5f), base + 1, tipx, tipy - 1, 1, 0xFFC8D4E0);
    }

    private void sydney() {
        fill(0, 0, 90, 4, 0xFF3A88C8);
        line(3, 2, 20, 2, 1, 0xFF9CD0F0);
        line(70, 1, 86, 1, 1, 0xFF9CD0F0);
        box(10, 3, 72, 5, 0xFFB8A890);
        shell(14, 18, 30, false, 8);
        shell(24, 16, 24, false, 8);
        shell(33, 14, 17, false, 8);
        shell(76, 18, 30, true, 8);
        shell(66, 16, 24, true, 8);
        shell(57, 14, 17, true, 8);
        for (float x = 14; x < 78; x += 6) lamp(x, 5);
    }

    private void taj() {
        int marble = 0xFFF4EEDC, shade = 0xFFD8D0B8, door = 0xFF4A5A78;
        box(0, 0, 80, 6, 0xFFE0D6BC);
        box(22, 6, 36, 24, marble);
        fill(36, 7, 8, 16, door);
        oval(40, 23, 4, 4, door);
        fill(26, 12, 5, 9, shade);
        fill(49, 12, 5, 9, shade);
        lamp2(37, 8, 6, 10);
        box(32, 30, 16, 6, marble);
        oval(40, 40, 9, 10, marble);
        line(40, 36, 40, 50, 1, shade);
        bar(40, 50, 40, 58, 1, 0xFFE0B040);
        ball(40, 58, 1, 0xFFE0B040);
        for (float cx : new float[] {26, 54}) {
            box(cx - 2, 30, 4, 4, marble);
            oval(cx, 36, 3, 3.5f, marble);
        }
        for (float x : new float[] {3, 73}) {
            box(x, 6, 4, 34, marble);
            fill(x, 16, 4, 1, shade);
            fill(x, 26, 4, 1, shade);
            oval(x + 2, 42, 3, 3, marble);
            lamp(x + 2, 22);
        }
        box(12, 6, 3, 8, marble);
        box(65, 6, 3, 8, marble);
    }

    private void wall() {
        float[] ridge = {0, 14, 20, 26, 40, 16, 60, 30, 80, 18, 100, 24};
        float[] top = new float[ridge.length + 4];
        top[0] = 0;
        top[1] = 0;
        System.arraycopy(ridge, 0, top, 2, ridge.length);
        top[ridge.length + 2] = 100;
        top[ridge.length + 3] = 0;
        poly(0xFF5E9E55, top);
        polyFill(0xFF4F8A48, 0, 0, 100, 0, 100, 8, 70, 6, 40, 8, 0, 6);
        for (int i = 0; i + 3 < ridge.length; i += 2) bar(ridge[i], ridge[i + 1] + 1, ridge[i + 2], ridge[i + 3] + 1, 3, 0xFFC9B79A);
        for (int i = 2; i < ridge.length; i += 2) {
            if (i == 2 || i == 6 || i == 10) {
                box(ridge[i] - 3, ridge[i + 1] - 1, 7, 8, 0xFFC9B79A);
                fill(ridge[i] - 3, ridge[i + 1] + 7, 2, 2, 0xFFC9B79A);
                fill(ridge[i] + 2, ridge[i + 1] + 7, 2, 2, 0xFFC9B79A);
                fill(ridge[i] - 1, ridge[i + 1] + 3, 3, 3, 0xFF5B4A3A);
                lamp(ridge[i], ridge[i + 1] + 4);
            }
        }
    }

    private void fuji() {
        poly(0xFF6B7FB8, 0, 0, 80, 0, 46, 48, 34, 48);
        polyFill(0xFF566A9E, 80, 0, 46, 48, 52, 24, 62, 0);
        float[] cap = {24.1f, 34, 34, 48, 46, 48, 55.9f, 34, 51, 37, 47, 32, 42, 36, 37, 31, 32, 37, 28, 33};
        poly(0xFFFFFFFF, cap);
        polyFill(0xFFDDE6F4, 55.9f, 34, 47, 48, 46, 48, 47, 32);
        polyFill(0xFF4F8A48, 0, 0, 12, 0, 8, 5, 0, 7);
        polyFill(0xFF4F8A48, 80, 0, 66, 0, 70, 5, 80, 7);
        lamp(40, 50);
    }

    private void sagrada() {
        int stone = 0xFFC9A66B, dark = 0xFF6B4E30, tip = 0xFFE0C080;
        box(0, 0, 70, 32, 0xFFB8965C);
        for (float x = 4; x < 66; x += 9) {
            fill(x, 4, 4, 14, dark);
            oval(x + 2, 18, 2, 2, dark);
            win(x + 1, 22, 2, 4, 0xFF6B4E30);
        }
        float[] xs = {3, 12, 21, 30, 38, 47, 56, 63};
        int[] hs = {52, 62, 72, 88, 84, 70, 60, 50};
        for (int i = 0; i < xs.length; i++) {
            float w = 6;
            float x = xs[i];
            int h = hs[i];
            box(x, 0, w, h - 10, stone);
            for (float yy = 8; yy < h - 14; yy += 7) win(x + 2, yy, 2, 4, 0xFF6B4E30);
            poly(stone, x - 1, h - 10, x + w + 1, h - 10, x + w / 2, h - 2);
            ball(x + w / 2, h - 1, 1.5f, tip);
            lamp(x + w / 2, h + 1);
        }
        fill(0, 30, 70, 2, 0xFFA07840);
    }

    private void arc() {
        int stone = 0xFFD9C9A0, dark = 0xFF3A3340, shade = 0xFFB8A880;
        box(2, 0, 52, 46, stone);
        box(0, 46, 56, 8, stone);
        fill(18, 0, 20, 30, dark);
        oval(28, 30, 10, 10, dark);
        fill(18, 0, 20, 30, dark);
        fill(5, 14, 9, 22, shade);
        fill(42, 14, 9, 22, shade);
        line(2, 41, 54, 41, 1, shade);
        line(1, 47, 55, 47, 1, shade);
        for (float x = 4; x < 52; x += 7) fill(x, 49, 3, 3, dark);
        fill(21, 0, 14, 3, 0xFFE05050);
        lamp2(21, 6, 14, 1);
        lamp(28, 40);
    }

    private void blade(float hx, float hy, double ang, float len) {
        float ex = hx + len * (float) Math.cos(ang), ey = hy + len * (float) Math.sin(ang);
        px.line(cv, hx, -hy, ex, -ey, 4, Pix.OUTLINE);
        px.line(cv, hx, -hy, ex, -ey, 2, col(0xFFEFE2C0));
        float sx = hx + len * 0.2f * (float) Math.cos(ang), sy = hy + len * 0.2f * (float) Math.sin(ang);
        px.line(cv, sx, -sy, ex, -ey, 1, col(0xFF8A6A48));
    }

    private void mill(float x, float w, float h, float hubUp, float len, double rot) {
        float top = w * 0.6f;
        float ins = (w - top) / 2;
        poly(0xFFB5523B, x, 0, x + w, 0, x + w - ins, h, x + ins, h);
        fill(x + w / 2 - 2, 0, 4, 6, 0xFF5B3A2A);
        win(x + w / 2 - 1, h * 0.5f, 2, 3, 0xFFF4E4B0);
        poly(0xFFF4EEDC, x + ins - 1, h, x + w - ins + 1, h, x + w / 2, h + 5);
        for (int i = 0; i < 4; i++) blade(x + w / 2, hubUp, rot + i * Math.PI / 2, len);
        ball(x + w / 2, hubUp, 1.5f, 0xFF5B3A2A);
    }

    private void windmills() {
        fill(0, 0, 90, 3, 0xFF5BAE55);
        mill(5, 18, 30, 32, 22, Math.toRadians(20));
        mill(52, 14, 24, 26, 18, Math.toRadians(65));
        int[] tulips = {0xFFE04848, 0xFFFFD84A, 0xFFE878B0, 0xFFFFFFFF};
        for (int i = 0; i < 24; i++) fill(i * 4 + 1, 1 + (i % 2), 2, 2, tulips[i % 4]);
        mill(76, 10, 16, 18, 12, Math.toRadians(35));
    }

    private float cable(float x) {
        if (x < 31.5f) return 16 + 41 * (float) Math.pow(x / 31.5f, 1.8);
        if (x < 83.5f) {
            float u = (x - 31.5f) / 52;
            return 20 + 37 * (2 * u - 1) * (2 * u - 1);
        }
        float u = (x - 83.5f) / 28.5f;
        return 16 + 41 * (float) Math.pow(1 - u, 1.8);
    }

    private void goldenGate() {
        int red = 0xFFD9532C, dark = 0xFF9C3A1E;
        fill(0, 0, 112, 5, 0xFF3A88C8);
        line(4, 2, 20, 2, 1, 0xFF9CD0F0);
        line(90, 1, 108, 1, 1, 0xFF9CD0F0);
        box(0, 12, 112, 3, 0xFFB0B0B8);
        for (float x = 0; x < 112; x += 4) {
            float y = cable(x);
            if (x > 24 && x < 90 && (x < 37 || x > 77)) continue;
            line(x, 15, x, y, 1, red);
        }
        for (float tx : new float[] {26, 78}) {
            box(tx, 5, 3, 53, red);
            box(tx + 8, 5, 3, 53, red);
            box(tx, 20, 11, 2, red);
            box(tx, 34, 11, 2, red);
            box(tx, 48, 11, 2, red);
            box(tx - 1, 58, 13, 3, red);
            line(tx + 3, 22, tx + 8, 34, 1, dark);
            line(tx + 8, 22, tx + 3, 34, 1, dark);
            lamp(tx + 5, 61);
            box(tx - 2, 0, 15, 5, 0xFF9A9AA0);
        }
        float px0 = 0, py0 = cable(0);
        for (float x = 1; x <= 112; x += 1) {
            float y = cable(x);
            line(px0, py0, x, y, 1.5f, red);
            px0 = x;
            py0 = y;
        }
        for (float x = 4; x < 112; x += 8) lamp(x, 16);
    }
}
