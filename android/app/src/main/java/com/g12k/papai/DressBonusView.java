package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the room, the weather window, the boy in pajamas (replaced piece by piece) and the pile of clothes. */
final class DressBonusView implements BonusView {
    private static final int SKIN = 0xFFF6CCA6, PJ = 0xFF8FD0F0, PJ_STAR = 0xFFFFE040;
    private static final int[] SKY = {0xFF6EC6FF, 0xFF8A98A8, 0xFFC8E4F4};

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        DressBonus b = (DressBonus) bonus;
        int w = b.viewW;
        float cx = b.cx;
        px.rect(c, 0, Bonus.TOP, w, 96, 0xFFFFE0C0);
        px.rect(c, 0, 120, w, 60, 0xFFB57A42);
        px.rect(c, 0, 120, w, 2, 0xFF8A5A2C);
        weatherWindow(c, px, b);
        boy(c, px, b);
        if (b.snapT > 0) px.sparkle(c, cx, 92, 1 - b.snapT / 0.6f);
        for (int i = 0; i < b.n; i++) {
            if (b.used[i] || i == b.held) continue;
            float sx = b.x[i] + (b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0);
            px.roundBox(c, sx - 13, b.y[i] - 13, 26, 26, 4, 0xFFFFFFFF);
            icon(c, px, b.item[i], sx, b.y[i]);
        }
        if (b.held >= 0) {
            px.roundBox(c, b.x[b.held] - 14, b.y[b.held] - 17, 28, 28, 4, 0xFFFFF4C0);
            icon(c, px, b.item[b.held], b.x[b.held], b.y[b.held] - 3);
        }
        if (b.showHint()) {
            int i = b.firstRight();
            if (i >= 0) px.hand(c, b.x[i] + (float) Math.sin(b.time * 8) * 4, b.y[i]);
        }
    }

    private static void weatherWindow(Canvas c, Pix px, DressBonus b) {
        float cx = b.cx;
        float k = b.pulse > 0 ? 1 + 0.12f * (float) Math.sin(b.time * 16) : 1;
        float hw = 24 * k, hh = 15 * k, cy = 42;
        px.box(c, cx - hw - 1, cy - hh - 1, 2 * hw + 2, 2 * hh + 2, b.pulse > 0 ? 0xFFFFE040 : 0xFFFFFFFF);
        px.rect(c, cx - hw, cy - hh, 2 * hw, 2 * hh, SKY[b.weather]);
        if (b.weather == DressBonus.HOT) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + b.time;
                px.line(c, cx + (float) Math.cos(a) * 7, cy + (float) Math.sin(a) * 7, cx + (float) Math.cos(a) * 12,
                    cy + (float) Math.sin(a) * 12, 2, 0xFFFFD040);
            }
            px.ball(c, cx, cy, 6, 0xFFFFE040);
        } else if (b.weather == DressBonus.RAIN) {
            px.oval(c, cx, cy - 5, 13, 6, 0xFFE8E8F0);
            px.oval(c, cx - 7, cy - 3, 7, 5, 0xFFE8E8F0);
            for (int i = 0; i < 5; i++) {
                float rx = cx - 12 + i * 6;
                float ry = cy + 2 + ((b.time * 20 + i * 5) % 10);
                px.rect(c, rx, ry, 1, 4, 0xFF3DA9F5);
            }
        } else {
            px.oval(c, cx, cy - 6, 12, 5, 0xFFFFFFFF);
            for (int i = 0; i < 6; i++) {
                float sx = cx - 15 + i * 6;
                float sy = cy - 2 + ((b.time * 8 + i * 3) % 14);
                px.rect(c, sx, sy, 2, 2, 0xFFFFFFFF);
            }
        }
    }

    private static void boy(Canvas c, Pix px, DressBonus b) {
        float cx = b.cx;
        int[] wr = b.worn;
        int top = wr[DressBonus.TOP], bottom = wr[DressBonus.BOTTOM], feet = wr[DressBonus.FEET];
        int head = wr[DressBonus.HEAD], neck = wr[DressBonus.NECK], hand = wr[DressBonus.HAND];
        float hop = b.snapT > 0 ? -(float) Math.abs(Math.sin(b.snapT * 10)) * 2 : 0;
        float oy = hop;
        // legs
        boolean long_ = bottom == 7;
        if (bottom == -1) {
            px.box(c, cx - 9, 102 + oy, 8, 16, PJ);
            px.box(c, cx + 1, 102 + oy, 8, 16, PJ);
            px.rect(c, cx - 6, 107 + oy, 2, 2, PJ_STAR);
            px.rect(c, cx + 4, 111 + oy, 2, 2, PJ_STAR);
        } else if (bottom == 1) {
            px.box(c, cx - 9, 110 + oy, 8, 8, SKIN);
            px.box(c, cx + 1, 110 + oy, 8, 8, SKIN);
            px.box(c, cx - 10, 101 + oy, 10, 10, 0xFF40A860);
            px.box(c, cx, 101 + oy, 10, 10, 0xFF40A860);
        } else if (long_) {
            px.box(c, cx - 9, 102 + oy, 8, 16, 0xFF3A5FC0);
            px.box(c, cx + 1, 102 + oy, 8, 16, 0xFF3A5FC0);
        }
        // feet
        if (feet == -1) {
            px.box(c, cx - 9, 118 + oy, 8, 4, SKIN);
            px.box(c, cx + 1, 118 + oy, 8, 4, SKIN);
        } else if (feet == 3) {
            px.box(c, cx - 9, 118 + oy, 8, 4, SKIN);
            px.box(c, cx + 1, 118 + oy, 8, 4, SKIN);
            px.rect(c, cx - 10, 121 + oy, 10, 2, 0xFFE0A030);
            px.rect(c, cx, 121 + oy, 10, 2, 0xFFE0A030);
            px.rect(c, cx - 7, 118 + oy, 1, 3, 0xFFE0A030);
            px.rect(c, cx + 5, 118 + oy, 1, 3, 0xFFE0A030);
        } else if (feet == 5) {
            px.box(c, cx - 10, 108 + oy, 10, 15, 0xFFFFD040);
            px.box(c, cx, 108 + oy, 10, 15, 0xFFFFD040);
        } else {
            px.box(c, cx - 10, 116 + oy, 10, 7, 0xFFFFFFFF);
            px.box(c, cx, 116 + oy, 10, 7, 0xFFFFFFFF);
            px.rect(c, cx - 9, 120 + oy, 8, 2, 0xFFE03030);
            px.rect(c, cx + 1, 120 + oy, 8, 2, 0xFFE03030);
        }
        // arms
        int sleeve = top == -1 ? PJ : top == 0 ? 0xFFFF8A20 : top == 4 ? 0xFFFFD040 : 0xFFD03030;
        float armLen = top == 0 ? 8 : 19;
        px.box(c, cx - 15, 81 + oy, 5, armLen, sleeve);
        px.box(c, cx + 10, 81 + oy, 5, armLen, sleeve);
        if (top == 0) {
            px.box(c, cx - 15, 89 + oy, 5, 10, SKIN);
            px.box(c, cx + 10, 89 + oy, 5, 10, SKIN);
        }
        px.ball(c, cx - 12.5f, 101 + oy, 2.5f, SKIN);
        px.ball(c, cx + 12.5f, 101 + oy, 2.5f, SKIN);
        // torso
        if (top == -1) {
            px.box(c, cx - 10, 80 + oy, 20, 22, PJ);
            px.rect(c, cx - 5, 86 + oy, 2, 2, PJ_STAR);
            px.rect(c, cx + 3, 94 + oy, 2, 2, PJ_STAR);
            px.rect(c, cx - 2, 97 + oy, 2, 2, PJ_STAR);
        } else if (top == 0) {
            px.box(c, cx - 10, 80 + oy, 20, 20, 0xFFFF8A20);
            px.rect(c, cx - 3, 88 + oy, 6, 5, 0xFFFFE040);
        } else if (top == 4) {
            px.box(c, cx - 11, 80 + oy, 22, 26, 0xFFFFD040);
            px.rect(c, cx - 1, 82 + oy, 2, 24, 0xFFE0A030);
            px.rect(c, cx - 5, 92 + oy, 2, 2, 0xFFE0A030);
            px.rect(c, cx + 3, 92 + oy, 2, 2, 0xFFE0A030);
        } else {
            px.box(c, cx - 11, 80 + oy, 22, 24, 0xFFD03030);
            px.rect(c, cx - 1, 80 + oy, 2, 24, 0xFFFFFFFF);
            px.rect(c, cx - 11, 90 + oy, 22, 1, 0xFF902020);
            px.rect(c, cx - 11, 97 + oy, 22, 1, 0xFF902020);
        }
        if (bottom != -1 && top == 4) {
            // the raincoat hangs over the legs
            px.rect(c, cx - 11, 104 + oy, 22, 2, 0xFFFFD040);
        }
        // neck, head
        px.rect(c, cx - 3, 77 + oy, 6, 4, SKIN);
        px.ball(c, cx, 69 + oy, 9, SKIN);
        px.rect(c, cx - 5, 69 + oy, 2, 2, Pix.OUTLINE);
        px.rect(c, cx + 3, 69 + oy, 2, 2, Pix.OUTLINE);
        px.rect(c, cx - 3, 74 + oy, 6, 1, 0xFFC03030);
        px.rect(c, cx - 4, 73 + oy, 1, 1, 0xFFC03030);
        px.rect(c, cx + 3, 73 + oy, 1, 1, 0xFFC03030);
        px.rect(c, cx - 7, 71 + oy, 2, 2, 0xFFF08A96);
        px.rect(c, cx + 5, 71 + oy, 2, 2, 0xFFF08A96);
        if (head == -1) {
            px.rect(c, cx - 8, 61 + oy, 16, 4, 0xFF6B3A1F);
        } else if (head == 2) {
            px.rect(c, cx - 9, 60 + oy, 18, 6, 0xFFE03030);
            px.rect(c, cx - 2, 64 + oy, 14, 3, 0xFFB02020);
            px.ball(c, cx, 60 + oy, 2, 0xFFFFFFFF);
        } else {
            px.rect(c, cx - 9, 59 + oy, 18, 8, 0xFF8A4FD0);
            px.rect(c, cx - 9, 63 + oy, 18, 2, 0xFFFFFFFF);
            px.ball(c, cx, 58 + oy, 3, 0xFFFFFFFF);
        }
        if (neck != -1) {
            px.box(c, cx - 8, 78 + oy, 16, 4, 0xFFE03030);
            px.box(c, cx + 3, 80 + oy, 4, 12, 0xFFE03030);
            px.rect(c, cx + 3, 85 + oy, 4, 2, 0xFFFFFFFF);
        }
        if (hand != -1) {
            px.rect(c, cx + 12, 74 + oy, 2, 28, Pix.OUTLINE);
            px.rect(c, cx + 12.5f, 74 + oy, 1, 28, 0xFF8A5A2C);
            px.poly(c, Pix.OUTLINE, cx + 13, 62 + oy, cx + 30, 72 + oy, cx - 4, 72 + oy);
            px.poly(c, 0xFFE03030, cx + 13, 64 + oy, cx + 28, 71 + oy, cx - 2, 71 + oy);
            px.rect(c, cx + 8, 66 + oy, 2, 5, 0xFFFFE040);
            px.rect(c, cx + 18, 67 + oy, 2, 4, 0xFFFFE040);
        }
    }

    /** A clothing icon about 20 pixels big, centered at cx,cy. */
    static void icon(Canvas c, Pix px, int id, float cx, float cy) {
        switch (id) {
            case 0: // t-shirt
                px.poly(c, Pix.OUTLINE, cx - 6, cy - 9, cx + 6, cy - 9, cx + 11, cy - 4, cx + 8, cy, cx + 6, cy - 2, cx + 6, cy + 9, cx - 6, cy + 9,
                    cx - 6, cy - 2, cx - 8, cy, cx - 11, cy - 4);
                px.poly(c, 0xFFFF8A20, cx - 5, cy - 8, cx + 5, cy - 8, cx + 10, cy - 4, cx + 8, cy - 1, cx + 5, cy - 3, cx + 5, cy + 8, cx - 5, cy + 8,
                    cx - 5, cy - 3, cx - 8, cy - 1, cx - 10, cy - 4);
                px.rect(c, cx - 2, cy, 4, 3, 0xFFFFE040);
                break;
            case 1: // shorts
                px.box(c, cx - 9, cy - 7, 18, 6, 0xFF40A860);
                px.box(c, cx - 9, cy - 2, 8, 9, 0xFF40A860);
                px.box(c, cx + 1, cy - 2, 8, 9, 0xFF40A860);
                break;
            case 2: // cap
                px.oval(c, cx - 1, cy + 1, 9, 8, Pix.OUTLINE);
                px.rect(c, cx - 10, cy + 1, 20, 8, 0xFFE03030);
                px.oval(c, cx - 1, cy + 1, 8, 7, 0xFFE03030);
                px.box(c, cx, cy + 4, 11, 3, 0xFFB02020);
                px.rect(c, cx - 1, cy - 6, 2, 2, 0xFFFFFFFF);
                break;
            case 3: // sandals
                px.box(c, cx - 10, cy + 2, 9, 4, 0xFFE0A030);
                px.box(c, cx + 1, cy + 2, 9, 4, 0xFFE0A030);
                px.rect(c, cx - 7, cy - 3, 3, 5, 0xFFE0A030);
                px.rect(c, cx + 4, cy - 3, 3, 5, 0xFFE0A030);
                break;
            case 4: // raincoat
                px.box(c, cx - 9, cy - 8, 18, 18, 0xFFFFD040);
                px.rect(c, cx - 1, cy - 7, 2, 16, 0xFFE0A030);
                px.box(c, cx - 5, cy - 10, 10, 4, 0xFFFFD040);
                px.rect(c, cx - 5, cy + 2, 2, 2, 0xFFE0A030);
                px.rect(c, cx + 3, cy + 2, 2, 2, 0xFFE0A030);
                break;
            case 5: // boots
                px.box(c, cx - 10, cy - 8, 8, 16, 0xFFFFD040);
                px.box(c, cx - 10, cy + 4, 12, 5, 0xFFFFD040);
                px.box(c, cx + 2, cy - 8, 8, 16, 0xFFFFD040);
                px.box(c, cx + 2, cy + 4, 12, 5, 0xFFFFD040);
                break;
            case 6: // umbrella
                px.poly(c, Pix.OUTLINE, cx, cy - 10, cx + 12, cy - 1, cx - 12, cy - 1);
                px.poly(c, 0xFFE03030, cx, cy - 9, cx + 10, cy - 2, cx - 10, cy - 2);
                px.rect(c, cx - 1, cy - 1, 2, 10, Pix.OUTLINE);
                px.rect(c, cx - 5, cy - 6, 2, 3, 0xFFFFE040);
                px.rect(c, cx + 3, cy - 6, 2, 3, 0xFFFFE040);
                px.rect(c, cx - 4, cy + 7, 4, 2, Pix.OUTLINE);
                break;
            case 7: // pants
                px.box(c, cx - 8, cy - 9, 16, 5, 0xFF3A5FC0);
                px.box(c, cx - 8, cy - 5, 7, 15, 0xFF3A5FC0);
                px.box(c, cx + 1, cy - 5, 7, 15, 0xFF3A5FC0);
                break;
            case 8: // coat
                px.box(c, cx - 9, cy - 8, 18, 18, 0xFFD03030);
                px.rect(c, cx - 1, cy - 8, 2, 18, 0xFFFFFFFF);
                px.rect(c, cx - 9, cy - 2, 18, 1, 0xFF902020);
                px.rect(c, cx - 9, cy + 4, 18, 1, 0xFF902020);
                px.box(c, cx - 12, cy - 6, 4, 12, 0xFFD03030);
                px.box(c, cx + 8, cy - 6, 4, 12, 0xFFD03030);
                break;
            case 9: // beanie
                px.ball(c, cx, cy - 8, 3, 0xFFFFFFFF);
                px.oval(c, cx, cy + 1, 9, 8, Pix.OUTLINE);
                px.rect(c, cx - 10, cy + 1, 20, 8, Pix.OUTLINE);
                px.oval(c, cx, cy + 1, 8, 7, 0xFF8A4FD0);
                px.rect(c, cx - 9, cy + 1, 18, 7, 0xFF8A4FD0);
                px.rect(c, cx - 9, cy + 4, 18, 3, 0xFFFFFFFF);
                break;
            case 10: // scarf
                px.box(c, cx - 10, cy - 7, 20, 6, 0xFFE03030);
                px.box(c, cx + 2, cy - 2, 6, 12, 0xFFE03030);
                px.rect(c, cx + 2, cy + 3, 6, 2, 0xFFFFFFFF);
                px.rect(c, cx - 5, cy - 6, 2, 4, 0xFFFFFFFF);
                break;
            default: // sneakers
                px.box(c, cx - 11, cy - 2, 10, 8, 0xFFFFFFFF);
                px.box(c, cx + 1, cy - 2, 10, 8, 0xFFFFFFFF);
                px.rect(c, cx - 10, cy + 3, 8, 2, 0xFF3DA9F5);
                px.rect(c, cx + 2, cy + 3, 8, 2, 0xFF3DA9F5);
                px.rect(c, cx - 8, cy - 1, 4, 1, 0xFF3DA9F5);
                px.rect(c, cx + 4, cy - 1, 4, 1, 0xFF3DA9F5);
        }
    }
}
