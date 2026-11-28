package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the boy's big face with messy hair tufts, the comb that follows the finger, the sparkles when a tuft lies flat, and
 * at the end the mirror where he smiles at himself.
 */
final class HairBonusView implements BonusView {
    private static final int WALL = 0xFFE9E1FA, WALL_STRIPE = 0xFFDDD2F5;
    private static final int COMB = 0xFFFFC83D, COMB_SH = 0xFFD99A1E;
    private static final int MIRROR_FRAME = 0xFFFF8FB3, GLASS = 0xFFCDEEFF;

    private final BoyArt.Look look = new BoyArt.Look();
    private final BoyArt.Look mini = new BoyArt.Look();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        HairBonus b = (HairBonus) bonus;
        float cx = b.cx;
        px.rect(c, 0, Bonus.TOP, b.viewW, Game.H - Bonus.TOP, WALL);
        for (float x = 0; x < b.viewW; x += 20) px.rect(c, x, Bonus.TOP, 8, Game.H - Bonus.TOP, WALL_STRIPE);
        decor(c, px, b);

        boolean combed = b.combed();
        look.outfit = BoyArt.OUT_JERSEY;
        look.hair = combed ? BoyArt.HAIR_COMBED : b.progress() < 0.5f ? BoyArt.HAIR_CAP_MESSY : BoyArt.HAIR_CAP;
        boolean happy = b.giggle > 0 || b.mirrored;
        look.eyes = happy ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        look.mouth = happy ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
        float tx = combed ? b.mirrorX() : b.combX;
        look.lookX = Math.max(-1, Math.min(1, (tx - cx) / 50f));
        look.lookY = combed ? 0.2f : Math.max(-1, Math.min(1, (b.combY - HairBonus.HEAD_Y) / 50f));

        BoyArt.shoulders(c, px, cx, HairBonus.HEAD_Y + HairBonus.HEAD_R - 6, 144, Game.H, look);
        float wob = b.giggle > 0 ? (float) Math.sin(b.time * 30) * 1.2f : 0;
        c.save();
        c.translate(wob, 0);
        tufts(c, px, b);
        BoyArt.head(c, px, cx, HairBonus.HEAD_Y, HairBonus.HEAD_R, look, b.time);
        combedStrokes(c, px, b);
        c.restore();
        for (HairBonus.Tuft t : b.tufts) {
            if (t.spark > 0) px.sparkle(c, b.tipX(t), b.tipY(t) - 2, 1 - t.spark / 0.6f);
        }
        mirror(c, px, b);
        if (!combed) comb(c, px, b);
        hint(c, px, b);
    }

    /** A side table with a spray bottle and a plant, to fill the left of the room. */
    private void decor(Canvas c, Pix px, HairBonus b) {
        float x = b.cx - 106;
        px.roundBox(c, x - 14, 150, 40, 8, 2, 0xFFB9783E);
        px.rect(c, x - 10, 158, 4, 22, 0xFF8E5A2A);
        px.rect(c, x + 16, 158, 4, 22, 0xFF8E5A2A);
        // spray bottle
        px.roundBox(c, x - 8, 130, 12, 20, 3, 0xFF6CC3F0);
        px.rect(c, x - 6, 133, 3, 12, 0xFFBFE6FF);
        px.roundBox(c, x - 6, 124, 8, 6, 1, 0xFFFFFFFF);
        px.rect(c, x - 2, 119, 12, 4, 0xFFFF8FB3);
        // plant
        px.roundBox(c, x + 10, 138, 12, 12, 2, 0xFFE0463C);
        px.ball(c, x + 12, 132, 4, 0xFF58B85A);
        px.ball(c, x + 19, 130, 4, 0xFF58B85A);
        px.ball(c, x + 16, 126, 4, 0xFF7CCB6A);
    }

    private void tufts(Canvas c, Pix px, HairBonus b) {
        for (int pass = 0; pass < 2; pass++) {
            for (HairBonus.Tuft t : b.tufts) {
                if (t.strokes == 0) continue;
                float w = 12 * (1 - 0.35f * b.flatness(t));
                BoyArt.spike(c, px, t.baseX, t.baseY, b.tipX(t), b.tipY(t), w, BoyArt.HAIR, pass);
            }
        }
    }

    /** A soft shine on each tuft that was combed, so the neat hair shows the strokes of the comb. */
    private void combedStrokes(Canvas c, Pix px, HairBonus b) {
        for (HairBonus.Tuft t : b.tufts) {
            if (t.strokes > 0) continue;
            float dx = b.cx - t.baseX, dy = HairBonus.CAP_Y - t.baseY, d = (float) Math.hypot(dx, dy);
            float ux = dx / d, uy = dy / d;
            float sx = t.baseX + ux * 4, sy = t.baseY + uy * 4;
            px.line(c, sx, sy, sx + ux * 8 + t.combedX * 0.4f, sy + uy * 8 + t.combedY * 0.4f, 1f, BoyArt.HAIR_HI);
        }
    }

    private void comb(Canvas c, Pix px, HairBonus b) {
        float x = b.combX, y = b.combY;
        c.save();
        c.rotate(-12, x, y);
        px.roundBox(c, x - 14, y - 9, 36, 9, 3, COMB);
        px.rect(c, x - 12, y - 7, 30, 2, 0xFFFFE58A);
        px.rect(c, x - 12, y - 3, 30, 2, COMB_SH);
        for (int k = 0; k < 9; k++) px.rect(c, x - 13 + k * 3.6f, y, 2, 7, 0xFFFFFFFF);
        px.rect(c, x - 14, y - 1, 36, 1, Pix.OUTLINE);
        c.restore();
    }

    private void mirror(Canvas c, Pix px, HairBonus b) {
        if (!b.combed()) return;
        float mx = b.mirrorX(), my = HairBonus.MIRROR_Y;
        float pop = Math.min(1, b.mirrorTime * 4);
        float bounce = b.mirrored ? 0 : (float) Math.sin(b.time * 6) * 1.5f;
        px.line(c, mx, my + 22, mx, my + 42, 7, Pix.OUTLINE);
        px.line(c, mx, my + 22, mx, my + 42, 5, MIRROR_FRAME);
        px.oval(c, mx, my + bounce, 21 + pop * 2, 27 + pop * 2, Pix.OUTLINE);
        px.oval(c, mx, my + bounce, 20 + pop * 2, 26 + pop * 2, MIRROR_FRAME);
        px.oval(c, mx, my + bounce, 16, 22, Pix.OUTLINE);
        px.oval(c, mx, my + bounce, 15, 21, GLASS);
        // the boy in the mirror: neat hair, a big smile once he looks at himself
        mini.outfit = BoyArt.OUT_JERSEY;
        mini.hair = BoyArt.HAIR_COMBED;
        mini.eyes = b.mirrored ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        mini.mouth = b.mirrored ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
        c.save();
        c.clipRect(mx - 15, my - 21 + bounce, mx + 15, my + 21 + bounce);
        BoyArt.head(c, px, mx, my + 4 + bounce, 15, mini, b.time);
        c.restore();
        px.rect(c, mx - 11, my - 16 + bounce, 3, 8, 0x88FFFFFF);
        if (b.mirrored) {
            px.sparkle(c, mx - 10, my - 20, (b.mirrorTime * 1.5f) % 1f);
            px.sparkle(c, mx + 12, my + 8, (b.mirrorTime * 1.5f + 0.5f) % 1f);
        }
    }

    private void hint(Canvas c, Pix px, HairBonus b) {
        if (!b.showHint()) return;
        if (b.combed()) {
            if (!b.mirrored) px.hand(c, b.mirrorX() + (float) Math.sin(b.time * 8) * 3, HairBonus.MIRROR_Y + 8);
            return;
        }
        HairBonus.Tuft t = b.nextTuft();
        if (t != null) px.hand(c, b.midX(t) + (float) Math.sin(b.time * 8) * 6, b.midY(t));
    }
}
