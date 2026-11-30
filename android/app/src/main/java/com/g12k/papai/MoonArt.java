package com.g12k.papai;

import android.graphics.Canvas;

/** Pixel art for the Moon stage: astronauts, rocket, rover, alien, flag, rocks, crystals, craters, meteors and the Earth. */
final class MoonArt {
    static final int SUIT = 0xFFF2F4F8, SUIT_SHADE = 0xFFC9D2E0, PACK = 0xFFB8BFCC, BOOT = 0xFF4A4E5C, GLOVE = 0xFF8FA0B8;
    static final int GLASS = 0xFFB5E0FF, SKIN = 0xFFF6CCA6, BOW = 0xFFDE202C;
    static final int MOON = 0xFFBDB8B2, MOON_LIGHT = 0xFFDAD6D0, MOON_DARK = 0xFF98938E, MOON_DEEP = 0xFF77726E;
    /** Hair colors in the order of Game.C_* (same as the driving scenes), and the boy. */
    static final int[] HAIR = {0xFF28201C, 0xFFF0CE78, 0xFF1C1A1E, 0xFF54341F, 0xFFECECEC, 0xFF964228, 0xFF6E4628, 0xFF2A2030, 0xFF6E4628};
    static final int KID_HAIR = 0xFF7A4A26;
    /** Suit stripe color of each companion (and of the boy). */
    static final int[] STRIPE = {0xFF2F7DE0, 0xFFB05AE0, 0xFF9B59D6, 0xFF2BB3A3, 0xFFFF9F43, 0xFF4CAF50, 0xFFE0402F, 0xFFE05AA8, 0xFFE0402F};
    static final int BOY_STRIPE = 0xFFFFD23F;

    private MoonArt() {
    }

    /** Longer hair for the grandmas, mom, aunt and Beatriz. */
    static boolean longHair(int who) {
        return who == Game.C_MAMAE || who == Game.C_VOVO_A || who == Game.C_VOVO_B || who == Game.C_TIA || who == Game.C_BIA;
    }

    /** A rect mirrored around cx: dx is the offset toward the front (the side the astronaut faces). */
    private static void mb(Canvas c, Pix px, float cx, int s, float dx, float y, float w, float h, int color, boolean outline) {
        float x = s > 0 ? cx + dx : cx - dx - w;
        x = Math.round(x);
        y = Math.round(y);
        if (outline) px.box(c, x, y, w, h, color);
        else px.rect(c, x, y, w, h, color);
    }

    /**
     * A little astronaut, about 14 wide and 31 tall, feet at fy. frame 0 stands, 1 and 2 walk, air spreads the legs and
     * raises the arms. The face and the hair show clearly through the round glass helmet.
     */
    static void astronaut(Canvas c, Pix px, float cx, float fy, int stripe, int hair, boolean bow, boolean longHair, int frame,
                          boolean air, boolean right) {
        int s = right ? 1 : -1;
        float sw = air ? 0 : frame == 1 ? 2 : frame == 2 ? -2 : 0;
        float a = air ? -5 : -4 + sw, b = air ? 2 : 1 - sw;
        float lift = air ? 2 : 0;
        // backpack with a stripe on top
        mb(c, px, cx, s, -9, fy - 20, 5, 12, PACK, true);
        mb(c, px, cx, s, -9, fy - 20, 5, 2, stripe, false);
        // legs and boots
        mb(c, px, cx, s, a, fy - 9 - lift, 4, 6, SUIT_SHADE, true);
        mb(c, px, cx, s, b, fy - 9 - lift, 4, 6, SUIT, true);
        mb(c, px, cx, s, a - 1, fy - 3 - lift, 5, 3, BOOT, true);
        mb(c, px, cx, s, b, fy - 3 - lift, 5, 3, BOOT, true);
        // body, stripe and a little control box
        mb(c, px, cx, s, -5, fy - 19, 10, 11, SUIT, true);
        mb(c, px, cx, s, -5, fy - 15, 10, 2, stripe, false);
        mb(c, px, cx, s, 1, fy - 18, 3, 3, GLOVE, false);
        mb(c, px, cx, s, 2, fy - 17, 1, 1, BOW, false);
        // front arm
        if (air) {
            mb(c, px, cx, s, 3, fy - 23, 6, 3, SUIT, true);
            mb(c, px, cx, s, 8, fy - 23, 2, 3, GLOVE, false);
        } else {
            float sa = frame == 1 ? 1 : frame == 2 ? -1 : 0;
            mb(c, px, cx, s, 2 + sa, fy - 18, 3, 7, SUIT_SHADE, true);
            mb(c, px, cx, s, 2 + sa, fy - 12, 3, 2, GLOVE, false);
        }
        // collar
        mb(c, px, cx, s, -3, fy - 21, 8, 2, SUIT_SHADE, true);
        helmet(c, px, cx + s * 1, fy - 24, s, hair, bow, longHair);
    }

    /** The round glass helmet: white shell, light blue glass, the hair and the face in it. */
    static void helmet(Canvas c, Pix px, float hx, float hy, int s, int hair, boolean bow, boolean longHair) {
        px.ball(c, hx, hy, 7, 0xFFEAF0F8);
        px.circle(c, hx + s * 0.8f, hy, 5.6f, GLASS);
        // hair: a cap over the top and the back of the head, longer for some
        px.circle(c, hx + s * 0.6f, hy - 0.8f, 4.7f, hair);
        if (longHair) {
            float rx = s > 0 ? hx - 5 : hx + 2;
            px.rect(c, Math.round(rx), Math.round(hy - 3), 3, 8, hair);
        }
        px.circle(c, hx + s * 1.8f, hy + 0.8f, 3.9f, SKIN);
        float ex = s > 0 ? hx + 1 : hx - 2;
        float ex2 = s > 0 ? hx + 4 : hx - 5;
        px.rect(c, Math.round(ex), Math.round(hy - 0.5f), 1, 2, Pix.OUTLINE);
        px.rect(c, Math.round(ex2), Math.round(hy - 0.5f), 1, 2, Pix.OUTLINE);
        px.rect(c, Math.round(s > 0 ? hx + 2 : hx - 4), Math.round(hy + 2.5f), 2, 1, 0xFFB03A2E);
        px.rect(c, Math.round(s > 0 ? hx + 0 : hx - 1), Math.round(hy + 1.5f), 1, 1, 0xFFF29A9A);
        // glass shine
        px.rect(c, Math.round(s > 0 ? hx + 3.5f : hx - 4.5f), Math.round(hy - 5), 1, 2, 0xCCFFFFFF);
        px.rect(c, Math.round(s > 0 ? hx + 4.5f : hx - 5.5f), Math.round(hy - 3), 1, 1, 0xCCFFFFFF);
        if (bow) {
            float bx = s > 0 ? hx - 3 : hx + 1;
            px.rect(c, Math.round(bx - 1), Math.round(hy - 7), 3, 3, BOW);
            px.rect(c, Math.round(bx + 3), Math.round(hy - 7), 3, 3, BOW);
            px.rect(c, Math.round(bx + 2), Math.round(hy - 6), 1, 1, 0xFF8E1018);
        }
    }

    /** One astronaut of the family: who is a Game.C_* value, or -1 for the boy. */
    static void member(Canvas c, Pix px, float cx, float fy, int who, int frame, boolean air, boolean right) {
        if (who < 0) {
            astronaut(c, px, cx, fy, BOY_STRIPE, KID_HAIR, false, false, frame, air, right);
        } else {
            astronaut(c, px, cx, fy, STRIPE[who], HAIR[who], who == Game.C_BIA, longHair(who), frame, air, right);
        }
    }

    /** The rocket, standing with its engine bottom at by. flame 0..1, door 0..1 (open), t for the flicker. */
    static void rocket(Canvas c, Pix px, float x, float by, float flame, float door, float t) {
        // flames under the engine
        if (flame > 0.02f) {
            float fl = flame * (26 + (float) Math.sin(t * 40) * 4);
            px.poly(c, Pix.OUTLINE, x - 7, by - 1, x + 7, by - 1, x, by + fl + 2);
            px.poly(c, 0xFFFF8A2B, x - 6, by - 1, x + 6, by - 1, x, by + fl);
            px.poly(c, 0xFFFFE05A, x - 3, by - 1, x + 3, by - 1, x, by + fl * 0.6f);
        }
        // landing legs
        px.line(c, x - 8, by - 8, x - 15, by + 1, 2, Pix.OUTLINE);
        px.line(c, x + 8, by - 8, x + 15, by + 1, 2, Pix.OUTLINE);
        px.line(c, x - 8, by - 8, x - 14, by, 1, 0xFF9AA3B2);
        px.line(c, x + 8, by - 8, x + 14, by, 1, 0xFF9AA3B2);
        // fins
        px.poly(c, Pix.OUTLINE, x - 8, by - 24, x - 18, by - 1, x - 8, by - 6);
        px.poly(c, BOW, x - 9, by - 21, x - 16, by - 3, x - 9, by - 8);
        px.poly(c, Pix.OUTLINE, x + 8, by - 24, x + 18, by - 1, x + 8, by - 6);
        px.poly(c, BOW, x + 9, by - 21, x + 16, by - 3, x + 9, by - 8);
        // nozzle, body, nose
        px.box(c, x - 5, by - 4, 10, 4, 0xFF5B6272);
        px.roundBox(c, x - 9, by - 52, 18, 49, 6, 0xFFF4F6FA);
        px.rect(c, x - 9, by - 40, 18, 2, BOW);
        px.rect(c, x - 9, by - 16, 18, 2, BOW);
        px.poly(c, Pix.OUTLINE, x - 10, by - 44, x, by - 68, x + 10, by - 44);
        px.poly(c, BOW, x - 8, by - 45, x, by - 65, x + 8, by - 45);
        px.rect(c, x - 6, by - 52, 2, 6, 0xFFF4F6FA);
        px.ball(c, x, by - 32, 4, 0xFF7FD0FF);
        px.rect(c, x - 2, by - 34, 2, 2, 0xFFFFFFFF);
        // door and ramp
        if (door > 0.02f) {
            px.box(c, x + 1, by - 22, 7, 14, 0xFF3A4660);
            px.rect(c, x + 2, by - 21, 2, 12, 0xFF55678A);
            float rw = 12 * door;
            px.poly(c, Pix.OUTLINE, x + 1, by - 8, x + 9, by - 8, x + 9 + rw, by + 1, x + 1, by + 1);
            px.poly(c, 0xFFA9B2C2, x + 2, by - 8, x + 8, by - 8, x + 8 + rw, by, x + 2, by);
        } else {
            px.box(c, x + 1, by - 22, 7, 14, 0xFFD9DEE8);
            px.rect(c, x + 6, by - 15, 1, 2, Pix.OUTLINE);
        }
    }

    /** The lunar rover: three wheels, an open seat and an antenna dish. x is the center, by the ground line. */
    static void rover(Canvas c, Pix px, float x, float by, float t, boolean moving) {
        float wob = moving ? (float) Math.sin(t * 24) * 0.8f : 0;
        by += wob;
        // antenna
        px.line(c, x - 16, by - 17, x - 16, by - 28, 1, Pix.OUTLINE);
        px.oval(c, x - 16, by - 29, 5, 3, 0xFFE8ECF4);
        px.rect(c, x - 16, by - 31, 1, 2, 0xFFFFD23F);
        // body
        px.box(c, x - 21, by - 17, 42, 7, 0xFFD8DDE8);
        px.rect(c, x - 21, by - 13, 42, 2, 0xFFFF8A2B);
        px.box(c, x + 14, by - 22, 8, 6, 0xFFB5E0FF);
        px.rect(c, x + 15, by - 21, 2, 2, 0xFFFFFFFF);
        // wheels
        for (int i = -1; i <= 1; i++) {
            float wx = x + i * 15;
            px.ball(c, wx, by - 5, 5, 0xFF3A3F4C);
            px.circle(c, wx, by - 5, 2, 0xFFB8BFCC);
            if (moving) px.rect(c, wx + (float) Math.cos(t * 20 + i) * 3 - 0.5f, by - 5 + (float) Math.sin(t * 20 + i) * 3 - 0.5f, 1, 1, 0xFFFFFFFF);
        }
    }

    /** A polygon with a 1 pixel dark outline. */
    private static void polyO(Canvas c, Pix px, int color, float... xy) {
        float[] o = new float[xy.length];
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                for (int i = 0; i < xy.length; i += 2) {
                    o[i] = xy[i] + dx;
                    o[i + 1] = xy[i + 1] + dy;
                }
                px.poly(c, Pix.OUTLINE, o);
            }
        }
        px.poly(c, color, xy);
    }

    /**
     * The moon truck: an original futuristic silver pickup made of flat steel panels with sharp angles, a light bar across
     * the front, big chunky wheels and a covered bed. x is the center, by the ground line. who lists the people in the cab
     * (Game.C_* or -1 for the boy), left to right: their heads show through the window. Empty when parked.
     */
    static void truck(Canvas c, Pix px, float x, float by, float t, boolean moving, int[] who) {
        float wob = moving ? (float) Math.sin(t * 26) * 0.6f : 0;
        by += wob;
        // covered bed with sharp angles and ridges
        polyO(c, px, 0xFFB9C3CE, x - 31, by - 9, x - 31, by - 27, x - 8, by - 31, x - 4, by - 9);
        px.poly(c, 0xFFD9E1EA, x - 30, by - 26, x - 8, by - 30, x - 9, by - 27, x - 30, by - 24);
        px.rect(c, x - 22, by - 24, 1, 14, 0xFF8E9AA8);
        px.rect(c, x - 14, by - 25, 1, 15, 0xFF8E9AA8);
        // cab: flat panels, steep windshield, low angular hood
        polyO(c, px, 0xFFD0D8E0, x - 4, by - 9, x - 4, by - 31, x + 4, by - 40, x + 14, by - 40, x + 24, by - 27, x + 31, by - 24, x + 31, by - 9);
        px.poly(c, 0xFFEEF3F8, x + 24, by - 27, x + 31, by - 24, x + 22, by - 24);
        px.poly(c, 0xFF8E9AA8, x - 4, by - 15, x + 31, by - 15, x + 31, by - 9, x - 4, by - 9);
        px.rect(c, x - 4, by - 15, 35, 1, 0xFFEEF3F8);
        // window with the heads inside
        px.poly(c, 0xFF2A3A55, x - 1, by - 27, x - 1, by - 31, x + 5, by - 38, x + 13, by - 38, x + 21, by - 27);
        c.save();
        c.clipRect(x - 1, by - 38, x + 19, by - 27);
        int n = who == null ? 0 : who.length;
        float[] hx = n == 3 ? new float[]{x + 1, x + 8, x + 15} : new float[]{x + 4, x + 13};
        for (int i = 0; i < n && i < hx.length; i++) {
            int w = who[i];
            int hair = w < 0 ? KID_HAIR : HAIR[w];
            helmet(c, px, hx[i], by - 32, 1, hair, w == Game.C_BIA, w >= 0 && longHair(w));
        }
        c.restore();
        px.poly(c, 0x33B5E0FF, x - 1, by - 27, x - 1, by - 31, x + 5, by - 38, x + 13, by - 38, x + 21, by - 27);
        px.line(c, x + 10, by - 37, x + 17, by - 28, 1, 0x66FFFFFF);
        // light bar across the front, and a roof bar
        px.box(c, x + 23, by - 22, 9, 3, 0xFFFFF6B0);
        px.rect(c, x + 5, by - 42, 10, 2, 0xFFFFF6B0);
        if (moving) px.oval(c, x + 36, by - 20, 5, 3, 0x66FFF6B0);
        px.rect(c, x - 31, by - 20, 2, 4, 0xFFE0402F);
        // chunky wheels with dark arches
        for (int i = -1; i <= 1; i += 2) {
            float wx = x + i * 20;
            px.circle(c, wx, by - 7, 9, 0xFF3A4452);
            px.ball(c, wx, by - 7, 7, 0xFF2E323C);
            px.circle(c, wx, by - 7, 3, 0xFFC0C8D2);
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2 + (moving ? t * 18 : 0);
                px.rect(c, wx + (float) Math.cos(a) * 5.5f - 0.5f, by - 7 + (float) Math.sin(a) * 5.5f - 0.5f, 1, 1, 0xFF5A6474);
            }
        }
    }

    /** A friendly little green alien peeking out of a crater: bob 0..1 how far out, waving when wave > 0. */
    static void alien(Canvas c, Pix px, float x, float gy, float bob, boolean wave, float t) {
        float up = 3 + bob * 9;
        float hy = gy + 4 - up;
        // antennae
        px.line(c, x - 3, hy - 5, x - 5, hy - 10, 1, Pix.OUTLINE);
        px.line(c, x + 3, hy - 5, x + 5, hy - 10, 1, Pix.OUTLINE);
        px.ball(c, x - 5, hy - 10, 1.5f, 0xFFFFD23F);
        px.ball(c, x + 5, hy - 10, 1.5f, 0xFFFFD23F);
        // head and eyes
        px.ball(c, x, hy, 7, 0xFF7CDB5E);
        px.oval(c, x - 3, hy - 1, 2.2f, 3, 0xFFFFFFFF);
        px.oval(c, x + 3, hy - 1, 2.2f, 3, 0xFFFFFFFF);
        px.rect(c, x - 3, hy - 1, 1, 2, Pix.OUTLINE);
        px.rect(c, x + 3, hy - 1, 1, 2, Pix.OUTLINE);
        px.rect(c, x - 2, hy + 3, 4, 1, 0xFFB03A2E);
        // waving hand
        if (wave) {
            float hx = x + 9 + (float) Math.sin(t * 12) * 2;
            px.ball(c, hx, hy - 3 + (float) Math.cos(t * 12) * 1.5f, 2, 0xFF7CDB5E);
        }
    }

    /** The flag: pole at x with its base at gy, the colorful flag waves with the star on it. height 0..1 how far it is raised. */
    static void flag(Canvas c, Pix px, float x, float gy, float height, float t) {
        float top = gy - 6 - 34 * height;
        px.rect(c, x - 1, top, 2, gy - top, Pix.OUTLINE);
        px.rect(c, x, top + 1, 1, gy - top - 1, 0xFFE8ECF4);
        px.ball(c, x, top - 1, 1.5f, 0xFFFFD23F);
        if (height > 0.4f) {
            float fy = top + 2, w = 20, h = 12;
            for (int i = 0; i < 4; i++) {
                float sx = x + 1 + i * (w / 4);
                float wy = (float) Math.sin(t * 5 + i) * 1.2f;
                px.rect(c, sx - 0.5f, fy + wy - 1, w / 4 + 1, h + 2, Pix.OUTLINE);
            }
            for (int i = 0; i < 4; i++) {
                float sx = x + 1 + i * (w / 4);
                float wy = (float) Math.sin(t * 5 + i) * 1.2f;
                px.rect(c, sx, fy + wy, w / 4, h / 3, 0xFFE0402F);
                px.rect(c, sx, fy + wy + h / 3, w / 4, h / 3, 0xFFFFD23F);
                px.rect(c, sx, fy + wy + 2 * h / 3, w / 4, h / 3, 0xFF2F7DE0);
            }
            px.sprite(c, px.star, x + 8, fy + 3 + (float) Math.sin(t * 5 + 1.5f) * 1.2f, 1);
        }
        px.oval(c, x, gy, 5, 2, MOON_DEEP);
    }

    static void rock(Canvas c, Pix px, float x, float gy, int variant) {
        float w = 5 + variant % 3 * 1.5f;
        px.poly(c, Pix.OUTLINE, x - w - 1, gy + 1, x - w + 1, gy - 6, x + 1, gy - 8, x + w, gy - 4, x + w + 1, gy + 1);
        px.poly(c, 0xFF8E8A88, x - w, gy, x - w + 1.5f, gy - 5, x + 0.5f, gy - 7, x + w - 0.5f, gy - 3.5f, x + w, gy);
        px.rect(c, x - w + 2, gy - 5, 2, 2, 0xFFB5B1AE);
        px.rect(c, x + 1, gy - 2, 2, 1, 0xFF6E6A68);
    }

    /** A shiny crystal cluster with a twinkle. */
    static void crystal(Canvas c, Pix px, float x, float gy, float t, int color) {
        px.poly(c, Pix.OUTLINE, x - 5, gy + 1, x - 4, gy - 8, x - 1, gy - 14, x + 2, gy - 8, x + 3, gy + 1);
        px.poly(c, color, x - 4, gy, x - 3, gy - 7.5f, x - 1, gy - 12, x + 1, gy - 7.5f, x + 2, gy);
        px.poly(c, Pix.OUTLINE, x + 1, gy + 1, x + 2, gy - 6, x + 5, gy - 10, x + 8, gy - 5, x + 8, gy + 1);
        px.poly(c, 0xFFFFFFFF & (color | 0x00606060), x + 2, gy, x + 3, gy - 5.5f, x + 5, gy - 8, x + 7, gy - 4.5f, x + 7, gy);
        px.rect(c, x - 2, gy - 9, 1, 4, 0xFFFFFFFF);
        float tw = (float) Math.sin(t * 6 + x);
        if (tw > 0.2f) {
            px.rect(c, x + 4, gy - 14, 1, 3, 0xFFFFFFFF);
            px.rect(c, x + 3, gy - 13, 3, 1, 0xFFFFFFFF);
        }
    }

    /** A low floating meteor: a tumbling brown rock with a little fire tail to the right. */
    static void meteor(Canvas c, Pix px, float x, float y, float t) {
        float f = (float) Math.sin(t * 14);
        px.poly(c, 0xFFFF8A2B, x + 4, y - 3, x + 15 + f * 2, y, x + 4, y + 3);
        px.poly(c, 0xFFFFE05A, x + 4, y - 1.5f, x + 10 + f, y, x + 4, y + 1.5f);
        px.ball(c, x, y, 6, 0xFF8A5A3C);
        px.rect(c, x - 3, y - 3, 3, 2, 0xFFB0805C);
        px.rect(c, x + 1, y + 1, 2, 2, 0xFF5E3A24);
        px.rect(c, x - 4, y + 2, 2, 1, 0xFF5E3A24);
    }

    /** A crater on the ground: dark inside, a light rim. x0..x1 is the span, gy the ground line. */
    static void crater(Canvas c, Pix px, float x0, float x1, float gy) {
        float cx = (x0 + x1) / 2f, rx = (x1 - x0) / 2f;
        px.oval(c, cx, gy + 5, rx + 2, 7, MOON_LIGHT);
        px.oval(c, cx, gy + 6, rx, 6, MOON_DEEP);
        px.oval(c, cx, gy + 8, rx - 3, 4, 0xFF5E5A57);
        px.rect(c, cx - rx + 2, gy + 3, rx, 1, MOON_DARK);
    }

    /** The Earth, big and blue: oceans, green land, white clouds. */
    static void earth(Canvas c, Pix px, float cx, float cy, float r) {
        px.ball(c, cx, cy, r, 0xFF2E7BD6);
        c.save();
        c.clipRect(cx - r, cy - r, cx + r, cy + r);
        px.oval(c, cx - r * 0.35f, cy - r * 0.2f, r * 0.45f, r * 0.35f, 0xFF4CAF50);
        px.oval(c, cx + r * 0.4f, cy + r * 0.3f, r * 0.3f, r * 0.45f, 0xFF4CAF50);
        px.oval(c, cx + r * 0.1f, cy - r * 0.65f, r * 0.5f, r * 0.12f, 0xFFFFFFFF);
        px.oval(c, cx - r * 0.3f, cy + r * 0.55f, r * 0.45f, r * 0.1f, 0xFFFFFFFF);
        px.oval(c, cx + r * 0.5f, cy - r * 0.05f, r * 0.25f, r * 0.08f, 0xFFFFFFFF);
        c.restore();
        px.rect(c, cx - r * 0.6f, cy - r * 0.7f, 3, 2, 0x88FFFFFF);
    }

    /** A pair of small boot prints. */
    static void footprint(Canvas c, Pix px, float x, float gy, boolean flip) {
        float o = flip ? 1 : 0;
        px.rect(c, x - 2, gy + 3 + o, 4, 2, MOON_DARK);
        px.rect(c, x - 1, gy + 3 + o, 2, 1, MOON_DEEP);
    }

    /** A dust puff. */
    static void dust(Canvas c, Pix px, float x, float y, float r, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        px.circle(c, x, y, r, (a << 24) | 0xE4E0DA);
    }

    /** A small up arrow (a "tap" hint). */
    static void upArrow(Canvas c, Pix px, float x, float y, int color) {
        px.poly(c, Pix.OUTLINE, x - 7, y + 1, x + 7, y + 1, x, y - 8);
        px.poly(c, color, x - 5, y, x + 5, y, x, y - 6);
        px.rect(c, x - 2, y, 4, 6, Pix.OUTLINE);
        px.rect(c, x - 1, y, 2, 5, color);
    }

    /** A trampoline pad on a crater rim: a round springy cushion with a bright top; squash 1 is fully pressed. */
    static void pad(Canvas c, Pix px, float x, float gy, float squash, float t) {
        float sq = squash * 2.5f;
        float glow = 0.5f + 0.5f * (float) Math.sin(t * 6 + x);
        px.rect(c, x - 5, gy - 3 + sq, 2, 3 - sq, Pix.OUTLINE);
        px.rect(c, x + 3, gy - 3 + sq, 2, 3 - sq, Pix.OUTLINE);
        px.oval(c, x, gy - 4 + sq, 9, 4 - sq * 0.4f, Pix.OUTLINE);
        px.oval(c, x, gy - 4 + sq, 8, 3 - sq * 0.4f, 0xFFE0402F);
        px.oval(c, x, gy - 5 + sq, 6, 1.5f, glow > 0.5f ? 0xFFFFD23F : 0xFFFFA63F);
        px.rect(c, x - 3, gy - 6 + sq, 2, 1, 0xFFFFFFFF);
    }

    /** The racing alien, full body, running (frame by t) or cheering when still: x center, gy ground line. */
    static void alienRunner(Canvas c, Pix px, float x, float gy, float t, boolean running, boolean cheer) {
        float hop = running ? Math.abs((float) Math.sin(t * 14)) * 3 : 0;
        float by = gy - hop;
        float leg = running ? (float) Math.sin(t * 14) * 3 : 0;
        px.rect(c, x - 4 - leg, by - 4, 3, 5, Pix.OUTLINE);
        px.rect(c, x + 1 + leg, by - 4, 3, 5, Pix.OUTLINE);
        px.rect(c, x - 3 - leg, by - 4, 2, 4, 0xFF5BB845);
        px.rect(c, x + 1 + leg, by - 4, 2, 4, 0xFF5BB845);
        px.ball(c, x, by - 9, 5, 0xFFB03AE0);
        px.ball(c, x, by - 10, 4, 0xFFD27CF0);
        float hy = by - 18;
        px.line(c, x - 3, hy - 5, x - 5, hy - 10, 1, Pix.OUTLINE);
        px.line(c, x + 3, hy - 5, x + 5, hy - 10, 1, Pix.OUTLINE);
        px.ball(c, x - 5, hy - 10, 1.5f, 0xFFFFD23F);
        px.ball(c, x + 5, hy - 10, 1.5f, 0xFFFFD23F);
        px.ball(c, x, hy, 7, 0xFF7CDB5E);
        px.oval(c, x - 3, hy - 1, 2.2f, 3, 0xFFFFFFFF);
        px.oval(c, x + 3, hy - 1, 2.2f, 3, 0xFFFFFFFF);
        px.rect(c, x - 2, hy - 1, 1, 2, Pix.OUTLINE);
        px.rect(c, x + 4, hy - 1, 1, 2, Pix.OUTLINE);
        px.rect(c, x - 2, hy + 3, 4, 1, 0xFFB03A2E);
        float arm = cheer ? -6 + (float) Math.sin(t * 12) * 2 : (running ? (float) Math.cos(t * 14) * 3 : 0);
        px.ball(c, x + 7, by - 9 + arm, 2, 0xFF7CDB5E);
        px.ball(c, x - 7, by - 9 - arm * (cheer ? 1 : 1), 2, 0xFF7CDB5E);
    }

    /** A finish line: two poles with a checkered banner. */
    static void finishLine(Canvas c, Pix px, float x, float gy, float t) {
        px.rect(c, x - 13, gy - 34, 2, 36, Pix.OUTLINE);
        px.rect(c, x + 11, gy - 34, 2, 36, Pix.OUTLINE);
        px.rect(c, x - 12, gy - 33, 1, 35, 0xFFE8ECF4);
        px.rect(c, x + 12, gy - 33, 1, 35, 0xFFE8ECF4);
        px.rect(c, x - 12, gy - 35, 25, 8, Pix.OUTLINE);
        for (int i = 0; i < 12; i++) {
            float wy = (float) Math.sin(t * 5 + i) * 0.5f;
            px.rect(c, x - 11 + i * 2, gy - 34 + wy, 2, 3, i % 2 == 0 ? 0xFFFFFFFF : 0xFF22252E);
            px.rect(c, x - 11 + i * 2, gy - 31 + wy, 2, 3, i % 2 == 0 ? 0xFF22252E : 0xFFFFFFFF);
        }
    }

    /** The giant crystal of the cave: tall, glowing, with a bright twinkle. */
    static void bigCrystal(Canvas c, Pix px, float x, float gy, float t) {
        float g = 0.5f + 0.5f * (float) Math.sin(t * 4);
        px.circle(c, x, gy - 14, 18 + g * 3, 0x33FF8AF0);
        px.poly(c, Pix.OUTLINE, x - 13, gy + 1, x - 11, gy - 14, x - 5, gy - 28, x, gy - 40, x + 6, gy - 26, x + 11, gy - 12, x + 13, gy + 1);
        px.poly(c, 0xFFE05AE8, x - 11, gy, x - 9, gy - 13, x - 4, gy - 27, x, gy - 37, x + 4, gy - 25, x + 9, gy - 11, x + 11, gy);
        px.poly(c, 0xFFF59AF5, x, gy - 37, x + 4, gy - 25, x + 9, gy - 11, x + 11, gy, x + 1, gy);
        px.rect(c, x - 6, gy - 24, 2, 12, 0xFFFFFFFF);
        px.rect(c, x - 7, gy - 8, 2, 4, 0xFFFFFFFF);
        if (g > 0.4f) {
            px.rect(c, x + 2, gy - 34, 1, 5, 0xFFFFFFFF);
            px.rect(c, x, gy - 32, 5, 1, 0xFFFFFFFF);
        }
    }
}
