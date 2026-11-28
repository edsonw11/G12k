package com.g12k.papai;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Draws the close up of the boy with his mouth wide open, the teeth (dirty or shining), the foam, the toothbrush that follows
 * the finger and the glass of water for the rinse. The boy giggles when a tooth gets clean.
 * The close up is a smooth cartoon (round shapes with thick dark outlines and flat colors) made with anti aliased vector
 * shapes, so it is crisp at 4x and still fine at 1x. The whole head sits under the top bar (Bonus.TOP).
 */
final class TeethBonusView implements BonusView {
    private static final int INK = Pix.OUTLINE, SOFT_INK = 0xFF8FB0BA;
    private static final int SKIN = 0xFFFFCFA6, SKIN_SH = 0xFFF2A97F, BLUSH = 0xAAFF8F94;
    private static final int HAIR = 0xFF7A4A28, HAIR_HI = 0xFFA8703F, BROW = 0xFF4E2F18;
    private static final int LIP = 0xFFEE6B78, MOUTH = 0xFF7A2230, TONGUE = 0xFFFF8FA0, TONGUE_LINE = 0xFFE5667B;
    private static final int TOOTH = 0xFFFFFFFF, TOOTH_SH = 0xFFD3E0F0, TOOTH_LINE = 0xFF9A6872;
    private static final int RED = 0xFFE23B3B, RED_SH = 0xFFBE2A32, BLUE = 0xFF2F7FE0, CREAM = 0xFFF6E9D0;
    private static final int WATER = 0xFF3DA9F5, WATER_HI = 0xFFB8E2FF, SUDS = 0xFFFFFFFF, SUDS_LINE = 0xFF8FC4EA;
    private static final int WALL = 0xFFD9EFF3, TILE_LINE = 0xFFC6E3E9, COUNTER = 0xFFE8D5B5, COUNTER_LINE = 0xFFD2BC96;
    private static final float HEAD_Y = 98, HEAD_RX = 68, HEAD_RY = 62;
    private static final float SPOT_X[] = {-2.4f, 2.5f, -0.8f}, SPOT_Y[] = {-2.2f, 0.4f, 3.0f}, SPOT_R[] = {2.6f, 2.2f, 1.9f};

    private final Paint fillP = new Paint(), lineP = new Paint();
    private final Path path = new Path(), path2 = new Path(), tmp = new Path();
    private final RectF rf = new RectF();

    TeethBonusView() {
        fillP.setAntiAlias(true);
        lineP.setAntiAlias(true);
        lineP.setStyle(Paint.Style.STROKE);
        lineP.setStrokeCap(Paint.Cap.ROUND);
        lineP.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        TeethBonus b = (TeethBonus) bonus;
        float cx = b.cx;
        bathroom(c, b);
        jersey(c, cx);
        float wob = b.giggle > 0 ? (float) Math.sin(b.time * 34) * 1.4f : 0;
        c.save();
        c.translate(wob, 0);
        head(c, b);
        mouth(c, px, b);
        foam(c, b);
        c.restore();
        // the toothbrush: handle down and to the right of the bristles, which sit at the finger
        if (b.stage == TeethBonus.STAGE_BRUSH) brush(c, b);
        else glass(c, b);
        hint(c, px, b);
    }

    // ------------------------------------------------------------------------------------------------ shape helpers

    private void fill(Canvas c, Path p, int color) {
        fillP.setColor(color);
        c.drawPath(p, fillP);
    }

    private void stroke(Canvas c, Path p, float w, int color) {
        lineP.setColor(color);
        lineP.setStrokeWidth(w);
        c.drawPath(p, lineP);
    }

    /** A filled oval with an optional outline (lw 0 = none). */
    private void oval(Canvas c, float x, float y, float rx, float ry, int color, float lw, int ink) {
        rf.set(x - rx, y - ry, x + rx, y + ry);
        fillP.setColor(color);
        c.drawOval(rf, fillP);
        if (lw > 0) {
            lineP.setColor(ink);
            lineP.setStrokeWidth(lw);
            c.drawOval(rf, lineP);
        }
    }

    private void rrect(Canvas c, float l, float t, float r, float bt, float rad, int color, float lw, int ink) {
        rf.set(l, t, r, bt);
        fillP.setColor(color);
        c.drawRoundRect(rf, rad, rad, fillP);
        if (lw > 0) {
            lineP.setColor(ink);
            lineP.setStrokeWidth(lw);
            c.drawRoundRect(rf, rad, rad, lineP);
        }
    }

    private void curve(Canvas c, float x1, float y1, float cx, float cy, float x2, float y2, float w, int color) {
        tmp.reset();
        tmp.moveTo(x1, y1);
        tmp.quadTo(cx, cy, x2, y2);
        stroke(c, tmp, w, color);
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int sh = 0; sh <= 24; sh += 8) {
            int ca = (a >>> sh) & 255, cb = (b >>> sh) & 255;
            r |= Math.round(ca + (cb - ca) * t) << sh;
        }
        return r;
    }

    // ------------------------------------------------------------------------------------------------ bathroom

    /** Tiles, a mirror, a towel and a cup on the counter: pale and soft so they never compete with the mouth. */
    private void bathroom(Canvas c, TeethBonus b) {
        float w = b.viewW, cx = b.cx, top = Bonus.TOP;
        fillP.setColor(WALL);
        c.drawRect(0, top, w, Game.H, fillP);
        lineP.setColor(TILE_LINE);
        lineP.setStrokeWidth(1);
        for (float x = cx % 28 - 28; x < w; x += 28) c.drawLine(x, top, x, 162, lineP);
        for (float y = top + 6; y < 162; y += 28) c.drawLine(0, y, w, y, lineP);
        // the mirror behind the head
        rrect(c, cx - 90, top + 6, cx + 90, 166, 14, 0xFFC9DEE4, 1.4f, SOFT_INK);
        rrect(c, cx - 85, top + 11, cx + 85, 166, 10, 0xFFEAF7FA, 0, 0);
        c.save();
        c.clipRect(cx - 85, top + 11, cx + 85, 160);
        fillP.setColor(0x66FFFFFF);
        path.reset();
        path.moveTo(cx - 60, top + 11);
        path.lineTo(cx - 40, top + 11);
        path.lineTo(cx - 80, 160);
        path.lineTo(cx - 100, 160);
        path.close();
        c.drawPath(path, fillP);
        path.reset();
        path.moveTo(cx - 28, top + 11);
        path.lineTo(cx - 18, top + 11);
        path.lineTo(cx - 58, 160);
        path.lineTo(cx - 68, 160);
        path.close();
        c.drawPath(path, fillP);
        c.restore();
        // the counter
        fillP.setColor(COUNTER);
        c.drawRect(0, 162, w, Game.H, fillP);
        fillP.setColor(COUNTER_LINE);
        c.drawRect(0, 162, w, 164, fillP);
        // a pink mug with two brushes
        float mx = Math.max(20, cx - 122);
        rrect(c, mx - 6, 128, mx - 3, 150, 1.5f, 0xFF7FC4F0, 0, 0);
        rrect(c, mx + 2, 124, mx + 5, 150, 1.5f, 0xFFF4C430, 0, 0);
        rrect(c, mx - 9, 146, mx + 9, 163, 4, 0xFFF9CBD6, 1.2f, SOFT_INK);
        rrect(c, mx - 7, 149, mx - 4, 160, 1.5f, 0x88FFFFFF, 0, 0);
        // a towel on a hook
        float tx = Math.min(w - 21, cx + 122);
        oval(c, tx, top + 12, 2.5f, 2.5f, 0xFFB9D0D8, 1, SOFT_INK);
        rrect(c, tx - 11, top + 14, tx + 11, top + 64, 3, 0xFFFFEAB0, 1.2f, SOFT_INK);
        fillP.setColor(0xFFF4B0B6);
        c.drawRect(tx - 10.4f, top + 46, tx + 10.4f, top + 49, fillP);
        c.drawRect(tx - 10.4f, top + 52, tx + 10.4f, top + 54, fillP);
    }

    // ------------------------------------------------------------------------------------------------ the boy

    private void jersey(Canvas c, float cx) {
        float h = Game.H + 6;
        path.reset();
        path.moveTo(cx - 98, h);
        path.lineTo(cx - 98, 170);
        path.cubicTo(cx - 98, 150, cx - 82, 138, cx - 56, 134);
        path.lineTo(cx + 56, 134);
        path.cubicTo(cx + 82, 138, cx + 98, 150, cx + 98, 170);
        path.lineTo(cx + 98, h);
        path.close();
        fill(c, path, RED);
        path2.reset(); // a soft shade on the right side
        path2.moveTo(cx + 66, 135);
        path2.cubicTo(cx + 84, 139, cx + 98, 150, cx + 98, 170);
        path2.lineTo(cx + 98, h);
        path2.lineTo(cx + 78, h);
        path2.cubicTo(cx + 86, 172, cx + 84, 148, cx + 66, 135);
        path2.close();
        fill(c, path2, RED_SH);
        // the blue stripe over both shoulders
        for (int s = -1; s <= 1; s += 2) {
            path2.reset();
            path2.moveTo(cx + s * 89, 174);
            path2.cubicTo(cx + s * 89, 156, cx + s * 76, 147, cx + s * 56, 143.5f);
            stroke(c, path2, 5.5f, BLUE);
        }
        stroke(c, path, 2.2f, INK);
    }

    private void head(Canvas c, TeethBonus b) {
        float cx = b.cx;
        boolean happy = b.giggle > 0 || b.rinsed;
        // ears
        for (int s = -1; s <= 1; s += 2) {
            oval(c, cx + s * 66.5f, HEAD_Y + 4, 9.5f, 11.5f, SKIN, 2.2f, INK);
            oval(c, cx + s * 67.5f, HEAD_Y + 4, 4.2f, 6.5f, SKIN_SH, 0, 0);
        }
        // the face: a soft shade on the lower right, then the skin, then the outline
        oval(c, cx, HEAD_Y, HEAD_RX, HEAD_RY, SKIN_SH, 0, 0);
        oval(c, cx - 2.5f, HEAD_Y - 2.5f, HEAD_RX - 2.5f, HEAD_RY - 2.5f, SKIN, 0, 0);
        oval(c, cx, HEAD_Y, HEAD_RX, HEAD_RY, 0, 2.4f, INK);
        // hair, cheeks, eyes, brows, nose
        hair(c, cx);
        for (int s = -1; s <= 1; s += 2) oval(c, cx + s * 51, 74, 7.5f, 5, BLUSH, 0, 0);
        float lx = Math.max(-1, Math.min(1, (b.brushX - cx) / 60f)), ly = b.brushing ? 0.6f : 0.2f;
        boolean blink = BoyArt.blinking(b.time);
        for (int s = -1; s <= 1; s += 2) eye(c, cx + s * 27, 69, s, happy, blink, lx, ly);
        for (int s = -1; s <= 1; s += 2) {
            float up = happy ? 2.2f : 0;
            curve(c, cx + s * 27 - s * 10, 55.5f - up, cx + s * 27 - s * 1, 50 - up, cx + s * 27 + s * 9, 53.5f - up, 3.4f, BROW);
        }
        oval(c, cx, 79, 4.6f, 3.4f, SKIN_SH, 1.3f, 0xFFB86A4A);
        oval(c, cx - 1.2f, 77.8f, 1.6f, 1, 0x99FFFFFF, 0, 0);
        // dimples at the corners of the smile
        for (int s = -1; s <= 1; s += 2) curve(c, cx + s * 54, 77, cx + s * 57.5f, 82, cx + s * 54, 87, 1.7f, 0xFFB86A4A);
    }

    private void eye(Canvas c, float ex, float ey, int side, boolean happy, boolean blink, float lookX, float lookY) {
        if (happy) {
            curve(c, ex - 8.5f, ey + 4, ex, ey - 9, ex + 8.5f, ey + 4, 3.2f, INK);
            return;
        }
        if (blink) {
            curve(c, ex - 8.5f, ey + 1, ex, ey + 6, ex + 8.5f, ey + 1, 3f, INK);
            return;
        }
        oval(c, ex, ey, 9, 9.4f, 0xFFFFFFFF, 2.2f, INK);
        float ox = ex + lookX * 2, oy = ey + 0.8f + lookY * 1.6f;
        oval(c, ox, oy, 6.2f, 6.6f, 0xFF6B3F1E, 0, 0);
        oval(c, ox, oy + 1.2f, 4.6f, 4.4f, 0xFF8F5B2C, 0, 0);
        oval(c, ox, oy, 3.1f, 3.3f, 0xFF1E120C, 0, 0);
        oval(c, ox - 2.1f, oy - 2.6f, 2.3f, 2.3f, 0xFFFFFFFF, 0, 0);
        oval(c, ox + 2.3f, oy + 2.2f, 1.1f, 1.1f, 0xFFFFFFFF, 0, 0);
    }

    /** Neat brown hair: a cap with a scalloped fringe and three small tufts on top, all inside the picture. */
    private void hair(Canvas c, float cx) {
        float rx = HEAD_RX + 1.6f, ry = HEAD_RY + 1.2f;
        double a0 = Math.PI + 0.16, a1 = 2 * Math.PI - 0.16;
        double[] tuft = {1.5 * Math.PI - 0.62, 1.5 * Math.PI - 0.12, 1.5 * Math.PI + 0.42, 1.5 * Math.PI + 0.9};
        float[] tall = {3.5f, 5.5f, 4.5f, 3};
        path.reset();
        boolean first = true;
        for (double a = a0; a <= a1 + 1e-6; a += 0.02) {
            float bump = 0;
            for (int k = 0; k < tuft.length; k++) bump = Math.max(bump, tall[k] * (float) Math.max(0, 1 - Math.abs(a - tuft[k]) / 0.11));
            float x = cx + (rx + bump) * (float) Math.cos(a), y = HEAD_Y + (ry + bump) * (float) Math.sin(a);
            if (first) path.moveTo(x, y);
            else path.lineTo(x, y);
            first = false;
        }
        path.quadTo(cx + 63, 80, cx + 59, 66);
        path.quadTo(cx + 59, 54, cx + 50, 48);
        path.quadTo(cx + 39, 35, cx + 28, 48);
        path.quadTo(cx + 17, 35, cx + 6, 48);
        path.quadTo(cx - 5, 35, cx - 16, 48);
        path.quadTo(cx - 27, 35, cx - 38, 48);
        path.quadTo(cx - 56, 50, cx - 59, 66);
        path.quadTo(cx - 63, 80, cx - 69.3f, 88);
        path.close();
        fill(c, path, HAIR);
        path2.reset(); // a soft highlight over the left side of the crown
        for (int i = 0; i <= 8; i++) {
            double a = Math.PI * 1.27 + i * 0.05;
            float x = cx + (rx - 3.8f) * (float) Math.cos(a), y = HEAD_Y + (ry - 3.8f) * (float) Math.sin(a);
            if (i == 0) path2.moveTo(x, y);
            else path2.lineTo(x, y);
        }
        stroke(c, path2, 3.2f, HAIR_HI);
        stroke(c, path, 2.4f, INK);
    }

    // ------------------------------------------------------------------------------------------------ mouth and teeth

    private void mouthShape(Path p, float cx) {
        p.reset();
        p.moveTo(cx - 48, 82);
        p.quadTo(cx, 96, cx + 48, 82);
        p.cubicTo(cx + 54, 150, cx - 54, 150, cx - 48, 82);
        p.close();
    }

    private void mouth(Canvas c, Pix px, TeethBonus b) {
        float cx = b.cx, my = TeethBonus.MOUTH_Y;
        mouthShape(path, cx);
        fill(c, path, MOUTH);
        oval(c, cx, 124, 24, 7.5f, TONGUE, 0, 0);
        curve(c, cx - 1, 118.5f, cx + 1, 122, cx - 1, 125.5f, 1.3f, TONGUE_LINE);
        for (int i = 0; i < b.dirt.length; i++) tooth(c, px, b, i);
        // the lips are drawn over the roots of the teeth
        stroke(c, path, 7.2f, INK);
        stroke(c, path, 4f, LIP);
        curve(c, cx - 14, 132.4f, cx, 134.6f, cx + 14, 132.4f, 1.2f, 0x99FFFFFF);
        if (b.rinsed && b.rinseTime < 1.0f) {
            for (int i = 0; i < 9; i++) {
                float y = 92 + (b.rinseTime * 90 + i * 11) % 30;
                oval(c, cx - 24 + i * 6, y, 1.5f, 2.2f, WATER, 0, 0);
            }
        }
        if (b.rinsed && b.rinseTime > 0.4f) {
            float t = Math.min(1, (b.rinseTime - 0.4f) / 0.8f);
            for (int i = 0; i < 3; i++) px.sparkle(c, cx - 28 + i * 28, my + (i % 2 == 0 ? -8 : 8), t);
        }
    }

    private void toothPath(float w, float h, float rt, float rb) {
        float hw = w / 2, hh = h / 2;
        path2.reset();
        path2.moveTo(-hw + rt, -hh);
        path2.lineTo(hw - rt, -hh);
        path2.quadTo(hw, -hh, hw, -hh + rt);
        path2.lineTo(hw, hh - rb);
        path2.quadTo(hw, hh, hw - rb, hh);
        path2.lineTo(-hw + rb, hh);
        path2.quadTo(-hw, hh, -hw, hh - rb);
        path2.lineTo(-hw, -hh + rt);
        path2.quadTo(-hw, -hh, -hw + rt, -hh);
        path2.close();
    }

    /** One rounded tooth along the curve of the mouth, with a soft shade at its free end and spots of dirt that shrink and fade. */
    private void tooth(Canvas c, Pix px, TeethBonus b, int i) {
        boolean upper = i < TeethBonus.PER_ROW;
        float w = TeethBonus.TOOTH_W - 0.9f, h = TeethBonus.TOOTH_H;
        float rt = upper ? 1.8f : 5.2f, rb = upper ? 5.2f : 1.8f;
        float x = b.toothX(i) + TeethBonus.TOOTH_W / 2, y = b.toothY(i) + h / 2;
        c.save();
        c.translate(x, y);
        c.rotate(b.toothTilt(i), 0, 0);
        toothPath(w, h, rt, rb);
        fill(c, path2, TOOTH_SH);
        toothPath(w - 1.6f, h - 2.4f, rt * 0.8f, rb * 0.8f);
        c.translate(0, upper ? -0.7f : 0.7f);
        fill(c, path2, TOOTH);
        c.translate(0, upper ? 0.7f : -0.7f);
        float f = b.dirt[i] > 0 ? b.dirt[i] - Math.min(0.95f, b.scrub[i] / TeethBonus.SCRUB_PER_LEVEL) : 0; // 0..3, falls while brushing
        if (f > 0) {
            float a = f / 3f;
            int col = mix(0xFFD9C766, 0xFF7E6A20, a);
            int alpha = Math.round(255 * Math.min(1, 0.45f + 0.55f * a));
            col = (alpha << 24) | (col & 0xFFFFFF);
            for (int k = 0; k < 3; k++) {
                float vis = Math.min(1, Math.max(0, f - k * 0.9f + 0.3f)); // the last spots go first
                if (vis <= 0) continue;
                oval(c, SPOT_X[k], SPOT_Y[k], SPOT_R[k] * (0.45f + 0.55f * vis), SPOT_R[k] * (0.4f + 0.5f * vis), col, 0, 0);
            }
        } else {
            oval(c, -2.2f, upper ? -1.2f : -2.2f, 1.1f, 1.7f, 0xFFEAF6FF, 0, 0); // a clean tooth gleams
        }
        toothPath(w, h, rt, rb);
        stroke(c, path2, 1.1f, TOOTH_LINE);
        c.restore();
        if (f <= 0 && b.shine[i] > 0) px.sparkle(c, b.toothX(i) + TeethBonus.TOOTH_W / 2, b.toothY(i) + h / 2, 1 - b.shine[i] / 0.6f);
    }

    // ------------------------------------------------------------------------------------------------ foam, brush, glass

    private void suds(Canvas c, float x, float y, float r) {
        oval(c, x, y, r, r, SUDS, 1, SUDS_LINE);
        oval(c, x - r * 0.35f, y - r * 0.35f, r * 0.25f, r * 0.25f, 0xFFD6EEFF, 0, 0);
    }

    private void cluster(Canvas c, float x, float y, float r) {
        suds(c, x - r * 0.7f, y + r * 0.5f, r * 0.75f);
        suds(c, x + r * 0.8f, y + r * 0.2f, r * 0.8f);
        suds(c, x, y - r * 0.1f, r);
    }

    /** Foam at the corners of the mouth and on the chin: it grows while he brushes and the rinse washes it away. */
    private void foam(Canvas c, TeethBonus b) {
        float amount = b.brushedFraction();
        if (b.rinsed) amount *= Math.max(0, 1 - b.rinseTime / 0.9f);
        float cx = b.cx;
        if (amount > 0) {
            float s = 3 + amount * 4.5f;
            cluster(c, cx - 51, 100, s);
            cluster(c, cx + 51, 100, s);
            if (amount > 0.4f) cluster(c, cx + 13, 142, s * 0.9f);
            if (amount > 0.7f) cluster(c, cx - 17, 141, s * 0.8f);
        }
        for (float[] bub : b.bubbles) {
            float r = 1.6f + (0.8f - bub[2]) * 3.3f;
            oval(c, bub[0], bub[1], r, r, 0xB0FFFFFF, 0.9f, SUDS_LINE);
            oval(c, bub[0] - r * 0.3f, bub[1] - r * 0.3f, r * 0.22f, r * 0.22f, 0xFFFFFFFF, 0, 0);
        }
    }

    private void brush(Canvas c, TeethBonus b) {
        c.save();
        c.translate(b.brushX, b.brushY);
        c.rotate(-30, 0, 0);
        rrect(c, -4.5f, 4, 4.5f, 46, 4.5f, BLUE, 2f, INK);
        rrect(c, -2.2f, 9, -0.6f, 38, 0.8f, 0x99FFFFFF, 0, 0);
        oval(c, 0, 40, 1.6f, 1.6f, 0xFFF4C430, 0, 0);
        rrect(c, -4, 0, 4, 11, 2, 0xFFF4C430, 1.6f, INK);
        rrect(c, -8, -7, 8, 2, 2.5f, 0xFFFFFFFF, 1.8f, INK);
        fillP.setColor(0xFF7FC4F0);
        for (int k = 0; k < 4; k++) c.drawRect(-6 + k * 3.8f, -5.5f, -4.8f + k * 3.8f, 0, fillP);
        c.restore();
    }

    private void glass(Canvas c, TeethBonus b) {
        float gx = b.glassX, gy = b.glassY;
        boolean near = b.nearMouth(gx, gy) || b.rinsed;
        c.save();
        if (near) c.rotate(-35, gx, gy);
        path.reset();
        path.moveTo(gx - 11, gy - 14);
        path.lineTo(gx + 11, gy - 14);
        path.lineTo(gx + 8, gy + 12);
        path.quadTo(gx + 8, gy + 14, gx + 6, gy + 14);
        path.lineTo(gx - 6, gy + 14);
        path.quadTo(gx - 8, gy + 14, gx - 8, gy + 12);
        path.close();
        fill(c, path, 0xFFEAF6FF);
        path2.reset();
        path2.moveTo(gx - 9.6f, gy - 5);
        path2.lineTo(gx + 9.6f, gy - 5);
        path2.lineTo(gx + 8, gy + 12);
        path2.quadTo(gx + 8, gy + 14, gx + 6, gy + 14);
        path2.lineTo(gx - 6, gy + 14);
        path2.quadTo(gx - 8, gy + 14, gx - 8, gy + 12);
        path2.close();
        fill(c, path2, WATER);
        rrect(c, gx - 7.5f, gy - 11, gx - 5.5f, gy + 8, 1, 0xCCFFFFFF, 0, 0);
        curve(c, gx - 9.6f, gy - 5, gx, gy - 3, gx + 9.6f, gy - 5, 1.4f, WATER_HI);
        stroke(c, path, 2.2f, INK);
        c.restore();
        if (near && !b.rinsed) for (int i = 0; i < 4; i++) oval(c, gx - 14 - i * 2, gy + 8 + (b.time * 40 + i * 7) % 14, 1.2f, 2, WATER, 0, 0);
    }

    private void hint(Canvas c, Pix px, TeethBonus b) {
        if (!b.showHint()) return;
        if (b.stage == TeethBonus.STAGE_RINSE) {
            float t = (b.time * 0.9f) % 1f;
            px.hand(c, b.glassX + (b.cx - b.glassX) * t, b.glassY + (TeethBonus.MOUTH_Y - b.glassY) * t);
            return;
        }
        int i = b.firstDirty();
        if (i >= 0) {
            float hx = b.toothX(i) + TeethBonus.TOOTH_W / 2 + (float) Math.sin(b.time * 8) * 6;
            px.hand(c, hx, b.toothY(i) + TeethBonus.TOOTH_H / 2);
        }
    }
}
