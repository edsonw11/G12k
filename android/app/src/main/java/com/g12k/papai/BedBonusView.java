package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the bedroom with the morning sun, the bed, the boy waking up (yawn, stretch, jump out of bed), the blanket, the pillow,
 * the teddy bear and the boy who cheers beside the bed while the child makes it.
 */
final class BedBonusView implements BonusView {
    private static final int WALL = 0xFFFFEFC9, WALL_STRIPE = 0xFFFCE6B4, BASEBOARD = 0xFFFFFFFF;
    private static final int FLOOR = 0xFFD9A066, FLOOR_LINE = 0xFFC08850;
    private static final int WOOD = 0xFFB9783E, WOOD_HI = 0xFFD9A066, WOOD_SH = 0xFF8E5A2A;
    private static final int SHEET = 0xFFF3F8FF, SHEET_SH = 0xFFD2DFF0;
    private static final int[] BLANKET = {0xFF4A8FE0, 0xFF58B85A, 0xFFF08A3A};
    private static final int[] BLANKET_SH = {0xFF2F6DB8, 0xFF3E8F40, 0xFFC9661E};
    private static final int[] BLANKET_HI = {0xFF8CBBF0, 0xFF92D894, 0xFFFFB878};
    private static final int BEAR = 0xFFC98B4F, BEAR_LIGHT = 0xFFEBC48F, BEAR_DARK = 0xFF8E5A2A;

    private final BoyArt.Look look = new BoyArt.Look();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        BedBonus b = (BedBonus) bonus;
        room(c, px, b);
        bed(c, px, b);
        boolean asleep = b.wake < BedBonus.T_YAWN;
        float jt = b.jumpT();
        // the pillow is under his head until he jumps
        if (b.wake < BedBonus.T_JUMP) pillow(c, px, b.pillowTargetX(), b.pillowTargetY(), 0, 0);
        boy(c, px, b);
        blanket(c, px, b);
        if (asleep) zzz(c, px, b);
        // the things on the bed or flying to the floor
        if (b.wake < BedBonus.T_JUMP) {
            teddy(c, px, b.teddyAsleepX(), b.teddyAsleepY(), 0, false);
        } else if (!b.ready()) {
            float arc = (float) Math.sin(Math.PI * jt) * 34;
            pillow(c, px, lerp(b.pillowTargetX(), b.pillowFloorX, jt), lerp(b.pillowTargetY(), b.pillowFloorY, jt) - arc, jt * 400, 0);
            teddy(c, px, lerp(b.teddyAsleepX(), b.teddyFloorX, jt), lerp(b.teddyAsleepY(), b.teddyFloorY, jt) - arc * 1.2f, -jt * 420, false);
        }
        if (b.ready()) {
            float shake = b.pillowShake > 0 ? (float) Math.sin(b.time * 50) * 2 : 0;
            pillow(c, px, b.pillowX + shake, b.pillowY, 0, 0);
            shake = b.teddyShake > 0 ? (float) Math.sin(b.time * 50) * 2 : 0;
            teddy(c, px, b.teddyX + shake, b.teddyY, b.grab == BedBonus.GRAB_TEDDY ? -8 : 0, b.teddySnapped || b.done());
            if (b.pillowSpark > 0) px.sparkle(c, b.pillowTargetX(), b.pillowTargetY() - 4, 1 - b.pillowSpark / 0.6f);
            if (b.teddySpark > 0) px.sparkle(c, b.teddyTargetX(), b.teddyTargetY() - 6, 1 - b.teddySpark / 0.6f);
            hint(c, px, b);
        }
        floorFun(c, px, b);
    }

    /** The toy box, the toys on the floor, the cat, and the glow on the sleeping boy that invites the first tap. */
    private void floorFun(Canvas c, Pix px, BedBonus b) {
        ToyTidy t = b.toys;
        if (b.ready() || b.wake >= BedBonus.T_JUMP - 0.3f) {
            px.box(c, t.boxX - 11, t.boxY - 8, 22, 12, 0xFFE8604A);
            px.rect(c, t.boxX - 11, t.boxY - 8, 22, 3, 0xFFF08A7A);
            px.rect(c, t.boxX - 9, t.boxY - 2, 18, 1, 0xFFB84A3A);
            for (int i = 0; i < ToyTidy.COUNT; i++) {
                if (!t.visible(i) || !b.ready()) continue;
                toy(c, px, t.kind[i], t.drawX(i), t.drawY(i), t.tidied(i) ? 0f : (float) Math.sin(b.time * 5 + i) * 1.2f);
            }
            if (b.ready()) {
                int f = ((int) (b.time * 2)) % 2;
                float cy = b.cat.reacting(0.5f) ? 162 + (float) Math.sin(b.time * 30) : 164;
                px.sprite(c, f == 0 ? px.cat0 : px.cat1, b.cat.x - px.cat0.getWidth(), cy - px.cat0.getHeight() * 2 + 8, 2);
                if (b.cat.reacting(0.8f)) {
                    float u = b.cat.since / 0.8f;
                    px.sprite(c, px.heart, b.cat.x - 14, 138 - u * 16, 1);
                }
            }
        }
        if (!b.ready() && b.wake < BedBonus.T_JUMP - 0.3f) {
            float pulse = (float) Math.sin(b.time * 6) * 0.5f + 0.5f;
            px.circle(c, b.boy.x, b.boy.y, 22 + 3 * pulse, 0x33FFE680);
            px.circle(c, b.boy.x, b.boy.y, 16 + 2 * pulse, 0x55FFF3A0);
            if (b.time > 1.0f) px.hand(c, b.boy.x, b.boy.y + (float) Math.sin(b.time * 8) * 2);
        }
        if (b.tidySpark > 0) px.sparkle(c, b.tidyX, b.tidyY, 1 - b.tidySpark / 0.6f);
    }

    private void toy(Canvas c, Pix px, int kind, float x, float y, float wob) {
        y += wob;
        if (kind == 0) {
            px.ball(c, x, y - 5, 5, 0xFFE8604A);
            px.rect(c, x - 5, y - 6, 10, 2, Pix.WHITE);
        } else if (kind == 1) {
            px.box(c, x - 5, y - 10, 10, 10, 0xFFF2C230);
            px.rect(c, x - 2, y - 7, 4, 4, 0xFF4A9BE8);
        } else {
            px.box(c, x - 7, y - 7, 14, 5, 0xFF4A9BE8);
            px.box(c, x - 4, y - 11, 8, 4, 0xFF8CBBF0);
            px.ball(c, x - 4, y - 1, 2, 0xFF2B1D1A);
            px.ball(c, x + 4, y - 1, 2, 0xFF2B1D1A);
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    // ------------------------------------------------------------------------------------------------ the room

    private void room(Canvas c, Pix px, BedBonus b) {
        float gx = b.gx, top = Bonus.TOP;
        px.rect(c, 0, top, b.viewW, 138 - top, WALL);
        for (float x = 0; x < b.viewW; x += 16) px.rect(c, x, top, 7, 138 - top, WALL_STRIPE);
        px.rect(c, 0, 134, b.viewW, 6, BASEBOARD);
        px.rect(c, 0, 133, b.viewW, 1, 0xFFE0D0B0);
        px.rect(c, 0, 140, b.viewW, Game.H - 140, FLOOR);
        for (int y = 150; y < Game.H; y += 10) px.rect(c, 0, y, b.viewW, 1, FLOOR_LINE);
        for (int y = 140, row = 0; y < Game.H; y += 10, row++) {
            for (float x = row % 2 * 17; x < b.viewW; x += 34) px.rect(c, x, y, 1, 10, FLOOR_LINE);
        }
        // the round rug
        px.oval(c, gx + 120, 166, 86, 12, 0xFF6CB4D0);
        px.oval(c, gx + 120, 165, 82, 10, 0xFF8FD0E8);
        px.oval(c, gx + 120, 165, 64, 7, 0xFFB7E6F4);
        window(c, px, b);
        // the picture over the headboard
        float px0 = gx + 14, py0 = 44;
        px.roundBox(c, px0, py0, 34, 30, 3, 0xFFFFFFFF);
        px.rect(c, px0 + 3, py0 + 3, 28, 24, 0xFF7FB7E8);
        px.circle(c, px0 + 22, py0 + 11, 5, 0xFFFFE680);
        px.circle(c, px0 + 24, py0 + 9, 4, 0xFF7FB7E8);
        c.save();
        c.clipRect(px0 + 3, py0 + 3, px0 + 31, py0 + 27);
        px.oval(c, px0 + 12, py0 + 28, 14, 6, 0xFF7CCB6A);
        c.restore();
        px.rect(c, px0 + 6, py0 + 8, 2, 2, 0xFFFFFFFF);
        px.rect(c, px0 + 12, py0 + 14, 2, 2, 0xFFFFFFFF);
        shelf(c, px, b);
        // a few blocks on the floor, far from where the pillow and the teddy land
        px.box(c, gx + 6, 160, 9, 9, 0xFFFFD84A);
        px.box(c, gx + 16, 162, 8, 8, 0xFF58B85A);
        px.box(c, gx + 10, 151, 8, 8, 0xFFE0463C);
        // the beam of morning light from the window
        px.poly(c, 0x30FFF3A0, gx + 66, 88, gx + 114, 88, gx + 176, 176, gx + 106, 176);
    }

    private void window(Canvas c, Pix px, BedBonus b) {
        float wx = b.gx + 68, wy = 32, ww = 46, wh = 52;
        px.roundBox(c, wx, wy, ww, wh, 3, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + 3, ww - 6, wh - 6, 0xFF9BDDF7);
        // the sun with rays that pulse
        float sx = wx + ww - 14, sy = wy + 14;
        float pulse = (float) Math.sin(b.time * 3) * 1.5f;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + b.time * 0.4;
            px.line(c, sx + (float) Math.cos(a) * 9, sy + (float) Math.sin(a) * 9, sx + (float) Math.cos(a) * (13 + pulse), sy + (float) Math.sin(a) * (13 + pulse), 2, 0xFFFFE680);
        }
        px.ball(c, sx, sy, 7, 0xFFFFD84A);
        px.circle(c, sx - 2, sy - 2, 2, 0xFFFFF3A0);
        // a cloud that drifts and the green hills
        float cxl = wx + 12 + (float) Math.sin(b.time * 0.5) * 3;
        px.circle(c, cxl, wy + 20, 4, 0xFFFFFFFF);
        px.circle(c, cxl + 5, wy + 18, 5, 0xFFFFFFFF);
        px.circle(c, cxl + 10, wy + 21, 4, 0xFFFFFFFF);
        px.oval(c, wx + 14, wy + wh - 3, 22, 9, 0xFF7CCB6A);
        px.oval(c, wx + 36, wy + wh - 2, 18, 8, 0xFF5DB85A);
        px.rect(c, wx + ww / 2 - 1, wy + 3, 2, wh - 6, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + wh / 2, ww - 6, 2, 0xFFFFFFFF);
        px.roundBox(c, wx - 3, wy + wh - 1, ww + 6, 5, 2, 0xFFFFFFFF);
        // the curtains
        for (int s = -1; s <= 1; s += 2) {
            float x0 = s < 0 ? wx - 10 : wx + ww - 2;
            px.roundBox(c, x0, wy - 3, 12, wh + 2, 3, 0xFFFF9EB5);
            px.rect(c, x0 + 3, wy - 2, 1, wh, 0xFFE0708C);
            px.rect(c, x0 + 8, wy - 2, 1, wh, 0xFFE0708C);
            px.rect(c, x0, wy + wh * 0.6f, 12, 3, 0xFFFFD84A);
        }
        px.rect(c, wx - 12, wy - 6, ww + 24, 3, WOOD);
    }

    private void shelf(Canvas c, Pix px, BedBonus b) {
        float sx = b.gx + 150, sy = 80;
        px.roundBox(c, sx, sy, 84, 4, 1, WOOD);
        px.rect(c, sx + 6, sy + 4, 3, 7, WOOD_SH);
        px.rect(c, sx + 74, sy + 4, 3, 7, WOOD_SH);
        px.ball(c, sx + 12, sy - 6, 6, 0xFFE0463C);
        px.rect(c, sx + 9, sy - 9, 3, 2, 0xFFFFFFFF);
        px.box(c, sx + 28, sy - 10, 10, 10, 0xFFFFD84A);
        px.box(c, sx + 30, sy - 20, 10, 10, 0xFF3D7BE0);
        px.box(c, sx + 40, sy - 10, 10, 10, 0xFF58B85A);
        // a toy car
        px.roundBox(c, sx + 56, sy - 7, 22, 7, 3, 0xFFE0463C);
        px.roundBox(c, sx + 61, sy - 13, 12, 7, 3, 0xFFE0463C);
        px.rect(c, sx + 63, sy - 12, 8, 4, 0xFFBFE6FF);
        px.ball(c, sx + 62, sy, 2.5f, Pix.OUTLINE);
        px.ball(c, sx + 73, sy, 2.5f, Pix.OUTLINE);
    }

    // ------------------------------------------------------------------------------------------------ the bed

    private void bed(Canvas c, Pix px, BedBonus b) {
        float l = b.bedL, r = b.bedR;
        // legs and frame
        px.rect(c, l - 2, 136, 6, 8, WOOD_SH);
        px.rect(c, r - 4, 136, 6, 8, WOOD_SH);
        px.roundBox(c, l, 126, r - l, 12, 3, WOOD);
        px.rect(c, l + 3, 128, r - l - 6, 2, WOOD_HI);
        // the headboard and the footboard
        px.roundBox(c, l - 7, 80, 14, 60, 4, WOOD);
        px.rect(c, l - 4, 84, 2, 50, WOOD_HI);
        px.ball(c, l, 80, 5, WOOD_HI);
        px.roundBox(c, r - 4, 102, 12, 38, 4, WOOD);
        px.rect(c, r - 1, 106, 2, 28, WOOD_HI);
        px.ball(c, r + 2, 102, 4, WOOD_HI);
        // the mattress with its sheet
        px.roundBox(c, l + 6, BedBonus.BED_TOP - 2, r - l - 10, 18, 5, SHEET);
        px.rect(c, l + 9, BedBonus.BED_TOP + 12, r - l - 16, 2, SHEET_SH);
    }

    /** The blanket: sleeping hump, lap blanket, crumpled at the foot of the bed, or stretched flat over the whole bed. */
    private void blanket(Canvas c, Pix px, BedBonus b) {
        float r = b.bedR - 6, edge, yEdge, peak, wrinkle;
        float s = b.ready() ? clamp01(b.stretch()) : 0;
        float w = b.wake;
        if (w < BedBonus.T_SIT) {
            edge = b.bedL + 50;
            yEdge = 98;
            peak = 12;
            wrinkle = 0;
        } else if (w < BedBonus.T_JUMP) {
            float t = (w - BedBonus.T_SIT) / (BedBonus.T_JUMP - BedBonus.T_SIT);
            edge = lerp(b.bedL + 50, b.bedL + 22, t);
            yEdge = lerp(98, 107, t);
            peak = lerp(12, 7, t);
            wrinkle = 0;
        } else {
            float t = b.jumpT();
            float from = b.bedL + 22;
            edge = b.ready() ? lerp(b.startEdge, b.targetEdge, s) : lerp(from, b.startEdge, t);
            yEdge = b.ready() ? BedBonus.BLANKET_Y : lerp(107, BedBonus.BLANKET_Y, t);
            peak = b.ready() ? 6 * (1 - s) : lerp(7, 6, t);
            wrinkle = b.ready() ? 3.5f * (1 - s) : 3.5f * t;
        }
        if (b.ready() && b.blanketDone) {
            edge = b.targetEdge;
            yEdge = BedBonus.BLANKET_Y;
            peak = 0;
            wrinkle = 0;
        }
        int col = BLANKET[b.blanketColor], sh = BLANKET_SH[b.blanketColor], hi = BLANKET_HI[b.blanketColor];
        // a corner of the blanket that hangs down the front of the bed until it is pulled up
        float hang = b.ready() ? 1 - s : b.wake >= BedBonus.T_JUMP ? b.jumpT() : 0;
        if (hang > 0.02f) {
            float hx = edge + 16;
            px.poly(c, Pix.OUTLINE, hx - 15, 124, hx + 13, 124, hx + 11, 124 + 24 * hang, hx - 12, 126 + 21 * hang);
            px.poly(c, sh, hx - 14, 125, hx + 12, 125, hx + 10, 124 + 22 * hang, hx - 11, 126 + 19 * hang);
        }
        int n = 18;
        float[] xs = new float[n + 1], ys = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float u = i / (float) n;
            xs[i] = edge + (r - edge) * u;
            float base = yEdge + (BedBonus.BLANKET_Y - yEdge) * u;
            float bump = (float) Math.sin(u * 15 + b.wrinkle[0] * 6) * wrinkle * (float) Math.sin(Math.PI * u);
            ys[i] = base - peak * (float) Math.sin(Math.PI * u) - Math.abs(bump);
        }
        float bottom = 129;
        float[] pts = new float[(n + 3) * 2];
        for (int i = 0; i <= n; i++) {
            pts[i * 2] = xs[i];
            pts[i * 2 + 1] = ys[i];
        }
        pts[(n + 1) * 2] = r;
        pts[(n + 1) * 2 + 1] = bottom;
        pts[(n + 2) * 2] = edge;
        pts[(n + 2) * 2 + 1] = bottom;
        // outline: the same shape shifted one pixel around, then the fill
        px.poly(c, Pix.OUTLINE, shift(pts, -1, 0));
        px.poly(c, Pix.OUTLINE, shift(pts, 1, 0));
        px.poly(c, Pix.OUTLINE, shift(pts, 0, -1));
        px.poly(c, Pix.OUTLINE, shift(pts, 0, 1));
        px.poly(c, col, pts);
        // the soft shade along the bottom, the stripes and the little stars
        px.rect(c, edge + 1, bottom - 4, r - edge - 1, 3, sh);
        for (float x = edge + 10; x < r - 2; x += 14) {
            int i = Math.min(n, Math.max(0, Math.round((x - edge) / (r - edge) * n)));
            px.rect(c, x, ys[i] + 3, 2, bottom - 4 - ys[i] - 3, sh);
        }
        for (float x = edge + 17; x < r - 4; x += 14) {
            int i = Math.min(n, Math.max(0, Math.round((x - edge) / (r - edge) * n)));
            float y = Math.max(ys[i] + 5, 112);
            px.rect(c, x - 2, y, 5, 1, 0xFFFFFFFF);
            px.rect(c, x, y - 2, 1, 5, 0xFFFFFFFF);
        }
        // the folded edge of the blanket and a highlight on top
        px.rect(c, edge, yEdge - 0.5f, 8, bottom - yEdge + 0.5f, hi);
        px.rect(c, edge + 8, ys[Math.min(n, 1)], 1, bottom - ys[1], sh);
        for (int i = 1; i < n - 1; i += 3) px.rect(c, xs[i], ys[i] + 1, (r - edge) / n * 2, 1, hi);
    }

    private static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static float[] shift(float[] pts, float dx, float dy) {
        float[] o = new float[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            o[i] = pts[i] + dx;
            o[i + 1] = pts[i + 1] + dy;
        }
        return o;
    }

    // ------------------------------------------------------------------------------------------------ the boy

    private void boy(Canvas c, Pix px, BedBonus b) {
        look.outfit = BoyArt.OUT_PAJAMA;
        look.pajama = b.pajama;
        look.hair = BoyArt.HAIR_MESSY;
        look.reachL = look.reachR = null;
        look.armL = look.armR = 0.3f;
        look.legL = look.legR = 0.1f;
        float w = b.wake;
        float hx = b.bedL + 32;
        if (w < BedBonus.T_SIT) {
            // lying in bed on the pillow: asleep, then yawning and stretching his arms
            boolean asleep = w < BedBonus.T_YAWN;
            float breath = asleep ? (float) Math.sin(b.time * 2.2f) * 0.8f : 0;
            look.eyes = BoyArt.EYES_CLOSED;
            look.mouth = asleep ? BoyArt.MOUTH_SLEEP : w < BedBonus.T_YAWN + 1.0f ? BoyArt.MOUTH_YAWN : BoyArt.MOUTH_SMILE;
            if (w > BedBonus.T_YAWN + 1.0f) look.eyes = BoyArt.EYES_AUTO;
            look.lookY = 0;
            if (!asleep) {
                float t = w - BedBonus.T_YAWN;
                float lift = (float) Math.min(1, t * 2.5) * 30;
                float sway = (float) Math.sin(t * 7) * 3;
                int pc = BoyArt.PAJAMA[b.pajama % BoyArt.PAJAMA.length];
                float ax = b.bedL + 52, ay = 103;
                BoyArt.limb(c, px, ax, ay, ax - 8 + sway, ay - lift, 7, pc);
                px.ball(c, ax - 8 + sway, ay - lift, 4, BoyArt.SKIN);
                BoyArt.limb(c, px, ax + 6, ay, ax + 18 - sway, ay - lift * 0.9f, 7, pc);
                px.ball(c, ax + 18 - sway, ay - lift * 0.9f, 4, BoyArt.SKIN);
            }
            BoyArt.head(c, px, hx, 98 + breath, 15, look, b.time);
        } else if (w < BedBonus.T_JUMP) {
            // sitting up in bed
            float t = (w - BedBonus.T_SIT) / (BedBonus.T_JUMP - BedBonus.T_SIT);
            look.eyes = BoyArt.EYES_AUTO;
            look.mouth = BoyArt.MOUTH_SMILE;
            look.armL = look.armR = 2.5f;
            float h = 84, u = h / 100f;
            float headX = lerp(hx, b.bedL + 40, t), headY = lerp(98, 80, t);
            c.save();
            c.clipRect(0, 0, b.viewW, 118);
            BoyArt.figure(c, px, headX, headY + h - 20 * u, h, look, b.time);
            c.restore();
        } else if (!b.ready()) {
            // the jump out of bed, arms up
            float t = b.jumpT();
            float x = lerp(b.bedL + 40, b.boyX(), t);
            float feet = lerp(128, BedBonus.FLOOR_Y, t) - (float) Math.sin(Math.PI * t) * 40;
            look.eyes = BoyArt.EYES_HAPPY;
            look.mouth = BoyArt.MOUTH_GIGGLE;
            look.armL = look.armR = 2.6f;
            look.legL = look.legR = 0.35f;
            BoyArt.figure(c, px, x, feet, 84, look, b.time);
        } else {
            standing(c, px, b);
        }
    }

    private void standing(Canvas c, Pix px, BedBonus b) {
        boolean cheer = b.pillowSpark > 0 || b.teddySpark > 0 || b.done();
        float hop = b.done() ? Math.abs((float) Math.sin(b.doneTime * 9)) * 14 : cheer ? Math.abs((float) Math.sin(b.time * 14)) * 5 : 0;
        float sway = (float) Math.sin(b.time * 3) * 0.08f;
        look.eyes = cheer ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        look.mouth = cheer ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
        look.armL = 0.3f + sway;
        look.armR = 0.3f - sway;
        if (cheer) look.armL = look.armR = 2.5f + sway * 3;
        look.legL = look.legR = cheer ? 0.25f : 0.1f;
        look.lookX = -0.6f;
        look.lookY = 0.1f;
        if (b.grab != BedBonus.GRAB_NONE) {
            look.reachL = new float[]{b.grabX, b.grabY};
            look.lookX = BedBonus.clamp((b.grabX - b.boyX()) / 40f, -1, 1);
            look.mouth = BoyArt.MOUTH_OPEN;
        }
        BoyArt.figure(c, px, b.boyX(), BedBonus.FLOOR_Y - hop, 84, look, b.time);
    }

    private void zzz(Canvas c, Pix px, BedBonus b) {
        for (int i = 0; i < 3; i++) {
            float t = (b.time * 0.5f + i / 3f) % 1f;
            px.text(c, "Z", b.bedL + 54 + t * 16, 84 - t * 24, i % 2 == 0 ? 2 : 1, 0xFFFFFFFF);
        }
    }

    // ------------------------------------------------------------------------------------------------ the things

    private void pillow(Canvas c, Pix px, float x, float y, float spin, float unused) {
        c.save();
        c.rotate(spin, x, y);
        px.roundBox(c, x - 19, y - 7, 38, 14, 6, 0xFFFFFFFF);
        px.rect(c, x - 15, y + 2, 30, 3, 0xFFD2DFF0);
        px.rect(c, x - 14, y - 4, 10, 2, 0xFFEAF2FF);
        px.rect(c, x - 15, y - 1, 30, 1, 0xFF9CCBF2);
        c.restore();
    }

    private void teddy(Canvas c, Pix px, float x, float y, float spin, boolean happy) {
        c.save();
        c.rotate(spin, x, y);
        px.ball(c, x - 8, y - 15, 3.5f, BEAR);      // ears
        px.ball(c, x + 8, y - 15, 3.5f, BEAR);
        px.ball(c, x - 9, y + 1, 3.2f, BEAR);       // arms
        px.ball(c, x + 9, y + 1, 3.2f, BEAR);
        px.ball(c, x - 5, y + 10, 3.8f, BEAR);      // legs
        px.ball(c, x + 5, y + 10, 3.8f, BEAR);
        px.ball(c, x, y + 2, 8, BEAR);              // body
        px.oval(c, x, y + 4, 4.5f, 5, BEAR_LIGHT);
        px.ball(c, x, y - 9, 7.5f, BEAR);           // head
        px.oval(c, x, y - 6.5f, 3.8f, 2.8f, BEAR_LIGHT);
        px.rect(c, x - 1, y - 8.5f, 2, 1.5f, Pix.OUTLINE);
        if (happy) {
            px.rect(c, x - 4, y - 11, 2, 1, Pix.OUTLINE);
            px.rect(c, x + 2, y - 11, 2, 1, Pix.OUTLINE);
            px.rect(c, x - 2, y - 5, 4, 1, Pix.OUTLINE);
        } else {
            px.rect(c, x - 4, y - 12, 2, 2, Pix.OUTLINE);
            px.rect(c, x + 2, y - 12, 2, 2, Pix.OUTLINE);
        }
        px.rect(c, x - 3, y - 1, 6, 2, 0xFFE0463C);  // bow tie
        px.rect(c, x - 1, y - 1, 2, 2, 0xFFA0182A);
        px.circle(c, x - 4, y - 9, 1, 0xFFF59AA0);
        px.circle(c, x + 4, y - 9, 1, 0xFFF59AA0);
        c.restore();
    }

    private void hint(Canvas c, Pix px, BedBonus b) {
        if (!b.showHint()) return;
        float[] t = b.nextTarget();
        if (t == null) return;
        float k = (b.time * 0.9f) % 1f;
        if (!b.toys.allTidy()) {
            px.hand(c, t[0], t[1] + (float) Math.sin(b.time * 8) * 2);
        } else if (!b.blanketDone) {
            px.hand(c, t[0] - k * 40, t[1]);
        } else if (!b.pillowSnapped) {
            px.hand(c, lerp(t[0], b.pillowTargetX(), k), lerp(t[1], b.pillowTargetY(), k));
        } else {
            px.hand(c, lerp(t[0], b.teddyTargetX(), k), lerp(t[1], b.teddyTargetY(), k));
        }
    }
}
