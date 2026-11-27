package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the cards: a star pattern on the back, a game sprite on the face, the flip squeeze and the sparkle of a found pair. */
final class MemoryBonusView implements BonusView {
    private static final int FACE = 0xFFFFFFFF, FOUND = 0xFFFFF3B0;

    private static Bitmap sprite(Pix px, int id) {
        if (id < 4) return px.fruit[id];
        switch (id) {
            case 4: return px.dog0;
            case 5: return px.cat0;
            case 6: return px.coin;
            case 7: return px.heart;
            default: return px.comp[id - 8][0];
        }
    }

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        MemoryBonus b = (MemoryBonus) bonus;
        for (int i = 0; i < b.n; i++) {
            float cx = b.cardX(i) + MemoryBonus.CARD_W / 2f, y = b.cardY(i);
            float a = b.flip[i];
            float s = Math.max(0.08f, Math.abs(2 * a - 1));
            float w = MemoryBonus.CARD_W * s;
            float bounce = b.matched[i] ? (float) Math.abs(Math.sin(b.time * 6 + i)) * 2 : 0;
            if (a > 0.5f) {
                px.roundBox(c, cx - w / 2, y - bounce, w, MemoryBonus.CARD_H, 4, b.matched[i] ? FOUND : FACE);
                if (s > 0.85f) {
                    Bitmap bm = sprite(px, b.sym[i]);
                    px.sprite(c, bm, cx - bm.getWidth(), y - bounce + (MemoryBonus.CARD_H - bm.getHeight() * 2) / 2f, 2);
                }
            } else {
                px.roundBox(c, cx - w / 2, y, w, MemoryBonus.CARD_H, 4, b.backColor);
                if (s > 0.85f) {
                    px.rect(c, cx - w / 2 + 3, y + 3, w - 6, 1, 0xFFFFFFFF);
                    px.rect(c, cx - w / 2 + 3, y + MemoryBonus.CARD_H - 4, w - 6, 1, 0xFFFFFFFF);
                    px.sprite(c, px.star, cx - 14 - px.star.getWidth() / 2f, y + 12, 1);
                    px.sprite(c, px.star, cx + 14 - px.star.getWidth() / 2f, y + 12, 1);
                    px.sprite(c, px.star, cx - px.star.getWidth(), y + MemoryBonus.CARD_H / 2f - px.star.getHeight(), 2);
                    px.sprite(c, px.star, cx - 14 - px.star.getWidth() / 2f, y + MemoryBonus.CARD_H - 20, 1);
                    px.sprite(c, px.star, cx + 14 - px.star.getWidth() / 2f, y + MemoryBonus.CARD_H - 20, 1);
                }
            }
            if (b.spark[i] > 0) px.sparkle(c, cx, y + MemoryBonus.CARD_H / 2f, 1 - b.spark[i] / 0.8f);
        }
        if (b.showHint()) {
            int i = b.hintCard();
            if (i >= 0) {
                float hx = b.cardX(i) + MemoryBonus.CARD_W / 2f + (float) Math.sin(b.time * 8) * 4;
                px.hand(c, hx, b.cardY(i) + MemoryBonus.CARD_H / 2f);
            }
        }
    }
}
