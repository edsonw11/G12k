package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Draws the bedroom at night: moon and stars in the window, the lamp, the pajamas to drag to the boy, the teddy, the blanket
 * to tuck, the companion with the story book (3 pictures), and the starry night light after the lamp goes off.
 * The room pieces come from WakeBonusView.Art, so the morning and the night rooms look the same.
 */
final class SleepBonusView implements BonusView {
    private static final int NIGHT_TOP = 0xFF14214F, NIGHT_MID = 0xFF22377A, NIGHT_LOW = 0xFF314C9A;
    private static final float[][] WINDOW_STARS = {{9, 10, 1.0f}, {37, 8, 2.1f}, {20, 24, 3.3f}, {38, 28, 0.5f}, {7, 36, 1.7f}, {28, 42, 2.8f}, {16, 16, 4.0f}};
    private static final float[][] PROJECTED = {{0.0f, 28, 3.5f}, {0.9f, 52, 5f}, {1.8f, 40, 3f}, {2.7f, 66, 4.5f}, {3.6f, 30, 5.5f},
            {4.5f, 58, 3f}, {5.4f, 44, 4f}, {0.5f, 78, 3.5f}, {3.1f, 80, 4.5f}};

    private final BoyArt.Look look = new BoyArt.Look();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        SleepBonus b = (SleepBonus) bonus;
        WakeBonusView.Art.room(c, px, b.gx, b.viewW);
        WakeBonusView.Art.frame(c, px, b.gx);
        window(c, px, b);
        WakeBonusView.Art.bed(c, px, b.bedL, b.bedR);
        WakeBonusView.Art.nightstand(c, px, b.gx);
        WakeBonusView.Art.pillow(c, px, b.bedL + 30, 106);
        lamp(c, px, b);
        nightLight(c, px, b);
        boolean lying = b.inBed();
        if (lying) {
            c.save();
            c.clipRect(0, 0, b.viewW, 118);
            boy(c, px, b);
            c.restore();
        }
        blanket(c, px, b);
        pajamas(c, px, b);
        teddy(c, px, b);
        if (!lying) boy(c, px, b);
        companion(c, px, b);
        // the night: the room is dim, the window and the lamp glow on top of the dimness
        float dark = WakeBonusView.smooth(b.lampT / 1.2f);
        int alpha = (int) (0x58 + (0xB0 - 0x58) * dark);
        px.rect(c, 0, Bonus.TOP, b.viewW, Game.H - Bonus.TOP, (alpha << 24) | 0x0E1640);
        windowGlow(c, px, b);
        if (!b.lampOff) lampGlow(c, px, b, 1);
        else if (b.lampT < 0.5f) lampGlow(c, px, b, 1 - b.lampT * 2);
        projection(c, px, b);
        sparks(c, px, b);
        if (b.lampT > 0.8f) zzz(c, px, b);
        targets(c, px, b);
        if (b.storyOpen()) bubble(c, px, b);
        if (b.lampOff && b.lampT > 0.5f && b.wordT > 0) {
            WakeBonusView.Art.banner(c, px, b.gx + 120, 28, b.words, SleepBonus.WORD_TIME - b.wordT);
        }
        hint(c, px, b);
    }

    // ------------------------------------------------------------------------------------------------ the window

    private void window(Canvas c, Pix px, SleepBonus b) {
        float wx = b.gx + 68, wy = 32, ww = 46, wh = 52;
        px.roundBox(c, wx, wy, ww, wh, 3, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + 3, ww - 6, 24, NIGHT_TOP);
        px.rect(c, wx + 3, wy + 27, ww - 6, 14, NIGHT_MID);
        px.rect(c, wx + 3, wy + 41, ww - 6, wh - 44, NIGHT_LOW);
        for (float[] s : WINDOW_STARS) {
            float tw = (float) Math.sin(b.time * 2.5 + s[2]) * 0.5f + 0.5f;
            WakeBonusView.Art.star5(c, px, wx + 3 + s[0] * 0.9f, wy + 3 + s[1] * 0.9f, 2.2f + tw * 1.6f, b.time * 0.3f, 0xFFFFF3A0);
        }
        // the crescent moon
        float mx = wx + 31, my = wy + 15;
        px.circle(c, mx, my, 10, 0xFFFFF3B0);
        px.circle(c, mx + 5, my - 3, 9, NIGHT_TOP);
        px.oval(c, wx + 12, wy + wh - 3, 22, 9, 0xFF2F5A6A);
        px.oval(c, wx + 36, wy + wh - 2, 18, 8, 0xFF244A58);
        px.rect(c, wx + ww / 2 - 1, wy + 3, 2, wh - 6, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + wh / 2, ww - 6, 2, 0xFFFFFFFF);
        px.roundBox(c, wx - 3, wy + wh - 1, ww + 6, 5, 2, 0xFFFFFFFF);
        for (int s = -1; s <= 1; s += 2) {
            float x0 = s < 0 ? wx - 10 : wx + ww - 2;
            px.roundBox(c, x0, wy - 3, 12, wh + 2, 3, 0xFFFF9EB5);
            for (float fx = x0 + 3; fx < x0 + 11; fx += 4) px.rect(c, fx, wy - 2, 1, wh, 0xFFE0708C);
            px.rect(c, x0, wy + wh * 0.6f, 12, 3, 0xFFFFD84A);
        }
        px.rect(c, wx - 12, wy - 6, ww + 24, 3, WakeBonusView.Art.WOOD);
        // the moonlight on the floor
        px.poly(c, 0x1ECFE0FF, wx + 2, wy + wh, wx + ww - 2, wy + wh, wx + ww + 40, 178, wx - 30, 178);
    }

    /** After the room is dimmed: the moon and the stars shine again on top of the dimness. */
    private void windowGlow(Canvas c, Pix px, SleepBonus b) {
        float wx = b.gx + 68, wy = 32, ww = 46, wh = 52;
        c.save();
        c.clipRect(wx + 3, wy + 3, wx + ww - 3, wy + 46);
        px.rect(c, wx + 3, wy + 3, ww - 6, 24, NIGHT_TOP);
        px.rect(c, wx + 3, wy + 27, ww - 6, 14, NIGHT_MID);
        px.rect(c, wx + 3, wy + 41, ww - 6, 5, NIGHT_LOW);
        for (float[] s : WINDOW_STARS) {
            float tw = (float) Math.sin(b.time * 2.5 + s[2]) * 0.5f + 0.5f;
            WakeBonusView.Art.star5(c, px, wx + 3 + s[0] * 0.9f, wy + 3 + s[1] * 0.9f, 2.2f + tw * 1.6f, b.time * 0.3f, 0xFFFFF3A0);
        }
        px.circle(c, wx + 31, wy + 15, 10, 0xFFFFF3B0);
        px.circle(c, wx + 36, wy + 12, 9, NIGHT_TOP);
        px.rect(c, wx + ww / 2 - 1, wy + 3, 2, 43, 0xFFFFFFFF);
        px.rect(c, wx + 3, wy + wh / 2, ww - 6, 2, 0xFFFFFFFF);
        c.restore();
    }

    // ------------------------------------------------------------------------------------------------ lamp and night light

    private void lamp(Canvas c, Pix px, SleepBonus b) {
        float x = b.lampX();
        boolean on = !b.lampOff;
        px.roundBox(c, x - 8, 114, 16, 5, 2, 0xFF8E5A2A);
        px.rect(c, x - 1.5f, 98, 3, 16, Pix.OUTLINE);
        px.rect(c, x - 0.5f, 98, 1, 16, 0xFFD9A066);
        px.poly(c, Pix.OUTLINE, x - 13, 99, x + 13, 99, x + 9, 82, x - 9, 82);
        px.poly(c, on ? 0xFFFFD860 : 0xFFB9A98A, x - 12, 98, x + 12, 98, x + 8, 83, x - 8, 83);
        px.rect(c, x - 8, 86, 4, 8, on ? 0xFFFFF0A0 : 0xFFCDBFA0);
        px.rect(c, x - 12, 96, 24, 2, on ? 0xFFE0A830 : 0xFF9A8A6A);
    }

    private void lampGlow(Canvas c, Pix px, SleepBonus b, float k) {
        float x = b.lampX(), y = 92;
        px.circle(c, x, y, 64, ((int) (0x14 * k) << 24) | 0xFFD070);
        px.circle(c, x, y, 46, ((int) (0x1A * k) << 24) | 0xFFD070);
        px.circle(c, x, y, 30, ((int) (0x26 * k) << 24) | 0xFFE090);
        px.circle(c, x, y, 17, ((int) (0x3A * k) << 24) | 0xFFF0B0);
    }

    private void nightLight(Canvas c, Pix px, SleepBonus b) {
        float x = b.gx + 158, y = 114;
        px.roundBox(c, x - 5, y + 1, 10, 3, 1, 0xFFFFFFFF);
        px.ball(c, x, y - 1, 4.5f, b.lampOff ? 0xFFFFF0A0 : 0xFFD8D0B8);
    }

    private void projection(Canvas c, Pix px, SleepBonus b) {
        if (!b.lampOff) return;
        float k = WakeBonusView.smooth((b.lampT - 0.3f) / 1.2f);
        float x = b.gx + 158, y = 114;
        px.circle(c, x, y - 1, 12, ((int) (0x40 * k) << 24) | 0xFFF0A0);
        px.circle(c, x, y - 1, 7, ((int) (0x70 * k) << 24) | 0xFFF8C8);
        float midX = b.gx + 112, midY = 62;
        for (int i = 0; i < PROJECTED.length; i++) {
            float[] s = PROJECTED[i];
            double a = s[0] + b.time * 0.18;
            float sx = midX + (float) Math.cos(a) * s[1] * 1.45f, sy = midY + (float) Math.sin(a) * s[1] * 0.42f;
            float tw = 0.75f + 0.25f * (float) Math.sin(b.time * 3 + i);
            int col = ((int) (0xC8 * k * tw) << 24) | 0xFFE680;
            softStar(c, px, sx, sy, s[2] * 1.5f, (float) a * 2, col);
            px.circle(c, sx, sy, s[2] * 2.0f, ((int) (0x12 * k) << 24) | 0xFFE680);
        }
    }

    private void softStar(Canvas c, Pix px, float cx, float cy, float r, float rot, int color) {
        float[] p = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = rot + i * Math.PI / 5 - Math.PI / 2;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            p[i * 2] = cx + (float) Math.cos(a) * rr;
            p[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
        }
        px.poly(c, color, p);
    }

    private void zzz(Canvas c, Pix px, SleepBonus b) {
        for (int i = 0; i < 3; i++) {
            float t = (b.time * 0.45f + i / 3f) % 1f;
            px.text(c, "Z", b.bedL + 40 + t * 22, 84 - t * 24, i % 2 == 0 ? 2 : 1, 0xFFFFFFFF);
        }
    }

    // ------------------------------------------------------------------------------------------------ the boy

    private void boy(Canvas c, Pix px, SleepBonus b) {
        look.pajama = b.pajama;
        look.hair = BoyArt.HAIR_MESSY;
        look.reachL = look.reachR = null;
        look.armL = look.armR = 0.25f;
        look.legL = look.legR = 0.08f;
        look.lookX = 0;
        look.lookY = 0;
        look.eyes = BoyArt.EYES_AUTO;
        look.mouth = BoyArt.MOUTH_SMILE;
        look.outfit = b.dressed ? BoyArt.OUT_PAJAMA : BoyArt.OUT_JERSEY;
        float lieX = b.bedL + 55, lieY = 99;
        float x = b.boyX(), y = 126, angle = 0;
        float dt = b.dressT;
        if (!b.dressed) {
            float sway = (float) Math.sin(b.time * 3) * 0.08f;
            look.armL = 0.3f + sway;
            look.armR = 0.3f - sway;
            look.lookX = -0.6f;
            if (b.grab == SleepBonus.GRAB_PAJAMAS) {
                look.reachL = new float[]{b.grabX, b.grabY};
                look.lookX = SleepBonus.clamp((b.grabX - b.boyX()) / 40f, -1, 1);
                look.mouth = BoyArt.MOUTH_OPEN;
            }
        } else if (dt < SleepBonus.T_DRESS) {
            y -= Math.abs((float) Math.sin(dt * 12)) * 6;
            look.eyes = BoyArt.EYES_HAPPY;
            look.mouth = BoyArt.MOUTH_GIGGLE;
            look.armL = look.armR = 2.5f + (float) Math.sin(b.time * 14) * 0.2f;
        } else if (dt < SleepBonus.T_DRESS + SleepBonus.T_CLIMB) {
            float t = (dt - SleepBonus.T_DRESS) / SleepBonus.T_CLIMB;
            x = WakeBonusView.lerp(b.boyX(), lieX, WakeBonusView.smooth(t));
            y = WakeBonusView.lerp(126, lieY, t) - (float) Math.sin(Math.PI * t) * 40;
            angle = -90 * WakeBonusView.clamp01((t - 0.3f) / 0.7f);
            look.eyes = BoyArt.EYES_HAPPY;
            look.mouth = BoyArt.MOUTH_GIGGLE;
            look.armL = look.armR = 2.5f;
            look.legL = look.legR = 0.3f;
        } else {
            x = lieX;
            y = lieY;
            angle = -90;
            float breath = (float) Math.sin(b.time * 2.2f) * 0.7f;
            if (b.lampOff) {
                float s = WakeBonusView.clamp01((b.lampT - 0.3f) / 0.6f);
                look.eyes = s > 0 ? BoyArt.EYES_CLOSED : BoyArt.EYES_AUTO;
                look.mouth = s > 0.5f ? BoyArt.MOUTH_SLEEP : BoyArt.MOUTH_SMILE;
                y += breath;
            } else if (b.tucked) {
                look.eyes = BoyArt.EYES_AUTO;
                look.lookX = 0.5f;
                look.lookY = -0.2f;
            } else {
                look.lookX = 0.3f;
            }
            if (b.sparkT > 0) {
                look.eyes = BoyArt.EYES_HAPPY;
                look.mouth = BoyArt.MOUTH_GIGGLE;
            }
        }
        c.save();
        c.rotate(angle, x, y);
        BoyArt.figure(c, px, x, y + 42, 84, look, b.time);
        c.restore();
    }

    private void blanket(Canvas c, Pix px, SleepBonus b) {
        float k = WakeBonusView.ease(b.cover);
        float edge = WakeBonusView.lerp(b.bedL + 104, b.bedL + 46, k);
        float yEdge = WakeBonusView.lerp(108, 99, k);
        float peak = WakeBonusView.lerp(7, 11, k);
        if (b.lampOff) peak += (float) Math.sin(b.time * 2.2f) * 0.6f;
        WakeBonusView.Art.blanket(c, px, edge, b.bedR - 6, yEdge, 106, peak, 129, b.blanketColor);
    }

    private void teddy(Canvas c, Pix px, SleepBonus b) {
        float x = b.teddyX, y = b.teddyY;
        if (b.teddySnapped) {
            float k = WakeBonusView.ease(b.cover);
            x = WakeBonusView.lerp(b.teddyTargetX(), b.bedL + 72, k);
            y = WakeBonusView.lerp(b.teddyTargetY(), 95, k);
        } else if (b.teddyShake > 0) {
            x += (float) Math.sin(b.time * 50) * 2;
        }
        WakeBonusView.Art.teddy(c, px, x, y, b.grab == SleepBonus.GRAB_TEDDY ? -8 : 0, b.teddySnapped);
    }

    private void pajamas(Canvas c, Pix px, SleepBonus b) {
        if (b.dressed) return;
        float x = b.pajX, y = b.pajY;
        if (b.pajShake > 0) x += (float) Math.sin(b.time * 50) * 2;
        int pc = BoyArt.PAJAMA[b.pajama % BoyArt.PAJAMA.length], ps = BoyArt.PAJAMA_SH[b.pajama % BoyArt.PAJAMA_SH.length];
        if (b.grab == SleepBonus.GRAB_PAJAMAS) y -= 3;
        px.roundBox(c, x - 15, y - 1, 30, 11, 4, ps);          // the folded trousers
        px.roundBox(c, x - 14, y - 9, 28, 14, 4, pc);          // the folded shirt on top
        px.rect(c, x - 10, y - 4, 20, 1.5f, ps);
        px.poly(c, 0xFFFFFFFF, x - 4, y - 9, x + 4, y - 9, x, y - 3);
        px.ball(c, x, y + 1, 1.3f, 0xFFFFFFFF);
        px.ball(c, x, y + 4, 1.3f, 0xFFFFFFFF);
        WakeBonusView.Art.star5(c, px, x + 9, y - 4, 3, 0, 0xFFFFD84A);
    }

    // ------------------------------------------------------------------------------------------------ the companion and the story

    private float companionX(SleepBonus b) {
        return WakeBonusView.lerp(b.viewW + 30, b.gx + 212, WakeBonusView.smooth(b.companionT));
    }

    private void companion(Canvas c, Pix px, SleepBonus b) {
        if (!b.tucked) return;
        Bitmap s = px.comp[b.game.companion][b.companionT < 1 && ((int) (b.time * 6)) % 2 == 0 ? 1 : 0];
        float w = s.getWidth() * 3, h = s.getHeight() * 3;
        float bob = b.companionT < 1 ? Math.abs((float) Math.sin(b.time * 12)) * 2 : 0;
        float x = companionX(b);
        px.spriteFlipped(c, s, x - w / 2, SleepBonus.FLOOR_Y - h - bob, 3);
        if (b.storyOpen()) {
            // the open book in front of the companion
            float bx = x - w / 2 - 10, by = SleepBonus.FLOOR_Y - 30;
            px.roundBox(c, bx, by, 24, 14, 2, 0xFFE0463C);
            px.rect(c, bx + 2, by + 2, 9.5f, 10, 0xFFFFFFFF);
            px.rect(c, bx + 12.5f, by + 2, 9.5f, 10, 0xFFFFFFFF);
            px.rect(c, bx + 11.5f, by + 1, 1, 12, Pix.OUTLINE);
            px.rect(c, bx + 4, by + 5, 5, 1, 0xFF9CCBF2);
            px.rect(c, bx + 15, by + 5, 5, 1, 0xFF9CCBF2);
        }
    }

    private void bubble(Canvas c, Pix px, SleepBonus b) {
        float bx = b.gx + 112, by = 27, bw = 116, bh = 79;
        float shake = b.pageT > 0 ? (float) Math.sin(b.pageT * 40) * 1.5f : 0;
        bx += shake;
        float tipX = companionX(b) - 8, tipY = SleepBonus.FLOOR_Y - 50;
        px.poly(c, Pix.OUTLINE, bx + 74, by + bh - 1, bx + 94, by + bh - 1, tipX + 2, tipY);
        px.roundBox(c, bx, by, bw, bh, 6, 0xFFFFFFFF);
        px.poly(c, 0xFFFFFFFF, bx + 76, by + bh - 2, bx + 92, by + bh - 2, tipX, tipY - 2);
        // the picture
        float pxx = bx + 8, pyy = by + 5, pw = bw - 16, ph = 36;
        px.rect(c, pxx - 1, pyy - 1, pw + 2, ph + 2, Pix.OUTLINE);
        c.save();
        c.clipRect(pxx, pyy, pxx + pw, pyy + ph);
        picture(c, px, b, Math.min(b.page, SleepBonus.PAGES - 1), pxx, pyy, pw, ph);
        c.restore();
        String[] w = SleepBonus.PAGE_WORDS[Math.min(b.page, SleepBonus.PAGES - 1)];
        px.text(c, w[0], bx + bw / 2, by + 44, 2, 0xFF3D7BE0);
        px.text(c, w[1], bx + bw / 2, by + 61, 1, 0xFFE0463C);
        px.text(c, w[2], bx + bw / 2, by + 70, 1, 0xFF2E9E48);
        for (int i = 0; i < SleepBonus.PAGES; i++) {
            px.ball(c, bx + bw - 30 + i * 7, by + bh - 6, 1.6f, i == b.page ? 0xFFFFD84A : 0xFFD2DFF0);
        }
        // the next page arrow
        float a = (float) Math.sin(b.time * 6) * 2;
        px.poly(c, Pix.OUTLINE, bx + 9 + a + 8, by + bh - 7, bx + 9 + a - 1, by + bh - 13, bx + 9 + a - 1, by + bh - 1);
        px.poly(c, 0xFFFFD84A, bx + 9 + a + 6, by + bh - 7, bx + 9 + a + 1, by + bh - 11, bx + 9 + a + 1, by + bh - 3);
    }

    private void picture(Canvas c, Pix px, SleepBonus b, int page, float x, float y, float w, float h) {
        float mx = x + w / 2;
        if (page == 0) {
            // the sun goes to sleep behind the hills
            px.rect(c, x, y, w, h, 0xFFFF9E6B);
            px.rect(c, x, y + h * 0.5f, w, h * 0.5f, 0xFFFFC27A);
            float sy = y + h - 12 + (float) Math.sin(b.time * 1.2f) * 1.5f;
            px.ball(c, mx, sy, 13, 0xFFFFD84A);
            px.rect(c, mx - 7, sy - 4, 4, 1.2f, Pix.OUTLINE);
            px.rect(c, mx + 3, sy - 4, 4, 1.2f, Pix.OUTLINE);
            px.rect(c, mx - 2, sy + 1, 4, 1.2f, 0xFFE0463C);
            px.oval(c, x + 14, y + h + 4, 34, 13, 0xFF5DA05A);
            px.oval(c, x + w - 12, y + h + 5, 38, 14, 0xFF3F7F48);
            px.text(c, "Z", x + w - 28, y + 5, 1, 0xFFFFFFFF);
        } else {
            px.rect(c, x, y, w, h, 0xFF1E2F6B);
            px.rect(c, x, y + h * 0.65f, w, h * 0.35f, 0xFF2C4590);
            for (int i = 0; i < 6; i++) {
                float tw = 0.5f + 0.5f * (float) Math.sin(b.time * 3 + i * 1.7f);
                WakeBonusView.Art.star5(c, px, x + 10 + i * 17.5f, y + 8 + (i * 13 % 21), 2 + tw * 1.6f, b.time * 0.4f, 0xFFFFF3A0);
            }
            if (page == 1) {
                px.circle(c, mx, y + h / 2, 14, 0xFFFFF3B0);
                px.circle(c, mx + 7, y + h / 2 - 5, 12.5f, 0xFF1E2F6B);
                px.rect(c, mx - 4, y + h / 2 - 2, 2, 2, Pix.OUTLINE);
                px.rect(c, mx - 6, y + h / 2 + 4, 6, 1.2f, 0xFFE0463C);
            } else {
                WakeBonusView.Art.star5(c, px, mx, y + h / 2 + 1, 15, (float) Math.sin(b.time * 2) * 0.12f, 0xFFFFD84A);
                px.rect(c, mx - 5, y + h / 2 - 1, 3, 1.5f, Pix.OUTLINE);
                px.rect(c, mx + 2, y + h / 2 - 1, 3, 1.5f, Pix.OUTLINE);
                px.rect(c, mx - 3, y + h / 2 + 4, 6, 1.2f, 0xFFE0463C);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ targets and hint

    private void targets(Canvas c, Pix px, SleepBonus b) {
        float pulse = (float) Math.sin(b.time * 6) * 0.5f + 0.5f;
        int a = (int) (60 + 70 * pulse);
        switch (b.stage()) {
            case SleepBonus.ST_PAJAMAS:
                if (b.grab != SleepBonus.GRAB_PAJAMAS) glow(c, px, b.pajX, b.pajY - 2, 22 + 2 * pulse, a);
                px.oval(c, b.boyX(), 120, 30 + 2 * pulse, 50, (a / 3 << 24) | 0xFFE680);
                break;
            case SleepBonus.ST_TEDDY:
                if (b.inBed()) {
                    if (b.grab != SleepBonus.GRAB_TEDDY) glow(c, px, b.teddyX, b.teddyY, 22 + 2 * pulse, a);
                    glow(c, px, b.teddyTargetX(), b.teddyTargetY(), 24 + 2 * pulse, a / 2);
                }
                break;
            case SleepBonus.ST_BLANKET:
                if (b.inBed()) {
                    px.oval(c, b.bedL + 76, 108, 70 + 2 * pulse, 24, (a / 4 << 24) | 0xFFE680);
                    float up = ((b.time * 1.1f) % 1f) * 10;
                    for (int i = 0; i < 2; i++) {
                        float ax = b.bedL + 84 + i * 30;
                        px.poly(c, Pix.OUTLINE, ax, 104 - up, ax - 9, 116 - up, ax + 9, 116 - up);
                        px.poly(c, 0xFFFFFFFF, ax, 107 - up, ax - 6.5f, 114.5f - up, ax + 6.5f, 114.5f - up);
                    }
                }
                break;
            case SleepBonus.ST_LAMP:
                glow(c, px, b.lampX(), b.lampY() - 6, 24 + 3 * pulse, a);
                break;
            default:
                break;
        }
    }

    private void glow(Canvas c, Pix px, float x, float y, float r, int alpha) {
        px.circle(c, x, y, r + 5, (alpha / 3 << 24) | 0xFFE680);
        px.circle(c, x, y, r, (alpha / 2 << 24) | 0xFFF3A0);
    }

    private void sparks(Canvas c, Pix px, SleepBonus b) {
        if (b.sparkT <= 0) return;
        float t = 1 - b.sparkT / 0.7f;
        if (!b.dressed) return;
        float x = b.dressT < SleepBonus.T_DRESS ? b.boyX() : b.teddySnapped && !b.tucked ? b.teddyTargetX() : b.bedL + 60;
        px.sparkle(c, x, b.dressT < SleepBonus.T_DRESS ? 100 : 92, t);
    }

    private void hint(Canvas c, Pix px, SleepBonus b) {
        if (!b.showHint()) return;
        float[] t = b.hintTarget();
        if (t == null) return;
        float k = (b.time * 0.9f) % 1f;
        switch (b.stage()) {
            case SleepBonus.ST_PAJAMAS:
                px.hand(c, WakeBonusView.lerp(t[0], b.boyX() - 8, k), WakeBonusView.lerp(t[1], 118, k));
                break;
            case SleepBonus.ST_TEDDY:
                px.hand(c, WakeBonusView.lerp(t[0], b.teddyTargetX(), k), WakeBonusView.lerp(t[1], b.teddyTargetY(), k));
                break;
            case SleepBonus.ST_BLANKET:
                px.hand(c, t[0] - k * 20, t[1] - k * 26);
                break;
            default:
                px.hand(c, t[0], t[1] + (float) Math.sin(b.time * 8) * 2);
                break;
        }
    }
}
