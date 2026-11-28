package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the bathroom, the boy in swim trunks (he washes himself with the soap, closes his eyes under the water and shakes like
 * a puppy when he is dry), the mud and foam spots, the soap, the shower head, the handle, the water and the towel.
 */
final class ShowerBonusView implements BonusView {
    private static final int TILE = 0xFFD8F1F8, TILE_LINE = 0xFFB4DEEA, FLOOR = 0xFFB9D7E0, FLOOR_LINE = 0xFFA3C6D2;
    private static final int MUD = 0xFF8A5A33, MUD_DARK = 0xFF5E3A1C;
    private static final int METAL = 0xFFB8C2CC, METAL_SH = 0xFF8E9AA6, RED = 0xFFE0463C, WATER = 0xFF3DA9F5, SOAP = 0xFFF7A8C4;
    private static final int MAT = 0xFF7BC4A0, MAT_STRIPE = 0xFFFFF3C4;
    private static final int TOWEL = 0xFFFFD84A, TOWEL_STRIPE = 0xFFFF8A3D;

    private final BoyArt.Look look = new BoyArt.Look();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        ShowerBonus b = (ShowerBonus) bonus;
        float cx = b.cx;
        room(c, px, b);
        float soapedFrac = b.soaped / (float) b.spotCount, rinsedFrac = b.rinsed / (float) b.spotCount;

        // the boy
        look.outfit = BoyArt.OUT_TRUNKS;
        boolean wet = b.water && b.stage == ShowerBonus.STAGE_RINSE;
        look.hair = wet || b.soaped == b.spotCount ? BoyArt.HAIR_COMBED : BoyArt.HAIR_MESSY;
        look.eyes = wet ? BoyArt.EYES_CLOSED : b.giggle > 0 || b.towelDone ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        look.mouth = b.giggle > 0 || b.towelDone || wet || b.stage == ShowerBonus.STAGE_TOWEL ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
        look.lookX = b.stage == ShowerBonus.STAGE_SOAP ? Math.max(-1, Math.min(1, (b.soapX - cx) / 50f)) : 0;
        look.lookY = 0.4f;
        float sway = (float) Math.sin(b.time * 3) * 0.06f;
        look.armL = 0.35f + sway;
        look.armR = 0.35f - sway;
        look.reachL = look.reachR = null;
        if (b.stage == ShowerBonus.STAGE_SOAP && b.soapDown) look.reachR = new float[]{b.soapX, b.soapY};
        if (wet) look.armL = look.armR = 0.9f + sway * 2;
        if (b.towelDone) look.armL = look.armR = 2.5f + (float) Math.sin(b.doneTime * 14) * 0.2f;
        look.legL = look.legR = 0.08f;
        float angle = 0, dx = 0;
        if (b.towelDone) {
            float k = Math.max(0, 1 - b.doneTime / 1.8f);
            angle = (float) Math.sin(b.doneTime * 48) * 9 * k;
            dx = (float) Math.sin(b.doneTime * 48) * 2 * k;
        } else if (b.stage == ShowerBonus.STAGE_TOWEL) {
            dx = (float) Math.sin(b.time * 30) * 0.6f; // shivering a little
        }
        c.save();
        c.translate(dx, 0);
        c.rotate(angle, cx, ShowerBonus.FLOOR_Y);
        BoyArt.figure(c, px, cx, ShowerBonus.FLOOR_Y, ShowerBonus.FIG_H, look, b.time);
        spots(c, px, b);
        float hat = soapedFrac * (1 - rinsedFrac);
        if (hat > 0.05f) {
            float hy = ShowerBonus.FLOOR_Y - ShowerBonus.FIG_H + 2;
            BoyArt.foam(c, px, cx, hy, 5 + hat * 9);
            BoyArt.bubble(c, px, cx - 15 - hat * 4, hy + 5, 3 + hat * 2);
            BoyArt.bubble(c, px, cx + 16 + hat * 4, hy + 4, 3 + hat * 2);
        }
        c.restore();
        if (b.towelDone) puppyDrops(c, px, b);

        for (float[] bub : b.bubbles) BoyArt.bubble(c, px, bub[0], bub[1], 1.5f + (0.8f - bub[2]) * 2.5f);
        // the water falling from the head
        for (float[] d : b.drops) {
            px.rect(c, d[0], d[1], 2, 5, WATER);
            px.rect(c, d[0], d[1], 1, 2, 0xFFBFE6FF);
        }
        showerHead(c, px, b);
        handle(c, px, b);
        // the soap, only in the first stage
        if (b.stage == ShowerBonus.STAGE_SOAP) {
            px.roundBox(c, b.soapX - 11, b.soapY - 6, 22, 12, 4, SOAP);
            px.rect(c, b.soapX - 7, b.soapY - 3, 6, 2, 0xFFFFFFFF);
            BoyArt.bubble(c, px, b.soapX + 9, b.soapY - 8, 2.5f);
            BoyArt.bubble(c, px, b.soapX - 10, b.soapY - 9, 2);
        }
        towel(c, px, b);
        hint(c, px, b);
    }

    private void room(Canvas c, Pix px, ShowerBonus b) {
        float top = Bonus.TOP, floorTop = ShowerBonus.FLOOR_Y - 8;
        px.rect(c, 0, top, b.viewW, floorTop - top, TILE);
        for (int x = 0; x < b.viewW; x += 20) px.rect(c, x, top, 1, floorTop - top, TILE_LINE);
        for (int y = (int) top + 6; y < floorTop; y += 20) px.rect(c, 0, y, b.viewW, 1, TILE_LINE);
        px.rect(c, 0, floorTop, b.viewW, Game.H - floorTop, FLOOR);
        for (int x = 0; x < b.viewW; x += 24) px.rect(c, x, floorTop + 8, 1, Game.H, FLOOR_LINE);
        px.rect(c, 0, floorTop, b.viewW, 2, FLOOR_LINE);
        // the bath mat under the boy
        px.roundBox(c, b.cx - 40, ShowerBonus.FLOOR_Y - 5, 80, 12, 5, MAT);
        for (int i = 0; i < 5; i++) px.rect(c, b.cx - 30 + i * 15, ShowerBonus.FLOOR_Y - 2, 8, 2, MAT_STRIPE);
        // a rubber duck on the floor
        float dx = b.viewW - 58, dy = 168;
        px.ball(c, dx, dy, 7, 0xFFFFD84A);
        px.ball(c, dx + 6, dy - 7, 4.5f, 0xFFFFD84A);
        px.rect(c, dx + 10, dy - 7, 5, 3, 0xFFFF8A3D);
        px.rect(c, dx + 6, dy - 9, 2, 2, Pix.OUTLINE);
        px.oval(c, dx - 2, dy + 1, 4, 3, 0xFFF0B820);
        // the towel hook on the wall
        px.rect(c, b.towelHomeX() - 2, b.towelHomeY() - 40, 4, 6, METAL_SH);
    }

    private void showerHead(Canvas c, Pix px, ShowerBonus b) {
        float hx = b.headX;
        px.rect(c, hx - 2.5f, Bonus.TOP, 5, ShowerBonus.HEAD_Y - Bonus.TOP, METAL);
        px.rect(c, hx + 0.5f, Bonus.TOP, 2, ShowerBonus.HEAD_Y - Bonus.TOP, METAL_SH);
        px.roundBox(c, hx - 15, ShowerBonus.HEAD_Y, 30, 9, 4, METAL);
        px.rect(c, hx - 12, ShowerBonus.HEAD_Y + 6, 24, 2, METAL_SH);
        for (int k = 0; k < 5; k++) px.rect(c, hx - 10 + k * 5, ShowerBonus.HEAD_Y + 4, 2, 2, Pix.OUTLINE);
    }

    private void handle(Canvas c, Pix px, ShowerBonus b) {
        px.rect(c, 0, ShowerBonus.HANDLE_Y + 8, ShowerBonus.HANDLE_X + 4, 6, METAL);
        px.roundBox(c, ShowerBonus.HANDLE_X, ShowerBonus.HANDLE_Y, ShowerBonus.HANDLE_W, ShowerBonus.HANDLE_H, 6, b.water ? WATER : RED);
        px.rect(c, ShowerBonus.HANDLE_X + 9, ShowerBonus.HANDLE_Y + 4, 6, 14, 0xFFFFFFFF);
        px.rect(c, ShowerBonus.HANDLE_X + 3, ShowerBonus.HANDLE_Y + 3, 3, 3, 0x88FFFFFF);
    }

    private void spots(Canvas c, Pix px, ShowerBonus b) {
        for (int i = 0; i < b.spotCount; i++) {
            float x = b.spotX[i], y = b.spotY[i];
            if (b.state[i] == ShowerBonus.MUD) {
                px.oval(c, x, y, 5.5f, 4, MUD_DARK);
                px.oval(c, x - 0.5f, y - 0.5f, 4.5f, 3.2f, MUD);
                px.rect(c, x - 2, y - 2, 2, 1, 0xFFB07A4A);
                px.circle(c, x + 4.5f, y + 3, 1.2f, MUD);
            } else if (b.state[i] == ShowerBonus.FOAM) {
                float k = 1 - 0.6f * Math.min(1, b.wash[i] / ShowerBonus.RINSE_PER_SPOT);
                BoyArt.foam(c, px, x, y, 7 * k);
            } else if (b.shine[i] > 0) {
                px.sparkle(c, x, y, 1 - b.shine[i] / 0.6f);
            }
        }
    }

    private void towel(Canvas c, Pix px, ShowerBonus b) {
        boolean hanging = !b.towelDown && b.towelRub == 0 && !b.towelDone;
        float x = b.towelX, y = b.towelY;
        if (hanging) {
            px.roundBox(c, x - 11, y - 34, 22, 52, 3, TOWEL);
            px.rect(c, x - 11, y - 14, 22, 4, TOWEL_STRIPE);
            px.rect(c, x - 11, y - 6, 22, 2, TOWEL_STRIPE);
            px.rect(c, x - 11, y + 13, 22, 4, 0xFFF0B820);
            return;
        }
        c.save();
        c.rotate((float) Math.sin(b.time * 14) * 6, x, y);
        px.roundBox(c, x - 18, y - 11, 36, 22, 4, TOWEL);
        px.rect(c, x - 18, y - 4, 36, 3, TOWEL_STRIPE);
        px.rect(c, x - 18, y + 3, 36, 2, TOWEL_STRIPE);
        c.restore();
    }

    private void puppyDrops(Canvas c, Pix px, ShowerBonus b) {
        float t = b.doneTime;
        if (t > 1.6f) return;
        for (int i = 0; i < 12; i++) {
            double a = i * 0.52 + 0.3;
            float dist = 22 + t * (40 + (i % 3) * 14);
            float x = b.cx + (float) Math.cos(a) * dist * 1.3f, y = ShowerBonus.FLOOR_Y - 60 + (float) Math.sin(a) * dist * 0.7f + t * t * 14;
            px.rect(c, x, y, 2, 4, WATER);
        }
    }

    private void hint(Canvas c, Pix px, ShowerBonus b) {
        if (!b.showHint()) return;
        float wiggle = (float) Math.sin(b.time * 8) * 6;
        if (b.stage == ShowerBonus.STAGE_SOAP) {
            int i = b.firstWith(ShowerBonus.MUD);
            if (i >= 0) px.hand(c, b.spotX[i] + wiggle / 2, b.spotY[i]);
        } else if (b.stage == ShowerBonus.STAGE_RINSE) {
            if (!b.water) px.hand(c, b.headX, ShowerBonus.HEAD_Y + 10);
            else px.hand(c, b.headX + wiggle * 2, ShowerBonus.HEAD_Y + 12);
        } else if (b.towelRub == 0) {
            px.hand(c, b.towelX, b.towelY + 18);
        } else {
            px.hand(c, b.cx + wiggle * 2, 120);
        }
    }
}
