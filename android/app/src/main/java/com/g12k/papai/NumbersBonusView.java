package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the numbers screen: the language chip, the digit buttons with their words, the groups to count and the balloons. */
final class NumbersBonusView implements BonusView {
    private static final int[] BUTTON = {0xFF3DA9F5, 0xFFF59E3D, 0xFFB55FE0, 0xFFE0606A};
    private static final int[] BALLOON = {0xFFE0606A, 0xFF3DA9F5, 0xFFF5C83D, 0xFF5CC76B, 0xFFB55FE0, 0xFFF59E3D};
    private static final int GREEN = 0xFF3CB44B, DIM = 0xFF9AA3AD;
    private static final int WHITE = 0xFFFFFFFF, YELLOW = 0xFFFFE066, GLOW = 0xCCFFE066;
    private static final int EN_CHIP = 0xFF2F6DB5, ES_CHIP = 0xFFD9423B;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        NumbersBonus b = (NumbersBonus) bonus;
        float cx = b.viewW / 2f;
        drawChip(c, px, b);
        if (b.kind == NumbersBonus.POP) {
            drawBalloons(c, px, b);
        } else {
            if (b.kind == NumbersBonus.COUNT) {
                for (int i = 0; i < b.no; i++) drawObject(c, px, b, i);
                if (b.answered) {
                    px.text(c, NumbersBonus.word(b.lang, b.answer), cx, NumbersBonus.WORD_Y, 2, YELLOW);
                }
            }
            drawButtons(c, px, b);
        }
        if (b.answered) {
            float t = Math.min(1, b.celeb / 0.8f);
            px.sparkle(c, cx - 36, 80, t);
            px.sparkle(c, cx + 36, 80, t);
        }
        if (b.showHint() && !b.answered) {
            float[] h = b.hintAt();
            px.hand(c, h[0] + (float) Math.sin(b.time * 8) * 4, h[1]);
        }
    }

    /** The language chip, so the child knows which language is being spoken. */
    private static void drawChip(Canvas c, Pix px, NumbersBonus b) {
        boolean es = "es".equals(b.lang);
        String t = es ? "ESPAÑOL" : "ENGLISH";
        float w = Pix.textWidth(t, 2) + 14;
        float x = b.viewW / 2f - w / 2;
        if (b.kind == NumbersBonus.LISTEN) x = 6;
        px.roundBox(c, x, NumbersBonus.CHIP_Y - 2, w, 18, 5, es ? ES_CHIP : EN_CHIP);
        px.text(c, t, x + w / 2, NumbersBonus.CHIP_Y + 1, 2, WHITE);
        if (b.kind == NumbersBonus.LISTEN) {
            // a little speaker that wiggles while it talks
            float sx = b.viewW - 20, sy = NumbersBonus.CHIP_Y + 7;
            px.rect(c, sx - 8, sy - 3, 5, 7, WHITE);
            px.poly(c, WHITE, sx - 4, sy - 3, sx + 2, sy - 8, sx + 2, sy + 8, sx - 4, sy + 4);
            float w2 = (float) Math.sin(b.time * 8) * 1.5f;
            px.rect(c, sx + 5 + w2, sy - 3, 2, 7, WHITE);
        }
    }

    private static Bitmap sprite(Pix px, NumbersBonus b) {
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

    private static void drawObject(Canvas c, Pix px, NumbersBonus b, int i) {
        float x = b.ox[i], y = b.oy[i];
        int s = b.os;
        float jump = 0;
        if (b.lit[i] > 0) jump = -3;
        if (b.lit[i] > 0) px.ball(c, x, y + jump, 9 * s, GLOW);
        Bitmap bm = sprite(px, b);
        px.sprite(c, bm, x - bm.getWidth() * s / 2f, y - bm.getHeight() * s / 2f + jump, s);
        if (b.lit[i] > 0) px.text(c, String.valueOf(b.litNum[i]), x, y - 8 * s - 9, 2, WHITE);
    }

    private static void drawButtons(Canvas c, Pix px, NumbersBonus b) {
        boolean words = b.kind == NumbersBonus.LISTEN;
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
            String d = String.valueOf(b.opt[i]);
            int sc = Pix.textWidth(d, 4) <= r[2] - 6 ? 4 : 3;
            float mid = r[0] + r[2] / 2 + dx;
            if (words) {
                float top = r[1] + (r[3] - (7 * sc + 4 + 7)) / 2;
                px.text(c, d, mid, top, sc, WHITE);
                String w = NumbersBonus.word(b.lang, b.opt[i]);
                px.text(c, w, mid, top + 7 * sc + 4, 1, WHITE);
            } else {
                px.text(c, d, mid, r[1] + (r[3] - 7 * sc) / 2, sc, WHITE);
            }
        }
    }

    private static void drawBalloons(Canvas c, Pix px, NumbersBonus b) {
        for (int i = 0; i < b.pn; i++) {
            float x = b.balloonX(i), y = b.balloonY(i);
            if (b.popped[i]) {
                if (b.bpop[i] > 0) {
                    float t = 1 - b.bpop[i] / 0.5f;
                    px.sparkle(c, x, y, t);
                }
                continue;
            }
            float dx = b.bshake[i] > 0 ? (float) Math.sin(b.bshake[i] * 50) * 3 : 0;
            boolean target = b.bval[i] == b.start + b.next;
            if (b.glow && target && !b.answered) {
                float pulse = (float) Math.sin(b.time * 8) * 1.5f;
                px.ball(c, x + dx, y, NumbersBonus.BALLOON_R + 4 + pulse, YELLOW);
            }
            px.line(c, x + dx, y + NumbersBonus.BALLOON_R, x + dx + (float) Math.sin(b.time * 3 + i) * 2, y + NumbersBonus.BALLOON_R + 12, 1, Pix.OUTLINE);
            px.ball(c, x + dx, y, NumbersBonus.BALLOON_R, BALLOON[i % BALLOON.length]);
            px.rect(c, x + dx - 7, y - 9, 3, 3, 0x88FFFFFF);
            String d = String.valueOf(b.bval[i]);
            int sc = Pix.textWidth(d, 3) <= 2 * NumbersBonus.BALLOON_R - 6 ? 3 : 2;
            px.text(c, d, x + dx, y - 3.5f * sc, sc, WHITE);
        }
        if (b.next > 0 && !b.answered) {
            String w = NumbersBonus.word(b.lang, b.start + b.next - 1);
            px.text(c, w, b.viewW / 2f, 160, 2, YELLOW);
        }
    }
}
