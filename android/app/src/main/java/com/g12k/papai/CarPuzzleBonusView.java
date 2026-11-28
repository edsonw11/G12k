package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the garage (tool wall, shelf, tire stack, the lift), the vehicle as a faint shadow with glowing spots, the loose pieces
 * on the floor, the boy with his wrench who cheers when a piece fits, and the finale: the color comes, the horn, the boy jumps
 * in and the vehicle drives off. All vehicles are clean cartoon vector shapes: thick dark outline, flat colors, one soft shade.
 * Vehicle coordinates are local: x from the left end, y from the ground (negative is up), see CarPuzzleBonus.PARTS.
 */
final class CarPuzzleBonusView implements BonusView {
    private static final int GHOST = 0xFFD3DCE6, GHOST_OL = 0xFF9AA7B8, GLOW = 0xFFFFF0A0, GLOW_OL = 0xFFE0A020;
    private static final int WALL = 0xFFE4E9EF, WALL_LINE = 0xFFD2D9E3, BASE = 0xFF9AA8B8;
    private static final int FLOOR = 0xFFBCC4CE, FLOOR_LINE = 0xFFAAB3BF;
    private static final int TIRE = 0xFF3A3A44, HUB = 0xFFC9CED6, GLASS = 0xFFBFE6FF, DARK = 0xFF4A4A56, METAL = 0xFFC9CED6;
    private static final int WOOD = 0xFFC98B4F, WOOD_SH = 0xFF8E5A2A, YELLOW = 0xFFFFD84A, WHITE = 0xFFFFFFFF;

    private final BoyArt.Look look = new BoyArt.Look();
    private Canvas c;
    private Pix px;
    // the current tone: 1 is full color, less is the faint shadow; glow paints the shape of a spot
    private float tone = 1;
    private boolean glow;
    private int ol = Pix.OUTLINE;
    private int bodyColor;
    private float spin, now;
    private boolean lit;

    private static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0xFF000000;
        for (int sh = 0; sh <= 16; sh += 8) {
            int ca = (a >> sh) & 0xFF, cb = (b >> sh) & 0xFF;
            r |= ((int) (ca + (cb - ca) * t) & 0xFF) << sh;
        }
        return r;
    }

    private void tone(float t, boolean g) {
        tone = t;
        glow = g;
        ol = g ? GLOW_OL : mix(GHOST_OL, Pix.OUTLINE, t);
    }

    /** A real color seen through the current tone. */
    private int tc(int real) {
        if (glow) return mix(real, GLOW, 0.78f);
        if (tone >= 1) return real;
        return mix(mix(real, GHOST, 0.85f), real, tone);
    }

    private int body() {
        return tc(bodyColor);
    }

    private int shade() {
        return tc(mix(bodyColor, 0xFF000000, 0.22f));
    }

    private int hi() {
        return tc(mix(bodyColor, WHITE, 0.38f));
    }

    // ------------------------------------------------------------------------------------------------ shape helpers

    private void rb(float x, float y, float w, float h, float r, int fill) {
        px.round(c, x - 1, y - 1, w + 2, h + 2, r + 1, ol);
        px.round(c, x, y, w, h, r, fill);
    }

    private void ball(float cx, float cy, float r, int fill) {
        px.circle(c, cx, cy, r + 1, ol);
        px.circle(c, cx, cy, r, fill);
    }

    /** A polygon with a 1 pixel outline (the same shape shifted around), then the fill. */
    private void pl(int fill, float... p) {
        for (int k = 0; k < 4; k++) px.poly(c, ol, shift(p, k == 0 ? -1 : k == 1 ? 1 : 0, k == 2 ? -1 : k == 3 ? 1 : 0));
        px.poly(c, fill, p);
    }

    private static float[] shift(float[] p, float dx, float dy) {
        float[] o = new float[p.length];
        for (int i = 0; i < p.length; i += 2) {
            o[i] = p[i] + dx;
            o[i + 1] = p[i + 1] + dy;
        }
        return o;
    }

    private void rect(float x, float y, float w, float h, int color) {
        px.rect(c, x, y, w, h, color);
    }

    /** The points of a half ellipse sitting on baseY (flat bottom), from the left end to the right end. */
    private static float[] dome(float cx, float baseY, float rx, float ry) {
        int n = 14;
        float[] p = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * (1 - i / (double) n);
            p[i * 2] = cx + (float) Math.cos(a) * rx;
            p[i * 2 + 1] = baseY - (float) Math.sin(a) * ry;
        }
        return p;
    }

    private void wheel(float cx, float cy, float r) {
        ball(cx, cy, r, tc(TIRE));
        px.circle(c, cx, cy, r * 0.6f, tc(HUB));
        px.circle(c, cx, cy, r * 0.52f, tc(mix(HUB, WHITE, 0.5f)));
        for (int k = 0; k < 3; k++) {
            double a = spin + k * Math.PI / 3;
            px.line(c, cx - (float) Math.cos(a) * r * 0.5f, cy - (float) Math.sin(a) * r * 0.5f, cx + (float) Math.cos(a) * r * 0.5f, cy + (float) Math.sin(a) * r * 0.5f, 1.2f, tc(0xFF8C93A0));
        }
        px.circle(c, cx, cy, r * 0.17f, tc(TIRE));
        px.circle(c, cx - r * 0.45f, cy - r * 0.5f, r * 0.12f, tc(0xFF6A6A78));
    }

    private void arch(float cx, float cy, float r) {
        ball(cx, cy, r + 2.5f, tc(0xFF565664));
    }

    private void light(float cx, float cy, float r) {
        ball(cx, cy, r, tc(lit ? WHITE : 0xFFFFE680));
        px.circle(c, cx, cy, r * 0.55f, tc(lit ? 0xFFFFF3B0 : WHITE));
        if (lit) {
            px.poly(c, 0x55FFF3B0, cx, cy - r * 0.7f, cx + 36, cy - 13, cx + 36, cy + 11, cx, cy + r * 0.7f);
        }
    }

    private void steer(float cx, float cy, float r) {
        ball(cx, cy, r, tc(0xFF8FA3B8));
        px.circle(c, cx, cy, r - 0.8f, tc(DARK));
        px.circle(c, cx, cy, r - 2.6f, tc(0xFF8FA3B8));
        px.line(c, cx - r + 1, cy, cx + r - 1, cy, 1.4f, tc(DARK));
        px.line(c, cx, cy, cx, cy + r - 1, 1.4f, tc(DARK));
        px.circle(c, cx, cy, 1.8f, tc(0xFFE8E8E8));
    }

    private void glassRect(float x, float y, float w, float h) {
        rect(x, y, w, h, tc(GLASS));
        rect(x + 1.5f, y + 1.5f, Math.max(1, w * 0.18f), Math.max(1, h - 3), tc(WHITE));
    }

    private void door(float cx, float cy, float hw, float hh, int kind) {
        rb(cx - hw, cy - hh, hw * 2, hh * 2, 4, body());
        rect(cx - hw + 1, cy + hh - 5, hw * 2 - 2, 4, shade());
        rect(cx - hw + 1.5f, cy - hh + 1, hw * 2 - 3, 2, hi());
        if (kind == CarPuzzleBonus.K_BUS) {
            for (int s = 0; s < 2; s++) {
                glassRect(cx - hw + 3 + s * (hw - 1), cy - hh + 4, hw - 5, hh * 2 - 12);
            }
            rect(cx - 0.5f, cy - hh + 3, 1, hh * 2 - 8, ol);
        } else {
            glassRect(cx - hw + 3, cy - hh + 3.5f, hw * 2 - 6, hh * 0.78f);
            rb(cx + hw - 8, cy + 1, 5, 2, 1, tc(METAL));
            if (kind == CarPuzzleBonus.K_FIRE) {
                rect(cx - hw + 2, cy + hh * 0.35f, hw * 2 - 4, 2, tc(WHITE));
                px.circle(c, cx, cy + 2, 2.5f, tc(YELLOW));
            }
        }
    }

    private void roof(int kind, float cx, float cy, float hw, float hh) {
        switch (kind) {
            case CarPuzzleBonus.K_CAR: {
                float base = cy + hh;
                float[] outer = dome(cx, base, hw, hh * 2);
                pl(body(), outer);
                float[] in = dome(cx, base - 1, hw - 4.5f, hh * 2 - 4.5f);
                px.poly(c, tc(GLASS), in);
                px.poly(c, 0x66FFFFFF, cx - hw + 7, base - 2, cx - hw + 11, base - 13, cx - 11, base - 20, cx - 11, base - 2);
                rect(cx - 1.5f, base - hh * 2 + 4, 3, hh * 2 - 3, body());
                rect(cx - hw + 2, base - 2, hw * 2 - 4, 1.5f, shade());
                break;
            }
            case CarPuzzleBonus.K_JEEP: {
                float ty = cy - hh, by = cy + hh;
                pl(tc(0xFF3A4150), cx - hw, ty, cx - 1, ty, cx + hw, by, cx + 1, by);
                px.poly(c, tc(GLASS), cx - hw + 3.5f, ty + 3, cx - 4.5f, ty + 3, cx + hw - 4, by - 2.5f, cx + 4, by - 2.5f);
                px.poly(c, 0x66FFFFFF, cx - hw + 5.5f, ty + 3, cx - hw + 8, ty + 3, cx - 1, by - 2.5f, cx - 3.5f, by - 2.5f);
                break;
            }
            case CarPuzzleBonus.K_RACE: {
                float base = cy + hh;
                pl(tc(GLASS), dome(cx, base, hw, hh * 2));
                px.poly(c, 0x77FFFFFF, cx - hw * 0.7f, base - 2, cx - hw * 0.45f, base - hh * 1.2f, cx - hw * 0.2f, base - hh * 1.6f, cx - hw * 0.2f, base - 2);
                rect(cx - hw + 1, base - 1.5f, hw * 2 - 2, 2, body());
                break;
            }
            case CarPuzzleBonus.K_ICE: {
                float w = hw * 2, x0 = cx - hw, top = cy - hh;
                int stripes = 7;
                float sw = w / stripes;
                rb(x0, top, w, hh * 1.2f, 2, tc(WHITE));
                for (int s = 0; s < stripes; s += 2) rect(x0 + s * sw, top, sw, hh * 1.2f, body());
                for (int s = 0; s < stripes; s++) ball(x0 + s * sw + sw / 2, top + hh * 1.2f, sw / 2 - 0.2f, s % 2 == 0 ? body() : tc(WHITE));
                for (int s = 0; s < stripes; s++) {
                    rect(x0 + s * sw + 0.5f, top, sw - 1, hh * 1.2f - 0.5f, s % 2 == 0 ? body() : tc(WHITE));
                    px.circle(c, x0 + s * sw + sw / 2, top + hh * 1.2f, sw / 2 - 0.5f, s % 2 == 0 ? body() : tc(WHITE));
                }
                break;
            }
            default: {
                // tractor cab: glass between two pillars and a roof slab
                float x0 = cx - hw, top = cy - hh, w = hw * 2, h = hh * 2;
                rb(x0, top, w, h, 2, tc(GLASS));
                rect(x0 + 3, top + 7, 5, h - 10, tc(WHITE));
                rb(x0 - 1, top, 4, h, 1, tc(0xFF3A4150));
                rb(x0 + w - 3, top, 4, h, 1, tc(0xFF3A4150));
                rb(x0 - 3, top - 3, w + 6, 6, 3, body());
                rect(x0 - 2, top + 1, w + 4, 1.5f, hi());
                break;
            }
        }
    }

    private void special(int kind, float cx, float cy, float hw, float hh) {
        switch (kind) {
            case CarPuzzleBonus.K_PICKUP: {
                rb(cx - hw, cy - hh, hw * 2, hh * 2, 2, tc(WOOD));
                rect(cx - hw + 1, cy - 2, hw * 2 - 2, 2, tc(WOOD_SH));
                rect(cx - hw + 1, cy + hh - 4, hw * 2 - 2, 2, tc(WOOD_SH));
                rect(cx - 1, cy - hh + 1, 2, hh * 2 - 2, tc(WOOD_SH));
                px.line(c, cx - hw + 2, cy - hh + 2, cx - 2, cy - 2, 1.2f, tc(WOOD_SH));
                px.line(c, cx + 2, cy + 1, cx + hw - 2, cy + hh - 2, 1.2f, tc(WOOD_SH));
                break;
            }
            case CarPuzzleBonus.K_JEEP: {
                ball(cx, cy, hw - 0.5f, tc(TIRE));
                px.circle(c, cx, cy, hw * 0.55f, body());
                px.circle(c, cx, cy, hw * 0.25f, hi());
                px.circle(c, cx - hw * 0.4f, cy - hw * 0.5f, 1.2f, tc(0xFF6A6A78));
                break;
            }
            case CarPuzzleBonus.K_RACE: {
                float top = cy - hh;
                rb(cx - 6, top + 6, 3, hh * 2 + 4, 1, tc(DARK));
                rb(cx + 4, top + 6, 3, hh * 2 + 4, 1, tc(DARK));
                rb(cx - hw, top, hw * 2, 6, 2, body());
                rect(cx - hw + 1, top + 1, hw * 2 - 2, 1.5f, hi());
                rb(cx - hw - 1, top - 2, 3, 10, 1, shade());
                rb(cx + hw - 2, top - 2, 3, 10, 1, shade());
                break;
            }
            case CarPuzzleBonus.K_BUS: {
                rb(cx - hw + 3, cy + hh - 1, 3, 3, 1, tc(DARK));
                rb(cx + hw - 6, cy + hh - 1, 3, 3, 1, tc(DARK));
                rb(cx - hw, cy - hh, hw * 2, hh * 2, 3, tc(YELLOW));
                rect(cx - hw + 2, cy - hh + 1.5f, hw * 2 - 4, 1.5f, tc(WHITE));
                if (tone >= 1 && !glow) px.text(c, "BUS", cx, cy - 3, 1, tc(0xFF2B1D1A));
                break;
            }
            case CarPuzzleBonus.K_FIRE: {
                rb(cx - 6, cy + 2, 12, 6, 2, tc(METAL));
                ball(cx, cy, 6, tc(lit ? 0xFF4A8FE0 : 0xFFFF5A4A));
                px.circle(c, cx - 2, cy - 2, 2, tc(WHITE));
                if (lit) for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3 + now * 6;
                    px.line(c, cx + (float) Math.cos(a) * 9, cy + (float) Math.sin(a) * 9, cx + (float) Math.cos(a) * 14, cy + (float) Math.sin(a) * 14, 1.6f, 0xFFFFF3B0);
                }
                break;
            }
            case CarPuzzleBonus.K_ICE: {
                // a cone with two scoops and a cherry, tip down onto the roof
                pl(tc(0xFFE8B070), cx - 8, cy + 1, cx + 8, cy + 1, cx, cy + hh);
                px.line(c, cx - 5, cy + 3, cx + 2, cy + hh - 3, 1, tc(0xFFB07838));
                px.line(c, cx + 5, cy + 3, cx - 2, cy + hh - 3, 1, tc(0xFFB07838));
                px.line(c, cx - 7, cy + 5, cx + 7, cy + 5, 1, tc(0xFFB07838));
                ball(cx, cy - 4, 8.5f, tc(0xFFFF9EB5));
                ball(cx, cy - 12, 6.5f, tc(0xFFFFF3C0));
                px.circle(c, cx - 3, cy - 6, 2, tc(0xFFFFC4D2));
                ball(cx, cy - 18, 2.2f, tc(0xFFE0463C));
                break;
            }
            default: {
                // tractor exhaust pipe
                rb(cx - 2.5f, cy - hh + 2, 5, hh * 2 - 2, 1, tc(DARK));
                rb(cx - 4, cy - hh - 1, 8, 4, 1, tc(0xFF6A6A78));
                if (tone >= 1 && !glow) for (int k = 0; k < 3; k++) {
                    float t = (now * 0.9f + k / 3f) % 1f;
                    px.circle(c, cx + t * 7, cy - hh - 4 - t * 14, 2 + t * 3, mix(0xCCFFFFFF, 0x00FFFFFF, t));
                }
                break;
            }
        }
    }

    private void ladder(float cx, float cy, float hw, float hh) {
        rb(cx - hw + 3, cy + hh - 3, 4, 3, 1, tc(DARK));
        rb(cx + hw - 7, cy + hh - 3, 4, 3, 1, tc(DARK));
        rb(cx - hw, cy - 5, hw * 2, 3, 1, tc(METAL));
        rb(cx - hw, cy + 2, hw * 2, 3, 1, tc(METAL));
        for (float x = cx - hw + 5; x < cx + hw - 2; x += 6) rect(x, cy - 2, 1.5f, 4, tc(0xFF8C93A0));
    }

    /** One piece of the vehicle, drawn around cx,cy. */
    private void part(int kind, int type, float cx, float cy, float hw, float hh) {
        switch (type) {
            case CarPuzzleBonus.WHEEL: wheel(cx, cy, hw); break;
            case CarPuzzleBonus.BIGWHEEL: wheel(cx, cy, hw); break;
            case CarPuzzleBonus.DOOR: door(cx, cy, hw, hh, kind); break;
            case CarPuzzleBonus.ROOF: roof(kind, cx, cy, hw, hh); break;
            case CarPuzzleBonus.LIGHT: light(cx, cy, hw - 1); break;
            case CarPuzzleBonus.STEER: steer(cx, cy, hw); break;
            case CarPuzzleBonus.SPECIAL: special(kind, cx, cy, hw, hh); break;
            default: ladder(cx, cy, hw, hh); break;
        }
    }

    /** Draw order of the pieces of one vehicle, so glass lies over the steering wheel and wheels over the arches. */
    private static final int[] ORDER = {CarPuzzleBonus.LADDER, CarPuzzleBonus.SPECIAL, CarPuzzleBonus.STEER, CarPuzzleBonus.ROOF,
        CarPuzzleBonus.DOOR, CarPuzzleBonus.LIGHT, CarPuzzleBonus.WHEEL, CarPuzzleBonus.BIGWHEEL};

    // ------------------------------------------------------------------------------------------------ the vehicles (bodies)

    private void vehicleBody(int kind, float w) {
        // soft shadow on the floor
        px.oval(c, w / 2, 3, w / 2 + 2, 4, 0x33000000);
        switch (kind) {
            case CarPuzzleBonus.K_CAR: {
                rb(4, -32, 112, 24, 10, body());
                rect(10, -30, 100, 2.5f, hi());
                rect(7, -13, 106, 4, shade());
                rb(112, -16, 8, 5, 2, tc(METAL));
                rb(0, -22, 6, 8, 2, tc(0xFFE0403A));
                arch(28, -10, 10);
                arch(92, -10, 10);
                break;
            }
            case CarPuzzleBonus.K_PICKUP: {
                rb(4, -30, 132, 22, 6, body());           // the long body
                rb(74, -52, 50, 26, 6, body());            // the cab
                px.poly(c, tc(GLASS), 78, -34, 81, -47, 117, -47, 123, -34);
                rb(124, -30, 12, 14, 3, body());
                rect(7, -13, 124, 4, shade());
                rb(6, -38, 64, 9, 2, shade());             // the open bed
                rect(8, -36, 60, 2, hi());
                rb(134, -16, 5, 5, 2, tc(METAL));
                rb(0, -22, 6, 8, 2, tc(0xFFE0403A));
                arch(30, -10, 10);
                arch(110, -10, 10);
                break;
            }
            case CarPuzzleBonus.K_JEEP: {
                rb(4, -34, 122, 24, 4, body());
                rb(84, -43, 42, 14, 4, body());
                rect(88, -41, 34, 2, hi());
                rb(14, -44, 14, 12, 3, tc(DARK));          // seat back
                rb(34, -44, 14, 12, 3, tc(DARK));
                rect(6, -14, 118, 4, shade());
                for (int k = 0; k < 3; k++) rect(118, -39 + k * 4, 6, 2, tc(DARK));
                rb(122, -16, 6, 5, 2, tc(METAL));
                rb(-1, -19, 6, 8, 2, tc(0xFFE0403A));
                arch(30, -12, 12);
                arch(100, -12, 12);
                break;
            }
            case CarPuzzleBonus.K_RACE: {
                pl(body(), 6, -8, 6, -22, 30, -28, 56, -31, 96, -27, 122, -20, 138, -14, 138, -8);
                rb(36, -22, 56, 5, 2, tc(WHITE));
                rb(108, -9, 30, 3, 1, tc(DARK));
                rect(10, -12, 124, 3, shade());
                rect(14, -25, 24, 2, hi());
                if (tone >= 1 && !glow) {
                    px.circle(c, 94, -15, 6, tc(WHITE));
                    px.text(c, "7", 94, -18, 1, tc(0xFF2B1D1A));
                }
                arch(30, -12, 12);
                arch(108, -12, 12);
                break;
            }
            case CarPuzzleBonus.K_BUS: {
                rb(4, -58, 142, 48, 8, body());
                rect(8, -56, 134, 2.5f, hi());
                for (float x = 12; x < 94; x += 17) glassRect(x, -52, 15, 15);
                glassRect(99, -52, 14, 17);
                rect(6, -27, 138, 4, shade());
                rect(6, -22, 138, 2, tc(WHITE));
                rb(144, -16, 6, 6, 2, tc(METAL));
                rb(0, -20, 6, 8, 2, tc(0xFFE0403A));
                arch(34, -11, 11);
                arch(114, -11, 11);
                break;
            }
            case CarPuzzleBonus.K_FIRE: {
                rb(4, -34, 142, 24, 5, body());
                rb(96, -54, 50, 24, 6, body());
                rect(100, -52, 42, 2, hi());
                px.poly(c, tc(GLASS), 101, -34, 103, -48, 134, -48, 142, -34);
                rb(8, -46, 86, 13, 3, shade());
                for (float x = 8; x < 94; x += 14) {
                    rect(x + 0.5f, -45, 12, 11, tc(mix(bodyColor, 0xFF000000, 0.12f)));
                    rect(x + 4, -41, 4, 2, tc(METAL));
                }
                rect(6, -24, 138, 3, tc(WHITE));
                rect(6, -14, 138, 4, shade());
                rb(146, -16, 6, 6, 2, tc(METAL));
                arch(30, -11, 11);
                arch(120, -11, 11);
                break;
            }
            case CarPuzzleBonus.K_ICE: {
                rb(6, -62, 118, 52, 12, body());
                rect(10, -60, 110, 2.5f, hi());
                rb(24, -49, 44, 22, 3, tc(0xFF7A4A3A));       // the serving window
                rect(26, -44, 40, 2, tc(0xFF5A3426));
                rb(21, -30, 50, 4, 2, tc(WHITE));
                px.poly(c, tc(GLASS), 105, -36, 108, -56, 120, -56, 122, -36);
                for (int k = 0; k < 5; k++) ball(14 + k * 22, -14, 5, tc(WHITE));
                rect(8, -23, 112, 4, shade());
                rb(122, -18, 6, 6, 2, tc(METAL));
                arch(34, -11, 11);
                arch(96, -11, 11);
                break;
            }
            default: {
                rb(24, -26, 96, 10, 3, tc(0xFF565664));      // chassis
                rb(70, -44, 54, 22, 6, body());              // hood
                rect(74, -42, 46, 2.5f, hi());
                rect(72, -26, 50, 3, shade());
                for (int k = 0; k < 3; k++) rect(118, -38 + k * 4, 4, 2, tc(DARK));
                rb(18, -37, 40, 7, 3, shade());              // rear mudguard
                rb(24, -38, 36, 14, 3, tc(0xFF565664));      // the cab floor
                rb(103, -24, 6, 11, 2, tc(DARK));            // front fork
                rb(-2, -22, 8, 6, 2, tc(0xFF565664));        // hitch
                break;
            }
        }
    }

    /** The vehicle body at tone t, then the pieces already placed in full color. */
    private void vehicle(CarPuzzleBonus b, float t) {
        tone(t, false);
        bodyColor = b.bodyColor;
        vehicleBody(b.kind, b.carW);
        for (int type : ORDER) {
            for (int i = 0; i < b.n; i++) {
                if (b.type[i] != type || !b.placed[i]) continue;
                tone(1, false);
                part(b.kind, type, b.slotX[i] - b.carX, b.slotY[i] - CarPuzzleBonus.GROUND_Y, b.halfW[i], b.halfH[i]);
            }
        }
        tone(t, false);
    }

    // ------------------------------------------------------------------------------------------------ draw

    @Override
    public void draw(Canvas canvas, Pix pix, Bonus bonus) {
        CarPuzzleBonus b = (CarPuzzleBonus) bonus;
        c = canvas;
        px = pix;
        now = b.time;
        bodyColor = b.bodyColor;
        garage(b);
        float dx = b.driveX();
        boolean finale = b.finale >= 0;
        lit = finale && b.finale < CarPuzzleBonus.T_GO + 0.1f && ((int) (b.finale * 8)) % 2 == 0;
        spin = dx * 0.16f;
        // the vehicle, with the horn blinking before it leaves
        c.save();
        c.translate(b.carX + dx, CarPuzzleBonus.GROUND_Y);
        float shake = finale && b.finale < CarPuzzleBonus.T_JUMP ? (float) Math.sin(b.finale * 70) * 0.8f : 0;
        c.translate(0, shake);
        vehicle(b, b.colorT());
        if (finale && b.jumpT() >= 1) driver(b);
        c.restore();
        tone(1, false);
        lit = false;
        if (!finale) {
            spots(b);
            loosePieces(b);
        } else if (b.finale < 0.6f) {
            float k = b.finale / 0.6f;
            px.text(c, "BIP BIP!", b.carX + b.carW * 0.5f, CarPuzzleBonus.GROUND_Y - 84 - k * 6, 2, WHITE);
        }
        for (int s = 0; s < b.n; s++) {
            if (b.pop[s] > 0) px.sparkle(c, b.slotX[s], b.slotY[s], 1 - b.pop[s] / 0.7f);
        }
        boy(b);
        if (b.done()) names(b);
        if (!finale) hint(b);
    }

    /** The boy's head (and a little of his chest) in the driver's seat. */
    private void driver(CarPuzzleBonus b) {
        float[] seat = CarPuzzleBonus.SEAT[b.kind];
        look.outfit = BoyArt.OUT_JERSEY;
        look.hair = BoyArt.HAIR_MESSY;
        look.eyes = BoyArt.EYES_HAPPY;
        look.mouth = BoyArt.MOUTH_GIGGLE;
        look.reachL = look.reachR = null;
        look.armL = look.armR = 0.3f;
        look.legL = look.legR = 0.1f;
        look.lookX = 0.6f;
        look.lookY = 0;
        c.save();
        c.clipRect(seat[0] - 30, seat[1] - 40, seat[0] + 30, seat[2]);
        BoyArt.figure(c, px, seat[0], seat[1] + 0.8f * 40, 40, look, b.time);
        c.restore();
    }

    // ------------------------------------------------------------------------------------------------ spots and pieces

    private void spots(CarPuzzleBonus b) {
        int hint = b.showHint() ? b.hintSpot() : -1;
        for (int s = 0; s < b.n; s++) {
            if (b.filled[s]) continue;
            boolean near = b.held >= 0 && b.type[b.held] == b.type[s] && b.placeFor(b.held, b.x[b.held], b.y[b.held]) == s;
            float pulse = 0.5f + 0.5f * (float) Math.sin(b.time * 4 + s * 1.3f);
            float grow = near ? 5 : 2 + pulse * 2 + (s == hint ? 2 : 0);
            int a = near ? 0xCC : (int) (0x44 + pulse * 0x44) + (s == hint ? 0x30 : 0);
            px.round(c, b.slotX[s] - b.halfW[s] - grow, b.slotY[s] - b.halfH[s] - grow, (b.halfW[s] + grow) * 2, (b.halfH[s] + grow) * 2,
                Math.min(b.halfW[s], b.halfH[s]) + grow, (a << 24) | 0xFFD84A);
            // the shape of the missing piece in soft gold
            c.save();
            c.translate(b.slotX[s], b.slotY[s]);
            tone(1, true);
            bodyColor = b.bodyColor;
            part(b.kind, b.type[s], 0, 0, b.halfW[s], b.halfH[s]);
            c.restore();
        }
        tone(1, false);
    }

    private void loosePieces(CarPuzzleBonus b) {
        bodyColor = b.bodyColor;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < b.n; i++) {
                if (b.placed[i] || (i == b.held) != (pass == 1)) continue;
                boolean held = i == b.held;
                float bob = held || b.flight[i] > 0 ? 0 : (float) Math.sin(b.time * 3 + i * 1.7f) * 1.2f;
                float lift = held ? 5 : 0;
                px.oval(c, b.x[i] + (held ? 3 : 0), b.y[i] + b.halfH[i] + (held ? 7 : 2), b.halfW[i] * (held ? 0.9f : 0.8f), held ? 3 : 2.5f, 0x33000000);
                c.save();
                float cy = b.y[i] + bob - lift;
                if (held) c.scale(1.12f, 1.12f, b.x[i], cy);
                tone(1, false);
                part(b.kind, b.type[i], b.x[i], cy, b.halfW[i], b.halfH[i]);
                c.restore();
            }
        }
    }

    private void hint(CarPuzzleBonus b) {
        if (!b.showHint()) return;
        int i = b.hintPart(), s = b.hintSpot();
        if (i < 0 || s < 0) return;
        float k = (b.time * 0.7f) % 1f;
        float e = k * k * (3 - 2 * k);
        px.hand(c, b.x[i] + (b.slotX[s] - b.x[i]) * e, b.y[i] + (b.slotY[s] - b.y[i]) * e);
    }

    // ------------------------------------------------------------------------------------------------ the boy

    private void boy(CarPuzzleBonus b) {
        look.outfit = BoyArt.OUT_JERSEY;
        look.hair = BoyArt.HAIR_MESSY;
        look.reachL = look.reachR = null;
        float h = 72;
        boolean cheer = b.cheer > 0 || b.done() || (b.finale >= 0 && b.finale < CarPuzzleBonus.T_JUMP);
        if (b.finale >= 0 && b.jumpT() > 0) {
            if (b.jumpT() >= 1) return;
            // the jump into the seat: he gets smaller as he reaches the window
            float t = b.jumpT();
            float[] seat = CarPuzzleBonus.SEAT[b.kind];
            float tx = b.carX + seat[0], ty = CarPuzzleBonus.GROUND_Y + seat[1] + 0.8f * 40;
            float fx = b.boyX + (tx - b.boyX) * t;
            float fy = CarPuzzleBonus.BOY_FEET + (ty - CarPuzzleBonus.BOY_FEET) * t - (float) Math.sin(Math.PI * t) * 34;
            look.eyes = BoyArt.EYES_HAPPY;
            look.mouth = BoyArt.MOUTH_GIGGLE;
            look.armL = look.armR = 2.6f;
            look.legL = look.legR = 0.4f;
            look.lookX = 0.8f;
            BoyArt.figure(c, px, fx, fy, h + (40 - h) * t, look, b.time);
            return;
        }
        float hop = b.done() ? Math.abs((float) Math.sin(b.doneTime * 9)) * 12 : cheer ? Math.abs((float) Math.sin(b.time * 14)) * 5 : 0;
        float sway = (float) Math.sin(b.time * 3) * 0.1f;
        look.eyes = cheer ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        look.mouth = cheer ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
        look.armL = cheer ? 2.5f + sway * 3 : 0.3f + sway;
        float armR = cheer ? 2.7f - sway * 3 : 0.9f + sway * 2;
        look.armR = armR;
        look.legL = look.legR = cheer ? 0.25f : 0.1f;
        look.lookX = 0.7f;
        look.lookY = b.held >= 0 ? 0.5f : 0.1f;
        float feet = CarPuzzleBonus.BOY_FEET - hop, u = h / 100f;
        BoyArt.figure(c, px, b.boyX, feet, h, look, b.time);
        // the wrench in his right hand
        float sx = b.boyX + 14.5f * u, sy = feet - 60 * u;
        float ex = sx + (float) Math.sin(armR) * 22 * u + 2.5f * u * (1 - (float) Math.cos(armR) * 0.5f);
        float ey = sy + (float) Math.cos(armR) * 22 * u;
        float wx = ex + (cheer ? -1 : 6), wy = ey - 15;
        BoyArt.limb(c, px, ex, ey, wx, wy, 3, METAL);
        px.ball(c, wx, wy - 1, 4.2f, METAL);
        px.circle(c, wx, wy - 4, 1.8f, 0xFF8C93A0);
        px.circle(c, ex, ey, 3.8f * 1.1f, BoyArt.SKIN);
    }

    private void names(CarPuzzleBonus b) {
        float cx = b.viewW / 2f;
        px.text(c, CarPuzzleBonus.NAME_EN[b.kind], cx, 70, 2, WHITE);
        px.text(c, CarPuzzleBonus.NAME_ES[b.kind], cx, 90, 1, YELLOW);
        for (int i = 0; i < 4; i++) px.sparkle(c, cx - 50 + i * 33, 64 + (i % 2) * 40, (b.doneTime * 1.2f + i * 0.25f) % 1f);
    }

    // ------------------------------------------------------------------------------------------------ the garage

    private void garage(CarPuzzleBonus b) {
        int w = b.viewW;
        float top = Bonus.TOP;
        tone(1, false);
        // the wall with its panels
        rect(0, top, w, 128 - top, WALL);
        for (float y = top + 6; y < 124; y += 14) rect(0, y, w, 1.5f, WALL_LINE);
        rect(0, 124, w, 5, BASE);
        rect(0, 123, w, 1, 0xFF8494A6);
        // the floor
        rect(0, 129, w, Game.H - 129, FLOOR);
        for (int y = 140, row = 0; y < Game.H; y += 14, row++) {
            rect(0, y, w, 1, FLOOR_LINE);
            for (float x = row % 2 * 24; x < w; x += 48) rect(x, y, 1, 14, FLOOR_LINE);
        }
        px.oval(c, w * 0.62f, 172, 26, 4, 0x22445566);
        toolWall();
        shelf(w - 76, 58);
        lamp(b.carX + b.carW * 0.5f);
        tires(w - 18, 129);
        // the lift: a flat platform under the vehicle with warning stripes
        float lx = b.carX - 8, lw = b.carW + 16;
        rect(lx, 136, lw, 7, 0xFF50505C);
        rect(lx, 136, lw, 2, 0xFF7A7A88);
        for (float x = lx + 2; x < lx + lw - 8; x += 12) px.poly(c, YELLOW, x, 143, x + 5, 143, x + 9, 138, x + 4, 138);
        rect(lx, 143, lw, 1, Pix.OUTLINE);
    }

    private void toolWall() {
        rb(6, 32, 62, 70, 3, 0xFFD9B98A);
        for (float y = 38; y < 98; y += 8) for (float x = 12; x < 64; x += 8) px.circle(c, x, y, 0.9f, 0xFFB08E5A);
        // a big wrench
        BoyArt.limb(c, px, 18, 90, 18, 48, 4, METAL);
        px.ball(c, 18, 46, 5, METAL);
        px.circle(c, 18, 43, 2, 0xFFD9B98A);
        // a hammer
        BoyArt.limb(c, px, 36, 92, 36, 56, 3.5f, WOOD);
        rb(28, 46, 16, 9, 2, DARK);
        // two screwdrivers
        BoyArt.limb(c, px, 50, 60, 50, 90, 3.5f, 0xFFE0403A);
        BoyArt.limb(c, px, 59, 60, 59, 90, 3.5f, 0xFF3D7BE0);
        px.line(c, 50, 90, 50, 96, 1.2f, METAL);
        px.line(c, 59, 90, 59, 96, 1.2f, METAL);
        // pliers
        px.line(c, 48, 40, 56, 54, 2.2f, 0xFF3A3A44);
        px.line(c, 56, 40, 48, 54, 2.2f, 0xFF3A3A44);
        px.circle(c, 52, 47, 1.6f, METAL);
    }

    private void shelf(float x, float y) {
        rb(x, y, 70, 4, 1, WOOD_SH);
        rb(x + 6, y - 15, 10, 15, 2, 0xFF3D7BE0);
        px.rect(c, x + 8, y - 11, 6, 3, WHITE);
        rb(x + 20, y - 17, 11, 17, 2, 0xFFE0403A);
        px.rect(c, x + 22, y - 12, 7, 3, WHITE);
        rb(x + 36, y - 12, 14, 12, 2, YELLOW);
        px.rect(c, x + 40, y - 8, 6, 2, Pix.OUTLINE);
        rb(x + 54, y - 18, 10, 18, 2, 0xFF58B85A);
        px.rect(c, x + 56, y - 13, 6, 3, WHITE);
        rb(x + 4, y + 4, 3, 8, 1, WOOD_SH);
        rb(x + 63, y + 4, 3, 8, 1, WOOD_SH);
    }

    private void lamp(float x) {
        px.rect(c, x - 0.5f, Bonus.TOP, 1, 10, 0xFF50505C);
        px.poly(c, 0x22FFF3A0, x - 5, Bonus.TOP + 18, x + 5, Bonus.TOP + 18, x + 60, 124, x - 60, 124);
        px.poly(c, Pix.OUTLINE, x - 12, Bonus.TOP + 19, x + 12, Bonus.TOP + 19, x + 7, Bonus.TOP + 10, x - 7, Bonus.TOP + 10);
        px.poly(c, 0xFF7A8696, x - 11, Bonus.TOP + 18, x + 11, Bonus.TOP + 18, x + 6, Bonus.TOP + 11, x - 6, Bonus.TOP + 11);
        px.oval(c, x, Bonus.TOP + 19, 8, 2, 0xFFFFF3A0);
    }

    private void tires(float cx, float floorY) {
        for (int k = 0; k < 3; k++) {
            float y = floorY - 8 - k * 8;
            rb(cx - 11, y, 22, 8, 4, 0xFF3A3A44);
            rect(cx - 8, y + 2, 16, 1.5f, 0xFF6A6A78);
        }
    }
}
