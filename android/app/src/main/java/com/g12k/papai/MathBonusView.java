package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the math screen: the groups of little pictures, the big digits, the answer buttons and the counting lights. */
final class MathBonusView implements BonusView {
    private static final int[] BUTTON = {0xFF3DA9F5, 0xFFF59E3D, 0xFFB55FE0, 0xFFE0606A};
    private static final int GREEN = 0xFF3CB44B, DIM = 0xFF9AA3AD, CARD = 0xFFFDF3D8, CARD_OK = 0xFFC8F2B8;
    private static final int WHITE = 0xFFFFFFFF, YELLOW = 0xFFFFE066, GLOW = 0xCCFFE066;
    private static final int BIRD_BODY = 0xFF4A90D9, BIRD_WING = 0xFF2F6DB5, BEAK = 0xFFF5A623;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        MathBonus b = (MathBonus) bonus;
        float cx = b.viewW / 2f;
        if (b.kind == MathBonus.MORE) drawCards(c, px, b);
        drawEquation(c, px, b);
        if (b.kind == MathBonus.ADD || b.kind == MathBonus.MISSING) {
            px.text(c, "+", cx, MathBonus.AREA_Y + MathBonus.AREA_H / 2f - 14, 4, WHITE);
        }
        for (int i = 0; i < b.no; i++) drawObject(c, px, b, i);
        if (b.kind != MathBonus.MORE) drawButtons(c, px, b);
        if (b.answered) {
            px.sparkle(c, cx - 30, 70, Math.min(1, b.celeb / 0.8f));
            px.sparkle(c, cx + 30, 70, Math.min(1, b.celeb / 0.8f));
        }
        int next = b.answered ? -1 : b.nextToCount();
        if (next >= 0 && (b.nudge > 0 || b.showHint() || b.taps.counted == 0)) { // call the finger to the next object to count
            float pulse = (float) Math.abs(Math.sin(b.time * 6));
            px.circle(c, b.ox[next], b.oy[next], 8 * b.os + 2 * pulse, 0x44FFE066);
        }
        if (b.showHint() && !b.answered) {
            if (next >= 0) {
                px.hand(c, b.ox[next] + (float) Math.sin(b.time * 8) * 3, b.oy[next] + 4);
            } else {
                float[] h = b.hintAt();
                px.hand(c, h[0] + (float) Math.sin(b.time * 8) * 4, h[1]);
            }
        }
    }

    private static void drawCards(Canvas c, Pix px, MathBonus b) {
        for (int i = 0; i < 2; i++) {
            float[] r = b.buttonRect(i);
            boolean right = i == b.correct;
            float dx = b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0;
            int color = b.answered ? (right ? CARD_OK : DIM) : CARD;
            px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 5, color);
            if (!b.answered && b.glow && right) {
                px.roundBox(c, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, 6, YELLOW);
                px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 5, color);
            }
            if (b.answered && right) px.sparkle(c, r[0] + r[2] / 2, r[1] + 14, Math.min(1, b.celeb / 0.8f));
        }
    }

    private static void drawEquation(Canvas c, Pix px, MathBonus b) {
        String[] eq = b.equation();
        if (eq == null) return;
        float total = 0;
        float[] w = new float[eq.length];
        for (int i = 0; i < eq.length; i++) {
            w[i] = eq[i].equals("=") ? 14 : Pix.textWidth(eq[i], 3);
            total += w[i] + (i > 0 ? 8 : 0);
        }
        float x = b.viewW / 2f - total / 2;
        for (int i = 0; i < eq.length; i++) {
            float mid = x + w[i] / 2;
            String t = eq[i];
            if (t.equals("=")) {
                px.rect(c, x - 1, MathBonus.NUM_Y + 4, 16, 5, Pix.OUTLINE);
                px.rect(c, x - 1, MathBonus.NUM_Y + 12, 16, 5, Pix.OUTLINE);
                px.rect(c, x, MathBonus.NUM_Y + 5, 14, 3, WHITE);
                px.rect(c, x, MathBonus.NUM_Y + 13, 14, 3, WHITE);
            } else if (t.equals("?")) {
                String shown = b.answered ? String.valueOf(b.answer) : "?";
                px.text(c, shown, mid, MathBonus.NUM_Y, 3, b.answered ? 0xFF8FE88F : YELLOW);
            } else {
                px.text(c, t, mid, MathBonus.NUM_Y, 3, WHITE);
            }
            x += w[i] + 8;
        }
    }

    private static Bitmap sprite(Pix px, MathBonus b) {
        boolean step = ((int) (b.time * 3)) % 2 == 0;
        switch (b.objType) {
            case 4:
                return px.coin;
            case 5:
                return px.star;
            case 6:
                return px.heart;
            case 7:
                return step ? px.dog0 : px.dog1;
            case 8:
                return step ? px.cat0 : px.cat1;
            default:
                return px.fruit[b.objType];
        }
    }

    private static void drawObject(Canvas c, Pix px, MathBonus b, int i) {
        float x = b.ox[i], y = b.oy[i];
        int s = b.os;
        if (b.ghost(i) && !b.answered) {
            px.rect(c, x - 6 * s, y - 8 * s, 12 * s, 16 * s, Pix.OUTLINE);
            px.rect(c, x - 6 * s + 1, y - 8 * s + 1, 12 * s - 2, 16 * s - 2, 0x66FFFFFF);
            if (b.lit[i] > 0) px.ball(c, x, y, 7 * s, GLOW);
            px.text(c, "?", x, y - 5, 1 + s, YELLOW);
            numberAbove(c, px, b, i, x, y);
            return;
        }
        float jump = 0;
        if (b.answered) jump = -Math.abs((float) Math.sin(b.celeb * 9 + i * 0.7f)) * 7 * Math.max(0, 1 - b.celeb / 1.8f);
        if (b.flies(i) && b.flyT > 0) {
            x += b.flyT * 55;
            y -= b.flyT * 40 + (float) Math.sin(b.flyT * 12) * 3;
            if (b.flyT > 2.5f) return;
            drawBird(c, px, x, y, s, b.time * 14);
            return;
        }
        if (b.lit[i] > 0) px.ball(c, x, y + jump, 9 * s, GLOW);
        if (b.objType == MathBonus.BIRD) {
            drawBird(c, px, x, y + jump, s, b.time * 3 + i);
        } else {
            Bitmap bm = sprite(px, b);
            px.sprite(c, bm, x - bm.getWidth() * s / 2f, y - bm.getHeight() * s / 2f + jump, s);
        }
        numberAbove(c, px, b, i, x, y);
    }

    private static void numberAbove(Canvas c, Pix px, MathBonus b, int i, float x, float y) {
        if (b.lit[i] <= 0 && b.taps.number[i] > 0) { // the number the child gave stays on the object
            px.text(c, String.valueOf(b.taps.number[i]), x, y - 8 * b.os - 7, 1, YELLOW);
            return;
        }
        if (b.lit[i] > 0) px.text(c, String.valueOf(b.litNum[i]), x, y - 8 * b.os - 9, 2, WHITE);
    }

    /** A little round bird: body, wing, beak and an eye. */
    private static void drawBird(Canvas c, Pix px, float x, float y, int s, float flap) {
        float r = 5 * s;
        px.ball(c, x, y, r, BIRD_BODY);
        px.poly(c, BEAK, x + r - 1, y - 2, x + r + 3 * s, y, x + r - 1, y + 2);
        px.rect(c, x + r * 0.35f, y - r * 0.4f, 2, 2, Pix.OUTLINE);
        float wing = (float) Math.sin(flap) * 3;
        px.oval(c, x - r * 0.3f, y + 1 + wing, r * 0.6f, r * 0.35f, BIRD_WING);
        px.rect(c, x - 2, y + r, 1, 3, BEAK);
        px.rect(c, x + 2, y + r, 1, 3, BEAK);
    }

    private static void drawButtons(Canvas c, Pix px, MathBonus b) {
        for (int i = 0; i < b.n; i++) {
            float[] r = b.buttonRect(i);
            boolean right = i == b.correct;
            float dx = b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0;
            int color = BUTTON[i % BUTTON.length];
            if (b.answered) color = right ? GREEN : DIM;
            if (!b.answered && b.glow && right) {
                float pulse = 1 + (float) Math.sin(b.time * 8) * 1.5f;
                px.roundBox(c, r[0] - 3 - pulse, r[1] - 3 - pulse, r[2] + 6 + pulse * 2, r[3] + 6 + pulse * 2, 7, YELLOW);
            }
            px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 6, color);
            if (!b.answered && !b.countDone()) px.round(c, r[0] + dx, r[1], r[2], r[3], 6, 0x77303040); // wait: count first
            String d = String.valueOf(b.opt[i]);
            int sc = Pix.textWidth(d, 4) <= r[2] - 6 ? 4 : 3;
            px.text(c, d, r[0] + r[2] / 2 + dx, r[1] + (r[3] - 7 * sc) / 2, sc, WHITE);
        }
    }
}
