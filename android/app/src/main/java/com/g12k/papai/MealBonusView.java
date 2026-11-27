package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the room (morning, midday or night window), the table, the plate, the tray of foods and the boy who eats. */
final class MealBonusView implements BonusView {
    private static final int[] WALL = {0xFFFFE9B0, 0xFFC9F0C0, 0xFF4A3F7A};
    private static final int[] SKY = {0xFFFFC9A0, 0xFF6EC6FF, 0xFF141B4D};

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        MealBonus b = (MealBonus) bonus;
        int w = b.viewW;
        float cx = b.cx;
        px.rect(c, 0, Bonus.TOP, w, 60, WALL[b.meal]);
        px.rect(c, 0, 84, w, 96, 0xFFB57A42);
        px.rect(c, 0, 84, w, 2, 0xFF8A5A2C);
        window(c, px, b, w - 62, 30);
        // the boy
        float bounce = b.eatPulse > 0 ? -2 : 0;
        px.sprite(c, px.kid0, 12, 40 + bounce, 3);
        if (b.eating) {
            px.rect(c, 26, 63 + bounce, 8, 1, 0xFFC03030);
            px.rect(c, 25, 62 + bounce, 1, 1, 0xFFC03030);
            px.rect(c, 34, 62 + bounce, 1, 1, 0xFFC03030);
            px.sprite(c, px.heart, 40, 32 - (float) Math.abs(Math.sin(b.time * 3)) * 4, 1);
        }
        // the plate
        px.ball(c, b.plateX, b.plateY, MealBonus.PLATE_R, 0xFFFFFFFF);
        px.circle(c, b.plateX, b.plateY, MealBonus.PLATE_R - 5, 0xFFDDE8F0);
        float shrink = 1f - 0.95f * b.bites / MealBonus.BITES;
        for (int i = 0; i < b.n; i++) {
            if (!b.placed[i]) continue;
            int s = b.plateSlot[i];
            float ox = (s % 2 == 0 ? -9 : 9), oy = (s < 2 ? -6 : 7);
            drawFood(c, px, b.food[i], b.plateX + ox * shrink, b.plateY + oy * shrink, 0.6f * shrink);
        }
        if (b.nameT > 0 && b.nameFood >= 0) {
            String nm = MealBonus.NAME[b.nameFood];
            px.text(c, nm, b.plateX, 36, Pix.textWidth(nm, 2) <= w - 10 ? 2 : 1, 0xFFFFFFFF);
        }
        // the tray
        if (!b.eating) {
            px.roundBox(c, 8, 106, w - 16, 68, 5, 0xFFD8D8E0);
            for (int i = 0; i < b.n; i++) {
                if (b.placed[i] || i == b.held) continue;
                float sx = b.x[i] + (b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0);
                drawFood(c, px, b.food[i], sx, b.y[i], 1f);
            }
            if (b.held >= 0) {
                drawFood(c, px, b.food[b.held], b.x[b.held], b.y[b.held] - 3, 1.25f);
            }
        } else {
            float pulse = 1 + (float) Math.sin(b.time * 6) * 0.04f;
            px.text(c, "TOQUE NO PRATO", cx, 120, 1, 0xFFFFFFFF);
            px.ball(c, b.plateX, 150, 9 * pulse, 0xFFFFE070);
            px.sprite(c, px.star, b.plateX - 6, 144, 1);
        }
        if (b.showHint()) {
            float wig = (float) Math.sin(b.time * 8) * 4;
            if (b.eating) {
                px.hand(c, b.plateX + wig, b.plateY);
            } else {
                int i = b.firstRight();
                if (i >= 0) px.hand(c, b.x[i] + wig, b.y[i]);
            }
        }
    }

    private static void window(Canvas c, Pix px, MealBonus b, float x, float y) {
        px.box(c, x, y, 48, 42, SKY[b.meal]);
        float sx = x + 24, sy = y + 21;
        if (b.meal == MealBonus.BREAKFAST) {
            px.ball(c, sx - 8, y + 34, 9, 0xFFFFD040);
            px.rect(c, x, y + 36, 48, 6, 0xFF7AC070);
        } else if (b.meal == MealBonus.LUNCH) {
            px.ball(c, sx, y + 12, 8, 0xFFFFE040);
            px.oval(c, x + 12, y + 30, 8, 4, 0xFFFFFFFF);
            px.oval(c, x + 36, y + 22, 7, 3, 0xFFFFFFFF);
        } else {
            px.ball(c, sx - 4, sy - 2, 9, 0xFFF4F0C0);
            px.circle(c, sx + 1, sy - 5, 8, SKY[2]);
            px.rect(c, x + 6, y + 6, 2, 2, 0xFFFFFFFF);
            px.rect(c, x + 38, y + 10, 2, 2, 0xFFFFFFFF);
            px.rect(c, x + 36, y + 32, 2, 2, 0xFFFFFFFF);
        }
        px.rect(c, sx - 1, y, 2, 42, Pix.OUTLINE);
        px.rect(c, x, sy - 1, 48, 2, Pix.OUTLINE);
    }

    /** A food icon about 20 pixels big centered at cx,cy; s scales it. */
    static void drawFood(Canvas c, Pix px, int id, float cx, float cy, float s) {
        switch (id) {
            case 0: // milk carton
                px.box(c, cx - 5 * s, cy - 8 * s, 10 * s, 16 * s, 0xFFFFFFFF);
                px.rect(c, cx - 5 * s, cy - 8 * s, 10 * s, 5 * s, 0xFF3DA9F5);
                px.rect(c, cx - 2 * s, cy + 1 * s, 4 * s, 4 * s, 0xFF3DA9F5);
                break;
            case 1: // bread
                px.roundBox(c, cx - 9 * s, cy - 5 * s, 18 * s, 11 * s, 5 * s, 0xFFE0A050);
                px.rect(c, cx - 5 * s, cy - 2 * s, 3 * s, 1 * s, 0xFFB87830);
                px.rect(c, cx + 1 * s, cy - 2 * s, 3 * s, 1 * s, 0xFFB87830);
                break;
            case 2: // banana
                px.poly(c, Pix.OUTLINE, cx - 10 * s, cy - 5 * s, cx - 2 * s, cy + 5 * s, cx + 6 * s, cy + 5 * s, cx + 10 * s, cy - 4 * s,
                    cx + 12 * s, cy - 3 * s, cx + 8 * s, cy + 8 * s, cx - 3 * s, cy + 8 * s, cx - 11 * s, cy);
                px.poly(c, 0xFFFFE040, cx - 9 * s, cy - 4 * s, cx - 2 * s, cy + 4 * s, cx + 6 * s, cy + 4 * s, cx + 9 * s, cy - 3 * s,
                    cx + 10 * s, cy - 2 * s, cx + 7 * s, cy + 6 * s, cx - 3 * s, cy + 6 * s, cx - 10 * s, cy);
                break;
            case 3: // fried egg
                px.oval(c, cx, cy, 11 * s, 8 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 10 * s, 7 * s, 0xFFFFFFFF);
                px.ball(c, cx, cy, 3.5f * s, 0xFFFFC020);
                break;
            case 4: // papaya half
                px.oval(c, cx, cy, 11 * s, 8 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 10 * s, 7 * s, 0xFFFF9A40);
                px.oval(c, cx, cy, 5 * s, 3 * s, 0xFFE06020);
                px.rect(c, cx - 3 * s, cy - 1 * s, 1.5f * s, 1.5f * s, Pix.OUTLINE);
                px.rect(c, cx + 1 * s, cy, 1.5f * s, 1.5f * s, Pix.OUTLINE);
                break;
            case 5: // orange juice
                px.box(c, cx - 5 * s, cy - 7 * s, 10 * s, 15 * s, 0xFFFFFFFF);
                px.rect(c, cx - 5 * s, cy - 3 * s, 10 * s, 11 * s, 0xFFFF9020);
                px.line(c, cx + 2 * s, cy - 6 * s, cx + 6 * s, cy - 11 * s, Math.max(1, 2 * s), 0xFFE03030);
                break;
            case 6: // rice
                bowl(c, px, cx, cy, s, 0xFF3DA9F5);
                px.oval(c, cx, cy - 2 * s, 8 * s, 5 * s, 0xFFFFFFFF);
                px.rect(c, cx - 3 * s, cy - 3 * s, 1.5f * s, 1 * s, 0xFFD8D8D0);
                px.rect(c, cx + 2 * s, cy - 2 * s, 1.5f * s, 1 * s, 0xFFD8D8D0);
                break;
            case 7: // beans
                bowl(c, px, cx, cy, s, 0xFFE0606A);
                px.oval(c, cx, cy - 2 * s, 8 * s, 5 * s, 0xFF6B3A1F);
                px.rect(c, cx - 3 * s, cy - 3 * s, 2 * s, 1 * s, 0xFF9A5A30);
                px.rect(c, cx + 2 * s, cy - 2 * s, 2 * s, 1 * s, 0xFF9A5A30);
                break;
            case 8: // chicken drumstick
                px.rect(c, cx + 2 * s, cy + 2 * s, 8 * s, 3 * s, Pix.OUTLINE);
                px.rect(c, cx + 3 * s, cy + 3 * s, 7 * s, 1.5f * s, 0xFFFFFFFF);
                px.ball(c, cx - 2 * s, cy - 1 * s, 7 * s, 0xFFC87A30);
                px.rect(c, cx - 5 * s, cy - 4 * s, 3 * s, 2 * s, 0xFFE8A050);
                break;
            case 9: // salad
                px.oval(c, cx, cy, 11 * s, 8 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 10 * s, 7 * s, 0xFF5CC050);
                px.ball(c, cx - 4 * s, cy - 1 * s, 2.5f * s, 0xFFE03030);
                px.ball(c, cx + 4 * s, cy + 1 * s, 2 * s, 0xFFFFA020);
                break;
            case 10: // carrot
                px.poly(c, Pix.OUTLINE, cx - 6 * s, cy - 6 * s, cx + 4 * s, cy - 6 * s, cx + 1 * s, cy + 11 * s);
                px.poly(c, 0xFFFF8A20, cx - 5 * s, cy - 5 * s, cx + 3 * s, cy - 5 * s, cx + 1 * s, cy + 8 * s);
                px.rect(c, cx - 4 * s, cy - 9 * s, 2 * s, 4 * s, 0xFF40A040);
                px.rect(c, cx - 1 * s, cy - 10 * s, 2 * s, 5 * s, 0xFF40A040);
                break;
            case 11: // tomato
                px.ball(c, cx, cy + 1 * s, 8 * s, 0xFFE03030);
                px.rect(c, cx - 3 * s, cy - 8 * s, 6 * s, 2 * s, 0xFF40A040);
                break;
            case 12: // soup
                bowl(c, px, cx, cy, s, 0xFFE0606A);
                px.oval(c, cx, cy - 2 * s, 8 * s, 4 * s, 0xFFFFA020);
                px.rect(c, cx - 3 * s, cy - 9 * s, 1 * s, 4 * s, 0xFFFFFFFF);
                px.rect(c, cx + 2 * s, cy - 10 * s, 1 * s, 5 * s, 0xFFFFFFFF);
                break;
            case 13: // pasta
                px.oval(c, cx, cy, 11 * s, 8 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 10 * s, 7 * s, 0xFFFFE070);
                px.rect(c, cx - 7 * s, cy - 3 * s, 14 * s, 1 * s, 0xFFD8B040);
                px.rect(c, cx - 6 * s, cy + 1 * s, 12 * s, 1 * s, 0xFFD8B040);
                px.ball(c, cx, cy - 1 * s, 3 * s, 0xFFE03030);
                break;
            case 14: // broccoli
                px.rect(c, cx - 2 * s, cy + 1 * s, 4 * s, 8 * s, 0xFF8FD060);
                px.ball(c, cx - 5 * s, cy - 2 * s, 5 * s, 0xFF2E8B3A);
                px.ball(c, cx + 5 * s, cy - 2 * s, 5 * s, 0xFF2E8B3A);
                px.ball(c, cx, cy - 6 * s, 5 * s, 0xFF3AA048);
                break;
            case 15: // fish
                px.poly(c, Pix.OUTLINE, cx + 5 * s, cy, cx + 12 * s, cy - 6 * s, cx + 12 * s, cy + 6 * s);
                px.oval(c, cx - 2 * s, cy, 10 * s, 6 * s, Pix.OUTLINE);
                px.oval(c, cx - 2 * s, cy, 9 * s, 5 * s, 0xFF7AA8D8);
                px.poly(c, 0xFF7AA8D8, cx + 6 * s, cy, cx + 11 * s, cy - 5 * s, cx + 11 * s, cy + 5 * s);
                px.rect(c, cx - 7 * s, cy - 2 * s, 2 * s, 2 * s, Pix.OUTLINE);
                break;
            case 16: // potato
                px.oval(c, cx, cy, 10 * s, 7 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 9 * s, 6 * s, 0xFFC89A50);
                px.rect(c, cx - 3 * s, cy - 2 * s, 1.5f * s, 1.5f * s, 0xFF8A6030);
                px.rect(c, cx + 2 * s, cy + 1 * s, 1.5f * s, 1.5f * s, 0xFF8A6030);
                break;
            case 17: // apple
                px.ball(c, cx, cy + 1 * s, 8 * s, 0xFFE03030);
                px.rect(c, cx - 0.5f * s, cy - 9 * s, 1.5f * s, 3 * s, 0xFF6B3A1F);
                px.rect(c, cx + 1 * s, cy - 8 * s, 4 * s, 2 * s, 0xFF40A040);
                break;
            case 18: // candy
                px.poly(c, Pix.OUTLINE, cx - 11 * s, cy - 5 * s, cx - 4 * s, cy, cx - 11 * s, cy + 5 * s);
                px.poly(c, Pix.OUTLINE, cx + 11 * s, cy - 5 * s, cx + 4 * s, cy, cx + 11 * s, cy + 5 * s);
                px.poly(c, 0xFFFF5FA0, cx - 10 * s, cy - 4 * s, cx - 4 * s, cy, cx - 10 * s, cy + 4 * s);
                px.poly(c, 0xFFFF5FA0, cx + 10 * s, cy - 4 * s, cx + 4 * s, cy, cx + 10 * s, cy + 4 * s);
                px.ball(c, cx, cy, 6 * s, 0xFFFF8AC0);
                px.rect(c, cx - 3 * s, cy - 1 * s, 6 * s, 1.5f * s, 0xFFFFFFFF);
                break;
            case 19: // soda can
                px.box(c, cx - 5 * s, cy - 8 * s, 10 * s, 16 * s, 0xFFD03030);
                px.rect(c, cx - 5 * s, cy - 8 * s, 10 * s, 2 * s, 0xFFC0C0C8);
                px.rect(c, cx - 5 * s, cy - 1 * s, 10 * s, 3 * s, 0xFFFFFFFF);
                break;
            default: // lollipop
                px.rect(c, cx - 1 * s, cy, 2 * s, 11 * s, 0xFFFFFFFF);
                px.ball(c, cx, cy - 3 * s, 7 * s, 0xFFA060E0);
                px.circle(c, cx, cy - 3 * s, 4 * s, 0xFFFFD040);
                px.circle(c, cx, cy - 3 * s, 1.5f * s, 0xFFFF5FA0);
        }
    }

    private static void bowl(Canvas c, Pix px, float cx, float cy, float s, int color) {
        px.roundBox(c, cx - 9 * s, cy - 1 * s, 18 * s, 9 * s, 4 * s, color);
    }
}
