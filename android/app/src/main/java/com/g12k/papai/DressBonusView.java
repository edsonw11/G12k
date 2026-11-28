package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the bedroom, the boy standing in his pajamas who gets dressed piece by piece (shirt, shorts, socks, shoes) until he
 * wears the red jersey and the navy shorts and cheers, and the four pieces waiting on both sides of him.
 */
final class DressBonusView implements BonusView {
    private static final int WALL = 0xFFFFEBCF, WALL_DOT = 0xFFFFD9A8, FLOOR = 0xFFD9A066, FLOOR_LINE = 0xFFBF8650;
    private static final int RUG = 0xFF8FD0F0, RUG_EDGE = 0xFFFFFFFF;
    private static final int CARD = 0xFFFFFFFF, CARD_NEXT = 0xFFFFF4C0, GLOW = 0xFFFFE040;
    private static final int SOCK_STRIPE = 0xFF2A3FA8, LACE = 0xFFFFFFFF;

    private final BoyArt.Look look = new BoyArt.Look();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        DressBonus b = (DressBonus) bonus;
        room(c, px, b);
        boy(c, px, b);
        if (b.snapT > 0) px.sparkle(c, b.sparkX, b.sparkY, 1 - b.snapT / DressBonus.SNAP_TIME);
        if (b.done()) {
            px.sparkle(c, b.cx - 40, 92, (b.doneTime * 1.2f) % 1f);
            px.sparkle(c, b.cx + 40, 100, (b.doneTime * 1.2f + 0.5f) % 1f);
        }
        tray(c, px, b);
        hint(c, px, b);
    }

    private static void room(Canvas c, Pix px, DressBonus b) {
        int w = b.viewW;
        px.rect(c, 0, Bonus.TOP, w, Game.H - Bonus.TOP, WALL);
        for (int row = 0; row < 5; row++) {
            for (float x = (row % 2) * 12; x < w; x += 24) px.rect(c, x, 34 + row * 20, 4, 4, WALL_DOT);
        }
        px.rect(c, 0, 142, w, Game.H - 142, FLOOR);
        px.rect(c, 0, 142, w, 3, FLOOR_LINE);
        for (float x = 10; x < w; x += 46) px.rect(c, x, 158, 22, 1, FLOOR_LINE);
        // a round rug under his feet
        px.oval(c, b.cx, DressBonus.FEET_Y + 2, 54, 10, Pix.OUTLINE);
        px.oval(c, b.cx, DressBonus.FEET_Y + 2, 53, 9, RUG);
        px.oval(c, b.cx, DressBonus.FEET_Y + 2, 46, 6, RUG_EDGE);
        px.oval(c, b.cx, DressBonus.FEET_Y + 2, 44, 5, RUG);
    }

    private void boy(Canvas c, Pix px, DressBonus b) {
        float cx = b.cx, feet = DressBonus.FEET_Y, h = DressBonus.FIG_H, u = h / 100f;
        boolean cheer = b.done();
        boolean snap = b.snapT > 0;
        float hop = 0, wob = 0;
        if (cheer) {
            hop = -Math.abs((float) Math.sin(b.doneTime * 7)) * 5;
        } else if (snap) {
            hop = -(float) Math.abs(Math.sin((1 - b.snapT / DressBonus.SNAP_TIME) * Math.PI * 2)) * 3;
            wob = (float) Math.sin(b.time * 40) * 0.4f;
        }
        look.pajama = 0;
        look.hair = BoyArt.HAIR_COMBED;
        look.eyes = cheer || snap ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        look.mouth = cheer ? BoyArt.MOUTH_GIGGLE : snap ? BoyArt.MOUTH_OPEN : BoyArt.MOUTH_SMILE;
        look.lookX = 0;
        look.lookY = 0.2f;
        look.reachL = look.reachR = null;
        look.legL = look.legR = 0;
        float sway = (float) Math.sin(b.time * 3) * 0.04f;
        look.armL = 0.3f + sway;
        look.armR = 0.3f - sway;
        if (cheer) look.armL = look.armR = 2.5f + (float) Math.sin(b.doneTime * 14) * 0.25f;
        if (b.held >= 0) {
            // he looks at the piece in the child's hand and opens his arms a little
            look.lookX = Math.max(-1, Math.min(1, (b.x[b.held] - cx) / 50f));
            look.armL = look.armR = 0.55f;
        }

        boolean shirt = b.worn(DressBonus.SHIRT), shorts = b.worn(DressBonus.SHORTS);
        float seam = feet - 35 * u; // the bottom edge of the torso: above it the shirt, below it the legs
        c.save();
        c.translate(wob, hop);
        // legs below the seam: pajama trousers, or the navy shorts with bare feet, socks or shoes
        if (shorts) legExtensions(c, px, cx, feet, u);
        c.save();
        c.clipRect(0, seam, b.viewW, shorts ? feet - 10 * u : Game.H);
        look.outfit = shorts ? BoyArt.OUT_JERSEY : BoyArt.OUT_PAJAMA;
        BoyArt.figure(c, px, cx, feet, h, look, b.time);
        c.restore();
        if (shorts) feet(c, px, cx, feet, u, b.worn(DressBonus.SOCKS), b.worn(DressBonus.SHOES));
        // body and head above the seam: pajama top, or the red jersey with the blue stripe (never bare)
        c.save();
        c.clipRect(0, 0, b.viewW, seam);
        look.outfit = shirt ? BoyArt.OUT_JERSEY : BoyArt.OUT_PAJAMA;
        BoyArt.figure(c, px, cx, feet, h, look, b.time);
        c.restore();
        c.restore();
    }

    /** The skin of the lower legs, drawn under the clipped figure so the cut is hidden. */
    private static void legExtensions(Canvas c, Pix px, float cx, float feet, float u) {
        for (int s = -1; s <= 1; s += 2) {
            float hx = cx + s * 6.5f * u;
            BoyArt.limb(c, px, hx, feet - 12 * u, hx, feet - 8 * u, 8 * u, BoyArt.SKIN);
        }
    }

    /** Both feet: bare, in white socks, or in blue shoes (with the cuff of the socks showing). */
    private static void feet(Canvas c, Pix px, float cx, float feet, float u, boolean socks, boolean shoes) {
        for (int s = -1; s <= 1; s += 2) {
            float hx = cx + s * 6.5f * u, fx = hx, fy = feet - 5 * u;
            float footX = fx - 6 * u + s * 1.5f * u;
            if (!socks) {
                px.roundBox(c, footX, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, BoyArt.SKIN);
                continue;
            }
            // the sock covers the ankle and the foot
            px.roundBox(c, hx - 4.6f * u, feet - 14 * u, 9.2f * u, 8 * u, 2 * u, BoyArt.WHITE);
            px.rect(c, hx - 4 * u, feet - 13 * u, 8 * u, Math.max(1, 1.6f * u), SOCK_STRIPE);
            if (!shoes) {
                px.roundBox(c, footX, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, BoyArt.WHITE);
                px.rect(c, footX + 2 * u, fy + 2 * u, 8 * u, Math.max(1, u), 0xFFD8E2F0);
            } else {
                px.roundBox(c, footX, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, BoyArt.SHOE);
                px.rect(c, footX, fy + 2.5f * u, 12 * u, 1.5f * u, BoyArt.WHITE);
                px.rect(c, footX + 5 * u + s * 0.5f * u, fy - 1.5f * u, 3 * u, Math.max(1, 1.2f * u), LACE);
                px.rect(c, footX + 5 * u + s * 0.5f * u, fy + 0.2f * u, 3 * u, Math.max(1, 1.2f * u), LACE);
            }
        }
    }

    private static void tray(Canvas c, Pix px, DressBonus b) {
        int next = b.nextPiece();
        for (int i = 0; i < DressBonus.PIECES; i++) {
            if (b.used[i] || i == b.held) continue;
            float sx = b.x[i] + (b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0), sy = b.y[i];
            boolean isNext = b.order[i] == next;
            float k = isNext ? 1 + 0.05f * (float) Math.sin(b.time * 6) : 1;
            if (isNext && b.pulse > 0) {
                float g = 1 + 0.12f * (float) Math.sin(b.time * 16);
                px.roundBox(c, sx - 17 * g, sy - 17 * g, 34 * g, 34 * g, 6, GLOW);
            }
            px.roundBox(c, sx - 15 * k, sy - 15 * k, 30 * k, 30 * k, 5, isNext ? CARD_NEXT : CARD);
            icon(c, px, b.order[i], sx, sy, k);
        }
        if (b.held >= 0) {
            px.roundBox(c, b.x[b.held] - 17, b.y[b.held] - 20, 34, 34, 5, CARD_NEXT);
            icon(c, px, b.order[b.held], b.x[b.held], b.y[b.held] - 3, 1.15f);
        }
    }

    private static void hint(Canvas c, Pix px, DressBonus b) {
        if (!b.showHint()) return;
        int p = b.nextPiece();
        if (p < 0) return;
        int i = b.itemOf(p);
        float wig = (float) Math.sin(b.time * 8) * 4;
        if (b.held >= 0) {
            px.hand(c, b.cx + wig, DressBonus.FEET_Y - DressBonus.TARGET_UP[p]);
        } else {
            px.hand(c, b.x[i] + wig, b.y[i] - 6);
        }
    }

    /** A piece of clothing about 24 pixels big, centered at cx,cy (s scales it). */
    static void icon(Canvas c, Pix px, int piece, float cx, float cy, float s) {
        switch (piece) {
            case DressBonus.SHIRT:
                px.poly(c, Pix.OUTLINE, cx - 6 * s, cy - 10 * s, cx + 6 * s, cy - 10 * s, cx + 12 * s, cy - 4 * s, cx + 9 * s, cy + 1 * s,
                    cx + 7 * s, cy - 1 * s, cx + 7 * s, cy + 10 * s, cx - 7 * s, cy + 10 * s, cx - 7 * s, cy - 1 * s, cx - 9 * s, cy + 1 * s,
                    cx - 12 * s, cy - 4 * s);
                px.poly(c, BoyArt.RED, cx - 5 * s, cy - 9 * s, cx + 5 * s, cy - 9 * s, cx + 11 * s, cy - 4 * s, cx + 9 * s, cy - 1 * s,
                    cx + 6 * s, cy - 3 * s, cx + 6 * s, cy + 9 * s, cx - 6 * s, cy + 9 * s, cx - 6 * s, cy - 3 * s, cx - 9 * s, cy - 1 * s,
                    cx - 11 * s, cy - 4 * s);
                px.poly(c, BoyArt.BLUE, cx - 4 * s, cy - 9 * s, cx - 0.5f * s, cy - 9 * s, cx + 3.5f * s, cy + 9 * s, cx - 0.5f * s, cy + 9 * s);
                px.oval(c, cx, cy - 9 * s, 3.5f * s, 1.6f * s, BoyArt.WHITE);
                break;
            case DressBonus.SHORTS:
                px.box(c, cx - 10 * s, cy - 8 * s, 20 * s, 7 * s, BoyArt.NAVY);
                px.box(c, cx - 10 * s, cy - 3 * s, 9 * s, 11 * s, BoyArt.NAVY);
                px.box(c, cx + 1 * s, cy - 3 * s, 9 * s, 11 * s, BoyArt.NAVY);
                px.rect(c, cx - 9 * s, cy - 7 * s, 18 * s, Math.max(1, 1.5f * s), BoyArt.NAVY_HI);
                break;
            case DressBonus.SOCKS:
                for (int k = -1; k <= 1; k += 2) {
                    float sx = cx + k * 6 * s;
                    px.roundBox(c, sx - 4 * s, cy - 10 * s, 8 * s, 14 * s, 2 * s, BoyArt.WHITE);
                    px.roundBox(c, sx - 4 * s + (k > 0 ? 0 : -3 * s), cy + 1 * s, 11 * s, 7 * s, 3 * s, BoyArt.WHITE);
                    px.rect(c, sx - 3 * s, cy - 9 * s, 6 * s, 2 * s, SOCK_STRIPE);
                }
                break;
            default:
                for (int k = -1; k <= 1; k += 2) {
                    float sx = cx + k * 6.5f * s;
                    px.roundBox(c, sx - 6 * s, cy - 2 * s, 12 * s, 10 * s, 4 * s, BoyArt.SHOE);
                    px.roundBox(c, sx - 5 * s, cy - 8 * s, 8 * s, 8 * s, 2 * s, BoyArt.SHOE);
                    px.rect(c, sx - 6 * s, cy + 6 * s, 12 * s, 2 * s, BoyArt.WHITE);
                    px.rect(c, sx - 3 * s, cy - 5 * s, 4 * s, Math.max(1, s), LACE);
                    px.rect(c, sx - 3 * s, cy - 2 * s, 4 * s, Math.max(1, s), LACE);
                }
        }
    }
}
