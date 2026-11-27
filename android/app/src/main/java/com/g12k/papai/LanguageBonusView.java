package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the English or Spanish bonus: the speaker to replay the word, the picture cards, balloons, baskets and scenes. */
final class LanguageBonusView implements BonusView {
    private static final int CARD = 0xFFFDF3D8, CARD_OK = 0xFFC8F2B8, BLUE = 0xFF2F80ED, GREEN = 0xFF3CB44B, TEXT = 0xFFFFFFFF;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        LanguageBonus b = (LanguageBonus) bonus;
        if (b.phase == LanguageBonus.P_LEARN) {
            drawLearn(c, px, b);
        } else {
            drawSpeaker(c, px, b);
            if (b.type == LanguageBonus.PHRASE) px.text(c, b.target.in(b.lang), b.viewW / 2f, 62, fit(b.target.in(b.lang), b.viewW - 8), TEXT);
            for (int i = 0; i < b.n; i++) drawOption(c, px, b, i);
        }
        if (b.showHint() && !b.answered) {
            float[] h = b.hintAt();
            px.hand(c, h[0] + (float) Math.sin(b.time * 8) * 4, h[1]);
        }
    }

    /** The biggest text scale (1 to 3) at which the text fits in the width. */
    private static int fit(String s, float width) {
        for (int sc = 3; sc > 1; sc--) if (Pix.textWidth(s, sc) <= width) return sc;
        return 1;
    }

    private static void label(Canvas c, Pix px, LanguageBonus b, String s, float cx, float y, float maxW, int color) {
        int sc = Math.min(2, fit(s, maxW));
        float half = Pix.textWidth(s, sc) / 2f + 2;
        float x = Math.max(half, Math.min(b.viewW - half, cx));
        px.text(c, s, x, y, sc, color);
    }

    private void drawSpeaker(Canvas c, Pix px, LanguageBonus b) {
        float[] r = b.speakerRect();
        float pulse = b.answered ? 0 : (float) Math.max(0, Math.sin(b.time * 5)) * 1.2f;
        px.roundBox(c, r[0], r[1], r[2], r[3], 5, BLUE);
        float x = r[0] + 9, y = r[1] + 8;
        px.rect(c, x, y + 4, 5, 6, TEXT);
        px.poly(c, TEXT, x + 5, y + 4, x + 11, y, x + 11, y + 14, x + 5, y + 10);
        for (int i = 1; i <= 2; i++) {
            float rr = 3 + i * 3 + pulse;
            px.line(c, x + 14 + i * 3, y + 7 - rr / 2, x + 15 + i * 3, y + 7 + rr / 2, 1.5f, TEXT);
        }
    }

    private void drawOption(Canvas c, Pix px, LanguageBonus b, int i) {
        Words.Word w = b.opt[i];
        boolean right = i == b.correct;
        float[] r = b.cellRect(i);
        float cx = b.cellCx(i);
        float dx = b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0;
        float cy = LanguageBonus.ART_Y;
        if (b.type == LanguageBonus.COLOR) {
            drawBalloon(c, px, b, i, w, cx + dx, right);
            return;
        }
        if (b.answered && !right) return;
        float bob = b.answered ? (float) Math.sin(b.celeb * 10) * 2 : 0;
        px.roundBox(c, r[0] + 2 + dx, r[1], r[2] - 4, r[3], 4, b.answered ? CARD_OK : CARD);
        float k = b.type == LanguageBonus.PHRASE ? 1.7f : 1f;
        if (b.type == LanguageBonus.COUNT) WordArt.basket(c, px, Words.numberOf(w), cx + dx, cy + bob, 1.2f);
        else WordArt.draw(c, px, w.pic, cx + dx, cy + bob, k, b.time);
        if (b.answered) {
            if (b.type != LanguageBonus.PHRASE) label(c, px, b, w.in(b.lang), cx, 148, b.viewW - 8, 0xFF1C3A8A);
            px.sparkle(c, cx, cy, Math.min(1, b.celeb / 0.8f));
        }
    }

    private void drawBalloon(Canvas c, Pix px, LanguageBonus b, int i, Words.Word w, float cx, boolean right) {
        int col = WordArt.colorOf(w.pic);
        float rise = Math.max(0, 1 - b.roundTime * 1.2f);
        float y = 112 + rise * 80 + (float) Math.sin(b.time * 2 + i * 1.7f) * 3;
        if (b.answered && right) {
            float t = Math.min(1, b.celeb / 0.5f);
            if (t < 1) WordArt.pop(c, px, col, cx, 112, t);
            px.sparkle(c, cx, 112, Math.min(1, b.celeb / 0.8f));
            label(c, px, b, w.in(b.lang), cx, 148, b.viewW - 8, TEXT);
        } else if (!b.answered) {
            WordArt.balloon(c, px, col, cx, y, 1.2f);
        }
    }

    private void drawLearn(Canvas c, Pix px, LanguageBonus b) {
        Words.Word w = b.target;
        float cx = b.viewW / 2f;
        float bob = (float) Math.sin(b.time * 3) * 2;
        WordArt.draw(c, px, w.pic, cx, 90 + bob, 1.5f, b.time);
        String s = w.in(b.lang);
        px.text(c, s, cx, 142, fit(s, b.viewW - 8), TEXT);
        float[] r = b.continueRect();
        px.roundBox(c, r[0], r[1], r[2], r[3], 6, GREEN);
        float mx = r[0] + r[2] / 2, my = r[1] + r[3] / 2;
        px.poly(c, TEXT, mx - 7, my - 10, mx + 10, my, mx - 7, my + 10);
    }
}
