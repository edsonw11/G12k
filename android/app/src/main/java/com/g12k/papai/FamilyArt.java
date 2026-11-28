package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the family standing, big and cute, in the same style as BoyArt: thick dark outlines, flat colors with one soft
 * shade, round friendly faces, dot eyes with a highlight and rosy cheeks. Everything uses Pix shapes only, in virtual
 * pixels. figure() draws one companion (Game.C_*), line() lays out the whole family holding hands with the boy.
 */
final class FamilyArt {
    private static final int H_SHORT = 0, H_LONG = 1, H_BOB = 2, H_GRAY = 3, H_CURLY = 4;
    private static final int D_NONE = 0, D_STAR = 1, D_PRINT = 2, D_ZIP = 3, D_STRIPE = 4, D_COLLAR = 5;
    private static final int B_PANTS = 0, B_SKIRT = 1, B_SHORTS = 2;
    private static final int GLASS_NONE = 0;

    private FamilyArt() {
    }

    /** How a figure stands right now. Angles are in radians: 0 arm or leg down, bigger raises it outward and up. */
    static final class Pose {
        float legL, legR, armL, armR;
        float[] reachL, reachR;   // an arm that reaches a point {x, y} (holding hands)
    }

    /** What one person wears and how the hair looks. */
    private static final class Style {
        int hairStyle, hair, hairSh, hairHi, brow;
        int top, topSh, trim, detail;
        int bottomKind, bottom, bottomSh;
        int shoe, sole;
        float sleeve = 0.4f, torsoW = 28, head = 20;
        int glasses = GLASS_NONE;
        boolean moustache, bow, flower, openMouth, sandals;
    }

    private static final Style[] STYLES = new Style[Game.COMPANIONS];

    static {
        Style s = new Style(); // papai: short dark hair, gray tee, dark jeans, lime sneakers
        s.hairStyle = H_SHORT; s.hair = 0xFF3A2A22; s.hairSh = 0xFF241812; s.hairHi = 0xFF5A4438; s.brow = 0xFF241812;
        s.top = 0xFF808288; s.topSh = 0xFF5E6068; s.detail = D_COLLAR; s.sleeve = 0.4f; s.torsoW = 31;
        s.bottomKind = B_PANTS; s.bottom = 0xFF2C3E6E; s.bottomSh = 0xFF202E54;
        s.shoe = 0xFFD6F22C; s.sole = 0xFFFFFFFF;
        STYLES[Game.C_PAPAI] = s;

        s = new Style(); // mamae: blonde hair, pink blouse, navy skirt, red flats
        s.hairStyle = H_LONG; s.hair = 0xFFF0CE78; s.hairSh = 0xFFD2AA5A; s.hairHi = 0xFFFFE8A8; s.brow = 0xFFB88A3C;
        s.top = 0xFFF2A096; s.topSh = 0xFFD67C76; s.detail = D_COLLAR; s.sleeve = 0.5f; s.torsoW = 26;
        s.bottomKind = B_SKIRT; s.bottom = 0xFF283C8C; s.bottomSh = 0xFF1C2C68;
        s.shoe = 0xFFAA2C40; s.sole = 0;
        s.openMouth = true;
        STYLES[Game.C_MAMAE] = s;

        s = new Style(); // vovo A: short black hair, red glasses, pink top, black leggings
        s.hairStyle = H_BOB; s.hair = 0xFF26242A; s.hairSh = 0xFF121014; s.hairHi = 0xFF4E4A56; s.brow = 0xFF121014;
        s.top = 0xFFE24690; s.topSh = 0xFFB22E6C; s.trim = 0xFFFFFFFF; s.detail = D_STRIPE; s.sleeve = 0.5f; s.torsoW = 27;
        s.bottomKind = B_PANTS; s.bottom = 0xFF30303A; s.bottomSh = 0xFF1C1C24;
        s.shoe = 0xFFFAFAFA; s.sole = 0xFFAAAAB4; s.glasses = 0xFF962C38;
        STYLES[Game.C_VOVO_A] = s;

        s = new Style(); // vovo B: dark curly hair, silver glasses, purple track suit with a zipper
        s.hairStyle = H_CURLY; s.hair = 0xFF54341F; s.hairSh = 0xFF3A2314; s.hairHi = 0xFF7A5234; s.brow = 0xFF3A2314;
        s.top = 0xFF7C4CBA; s.topSh = 0xFF5E3496; s.trim = 0xFFD9C4F4; s.detail = D_ZIP; s.sleeve = 1f; s.torsoW = 28;
        s.bottomKind = B_PANTS; s.bottom = 0xFF7C4CBA; s.bottomSh = 0xFF5E3496;
        s.shoe = 0xFFFAFAFA; s.sole = 0xFFAAAAB4; s.glasses = 0xFFC8C8D2;
        STYLES[Game.C_VOVO_B] = s;

        s = new Style(); // vovo (grandpa): white hair and moustache, lime shirt, beige pants, brown shoes
        s.hairStyle = H_GRAY; s.hair = 0xFFF0F0F0; s.hairSh = 0xFFC4C4CC; s.hairHi = 0xFFFFFFFF; s.brow = 0xFF9A9AA2;
        s.top = 0xFFCEE270; s.topSh = 0xFFA8BE50; s.trim = 0xFF96AA3C; s.detail = D_COLLAR; s.sleeve = 0.4f; s.torsoW = 32;
        s.bottomKind = B_PANTS; s.bottom = 0xFFC4AC80; s.bottomSh = 0xFFA08A62;
        s.shoe = 0xFF6E462E; s.sole = 0xFF462C1E; s.moustache = true;
        STYLES[Game.C_VOVO] = s;

        s = new Style(); // tia: auburn wavy hair with a pink flower, orange top, jeans, sandals
        s.hairStyle = H_LONG; s.hair = 0xFF964228; s.hairSh = 0xFF6E2E1C; s.hairHi = 0xFFBE6440; s.brow = 0xFF6E2E1C;
        s.top = 0xFFF48C3C; s.topSh = 0xFFCC6A24; s.trim = 0xFF965AC8; s.detail = D_STRIPE; s.sleeve = 0.35f; s.torsoW = 27;
        s.bottomKind = B_PANTS; s.bottom = 0xFF34508C; s.bottomSh = 0xFF253A66;
        s.shoe = 0xFF996034; s.sole = 0; s.flower = true; s.sandals = true; s.openMouth = true;
        STYLES[Game.C_TIA] = s;

        s = new Style(); // pedro: short brown hair, red sweatshirt with a white print, navy pants
        s.hairStyle = H_SHORT; s.hair = 0xFF6E4628; s.hairSh = 0xFF4A2E18; s.hairHi = 0xFF946238; s.brow = 0xFF4A2E18;
        s.top = 0xFFA0222E; s.topSh = 0xFF781622; s.trim = 0xFFFFFFFF; s.detail = D_PRINT; s.sleeve = 1f; s.torsoW = 27; s.head = 21;
        s.bottomKind = B_PANTS; s.bottom = 0xFF283050; s.bottomSh = 0xFF1C223C;
        s.shoe = 0xFF3C3C42; s.sole = 0xFFFFFFFF; s.openMouth = true;
        STYLES[Game.C_PEDRO] = s;

        s = new Style(); // bia: long light brown hair with a red bow, pink hero top with a star, blue shorts
        s.hairStyle = H_LONG; s.hair = 0xFFB27C4A; s.hairSh = 0xFF8C5E34; s.hairHi = 0xFFD8A468; s.brow = 0xFF8C5E34;
        s.top = 0xFFF064AA; s.topSh = 0xFFC84690; s.trim = 0xFFFAD028; s.detail = D_STAR; s.sleeve = 0.3f; s.torsoW = 25; s.head = 21;
        s.bottomKind = B_SHORTS; s.bottom = 0xFF5096E8; s.bottomSh = 0xFF3C78C8;
        s.shoe = 0xFFD2283C; s.sole = 0xFFFFFFFF; s.bow = true; s.openMouth = true;
        STYLES[Game.C_BIA] = s;
        STYLES[Game.C_TRIO] = STYLES[Game.C_BIA];
    }

    // ------------------------------------------------------------------------------------------------ poses

    /** Walking legs: the feet take turns lifting. t is in seconds, offset makes each person step on their own beat. */
    static void walk(Pose p, float t, float offset) {
        float s = (float) Math.sin(t * 10 + offset);
        p.legL = Math.max(0, s) * 0.5f;
        p.legR = Math.max(0, -s) * 0.5f;
    }

    /** The happy little jump: both legs tucked out and the free arms up. */
    static void hop(Pose p) {
        p.legL = 0.45f;
        p.legR = 0.45f;
        p.armL = Math.max(p.armL, 2.2f);
        p.armR = Math.max(p.armR, 2.2f);
    }

    // ------------------------------------------------------------------------------------------------ the family in a row

    /** Height of each person relative to the base height (who is a Game.C_* value, or -1 for the boy). */
    private static float factor(int who) {
        switch (who) {
            case Game.C_PAPAI: return 1.03f;
            case Game.C_MAMAE: return 0.97f;
            case Game.C_VOVO: return 0.92f;
            case Game.C_VOVO_A: return 0.9f;
            case Game.C_VOVO_B: return 0.88f;
            case Game.C_TIA: return 0.96f;
            case Game.C_PEDRO: return 0.8f;
            case Game.C_BIA: return 0.72f;
            default: return 0.86f; // the boy
        }
    }

    private static final float PITCH = 0.37f, SIDE = 0.3f, BASE_MAX = 54, HOP = 6;

    /**
     * The whole family in a row holding hands, feet on groundY, walking and now and then hopping. who holds Game.C_* values and
     * -1 for the boy. The row is scaled to fit viewW, and the tallest head, hop included, stays about 82 pixels above the ground (clear of the title).
     */
    static void line(Canvas c, Pix px, float viewW, float groundY, float time, int[] who) {
        int n = who.length;
        float units = 0;
        for (int i = 0; i + 1 < n; i++) units += PITCH * (factor(who[i]) + factor(who[i + 1])) / 2;
        units += SIDE * (factor(who[0]) + factor(who[n - 1]));
        float base = Math.min(BASE_MAX, (viewW - 10) / units);
        float[] h = new float[n], cx = new float[n], lift = new float[n];
        for (int i = 0; i < n; i++) {
            h[i] = base * factor(who[i]);
            float phase = (time * 0.8f + i * 1.37f) % 4.5f; // now and then someone hops (never two neighbours at once)
            lift[i] = phase < 0.5f ? (float) Math.sin(phase / 0.5f * Math.PI) * HOP * base / BASE_MAX : 0;
        }
        cx[0] = (viewW - units * base) / 2 + SIDE * h[0];
        for (int i = 1; i < n; i++) cx[i] = cx[i - 1] + PITCH * (h[i - 1] + h[i]) / 2;
        Pose[] pose = new Pose[n];
        for (int i = 0; i < n; i++) {
            pose[i] = new Pose();
            walk(pose[i], time, i * 1.7f);
            pose[i].armL = pose[i].armR = 0.3f;
        }
        for (int i = 0; i + 1 < n; i++) { // the joined hands, swinging a little
            float sR = cx[i] + 14.5f * h[i] / 100, sL = cx[i + 1] - 14.5f * h[i + 1] / 100;
            float avg = (h[i] + h[i + 1]) / 2;
            float[] hand = {(sR + sL) / 2, groundY - 0.36f * avg - (lift[i] + lift[i + 1]) / 2 + (float) Math.sin(time * 5 + i) * 0.03f * avg};
            pose[i].reachR = hand;
            pose[i + 1].reachL = hand;
        }
        for (int i = 0; i < n; i++) {
            if (lift[i] > 0) hop(pose[i]);
            float bounce = ((int) (time * 5) + i) % 2 == 0 ? 0 : 0.012f * h[i]; // not all in step: a happy walk
            float feet = groundY - bounce - lift[i];
            px.oval(c, cx[i], groundY + 1, h[i] * 0.2f, h[i] * 0.04f, 0x33000000); // soft shadow
            if (who[i] < 0) {
                BoyArt.Look lk = new BoyArt.Look();
                lk.hair = BoyArt.HAIR_COMBED;
                lk.mouth = BoyArt.MOUTH_GIGGLE;
                lk.legL = pose[i].legL;
                lk.legR = pose[i].legR;
                lk.armL = pose[i].armL;
                lk.armR = pose[i].armR;
                lk.reachL = pose[i].reachL;
                lk.reachR = pose[i].reachR;
                BoyArt.figure(c, px, cx[i], feet, h[i], lk, time);
            } else {
                figure(c, px, who[i], cx[i], feet, h[i], pose[i], time);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ one person

    /** One companion (Game.C_*) standing: feet at feetY, h pixels tall (50 to 95). The head is 40 percent of the height. */
    static void figure(Canvas c, Pix px, int who, float cx, float feetY, float h, Pose pose, float time) {
        Style st = STYLES[who];
        float u = h / 100f;
        float r = st.head * u, headY = feetY - h + r;
        float hipY = feetY - 25 * u;
        boolean skinLegs = st.bottomKind != B_PANTS;
        // legs and feet
        for (int s = -1; s <= 1; s += 2) {
            float a = s < 0 ? pose.legL : pose.legR;
            float hx = cx + s * 6.5f * u, fx = hx + s * (float) Math.sin(a) * 22 * u, fy = hipY + (float) Math.cos(a) * 20 * u;
            if (skinLegs) {
                BoyArt.limb(c, px, hx, hipY, fx, fy - 3 * u, 8 * u, BoyArt.SKIN);
                if (st.bottomKind == B_SHORTS) {
                    float k = 0.4f;
                    BoyArt.limb(c, px, hx, hipY, hx + (fx - hx) * k, hipY + (fy - 3 * u - hipY) * k, 10.5f * u, st.bottom);
                }
            } else {
                BoyArt.limb(c, px, hx, hipY, fx, fy - 3 * u, 9.5f * u, st.bottom);
            }
            shoe(c, px, st, s, fx, fy, u);
        }
        // trousers top, shorts top or skirt
        float sy = feetY - 37 * u;
        if (st.bottomKind == B_SKIRT) {
            float hem = feetY - 17 * u;
            px.poly(c, Pix.OUTLINE, cx - 14.5f * u, sy - 1, cx + 14.5f * u, sy - 1, cx + 21.5f * u, hem + 1, cx - 21.5f * u, hem + 1);
            px.poly(c, st.bottom, cx - 13.5f * u, sy, cx + 13.5f * u, sy, cx + 20.5f * u, hem, cx - 20.5f * u, hem);
            px.poly(c, st.bottomSh, cx + 4 * u, sy, cx + 13.5f * u, sy, cx + 20.5f * u, hem, cx + 9 * u, hem);
        } else {
            px.roundBox(c, cx - 14.5f * u, sy, 29 * u, 16 * u, 4 * u, st.bottomSh);
            px.round(c, cx - 14.5f * u, sy, 22 * u, 16 * u, 4 * u, st.bottom);
            if (st.bottomKind == B_PANTS) px.rect(c, cx - 0.5f * u, sy + 8 * u, Math.max(1, u), 8 * u, Pix.OUTLINE);
        }
        // torso and neck
        float ty = feetY - 65 * u, tw = st.torsoW * u, th = 30 * u;
        px.circle(c, cx, ty, 6 * u, BoyArt.SKIN);
        torso(c, px, st, cx - tw / 2, ty, tw, th, u);
        // arms
        for (int s = -1; s <= 1; s += 2) {
            float sx = cx + s * (st.torsoW / 2f + 0.5f) * u, syy = feetY - 60 * u;
            float ex, ey;
            float[] reach = s < 0 ? pose.reachL : pose.reachR;
            if (reach != null) {
                float dx = reach[0] - sx, dy = reach[1] - syy, d = Math.max(0.01f, (float) Math.hypot(dx, dy)), k = Math.min(1f, 34 * u / d);
                ex = sx + dx * k;
                ey = syy + dy * k;
            } else {
                float a = s < 0 ? pose.armL : pose.armR;
                ex = sx + s * (float) Math.sin(a) * 22 * u + s * 2.5f * u * (1 - (float) Math.cos(a) * 0.5f);
                ey = syy + (float) Math.cos(a) * 22 * u;
            }
            if (st.sleeve >= 1) {
                BoyArt.limb(c, px, sx, syy, ex, ey, 8.5f * u, st.top);
            } else {
                BoyArt.limb(c, px, sx, syy, ex, ey, 7.5f * u, BoyArt.SKIN);
                BoyArt.limb(c, px, sx, syy, sx + (ex - sx) * st.sleeve, syy + (ey - syy) * st.sleeve, 9.5f * u, st.top);
            }
            px.circle(c, ex, ey, 4.2f * u, BoyArt.SKIN);
        }
        head(c, px, st, cx, headY, r, time);
    }

    private static void shoe(Canvas c, Pix px, Style st, int s, float fx, float fy, float u) {
        if (st.sandals) { // bare foot with a brown sole and a strap
            px.roundBox(c, fx - 6 * u + s * 1.5f * u, fy - 2 * u, 12 * u, 5 * u, 2.5f * u, BoyArt.SKIN);
            px.rect(c, fx - 6 * u + s * 1.5f * u, fy + 2 * u, 12 * u, 2 * u, st.shoe);
            px.rect(c, fx - 2 * u + s * 1.5f * u, fy - 1.5f * u, 4 * u, Math.max(1, 1.5f * u), st.shoe);
            return;
        }
        px.roundBox(c, fx - 6 * u + s * 1.5f * u, fy - 2 * u, 12 * u, 6 * u, 2.5f * u, st.shoe);
        if (st.sole != 0) px.rect(c, fx - 6 * u + s * 1.5f * u, fy + 2.5f * u, 12 * u, 1.5f * u, st.sole);
    }

    private static void torso(Canvas c, Pix px, Style st, float x, float y, float w, float h, float u) {
        px.roundBox(c, x, y, w, h, 6 * u, st.topSh);
        px.round(c, x, y, w * 0.78f, h, 6 * u, st.top);
        c.save();
        c.clipRect(x + 1, y + 1, x + w - 1, y + h - 1);
        float mid = x + w / 2, one = Math.max(1, u);
        switch (st.detail) {
            case D_STAR:
                star(c, px, mid, y + h * 0.5f, 7 * u, st.trim);
                break;
            case D_PRINT: // a white print with two dots
                px.oval(c, mid, y + h * 0.5f, 7 * u, 5 * u, st.trim);
                px.circle(c, mid - 2.5f * u, y + h * 0.46f, 1.2f * u, st.top);
                px.circle(c, mid + 2.5f * u, y + h * 0.46f, 1.2f * u, st.top);
                break;
            case D_ZIP:
                px.rect(c, mid - 0.5f * u, y, one, h, st.trim);
                px.rect(c, mid + 1.2f * u, y + 3 * u, 2.5f * u, one, st.trim);
                break;
            case D_STRIPE:
                px.rect(c, x, y + h - 7 * u, w, 3.5f * u, st.trim);
                break;
            default:
                break;
        }
        c.restore();
        // collar
        if (st.detail == D_COLLAR) {
            px.oval(c, x + w / 2, y + 1.5f * u, 6.5f * u, 3 * u, st.trim != 0 ? st.trim : st.topSh);
            px.oval(c, x + w / 2, y + 0.5f * u, 4 * u, 2 * u, BoyArt.SKIN);
        } else {
            px.oval(c, x + w / 2, y + 1.5f * u, 6 * u, 3 * u, st.topSh);
            px.oval(c, x + w / 2, y + 0.5f * u, 4 * u, 2 * u, BoyArt.SKIN);
        }
    }

    /** A five point star, flat color with a dark outline. */
    private static void star(Canvas c, Pix px, float cx, float cy, float r, int color) {
        for (int pass = 0; pass < 2; pass++) {
            float k = pass == 0 ? 1.18f : 1f;
            float[] pts = new float[20];
            for (int i = 0; i < 10; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 5;
                float rr = (i % 2 == 0 ? r : r * 0.45f) * k;
                pts[i * 2] = cx + (float) Math.cos(a) * rr;
                pts[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
            }
            px.poly(c, pass == 0 ? Pix.OUTLINE : color, pts);
        }
    }

    // ------------------------------------------------------------------------------------------------ the head

    private static void head(Canvas c, Pix px, Style st, float cx, float cy, float r, float time) {
        backHair(c, px, st, cx, cy, r);
        for (int s = -1; s <= 1; s += 2) {
            float ex = cx + s * r * 0.97f, ey = cy + r * 0.12f;
            px.ball(c, ex, ey, r * 0.2f, BoyArt.SKIN);
            px.circle(c, ex, ey, r * 0.09f, BoyArt.SKIN_SH);
        }
        px.circle(c, cx, cy, r + 1, Pix.OUTLINE);
        px.circle(c, cx, cy, r, BoyArt.SKIN_SH);
        px.circle(c, cx - r * 0.05f, cy - r * 0.05f, r * 0.93f, BoyArt.SKIN);
        eyes(c, px, st, cx, cy, r, time);
        px.oval(c, cx - r * 0.58f, cy + r * 0.36f, r * 0.14f, r * 0.085f, BoyArt.CHEEK);
        px.oval(c, cx + r * 0.58f, cy + r * 0.36f, r * 0.14f, r * 0.085f, BoyArt.CHEEK);
        px.oval(c, cx, cy + r * 0.26f, r * 0.05f, r * 0.035f, BoyArt.SKIN_SH);
        mouth(c, px, st, cx, cy + r * 0.52f, r);
        if (st.moustache) {
            for (int s = -1; s <= 1; s += 2) {
                px.oval(c, cx + s * r * 0.13f, cy + r * 0.37f, r * 0.17f, r * 0.09f, Pix.OUTLINE);
                px.oval(c, cx + s * r * 0.13f, cy + r * 0.37f, r * 0.15f, r * 0.07f, st.hair);
            }
        }
        if (st.glasses != GLASS_NONE) glasses(c, px, st, cx, cy, r);
        topHair(c, px, st, cx, cy, r);
        if (st.bow) bow(c, px, cx - r * 0.62f, cy - r * 0.86f, r);
        if (st.flower) flower(c, px, cx + r * 0.62f, cy - r * 0.8f, r);
    }

    private static void eyes(Canvas c, Pix px, Style st, float cx, float cy, float r, float time) {
        boolean closed = BoyArt.blinking(time);
        float w = Math.max(1f, r * 0.07f);
        for (int s = -1; s <= 1; s += 2) {
            float ex = cx + s * r * 0.38f, ey = cy + r * 0.08f;
            if (closed) {
                px.line(c, ex - r * 0.13f, ey, ex, ey + r * 0.05f, w, Pix.OUTLINE);
                px.line(c, ex, ey + r * 0.05f, ex + r * 0.13f, ey, w, Pix.OUTLINE);
            } else {
                px.oval(c, ex, ey, r * 0.115f, r * 0.15f, BoyArt.EYE);
                px.circle(c, ex - r * 0.035f, ey - r * 0.06f, Math.max(0.8f, r * 0.05f), BoyArt.WHITE);
                px.circle(c, ex + r * 0.04f, ey + r * 0.05f, Math.max(0.5f, r * 0.025f), BoyArt.WHITE);
            }
            px.line(c, ex - s * r * 0.14f, ey - r * 0.27f + s * r * 0.01f, ex + s * r * 0.12f, ey - r * 0.29f - s * r * 0.01f, w, st.brow);
        }
    }

    private static void mouth(Canvas c, Pix px, Style st, float cx, float my, float r) {
        float w = Math.max(1f, r * 0.065f);
        if (st.openMouth) { // a happy open smile: only the lower half of an oval
            c.save();
            c.clipRect(cx - r, my - r * 0.06f, cx + r, my + r);
            px.oval(c, cx, my - r * 0.04f, r * 0.29f, r * 0.22f, Pix.OUTLINE);
            px.oval(c, cx, my - r * 0.04f, r * 0.27f, r * 0.2f, BoyArt.MOUTH_C);
            px.oval(c, cx, my + r * 0.14f, r * 0.14f, r * 0.08f, BoyArt.TONGUE);
            px.rect(c, cx - r * 0.2f, my - r * 0.06f, r * 0.4f, r * 0.07f, BoyArt.WHITE);
            c.restore();
            return;
        }
        for (int i = -2; i < 2; i++) {
            float t0 = i / 2f, t1 = (i + 1) / 2f;
            px.line(c, cx + t0 * r * 0.2f, my + (1 - t0 * t0) * r * 0.07f, cx + t1 * r * 0.2f, my + (1 - t1 * t1) * r * 0.07f, w, Pix.OUTLINE);
        }
    }

    private static void glasses(Canvas c, Pix px, Style st, float cx, float cy, float r) {
        float gr = r * 0.25f, w = Math.max(1f, r * 0.07f);
        for (int s = -1; s <= 1; s += 2) {
            float gx = cx + s * r * 0.38f, gy = cy + r * 0.08f;
            px.circle(c, gx, gy, gr, 0x30FFFFFF);
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < 14; i++) {
                    double a0 = i * 2 * Math.PI / 14, a1 = (i + 1) * 2 * Math.PI / 14;
                    px.line(c, gx + (float) Math.cos(a0) * gr, gy + (float) Math.sin(a0) * gr, gx + (float) Math.cos(a1) * gr, gy + (float) Math.sin(a1) * gr,
                            pass == 0 ? w * 1.7f : w, pass == 0 ? Pix.OUTLINE : st.glasses);
                }
            }
        }
        px.line(c, cx - r * 0.38f + gr, cy + r * 0.04f, cx + r * 0.38f - gr, cy + r * 0.04f, w, st.glasses);
    }

    /** Hair behind the face: long hair falling to the shoulders, a bob, curls or the white tufts over the ears. */
    private static void backHair(Canvas c, Pix px, Style st, float cx, float cy, float r) {
        switch (st.hairStyle) {
            case H_LONG:
                px.roundBox(c, cx - r * 1.12f, cy - r * 0.5f, r * 2.24f, r * 1.65f, r * 0.7f, st.hairSh);
                px.round(c, cx - r * 1.12f, cy - r * 0.5f, r * 1.7f, r * 1.65f, r * 0.7f, st.hair);
                break;
            case H_BOB:
                px.roundBox(c, cx - r * 1.08f, cy - r * 0.5f, r * 2.16f, r * 1.25f, r * 0.6f, st.hairSh);
                px.round(c, cx - r * 1.08f, cy - r * 0.5f, r * 1.7f, r * 1.25f, r * 0.6f, st.hair);
                break;
            case H_GRAY:
                for (int s = -1; s <= 1; s += 2) {
                    px.circle(c, cx + s * r * 0.92f, cy - r * 0.12f, r * 0.3f + 1, Pix.OUTLINE);
                    px.circle(c, cx + s * r * 0.92f, cy - r * 0.12f, r * 0.3f, st.hair);
                }
                break;
            case H_CURLY:
                for (int pass = 0; pass < 2; pass++) {
                    for (int i = 0; i < 9; i++) {
                        double a = Math.toRadians(-170 + i * 20);
                        float bx = cx + (float) Math.cos(a) * r * 0.95f, by = cy - r * 0.05f + (float) Math.sin(a) * r * 1.0f, br = r * (i % 2 == 0 ? 0.3f : 0.27f);
                        px.circle(c, bx, by, pass == 0 ? br + 1 : br, pass == 0 ? Pix.OUTLINE : st.hair);
                    }
                }
                break;
            default:
                break;
        }
    }

    /** The hair on top of the head: a cap with a highlight and a fringe over the forehead. */
    private static void topHair(Canvas c, Pix px, Style st, float cx, float cy, float r) {
        boolean gray = st.hairStyle == H_GRAY;
        float capCy = cy - r * 0.46f, rx = r * 0.93f, ry = r * 0.55f, fore = cy - r * (gray ? 0.62f : 0.37f);
        c.save();
        c.clipRect(cx - r * 2, cy - r * 3, cx + r * 2, fore);
        px.oval(c, cx, capCy, rx + 1, ry + 1, Pix.OUTLINE);
        px.oval(c, cx, capCy, rx, ry, st.hairSh);
        px.oval(c, cx - r * 0.04f, capCy - r * 0.05f, rx * 0.94f, ry * 0.9f, st.hair);
        px.oval(c, cx - r * 0.3f, capCy - ry * 0.55f, r * 0.24f, r * 0.07f, st.hairHi);
        c.restore();
        if (gray) return; // the high forehead of the grandpa
        float[] dy;
        float br = r * 0.2f;
        switch (st.hairStyle) {
            case H_BOB:
                dy = new float[]{0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f};
                break;
            case H_LONG:
                dy = new float[]{0.2f, 0.16f, 0.12f, 0.08f, 0.04f, 0.02f, 0f};
                break;
            case H_CURLY:
                dy = new float[]{0.06f, 0.1f, 0.05f, 0.1f, 0.05f, 0.1f, 0.06f};
                break;
            default:
                dy = new float[]{0.13f, 0.1f, 0.08f, 0.06f, 0.04f, 0.02f, 0f};
                break;
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int k = -3; k <= 3; k++) {
                float bx = cx + k * r * 0.25f, by = fore - r * 0.03f + dy[k + 3] * r;
                px.circle(c, bx, by, pass == 0 ? br + 1 : br, pass == 0 ? Pix.OUTLINE : st.hair);
            }
        }
    }

    private static void bow(Canvas c, Pix px, float x, float y, float r) {
        int red = 0xFFDE202C;
        for (int pass = 0; pass < 2; pass++) {
            float k = pass == 0 ? 1.22f : 1f;
            int col = pass == 0 ? Pix.OUTLINE : red;
            px.poly(c, col, x, y, x - r * 0.4f * k, y - r * 0.25f * k, x - r * 0.4f * k, y + r * 0.25f * k);
            px.poly(c, col, x, y, x + r * 0.4f * k, y - r * 0.25f * k, x + r * 0.4f * k, y + r * 0.25f * k);
            px.circle(c, x, y, r * 0.12f * k, col);
        }
        px.circle(c, x - r * 0.02f, y - r * 0.02f, r * 0.04f, 0xFFFF7C84);
    }

    private static void flower(Canvas c, Pix px, float x, float y, float r) {
        int pink = 0xFFFA5A8C;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < 5; i++) {
                double a = i * 2 * Math.PI / 5 - Math.PI / 2;
                px.circle(c, x + (float) Math.cos(a) * r * 0.2f, y + (float) Math.sin(a) * r * 0.2f, pass == 0 ? r * 0.17f + 1 : r * 0.17f, pass == 0 ? Pix.OUTLINE : pink);
            }
            px.circle(c, x, y, pass == 0 ? r * 0.13f + 1 : r * 0.13f, pass == 0 ? Pix.OUTLINE : 0xFFFFD84A);
        }
    }
}
