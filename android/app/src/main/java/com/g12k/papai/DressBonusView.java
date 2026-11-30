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
    /** The colors the tray offers: socks, shoes and cap. Variant 0 of the shoes is the boy's usual blue pair. */
    static final int[] SOCK_COLOR = {BoyArt.WHITE, 0xFFFFE066, 0xFFFF9EB5};
    static final int[] SHOE_COLOR = {BoyArt.SHOE, 0xFFE0463C, 0xFF3CB44B};
    static final int[] CAP_COLOR = {0xFFE0463C, 0xFF3D7BE0, 0xFFF2C230};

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

        look.backpack = b.worn(DressBonus.BAG);
        boolean shirt = b.worn(DressBonus.SHIRT), shorts = b.worn(DressBonus.SHORTS);
        float seam = feet - 35 * u; // the bottom edge of the torso: above it the shirt, below it the legs
        c.save();
        c.translate(wob, hop);
        if (b.turning()) c.scale((float) Math.cos(b.turnFraction() * Math.PI * 2), 1f, cx, 0f); // he turns around to show the new piece
        // legs below the seam: pajama trousers, or the navy shorts with bare feet, socks or shoes
        if (shorts) legExtensions(c, px, cx, feet, u);
        c.save();
        c.clipRect(0, seam, b.viewW, shorts ? feet - 10 * u : Game.H);
        look.outfit = shorts ? BoyArt.OUT_JERSEY : BoyArt.OUT_PAJAMA;
        BoyArt.figure(c, px, cx, feet, h, look, b.time);
        c.restore();
        if (shorts) feet(c, px, cx, feet, u, b.worn(DressBonus.SOCKS) ? SOCK_COLOR[b.chosen[DressBonus.SOCKS]] : 0,
                b.worn(DressBonus.SHOES) ? SHOE_COLOR[b.chosen[DressBonus.SHOES]] : 0);
        // body and head above the seam: pajama top, or the red jersey with the blue stripe (never bare)
        c.save();
        c.clipRect(0, 0, b.viewW, seam);
        look.outfit = shirt ? BoyArt.OUT_JERSEY : BoyArt.OUT_PAJAMA;
        BoyArt.figure(c, px, cx, feet, h, look, b.time);
        c.restore();
        if (b.worn(DressBonus.CAP)) cap(c, px, cx, feet - h + 20 * u, 20 * u, CAP_COLOR[b.chosen[DressBonus.CAP]]);
        c.restore();
    }

    /** A baseball cap on the head: a dome, a button on top and a peak to the front. headY is the center of the head, r its radius. */
    private static void cap(Canvas c, Pix px, float cx, float headY, float r, int color) {
        int n = 10;
        float[] outline = new float[(n + 1) * 2 + 4], dome = new float[(n + 1) * 2 + 4];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI + Math.PI * i / n;
            outline[i * 2] = cx + (float) Math.cos(a) * (r + 1.5f);
            outline[i * 2 + 1] = headY - r * 0.28f + (float) Math.sin(a) * (r + 1.5f);
            dome[i * 2] = cx + (float) Math.cos(a) * r;
            dome[i * 2 + 1] = headY - r * 0.28f + (float) Math.sin(a) * r;
        }
        px.poly(c, Pix.OUTLINE, outline);
        px.poly(c, color, dome);
        px.rect(c, cx - r * 0.04f, headY - r * 1.28f, Math.max(1, r * 0.08f), Math.max(1, r * 0.08f), Pix.WHITE);
        px.line(c, cx, headY - r * 1.25f, cx, headY - r * 0.4f, Math.max(1, r * 0.06f), shade(color));
        px.roundBox(c, cx + r * 0.1f, headY - r * 0.42f, r * 1.1f, r * 0.2f, r * 0.1f, color);
    }

    private static int shade(int color) {
        return 0xFF000000 | (((color >> 16 & 0xFF) * 3 / 4) << 16) | (((color >> 8 & 0xFF) * 3 / 4) << 8) | ((color & 0xFF) * 3 / 4);
    }

    /** The skin of the lower legs, drawn under the clipped figure so the cut is hidden. */
    private static void legExtensions(Canvas c, Pix px, float cx, float feet, float u) {
        for (int s = -1; s <= 1; s += 2) {
            float hx = cx + s * 6.5f * u;
            BoyArt.limb(c, px, hx, feet - 12 * u, hx, feet - 8 * u, 8 * u, BoyArt.SKIN);
        }
    }

    /** Both feet: bare, in white socks, or in blue shoes (with the cuff of the socks showing). */
    private static void feet(Canvas c, Pix px, float cx, float feet, float u, int sockColor, int shoeColor) {
        boolean socks = sockColor != 0, shoes = shoeColor != 0;
        for (int s = -1; s <= 1; s += 2) {
            float hx = cx + s * 6.5f * u, fx = hx, fy = feet - 5 * u;
            float footX = fx - 6 * u + s * 1.5f * u;
            if (!socks) {
                px.roundBox(c, footX, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, BoyArt.SKIN);
                continue;
            }
            // the sock covers the ankle and the foot
            px.roundBox(c, hx - 4.6f * u, feet - 14 * u, 9.2f * u, 8 * u, 2 * u, sockColor);
            px.rect(c, hx - 4 * u, feet - 13 * u, 8 * u, Math.max(1, 1.6f * u), SOCK_STRIPE);
            if (!shoes) {
                px.roundBox(c, footX, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, sockColor);
                px.rect(c, footX + 2 * u, fy + 2 * u, 8 * u, Math.max(1, u), 0xFFD8E2F0);
            } else {
                px.roundBox(c, footX, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, shoeColor);
                px.rect(c, footX, fy + 2.5f * u, 12 * u, 1.5f * u, BoyArt.WHITE);
                px.rect(c, footX + 5 * u + s * 0.5f * u, fy - 1.5f * u, 3 * u, Math.max(1, 1.2f * u), LACE);
                px.rect(c, footX + 5 * u + s * 0.5f * u, fy + 0.2f * u, 3 * u, Math.max(1, 1.2f * u), LACE);
            }
        }
    }

    private static void tray(Canvas c, Pix px, DressBonus b) {
        int piece = b.nextPiece();
        if (piece < 0) return;
        for (int i = 0; i < b.cards; i++) {
            if (i == b.held) continue;
            float sx = b.x[i] + (b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0), sy = b.y[i];
            float k = 1 + 0.05f * (float) Math.sin(b.time * 6 + i);
            px.roundBox(c, sx - 15 * k, sy - 15 * k, 30 * k, 30 * k, 5, CARD_NEXT);
            icon(c, px, piece, b.variant[i], sx, sy, k);
        }
        if (b.held >= 0) {
            px.roundBox(c, b.x[b.held] - 17, b.y[b.held] - 20, 34, 34, 5, CARD_NEXT);
            icon(c, px, piece, b.variant[b.held], b.x[b.held], b.y[b.held] - 3, 1.15f);
        }
    }

    private static void hint(Canvas c, Pix px, DressBonus b) {
        if (!b.showHint()) return;
        int p = b.nextPiece();
        if (p < 0) return;
        float wig = (float) Math.sin(b.time * 8) * 4;
        if (b.held >= 0) {
            px.hand(c, b.cx + wig, DressBonus.FEET_Y - DressBonus.TARGET_UP[p]);
        } else {
            px.hand(c, b.x[0] + wig, b.y[0] - 6);
        }
    }

    /** A piece of clothing about 24 pixels big, centered at cx,cy (s scales it). */
    static void icon(Canvas c, Pix px, int piece, int variant, float cx, float cy, float s) {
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
                    px.roundBox(c, sx - 4 * s, cy - 10 * s, 8 * s, 14 * s, 2 * s, SOCK_COLOR[variant]);
                    px.roundBox(c, sx - 4 * s + (k > 0 ? 0 : -3 * s), cy + 1 * s, 11 * s, 7 * s, 3 * s, SOCK_COLOR[variant]);
                    px.rect(c, sx - 3 * s, cy - 9 * s, 6 * s, 2 * s, SOCK_STRIPE);
                }
                break;
            case DressBonus.CAP:
                px.poly(c, Pix.OUTLINE, cx - 11 * s, cy + 3 * s, cx - 9 * s, cy - 6 * s, cx - 3 * s, cy - 10 * s, cx + 4 * s, cy - 10 * s, cx + 9 * s, cy - 6 * s, cx + 11 * s, cy + 3 * s);
                px.poly(c, CAP_COLOR[variant], cx - 10 * s, cy + 2 * s, cx - 8 * s, cy - 5 * s, cx - 3 * s, cy - 9 * s, cx + 3 * s, cy - 9 * s, cx + 8 * s, cy - 5 * s, cx + 10 * s, cy + 2 * s);
                px.roundBox(c, cx + 1 * s, cy + 1 * s, 13 * s, 3 * s, 1.5f * s, CAP_COLOR[variant]);
                px.rect(c, cx - 1 * s, cy - 9 * s, Math.max(1, 2 * s), Math.max(1, 2 * s), BoyArt.WHITE);
                break;
            case DressBonus.BAG:
                px.roundBox(c, cx - 9 * s, cy - 9 * s, 18 * s, 20 * s, 4 * s, BoyArt.PACK);
                px.roundBox(c, cx - 6 * s, cy + 1 * s, 12 * s, 7 * s, 2 * s, BoyArt.PACK_POCKET);
                px.rect(c, cx - 6 * s, cy - 5 * s, 12 * s, Math.max(1, 1.5f * s), BoyArt.PACK_SH);
                px.roundBox(c, cx - 3 * s, cy - 13 * s, 6 * s, 5 * s, 2 * s, BoyArt.PACK_STRAP);
                break;
            default:
                for (int k = -1; k <= 1; k += 2) {
                    float sx = cx + k * 6.5f * s;
                    px.roundBox(c, sx - 6 * s, cy - 2 * s, 12 * s, 10 * s, 4 * s, SHOE_COLOR[variant]);
                    px.roundBox(c, sx - 5 * s, cy - 8 * s, 8 * s, 8 * s, 2 * s, SHOE_COLOR[variant]);
                    px.rect(c, sx - 6 * s, cy + 6 * s, 12 * s, 2 * s, BoyArt.WHITE);
                    px.rect(c, sx - 3 * s, cy - 5 * s, 4 * s, Math.max(1, s), LACE);
                    px.rect(c, sx - 3 * s, cy - 2 * s, 4 * s, Math.max(1, s), LACE);
                }
        }
    }
}
