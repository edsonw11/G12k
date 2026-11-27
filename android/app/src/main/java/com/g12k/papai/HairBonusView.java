package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the friendly boy face, the brown hair with its messy tufts, the comb that follows the finger and the sparkles. */
final class HairBonusView implements BonusView {
    private static final int SKIN = 0xFFF6CCA6, SKIN_DARK = 0xFFE0AE88, CHEEK = 0xFFFF9A9A, MOUTH = 0xFFB0443B;
    private static final int HAIR = 0xFF6B3F22, HAIR_LIGHT = 0xFF8E5A34, COMB = 0xFFFFD23F;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        HairBonus b = (HairBonus) bonus;
        float cx = b.cx;
        // ears, face, cheeks, eyes, nose and smile
        px.ball(c, cx - 50, 112, 9, SKIN);
        px.ball(c, cx + 50, 112, 9, SKIN);
        px.ball(c, cx, 112, 50, SKIN);
        px.oval(c, cx - 30, 124, 7, 4, CHEEK);
        px.oval(c, cx + 30, 124, 7, 4, CHEEK);
        eye(c, px, cx - 18, 110);
        eye(c, px, cx + 18, 110);
        px.rect(c, cx - 2, 118, 4, 4, SKIN_DARK);
        px.oval(c, cx, 134, 12, 6, Pix.OUTLINE);
        px.oval(c, cx, 133, 11, 4, MOUTH);
        // the hair on top of the head, then the tufts sticking out of it
        px.oval(c, cx, HairBonus.CAP_Y, HairBonus.CAP_RX + 1, HairBonus.CAP_RY + 1, Pix.OUTLINE);
        px.oval(c, cx, HairBonus.CAP_Y, HairBonus.CAP_RX, HairBonus.CAP_RY, HAIR);
        px.oval(c, cx - 18, HairBonus.CAP_Y - 14, 12, 5, HAIR_LIGHT);
        for (HairBonus.Tuft t : b.tufts) {
            tuft(c, px, t, b.tipX(t), b.tipY(t));
            if (t.spark > 0) px.sparkle(c, b.tipX(t), b.tipY(t), 1 - t.spark / 0.6f);
        }
        // the comb, with its teeth pointing down
        float x = b.combX, y = b.combY;
        px.box(c, x - 14, y - 6, 28, 7, COMB);
        for (int k = 0; k < 7; k++) px.rect(c, x - 13 + k * 4, y + 1, 2, 6, COMB);
        if (b.showHint()) {
            HairBonus.Tuft t = b.nextTuft();
            if (t != null) px.hand(c, b.midX(t) + (float) Math.sin(b.time * 8) * 6, b.midY(t) + 2);
        }
    }

    private static void eye(Canvas c, Pix px, float x, float y) {
        px.oval(c, x, y, 7, 8, Pix.OUTLINE);
        px.oval(c, x, y, 6, 7, Pix.WHITE);
        px.oval(c, x + 1, y + 1, 3, 4, Pix.OUTLINE);
    }

    /** A tuft as a thin triangle from its base to its tip, with a dark outline. */
    private static void tuft(Canvas c, Pix px, HairBonus.Tuft t, float tipX, float tipY) {
        float dx = tipX - t.baseX, dy = tipY - t.baseY;
        float l = (float) Math.hypot(dx, dy);
        float nx = -dy / l * 3.5f, ny = dx / l * 3.5f; // half width, perpendicular to the tuft
        px.poly(c, Pix.OUTLINE, t.baseX + nx * 1.3f, t.baseY + ny * 1.3f, tipX, tipY, t.baseX - nx * 1.3f, t.baseY - ny * 1.3f);
        px.poly(c, HAIR_LIGHT, t.baseX + nx, t.baseY + ny, tipX, tipY, t.baseX - nx, t.baseY - ny);
    }
}
