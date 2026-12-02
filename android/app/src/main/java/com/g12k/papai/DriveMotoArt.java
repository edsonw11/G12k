package com.g12k.papai;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * The motorbike of the drive, seen from behind and drawn in layers (no baked picture): the bike body, then the boy who pilots
 * (helmet, long sleeve jersey, arms on the handlebar). Only the boy rides it. The boy has his own motion from MotoPose, and the
 * bike can roll (a flip) in the air. Units are screen units, the origin is the contact point of the rear tire, y grows down.
 */
final class DriveMotoArt {
    static final int BODY = 0xFF16A8B0, BODY_LIGHT = 0xFF78F0E8, BODY_DARK = 0xFF0C8286, TIRE = 0xFF1E2228, METAL = 0xFF8A93A0,
            SEAT = 0xFF2B2B33, TAIL = 0xFFFF3030, SHOE = 0xFFF2F2F2, GLOVE = 0xFF2B2B33, STRIPE = 0xFFFFE066;
    private static final float BOY_X = MotoPose.BOY_X;

    private final Paint p;
    private final RectF rf = new RectF();
    private final Path path = new Path();
    private float dark;

    DriveMotoArt(Paint p) {
        this.p = p;
    }

    /**
     * Draws the bike with the boy. cx and baseY are where the rear tire touches the road, k the size, lean the bike lean in
     * degrees, roll the extra turn of a flip in the air, dark 0..1 how much the light is gone (night, tunnel).
     */
    void draw(Canvas c, Drive d, float cx, float baseY, float k, float lean, float roll, float dark) {
        this.dark = Math.min(0.35f, dark * 0.3f);
        MotoPose pose = d.motoPose;
        p.setAntiAlias(c instanceof HdCanvas);
        p.setStyle(Paint.Style.FILL);
        float bounce = d.speed > 100 && ((int) (d.time * 26)) % 2 == 0 ? 1 : 0;
        float wh = d.wheelie;
        shadow(c, cx, baseY, k, d);
        dust(c, d, cx, baseY - wh * 4 + bounce);
        c.save();
        c.translate(cx, baseY + bounce - wh * 4);
        c.rotate(lean + roll, 0, -22f); // a flip turns the whole bike around its middle
        c.scale(k, k * (1f + 0.16f * wh));
        body(c, d);
        boy(c, pose, d);
        c.restore();
    }

    // ------------------------------------------------------------------ the bike

    private void shadow(Canvas c, float cx, float baseY, float k, Drive d) {
        p.setColor(0x66000000);
        rf.set(cx - 15 * k + d.jumpY / 6, baseY - 3, cx + 15 * k - d.jumpY / 6, baseY + 3);
        c.drawOval(rf, p);
    }

    private void dust(Canvas c, Drive d, float cx, float bottom) {
        if (d.speed <= 600 || d.jumpY > 2) return;
        for (int q = 0; q < 4; q++) {
            float t = (d.time * 4 + q * 0.25f) % 1f;
            p.setColor(alpha((int) ((1 - t) * 120), d.envA == Drive.E_SNOW ? 0xFFFFFF : 0xD8D8D8));
            c.drawCircle(cx + (q % 2 == 0 ? -1 : 1) * (4 + t * 8), bottom - 2 - t * 8, 1.5f + t * 4, p);
        }
    }

    private void body(Canvas c, Drive d) {
        int fr = ((int) (d.time * 18)) % 2;
        rect(c, -3.5f, -15, 7, 15, TIRE); // rear tire with moving tread
        for (int i = 0; i < 4; i++) rect(c, -3.5f, -14 + i * 4 + fr * 2, 7, 1, 0xFF3A424C);
        round(c, -6.5f, -20, 13, 6, 2, BODY_DARK); // rear fender
        round(c, -8.5f, -27, 17, 11, 3.5f, BODY); // tail section
        rect(c, -8f, -25, 16, 1.5f, BODY_LIGHT);
        round(c, -7.5f, -32, 15, 6, 2.5f, SEAT); // seat
        boolean glow = d.lights == 2 || d.inTunnel || dark > 0.1f;
        rect(c, -3.5f, -23, 7, 2.5f, TAIL); // tail light, glowing in the dark
        p.setColor(alpha(glow ? 110 : 60, 0xFF3030));
        c.drawCircle(0, -22, glow ? 6.5f : 4.5f, p);
        for (int s = -1; s <= 1; s += 2) { // exhaust pipes and their flames
            round(c, s * 10.5f - 1.5f, -13, 3, 9, 1.2f, METAL);
            if (d.wheelie > 0.3f || d.boostTime > 0 || d.motoRules.boosting()) {
                float f = ((int) (d.time * 24)) % 2 == 0 ? 4.2f : 2.8f;
                p.setColor(0xCCFF7A1A);
                c.drawCircle(s * 10.5f, -3, f, p);
                p.setColor(0xFFFFE27A);
                c.drawCircle(s * 10.5f, -3, f * 0.5f, p);
            }
        }
        rect(c, -15, -43.5f, 30, 2, METAL); // handlebar (the hands cover most of it)
        rect(c, -16.5f, -44.5f, 3, 4, GLOVE);
        rect(c, 13.5f, -44.5f, 3, 4, GLOVE);
    }

    // ------------------------------------------------------------------ the boy who pilots

    private void boy(Canvas c, MotoPose pose, Drive d) {
        float hipX = BOY_X, hipY = MotoPose.BOY_HIP_Y;
        c.save();
        c.rotate(pose.driverLean, hipX, hipY);
        legs(c, hipX, hipY, 4.5f, 5f, MotoLook.BOY_PANTS);
        torso(c, hipX, hipY, 5.8f, 11f, MotoLook.BOY_JERSEY);
        rect(c, hipX - 5.8f, hipY - 8f, 11.6f, 2f, DiveArt.BOY_STRIPE); // a stripe across the back
        float headY = hipY - MotoPose.BOY_HEAD_UP - pose.driverPitch * 0.25f + pose.crouch * 1.5f;
        float headX = hipX + pose.headTurn * 1.6f;
        float lift = pose.armLift * 3f;
        for (int s = -1; s <= 1; s += 2) { // arms on the handlebar, turning with the steering
            float sx = hipX + s * 4.8f, sy = hipY - 10;
            float gx = s * 15f + pose.steer * 0.1f * s, gy = -42.5f - lift + pose.steer * 0.12f * -s;
            arm(c, sx, sy, gx, gy, MotoLook.BOY_JERSEY);
            p.setColor(GLOVE);
            c.drawCircle(gx, gy, 2.1f, p);
        }
        rect(c, headX - 1.8f, headY + 3.4f, 3.6f, 3.4f, shade(MotoLook.BOY_SKIN)); // neck
        round(c, headX - 5.6f, headY + 2.9f, 11.2f, 2.6f, 1, shade(0xFF7A4A26)); // hair at the nape
        p.setColor(shade(MotoLook.BOY_HELMET));
        c.drawCircle(headX, headY, MotoPose.BOY_HELMET_R, p);
        rect(c, headX - 0.8f, headY - 6f, 1.6f, 9.6f, shade(0xFFFFFFFF)); // helmet stripe
        p.setColor(shade(DiveArt.BOY_STRIPE));
        c.drawCircle(headX, headY - 0.5f, 1.4f, p); // a star on the back of the helmet
        rect(c, headX - 6.1f, headY + 3.7f, 12.2f, 1.2f, shade(0xFF1D4E9E)); // helmet rim
        c.restore();
    }

    // ------------------------------------------------------------------ shared pieces

    /** The shirt: a torso with shoulders (the long sleeves are drawn by arm()). Every rider has one. */
    private void torso(Canvas c, float hipX, float hipY, float halfW, float h, int color) {
        round(c, hipX - halfW, hipY - h, halfW * 2, h + 1.5f, halfW * 0.45f, shade(color));
        round(c, hipX - halfW - 1f, hipY - h, 2.6f, 4, 1.3f, shade(color)); // shoulders
        round(c, hipX + halfW - 1.6f, hipY - h, 2.6f, 4, 1.3f, shade(color));
    }

    private void legs(Canvas c, float hipX, float hipY, float spread, float w, int pants) {
        for (int s = -1; s <= 1; s += 2) {
            round(c, hipX + s * spread - w / 2, hipY - 4, w, 12, 2, shade(pants));
            round(c, hipX + s * (spread + 1.2f) - 3, hipY + 6.5f, 6, 3, 1.2f, shade(SHOE));
        }
    }

    /** A long sleeve: a thick line from the shoulder to the hand. */
    private void arm(Canvas c, float x0, float y0, float x1, float y1, int color) {
        p.setColor(shade(color));
        p.setStrokeWidth(3.2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x0, y0, x1, y1, p);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    private void rect(Canvas c, float x, float y, float w, float h, int color) {
        p.setColor(color);
        c.drawRect(x, y, x + w, y + h, p);
    }

    private void round(Canvas c, float x, float y, float w, float h, float r, int color) {
        p.setColor(color);
        rf.set(x, y, x + w, y + h);
        c.drawRoundRect(rf, r, r, p);
    }

    /** The color a little darker when the light is gone. */
    private int shade(int color) {
        if (dark <= 0f) return color;
        int r = (int) (((color >> 16) & 0xFF) * (1 - dark)), g = (int) (((color >> 8) & 0xFF) * (1 - dark)), b = (int) ((color & 0xFF) * (1 - dark));
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static int alpha(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }
}
