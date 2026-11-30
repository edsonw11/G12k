package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the boy (the protagonist) big and cute for the routine screens: a round face with dot eyes and a highlight, rosy
 * cheeks, soft brown hair, a red jersey with a blue stripe and navy shorts. Everything is drawn with Pix shapes only, in
 * virtual pixels. A Look says how he feels and what he wears, so one set of methods serves all the screens.
 */
final class BoyArt {
    static final int SKIN = 0xFFF6CCA6, SKIN_SH = 0xFFE0A07A, HAIR = 0xFF7A4A26, HAIR_SH = 0xFF54321A, HAIR_HI = 0xFFA6753F;
    static final int RED = 0xFFDC2830, RED_SH = 0xFFA0182A, BLUE = 0xFF2A3FA8, NAVY = 0xFF1D1D29, NAVY_HI = 0xFF3A3A55;
    static final int SHOE = 0xFF3D7BE0, CHEEK = 0xFFF59AA0, MOUTH_C = 0xFF6A1F2B, TONGUE = 0xFFF08A96, EYE = 0xFF2B1D1A;
    static final int WHITE = 0xFFFFFFFF, STAR = 0xFFFFD84A;
    static final int PACK = 0xFF35B15A, PACK_SH = 0xFF248040, PACK_STRAP = 0xFF1F6B36, PACK_POCKET = 0xFF5CCB7C;

    static final int HAIR_MESSY = 0, HAIR_COMBED = 1, HAIR_CAP = 2, HAIR_CAP_MESSY = 3; // CAP: only the hair cap (the screen draws the tufts); CAP_MESSY has messy locks over the forehead
    static final int MOUTH_SMILE = 0, MOUTH_OPEN = 1, MOUTH_GIGGLE = 2, MOUTH_YAWN = 3, MOUTH_SLEEP = 4, MOUTH_NONE = 5, MOUTH_OH = 6;
    static final int EYES_AUTO = 0, EYES_HAPPY = 1, EYES_CLOSED = 2;
    static final int OUT_JERSEY = 0, OUT_PAJAMA = 1, OUT_TRUNKS = 2;
    /** Pajama colors the game picks from: light blue, mint, lilac (and their shade). */
    static final int[] PAJAMA = {0xFF9CCBF2, 0xFFA8E0C0, 0xFFCDB4F0};
    static final int[] PAJAMA_SH = {0xFF6FA6DA, 0xFF78C49A, 0xFFA98BDA};
    static final int TRUNKS = 0xFFE8483C, TRUNKS_STRIPE = 0xFFFFD84A;

    private BoyArt() {
    }

    /** How the boy looks right now. Angles are in radians: 0 arm or leg down, bigger raises it outward and up. */
    static final class Look {
        int hair = HAIR_MESSY, mouth = MOUTH_SMILE, eyes = EYES_AUTO, outfit = OUT_JERSEY, pajama;
        boolean backpack;         // the school backpack: on for walking and school scenes, off for the home routine screens
        float lookX, lookY;       // where the eyes look, -1..1
        float armL, armR, legL, legR;
        float[] reachL, reachR;   // an arm that reaches a point {x, y} (it stretches a little, cartoon style)
    }

    // ------------------------------------------------------------------------------------------------ small helpers

    /** The boy's own blink (slot 9). */
    static boolean blinking(float time) {
        return blinking(time, -1);
    }

    /** Each person blinks on their own beat: who is a Game.C_* value, or -1 for the boy. Each blink lasts 0.12 s, never together with another person's (see Blink). */
    static boolean blinking(float time, int who) {
        return Blink.closed(time, who);
    }

    /** A limb: a thick line with round ends and a dark outline. */
    static void limb(Canvas c, Pix px, float x1, float y1, float x2, float y2, float w, int color) {
        px.line(c, x1, y1, x2, y2, w + 2, Pix.OUTLINE);
        px.circle(c, x1, y1, w / 2 + 1, Pix.OUTLINE);
        px.circle(c, x2, y2, w / 2 + 1, Pix.OUTLINE);
        px.line(c, x1, y1, x2, y2, w, color);
        px.circle(c, x1, y1, w / 2, color);
        px.circle(c, x2, y2, w / 2, color);
    }

    /** A spike (a tuft of hair): a triangle with a dark outline, its base centered on bx,by and its tip at tx,ty. */
    static void spike(Canvas c, Pix px, float bx, float by, float tx, float ty, float w, int color) {
        spike(c, px, bx, by, tx, ty, w, color, 2);
    }

    /** Same, in passes: 0 draws only the outline, 1 only the fill, 2 both. Draw many spikes as one shape: all pass 0, then all pass 1. */
    static void spike(Canvas c, Pix px, float bx, float by, float tx, float ty, float w, int color, int pass) {
        float dx = tx - bx, dy = ty - by, len = (float) Math.hypot(dx, dy);
        if (len < 0.01f) return;
        float nx = -dy / len * w / 2, ny = dx / len * w / 2;
        float mx = (tx + bx) / 2 + dx * 0.08f, my = (ty + by) / 2 + dy * 0.08f; // a little bend makes it look like hair
        float bend = w * 0.18f;
        if (pass != 1) {
            px.poly(c, Pix.OUTLINE, bx + nx * 1.25f, by + ny * 1.25f, mx + nx * 0.6f + bend, my + ny * 0.6f, tx + dx / len * 1.5f, ty + dy / len * 1.5f,
                    mx - nx * 0.6f + bend, my - ny * 0.6f, bx - nx * 1.25f, by - ny * 1.25f);
        }
        if (pass != 0) {
            px.poly(c, color, bx + nx, by + ny, mx + nx * 0.55f + bend, my + ny * 0.55f, tx, ty, mx - nx * 0.55f + bend, my - ny * 0.55f, bx - nx, by - ny);
        }
    }

    /** A soap bubble (light, no dark outline). */
    static void bubble(Canvas c, Pix px, float x, float y, float r) {
        px.circle(c, x, y, r + 0.8f, 0xFFA9D8F5);
        px.circle(c, x, y, r, 0xFFFFFFFF);
        px.circle(c, x + r * 0.25f, y + r * 0.3f, r * 0.55f, 0xFFE3F3FC);
        px.circle(c, x - r * 0.35f, y - r * 0.35f, Math.max(0.5f, r * 0.22f), 0xFFFFFFFF);
    }

    /** A cluster of foam: a few bubbles heaped together. size is the radius of the whole heap. */
    static void foam(Canvas c, Pix px, float x, float y, float size) {
        float s = size;
        bubble(c, px, x - s * 0.45f, y + s * 0.2f, s * 0.55f);
        bubble(c, px, x + s * 0.45f, y + s * 0.25f, s * 0.5f);
        bubble(c, px, x, y - s * 0.15f, s * 0.62f);
        bubble(c, px, x - s * 0.15f, y - s * 0.55f, s * 0.38f);
        bubble(c, px, x + s * 0.35f, y - s * 0.4f, s * 0.3f);
    }

    // ------------------------------------------------------------------------------------------------ the head

    /** The head: ears, face, eyes, mouth and hair. cx,cy is the middle of the face and r its radius (20 for a small boy, 60 for a close up). */
    static void head(Canvas c, Pix px, float cx, float cy, float r, Look lk, float time) {
        if (lk.hair == HAIR_MESSY) crownSpikes(c, px, cx, cy, r, time);
        for (int s = -1; s <= 1; s += 2) {
            float ex = cx + s * r * 0.97f, ey = cy + r * 0.12f;
            px.ball(c, ex, ey, r * 0.2f, SKIN);
            px.circle(c, ex, ey, r * 0.09f, SKIN_SH);
        }
        px.circle(c, cx, cy, r + 1, Pix.OUTLINE);
        px.circle(c, cx, cy, r, SKIN_SH);
        px.circle(c, cx - r * 0.05f, cy - r * 0.05f, r * 0.93f, SKIN);
        eyes(c, px, cx, cy, r, lk, time);
        px.oval(c, cx - r * 0.58f, cy + r * 0.36f, r * 0.14f, r * 0.085f, CHEEK);
        px.oval(c, cx + r * 0.58f, cy + r * 0.36f, r * 0.14f, r * 0.085f, CHEEK);
        px.oval(c, cx, cy + r * 0.26f, r * 0.05f, r * 0.035f, SKIN_SH);
        mouth(c, px, cx, cy + r * 0.52f, r, lk.mouth);
        hairCap(c, px, cx, cy, r, lk.hair);
    }

    private static void eyes(Canvas c, Pix px, float cx, float cy, float r, Look lk, float time) {
        boolean closed = lk.eyes == EYES_CLOSED || (lk.eyes == EYES_AUTO && blinking(time));
        float w = Math.max(1f, r * 0.07f);
        for (int s = -1; s <= 1; s += 2) {
            float ex = cx + s * r * 0.38f, ey = cy + r * 0.08f;
            if (lk.eyes == EYES_HAPPY) {
                px.line(c, ex - r * 0.13f, ey + r * 0.05f, ex, ey - r * 0.08f, w, Pix.OUTLINE);
                px.line(c, ex, ey - r * 0.08f, ex + r * 0.13f, ey + r * 0.05f, w, Pix.OUTLINE);
            } else if (closed) {
                px.line(c, ex - r * 0.13f, ey, ex, ey + r * 0.05f, w, Pix.OUTLINE);
                px.line(c, ex, ey + r * 0.05f, ex + r * 0.13f, ey, w, Pix.OUTLINE);
            } else {
                float ox = lk.lookX * r * 0.04f, oy = lk.lookY * r * 0.04f;
                px.oval(c, ex + ox, ey + oy, r * 0.115f, r * 0.15f, EYE);
                px.circle(c, ex + ox - r * 0.035f, ey + oy - r * 0.06f, Math.max(0.8f, r * 0.05f), WHITE);
                px.circle(c, ex + ox + r * 0.04f, ey + oy + r * 0.05f, Math.max(0.5f, r * 0.025f), WHITE);
            }
            // brows: small, a little higher when the mouth is wide open (surprised, yawning)
            float up = lk.mouth == MOUTH_YAWN || lk.mouth == MOUTH_OH ? r * 0.06f : 0;
            px.line(c, ex - s * r * 0.14f, ey - r * 0.27f - up + s * r * 0.01f, ex + s * r * 0.12f, ey - r * 0.29f - up - s * r * 0.01f, w, HAIR_SH);
        }
    }

    private static void mouth(Canvas c, Pix px, float cx, float my, float r, int mode) {
        float w = Math.max(1f, r * 0.065f);
        switch (mode) {
            case MOUTH_SMILE:
                for (int i = -2; i < 2; i++) {
                    float t0 = i / 2f, t1 = (i + 1) / 2f;
                    px.line(c, cx + t0 * r * 0.2f, my + (1 - t0 * t0) * r * 0.07f, cx + t1 * r * 0.2f, my + (1 - t1 * t1) * r * 0.07f, w, Pix.OUTLINE);
                }
                break;
            case MOUTH_GIGGLE:
                c.save();
                c.clipRect(cx - r, my - r * 0.06f, cx + r, my + r);
                px.oval(c, cx, my - r * 0.04f, r * 0.29f, r * 0.22f, Pix.OUTLINE);
                px.oval(c, cx, my - r * 0.04f, r * 0.27f, r * 0.2f, MOUTH_C);
                px.oval(c, cx, my + r * 0.14f, r * 0.14f, r * 0.08f, TONGUE);
                px.rect(c, cx - r * 0.2f, my - r * 0.06f, r * 0.4f, r * 0.07f, WHITE);
                c.restore();
                break;
            case MOUTH_OPEN:
                px.oval(c, cx, my + r * 0.02f, r * 0.27f, r * 0.24f, Pix.OUTLINE);
                px.oval(c, cx, my + r * 0.02f, r * 0.25f, r * 0.22f, MOUTH_C);
                px.oval(c, cx, my + r * 0.14f, r * 0.15f, r * 0.08f, TONGUE);
                break;
            case MOUTH_YAWN:
                px.oval(c, cx, my + r * 0.05f, r * 0.22f, r * 0.32f, Pix.OUTLINE);
                px.oval(c, cx, my + r * 0.05f, r * 0.2f, r * 0.3f, MOUTH_C);
                px.oval(c, cx, my + r * 0.2f, r * 0.13f, r * 0.1f, TONGUE);
                break;
            case MOUTH_OH:
                px.ball(c, cx, my + r * 0.04f, r * 0.11f, MOUTH_C);
                break;
            case MOUTH_SLEEP:
                px.line(c, cx - r * 0.1f, my + r * 0.03f, cx + r * 0.1f, my + r * 0.03f, w, Pix.OUTLINE);
                break;
            default:
                break;
        }
    }

    /** Soft hair spikes around the crown, drawn behind the face: the messy morning hair. */
    private static void crownSpikes(Canvas c, Pix px, float cx, float cy, float r, float time) {
        float capCy = cy - r * 0.46f;
        float[] ang = {-78, -50, -22, 8, 34, 62, 84};
        float[] len = {0.30f, 0.42f, 0.34f, 0.46f, 0.36f, 0.43f, 0.28f};
        for (int i = 0; i < ang.length; i++) {
            double a = Math.toRadians(ang[i]);
            float bx = cx + (float) Math.sin(a) * r * 0.82f, by = capCy - (float) Math.cos(a) * r * 0.5f;
            double out = a + (i % 2 == 0 ? 0.38 : -0.3) + Math.sin(time * 2 + i) * 0.04;
            float l = len[i] * r;
            spike(c, px, bx, by, bx + (float) Math.sin(out) * l, by - (float) Math.cos(out) * l, r * 0.34f, HAIR);
        }
    }

    /** The hair on top of the head: a cap with a highlight and a fringe over the forehead. */
    private static void hairCap(Canvas c, Pix px, float cx, float cy, float r, int style) {
        float capCy = cy - r * 0.46f, rx = r * 0.93f, ry = r * 0.55f, fore = cy - r * 0.37f;
        c.save();
        c.clipRect(cx - r * 2, cy - r * 3, cx + r * 2, fore);
        px.oval(c, cx, capCy, rx + 1, ry + 1, Pix.OUTLINE);
        px.oval(c, cx, capCy, rx, ry, HAIR_SH);
        px.oval(c, cx - r * 0.04f, capCy - r * 0.05f, rx * 0.94f, ry * 0.9f, HAIR);
        px.oval(c, cx - r * 0.3f, capCy - ry * 0.55f, r * 0.24f, r * 0.07f, HAIR_HI);
        if (style == HAIR_COMBED) {
            px.line(c, cx - r * 0.1f, capCy - ry * 0.95f, cx - r * 0.28f, fore, Math.max(1, r * 0.03f), HAIR_SH); // the parting
            for (int i = 0; i < 3; i++) {
                float x0 = cx - r * 0.2f + i * r * 0.3f;
                px.line(c, x0, capCy - ry * 0.7f + i * r * 0.04f, x0 + r * 0.22f, capCy + ry * 0.3f, Math.max(1, r * 0.025f), HAIR_HI);
            }
        }
        c.restore();
        if (style == HAIR_MESSY || style == HAIR_CAP_MESSY) {
            // pointed locks over the forehead, all drawn as one shape
            float[] lx = {-0.88f, -0.6f, -0.3f, 0f, 0.3f, 0.6f, 0.88f}, ll = {0.17f, 0.27f, 0.37f, 0.24f, 0.34f, 0.26f, 0.16f},
                    skew = {0.04f, 0.08f, -0.05f, 0.07f, -0.08f, 0.05f, -0.03f};
            for (int pass = 0; pass < 2; pass++) {
                c.save();
                if (pass == 0) c.clipRect(cx - r * 2, fore, cx + r * 2, cy + r * 2); // outlines only below the hairline
                for (int i = 0; i < lx.length; i++) {
                    float bx = cx + lx[i] * r;
                    spike(c, px, bx, fore - r * 0.16f, bx + skew[i] * r, fore + ll[i] * r, r * 0.4f, HAIR, pass);
                }
                c.restore();
            }
            return;
        }
        // the combed fringe: smooth bumps over the forehead, outlines first so they look like one soft shape
        float[] dy = {0.13f, 0.1f, 0.08f, 0.06f, 0.04f, 0.02f, 0f}; // a fringe swept to one side
        float br = r * 0.2f;
        for (int pass = 0; pass < 2; pass++) {
            for (int k = -3; k <= 3; k++) {
                float bx = cx + k * r * 0.25f, by = fore - r * 0.03f + dy[k + 3] * r;
                px.circle(c, bx, by, pass == 0 ? br + 1 : br, pass == 0 ? Pix.OUTLINE : HAIR);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the body

    /**
     * The whole boy, standing: feet at feetY, h pixels tall (60 to 110). The head is 40 percent of his height, so he looks
     * small and cute. Draw him with the screen's own offsets (jumping, wiggling) by changing cx and feetY.
     */
    static void figure(Canvas c, Pix px, float cx, float feetY, float h, Look lk, float time) {
        float u = h / 100f;
        float r = 20 * u, headY = feetY - h + r;
        boolean pj = lk.outfit == OUT_PAJAMA, trunks = lk.outfit == OUT_TRUNKS;
        int pc = PAJAMA[lk.pajama % PAJAMA.length], ps = PAJAMA_SH[lk.pajama % PAJAMA.length];
        // legs and feet
        float hipY = feetY - 25 * u;
        for (int s = -1; s <= 1; s += 2) {
            float a = s < 0 ? lk.legL : lk.legR;
            float hx = cx + s * 6.5f * u, fx = hx + s * (float) Math.sin(a) * 22 * u, fy = hipY + (float) Math.cos(a) * 20 * u;
            if (pj) {
                limb(c, px, hx, hipY, fx, fy, 10 * u, pc);
                px.ball(c, fx, fy + 2.5f * u, 4.6f * u, SKIN);
            } else {
                limb(c, px, hx, hipY, fx, fy - 3 * u, 8 * u, SKIN);
                if (!trunks) px.rect(c, fx - 4 * u, fy - 4 * u, 8 * u, 3 * u, WHITE);
                px.roundBox(c, fx - 6 * u + s * 1.5f * u, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, trunks ? SKIN : SHOE);
                if (!trunks) px.rect(c, fx - 6 * u + s * 1.5f * u, fy + 2.5f * u, 12 * u, 1.5f * u, WHITE);
            }
        }
        // shorts, pajama trousers top or swim trunks
        float sy = feetY - 37 * u;
        if (pj) {
            px.roundBox(c, cx - 14 * u, sy, 28 * u, 15 * u, 4 * u, pc);
            px.rect(c, cx - 14 * u, sy + 11 * u, 28 * u, 3 * u, ps);
        } else {
            int sc = trunks ? TRUNKS : NAVY;
            px.roundBox(c, cx - 14.5f * u, sy, 29 * u, 16 * u, 4 * u, sc);
            px.rect(c, cx - 0.5f * u, sy + 8 * u, Math.max(1, u), 8 * u, Pix.OUTLINE);
            if (trunks) px.rect(c, cx - 14 * u, sy + 4 * u, 28 * u, 3 * u, TRUNKS_STRIPE);
            else px.rect(c, cx - 13 * u, sy + 1 * u, 26 * u, Math.max(1, 1.5f * u), NAVY_HI);
        }
        // torso
        float ty = feetY - 65 * u, tw = 28 * u, th = 30 * u;
        px.circle(c, cx, ty, 6 * u, SKIN); // neck
        boolean pack = lk.backpack && lk.outfit == OUT_JERSEY;
        if (pack) backpack(c, px, cx, ty, tw, th, u);
        torso(c, px, cx - tw / 2, ty, tw, th, u, lk.outfit, pc, ps);
        if (pack) { // the two straps over the shoulders, thin so the jersey stripe stays readable
            for (int k = -1; k <= 1; k += 2) px.rect(c, cx + k * 9f * u - 1.5f * u, ty + 1f * u, 3 * u, 17 * u, PACK_STRAP);
        }
        // arms
        for (int s = -1; s <= 1; s += 2) {
            float sx = cx + s * 14.5f * u, syy = feetY - 60 * u;
            float ex, ey;
            float[] reach = s < 0 ? lk.reachL : lk.reachR;
            if (reach != null) {
                float dx = reach[0] - sx, dy = reach[1] - syy, d = Math.max(0.01f, (float) Math.hypot(dx, dy)), k = Math.min(1f, 34 * u / d);
                ex = sx + dx * k;
                ey = syy + dy * k;
            } else {
                float a = s < 0 ? lk.armL : lk.armR;
                ex = sx + s * (float) Math.sin(a) * 22 * u + s * 2.5f * u * (1 - (float) Math.cos(a) * 0.5f);
                ey = syy + (float) Math.cos(a) * 22 * u;
            }
            if (pj) {
                limb(c, px, sx, syy, ex, ey, 8.5f * u, pc);
                px.ball(c, ex, ey, 4.4f * u, SKIN);
            } else {
                limb(c, px, sx, syy, ex, ey, 7.5f * u, SKIN);
                if (!trunks) limb(c, px, sx, syy, sx + (ex - sx) * 0.4f, syy + (ey - syy) * 0.4f, 9 * u, RED);
                px.circle(c, ex, ey, 4.2f * u, SKIN);
            }
        }
        head(c, px, cx, headY, r, lk, time);
    }

    /** The school backpack behind the torso: it peeks out on both sides and above the shoulders, with a pocket and a handle. */
    private static void backpack(Canvas c, Pix px, float cx, float ty, float tw, float th, float u) {
        float x = cx - tw / 2 - 4.5f * u, w = tw + 9 * u, y = ty - 2 * u;
        px.roundBox(c, x, y, w, th - 1 * u, 6 * u, PACK_SH);
        px.round(c, x, y, w * 0.8f, th - 1 * u, 6 * u, PACK);
        px.roundBox(c, x + 1 * u, y + th * 0.55f, 5 * u, 9 * u, 2 * u, PACK_POCKET);
        px.rect(c, cx - 3 * u, y - 2.5f * u, 6 * u, 2.5f * u, PACK_STRAP);
    }

    private static void torso(Canvas c, Pix px, float x, float y, float w, float h, float u, int outfit, int pc, int ps) {
        if (outfit == OUT_TRUNKS) {
            px.roundBox(c, x, y, w, h, 6 * u, SKIN_SH);
            px.round(c, x, y, w * 0.8f, h, 6 * u, SKIN);
            px.rect(c, x + w * 0.45f, y + h * 0.62f, Math.max(1, u), Math.max(1, u), SKIN_SH);
            return;
        }
        boolean pj = outfit == OUT_PAJAMA;
        px.roundBox(c, x, y, w, h, 6 * u, pj ? ps : RED_SH);
        px.round(c, x, y, w * 0.78f, h, 6 * u, pj ? pc : RED);
        c.save();
        c.clipRect(x + 1, y + 1, x + w - 1, y + h - 1);
        if (pj) {
            for (int i = 0; i < 4; i++) {
                float sx = x + w * (0.22f + 0.3f * (i % 3)), sy = y + h * (0.25f + 0.28f * (i / 2 % 2) + (i == 3 ? 0.1f : 0));
                px.rect(c, sx - 2 * u, sy - 0.5f * u, 4 * u, Math.max(1, u), STAR);
                px.rect(c, sx - 0.5f * u, sy - 2 * u, Math.max(1, u), 4 * u, STAR);
                px.rect(c, sx - 0.5f * u, sy - 0.5f * u, Math.max(1, u), Math.max(1, u), WHITE);
            }
        } else {
            px.poly(c, BLUE, x - 2 * u, y + 1 * u, x + 9 * u, y - 1 * u, x + w + 2 * u, y + h * 0.78f, x + w + 2 * u, y + h + 2 * u, x + w - 6 * u, y + h + 2 * u, x - 2 * u, y + h * 0.3f);
            px.rect(c, x, y + h - 3 * u, w, 3 * u, RED_SH);
        }
        c.restore();
        px.oval(c, x + w / 2, y + 1.5f * u, 6 * u, 3 * u, pj ? ps : WHITE); // collar
        px.oval(c, x + w / 2, y + 0.5f * u, 4 * u, 2 * u, SKIN);
    }

    /** Shoulders and chest only, for close ups of the head: a jersey (or pajama) coming from the bottom of the screen. */
    static void shoulders(Canvas c, Pix px, float cx, float topY, float w, float bottomY, Look lk) {
        float u = w / 56f;
        px.circle(c, cx, topY - 2 * u, 9 * u, SKIN_SH);
        boolean pj = lk.outfit == OUT_PAJAMA;
        int pc = PAJAMA[lk.pajama % PAJAMA.length], ps = PAJAMA_SH[lk.pajama % PAJAMA.length];
        float h = bottomY - topY + 6;
        px.roundBox(c, cx - w / 2, topY, w, h, 12 * u, pj ? ps : RED_SH);
        px.round(c, cx - w / 2, topY, w * 0.78f, h, 12 * u, pj ? pc : RED);
        c.save();
        c.clipRect(cx - w / 2, topY, cx + w * 0.38f, bottomY);
        if (!pj) px.poly(c, BLUE, cx - w * 0.3f, topY + 2, cx - w * 0.05f, topY + 2, cx + w * 0.42f, bottomY, cx + w * 0.12f, bottomY);
        else for (int i = 0; i < 5; i++) {
            float sx = cx - w * 0.35f + i * w * 0.17f, sy = topY + 14 * u + (i % 2) * 12 * u;
            px.rect(c, sx - 2 * u, sy - 0.5f * u, 4 * u, Math.max(1, u), STAR);
            px.rect(c, sx - 0.5f * u, sy - 2 * u, Math.max(1, u), 4 * u, STAR);
        }
        c.restore();
        px.oval(c, cx, topY + 2 * u, 10 * u, 4 * u, pj ? ps : WHITE);
        px.oval(c, cx, topY, 8 * u, 3 * u, SKIN);
    }
}
