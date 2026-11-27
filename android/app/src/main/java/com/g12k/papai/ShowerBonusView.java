package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the shower room, the boy in swim trunks, the mud and foam spots, the soap, the handle, the shower head and the water. */
final class ShowerBonusView implements BonusView {
    private static final int TILE = 0xFFD8F1F8, TILE_LINE = 0xFFB4DEEA, FLOOR = 0xFFB9D7E0;
    private static final int SKIN = 0xFFF6CCA6, HAIR = 0xFF5A3A1E, TRUNKS = 0xFFE8483C, STRIPE = 0xFFFFD84A;
    private static final int MOUTH = 0xFF8A2B2B, MUD = 0xFF7A4A2A, MUD_DARK = 0xFF4E2D17;
    private static final int WHITE = 0xFFFFFFFF, BUBBLE = 0xEEFFFFFF;
    private static final int METAL = 0xFFB8C2CC, RED = 0xFFE0463C, WATER = 0xFF3DA9F5, SOAP = 0xFFF7A8C4;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        ShowerBonus b = (ShowerBonus) bonus;
        float cx = b.cx;
        // the shower room: tiles on the wall and a floor strip
        px.rect(c, 0, Bonus.TOP, b.viewW, ShowerBonus.FLOOR_Y - Bonus.TOP, TILE);
        for (int x = 0; x < b.viewW; x += 20) px.rect(c, x, Bonus.TOP, 1, ShowerBonus.FLOOR_Y - Bonus.TOP, TILE_LINE);
        px.rect(c, 0, ShowerBonus.FLOOR_Y, b.viewW, 10, FLOOR);
        // the boy: legs, body, arms, swim trunks, head and face
        px.box(c, cx - 16, 134, 12, 36, SKIN);
        px.box(c, cx + 4, 134, 12, 36, SKIN);
        px.box(c, cx - 18, 88, 36, 32, SKIN);
        px.box(c, cx - 28, 92, 10, 34, SKIN);
        px.box(c, cx + 18, 92, 10, 34, SKIN);
        px.box(c, cx - 19, 118, 38, 16, TRUNKS);
        px.rect(c, cx - 19, 124, 38, 3, STRIPE);
        px.ball(c, cx, 70, 16, SKIN);
        px.oval(c, cx, 58, 15, 8, HAIR);
        px.rect(c, cx - 7, 68, 3, 4, Pix.OUTLINE);
        px.rect(c, cx + 4, 68, 3, 4, Pix.OUTLINE);
        px.rect(c, cx - 5, 78, 10, 2, MOUTH);
        // the mud spots, the foam and the sparkle when a spot is rinsed clean
        for (int i = 0; i < b.spotCount; i++) {
            float x = b.spotX[i], y = b.spotY[i];
            if (b.state[i] == ShowerBonus.MUD) {
                px.ball(c, x, y, 5, MUD);
                px.rect(c, x - 2, y - 1, 2, 2, MUD_DARK);
                px.rect(c, x + 1, y + 2, 2, 1, MUD_DARK);
            } else if (b.state[i] == ShowerBonus.FOAM) {
                px.ball(c, x - 3, y, 3, WHITE);
                px.ball(c, x + 3, y, 3, WHITE);
                px.ball(c, x, y - 3, 3, WHITE);
            } else if (b.shine[i] > 0) {
                px.sparkle(c, x, y, 1 - b.shine[i] / 0.6f);
            }
        }
        for (float[] bub : b.bubbles) px.ball(c, bub[0], bub[1], 2, BUBBLE);
        // the soap, only in the first stage
        if (b.stage == ShowerBonus.STAGE_SOAP) {
            px.roundBox(c, b.soapX - 9, b.soapY - 5, 18, 10, 3, SOAP);
            px.rect(c, b.soapX - 5, b.soapY - 2, 4, 2, WHITE);
        }
        // the water falling from the head, then the pipe and the shower head
        for (float[] d : b.drops) px.rect(c, d[0], d[1], 2, 4, WATER);
        px.rect(c, b.headX - 2, Bonus.TOP, 4, ShowerBonus.HEAD_Y - Bonus.TOP, METAL);
        px.roundBox(c, b.headX - 14, ShowerBonus.HEAD_Y, 28, 8, 3, METAL);
        for (int k = 0; k < 5; k++) px.rect(c, b.headX - 10 + k * 5, ShowerBonus.HEAD_Y + 3, 2, 2, Pix.OUTLINE);
        // the shower handle on the wall: red when the water is off, blue when it is on
        px.rect(c, 0, ShowerBonus.HANDLE_Y + 8, ShowerBonus.HANDLE_X + 4, 6, METAL);
        px.roundBox(c, ShowerBonus.HANDLE_X, ShowerBonus.HANDLE_Y, ShowerBonus.HANDLE_W, ShowerBonus.HANDLE_H, 5, b.water ? WATER : RED);
        px.rect(c, ShowerBonus.HANDLE_X + 9, ShowerBonus.HANDLE_Y + 4, 6, 14, WHITE);
        // the hint hand: on the next spot, on the handle, or under the shower head
        if (b.showHint()) {
            float wiggle = (float) Math.sin(b.time * 8) * 6;
            if (b.stage == ShowerBonus.STAGE_SOAP) {
                int i = b.firstWith(ShowerBonus.MUD);
                if (i >= 0) px.hand(c, b.spotX[i] + wiggle / 2, b.spotY[i]);
            } else if (!b.water) {
                px.hand(c, ShowerBonus.HANDLE_X + ShowerBonus.HANDLE_W / 2, ShowerBonus.HANDLE_Y + ShowerBonus.HANDLE_H + 3);
            } else {
                px.hand(c, b.headX + wiggle, ShowerBonus.HEAD_Y + 12);
            }
        }
    }
}
