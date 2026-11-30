package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Drawing helpers of the crossing: cars of several kinds, the school bus, the motorbike, the traffic light, the walking man
 * light with its timer, people, birds, clouds, trees, shops, the school and the buttons. Only Pix primitives (no bitmaps of
 * its own, so nothing needs a 32 bit twin). 16 bits: flat colors and hard pixel edges. 32 bits (an HdCanvas): every helper
 * adds its own smooth touches (soft shadows, glass glare, glowing lamps, rounded hubs), on top of the soft shapes Pix makes.
 */
final class TrafficLightArt {
    static final int[] CAR_COLORS = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFF8F00, 0xFF8E24AA, 0xFF00ACC1};
    static final int[] SHIRTS = {0xFFEF5350, 0xFF42A5F5, 0xFF66BB6A, 0xFFFFCA28, 0xFFAB47BC, 0xFFFF7043};
    static final int[] SKINS = {0xFFF6CCA6, 0xFFD9A070, 0xFF8D5A3B};
    static final int[] HAIRS = {0xFF3E2723, 0xFFF9A825, 0xFF212121};
    static final int GLASS = 0xFF9ED8F5, TIRE = 0xFF26282E, HUB = 0xFFC9CED6, BUS_YELLOW = 0xFFFFC107;
    static final int LAMP_RED = 0xFFFF3B30, LAMP_YELLOW = 0xFFFFCC00, LAMP_GREEN = 0xFF34C759;
    static final int DIM_RED = 0xFF5A2320, DIM_YELLOW = 0xFF5A4A16, DIM_GREEN = 0xFF1E4A2A;

    private TrafficLightArt() {
    }

    static boolean hd(Canvas c) {
        return c instanceof HdCanvas;
    }

    static int darker(int color, float k) {
        int r = (int) (((color >> 16) & 0xFF) * k), g = (int) (((color >> 8) & 0xFF) * k), b = (int) ((color & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ vehicles

    /** A vehicle with its rear end at lo and its wheels on baseY. dir 1 faces right, -1 faces left. */
    static void vehicle(Canvas c, Pix px, int kind, int color, float lo, float baseY, int dir, float wheel, float t) {
        float len = TrafficLightTraffic.LEN[kind];
        boolean hd = hd(c);
        if (hd) px.oval(c, lo + len / 2, baseY, len / 2 + 2, 2.2f, 0x40000000); // soft shadow on the asphalt
        else px.rect(c, lo + 2, baseY - 1, len - 4, 2, 0x55000000);
        c.save();
        if (dir < 0) c.scale(-1, 1, lo + len / 2, 0);
        int body = CAR_COLORS[color % CAR_COLORS.length];
        switch (kind) {
            case TrafficLightTraffic.HATCH: hatch(c, px, lo, baseY, body, wheel); break;
            case TrafficLightTraffic.PICKUP: pickup(c, px, lo, baseY, body, wheel); break;
            case TrafficLightTraffic.VAN: van(c, px, lo, baseY, wheel, t); break;
            case TrafficLightTraffic.MOTO: moto(c, px, lo, baseY, body, wheel); break;
            case TrafficLightTraffic.BUS: bus(c, px, lo, baseY, wheel, t); break;
            default: sedan(c, px, lo, baseY, body, wheel); break;
        }
        c.restore();
        if (kind == TrafficLightTraffic.BUS) px.text(c, "ESCOLAR", lo + len / 2, baseY - 15, 1, Pix.OUTLINE);
    }

    static void wheel(Canvas c, Pix px, float cx, float cy, float r, float spin) {
        boolean hd = hd(c);
        px.ball(c, cx, cy, r, TIRE);
        float a = spin / r;
        if (hd) { // a rounded silver hub with two spokes that turn
            px.circle(c, cx, cy, r * 0.55f, HUB);
            float dx = (float) Math.cos(a) * r * 0.5f, dy = (float) Math.sin(a) * r * 0.5f;
            px.line(c, cx - dx, cy - dy, cx + dx, cy + dy, 0.6f, 0xFF7A808A);
            px.line(c, cx + dy, cy - dx, cx - dy, cy + dx, 0.6f, 0xFF7A808A);
            px.circle(c, cx - r * 0.2f, cy - r * 0.25f, r * 0.18f, 0x88FFFFFF);
        } else {
            px.rect(c, cx - 1, cy - 1, 2, 2, HUB);
            px.rect(c, Math.round(cx + Math.cos(a) * (r - 1.5f)) - 0.5f, Math.round(cy + Math.sin(a) * (r - 1.5f)) - 0.5f, 1, 1, HUB);
        }
    }

    /** Glass with a diagonal glare in 32 bits. */
    static void window(Canvas c, Pix px, float x, float y, float w, float h) {
        boolean hd = hd(c);
        px.rect(c, x, y, w, h, GLASS);
        if (hd) px.poly(c, 0x66FFFFFF, x + w * 0.2f, y + h, x + w * 0.45f, y, x + w * 0.65f, y, x + w * 0.4f, y + h);
        else px.rect(c, x + 1, y + 1, 1, Math.max(1, h - 2), 0xFFD8F1FF);
    }

    /** A shiny line along the top of a body in 32 bits. */
    static void sheen(Canvas c, Pix px, float x, float y, float w) {
        boolean hd = hd(c);
        if (hd) px.round(c, x, y, w, 0.9f, 0.45f, 0x55FFFFFF);
        else px.rect(c, x, y, w, 1, 0x40FFFFFF);
    }

    static void driver(Canvas c, Pix px, float cx, float cy, int skin) {
        boolean hd = hd(c);
        px.circle(c, cx, cy, 2.6f, SKINS[skin % SKINS.length]);
        px.rect(c, cx - 2.6f, cy - 2.8f, 5.2f, 1.6f, HAIRS[skin % HAIRS.length]);
        if (hd) px.circle(c, cx + 1.2f, cy - 0.2f, 0.5f, Pix.OUTLINE);
        else px.rect(c, cx + 1, cy - 1, 1, 1, Pix.OUTLINE);
    }

    private static void lights(Canvas c, Pix px, float front, float rear, float y) {
        boolean hd = hd(c);
        px.rect(c, front - 2, y, 2, 2, 0xFFFFF59D);
        px.rect(c, rear, y, 2, 2, 0xFFE53935);
        if (hd) px.circle(c, front + 0.5f, y + 1, 2.2f, 0x33FFF59D);
    }

    static void sedan(Canvas c, Pix px, float x, float b, int body, float spin) {
        boolean hd = hd(c);
        px.poly(c, Pix.OUTLINE, x + 7, b - 13, x + 11, b - 22, x + 25, b - 22, x + 30, b - 13);
        px.poly(c, body, x + 8, b - 13, x + 12, b - 21, x + 24, b - 21, x + 29, b - 13);
        window(c, px, x + 13, b - 19, 5, 5);
        window(c, px, x + 20, b - 19, 5, 5);
        driver(c, px, x + 22.5f, b - 16, (int) x & 1);
        px.box(c, x + 1, b - 13, 32, 9, body);
        sheen(c, px, x + 3, b - 12, 28);
        px.rect(c, x + 17, b - 12, 1, 7, darker(body, 0.7f)); // door line
        lights(c, px, x + 33, x + 1, b - 11);
        if (hd) px.round(c, x + 2, b - 6, 30, 1.2f, 0.6f, 0x33000000);
        wheel(c, px, x + 8, b - 3.5f, 3.6f, spin);
        wheel(c, px, x + 26, b - 3.5f, 3.6f, spin);
    }

    static void hatch(Canvas c, Pix px, float x, float b, int body, float spin) {
        boolean hd = hd(c);
        px.poly(c, Pix.OUTLINE, x + 2, b - 13, x + 4, b - 22, x + 18, b - 22, x + 24, b - 13);
        px.poly(c, body, x + 3, b - 13, x + 5, b - 21, x + 17, b - 21, x + 23, b - 13);
        window(c, px, x + 6, b - 19, 4, 5);
        window(c, px, x + 12, b - 19, 5, 5);
        driver(c, px, x + 14.5f, b - 16, 1 + ((int) x & 1));
        px.box(c, x + 1, b - 13, 26, 9, body);
        sheen(c, px, x + 3, b - 12, 22);
        lights(c, px, x + 27, x + 1, b - 11);
        if (hd) px.circle(c, x + 4, b - 18, 1.4f, 0x55FFFFFF);
        wheel(c, px, x + 7, b - 3.5f, 3.6f, spin);
        wheel(c, px, x + 21, b - 3.5f, 3.6f, spin);
    }

    static void pickup(Canvas c, Pix px, float x, float b, int body, float spin) {
        boolean hd = hd(c);
        px.box(c, x + 20, b - 22, 11, 10, body); // cabin
        window(c, px, x + 24, b - 20, 6, 5);
        driver(c, px, x + 26, b - 17, (int) x & 1);
        px.box(c, x + 1, b - 13, 36, 9, body);
        px.rect(c, x + 2, b - 16, 17, 3, darker(body, 0.75f)); // the bed rails
        px.rect(c, x + 1, b - 16, 1, 3, Pix.OUTLINE);
        sheen(c, px, x + 3, b - 12, 32);
        lights(c, px, x + 37, x + 1, b - 11);
        if (hd) px.round(c, x + 4, b - 15.6f, 13, 1, 0.5f, 0x40FFFFFF);
        wheel(c, px, x + 8, b - 3.5f, 4f, spin);
        wheel(c, px, x + 30, b - 3.5f, 4f, spin);
    }

    /** The ice cream van: a tall white box with a big cone on the roof. */
    static void van(Canvas c, Pix px, float x, float b, float spin, float t) {
        boolean hd = hd(c);
        px.box(c, x + 1, b - 24, 34, 20, 0xFFFDFDFD);
        px.rect(c, x + 1, b - 12, 34, 3, 0xFFFF80AB);
        window(c, px, x + 27, b - 22, 7, 7);
        driver(c, px, x + 30, b - 18, 2);
        px.box(c, x + 6, b - 21, 14, 7, 0xFFFFF3E0); // the serving hatch
        for (int i = 0; i < 3; i++) px.ball(c, x + 9 + i * 4, b - 17, 1.4f, i == 0 ? 0xFFFF80AB : i == 1 ? 0xFF8D6E63 : 0xFFFFF59D);
        float bob = (float) Math.sin(t * 4) * 0.6f;
        px.poly(c, Pix.OUTLINE, x + 14, b - 25, x + 20, b - 25, x + 17, b - 33 + bob);
        px.poly(c, 0xFFE0A060, x + 15, b - 25, x + 19, b - 25, x + 17, b - 32 + bob);
        px.ball(c, x + 17, b - 27 + bob, 3, 0xFFFF80AB);
        if (hd) px.circle(c, x + 16, b - 28 + bob, 1, 0xAAFFFFFF);
        sheen(c, px, x + 3, b - 23, 30);
        lights(c, px, x + 35, x + 1, b - 9);
        wheel(c, px, x + 8, b - 3.5f, 4f, spin);
        wheel(c, px, x + 28, b - 3.5f, 4f, spin);
    }

    /** A small motorbike with a rider in a helmet and a jacket. */
    static void moto(Canvas c, Pix px, float x, float b, int body, float spin) {
        boolean hd = hd(c);
        wheel(c, px, x + 4, b - 3.5f, 3.4f, spin);
        wheel(c, px, x + 16, b - 3.5f, 3.4f, spin);
        px.box(c, x + 5, b - 10, 11, 4, body);
        px.rect(c, x + 15, b - 14, 2, 6, Pix.OUTLINE); // the fork and the bar
        px.box(c, x + 7, b - 18, 5, 8, 0xFF455A64); // the rider's jacket
        px.rect(c, x + 11, b - 16, 5, 2, 0xFF455A64);
        px.rect(c, x + 6, b - 8, 3, 4, 0xFF37474F);
        px.ball(c, x + 9.5f, b - 21, 3.2f, body); // helmet
        px.rect(c, x + 10.5f, b - 22, 3, 2, GLASS);
        if (hd) px.circle(c, x + 8.4f, b - 22.4f, 0.9f, 0xAAFFFFFF);
        px.rect(c, x + 18, b - 11, 2, 2, 0xFFFFF59D);
    }

    /** The yellow school bus with children in the windows and the folding stop sign. */
    static void bus(Canvas c, Pix px, float x, float b, float spin, float t) {
        boolean hd = hd(c);
        px.box(c, x + 1, b - 32, 64, 28, BUS_YELLOW);
        px.rect(c, x + 1, b - 17, 64, 5, 0xFF2B2B2B); // the black band (the name goes on it)
        for (int i = 0; i < 6; i++) {
            float wx = x + 4 + i * 9;
            window(c, px, wx, b - 29, 7, 8);
            if (i > 0 && i < 5) { // children waving
                float wave = (float) Math.sin(t * 6 + i) * 0.8f;
                driver(c, px, wx + 3.5f, b - 24 + wave, i);
            }
        }
        window(c, px, x + 58, b - 29, 6, 10);
        driver(c, px, x + 60, b - 24, 0);
        sheen(c, px, x + 3, b - 31, 60);
        px.rect(c, x + 1, b - 12, 64, 1, 0xFFE0A000);
        lights(c, px, x + 65, x + 1, b - 10);
        px.box(c, x + 50, b - 15, 2, 2, 0xFFE53935); // the stop sign arm
        if (hd) {
            px.round(c, x + 2, b - 7, 62, 1.4f, 0.7f, 0x33000000);
            px.circle(c, x + 64, b - 9, 2.4f, 0x33FFF59D);
        }
        wheel(c, px, x + 12, b - 3.5f, 4.4f, spin);
        wheel(c, px, x + 52, b - 3.5f, 4.4f, spin);
    }

    /** A little car for the counter. */
    static void carIcon(Canvas c, Pix px, float x, float y, int color) {
        boolean hd = hd(c);
        px.box(c, x + 3, y, 8, 4, color);
        px.box(c, x, y + 4, 14, 4, color);
        px.rect(c, x + 4, y + 1, 6, 2, GLASS);
        px.ball(c, x + 3, y + 8, 1.6f, TIRE);
        px.ball(c, x + 11, y + 8, 1.6f, TIRE);
        if (hd) px.round(c, x + 1, y + 4.4f, 12, 0.7f, 0.35f, 0x55FFFFFF);
    }

    // ------------------------------------------------------------------ lights

    /** The car light: red, yellow, green, the lit one bright. top is the top of the box, cx its middle. */
    static void trafficLight(Canvas c, Pix px, float cx, float top, int light, float t) {
        boolean hd = hd(c);
        int lit = light == TrafficLightRules.CAR_GREEN ? 2 : light == TrafficLightRules.CAR_YELLOW ? 1 : 0;
        px.roundBox(c, cx - 9, top, 18, 44, 3, 0xFF2E3136);
        int[] on = {LAMP_RED, LAMP_YELLOW, LAMP_GREEN}, off = {DIM_RED, DIM_YELLOW, DIM_GREEN};
        for (int i = 0; i < 3; i++) {
            float cy = top + 8 + i * 14;
            px.rect(c, cx - 7, cy - 7, 14, 2, 0xFF1A1C20); // the visor
            if (i == lit && hd) px.circle(c, cx, cy, 10 + (float) Math.sin(t * 5) * 0.8f, (on[i] & 0x00FFFFFF) | 0x44000000);
            px.ball(c, cx, cy, 5, i == lit ? on[i] : off[i]);
            if (i == lit) {
                if (hd) px.circle(c, cx - 1.8f, cy - 1.8f, 1.6f, 0xAAFFFFFF);
                else px.rect(c, cx - 3, cy - 3, 2, 2, 0xCCFFFFFF);
            }
        }
    }

    /** The walking man light: the red man standing on top, the green man walking below, and the timer beside it. */
    static void walkSignal(Canvas c, Pix px, float cx, float top, boolean green, int seconds, boolean flash, float t) {
        boolean hd = hd(c);
        px.roundBox(c, cx - 10, top, 20, 34, 3, 0xFF2E3136);
        boolean redOn = !green && (!flash || ((int) (t * 8)) % 2 == 0);
        px.rect(c, cx - 8, top + 2, 16, 14, 0xFF15171A);
        px.rect(c, cx - 8, top + 18, 16, 14, 0xFF15171A);
        if (hd && redOn) px.circle(c, cx, top + 9, 10, 0x44FF3B30);
        if (hd && green) px.circle(c, cx, top + 25, 10, 0x4434C759);
        man(c, px, cx, top + 3, false, redOn ? LAMP_RED : DIM_RED, t);
        man(c, px, cx, top + 19, true, green ? LAMP_GREEN : DIM_GREEN, green ? t : 0);
        // the timer, big digits in a dark box
        float bx = cx + 12, by = top + 9;
        px.roundBox(c, bx, by, 26, 18, 3, 0xFF15171A);
        String s = String.valueOf(Math.min(99, seconds));
        px.text(c, s, bx + 13, by + 2, 2, green ? LAMP_GREEN : LAMP_RED);
        if (hd) px.round(c, bx + 2, by + 1, 22, 1, 0.5f, 0x33FFFFFF);
    }

    /** The little man of the light (12 px tall). walking: legs apart, swinging with t. */
    static void man(Canvas c, Pix px, float cx, float y, boolean walking, int color, float t) {
        boolean hd = hd(c);
        if (hd) px.circle(c, cx, y + 1.8f, 1.8f, color);
        else px.rect(c, cx - 1, y, 2, 3, color);
        px.rect(c, cx - 1.5f, y + 3.5f, 3, 4.5f, color);
        if (walking) {
            float s = (float) Math.sin(t * 8) * 1.5f;
            px.line(c, cx - 0.5f, y + 8, cx - 2.5f - s, y + 12, 1.4f, color);
            px.line(c, cx + 0.5f, y + 8, cx + 2.5f + s, y + 12, 1.4f, color);
            px.line(c, cx - 1.2f, y + 4, cx - 3.5f + s, y + 7, 1.2f, color);
            px.line(c, cx + 1.2f, y + 4, cx + 3.5f - s, y + 7, 1.2f, color);
        } else {
            px.rect(c, cx - 1.5f, y + 8, 1.2f, 4, color);
            px.rect(c, cx + 0.3f, y + 8, 1.2f, 4, color);
            px.rect(c, cx - 2.6f, y + 3.8f, 1, 4, color);
            px.rect(c, cx + 1.6f, y + 3.8f, 1, 4, color);
        }
    }

    // ------------------------------------------------------------------ people and animals

    /** Somebody walking on the sidewalk (dressed, of course). feetY is the ground, dir 1 walks right. */
    static void person(Canvas c, Pix px, float x, float feetY, int shirt, int skin, int hair, boolean child, float step, int dir) {
        boolean hd = hd(c);
        float h = child ? 0.7f : 1f;
        float legH = 7 * h, bodyH = 8 * h, r = child ? 2.4f : 3f;
        float swing = (float) Math.sin(step * 6.28f) * 2 * h;
        int pants = child ? 0xFF1565C0 : 0xFF424242;
        px.line(c, x - 1, feetY - legH, x - 1 - swing, feetY, 1.6f * h + 0.4f, pants);
        px.line(c, x + 1, feetY - legH, x + 1 + swing, feetY, 1.6f * h + 0.4f, pants);
        px.box(c, x - 3 * h, feetY - legH - bodyH, 6 * h, bodyH, SHIRTS[shirt % SHIRTS.length]);
        px.line(c, x, feetY - legH - bodyH + 1, x + dir * 2 + swing * 0.5f, feetY - legH - 1, 1.2f, SKINS[skin % SKINS.length]);
        float hy = feetY - legH - bodyH - r;
        px.ball(c, x, hy, r, SKINS[skin % SKINS.length]);
        px.rect(c, x - r, hy - r, 2 * r, r * 0.8f, HAIRS[hair % HAIRS.length]);
        if (hd) px.circle(c, x + dir * r * 0.45f, hy, 0.45f, Pix.OUTLINE);
        else px.rect(c, x + (dir > 0 ? 1 : -2), hy - 0.5f, 1, 1, Pix.OUTLINE);
    }

    /** A bird: flying (wings flapping) or sitting on the wire. */
    static void bird(Canvas c, Pix px, float x, float y, float flap, boolean perched, int dir) {
        boolean hd = hd(c);
        int body = 0xFF5D6D7E;
        if (perched) {
            px.oval(c, x, y - 2.5f, 3, 2.5f, body);
            px.circle(c, x + dir * 2.5f, y - 4.5f, 1.8f, body);
            px.rect(c, x + dir * 4f - (dir < 0 ? 1 : 0), y - 5, 1.5f, 1, 0xFFFFA000);
            if (hd) px.circle(c, x + dir * 2.8f, y - 5f, 0.4f, Pix.WHITE);
            return;
        }
        float up = (float) Math.sin(flap) * 3;
        px.line(c, x - 5, y - up, x, y, 1.2f, body);
        px.line(c, x + 5, y - up, x, y, 1.2f, body);
        if (hd) px.oval(c, x, y + 0.5f, 1.6f, 1f, body);
        else px.rect(c, x - 1, y, 2, 1, body);
    }

    static void cloud(Canvas c, Pix px, float x, float y, float s) {
        boolean hd = hd(c);
        px.oval(c, x, y, 12 * s, 5 * s, 0xFFFFFFFF);
        px.oval(c, x - 6 * s, y + 1, 7 * s, 4 * s, 0xFFFFFFFF);
        px.oval(c, x + 4 * s, y - 3 * s, 7 * s, 5 * s, 0xFFFFFFFF);
        if (hd) px.oval(c, x, y + 3 * s, 11 * s, 1.5f * s, 0x22406080);
    }

    static void tree(Canvas c, Pix px, float x, float baseY, float h, float t) {
        boolean hd = hd(c);
        float sway = (float) Math.sin(t * 1.4f + x * 0.1f) * 0.8f;
        px.box(c, x - 1.5f, baseY - h * 0.45f, 3, h * 0.45f, 0xFF795548);
        px.ball(c, x + sway, baseY - h * 0.65f, h * 0.32f, 0xFF43A047);
        px.ball(c, x - h * 0.2f + sway, baseY - h * 0.55f, h * 0.22f, 0xFF388E3C);
        if (hd) px.circle(c, x - h * 0.1f + sway, baseY - h * 0.78f, h * 0.1f, 0x55FFFFFF);
        else px.rect(c, x - 2 + sway, baseY - h * 0.82f, 2, 2, 0xFF81C784);
    }

    // ------------------------------------------------------------------ buildings

    static void house(Canvas c, Pix px, float x, float baseY, float w, int wall, int roof) {
        boolean hd = hd(c);
        float h = w * 0.7f;
        px.box(c, x, baseY - h, w, h, wall);
        px.poly(c, Pix.OUTLINE, x - 3, baseY - h + 1, x + w / 2, baseY - h - w * 0.45f - 1, x + w + 3, baseY - h + 1);
        px.poly(c, roof, x - 2, baseY - h, x + w / 2, baseY - h - w * 0.45f, x + w + 2, baseY - h);
        px.box(c, x + w / 2 - 3, baseY - 10, 6, 10, 0xFF8D6E63);
        window(c, px, x + 3, baseY - h + 4, 6, 6);
        window(c, px, x + w - 9, baseY - h + 4, 6, 6);
        if (hd) px.round(c, x + 1, baseY - h + 0.5f, w - 2, 1, 0.5f, 0x44FFFFFF);
    }

    /** A shop with a striped awning and its name. */
    static void shop(Canvas c, Pix px, float x, float baseY, float w, int wall, int awning, String name) {
        boolean hd = hd(c);
        float h = 38;
        px.box(c, x, baseY - h, w, h, wall);
        px.rect(c, x + 2, baseY - h + 2, w - 4, 9, 0xFFFFF8E1);
        px.text(c, name, x + w / 2, baseY - h + 3, 1, darker(awning, 0.8f));
        for (int i = 0; i * 6 < w; i++) px.rect(c, x + i * 6, baseY - h + 12, Math.min(6, w - i * 6), 5, i % 2 == 0 ? awning : 0xFFFFFFFF);
        px.rect(c, x, baseY - h + 17, w, 1, Pix.OUTLINE);
        window(c, px, x + 3, baseY - 18, w / 2 - 5, 14);
        px.box(c, x + w / 2 + 2, baseY - 16, w / 2 - 6, 16, 0xFF8D6E63);
        if (hd) for (int i = 0; i * 6 < w; i++) px.circle(c, x + i * 6 + 3, baseY - h + 17.5f, 3, (i % 2 == 0 ? awning : 0xFFFFFFFF) & 0xCCFFFFFF);
    }

    /** The school: a big building with its name, a clock, a flag and the open gate in the middle (at gateX). */
    static void school(Canvas c, Pix px, float gateX, float baseY, float t) {
        boolean hd = hd(c);
        float w = 120, x = gateX - w / 2, h = 54;
        px.box(c, x, baseY - h, w, h, 0xFFFFCC80);
        px.poly(c, Pix.OUTLINE, x - 4, baseY - h + 1, gateX, baseY - h - 15, x + w + 4, baseY - h + 1);
        px.poly(c, 0xFFE57373, x - 3, baseY - h, gateX, baseY - h - 14, x + w + 3, baseY - h);
        px.ball(c, gateX, baseY - h - 3, 5, 0xFFFFFFFF); // the clock
        px.line(c, gateX, baseY - h - 3, gateX, baseY - h - 6.5f, 0.8f, Pix.OUTLINE);
        px.line(c, gateX, baseY - h - 3, gateX + 2.2f, baseY - h - 3, 0.8f, Pix.OUTLINE);
        px.roundBox(c, gateX - 26, baseY - h + 5, 52, 11, 2, 0xFF1E88E5);
        px.text(c, "ESCOLA", gateX, baseY - h + 7, 1, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) {
            float wx = i < 2 ? x + 6 + i * 18 : x + w - 18 - (i - 2) * 18;
            window(c, px, wx, baseY - h + 20, 12, 10);
        }
        // the gate: two open bars and the path
        px.box(c, gateX - 14, baseY - 22, 28, 22, 0xFF6D4C41);
        px.rect(c, gateX - 12, baseY - 20, 24, 20, 0xFFFFF3E0);
        for (int i = 0; i < 4; i++) px.rect(c, gateX - 22 + i * 3, baseY - 18, 1, 18, 0xFF37474F);
        for (int i = 0; i < 4; i++) px.rect(c, gateX + 13 + i * 3, baseY - 18, 1, 18, 0xFF37474F);
        // the flag on its pole
        float fx = x + w + 10, wave = (float) Math.sin(t * 4) * 1.5f;
        px.rect(c, fx, baseY - h - 20, 1.5f, h + 20, 0xFF9E9E9E);
        px.poly(c, 0xFF43A047, fx + 1.5f, baseY - h - 20, fx + 17, baseY - h - 16 + wave, fx + 1.5f, baseY - h - 10);
        px.poly(c, 0xFFFFEB3B, fx + 4, baseY - h - 15.5f, fx + 10, baseY - h - 15 + wave * 0.5f, fx + 4, baseY - h - 13);
        if (hd) {
            px.round(c, x + 1, baseY - h + 0.5f, w - 2, 1.2f, 0.6f, 0x44FFFFFF);
            px.circle(c, gateX - 1.5f, baseY - h - 4.5f, 1.2f, 0x66FFFFFF);
        }
    }

    // ------------------------------------------------------------------ buttons and rewards

    /** A look button: an eye with an arrow. looked: green with a tick. pulse 0..1 grows it. */
    static void lookButton(Canvas c, Pix px, float cx, float cy, int dir, boolean looked, float pulse) {
        boolean hd = hd(c);
        float r = 12 + pulse * 2.5f;
        px.ball(c, cx, cy, r, looked ? 0xFF43A047 : 0xFF1E88E5);
        if (hd) px.circle(c, cx - r * 0.35f, cy - r * 0.4f, r * 0.3f, 0x44FFFFFF);
        px.oval(c, cx, cy - 2, 7, 4.5f, 0xFFFFFFFF);
        px.ball(c, cx + dir * 3, cy - 2, 2.4f, 0xFF3E2723);
        if (hd) px.circle(c, cx + dir * 3 - 0.8f, cy - 2.8f, 0.7f, 0xFFFFFFFF);
        else px.rect(c, cx + dir * 3 - 1, cy - 3, 1, 1, 0xFFFFFFFF);
        float ax = cx + dir * 4;
        px.poly(c, 0xFFFFFFFF, ax + dir * 5, cy + 6, ax, cy + 3, ax, cy + 9);
        px.rect(c, dir > 0 ? cx - 5 : ax, cy + 5, 9 - 0, 2, 0xFFFFFFFF);
        if (looked) {
            px.line(c, cx + r - 6, cy - r + 6, cx + r - 3, cy - r + 9, 1.8f, 0xFFFFFFFF);
            px.line(c, cx + r - 3, cy - r + 9, cx + r + 2, cy - r + 2, 1.8f, 0xFFFFFFFF);
        }
    }

    /** The VAI button with a walking man: green when the walking man is green, grey red while waiting. */
    static void goButton(Canvas c, Pix px, float cx, float cy, boolean ready, float pulse, float t) {
        boolean hd = hd(c);
        float w = 50 + pulse * 4, h = 20 + pulse * 2;
        px.roundBox(c, cx - w / 2, cy - h / 2, w, h, 5, ready ? 0xFF2E7D32 : 0xFF8D6E63);
        if (hd) px.round(c, cx - w / 2 + 3, cy - h / 2 + 1.5f, w - 6, 3, 1.5f, 0x44FFFFFF);
        man(c, px, cx - 14, cy - 6, ready, ready ? 0xFFB9F6CA : 0xFFFFCDD2, t);
        px.text(c, "VAI!", cx + 6, cy - 5, 1, 0xFFFFFFFF);
    }

    static void bigStar(Canvas c, Pix px, float cx, float cy, float r, boolean on) {
        boolean hd = hd(c);
        float[] pts = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            pts[i * 2] = cx + (float) Math.cos(a) * rr;
            pts[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
        }
        float[] out = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0 ? r : r * 0.45f) + 1.4f;
            out[i * 2] = cx + (float) Math.cos(a) * rr;
            out[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
        }
        px.poly(c, Pix.OUTLINE, out);
        px.poly(c, on ? 0xFFFFD23A : 0xFF5D5D5D, pts);
        if (hd && on) px.circle(c, cx - r * 0.25f, cy - r * 0.25f, r * 0.2f, 0x88FFFFFF);
    }
}
