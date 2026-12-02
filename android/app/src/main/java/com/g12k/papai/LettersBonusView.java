package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the letters screen: the big letter, the picture cards or the letter buttons, the language chip and the hint. */
final class LettersBonusView implements BonusView {
    private static final int[] BUTTON = {0xFF3DA9F5, 0xFFF59E3D, 0xFFB55FE0};
    private static final int GREEN = 0xFF3CB44B, DIM = 0xFF9AA3AD, CARD = 0xFFFDF3D8, CARD_OK = 0xFFC8F2B8;
    private static final int WHITE = 0xFFFFFFFF, YELLOW = 0xFFFFE066, BLUE = 0xFF2F80ED, NAVY = 0xFF2B3A67;
    private static final int INK = 0xFF1C3A8A, FIRST = 0xFFE53935, DARK = Pix.OUTLINE;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        LettersBonus b = (LettersBonus) bonus;
        float cx = b.viewW / 2f;
        drawChip(c, px, b);
        if (b.answered && b.trace != null) {
            drawTrace(c, px, b);
            return;
        }
        if (b.kind == LettersBonus.LETTER) {
            drawLetter(c, px, b);
            for (int i = 0; i < LettersBonus.N; i++) drawCard(c, px, b, i);
        } else {
            float bob = b.answered ? (float) Math.sin(b.celeb * 10) * 2 : 0;
            drawPic(c, px, b.target.pic, cx, 62 + bob, 1.4f, b.time);
            colored(c, px, b.target.text, b.kind == LettersBonus.SYLLABLE ? 2 : 1, cx, 98, b.viewW - 8, WHITE, YELLOW);
            for (int i = 0; i < LettersBonus.N; i++) drawButton(c, px, b, i);
        }
        if (b.answered) {
            px.sparkle(c, cx - 40, 60, Math.min(1, b.celeb / 0.8f));
            px.sparkle(c, cx + 40, 60, Math.min(1, b.celeb / 0.8f));
        }
        if (b.showHint() && !b.answered) {
            float[] h = b.hintAt();
            px.hand(c, h[0] + (float) Math.sin(b.time * 8) * 4, h[1]);
        }
    }

    /** After a right answer: the big dotted letter. Dots light up under the finger; a hand shows the way when the child waits. */
    private static void drawTrace(Canvas c, Pix px, LettersBonus b) {
        LetterTrace t = b.trace;
        float cx = b.viewW / 2f;
        float cell = t.cell, top = 40;
        float w = LetterShapes.W * cell, h = LetterShapes.H * cell;
        px.roundBox(c, cx - w / 2 - 8, top - 6, w + 16, h + 12, 6, NAVY);
        boolean ended = b.traceEnded;
        float bounce = ended ? -Math.abs((float) Math.sin(b.afterTrace * 9)) * 4 * Math.max(0, 1 - b.afterTrace / 1.5f) : 0;
        float pulse = (float) Math.abs(Math.sin(b.time * 5));
        for (int i = 0; i < t.size(); i++) {
            if (t.lit[i]) {
                px.ball(c, t.x[i], t.y[i] + bounce, 4.4f, ended ? 0xFF8FE88F : YELLOW);
            } else {
                px.circle(c, t.x[i], t.y[i], 3.6f + pulse * 0.8f, 0x99FFFFFF);
                px.circle(c, t.x[i], t.y[i], 2f, 0xFF6F7FB0);
            }
        }
        String trace = Lines.get("bonus.letters.trace");
        float tw = Pix.textWidth(trace, 1);
        if (!ended) px.text(c, tw <= b.viewW - 8 ? trace : Lines.get("bonus.letters.trace_short"), cx, 26, 1, WHITE);
        if (ended) {
            px.sparkle(c, cx - 40, 60, Math.min(1, b.afterTrace / 0.8f));
            px.sparkle(c, cx + 40, 60, Math.min(1, b.afterTrace / 0.8f));
        } else if (b.idle > 2.5f) {
            int n = t.next();
            if (n >= 0) px.hand(c, t.x[n] + (float) Math.sin(b.time * 8) * 3, t.y[n] + 4);
        }
        drawPic(c, px, b.target.pic, 34, 92, 0.7f, b.time);
    }

    private static void drawChip(Canvas c, Pix px, LettersBonus b) {
        int col = "pt".equals(b.lang) ? GREEN : "en".equals(b.lang) ? BLUE : 0xFFE0606A;
        float x = b.viewW - 36, y = 28;
        px.roundBox(c, x, y, 30, 16, 4, col);
        px.text(c, b.lang.toUpperCase(), x + 15, y + 1, 2, WHITE);
    }

    private static void drawLetter(Canvas c, Pix px, LettersBonus b) {
        float[] s = b.speakerRect();
        px.roundBox(c, s[0], s[1], s[2], s[3], 5, BLUE);
        float pulse = b.answered ? 0 : (float) Math.max(0, Math.sin(b.time * 5)) * 1.2f;
        float x = s[0] + 5, y = s[1] + 5;
        px.rect(c, x, y + 4, 4, 6, WHITE);
        px.poly(c, WHITE, x + 4, y + 4, x + 9, y, x + 9, y + 14, x + 4, y + 10);
        for (int i = 1; i <= 2; i++) {
            float rr = 2 + i * 3 + pulse;
            px.line(c, x + 9 + i * 3, y + 7 - rr / 2, x + 10 + i * 3, y + 7 + rr / 2, 1.5f, WHITE);
        }
        float[] r = b.letterRect();
        px.roundBox(c, r[0], r[1], r[2], r[3], 6, NAVY);
        float jump = b.answered ? -Math.abs((float) Math.sin(b.celeb * 9)) * 5 * Math.max(0, 1 - b.celeb / 1.8f) : 0;
        px.text(c, b.letter, b.viewW / 2f, r[1] + 4 + jump, 6, b.answered ? 0xFF8FE88F : YELLOW);
    }

    private void drawCard(Canvas c, Pix px, LettersBonus b, int i) {
        boolean right = i == b.correct;
        float[] r = b.rect(i);
        float dx = b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0;
        if (!b.answered && b.glow && right) {
            float pulse = 1 + (float) Math.sin(b.time * 8) * 1.5f;
            px.roundBox(c, r[0] - 3 - pulse, r[1] - 3 - pulse, r[2] + 6 + pulse * 2, r[3] + 6 + pulse * 2, 7, YELLOW);
        }
        px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 5, b.answered ? (right ? CARD_OK : DIM) : CARD);
        float cx = r[0] + r[2] / 2 + dx;
        float bob = b.answered && right ? (float) Math.sin(b.celeb * 10) * 2 : 0;
        drawPic(c, px, b.optPic[i], cx, r[1] + 28 + bob, 1f, b.time);
        colored(c, px, b.optText[i], 1, cx, r[1] + 58, r[2] - 4, INK, FIRST);
        if (b.answered && right) px.sparkle(c, cx, r[1] + 28, Math.min(1, b.celeb / 0.8f));
    }

    private void drawButton(Canvas c, Pix px, LettersBonus b, int i) {
        boolean right = i == b.correct;
        float[] r = b.rect(i);
        float dx = b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0;
        int color = BUTTON[i % BUTTON.length];
        if (b.answered) color = right ? GREEN : DIM;
        if (!b.answered && b.glow && right) {
            float pulse = 1 + (float) Math.sin(b.time * 8) * 1.5f;
            px.roundBox(c, r[0] - 3 - pulse, r[1] - 3 - pulse, r[2] + 6 + pulse * 2, r[3] + 6 + pulse * 2, 7, YELLOW);
        }
        px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 6, color);
        String d = b.optText[i];
        int sc = Pix.textWidth(d, 5) <= r[2] - 6 ? 5 : 4;
        px.text(c, d, r[0] + r[2] / 2 + dx, r[1] + (r[3] - 7 * sc) / 2, sc, WHITE);
    }

    /** Draws a word in upper case: the first "lead" letters in another color. Scale 2 when it fits, else 1. */
    private static void colored(Canvas c, Pix px, String s, int lead, float cx, float y, float maxW, int color, int leadColor) {
        int sc = Pix.textWidth(s, 2) <= maxW ? 2 : 1;
        String head = s.substring(0, lead), rest = s.substring(lead);
        float total = Pix.textWidth(s, sc);
        float left = cx - total / 2;
        px.text(c, head, left + Pix.textWidth(head, sc) / 2f, y, sc, leadColor);
        if (!rest.isEmpty()) px.text(c, rest, left + total - Pix.textWidth(rest, sc) / 2f, y, sc, color);
    }

    // pictures

    private static void drawPic(Canvas c, Pix px, String pic, float cx, float cy, float k, float t) {
        if (pic == null) return;
        if (pic.startsWith("x_")) drawExtra(c, px, pic, cx, cy, k);
        else WordArt.draw(c, px, pic, cx, cy, k, t);
    }

    private static void oval(Canvas c, Pix px, float x, float y, float rx, float ry, int col) {
        px.oval(c, x, y, rx, ry, DARK);
        px.oval(c, x, y, Math.max(0.5f, rx - 1), Math.max(0.5f, ry - 1), col);
    }

    /** Fan of triangles from a center point over an arc, used for the umbrella. */
    private static void fan(Canvas c, Pix px, float cx, float cy, float r, int gores, int c1, int c2, boolean outlineOnly) {
        for (int j = 0; j < gores; j++) {
            double a0 = Math.PI + j * Math.PI / gores, a1 = Math.PI + (j + 1) * Math.PI / gores;
            px.poly(c, outlineOnly ? DARK : (j % 2 == 0 ? c1 : c2), cx, cy,
                    cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r,
                    cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r);
        }
    }

    private static void drawExtra(Canvas c, Pix px, String pic, float cx, float cy, float k) {
        switch (pic) {
            case "x_star": {
                float[] pts = new float[20], inner = new float[20];
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    float r = i % 2 == 0 ? 21 : 9;
                    pts[i * 2] = cx + (float) Math.cos(a) * (r + 2) * k;
                    pts[i * 2 + 1] = cy + 2 * k + (float) Math.sin(a) * (r + 2) * k;
                    inner[i * 2] = cx + (float) Math.cos(a) * r * k;
                    inner[i * 2 + 1] = cy + 2 * k + (float) Math.sin(a) * r * k;
                }
                px.poly(c, DARK, pts);
                px.poly(c, 0xFFFFD60A, inner);
                break;
            }
            case "x_grapes": {
                px.line(c, cx, cy - 18 * k, cx + 2 * k, cy - 10 * k, 2, 0xFF8B5A2B);
                px.poly(c, 0xFF3CB44B, cx + 2 * k, cy - 16 * k, cx + 14 * k, cy - 20 * k, cx + 9 * k, cy - 10 * k);
                int[] row = {3, 2, 1};
                for (int r = 0; r < 3; r++) {
                    for (int i = 0; i < row[r]; i++) {
                        float x = cx + (i - (row[r] - 1) / 2f) * 13 * k;
                        px.ball(c, x, cy - 6 * k + r * 12 * k, 6.5f * k, r % 2 == 0 ? 0xFF8E4FD6 : 0xFFA567E6);
                        px.rect(c, x - 2 * k, cy - 9 * k + r * 12 * k, 2 * k, 2 * k, WHITE);
                    }
                }
                break;
            }
            case "x_egg":
                oval(c, px, cx, cy + 2 * k, 14 * k, 18 * k, 0xFFFFF1D0);
                px.circle(c, cx - 5 * k, cy - 4 * k, 2.5f * k, 0xFFF3D9A0);
                px.circle(c, cx + 5 * k, cy + 6 * k, 2.5f * k, 0xFFF3D9A0);
                px.circle(c, cx - 3 * k, cy + 10 * k, 2 * k, 0xFFF3D9A0);
                break;
            case "x_igloo":
                px.ball(c, cx, cy + 2 * k, 20 * k, 0xFFE8F4FF);
                px.line(c, cx - 18 * k, cy + 2 * k, cx + 18 * k, cy + 2 * k, 1, 0xFF9CC3E6);
                px.line(c, cx - 14 * k, cy - 8 * k, cx + 14 * k, cy - 8 * k, 1, 0xFF9CC3E6);
                px.line(c, cx - 5 * k, cy - 8 * k, cx - 5 * k, cy + 2 * k, 1, 0xFF9CC3E6);
                px.line(c, cx + 7 * k, cy - 8 * k, cx + 7 * k, cy + 2 * k, 1, 0xFF9CC3E6);
                px.roundBox(c, cx - 7 * k, cy + 8 * k, 14 * k, 14 * k, 6 * k, 0xFF4A6A8A);
                break;
            case "x_umbrella":
                px.line(c, cx, cy + 2 * k, cx, cy + 18 * k, 2.5f, DARK);
                px.line(c, cx, cy + 18 * k, cx - 5 * k, cy + 20 * k, 2.5f, DARK);
                fan(c, px, cx, cy + 2 * k, 23 * k, 4, 0, 0, true);
                fan(c, px, cx, cy + 2 * k, 21 * k, 4, 0xFFE53935, 0xFFFFD60A, false);
                px.line(c, cx, cy + 2 * k, cx, cy + 17 * k, 1.2f, 0xFF8B5A2B);
                break;
            default: // x_icecream
                px.poly(c, DARK, cx - 11 * k, cy, cx + 11 * k, cy, cx, cy + 26 * k);
                px.poly(c, 0xFFE8B66A, cx - 9 * k, cy + 1 * k, cx + 9 * k, cy + 1 * k, cx, cy + 22 * k);
                px.line(c, cx - 5 * k, cy + 3 * k, cx + 3 * k, cy + 15 * k, 1, 0xFFC48A3A);
                px.line(c, cx + 5 * k, cy + 3 * k, cx - 3 * k, cy + 15 * k, 1, 0xFFC48A3A);
                px.ball(c, cx, cy - 4 * k, 12 * k, 0xFFFF7AB6);
                px.ball(c, cx, cy - 14 * k, 8 * k, 0xFFFFF1D0);
                px.ball(c, cx + 3 * k, cy - 22 * k, 3 * k, 0xFFE53935);
        }
    }
}
