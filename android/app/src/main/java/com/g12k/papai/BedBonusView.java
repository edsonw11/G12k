package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the messy bed from the front, the crumpled blanket with its knob, the pillow, the toys and the toy box. */
final class BedBonusView implements BonusView {
    private static final int WOOD = 0xFFA8693A, WOOD_DARK = 0xFF6B3F22, SHEET = 0xFFFFF8EE;
    private static final int BLANKET = 0xFFFF7A59, BLANKET_DARK = 0xFFD9552F, KNOB = 0xFFFFE04A;
    private static final int PILLOW = 0xFFFF9EC7, PILLOW_DIMPLE = 0xFFE8739F;
    private static final int BOX = 0xFF3F9E5A, BOX_DARK = 0xFF23643A;
    private static final int BEAR = 0xFFB9793F, MUZZLE = 0xFFE7B07A, RED = 0xFFE8464F, YELLOW = 0xFFFFD23F;
    private static final int BLUE = 0xFF3DA9F5, SKY = 0xFF9BE0FF, WHEEL = 0xFF444455, WHITE = 0xFFFFFFFF;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        BedBonus b = (BedBonus) bonus;
        float cx = b.cx;
        // headboard, mattress and legs
        px.box(c, b.bedL - 6, 72, 16, 66, WOOD);
        px.box(c, b.bedL + 10, BedBonus.BED_TOP, b.bedR - b.bedL - 10, BedBonus.BED_BOTTOM - BedBonus.BED_TOP, SHEET);
        px.rect(c, b.bedL, 136, 8, 6, WOOD_DARK);
        px.rect(c, b.bedR - 8, 136, 8, 6, WOOD_DARK);
        // blanket: crumpled while it is pulled to one side, smooth once it covers the bed
        drawBlanket(c, px, b, 1);
        drawBlanket(c, px, b, 0);
        if (!b.blanketDone) px.ball(c, b.blanketX, BedBonus.KNOB_Y, 6, KNOB);
        // toy box on the floor, left of the bed
        float bx = b.toyBoxCx() - 16;
        px.box(c, bx, 140, 32, 32, BOX);
        px.rect(c, bx + 3, 143, 26, 6, BOX_DARK);
        for (int i = 0; i < b.toyCount; i++) {
            if (b.toyIn[i] && b.toySpark[i] > 0) px.sparkle(c, b.toyBoxCx(), 156, 1 - b.toySpark[i] / 0.6f);
        }
        // pillow on the bed or on the floor
        float shakeX = b.pillowShake > 0 ? (float) Math.sin(b.pillowShake * 60) * 2 : 0;
        px.roundBox(c, b.pillowX - 13 + shakeX, b.pillowY - 7, 26, 14, 6, PILLOW);
        px.rect(c, b.pillowX - 7 + shakeX, b.pillowY - 3, 3, 2, PILLOW_DIMPLE);
        px.rect(c, b.pillowX + 4 + shakeX, b.pillowY + 2, 3, 2, PILLOW_DIMPLE);
        if (b.pillowSnapped && b.pillowSpark > 0) px.sparkle(c, b.pillowX, b.pillowY, 1 - b.pillowSpark / 0.6f);
        // toys still on the floor
        for (int i = 0; i < b.toyCount; i++) {
            if (b.toyIn[i]) continue;
            float shake = b.toyShake[i] > 0 ? (float) Math.sin(b.toyShake[i] * 60) * 2 : 0;
            drawToy(c, px, b.toyKind[i], b.toyX[i] + shake, b.toyY[i]);
        }
        if (b.showHint()) {
            float[] t = b.nextTarget();
            if (t != null) px.hand(c, t[0] + (float) Math.sin(b.time * 8) * 6, t[1]);
        }
    }

    /**
     * The blanket as a wavy polygon from its edge to the right end of the bed. Called twice: first with grow 1 for the
     * dark outline (one pixel bigger on every side), then with grow 0 for the fill and the folds.
     */
    private void drawBlanket(Canvas c, Pix px, BedBonus b, int grow) {
        float e = b.blanketX, r = b.bedR - 1;
        float a = (1 - b.stretch()) * 5; // how crumpled the edge is: smooth once it covers the bed
        float top = BedBonus.BED_TOP + 2 - grow, bottom = BedBonus.BED_BOTTOM - 1 + grow;
        float left = grow; // the edge moves one pixel left for the outline
        px.poly(c, grow == 1 ? Pix.OUTLINE : BLANKET,
            e - left, top, e - a * 0.8f - left, top + 9, e + a * 0.6f - left, top + 18, e - a - left, top + 27,
            e + a * 0.4f - left, bottom, r + grow, bottom, r + grow, top);
        if (grow == 0 && r - e > 16) {
            for (int i = 0; i < b.wrinkle.length; i++) {
                float wx = e + (r - e) * b.wrinkle[i];
                px.line(c, wx, 106 + i * 8, wx + 10, 112 + i * 8, 2, BLANKET_DARK);
            }
        }
    }

    private void drawToy(Canvas c, Pix px, int kind, float x, float y) {
        switch (kind) {
            case BedBonus.TOY_TEDDY:
                px.ball(c, x - 6, y - 6, 3.5f, BEAR);
                px.ball(c, x + 6, y - 6, 3.5f, BEAR);
                px.ball(c, x, y - 3, 6, BEAR);
                px.ball(c, x, y + 6, 5, BEAR);
                px.rect(c, x - 3, y - 4, 2, 2, Pix.OUTLINE);
                px.rect(c, x + 1, y - 4, 2, 2, Pix.OUTLINE);
                px.rect(c, x - 1, y - 1, 3, 2, MUZZLE);
                break;
            case BedBonus.TOY_BALL:
                px.ball(c, x, y, 8, RED);
                px.rect(c, x - 6, y - 1, 12, 2, YELLOW);
                px.rect(c, x - 4, y - 5, 2, 2, WHITE);
                break;
            default: // toy car
                px.roundBox(c, x - 12, y - 2, 24, 8, 3, BLUE);
                px.roundBox(c, x - 6, y - 8, 12, 7, 3, SKY);
                px.ball(c, x - 7, y + 6, 3, WHEEL);
                px.ball(c, x + 7, y + 6, 3, WHEEL);
                break;
        }
    }
}
