package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Drawing of the level clear card: a big flag dropping in, the stars lighting up one by one, the coins counting up, the
 * letters of the word, and a hand that says "tap to go on" once everything is shown. Pix shapes and sprites only.
 */
final class ClearCardView {
    private static final int GOLD = 0xFFFFD23A, DARK = 0xFF4A4A60;

    void draw(Pix pix, Canvas c, Game g) {
        ClearCard card = g.clearCard;
        if (card == null) return;
        int w = g.viewW;
        LevelResult r = card.result;
        // soft sunrise sky and a field
        for (int i = 0; i < 9; i++) pix.rect(c, 0, i * 16, w, 16, i % 2 == 0 ? 0xFF9ADFF2 : 0xFFA9E6F6);
        pix.rect(c, 0, 144, w, 36, 0xFF73BF2E);
        pix.rect(c, 0, 144, w, 3, 0xFF9CE659);
        for (int i = 0; i < 6; i++) pix.circle(c, 30 + i * (w / 5f), 40 + (i % 3) * 6, 12 + (i % 2) * 4, 0xFFE9FCF4);
        bigFlag(pix, c, w * 0.14f + g.safeL * 0.5f, card.flag(), card.time);
        float cx = w / 2f + 10;
        String title = r.wordComplete() ? "PALAVRA COMPLETA!" : "MUITO BEM!";
        int ts = PixelFont.width(title, 3) <= w - 90 ? 3 : 2;
        float bounce = (float) Math.abs(Math.sin(Math.min(card.time, 1.2f) * 5)) * (card.time < 1.2f ? 3 : 0);
        pix.text(c, title, cx, 8 - bounce, ts, GOLD);
        stars(pix, c, card, cx, 40);
        if (card.time >= card.countStart()) {
            pix.sprite(c, pix.coin, cx - 34, 84, 2);
            pix.text(c, "x" + card.coinsShown(), cx + 6, 85, 2, Pix.WHITE);
            if (r.photos > 0) pix.text(c, "FOTOS x" + r.photos, cx + 60, 87, 1, Pix.WHITE);
        }
        if (r.lettersTotal > 0 && card.time >= card.lettersStart()) letters(pix, c, g, cx, 108);
        if (card.allShown() && ((int) (card.time * 2)) % 2 == 0) pix.hand(c, w - 28 - g.safeR, 140);
    }

    private void stars(Pix pix, Canvas c, ClearCard card, float cx, float y) {
        int n = card.result.lettersTotal > 0 ? LevelResult.MAX_STARS : LevelResult.MAX_STARS - 1;
        int earned = card.result.stars(), shown = card.starsShown();
        float step = 30, x0 = cx - (n * step) / 2f + (step - 21) / 2f;
        for (int i = 0; i < n; i++) {
            float x = x0 + i * step;
            if (i < earned) { // a star lights up when its turn comes
                if (i >= shown) continue;
                float age = Math.min(1f, (card.time - card.starsStart() - i * ClearCard.STAR_T) / 0.3f);
                float k = 1f + (1f - age) * 0.5f;
                pix.circle(c, x + 10.5f, y + 10.5f, 13 * age, 0x44FFE04A);
                pix.sprite(c, pix.star, x + 10.5f - 10.5f * k, y + 10.5f - 10.5f * k, 3);
            } else { // a star not won: a quiet empty slot
                pix.circle(c, x + 10.5f, y + 10.5f, 8, 0x55FFFFFF);
                pix.circle(c, x + 10.5f, y + 10.5f, 4, DARK);
            }
        }
    }

    private void letters(Pix pix, Canvas c, Game g, float cx, float y) {
        LetterSet ls = g.goals.letters;
        ClearCard card = g.clearCard;
        int n = card.result.lettersTotal, lit = card.lettersShown();
        float x0 = cx - n * 15 / 2f;
        String word = ls != null ? ls.pick.word : "";
        for (int i = 0; i < n; i++) {
            boolean on = i < lit;
            float x = x0 + i * 15;
            pix.roundBox(c, x, y, 13, 16, 2, on ? GOLD : 0xFF5A5F78);
            if (i < word.length()) pix.text(c, word.substring(i, i + 1), x + 6.5f, y + 1, 2, on ? Pix.OUTLINE : 0xFF9AA0B8);
        }
    }

    /** A pole at sx with a flag that drops from the top and waves. */
    private void bigFlag(Pix pix, Canvas c, float sx, float drop, float time) {
        float base = 146, top = 22;
        pix.rect(c, sx - 2, top, 5, base - top, Pix.OUTLINE);
        pix.rect(c, sx - 1, top + 1, 3, base - top - 2, 0xFFE8E8F0);
        pix.circle(c, sx + 0.5f, top - 2, 5, GOLD);
        float fy = top + 4 + (1 - drop) * -20 + (drop >= 1 ? 0 : 0);
        float wave = (float) Math.sin(time * 6) * 2f;
        float fx = sx + 3;
        pix.poly(c, Pix.OUTLINE, fx, fy - 1, fx + 38 + wave, fy + 11, fx, fy + 26);
        pix.poly(c, 0xFFE53935, fx, fy, fx + 36 + wave, fy + 11, fx, fy + 24);
        pix.rect(c, fx + 1, fy + 2, 12, 2, 0x66FFFFFF);
        pix.sprite(c, pix.star, fx + 5, fy + 8, 2);
    }
}
