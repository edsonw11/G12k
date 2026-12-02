package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the morning bedroom: dim before the curtains open, then flooded with sunlight. The ringing alarm clock, the boy in
 * pajamas who sleeps, stretches, yawns, sits up and jumps out of bed, and the three language word banner.
 * Also holds the room pieces (Art) that the night screen (SleepBonusView) draws too, so both rooms look the same.
 */
final class WakeBonusView implements BonusView {
    private final BoyArt.Look look = new BoyArt.Look();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        WakeBonus b = (WakeBonus) bonus;
        Art.room(c, px, b.gx, b.viewW);
        window(c, px, b);
        Art.frame(c, px, b.gx);
        sunBeam(c, px, b);
        Art.bed(c, px, b.bedL, b.bedR);
        Art.nightstand(c, px, b.gx);
        Art.pillow(c, px, b.bedL + 30, 106);
        boolean flying = b.jumping;
        if (!flying) {
            c.save();
            c.clipRect(0, 0, b.viewW, 118);
            sleeper(c, px, b);
            c.restore();
        }
        blanket(c, px, b);
        Art.teddy(c, px, b.bedL + 118, 98, 0, true);
        if (!b.wakeStarted) zzz(c, px, b);
        if (flying) standing(c, px, b);
        clock(c, px, b);
        // the room is dim until the sun comes in
        int dim = (int) (0x5C * (1 - b.curtain));
        if (dim > 0) px.rect(c, 0, Bonus.TOP, b.viewW, Game.H - Bonus.TOP, (dim << 24) | 0x1B2A5E);
        int warm = (int) (0x26 * b.curtain);
        if (warm > 0) px.rect(c, 0, Bonus.TOP, b.viewW, Game.H - Bonus.TOP, (warm << 24) | 0xFFD060);
        dust(c, px, b);
        targets(c, px, b);
        friends(c, px, b);
        weekdayPlate(c, px, b);
        if (b.wordT > 0 && (b.words != WakeBonus.W_MORNING || b.jumpT >= 0.9f)) Art.banner(c, px, bannerX(b), 28, b.words, WakeBonus.WORD_TIME - b.wordT);
        hint(c, px, b);
    }

    private float bannerX(WakeBonus b) {
        if (b.words == WakeBonus.W_CLOCK) return b.gx + 76;
        if (b.words == WakeBonus.W_SUN) return b.gx + 176;
        return b.gx + 120;
    }

    // ------------------------------------------------------------------------------------------------ the weekday

    /** The big day name with its short wake up line (two rows at most) in the top right corner; Friday gets confetti and stars. */
    private void weekdayPlate(Canvas c, Pix px, WakeBonus b) {
        LineCatalog lines = Lines.catalog();
        String name = b.weekday.name(lines);
        String[] rows = split(b.weekday.wakeLine(lines));
        int w = Pix.textWidth(name, 2);
        for (String r : rows) w = Math.max(w, Pix.textWidth(r, 1));
        float bw = w + 12, bh = 24 + rows.length * 9, bx = b.viewW - bw - 4, by = Bonus.TOP + 3;
        px.roundBox(c, bx, by, bw, bh, 4, 0xFFFFFFFF);
        px.roundBox(c, bx + 2, by + 2, bw - 4, 18, 3, b.weekday.plateColor());
        px.text(c, name, bx + bw / 2, by + 4, 2, 0xFFFFFFFF);
        for (int i = 0; i < rows.length; i++) px.text(c, rows[i], bx + bw / 2, by + 23 + i * 9, 1, Pix.OUTLINE);
        if (!b.weekday.special()) return;
        int[] colors = {0xFFE0463C, 0xFFFFD84A, 0xFF3D7BE0, 0xFF2E9E48, 0xFFF08A3A};
        for (int i = 0; i < 14; i++) {
            float t = (b.time * 0.35f + i * 0.0713f) % 1f;
            float x = bx - 6 + ((i * 37) % 100) / 100f * (bw + 12) + (float) Math.sin(b.time * 2 + i) * 3;
            px.rect(c, x, by - 2 + t * (bh + 40), 2, 2, colors[i % colors.length]);
        }
        Art.star5(c, px, bx + 2, by + 2, 5 + (float) Math.sin(b.time * 5) * 1f, b.time * 0.6f, 0xFFFFD84A);
        Art.star5(c, px, bx + bw - 2, by + 2, 5 + (float) Math.sin(b.time * 5 + 1) * 1f, -b.time * 0.6f, 0xFFFFD84A);
    }

    /** One row, or two rows cut at the space nearest the middle when the line is long. */
    static String[] split(String s) {
        if (s.length() <= 16) return new String[] {s};
        int mid = s.length() / 2, best = -1;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == ' ' && (best < 0 || Math.abs(i - mid) < Math.abs(best - mid))) best = i;
        }
        if (best < 0) return new String[] {s};
        return new String[] {s.substring(0, best), s.substring(best + 1)};
    }

    // ------------------------------------------------------------------------------------------------ the window

    private void window(Canvas c, Pix px, WakeBonus b) {
        float wx = b.gx + 68, wy = 32, ww = 46, wh = 52;
        px.roundBox(c, wx, wy, ww, wh, 3, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + 3, ww - 6, wh - 6, b.weekday.skyColor());
        px.rect(c, wx + 3, wy + 22, ww - 6, wh - 25, 0xFFFFE0A8);
        px.rect(c, wx + 3, wy + 36, ww - 6, wh - 39, 0xFFFFB98A);
        // the sun climbs while the curtains open
        float sx = wx + ww / 2f, sy = wy + 40 - 24 * b.curtain;
        float pulse = (float) Math.sin(b.time * 3) * 1.5f;
        c.save();
        c.clipRect(wx + 3, wy + 3, wx + ww - 3, wy + wh - 3);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + b.time * 0.4;
            px.line(c, sx + (float) Math.cos(a) * 11, sy + (float) Math.sin(a) * 11, sx + (float) Math.cos(a) * (16 + pulse), sy + (float) Math.sin(a) * (16 + pulse), 2, 0xFFFFE680);
        }
        px.ball(c, sx, sy, 9, b.weekday.sunColor());
        px.circle(c, sx - 3, sy - 3, 3, 0xFFFFF3A0);
        float cxl = wx + 10 + (float) Math.sin(b.time * 0.5) * 3;
        px.circle(c, cxl, wy + 12, 4, 0xFFFFFFFF);
        px.circle(c, cxl + 5, wy + 10, 5, 0xFFFFFFFF);
        px.circle(c, cxl + 10, wy + 13, 4, 0xFFFFFFFF);
        px.oval(c, wx + 12, wy + wh - 3, 22, 9, 0xFF7CCB6A);
        px.oval(c, wx + 36, wy + wh - 2, 18, 8, 0xFF5DB85A);
        c.restore();
        px.rect(c, wx + ww / 2 - 1, wy + 3, 2, wh - 6, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + wh / 2, ww - 6, 2, 0xFFFFFFFF);
        px.roundBox(c, wx - 3, wy + wh - 1, ww + 6, 5, 2, 0xFFFFFFFF);
        // the curtains slide to the sides
        float open = ease(b.curtain);
        float lw = lerp(ww / 2f + 10, 12, open);
        curtain(c, px, wx - 10, wy - 3, lw, wh + 2, open);
        curtain(c, px, wx + ww + 10 - lw, wy - 3, lw, wh + 2, open);
        px.rect(c, wx - 14, wy - 6, ww + 28, 3, 0xFFB9783E);
        px.ball(c, wx - 14, wy - 5, 2.5f, 0xFFD9A066);
        px.ball(c, wx + ww + 14, wy - 5, 2.5f, 0xFFD9A066);
    }

    private void curtain(Canvas c, Pix px, float x, float y, float w, float h, float open) {
        px.roundBox(c, x, y, w, h, 3, 0xFFFF9EB5);
        for (float fx = x + 3; fx < x + w - 1; fx += 4) px.rect(c, fx, y + 1, 1, h - 2, 0xFFE0708C);
        px.rect(c, x, y + h * 0.6f, w, 3, 0xFFFFD84A);
    }

    private void sunBeam(Canvas c, Pix px, WakeBonus b) {
        if (b.curtain <= 0) return;
        int a1 = (int) (0x3C * b.curtain), a2 = (int) (0x30 * b.curtain);
        px.poly(c, (a1 << 24) | 0xFFF3A0, b.gx + 66, 86, b.gx + 116, 86, b.gx + 186, 178, b.gx + 90, 178);
        px.poly(c, (a2 << 24) | 0xFFF8C0, b.gx + 78, 86, b.gx + 104, 86, b.gx + 146, 178, b.gx + 110, 178);
        px.oval(c, b.gx + 138, 166, 52, 9, (a1 << 24) | 0xFFF3A0);
    }

    private void dust(Canvas c, Pix px, WakeBonus b) {
        if (b.curtain < 0.6f) return;
        for (int i = 0; i < 16; i++) {
            float t = (b.time * 0.12f + i * 0.137f) % 1f;
            float x = b.gx + 80 + t * 70 + (float) Math.sin(b.time + i) * 6 + (i % 4) * 7;
            float y = 90 + t * 80;
            int a = (int) (200 * Math.sin(Math.PI * t));
            px.rect(c, x, y, 2, 2, (a << 24) | 0xFFFFFF);
        }
    }

    // ------------------------------------------------------------------------------------------------ the boy

    /** The boy lying in bed (asleep, stretching and yawning) or sitting up: the whole figure turned on its side. */
    private void sleeper(Canvas c, Pix px, WakeBonus b) {
        look.outfit = BoyArt.OUT_PAJAMA;
        look.pajama = b.pajama;
        look.hair = BoyArt.HAIR_MESSY;
        look.reachL = look.reachR = null;
        look.armL = look.armR = 0.25f;
        look.legL = look.legR = 0.08f;
        look.lookX = 0;
        look.lookY = 0;
        float w = b.wakeT;
        float lieX = b.bedL + 55, lieY = 99, sitX = b.bedL + 40, sitY = 105;
        float angle = -90, px0 = lieX, py0 = lieY;
        if (!b.wakeStarted) {
            look.eyes = BoyArt.EYES_CLOSED;
            look.mouth = BoyArt.MOUTH_SLEEP;
            py0 += (float) Math.sin(b.time * 2.2f) * 0.8f;
        } else if (!b.woke) {
            float stretch = clamp01(w / 0.7f);
            float sway = (float) Math.sin(w * 7) * 0.12f * stretch;
            look.armL = look.armR = lerp(0.25f, 2.9f, stretch) + sway;
            boolean yawn = w > 0.4f && w < 1.4f;
            look.eyes = w < 1.4f ? BoyArt.EYES_CLOSED : BoyArt.EYES_AUTO;
            look.mouth = yawn ? BoyArt.MOUTH_YAWN : BoyArt.MOUTH_SMILE;
            if (w >= WakeBonus.T_STRETCH) {
                float t = smooth((w - WakeBonus.T_STRETCH) / (WakeBonus.T_SIT - WakeBonus.T_STRETCH));
                angle = -90 * (1 - t);
                px0 = lerp(lieX, sitX, t);
                py0 = lerp(lieY, sitY, t);
                look.armL = look.armR = lerp(2.9f, 0.4f, t);
            }
        } else {
            angle = 0;
            px0 = sitX;
            py0 = sitY;
            look.eyes = BoyArt.EYES_AUTO;
            look.mouth = BoyArt.MOUTH_SMILE;
            look.lookX = 0.7f;
            look.armL = look.armR = 0.4f + (float) Math.sin(b.time * 3) * 0.08f;
        }
        c.save();
        c.rotate(angle, px0, py0);
        BoyArt.figure(c, px, px0, py0 + 42, 84, look, b.time);
        c.restore();
    }

    /** The boy jumps out of bed and then stands cheering beside it. */
    private void standing(Canvas c, Pix px, WakeBonus b) {
        look.outfit = BoyArt.OUT_PAJAMA;
        look.pajama = b.pajama;
        look.hair = BoyArt.HAIR_MESSY;
        look.reachL = look.reachR = null;
        look.eyes = BoyArt.EYES_HAPPY;
        look.mouth = BoyArt.MOUTH_GIGGLE;
        float t = b.jumpFraction();
        float x, feet;
        if (t < 1) {
            x = lerp(b.bedL + 40, b.boyLandX(), t);
            feet = lerp(128, WakeBonus.FLOOR_Y, t) - (float) Math.sin(Math.PI * t) * 40;
            look.legL = look.legR = 0.35f;
        } else {
            float hop = Math.abs((float) Math.sin((b.jumpT - WakeBonus.JUMP_TIME) * 7)) * 8;
            x = b.boyLandX();
            feet = WakeBonus.FLOOR_Y - hop;
            look.legL = look.legR = 0.2f;
        }
        look.armL = look.armR = 2.6f + (float) Math.sin(b.time * 9) * 0.2f;
        look.lookX = -0.3f;
        BoyArt.figure(c, px, x, feet, 84, look, b.time);
    }

    private void zzz(Canvas c, Pix px, WakeBonus b) {
        for (int i = 0; i < 3; i++) {
            float t = (b.time * 0.5f + i / 3f) % 1f;
            px.text(c, "Z", b.bedL + 54 + t * 16, 80 - t * 24, i % 2 == 0 ? 2 : 1, 0xFFFFFFFF);
        }
    }

    private void blanket(Canvas c, Pix px, WakeBonus b) {
        float edge, yEdge, peak;
        float breath = !b.wakeStarted ? (float) Math.sin(b.time * 2.2f) * 0.6f : 0;
        float sitT = b.wakeStarted ? smooth((b.wakeT - WakeBonus.T_STRETCH) / (WakeBonus.T_SIT - WakeBonus.T_STRETCH)) : 0;
        if (b.woke) sitT = 1;
        edge = lerp(b.bedL + 46, b.bedL + 22, sitT);
        yEdge = lerp(99, 108, sitT);
        peak = lerp(11 + breath, 7, sitT);
        if (b.jumping) {
            float t = b.jumpFraction();
            edge = lerp(b.bedL + 22, b.bedL + 94, t);
            yEdge = lerp(108, 106, t);
            peak = lerp(7, 6, t);
        }
        Art.blanket(c, px, edge, b.bedR - 6, yEdge, 106, peak, 129, b.blanketColor);
    }

    // ------------------------------------------------------------------------------------------------ the clock

    private void clock(Canvas c, Pix px, WakeBonus b) {
        float x = b.clockX(), y = b.clockY();
        boolean ring = b.alarmOn;
        float bounce = ring ? Math.abs((float) Math.sin(b.time * 16)) * 5 : 0;
        float tilt = ring ? (float) Math.sin(b.time * 32) * 7 : 0;
        y -= bounce;
        if (ring) {
            for (int i = 0; i < 3; i++) {
                float k = (b.time * 3 + i / 3f) % 1f;
                int a = (int) (255 * (1 - k));
                float r = 17 + k * 12;
                for (int s = -1; s <= 1; s += 2) {
                    px.line(c, x + s * r, y - 8, x + s * (r + 3), y - 14, 2, (a << 24) | 0xFFFFFF);
                    px.line(c, x + s * (r + 2), y, x + s * (r + 6), y, 2, (a << 24) | 0xFFFFFF);
                    px.line(c, x + s * r, y + 8, x + s * (r + 3), y + 14, 2, (a << 24) | 0xFFFFFF);
                }
            }
        }
        c.save();
        c.rotate(tilt, x, y + 12);
        px.line(c, x - 8, y + 10, x - 11, y + 15, 3, Pix.OUTLINE);
        px.line(c, x + 8, y + 10, x + 11, y + 15, 3, Pix.OUTLINE);
        px.ball(c, x - 9, y - 12, 5, 0xFFFFD84A);
        px.ball(c, x + 9, y - 12, 5, 0xFFFFD84A);
        px.line(c, x, y - 16, x, y - 21, 2, Pix.OUTLINE);
        px.line(c, x - 3, y - 22, x + 3, y - 22, 3, Pix.OUTLINE);
        px.ball(c, x, y, 14, 0xFFE0463C);
        px.circle(c, x, y, 10.5f, 0xFFFFFFFF);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            px.rect(c, x + (float) Math.sin(a) * 8.5f - 0.5f, y - (float) Math.cos(a) * 8.5f - 0.5f, 1.2f, 1.2f, Pix.OUTLINE);
        }
        float hm = ring ? b.time * 6 : 1.2f;
        px.line(c, x, y, x + (float) Math.sin(hm) * 8, y - (float) Math.cos(hm) * 8, 1.5f, Pix.OUTLINE);
        px.line(c, x, y, x + (float) Math.sin(hm / 12) * 5, y - (float) Math.cos(hm / 12) * 5, 2, Pix.OUTLINE);
        px.circle(c, x, y, 1.5f, 0xFFE0463C);
        c.restore();
    }

    // ------------------------------------------------------------------------------------------------ targets and hint

    private void targets(Canvas c, Pix px, WakeBonus b) {
        float pulse = (float) Math.sin(b.time * 6) * 0.5f + 0.5f;
        int a = (int) (70 + 80 * pulse);
        switch (b.stage()) {
            case WakeBonus.ST_ALARM:
                glow(c, px, b.clockX(), b.clockY() - 3 - 0, 24 + 3 * pulse, a);
                break;
            case WakeBonus.ST_WAKE:
                if (!b.wakeStarted) glow(c, px, b.bedL + 34, 98, 26 + 3 * pulse, a);
                break;
            case WakeBonus.ST_CURTAINS: {
                float wx = b.gx + 68, k = (b.time * 1.2f) % 1f;
                px.round(c, wx - 12, 25, 70, 62, 6, (a / 3 << 24) | 0xFFE680);
                float off = k * 8;
                arrow(c, px, wx - 17 - off, 56, -1);
                arrow(c, px, wx + 63 + off, 56, 1);
                break;
            }
            default:
                break;
        }
    }

    /** Birds flying through the room, a glow on the sun and the stopped clock, the joy stars and the pop sparkle. */
    private void friends(Canvas c, Pix px, WakeBonus b) {
        float pulse = (float) Math.sin(b.time * 6) * 0.5f + 0.5f;
        if (b.curtain >= 1 && !b.friends.enough()) glow(c, px, b.sunX(), b.sunY(), 9 + 2 * pulse, 90);
        if (!b.alarmOn && !b.friends.enough() && b.stage() != WakeBonus.ST_ALARM && b.friends.clockCool <= 0f) glow(c, px, b.clockX(), b.clockY() - 3, 12 + 2 * pulse, 60);
        for (TapTargets.Target t : b.friends.birds.items) {
            WildlifeArt.bird(c, px, t.x, t.yNow(), t.age, t.vx >= 0 ? 1 : -1, WildlifeArt.BIRD_BODY[(int) (t.phase) % 3], t.pop());
        }
        for (int i = 0; i < WakeFriends.JOY_GOAL; i++) {
            boolean on = i < b.friends.joys;
            px.sprite(c, px.star, 6 + i * 12, 28, 1);
            if (!on) px.rect(c, 6 + i * 12, 28, px.star.getWidth(), px.star.getHeight(), 0x99303040);
        }
        if (b.joyAt < 0.5f) px.sparkle(c, b.joyX, b.joyY, b.joyAt * 2f);
    }

    private void glow(Canvas c, Pix px, float x, float y, float r, int alpha) {
        px.circle(c, x, y, r + 5, (alpha / 3 << 24) | 0xFFE680);
        px.circle(c, x, y, r, (alpha / 2 << 24) | 0xFFF3A0);
    }

    private void arrow(Canvas c, Pix px, float x, float y, int dir) {
        px.poly(c, Pix.OUTLINE, x + dir * 9, y, x - dir * 5, y - 11, x - dir * 5, y + 11);
        px.poly(c, 0xFFFFFFFF, x + dir * 6.5f, y, x - dir * 3, y - 8, x - dir * 3, y + 8);
    }

    private void hint(Canvas c, Pix px, WakeBonus b) {
        if (!b.showHint()) return;
        float[] t = b.hintTarget();
        if (t == null) return;
        float wig = (float) Math.sin(b.time * 8) * 2;
        if (b.stage() == WakeBonus.ST_CURTAINS) {
            float k = (b.time * 0.9f) % 1f;
            px.hand(c, t[0] - 4 - k * 36, t[1]);
        } else {
            px.hand(c, t[0], t[1] + wig);
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    static float smooth(float t) {
        t = clamp01(t);
        return t * t * (3 - 2 * t);
    }

    static float ease(float t) {
        return smooth(t);
    }

    /** Room pieces drawn by both the morning and the night screen. */
    static final class Art {
        static final int WALL = 0xFFFFEFC9, WALL_STRIPE = 0xFFFCE6B4;
        static final int FLOOR = 0xFFD9A066, FLOOR_LINE = 0xFFC08850;
        static final int WOOD = 0xFFB9783E, WOOD_HI = 0xFFD9A066, WOOD_SH = 0xFF8E5A2A;
        static final int SHEET = 0xFFF3F8FF, SHEET_SH = 0xFFD2DFF0;
        static final int[] BLANKET = {0xFF4A8FE0, 0xFF58B85A, 0xFFF08A3A};
        static final int[] BLANKET_SH = {0xFF2F6DB8, 0xFF3E8F40, 0xFFC9661E};
        static final int[] BLANKET_HI = {0xFF8CBBF0, 0xFF92D894, 0xFFFFB878};
        static final int BEAR = 0xFFC98B4F, BEAR_LIGHT = 0xFFEBC48F;

        private Art() {
        }

        static void room(Canvas c, Pix px, float gx, int viewW) {
            float top = Bonus.TOP;
            px.rect(c, 0, top, viewW, 138 - top, WALL);
            for (float x = 0; x < viewW; x += 16) px.rect(c, x, top, 7, 138 - top, WALL_STRIPE);
            px.rect(c, 0, 134, viewW, 6, 0xFFFFFFFF);
            px.rect(c, 0, 133, viewW, 1, 0xFFE0D0B0);
            px.rect(c, 0, 140, viewW, Game.H - 140, FLOOR);
            for (int y = 150; y < Game.H; y += 10) px.rect(c, 0, y, viewW, 1, FLOOR_LINE);
            for (int y = 140, row = 0; y < Game.H; y += 10, row++) {
                for (float x = row % 2 * 17; x < viewW; x += 34) px.rect(c, x, y, 1, 10, FLOOR_LINE);
            }
            px.oval(c, gx + 120, 166, 86, 12, 0xFF6CB4D0);
            px.oval(c, gx + 120, 165, 82, 10, 0xFF8FD0E8);
            px.oval(c, gx + 120, 165, 64, 7, 0xFFB7E6F4);
        }

        /** The little picture over the headboard. */
        static void frame(Canvas c, Pix px, float gx) {
            float x = gx + 14, y = 44;
            px.roundBox(c, x, y, 34, 30, 3, 0xFFFFFFFF);
            px.rect(c, x + 3, y + 3, 28, 24, 0xFF7FB7E8);
            px.circle(c, x + 22, y + 11, 5, 0xFFFFE680);
            c.save();
            c.clipRect(x + 3, y + 3, x + 31, y + 27);
            px.oval(c, x + 12, y + 28, 14, 6, 0xFF7CCB6A);
            c.restore();
            px.rect(c, x + 6, y + 8, 2, 2, 0xFFFFFFFF);
            px.rect(c, x + 12, y + 14, 2, 2, 0xFFFFFFFF);
        }

        static void bed(Canvas c, Pix px, float l, float r) {
            px.rect(c, l - 2, 136, 6, 8, WOOD_SH);
            px.rect(c, r - 4, 136, 6, 8, WOOD_SH);
            px.roundBox(c, l, 126, r - l, 12, 3, WOOD);
            px.rect(c, l + 3, 128, r - l - 6, 2, WOOD_HI);
            px.roundBox(c, l - 7, 80, 14, 60, 4, WOOD);
            px.rect(c, l - 4, 84, 2, 50, WOOD_HI);
            px.ball(c, l, 80, 5, WOOD_HI);
            px.roundBox(c, r - 4, 102, 12, 38, 4, WOOD);
            px.rect(c, r - 1, 106, 2, 28, WOOD_HI);
            px.ball(c, r + 2, 102, 4, WOOD_HI);
            px.roundBox(c, l + 6, BedTop() - 2, r - l - 10, 18, 5, SHEET);
            px.rect(c, l + 9, BedTop() + 12, r - l - 16, 2, SHEET_SH);
        }

        static float BedTop() {
            return 112;
        }

        /** The bedside table: the clock or the lamp stands on it. */
        static void nightstand(Canvas c, Pix px, float gx) {
            float x = gx + 152;
            px.rect(c, x + 2, 134, 4, 10, WOOD_SH);
            px.rect(c, x + 28, 134, 4, 10, WOOD_SH);
            px.roundBox(c, x, 118, 34, 20, 3, WOOD);
            px.rect(c, x + 3, 120, 28, 2, WOOD_HI);
            px.roundBox(c, x + 5, 125, 24, 9, 2, WOOD_SH);
            px.ball(c, x + 17, 129.5f, 1.8f, 0xFFFFD84A);
        }

        static void pillow(Canvas c, Pix px, float x, float y) {
            px.roundBox(c, x - 19, y - 7, 38, 14, 6, 0xFFFFFFFF);
            px.rect(c, x - 15, y + 2, 30, 3, 0xFFD2DFF0);
            px.rect(c, x - 14, y - 4, 10, 2, 0xFFEAF2FF);
            px.rect(c, x - 15, y - 1, 30, 1, 0xFF9CCBF2);
        }

        static void teddy(Canvas c, Pix px, float x, float y, float spin, boolean happy) {
            c.save();
            c.rotate(spin, x, y);
            px.ball(c, x - 8, y - 15, 3.5f, BEAR);
            px.ball(c, x + 8, y - 15, 3.5f, BEAR);
            px.ball(c, x - 9, y + 1, 3.2f, BEAR);
            px.ball(c, x + 9, y + 1, 3.2f, BEAR);
            px.ball(c, x - 5, y + 10, 3.8f, BEAR);
            px.ball(c, x + 5, y + 10, 3.8f, BEAR);
            px.ball(c, x, y + 2, 8, BEAR);
            px.oval(c, x, y + 4, 4.5f, 5, BEAR_LIGHT);
            px.ball(c, x, y - 9, 7.5f, BEAR);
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
            px.rect(c, x - 3, y - 1, 6, 2, 0xFFE0463C);
            px.rect(c, x - 1, y - 1, 2, 2, 0xFFA0182A);
            px.circle(c, x - 4, y - 9, 1, 0xFFF59AA0);
            px.circle(c, x + 4, y - 9, 1, 0xFFF59AA0);
            c.restore();
        }

        /** A blanket whose top edge runs from (edge, yEdge) to (r, yRight) with a soft hump, down to the bottom line. */
        static void blanket(Canvas c, Pix px, float edge, float r, float yEdge, float yRight, float peak, float bottom, int ci) {
            int n = 16;
            float[] xs = new float[n + 1], ys = new float[n + 1];
            float[] pts = new float[(n + 3) * 2];
            for (int i = 0; i <= n; i++) {
                float u = i / (float) n;
                xs[i] = edge + (r - edge) * u;
                ys[i] = yEdge + (yRight - yEdge) * u - peak * (float) Math.sin(Math.PI * u);
                pts[i * 2] = xs[i];
                pts[i * 2 + 1] = ys[i];
            }
            pts[(n + 1) * 2] = r;
            pts[(n + 1) * 2 + 1] = bottom;
            pts[(n + 2) * 2] = edge;
            pts[(n + 2) * 2 + 1] = bottom;
            px.poly(c, Pix.OUTLINE, shift(pts, -1, 0));
            px.poly(c, Pix.OUTLINE, shift(pts, 1, 0));
            px.poly(c, Pix.OUTLINE, shift(pts, 0, -1));
            px.poly(c, Pix.OUTLINE, shift(pts, 0, 1));
            px.poly(c, BLANKET[ci], pts);
            px.rect(c, edge + 1, bottom - 4, r - edge - 1, 3, BLANKET_SH[ci]);
            for (float x = edge + 10; x < r - 2; x += 14) {
                int i = Math.min(n, Math.max(0, Math.round((x - edge) / (r - edge) * n)));
                px.rect(c, x, ys[i] + 3, 2, bottom - 4 - ys[i] - 3, BLANKET_SH[ci]);
            }
            for (float x = edge + 17; x < r - 4; x += 14) {
                int i = Math.min(n, Math.max(0, Math.round((x - edge) / (r - edge) * n)));
                float y = Math.max(ys[i] + 5, 111);
                px.rect(c, x - 2, y, 5, 1, 0xFFFFFFFF);
                px.rect(c, x, y - 2, 1, 5, 0xFFFFFFFF);
            }
            px.rect(c, edge, yEdge - 0.5f, 8, bottom - yEdge + 0.5f, BLANKET_HI[ci]);
            for (int i = 1; i < n - 1; i += 3) px.rect(c, xs[i], ys[i] + 1, (r - edge) / n * 2, 1, BLANKET_HI[ci]);
        }

        private static float[] shift(float[] pts, float dx, float dy) {
            float[] o = new float[pts.length];
            for (int i = 0; i < pts.length; i += 2) {
                o[i] = pts[i] + dx;
                o[i + 1] = pts[i + 1] + dy;
            }
            return o;
        }

        /** A five point star with an outline. */
        static void star5(Canvas c, Pix px, float cx, float cy, float r, float rot, int color) {
            float[] p = new float[20], q = new float[20];
            for (int i = 0; i < 10; i++) {
                double a = rot + i * Math.PI / 5 - Math.PI / 2;
                float rr = i % 2 == 0 ? r : r * 0.45f;
                p[i * 2] = cx + (float) Math.cos(a) * rr;
                p[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
                q[i * 2] = cx + (float) Math.cos(a) * (rr + 1.4f);
                q[i * 2 + 1] = cy + (float) Math.sin(a) * (rr + 1.4f);
            }
            px.poly(c, Pix.OUTLINE, q);
            px.poly(c, color, p);
        }

        /** The word banner: pt in blue, en in red, es in green, sliding in from above. age is the seconds since it appeared. */
        static void banner(Canvas c, Pix px, float cx, float y, String[] w, float age) {
            int widest = 0;
            for (String s : w) widest = Math.max(widest, Pix.textWidth(s, 2));
            float bw = widest + 14, bh = 3 * 16 + 6;
            float k = Math.min(1, age * 6);
            float by = y - (1 - k) * 30;
            px.roundBox(c, cx - bw / 2, by, bw, bh, 4, 0xFFFFFFFF);
            px.text(c, w[0], cx, by + 4, 2, 0xFF3D7BE0);
            px.text(c, w[1], cx, by + 20, 2, 0xFFE0463C);
            px.text(c, w[2], cx, by + 36, 2, 0xFF2E9E48);
        }
    }
}
