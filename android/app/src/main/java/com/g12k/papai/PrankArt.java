package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Pixel art for the pranks: one little scene per PrankKind (props, the victim and the cartoon reaction) and the small
 * icons on the tap buttons. Everything is drawn with Pix in virtual pixels; sx is the left edge of the scene on screen.
 */
final class PrankArt {
    static final int OUT = Pix.OUTLINE, WHITE = Pix.WHITE, SKIN = 0xFFF0C8A0, STONE = 0xFFA8ADB5;
    static final int[] STRING = {0xFFFF5A8A, 0xFFFFD23A, 0xFF4FC3F7, 0xFF7ED957};

    private PrankArt() {
    }

    /** Draws the scene of the current prank. t is the game clock for the idle wiggles. */
    static void scene(Pix px, Canvas c, Pranks pr, float sx, float t) {
        if (pr.kind == null) return;
        float gy = Game.GROUND, r = pr.fired ? pr.fireTime : -1f;
        float act = pr.phase == Pranks.Phase.ACTION ? Math.min(1f, pr.phaseTime / Pranks.ACTION_ONE) : (pr.fired ? 1f : 0f);
        switch (pr.kind) {
            case DOORBELL: doorbell(px, c, sx, gy, r, t); break;
            case WHOOPEE: whoopee(px, c, sx, gy, r, t); break;
            case SPIDER: spider(px, c, sx, gy, r, t); break;
            case BALLOON: balloon(px, c, pr, sx, gy, r, act, t); break;
            case MIME: mime(px, c, sx, gy, r, act, t); break;
            case CHALK: chalk(px, c, pr, sx, gy, r, t); break;
            default: sprinkler(px, c, sx, gy, r, t); break;
        }
        if (r >= 0 && r < 0.9f) { // the victim's surprise
            px.text(c, "!", sx + 22, gy - 52, 2, 0xFFFF5A5A);
        } else if (r >= 0.9f && pr.phase == Pranks.Phase.HIDE && pr.phaseTime < 1.4f && !pr.hid) {
            px.text(c, "?", sx + 22 + (float) Math.sin(t * 6) * 4, gy - 52, 2, 0xFFFFD23A);
        } else if (r >= 1.3f && pr.kind != PrankKind.CHALK) {
            px.text(c, ((int) (t * 5)) % 2 == 0 ? "HA HA!" : "HI HI!", sx + 22, gy - 52, 1, WHITE);
        }
    }

    // ------------------------------------------------------------------ people

    /** A cartoon person standing with feet at feet. mood: 0 calm, 1 shocked, 2 laughing, 3 looking around. */
    static void person(Pix px, Canvas c, float cx, float feet, int shirt, int pants, int hair, float lift, boolean armsUp, int mood, float t) {
        float f = feet - lift;
        px.box(c, cx - 4, f - 8, 3, 8, pants);
        px.box(c, cx + 1, f - 8, 3, 8, pants);
        px.box(c, cx - 5, f - 18, 10, 11, shirt);
        if (armsUp) {
            px.box(c, cx - 8, f - 26, 3, 10, SKIN);
            px.box(c, cx + 5, f - 26, 3, 10, SKIN);
        } else {
            px.box(c, cx - 7, f - 17, 2, 8, SKIN);
            px.box(c, cx + 5, f - 17, 2, 8, SKIN);
        }
        px.circle(c, cx, f - 23, 5.5f, OUT);
        px.circle(c, cx, f - 23, 4.5f, SKIN);
        px.rect(c, cx - 4, f - 28, 8, 3, hair);
        face(px, c, cx, f - 23, mood, t);
    }

    private static void face(Pix px, Canvas c, float cx, float cy, int mood, float t) {
        switch (mood) {
            case 1: // wide eyes, round mouth
                px.rect(c, cx - 3, cy - 2, 2, 2, WHITE);
                px.rect(c, cx + 1, cy - 2, 2, 2, WHITE);
                px.rect(c, cx - 2, cy - 1, 1, 1, OUT);
                px.rect(c, cx + 2, cy - 1, 1, 1, OUT);
                px.rect(c, cx - 1, cy + 1, 2, 2, 0xFF8A2030);
                break;
            case 2: // happy squint, big laugh
                px.rect(c, cx - 3, cy - 2, 2, 1, OUT);
                px.rect(c, cx + 1, cy - 2, 2, 1, OUT);
                px.rect(c, cx - 2, cy + 1, 4, 2, 0xFF8A2030);
                break;
            case 3: { // looking left and right
                float d = (float) Math.signum(Math.sin(t * 5));
                px.rect(c, cx - 3, cy - 2, 2, 2, WHITE);
                px.rect(c, cx + 1, cy - 2, 2, 2, WHITE);
                px.rect(c, cx - 3 + (d > 0 ? 1 : 0), cy - 1, 1, 1, OUT);
                px.rect(c, cx + 1 + (d > 0 ? 1 : 0), cy - 1, 1, 1, OUT);
                px.rect(c, cx - 1, cy + 2, 3, 1, OUT);
                break;
            }
            default:
                px.rect(c, cx - 3, cy - 2, 1, 1, OUT);
                px.rect(c, cx + 2, cy - 2, 1, 1, OUT);
                px.rect(c, cx - 1, cy + 2, 3, 1, OUT);
                break;
        }
    }

    /** The victim's mood from the seconds since the payoff: calm, shocked, looking around, then laughing too. */
    static int mood(float r) {
        if (r < 0) return 0;
        if (r < 0.9f) return 1;
        return r < 2.4f ? 3 : 2;
    }

    /** A jump of the surprised victim. */
    static float hop(float r) {
        return r >= 0 && r < 0.7f ? (float) Math.sin(r / 0.7f * Math.PI) * 9 : 0;
    }

    // ------------------------------------------------------------------ the scenes

    private static void doorbell(Pix px, Canvas c, float sx, float gy, float r, float t) {
        px.box(c, sx + 2, gy - 44, 30, 44, 0xFFD3A86C); // house wall
        px.box(c, sx + 6, gy - 34, 22, 34, r >= 0.25f ? 0xFF3A2418 : 0xFF8A5A34);
        if (r < 0.25f) {
            px.rect(c, sx + 22, gy - 17, 2, 2, 0xFFFFD23A);
            px.rect(c, sx + 9, gy - 30, 7, 6, 0xFFE9D8A6);
        } else {
            float k = Math.min(1f, (r - 0.25f) * 3);
            px.rect(c, sx + 6, gy - 34, 22 * (1 - k * 0.8f), 34, 0xFF8A5A34); // the door swings open
            person(px, c, sx + 19, gy, 0xFF8EC6F0, 0xFF5A6FA8, 0xFFE6E6E6, hop(r), r < 0.7f, mood(r), t);
            px.rect(c, sx + 16, gy - 33, 7, 3, 0xFFE0504D); // pajama cap with a pompom
            px.circle(c, sx + 24, gy - 31, 2, WHITE);
        }
        px.box(c, sx + 20, gy - 18, 5, 5, ((int) (t * 8)) % 2 == 0 || r >= 0 ? 0xFFFFD23A : 0xFFB0702A);
    }

    private static void whoopee(Pix px, Canvas c, float sx, float gy, float r, float t) {
        px.box(c, sx + 4, gy - 22, 34, 4, 0xFF7A4A26); // bench back
        px.box(c, sx + 4, gy - 10, 34, 4, 0xFFA8693A);
        px.box(c, sx + 8, gy - 6, 3, 6, 0xFF4A3A30);
        px.box(c, sx + 31, gy - 6, 3, 6, 0xFF4A3A30);
        float lift = r >= 0 ? hop(r) * 1.4f : 0;
        if (r < 0 || r >= 0.7f) px.box(c, sx + 13, gy - 14, 16, 4, 0xFF4CAF50); // the whoopee cushion under him
        float py = r >= 0.7f ? gy - 4 : gy - 4;
        person(px, c, sx + 21, py - lift, 0xFFB05A9A, 0xFF4A5A7A, 0xFF6A4A3A, 0, r >= 0 && r < 0.7f, mood(r), t);
        px.rect(c, sx + 17, py - lift - 33, 9, 4, 0xFF3A3A4A); // hat
        if (r >= 0 && r < 1.1f) { // the green puff
            float k = r / 1.1f;
            px.circle(c, sx + 12 - k * 8, gy - 8 - k * 4, 2 + k * 4, 0x99A8E080);
            px.circle(c, sx + 28 + k * 8, gy - 6 - k * 3, 2 + k * 3, 0x99A8E080);
        }
        if (r < 0) px.rect(c, sx + 14, gy - 27, 14, 9, 0xFFF4F4E8); // the newspaper
    }

    private static void spider(Pix px, Canvas c, float sx, float gy, float r, float t) {
        px.box(c, sx + 2, gy - 70, 4, 70, 0xFF6A4A2A); // tree trunk
        px.circle(c, sx + 4, gy - 74, 14, 0xFF3FAE4A);
        px.line(c, sx + 22, gy - 62, sx + 22, gy - 62 + 1, 1, OUT);
        float drop = r < 0 ? 0.5f + 0.5f * (float) Math.sin(t * 3) : r < 0.9f ? 1f : Math.max(0f, 1f - (r - 0.9f));
        float sy = gy - 60 + drop * 26;
        px.line(c, sx + 22, gy - 64, sx + 22, sy, 1, 0xFFE0E0E0);
        px.circle(c, sx + 22, sy + 2, 3.5f, OUT);
        px.circle(c, sx + 22, sy + 2, 2.5f, 0xFF3A2A4A);
        for (int i = -1; i <= 1; i += 2) {
            px.line(c, sx + 22, sy + 2, sx + 22 + i * 6, sy - 1, 1, OUT);
            px.line(c, sx + 22, sy + 2, sx + 22 + i * 6, sy + 5, 1, OUT);
        }
        float vx = sx + 32;
        person(px, c, vx, gy, 0xFFF08AB0, 0xFFF08AB0, 0xFF8A5A2A, hop(r), r >= 0 && r < 0.7f, mood(r), t);
        float hatLift = r >= 0 && r < 1.3f ? r * 22 : (r >= 1.3f ? 0 : 0);
        if (r >= 1.3f || r < 0) px.rect(c, vx - 5, gy - 33, 11, 3, 0xFFFFD23A);
        else if (hatLift > 0) px.rect(c, vx - 5 + r * 6, gy - 33 - hatLift, 11, 3, 0xFFFFD23A); // her hat flies up
    }

    private static void balloon(Pix px, Canvas c, Pranks pr, float sx, float gy, float r, float act, float t) {
        px.circle(c, sx + 30, gy - 8, 9, 0xFF2F8F3A); // hedge
        float vx = sx + 22;
        float wet = r >= 0 ? 1 : 0;
        boolean strings = pr.choiceB && (pr.fired || pr.phase == Pranks.Phase.ACTION);
        person(px, c, vx, gy, 0xFF3FA84A, 0xFF4A6A9A, 0xFF6A4A3A, hop(r), r >= 0 && r < 0.7f, mood(r), t);
        px.rect(c, vx - 8, gy - 29, 16, 2, 0xFFE5C45A); // straw hat
        px.rect(c, vx - 4, gy - 33, 8, 5, 0xFFE5C45A);
        px.rect(c, vx + 6, gy - 12, 7, 5, 0xFF3D8BF0); // the watering can
        if (r < 0 && pr.phase == Pranks.Phase.ACTION) { // the throw: an arc from the left
            float bx = sx - 50 + act * 70, by = gy - 20 - (float) Math.sin(act * Math.PI) * 26 - act * 4;
            if (!pr.choiceB) {
                px.circle(c, bx, by, 3.5f, OUT);
                px.circle(c, bx, by, 2.5f, 0xFF3D8BF0);
            } else {
                for (int i = 0; i < 4; i++) px.line(c, sx - 50, gy - 20, bx - i * 5, by + i * 2, 1, STRING[i]);
            }
        }
        if (strings) { // silly string everywhere
            for (int i = 0; i < 4; i++) {
                px.line(c, vx - 7 + i * 3, gy - 29 + i, vx + 6 - i * 2, gy - 12 + i * 3, 1, STRING[i]);
                px.line(c, vx + 7 - i * 3, gy - 27 + i * 2, vx - 6 + i, gy - 9 + i * 2, 1, STRING[(i + 2) % 4]);
            }
        } else if (wet > 0) { // water falling from the popped balloon, hat dripping
            for (int i = 0; i < 6; i++) {
                float dy = (r * 40 + i * 7) % 24;
                px.rect(c, vx - 8 + i * 3, gy - 30 + dy, 1, 3, 0xFF6EC6FF);
            }
            px.rect(c, vx - 9, gy - 27, 2, 5, 0xFF6EC6FF);
        }
    }

    private static void mime(Pix px, Canvas c, float sx, float gy, float r, float act, float t) {
        px.box(c, sx + 4, gy - 8, 34, 8, STONE); // pedestal
        float vx = sx + 21;
        boolean alive = r >= 0.25f;
        float lift = alive ? hop(r) * 0.7f : 0;
        if (!alive) { // a gray statue
            person(px, c, vx, gy - 8, STONE, STONE, 0xFF7A8088, 0, false, 0, t);
        } else {
            person(px, c, vx, gy - 8 - lift, 0xFF2A2A34, 0xFF2A2A34, 0xFF2A2A34, 0, r < 0.7f, mood(r), t);
            px.rect(c, vx - 5, gy - 8 - lift - 18, 10, 2, WHITE); // the stripes
            px.rect(c, vx - 5, gy - 8 - lift - 14, 10, 2, WHITE);
            px.rect(c, vx - 5, gy - 8 - lift - 10, 10, 2, WHITE);
            px.circle(c, vx - 1, gy - 8 - lift - 33, 5, 0xFFE0504D); // red beret
        }
        if (act > 0) { // silly string flying in, then draped over him
            float k = Math.min(1f, act * 1.6f);
            for (int i = 0; i < 4; i++) {
                float fx = sx - 40 + (vx - (sx - 40)) * k;
                px.line(c, sx - 40, gy - 24, fx, gy - 30 + i * 5 - (float) Math.sin(k * Math.PI) * 14, 1, STRING[i]);
                if (k >= 1) px.line(c, vx - 7, gy - 34 + i * 6, vx + 7, gy - 28 + i * 6, 1, STRING[i]);
            }
        }
    }

    private static void chalk(Pix px, Canvas c, Pranks pr, float sx, float gy, float r, float t) {
        int n = pr.phase == Pranks.Phase.SETUP || pr.phase == Pranks.Phase.APPROACH ? 0 : Math.min(3, pr.taps);
        if (pr.fired) n = Math.max(1, Math.min(3, pr.taps));
        float cy = gy + 14;
        if (n >= 1) { // the monster's body
            px.circle(c, sx + 22, cy, 11, 0xFFFFFFFF);
            px.circle(c, sx + 22, cy, 9, 0xFF7ED957);
        }
        if (n >= 2) { // eyes
            px.circle(c, sx + 18, cy - 3, 3, WHITE);
            px.circle(c, sx + 27, cy - 3, 3, WHITE);
            px.rect(c, sx + 18, cy - 3, 2, 2, OUT);
            px.rect(c, sx + 27, cy - 3, 2, 2, OUT);
        }
        if (n >= 3) { // a big toothy grin
            px.rect(c, sx + 16, cy + 3, 13, 4, OUT);
            for (int i = 0; i < 4; i++) px.rect(c, sx + 17 + i * 3, cy + 3, 2, 2, WHITE);
        }
        for (int i = 0; i < 4; i++) { // the pigeons: pecking, then flying away in a hurry
            float bx = sx + 4 + i * 10;
            if (r < 0) {
                pigeon(px, c, bx, gy - 4 + (((int) (t * 3 + i)) % 2 == 0 ? 0 : 1), false);
            } else if (r < 2.2f) {
                float dir = i % 2 == 0 ? 1 : -1;
                pigeon(px, c, bx + dir * r * 38, gy - 4 - r * (34 + i * 8) + (float) Math.sin(r * 14) * 2, ((int) (t * 12)) % 2 == 0);
                if (r < 1.2f) px.rect(c, bx + dir * r * 38, gy - 10 - r * 20, 1, 2, WHITE); // a loose feather
            }
        }
    }

    static void pigeon(Pix px, Canvas c, float x, float y, boolean wingUp) {
        px.rect(c, x - 1, y - 1, 6, 4, OUT);
        px.rect(c, x, y, 4, 2, 0xFF9AA0B0);
        px.rect(c, x + 3, y - 2, 2, 2, 0xFF6A7088);
        px.rect(c, x + 5, y - 1, 1, 1, 0xFFE5B83A);
        px.rect(c, x + 1, y + (wingUp ? -3 : 1), 3, 2, 0xFF7A8098);
    }

    private static void sprinkler(Pix px, Canvas c, float sx, float gy, float r, float t) {
        px.box(c, sx + 1, gy - 22, 4, 22, 0xFF6A4A2A); // the post with the red switch
        px.box(c, sx - 2, gy - 28, 10, 8, 0xFFB8BEC8);
        px.rect(c, sx + 5, gy - 27 - (r >= 0 ? 0 : 2), 2, 6, 0xFFE0504D);
        px.circle(c, sx + 14, gy - 2, 2, 0xFF6A7088); // two sprinkler heads
        px.circle(c, sx + 38, gy - 2, 2, 0xFF6A7088);
        // the deck chair and the man in sunglasses
        px.box(c, sx + 18, gy - 8, 18, 4, 0xFF4F7FC0);
        px.box(c, sx + 17, gy - 6, 3, 6, 0xFF8A6A3A);
        px.box(c, sx + 34, gy - 6, 3, 6, 0xFF8A6A3A);
        float vx = sx + 27;
        if (r < 0.2f) {
            person(px, c, vx, gy - 6, 0xFFFFD23A, 0xFF4F9FD0, 0xFF3A2A1A, 0, false, 0, t);
            px.rect(c, vx - 4, gy - 29, 8, 2, OUT); // sunglasses
        } else {
            person(px, c, vx, gy - 2, 0xFFFFD23A, 0xFF4F9FD0, 0xFF3A2A1A, hop(r - 0.2f), r < 0.8f, mood(r - 0.2f), t);
        }
        if (r >= 0 && r < 2.6f) { // two water arcs and a little rainbow
            for (int s = 0; s < 2; s++) {
                float ox = sx + (s == 0 ? 14 : 38);
                for (int i = 0; i < 7; i++) {
                    float k = (r * 2 + i / 7f) % 1f;
                    float dir = s == 0 ? 1 : -1;
                    px.rect(c, ox + dir * k * 14, gy - 4 - (float) Math.sin(k * Math.PI) * 24, 1, 2, 0xFF6EC6FF);
                }
            }
            if (r > 0.6f) {
                for (int i = 0; i < 4; i++) px.line(c, sx + 6, gy - 44 + i, sx + 46, gy - 44 + i, 1, STRING[(i + 1) % 4]);
            }
        }
    }

    // ------------------------------------------------------------------ icons

    /** The little picture on a tap button, centered at cx, cy (about 12 pixels). alt is the second choice. */
    static void icon(Pix px, Canvas c, PrankKind k, boolean alt, float cx, float cy) {
        switch (k) {
            case DOORBELL:
                px.rect(c, cx - 4, cy - 4, 8, 7, 0xFFB0702A);
                px.rect(c, cx - 5, cy + 2, 10, 2, 0xFFB0702A);
                px.rect(c, cx - 1, cy + 4, 2, 2, 0xFFB0702A);
                break;
            case WHOOPEE:
                px.box(c, cx - 6, cy - 2, 12, 5, 0xFF4CAF50);
                px.rect(c, cx - 3, cy - 1, 4, 1, 0xFFA8E080);
                break;
            case SPIDER:
                px.line(c, cx, cy - 7, cx, cy - 1, 1, WHITE);
                px.circle(c, cx, cy + 1, 3, OUT);
                for (int i = -1; i <= 1; i += 2) {
                    px.line(c, cx, cy + 1, cx + i * 6, cy - 2, 1, OUT);
                    px.line(c, cx, cy + 1, cx + i * 6, cy + 4, 1, OUT);
                }
                break;
            case BALLOON:
                if (!alt) {
                    px.circle(c, cx, cy - 1, 5, OUT);
                    px.circle(c, cx, cy - 1, 4, 0xFF3D8BF0);
                    px.rect(c, cx - 2, cy - 3, 1, 1, WHITE);
                    px.rect(c, cx, cy + 4, 1, 3, OUT);
                } else {
                    for (int i = 0; i < 4; i++) px.line(c, cx - 6, cy + 4 - i * 2, cx + 6, cy - 4 + i * 2 - 2, 1, STRING[i]);
                }
                break;
            case MIME:
                for (int i = 0; i < 4; i++) px.line(c, cx - 6, cy + 4 - i, cx + 6, cy - 4 + i, 1, STRING[i]);
                break;
            case CHALK:
                px.line(c, cx - 5, cy + 5, cx + 4, cy - 4, 3, OUT);
                px.line(c, cx - 5, cy + 5, cx + 4, cy - 4, 2, WHITE);
                break;
            default: // the switch
                px.box(c, cx - 4, cy - 2, 8, 8, 0xFFB8BEC8);
                px.rect(c, cx - 1, cy - 7, 2, 7, 0xFFE0504D);
                break;
        }
    }

    /** A round bush for the hiding button and for hiding behind: leaves around a center, w wide. */
    static void bush(Pix px, Canvas c, float cx, float bottom, float w, float h, float wiggle) {
        px.oval(c, cx, bottom - h * 0.45f, w / 2 + 1, h * 0.5f + 1, OUT);
        px.oval(c, cx, bottom - h * 0.45f, w / 2, h * 0.5f, 0xFF2F8F3A);
        px.oval(c, cx - w * 0.22f + wiggle, bottom - h * 0.6f, w * 0.22f, h * 0.3f, 0xFF3FAE4A);
        px.oval(c, cx + w * 0.2f - wiggle, bottom - h * 0.4f, w * 0.2f, h * 0.28f, 0xFF4CBF58);
        px.rect(c, cx - w * 0.3f, bottom - h * 0.25f, 2, 2, 0xFFE0504D);
        px.rect(c, cx + w * 0.25f, bottom - h * 0.55f, 2, 2, 0xFFFFD23A);
    }
}
