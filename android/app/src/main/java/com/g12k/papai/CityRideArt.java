package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Drawing helpers for the city ride stage: the five vehicles with their riders, obstacles, ramps, pickups, icons for the city
 * words and the shop signs. Pix shapes and the game sprites only, no brands.
 */
final class CityRideArt {
    static final int SKIN = 0xFFF6CCA6, DARK = 0xFF3A3F4A, GREY = 0xFF9AA0A8, SILVER = 0xFFE8EEF4, WHITE = 0xFFFFFFFF;
    static final int RED = 0xFFE23B3B, BLUE = 0xFF2E7BE0, YELLOW = 0xFFFFD43B, GREEN = 0xFF3FA84A, ORANGE = 0xFFFF7A1A;
    static final int BROWN = 0xFF8A5A33, TIRE = 0xFF2B2B33, PANTS = 0xFF3A5A9A, SHORTS = 0xFF4A7BE0;

    private CityRideArt() {
    }

    static int hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7fffffff;
    }

    // ---------------------------------------------------------------- people

    /** The companion sprites to draw: one, or Pedro and Beatriz in the trio. */
    static Bitmap[] people(Pix px, int companion) {
        if (companion == Game.C_TRIO) return new Bitmap[]{px.comp[Game.C_PEDRO][0], px.comp[Game.C_BIA][0]};
        return new Bitmap[]{px.comp[companion][0]};
    }

    /** The sprite from its top down to the hip line, as if sitting: frac is how much of the sprite shows. Returns the head top y. */
    static float torso(Pix px, Canvas c, Bitmap b, float cx, float hipY, float frac) {
        float bw = b.getWidth(), bh = b.getHeight();
        float top = hipY - frac * bh;
        c.save();
        c.clipRect(cx - bw, top - 4, cx + bw, hipY);
        px.sprite(c, b, cx - bw / 2f, top, 1);
        c.restore();
        return top;
    }

    /** A sprite seen through a window: only the part inside the clip box shows. */
    static void peek(Pix px, Canvas c, Bitmap b, float cx, float top, float cl, float ct, float cr, float cb) {
        c.save();
        c.clipRect(cl, ct, cr, cb);
        px.sprite(c, b, cx - b.getWidth() / 2f, top, 1);
        c.restore();
    }

    static void helmet(Pix px, Canvas c, float cx, float top, int color) {
        px.poly(c, Pix.OUTLINE, cx - 6.5f, top + 6.5f, cx - 6.5f, top + 1.5f, cx - 3.5f, top - 1.5f, cx + 3.5f, top - 1.5f, cx + 6.5f, top + 1.5f, cx + 6.5f, top + 6.5f);
        px.poly(c, color, cx - 5.5f, top + 5.5f, cx - 5.5f, top + 2, cx - 3, top - 0.5f, cx + 3, top - 0.5f, cx + 5.5f, top + 2, cx + 5.5f, top + 5.5f);
        px.rect(c, cx - 3, top + 1, 3, 1, 0x88FFFFFF);
        px.rect(c, cx + 1, top + 4, 5, 1.5f, 0xFF2A3A5A);
    }

    static void leg(Pix px, Canvas c, float hx, float hy, float fx, float fy, int pants) {
        float mx = (hx + fx) / 2f + 3f, my = (hy + fy) / 2f - 1f;
        px.line(c, hx, hy, mx, my, 3.4f, Pix.OUTLINE);
        px.line(c, mx, my, fx, fy, 3.4f, Pix.OUTLINE);
        px.line(c, hx, hy, mx, my, 2f, pants);
        px.line(c, mx, my, fx, fy, 2f, pants);
        px.rect(c, fx - 1.5f, fy - 1, 4, 2.5f, 0xFFE8E8F0);
    }

    static void arm(Pix px, Canvas c, float sx, float sy, float hx, float hy) {
        px.line(c, sx, sy, hx, hy, 3f, Pix.OUTLINE);
        px.line(c, sx, sy, hx, hy, 1.6f, SKIN);
    }

    // ---------------------------------------------------------------- wheels

    static void wheel(Pix px, Canvas c, float cx, float cy, float r, float ang) {
        px.ball(c, cx, cy, r, TIRE);
        px.circle(c, cx, cy, r - 1.8f, 0xFFC9CED8);
        for (int i = 0; i < 3; i++) {
            double a = ang + i * Math.PI / 3;
            float dx = (float) Math.cos(a) * (r - 1.8f), dy = (float) Math.sin(a) * (r - 1.8f);
            px.line(c, cx - dx, cy - dy, cx + dx, cy + dy, 1, 0xFF6A707C);
        }
        px.circle(c, cx, cy, 1.2f, DARK);
    }

    /** A huge knobby tire: bumps on the outside, a bright rim, bolts. */
    static void bigWheel(Pix px, Canvas c, float cx, float cy, float r, float ang, int rim) {
        for (int i = 0; i < 12; i++) {
            double a = ang + i * Math.PI / 6;
            px.circle(c, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, 2.2f, Pix.OUTLINE);
        }
        px.ball(c, cx, cy, r, TIRE);
        for (int i = 0; i < 12; i++) {
            double a = ang + i * Math.PI / 6;
            px.circle(c, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, 1.2f, 0xFF4A4A56);
        }
        px.ball(c, cx, cy, r * 0.52f, rim);
        for (int i = 0; i < 5; i++) {
            double a = ang + i * Math.PI * 2 / 5;
            px.circle(c, cx + (float) Math.cos(a) * r * 0.3f, cy + (float) Math.sin(a) * r * 0.3f, 1f, DARK);
        }
        px.circle(c, cx, cy, 1.5f, DARK);
    }

    static void frameLine(Pix px, Canvas c, float x1, float y1, float x2, float y2, int color) {
        px.line(c, x1, y1, x2, y2, 3.2f, Pix.OUTLINE);
        px.line(c, x1, y1, x2, y2, 1.8f, color);
    }

    // ---------------------------------------------------------------- vehicles

    /** Draws the vehicle of the stage with everybody riding it. cx is the middle, gy the ground, the vehicle floats h above. */
    static void ride(Pix px, Canvas c, CityRideStage s, float cx, float gy) {
        float y0 = gy - s.h;
        float rot = (float) Math.toDegrees(s.spin());
        float tilt = s.wobbleT > 0 ? (float) Math.sin(s.wobbleT * 30f) * 7f : 0f;
        if (s.vehicle == CityRideStage.TRICYCLE) runner(px, c, s, cx, gy);
        else if (s.game.companion == Game.C_TRIO && (s.vehicle == CityRideStage.BIKE || s.vehicle == CityRideStage.MOTORBIKE)) runnerBehind(px, c, s, cx, gy);
        c.save();
        c.rotate(-rot + tilt, cx, y0 - 14);
        switch (s.vehicle) {
            case CityRideStage.BIKE:
                bike(px, c, s, cx, y0);
                break;
            case CityRideStage.TRICYCLE:
                tricycle(px, c, s, cx, y0);
                break;
            case CityRideStage.MOTORBIKE:
                motorbike(px, c, s, cx, y0);
                break;
            case CityRideStage.MONSTER_TRUCK:
                monsterTruck(px, c, s, cx, y0);
                break;
            default:
                superPickup(px, c, s, cx, y0);
                break;
        }
        c.restore();
    }

    /** The companion running next to the tricycle. */
    private static void runner(Pix px, Canvas c, CityRideStage s, float cx, float gy) {
        Bitmap[] who = people(px, s.game.companion);
        boolean step = ((int) (s.pedal * 0.9f)) % 2 == 0;
        float x = cx - 34;
        for (int i = 0; i < who.length; i++) {
            Bitmap b = step ? px.comp[who.length == 2 ? (i == 0 ? Game.C_PEDRO : Game.C_BIA) : s.game.companion][1] : who[i];
            float bob = step ? 0 : -1;
            px.sprite(c, b, x - b.getWidth() / 2f, gy + 4 - b.getHeight() + bob, 1);
            x -= 17;
        }
    }

    /** In the trio Beatriz runs behind the bike or the motorbike. */
    private static void runnerBehind(Pix px, Canvas c, CityRideStage s, float cx, float gy) {
        boolean step = ((int) (s.pedal * 0.9f)) % 2 == 0;
        Bitmap b = step ? px.comp[Game.C_BIA][1] : px.comp[Game.C_BIA][0];
        px.sprite(c, b, cx - 40 - b.getWidth() / 2f, gy + 4 - b.getHeight() + (step ? 0 : -1), 1);
    }

    private static void bike(Pix px, Canvas c, CityRideStage s, float cx, float y0) {
        Bitmap[] who = people(px, s.game.companion);
        float ang = s.pedal * 0.5f, pa = s.pedal;
        float px0 = cx - 1, py0 = y0 - 6;
        wheel(px, c, cx - 10, y0 - 6, 6, ang);
        // child seat over the rear wheel
        px.roundBox(c, cx - 19, y0 - 19, 10, 3, 1, 0xFF3A8EDA);
        px.rect(c, cx - 20, y0 - 27, 2, 9, 0xFF3A8EDA);
        float boyHip = y0 - 19;
        torso(px, c, px.kid0, cx - 14, boyHip, 0.6f);
        leg(px, c, cx - 13, boyHip - 1, cx - 9, y0 - 9, SHORTS);
        // frame
        frameLine(px, c, cx - 10, y0 - 6, px0, py0, RED);
        frameLine(px, c, px0, py0, cx - 4, y0 - 17, RED);
        frameLine(px, c, cx - 4, y0 - 17, cx - 10, y0 - 6, RED);
        frameLine(px, c, cx - 4, y0 - 17, cx + 7, y0 - 17, RED);
        frameLine(px, c, px0, py0, cx + 7, y0 - 17, RED);
        frameLine(px, c, cx + 7, y0 - 17, cx + 10, y0 - 6, RED);
        frameLine(px, c, cx + 7, y0 - 18, cx + 9, y0 - 21, DARK);
        px.rect(c, cx + 8, y0 - 22, 5, 2, DARK);
        px.rect(c, cx - 7, y0 - 19, 6, 2, DARK);
        // companion pedaling: the far leg first
        float hipX = cx - 4, hipY = y0 - 18;
        float fx1 = px0 + (float) Math.cos(pa) * 4f, fy1 = py0 + (float) Math.sin(pa) * 4f;
        float fx2 = px0 - (float) Math.cos(pa) * 4f, fy2 = py0 - (float) Math.sin(pa) * 4f;
        leg(px, c, hipX, hipY, fx2, fy2, 0xFF2A4476);
        torso(px, c, who[0], hipX, hipY, 0.6f);
        arm(px, c, hipX + 2, hipY - 9, cx + 9, y0 - 21);
        leg(px, c, hipX, hipY, fx1, fy1, PANTS);
        wheel(px, c, cx + 10, y0 - 6, 6, ang);
    }

    private static void tricycle(Pix px, Canvas c, CityRideStage s, float cx, float y0) {
        float ang = s.pedal * 0.5f, pa = s.pedal * 0.9f;
        float fx = cx + 10, fy = y0 - 8;
        wheel(px, c, cx - 13, y0 - 4, 4, ang);
        wheel(px, c, cx - 9, y0 - 4, 4, ang);
        frameLine(px, c, cx - 11, y0 - 4, cx - 4, y0 - 13, 0xFFE8A030);
        frameLine(px, c, cx - 4, y0 - 13, fx - 1, y0 - 15, 0xFFE8A030);
        frameLine(px, c, fx - 1, y0 - 15, fx, fy, 0xFFE8A030);
        frameLine(px, c, fx - 1, y0 - 15, fx + 1, y0 - 20, DARK);
        px.rect(c, fx - 1, y0 - 22, 6, 2, DARK);
        px.rect(c, cx - 8, y0 - 15, 7, 2, DARK);
        float hipX = cx - 3, hipY = y0 - 15;
        float f1x = fx + (float) Math.cos(pa) * 3.5f, f1y = fy + (float) Math.sin(pa) * 3.5f;
        float f2x = fx - (float) Math.cos(pa) * 3.5f, f2y = fy - (float) Math.sin(pa) * 3.5f;
        leg(px, c, hipX, hipY, f2x, f2y, 0xFF3560C0);
        torso(px, c, px.kid0, hipX, hipY, 0.62f);
        arm(px, c, hipX + 2, hipY - 8, fx + 3, y0 - 21);
        leg(px, c, hipX, hipY, f1x, f1y, SHORTS);
        wheel(px, c, fx, fy, 8, -ang * 0.75f);
    }

    private static void motorbike(Pix px, Canvas c, CityRideStage s, float cx, float y0) {
        Bitmap[] who = people(px, s.game.companion);
        float ang = s.pedal * 0.7f;
        wheel(px, c, cx - 13, y0 - 5, 5, ang);
        // body and seat
        px.roundBox(c, cx - 17, y0 - 15, 17, 7, 3, 0xFFE8A030);
        px.roundBox(c, cx - 16, y0 - 17, 15, 3, 1, 0xFF2B2B33);
        px.roundBox(c, cx - 9, y0 - 10, 20, 3, 1, 0xFFC87A1A);
        px.rect(c, cx - 20, y0 - 11, 4, 2, GREY);
        // boy behind
        float boyHip = y0 - 16;
        torso(px, c, px.kid0, cx - 10, boyHip, 0.6f);
        leg(px, c, cx - 9, boyHip - 1, cx - 3, y0 - 10, SHORTS);
        float top = boyHip - 0.6f * px.kid0.getHeight();
        helmet(px, c, cx - 10, top, RED);
        // companion in front
        float hipY = y0 - 16;
        torso(px, c, who[0], cx + 2, hipY, 0.6f);
        leg(px, c, cx + 2, hipY - 1, cx + 7, y0 - 10, PANTS);
        helmet(px, c, cx + 2, hipY - 0.6f * who[0].getHeight(), YELLOW);
        // steering column, handlebar, front wheel
        frameLine(px, c, cx + 11, y0 - 10, cx + 13, y0 - 26, 0xFFC87A1A);
        px.rect(c, cx + 10, y0 - 28, 7, 2, DARK);
        arm(px, c, cx + 4, hipY - 9, cx + 12, y0 - 27);
        px.ball(c, cx + 16, y0 - 21, 2, 0xFFFFF2A0);
        wheel(px, c, cx + 13, y0 - 5, 5, ang);
        px.roundBox(c, cx + 8, y0 - 13, 10, 3, 1, 0xFFE8A030);
    }

    private static void monsterTruck(Pix px, Canvas c, CityRideStage s, float cx, float y0) {
        Bitmap[] who = people(px, s.game.companion);
        float ang = s.pedal * 0.18f;
        int body = BLUE;
        px.rect(c, cx - 19, y0 - 14, 38, 4, GREY);
        bigWheel(px, c, cx - 19, y0 - 11, 11, ang, 0xFFFFD43B);
        // body
        px.roundBox(c, cx - 28, y0 - 29, 56, 11, 3, body);
        px.roundBox(c, cx + 8, y0 - 34, 20, 8, 3, body);
        px.roundBox(c, cx - 17, y0 - 47, 28, 21, 4, body);
        px.rect(c, cx - 14, y0 - 44, 23, 14, 0xFF9AD8F0);
        // everybody looks out of the window
        peek(px, c, who[0], cx - 7, y0 - 43, cx - 14, y0 - 44, cx + 9, y0 - 31);
        peek(px, c, px.kid0, cx + 3, y0 - 41, cx - 14, y0 - 44, cx + 9, y0 - 31);
        px.rect(c, cx - 14, y0 - 31, 23, 1, Pix.OUTLINE);
        px.line(c, cx - 11, y0 - 43, cx - 6, y0 - 38, 1, 0x88FFFFFF);
        // flames on the side
        px.poly(c, ORANGE, cx - 26, y0 - 20, cx - 16, y0 - 27, cx - 18, y0 - 22, cx - 8, y0 - 27, cx - 11, y0 - 21, cx - 2, y0 - 26, cx - 6, y0 - 20);
        px.poly(c, YELLOW, cx - 24, y0 - 20, cx - 16, y0 - 24, cx - 17, y0 - 21, cx - 9, y0 - 24, cx - 11, y0 - 20);
        // light bar, exhausts, bumper
        for (int i = 0; i < 5; i++) px.rect(c, cx - 14 + i * 5, y0 - 50, 3, 3, ((int) (s.time * 6) + i) % 2 == 0 ? 0xFFFFE27A : WHITE);
        px.box(c, cx - 25, y0 - 48, 3, 18, DARK);
        px.box(c, cx - 22, y0 - 45, 3, 15, SILVER);
        px.box(c, cx + 27, y0 - 26, 4, 7, SILVER);
        px.ball(c, cx + 26, y0 - 31, 2, 0xFFFFF2A0);
        if (s.game.companion == Game.C_TRIO) {
            Bitmap bia = px.comp[Game.C_BIA][0];
            px.sprite(c, bia, cx + 18 - bia.getWidth() / 2f, y0 - 34 - bia.getHeight(), 1);
            waver(px, c, bia, cx + 18, y0 - 34, s.time);
        }
        bigWheel(px, c, cx + 19, y0 - 11, 11, ang, 0xFFFFD43B);
    }

    private static void superPickup(Pix px, Canvas c, CityRideStage s, float cx, float y0) {
        boolean trio = s.game.companion == Game.C_TRIO;
        Bitmap driver = trio ? px.comp[Game.C_PEDRO][0] : px.comp[s.game.companion][0];
        int paint = s.paint == 0 ? 0xFFD62828 : 0xFF7E8DA8, shine = s.paint == 0 ? 0xFFFF7A7A : 0xFFD8E2F4;
        float ang = s.pedal * 0.2f;
        px.rect(c, cx - 19, y0 - 15, 38, 5, GREY);
        bigWheel(px, c, cx - 20, y0 - 10, 10, ang, SILVER);
        // bed with Beatriz in the trio
        if (trio) {
            Bitmap bia = px.comp[Game.C_BIA][0];
            float bx = cx - 14;
            px.sprite(c, bia, bx - bia.getWidth() / 2f, y0 - 26 - bia.getHeight(), 1);
            waver(px, c, bia, bx, y0 - 26, s.time);
        }
        px.roundBox(c, cx - 33, y0 - 27, 66, 10, 3, paint);
        px.box(c, cx - 33, y0 - 34, 32, 8, paint);
        px.rect(c, cx - 31, y0 - 33, 28, 1, shine);
        px.rect(c, cx - 31, y0 - 26, 28, 1, 0x55000000);
        // cab and hood
        px.poly(c, Pix.OUTLINE, cx - 1, y0 - 27, cx - 1, y0 - 48, cx + 14, y0 - 48, cx + 23, y0 - 36, cx + 33, y0 - 36, cx + 33, y0 - 27);
        px.poly(c, paint, cx, y0 - 27, cx, y0 - 47, cx + 13.5f, y0 - 47, cx + 22.5f, y0 - 35, cx + 32, y0 - 35, cx + 32, y0 - 27);
        px.poly(c, 0xFF9AD8F0, cx + 2, y0 - 44, cx + 13, y0 - 44, cx + 20, y0 - 35, cx + 2, y0 - 35);
        peek(px, c, driver, cx + 6, y0 - 44, cx + 2, y0 - 44, cx + 20, y0 - 35);
        peek(px, c, px.kid0, cx + 14, y0 - 41, cx + 2, y0 - 44, cx + 20, y0 - 35);
        px.rect(c, cx + 2, y0 - 35, 18, 1, Pix.OUTLINE);
        px.line(c, cx + 3, y0 - 43, cx + 6, y0 - 40, 1, 0x88FFFFFF);
        px.rect(c, cx + 1, y0 - 47, 12, 1, shine);
        px.rect(c, cx + 24, y0 - 36, 8, 1, shine);
        px.rect(c, cx + 9, y0 - 33, 2, 1, Pix.OUTLINE);
        // flames decal
        px.poly(c, ORANGE, cx - 1, y0 - 19, cx + 7, y0 - 26, cx + 5, y0 - 21, cx + 13, y0 - 26, cx + 11, y0 - 20, cx + 20, y0 - 25, cx + 17, y0 - 19);
        px.poly(c, YELLOW, cx + 2, y0 - 19, cx + 8, y0 - 23, cx + 8, y0 - 20, cx + 13, y0 - 23, cx + 12, y0 - 19);
        // roof light bar, exhaust stacks, bumpers, head light
        for (int i = 0; i < 6; i++) px.rect(c, cx + 1 + i * 2.2f, y0 - 51, 2, 3, ((int) (s.time * 7) + i) % 2 == 0 ? 0xFFFFE27A : (i % 2 == 0 ? 0xFFFF6A5A : 0xFF6AB0FF));
        px.box(c, cx - 4, y0 - 58, 2, 24, SILVER);
        px.box(c, cx - 8, y0 - 56, 2, 22, SILVER);
        px.box(c, cx + 32, y0 - 26, 5, 8, SILVER);
        px.box(c, cx - 37, y0 - 26, 4, 8, SILVER);
        px.ball(c, cx + 31, y0 - 31, 2, 0xFFFFF2A0);
        if (s.speed > 3) for (int i = 0; i < 3; i++) {
            float k = (s.time * 2 + i * 0.33f) % 1f;
            px.circle(c, cx - 6 - k * 12, y0 - 58 - k * 8, 1.4f + k * 1.8f, 0xFFB8BECA);
        }
        bigWheel(px, c, cx + 21, y0 - 10, 10, ang, SILVER);
    }

    /** Beatriz standing in the open bed or on the roof, holding the roll bar and waving. */
    private static void waver(Pix px, Canvas c, Bitmap b, float x, float footY, float t) {
        float top = footY - b.getHeight();
        px.line(c, x + 7, footY - 2, x + 7, top - 3, 1.5f, SILVER);
        px.line(c, x + 7, top - 3, x + 12, top - 3, 1.5f, SILVER);
        float w = (float) Math.sin(t * 9) * 3f;
        px.ball(c, x - 8 + w, top + 1, 1.8f, SKIN);
        px.ball(c, x + 6, top + 8, 1.6f, SKIN);
    }

    // ---------------------------------------------------------------- road things

    static void cone(Pix px, Canvas c, float x, float gy, boolean squashed) {
        if (squashed) {
            px.poly(c, Pix.OUTLINE, x - 7, gy + 1, x - 6, gy - 3, x + 7, gy - 3, x + 8, gy + 1);
            px.poly(c, ORANGE, x - 6, gy, x - 5, gy - 2, x + 6, gy - 2, x + 7, gy);
            return;
        }
        px.poly(c, Pix.OUTLINE, x - 5, gy + 1, x - 1.5f, gy - 11, x + 1.5f, gy - 11, x + 5, gy + 1);
        px.poly(c, ORANGE, x - 4, gy, x - 1, gy - 10, x + 1, gy - 10, x + 4, gy);
        px.rect(c, x - 2.5f, gy - 6, 5, 2, WHITE);
        px.box(c, x - 5, gy - 1, 10, 2, ORANGE);
    }

    static void pothole(Pix px, Canvas c, float x, float gy) {
        px.oval(c, x, gy, 9, 3, Pix.OUTLINE);
        px.oval(c, x, gy, 8, 2.2f, 0xFF23232B);
        px.oval(c, x - 1, gy + 0.6f, 5, 1, 0xFF3A3A46);
    }

    static void puddle(Pix px, Canvas c, float x, float gy) {
        px.oval(c, x, gy, 11, 3, 0xFF3C8AC8);
        px.oval(c, x - 3, gy - 0.8f, 6, 1, 0xFF9AD8F0);
    }

    static void box(Pix px, Canvas c, float x, float gy, boolean squashed) {
        if (squashed) {
            px.box(c, x - 9, gy - 3, 18, 3, 0xFFC9975A);
            px.line(c, x - 9, gy - 3, x - 13, gy - 5, 2, 0xFFD8AC70);
            px.line(c, x + 9, gy - 3, x + 13, gy - 6, 2, 0xFFD8AC70);
            return;
        }
        px.box(c, x - 6, gy - 12, 12, 12, 0xFFC9975A);
        px.rect(c, x - 1, gy - 12, 2, 12, 0xFFE8D6A8);
        px.rect(c, x - 6, gy - 8, 12, 1, 0xFFA87A40);
    }

    static void junkCar(Pix px, Canvas c, float x, float gy, boolean squashed) {
        if (squashed) {
            px.box(c, x - 14, gy - 5, 28, 5, 0xFF9A5A3A);
            px.rect(c, x - 8, gy - 4, 8, 1, 0xFF6A3A22);
            px.circle(c, x - 14, gy, 3, TIRE);
            px.circle(c, x + 14, gy, 3, TIRE);
            return;
        }
        px.roundBox(c, x - 13, gy - 9, 26, 6, 2, 0xFF9A5A3A);
        px.roundBox(c, x - 8, gy - 15, 15, 7, 2, 0xFFB86E48);
        px.rect(c, x - 6, gy - 13, 5, 4, 0xFF9AB0B8);
        px.rect(c, x + 1, gy - 13, 5, 4, 0xFF9AB0B8);
        px.line(c, x - 6, gy - 13, x - 3, gy - 10, 1, Pix.OUTLINE);
        px.rect(c, x - 13, gy - 7, 4, 2, 0xFF5A3322);
        px.ball(c, x - 8, gy - 2, 2.6f, TIRE);
        px.ball(c, x + 8, gy - 2, 2.6f, TIRE);
        px.rect(c, x + 10, gy - 14, 1, 5, DARK);
    }

    /** The skateboarder rolls toward us on the lane. When hit he sits on the ground and the board rolls away. */
    static void skater(Pix px, Canvas c, float x, float gy, float doneT, boolean done, float t) {
        float bx = x, drop = 0;
        if (done) {
            bx = x - doneT * 45f;
            drop = 5;
        }
        px.roundBox(c, bx - 7, gy - 3, 14, 2, 1, 0xFFE0A030);
        px.circle(c, bx - 5, gy - 0.5f, 1.5f, TIRE);
        px.circle(c, bx + 5, gy - 0.5f, 1.5f, TIRE);
        float sway = done ? 0 : (float) Math.sin(t * 6) * 1;
        if (done) {
            px.roundBox(c, x - 4, gy - 8, 8, 6, 2, 0xFF8A4AC8);
            px.ball(c, x, gy - 12, 3, SKIN);
            px.line(c, x - 3, gy - 2, x - 8, gy - 1, 2, SHORTS);
            px.line(c, x + 3, gy - 2, x + 8, gy - 1, 2, SHORTS);
            px.text(c, "UI!", x, gy - 24, 1, 0xFFFFE27A);
            return;
        }
        px.line(c, x - 2 + sway, gy - 4 + drop, x - 3, gy - 10, 2.2f, SHORTS);
        px.line(c, x + 3, gy - 4, x + 3, gy - 10, 2.2f, SHORTS);
        px.roundBox(c, x - 4 + sway, gy - 19, 8, 9, 2, 0xFF8A4AC8);
        px.line(c, x - 4, gy - 16, x - 9, gy - 13 + sway, 1.8f, SKIN);
        px.line(c, x + 4, gy - 16, x + 9, gy - 19 - sway, 1.8f, SKIN);
        px.ball(c, x + sway, gy - 23, 3, SKIN);
        px.rect(c, x - 3 + sway, gy - 27, 7, 2, RED);
        px.rect(c, x - 5 + sway, gy - 26, 4, 1, RED);
    }

    static void ramp(Pix px, Canvas c, float x, float gy) {
        px.poly(c, Pix.OUTLINE, x - 31, gy + 1, x + 2, gy + 1, x + 2, gy - 14);
        px.poly(c, 0xFFE8A030, x - 29, gy, x + 1, gy, x + 1, gy - 12);
        for (int i = 0; i < 3; i++) {
            float a = x - 22 + i * 9;
            px.poly(c, 0xFF3A3F4A, a, gy, a + 4, gy, a + 4, gy - 3 - (a + 4 - (x - 29)) * 0.4f + 0.4f, a, gy - 1 - (a - (x - 29)) * 0.4f);
        }
        px.rect(c, x - 3, gy - 14, 6, 1, 0xFFFFE27A);
    }

    static void pigeon(Pix px, Canvas c, float x, float gy, float fly, float t) {
        if (fly < 0) {
            px.ball(c, x, gy - 3, 2.8f, 0xFF9AA0B0);
            px.ball(c, x + 3, gy - 6, 1.7f, 0xFF7A8090);
            px.rect(c, x + 4.5f, gy - 6, 2, 1, 0xFFFFB02A);
            px.rect(c, x - 0.5f, gy - 1, 1, 2, 0xFFE87A5A);
            return;
        }
        float fx = x - fly * 25, fy = gy - 4 - fly * 45;
        float flap = (float) Math.sin(t * 25) * 4;
        px.ball(c, fx, fy, 2.6f, 0xFF9AA0B0);
        px.line(c, fx, fy, fx - 4, fy - 3 + flap, 2, 0xFFB8BECA);
        px.line(c, fx, fy, fx + 4, fy - 3 - flap, 2, 0xFFB8BECA);
    }

    // ---------------------------------------------------------------- icons and shops

    /** A small picture of one of the city words, centered at cx,cy, about s pixels wide. */
    static void icon(Pix px, Canvas c, int id, float cx, float cy, float s) {
        float u = s / 12f, x = cx - 6 * u, y = cy - 6 * u;
        switch (id) {
            case CityRideStage.L_BICYCLE:
                px.ball(c, x + 2.6f * u, y + 8 * u, 2.2f * u, 0xFFC9CED8);
                px.ball(c, x + 9.4f * u, y + 8 * u, 2.2f * u, 0xFFC9CED8);
                px.line(c, x + 2.6f * u, y + 8 * u, x + 5.5f * u, y + 4.5f * u, 1.2f, RED);
                px.line(c, x + 5.5f * u, y + 4.5f * u, x + 9.4f * u, y + 8 * u, 1.2f, RED);
                px.line(c, x + 5.5f * u, y + 4.5f * u, x + 8 * u, y + 4.5f * u, 1.2f, RED);
                px.line(c, x + 2.6f * u, y + 8 * u, x + 6 * u, y + 8 * u, 1.2f, RED);
                px.rect(c, x + 4.5f * u, y + 3 * u, 2.4f * u, 1, DARK);
                px.rect(c, x + 8 * u, y + 2.6f * u, 1.6f * u, 1, DARK);
                break;
            case CityRideStage.L_MOTORCYCLE:
                px.ball(c, x + 2.6f * u, y + 8.5f * u, 1.9f * u, 0xFFC9CED8);
                px.ball(c, x + 9.4f * u, y + 8.5f * u, 1.9f * u, 0xFFC9CED8);
                px.roundBox(c, x + 2.5f * u, y + 5 * u, 6 * u, 2.6f * u, 1, 0xFFE8A030);
                px.rect(c, x + 3 * u, y + 4 * u, 3 * u, 1.2f * u, DARK);
                px.line(c, x + 9 * u, y + 7 * u, x + 8.5f * u, y + 2.6f * u, 1.4f, DARK);
                px.rect(c, x + 7.5f * u, y + 2 * u, 3 * u, 1, DARK);
                break;
            case CityRideStage.L_TRUCK:
                px.box(c, x + 0.3f * u, y + 2.4f * u, 7 * u, 5.6f * u, 0xFFE8F0F8);
                px.box(c, x + 7.6f * u, y + 4.4f * u, 4 * u, 3.6f * u, RED);
                px.rect(c, x + 8.6f * u, y + 5 * u, 2 * u, 1.4f * u, 0xFF9AD8F0);
                px.ball(c, x + 3 * u, y + 9 * u, 1.5f * u, TIRE);
                px.ball(c, x + 9.2f * u, y + 9 * u, 1.5f * u, TIRE);
                break;
            case CityRideStage.L_BUS:
                px.roundBox(c, x + 0.4f * u, y + 2.4f * u, 11 * u, 6.4f * u, 1.5f, YELLOW);
                for (int i = 0; i < 4; i++) px.rect(c, x + (1.6f + i * 2.6f) * u, y + 3.6f * u, 1.8f * u, 2.2f * u, 0xFF9AD8F0);
                px.ball(c, x + 3 * u, y + 9.2f * u, 1.4f * u, TIRE);
                px.ball(c, x + 9 * u, y + 9.2f * u, 1.4f * u, TIRE);
                break;
            case CityRideStage.L_PARK:
                px.rect(c, x + 5.2f * u, y + 6 * u, 1.6f * u, 4.4f * u, BROWN);
                px.ball(c, x + 6 * u, y + 3.8f * u, 3.4f * u, GREEN);
                px.rect(c, x + 0.5f * u, y + 9.8f * u, 11 * u, 1.6f * u, 0xFF6CCB5A);
                break;
            case CityRideStage.L_LIGHT:
                px.rect(c, x + 5.2f * u, y + 7 * u, 1.6f * u, 4.4f * u, DARK);
                px.box(c, x + 3.8f * u, y + 0.4f * u, 4.4f * u, 7.4f * u, DARK);
                px.circle(c, x + 6 * u, y + 2 * u, 1.1f * u, 0xFFFF4A4A);
                px.circle(c, x + 6 * u, y + 4 * u, 1.1f * u, 0xFFFFD43B);
                px.circle(c, x + 6 * u, y + 6 * u, 1.1f * u, 0xFF4CD860);
                break;
            default:
                px.roundBox(c, x + 0.4f * u, y + 5.4f * u, 11 * u, 3 * u, 1, RED);
                px.box(c, x + 6.2f * u, y + 2.8f * u, 4 * u, 3 * u, RED);
                px.rect(c, x + 7 * u, y + 3.4f * u, 2.4f * u, 1.6f * u, 0xFF9AD8F0);
                px.ball(c, x + 3 * u, y + 9.2f * u, 1.7f * u, TIRE);
                px.ball(c, x + 9 * u, y + 9.2f * u, 1.7f * u, TIRE);
                break;
        }
    }

    /** A plain painted picture for the shops without a landmark word: bread, cup, flower, ice cream. */
    static void shopPicture(Pix px, Canvas c, int kind, float cx, float cy) {
        switch (kind % 4) {
            case 0:
                px.oval(c, cx, cy + 1, 6, 3.4f, 0xFFD89A4A);
                px.rect(c, cx - 3, cy, 1, 2, 0xFFA8702A);
                px.rect(c, cx, cy - 1, 1, 2, 0xFFA8702A);
                break;
            case 1:
                px.box(c, cx - 3, cy - 3, 6, 6, WHITE);
                px.rect(c, cx - 3, cy - 3, 6, 2, 0xFF6A4A2A);
                px.rect(c, cx + 3, cy - 1, 2, 3, WHITE);
                break;
            case 2:
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5;
                    px.ball(c, cx + (float) Math.cos(a) * 3, cy - 1 + (float) Math.sin(a) * 3, 1.5f, 0xFFFF7AB0);
                }
                px.circle(c, cx, cy - 1, 1.5f, YELLOW);
                px.rect(c, cx, cy + 2, 1, 4, GREEN);
                break;
            default:
                px.poly(c, Pix.OUTLINE, cx - 4, cy - 1, cx + 4, cy - 1, cx, cy + 7);
                px.poly(c, 0xFFE8B070, cx - 3, cy, cx + 3, cy, cx, cy + 5);
                px.ball(c, cx, cy - 3, 3.2f, 0xFFFF9AC0);
                break;
        }
    }

    /** A shop on the sidewalk: wall, striped awning, door, window and a painted sign (icon id, or a plain picture when id < 0). */
    static void shop(Pix px, Canvas c, float cx, float baseY, float w, float h, int wall, int awning, int id, int pictureKind) {
        float x = cx - w / 2f, top = baseY - h;
        px.box(c, x, top, w, h, wall);
        px.rect(c, x, top, w, 2, 0x33000000);
        // sign board with the picture
        px.roundBox(c, cx - 9, top + 3, 18, 14, 3, WHITE);
        if (id >= 0) icon(px, c, id, cx, top + 10, 13);
        else shopPicture(px, c, pictureKind, cx, top + 9);
        // awning
        float ay = baseY - 21;
        px.box(c, x - 1, ay, w + 2, 6, awning);
        for (int i = 0; i * 8 < w; i++) px.rect(c, x - 1 + i * 8, ay, 4, 6, WHITE);
        // door and window
        px.rect(c, cx - w / 2f + 4, baseY - 14, 8, 14, 0xFF6B4226);
        px.rect(c, cx - w / 2f + 5, baseY - 13, 6, 6, 0xFF9AD8F0);
        px.rect(c, cx + 1, baseY - 14, w / 2f - 5, 9, 0xFF9AD8F0);
        px.rect(c, cx + 2, baseY - 13, 3, 2, 0x88FFFFFF);
    }

    /** A bus parked at the curb with a stop sign. */
    static void parkedBus(Pix px, Canvas c, float cx, float baseY) {
        px.roundBox(c, cx - 30, baseY - 25, 60, 22, 4, 0xFFE8A030);
        px.rect(c, cx - 30, baseY - 12, 60, 3, WHITE);
        for (int i = 0; i < 6; i++) px.rect(c, cx - 26 + i * 9, baseY - 22, 7, 8, 0xFF9AD8F0);
        px.rect(c, cx + 24, baseY - 22, 5, 11, 0xFF9AD8F0);
        px.ball(c, cx - 18, baseY - 3, 4, TIRE);
        px.ball(c, cx + 18, baseY - 3, 4, TIRE);
        px.rect(c, cx + 36, baseY - 30, 2, 28, GREY);
        px.box(c, cx + 33, baseY - 38, 8, 8, 0xFF2E7BE0);
        icon(px, c, CityRideStage.L_BUS, cx + 37, baseY - 34, 7);
    }

    /** A delivery truck parked at the curb. */
    static void parkedTruck(Pix px, Canvas c, float cx, float baseY) {
        px.box(c, cx - 30, baseY - 28, 38, 24, 0xFFE8F0F8);
        px.rect(c, cx - 30, baseY - 18, 38, 3, 0xFF4A7BE0);
        px.box(c, cx + 9, baseY - 20, 18, 16, RED);
        px.rect(c, cx + 14, baseY - 18, 11, 7, 0xFF9AD8F0);
        px.ball(c, cx - 20, baseY - 3, 4, TIRE);
        px.ball(c, cx + 18, baseY - 3, 4, TIRE);
        icon(px, c, CityRideStage.L_TRUCK, cx - 11, baseY - 21, 11);
    }

    /** A little park: lawn, trees, a bench and a pond. */
    static void park(Pix px, Canvas c, float cx, float baseY) {
        px.rect(c, cx - 38, baseY - 8, 76, 8, 0xFF6CCB5A);
        px.rect(c, cx - 38, baseY - 9, 76, 1, Pix.OUTLINE);
        for (int i = 0; i < 3; i++) {
            float tx = cx - 28 + i * 28;
            px.rect(c, tx - 1.5f, baseY - 26 + i % 2 * 3, 3, 18, BROWN);
            px.ball(c, tx, baseY - 29 + i % 2 * 3, 8, i % 2 == 0 ? GREEN : 0xFF2E9A44);
        }
        px.roundBox(c, cx - 10, baseY - 8, 16, 3, 1, 0xFFB8803A);
        px.rect(c, cx - 9, baseY - 5, 2, 4, DARK);
        px.rect(c, cx + 3, baseY - 5, 2, 4, DARK);
        px.oval(c, cx + 18, baseY - 2, 10, 2.4f, 0xFF3C8AC8);
        px.box(c, cx - 36, baseY - 36, 16, 8, WHITE);
        icon(px, c, CityRideStage.L_PARK, cx - 28, baseY - 32, 8);
    }

    /** A tall traffic light that cycles red, yellow, green. */
    static void trafficLight(Pix px, Canvas c, float cx, float baseY, float t) {
        int phase = (int) (t * 0.7f) % 3;
        px.rect(c, cx - 1, baseY - 38, 3, 38, DARK);
        px.box(c, cx - 5, baseY - 52, 11, 22, DARK);
        px.ball(c, cx + 0.5f, baseY - 47, 2.6f, phase == 0 ? 0xFFFF4A4A : 0xFF5A2A2A);
        px.ball(c, cx + 0.5f, baseY - 40, 2.6f, phase == 1 ? 0xFFFFD43B : 0xFF5A4A1A);
        px.ball(c, cx + 0.5f, baseY - 33, 2.6f, phase == 2 ? 0xFF4CD860 : 0xFF1F4A2A);
    }

    /** A little bike lane painting: a bicycle on the asphalt. */
    static void laneBike(Pix px, Canvas c, float x, float y) {
        px.circle(c, x - 3, y, 1.8f, 0x99FFFFFF);
        px.circle(c, x + 3, y, 1.8f, 0x99FFFFFF);
        px.circle(c, x - 3, y, 1f, 0xFF4CB85A);
        px.circle(c, x + 3, y, 1f, 0xFF4CB85A);
        px.line(c, x - 3, y, x, y - 3, 1, 0xDDFFFFFF);
        px.line(c, x, y - 3, x + 3, y, 1, 0xDDFFFFFF);
    }
}
