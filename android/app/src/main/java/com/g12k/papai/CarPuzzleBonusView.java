package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the dashed car, the empty places, the loose parts and the finished car that honks, blinks and drives a bit. */
final class CarPuzzleBonusView implements BonusView {
    private static final int DASH = 0xFF5A4A44, WHEEL = 0xFF3A3A44, HUB = 0xFFC9CED6, GLASS = 0xFFBFE6FF;

    private static int mix(int a, int b, float t) {
        int r = 0xFF000000;
        for (int sh = 0; sh <= 16; sh += 8) {
            int ca = (a >> sh) & 0xFF, cb = (b >> sh) & 0xFF;
            r |= ((int) (ca + (cb - ca) * t) & 0xFF) << sh;
        }
        return r;
    }

    private static void dashRect(Pix px, Canvas c, float cx, float cy, float w, float h, int color) {
        float x = cx - w / 2, y = cy - h / 2;
        for (float d = 0; d < w; d += 6) {
            float len = Math.min(3, w - d);
            px.rect(c, x + d, y, len, 1, color);
            px.rect(c, x + d, y + h - 1, len, 1, color);
        }
        for (float d = 0; d < h; d += 6) {
            float len = Math.min(3, h - d);
            px.rect(c, x, y + d, 1, len, color);
            px.rect(c, x + w - 1, y + d, 1, len, color);
        }
    }

    private static void part(Pix px, Canvas c, int type, float cx, float cy, int body, float spin, boolean lit) {
        int dark = mix(body, 0xFF000000, 0.25f);
        switch (type) {
            case CarPuzzleBonus.WHEEL:
                px.ball(c, cx, cy, 10, WHEEL);
                px.circle(c, cx, cy, 5, HUB);
                for (int k = 0; k < 3; k++) {
                    double a = spin + k * Math.PI / 3;
                    px.line(c, cx - (float) Math.cos(a) * 5, cy - (float) Math.sin(a) * 5, cx + (float) Math.cos(a) * 5, cy + (float) Math.sin(a) * 5, 1, WHEEL);
                }
                break;
            case CarPuzzleBonus.DOOR:
                px.box(c, cx - 10, cy - 12, 20, 24, dark);
                px.rect(c, cx - 7, cy - 9, 14, 8, GLASS);
                px.rect(c, cx + 3, cy + 2, 5, 2, 0xFFFFFFFF);
                break;
            case CarPuzzleBonus.CABIN:
                px.poly(c, Pix.OUTLINE, cx - 27, cy + 12, cx - 15, cy - 12, cx + 15, cy - 12, cx + 27, cy + 12);
                px.poly(c, body, cx - 25, cy + 11, cx - 14, cy - 10, cx + 14, cy - 10, cx + 25, cy + 11);
                px.poly(c, GLASS, cx - 20, cy + 8, cx - 11, cy - 6, cx - 2, cy - 6, cx - 2, cy + 8);
                px.poly(c, GLASS, cx + 2, cy + 8, cx + 2, cy - 6, cx + 11, cy - 6, cx + 20, cy + 8);
                break;
            case CarPuzzleBonus.STEER:
                px.ball(c, cx, cy, 7, 0xFF4A4A56);
                px.circle(c, cx, cy, 4, 0xFFE8E8E8);
                px.rect(c, cx - 6, cy - 1, 12, 2, 0xFF4A4A56);
                px.rect(c, cx - 1, cy, 2, 6, 0xFF4A4A56);
                break;
            default:
                px.ball(c, cx, cy, 6, lit ? 0xFFFFFFFF : 0xFFF2C230);
                px.circle(c, cx, cy, 3, lit ? 0xFFFFF3B0 : 0xFFFFE680);
                break;
        }
    }

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        CarPuzzleBonus b = (CarPuzzleBonus) bonus;
        float off = b.driveOffset();
        float ox = b.ox + off;
        float fill = b.progress();
        int body = mix(0xFFE9E4DC, b.bodyColor, fill);
        boolean blink = b.done() && ((int) (b.doneTime * 6)) % 2 == 0;
        float spin = b.done() ? off * 0.3f : b.time * 0;
        // road
        px.rect(c, 0, b.groundY + 1, b.viewW, 3, 0xFF8A8F99);
        px.rect(c, 0, b.groundY + 4, b.viewW, 1, Pix.OUTLINE);
        // body: pale until the car is built
        px.roundBox(c, ox, 92, CarPuzzleBonus.CAR_W, 26, 6, body);
        px.rect(c, ox + 2, 112, CarPuzzleBonus.CAR_W - 4, 3, mix(body, 0xFF000000, 0.15f));
        px.rect(c, ox + CarPuzzleBonus.CAR_W - 5, 111, 5, 4, 0xFFC9CED6);
        px.rect(c, ox, 111, 4, 4, 0xFFE0403A);
        dashRect(px, c, ox + CarPuzzleBonus.CAR_W / 2f, 105, CarPuzzleBonus.CAR_W + 6, 32, DASH);
        // empty places, the next one pulses
        for (int s = 0; s < b.n; s++) {
            if (b.filled[s]) continue;
            float[] sz = CarPuzzleBonus.SIZE[b.type[s]];
            dashRect(px, c, b.slotX[s] + off, b.slotY[s], sz[0] + 2, sz[1] + 2, DASH);
        }
        // placed parts
        for (int i = 0; i < b.n; i++) {
            if (!b.placed[i]) continue;
            part(px, c, b.type[i], b.x[i] + off, b.y[i], b.bodyColor, spin, blink);
        }
        for (int s = 0; s < b.n; s++) {
            if (b.pop[s] > 0) px.sparkle(c, b.slotX[s] + off, b.slotY[s], 1 - b.pop[s] / 0.7f);
        }
        // light beam while blinking
        if (blink) px.rect(c, ox + CarPuzzleBonus.CAR_W + 2, 100, 14, 4, 0xAAFFF3B0);
        // loose parts, the held one on top
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < b.n; i++) {
                if (b.placed[i] || (i == b.held) != (pass == 1)) continue;
                float bob = i == b.held ? 0 : (float) Math.sin(b.time * 3 + i * 1.7f) * 1.5f;
                part(px, c, b.type[i], b.x[i], b.y[i] + bob, b.bodyColor, 0, false);
            }
        }
        if (b.showHint()) {
            int i = b.hintPart();
            if (i >= 0) px.hand(c, b.x[i] + (float) Math.sin(b.time * 8) * 4, b.y[i]);
        }
    }
}
