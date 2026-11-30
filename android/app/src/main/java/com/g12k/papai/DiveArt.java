package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Drawing helpers for the dive: the divers (own sprites, mask, yellow air tank, hose, fins, bubbles), fish, octopus,
 * jellyfish, turtle, chest, clam, starfish, seahorse, bubble rings, whale shark, the sunken ship and the corals.
 */
final class DiveArt {
    static final int YELLOW = 0xFFF5C518, YELLOW_DARK = 0xFFC9980E, GOLD = 0xFFFFD23F, WHITE = 0xFFFFFFFF;
    static final int GLASS = 0xFFBFEFFF, MASK = 0xFF23408E, FIN = 0xFF26303A, FIN_LIGHT = 0xFF3F7FE0;
    static final int WATER_TOP = 0xFF4CC9EC, WATER_MID = 0xFF2A9BD6, WATER_LOW = 0xFF1B6FB5, WATER_DEEP = 0xFF124C8A;
    static final int SAND = 0xFFF0D590, SAND_DARK = 0xFFD2B06A;

    /** Hair like the normal sprites (see the HAIR array in DriveRenderer): papai, mamae, vovo a, vovo b, vovo, tia, pedro, bia. */
    static final int[] HAIR = {0xFF28201C, 0xFFF0CE78, 0xFF1C1A1E, 0xFF54341F, 0xFFECECEC, 0xFF964228, 0xFF6E4628, 0xFF2A2030};
    static final int KID_HAIR = 0xFF7A4A26;
    static final int[] SKIN = {0xFFEAB288, 0xFFF6CCA6, 0xFFE0A07A, 0xFFF6CCA6, 0xFFE0A07A, 0xFFEAB288, 0xFFF6CCA6, 0xFFF6CCA6};
    /** Rash guard colors for the boys and men: papai, vovo, pedro (index by companion). Women use SUIT. */
    static final int[] TOP = {0xFFE5484D, 0, 0, 0, 0xFF1FB5A8, 0, 0xFF8E5CE0, 0};
    static final int[] TRUNKS = {0xFF23408E, 0, 0, 0, 0xFF23408E, 0, 0xFF1F9E5A, 0};
    static final int[] SUIT = {0, 0xFF1FB5A8, 0xFF8E5CE0, 0xFFE8784A, 0, 0xFFF08A2E, 0, 0xFFFF7FB0};
    static final int BOY_TOP = 0xFFFF9F1C, BOY_TRUNKS = 0xFF2F7DE1, BOY_STRIPE = 0xFFFFE066;

    private DiveArt() {
    }

    /** Who (Game.C_*) is a woman or a girl and wears the swimsuit. */
    static boolean woman(int who) {
        return who == Game.C_MAMAE || who == Game.C_VOVO_A || who == Game.C_VOVO_B || who == Game.C_TIA || who == Game.C_BIA;
    }

    /**
     * A diver swimming to the right, centered at cx,cy (about 36 wide). who is a Game.C_* value, or -1 for the boy.
     * lean -1..1 tilts head and feet when swimming up or down, wob is the wobble time left.
     */
    static void diver(Canvas c, Pix px, float cx, float cy, int who, float time, float lean, float wob) {
        boolean boy = who < 0;
        boolean girl = !boy && woman(who);
        int skin = boy ? 0xFFF6CCA6 : SKIN[who];
        int skinDark = shade(skin);
        int hair = boy ? KID_HAIR : HAIR[who];
        int top = boy ? BOY_TOP : TOP[who];
        int trunks = boy ? BOY_TRUNKS : TRUNKS[who];
        int suit = boy ? 0 : SUIT[who];
        int finColor = boy ? 0xFFFF6B3D : girl ? FIN_LIGHT : 0xFF2FAF5E;
        cy += wob > 0 ? (float) Math.sin(time * 40) * 1.5f : 0;
        float kick = (float) Math.sin(time * 8) * 1.8f;
        float hy = -lean * 2f, ly = lean * 2.5f;

        // far leg and fin, near leg and fin
        leg(c, px, cx, cy + ly - kick * 0.6f + 1, skinDark, FIN, finColor, true);
        // the air tank on the back, with the valve
        px.roundBox(c, cx - 6, cy - 9, 12, 6, 2.5f, YELLOW);
        px.rect(c, cx - 5, cy - 8, 10, 1, 0xFFFFEB80);
        px.rect(c, cx - 1, cy - 9, 1, 6, YELLOW_DARK);
        px.rect(c, cx + 3, cy - 9, 1, 6, YELLOW_DARK);
        px.box(c, cx + 6, cy - 8, 2, 3, 0xFF9AA5B1);
        px.box(c, cx + 3, cy - 12, 3, 2, 0xFF9AA5B1);
        // trunks or swimsuit
        if (girl) {
            px.box(c, cx - 10, cy - 3, 17, 7, suit);
            px.rect(c, cx - 10, cy - 2, 17, 1, lighter(suit));
            if (who == Game.C_BIA) star(c, px, cx - 1, cy, GOLD);
        } else {
            px.box(c, cx - 10, cy - 3, 8, 7, trunks);
            px.box(c, cx - 4, cy - 3, 12, 7, top);
            px.rect(c, cx - 3, cy - 2, 10, 1, lighter(top));
            px.rect(c, cx - 2, cy + 1, 8, 1, boy ? BOY_STRIPE : WHITE);
        }
        leg(c, px, cx, cy + ly + kick * 0.6f + 2, skin, Pix.OUTLINE, finColor, false);
        // hair behind the head, a ponytail for women and girls
        float hx = cx + 10, hyy = cy - 1 + hy;
        if (girl) {
            float sway = (float) Math.sin(time * 6) * 1.5f;
            px.poly(c, hair, hx - 3, hyy - 3, hx - 9, hyy - 1 + sway, hx - 8, hyy + 3 + sway, hx - 3, hyy + 1);
        }
        px.ball(c, hx, hyy, 3.8f, skin);
        px.rect(c, hx - 3.5f, hyy - 3.8f, 5, 3, hair);
        px.rect(c, hx - 3.8f, hyy - 1, 2, 3, hair);
        // the mask: dark frame, glass, shine and the strap over the hair
        px.rect(c, hx - 3.5f, hyy - 2, 8, 1, MASK);
        px.box(c, hx + 1, hyy - 3, 5, 5, MASK);
        px.rect(c, hx + 2, hyy - 2, 3, 3, GLASS);
        px.rect(c, hx + 2, hyy - 2, 1, 1, WHITE);
        px.rect(c, hx + 6, hyy - 1, 1, 1, skin);
        // the mouthpiece and the hose to the tank
        px.rect(c, hx + 4, hyy + 1, 3, 2, 0xFF3C434B);
        px.line(c, hx + 5, hyy + 2, cx + 5, cy - 10, 1, 0xFF3C434B);
        px.line(c, hx + 4, hyy + 2, cx + 4, cy - 9, 1, 0xFF5F6A75);
        // the near arm reaching forward, with a short sleeve for the rash guard
        if (girl) {
            px.rect(c, cx + 2, cy - 0.5f, 5, 4, suit);
            px.rect(c, cx + 7, cy, 4, 3, skin);
        } else {
            px.rect(c, cx + 2, cy - 0.5f, 5, 4, top);
            px.rect(c, cx + 7, cy, 4, 3, skin);
        }
        px.rect(c, cx + 10, cy, 2, 3, skin);
    }

    private static void leg(Canvas c, Pix px, float cx, float ly, int skin, int outline, int fin, boolean far) {
        float ex = cx - 10;
        px.rect(c, ex - 6, ly - 1, 7, 3.5f, outline == Pix.OUTLINE ? Pix.OUTLINE : skin);
        px.rect(c, ex - 6, ly - 0.5f, 7, 2.5f, skin);
        float fx = ex - 6;
        px.poly(c, outline, fx + 1, ly - 1, fx - 8, ly - 5, fx - 8, ly + 6, fx + 1, ly + 3);
        px.poly(c, far ? shade(fin) : fin, fx, ly, fx - 7, ly - 3.5f, fx - 7, ly + 4.5f, fx, ly + 2);
    }

    /** A small plus shaped star. */
    private static void star(Canvas c, Pix px, float cx, float cy, int color) {
        px.rect(c, cx - 1, cy - 2, 3, 1, color);
        px.rect(c, cx - 2, cy - 1, 5, 2, color);
        px.rect(c, cx - 1, cy + 1, 3, 1, color);
    }

    static int shade(int color) {
        int r = (color >> 16 & 255) * 4 / 5, g = (color >> 8 & 255) * 4 / 5, b = (color & 255) * 4 / 5;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static int lighter(int color) {
        int r = Math.min(255, (color >> 16 & 255) + 50), g = Math.min(255, (color >> 8 & 255) + 50), b = Math.min(255, (color & 255) + 50);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Bubbles rising from the mouth at mx,my: a pure function of time. */
    static void mouthBubbles(Canvas c, Pix px, float mx, float my, float time, float seed) {
        for (int i = 0; i < 4; i++) {
            float ph = ((time * 0.8f + i * 0.25f + seed) % 1f + 1f) % 1f;
            float bx = mx + (float) Math.sin(ph * 9 + i + seed) * 2.5f + ph * 3;
            float by = my - ph * 26;
            float r = 0.8f + ph * 1.2f + (i % 2) * 0.4f;
            px.circle(c, bx, by, r + 0.7f, 0x99FFFFFF);
            px.circle(c, bx, by, r, 0xCCBFEFFF);
        }
    }

    // water, light and the sea floor

    static void water(Canvas c, Pix px, int w, float time) {
        px.rect(c, 0, 0, w, 40, WATER_TOP);
        px.rect(c, 0, 40, w, 40, WATER_MID);
        px.rect(c, 0, 80, w, 50, WATER_LOW);
        px.rect(c, 0, 130, w, 50, WATER_DEEP);
        // soft light rays from the surface
        for (int i = 0; i < 5; i++) {
            float rx = ((i * 83 + time * 5) % (w + 60)) - 30;
            px.poly(c, 0x22FFFFFF, rx, 0, rx + 12, 0, rx + 34, 150, rx + 8, 150);
        }
    }

    /** The sand with a few shells, scrolling with the world. */
    static void sand(Canvas c, Pix px, int w, float cam) {
        for (int sx = 0; sx < w + 4; sx += 2) {
            float fy = DiveStage.floorY(sx + cam);
            px.rect(c, sx, fy, 2, 181 - fy, SAND);
            px.rect(c, sx, fy, 2, 1, SAND_DARK);
        }
        for (int sx = -((int) cam % 24); sx < w; sx += 24) {
            float fy = DiveStage.floorY(sx + cam);
            px.rect(c, sx + 5, fy + 8 + ((sx + (int) cam) / 24 % 3 + 3) % 3 * 4, 3, 1, SAND_DARK);
        }
    }

    /** Decoration on the sand at world x: coral, kelp, anemone, picked by a hash of the cell. */
    static void reef(Canvas c, Pix px, float sx, float fy, int cell) {
        int h = cell * 2654435 + 12345;
        int kind = ((h >>> 8) & 255) % 5;
        int hue = ((h >>> 16) & 255) % 4;
        int[] cols = {0xFFFF6B8B, 0xFFFF9F43, 0xFFB26AE8, 0xFFFF5A5A};
        int col = cols[hue];
        if (kind == 0) {
            // branching coral
            px.rect(c, sx, fy - 12, 2, 12, col);
            px.rect(c, sx - 4, fy - 9, 2, 5, col);
            px.rect(c, sx - 4, fy - 9, 5, 2, col);
            px.rect(c, sx + 5, fy - 14, 2, 8, col);
            px.rect(c, sx, fy - 8, 7, 2, col);
            px.rect(c, sx - 1, fy - 14, 4, 2, lighter(col));
        } else if (kind == 1) {
            // brain coral dome
            px.oval(c, sx + 4, fy - 2, 8, 6, col);
            px.rect(c, sx - 1, fy - 5, 9, 1, shade(col));
            px.rect(c, sx + 1, fy - 3, 7, 1, shade(col));
        } else if (kind == 2) {
            // kelp
            float t = (float) cell;
            for (int i = 0; i < 12; i += 2) px.rect(c, sx + (float) Math.sin(t + i * 0.5f) * 2, fy - i - 2, 2, 3, 0xFF2FAF5E);
        } else if (kind == 3) {
            // fan coral
            px.poly(c, col, sx + 4, fy, sx - 3, fy - 12, sx + 11, fy - 12);
            px.rect(c, sx + 3, fy - 10, 1, 10, shade(col));
        } else {
            // rocks
            px.oval(c, sx + 5, fy - 2, 7, 4, 0xFF8A94A8);
            px.oval(c, sx + 9, fy - 4, 4, 3, 0xFFA7B0C2);
        }
    }

    // creatures

    static void fish(Canvas c, Pix px, float cx, float cy, int dir, float time, int body, float seed) {
        float wag = (float) Math.sin(time * 9 + seed) * 1.5f;
        px.oval(c, cx, cy, 4.5f, 2.8f, Pix.OUTLINE);
        px.oval(c, cx, cy, 4, 2.3f, body);
        px.poly(c, body, cx - dir * 3, cy, cx - dir * 7, cy - 3 + wag, cx - dir * 7, cy + 3 + wag);
        px.rect(c, cx - dir * 0.5f, cy - 2, 1, 4, WHITE);
        px.rect(c, cx + dir * 2.5f - 0.5f, cy - 1, 1, 1, Pix.OUTLINE);
    }

    static final int[] FISH_COLORS = {0xFFFF9F43, 0xFFFFE066, 0xFFFF6B8B, 0xFF7CE0A0, 0xFFB78CF2};

    static void octopus(Canvas c, Pix px, float cx, float cy, float time, boolean inked) {
        int col = 0xFFB05AD0, dark = 0xFF8A3FAE;
        for (int i = 0; i < 5; i++) {
            float tx = cx - 8 + i * 4;
            float sw = (float) Math.sin(time * 5 + i * 1.3f) * 2;
            px.rect(c, tx, cy + 2, 3, 5, col);
            px.rect(c, tx + sw, cy + 7, 3, 4, col);
            px.rect(c, tx + sw * 1.5f, cy + 11, 3, 2, dark);
        }
        px.ball(c, cx, cy - 2, 8, col);
        px.rect(c, cx - 5, cy - 8, 4, 1, 0xFFD58CEA);
        px.ball(c, cx - 3, cy - 2, 2.3f, WHITE);
        px.ball(c, cx + 3, cy - 2, 2.3f, WHITE);
        px.rect(c, cx - 3, cy - 2, 2, 2, Pix.OUTLINE);
        px.rect(c, cx + 3, cy - 2, 2, 2, Pix.OUTLINE);
        if (inked) px.rect(c, cx - 2, cy + 2, 5, 3, Pix.OUTLINE);
        else px.rect(c, cx - 2, cy + 2, 5, 1, Pix.OUTLINE);
    }

    /** The ink cloud behind an octopus that squirted, t seconds after. */
    static void ink(Canvas c, Pix px, float cx, float cy, float t) {
        float r = 4 + t * 18;
        int a = Math.max(0, (int) (0xCC * (1 - t / 1.4f)));
        int col = a << 24 | 0x1A1038;
        px.circle(c, cx + t * 10, cy, r, col);
        px.circle(c, cx + t * 14 + 6, cy - 4, r * 0.7f, col);
        px.circle(c, cx + t * 8 - 6, cy + 4, r * 0.6f, col);
    }

    static void jelly(Canvas c, Pix px, float cx, float cy, float time, float seed) {
        float pulse = (float) Math.sin(time * 3 + seed) * 1.2f;
        for (int i = 0; i < 4; i++) {
            float tx = cx - 5 + i * 3.4f;
            float sw = (float) Math.sin(time * 4 + i + seed) * 1.5f;
            px.rect(c, tx + sw, cy + 3, 1, 5, 0xFFFFB0E8);
            px.rect(c, tx - sw, cy + 8, 1, 4, 0xFFFFB0E8);
        }
        px.oval(c, cx, cy, 8, 6 + pulse, Pix.OUTLINE);
        px.oval(c, cx, cy, 7, 5 + pulse, 0xFFFF8FD8);
        px.rect(c, cx - 8, cy, 16, 3, Pix.OUTLINE);
        px.rect(c, cx - 7, cy, 14, 2, 0xFFFF6FC8);
        px.oval(c, cx - 2, cy - 2, 3, 1.5f, 0xFFFFD0F0);
        px.rect(c, cx - 3, cy - 1, 1, 1, Pix.OUTLINE);
        px.rect(c, cx + 2, cy - 1, 1, 1, Pix.OUTLINE);
    }

    /** A big gentle sea turtle facing right: about 40 wide. */
    static void turtle(Canvas c, Pix px, float cx, float cy, float time) {
        float flap = (float) Math.sin(time * 4) * 3;
        // back flipper, front flipper
        px.poly(c, 0xFF8FD35A, cx - 8, cy + 2, cx - 17, cy + 8 - flap, cx - 11, cy + 9 - flap, cx - 3, cy + 4);
        px.oval(c, cx, cy, 15, 9, Pix.OUTLINE);
        px.oval(c, cx, cy, 14, 8, 0xFF3E9E4E);
        px.oval(c, cx, cy - 2, 12, 5, 0xFF56C068);
        px.rect(c, cx - 8, cy - 1, 16, 1, 0xFF2A7A38);
        px.rect(c, cx - 3, cy - 6, 1, 10, 0xFF2A7A38);
        px.rect(c, cx + 4, cy - 6, 1, 10, 0xFF2A7A38);
        px.poly(c, 0xFFA8E060, cx + 3, cy + 3, cx + 13, cy + 9 + flap, cx + 8, cy + 10 + flap, cx - 1, cy + 5);
        px.box(c, cx + 13, cy - 3, 7, 6, 0xFF9AD35A);
        px.rect(c, cx + 17, cy - 2, 1, 1, Pix.OUTLINE);
        px.rect(c, cx + 16, cy + 1, 3, 1, Pix.OUTLINE);
        px.rect(c, cx - 16, cy - 1, 3, 2, 0xFF8FD35A);
    }

    static void chest(Canvas c, Pix px, float cx, float bottom, float openT, float time) {
        float open = Math.min(1, openT * 3);
        px.box(c, cx - 9, bottom - 8, 18, 8, 0xFFB5702E);
        px.rect(c, cx - 8, bottom - 7, 16, 1, 0xFFD99A4E);
        px.rect(c, cx - 3, bottom - 8, 2, 8, GOLD);
        px.rect(c, cx + 3, bottom - 8, 2, 8, GOLD);
        px.rect(c, cx - 9, bottom - 5, 18, 1, 0xFF7A4A22);
        if (open <= 0) {
            px.box(c, cx - 9, bottom - 13, 18, 5, 0xFFC98A4A);
            px.rect(c, cx - 3, bottom - 13, 2, 5, GOLD);
            px.rect(c, cx + 3, bottom - 13, 2, 5, GOLD);
            px.box(c, cx - 1, bottom - 10, 3, 3, GOLD);
        } else {
            px.rect(c, cx - 8, bottom - 11, 16, 4, 0xFFFFE680);
            for (int i = 0; i < 4; i++) px.ball(c, cx - 6 + i * 4, bottom - 10 - (i % 2), 1.8f, GOLD);
            px.box(c, cx - 9, bottom - 20 + open * 2, 18, 4, 0xFFC98A4A);
            px.sparkle(c, cx, bottom - 12, Math.min(1, openT / 1.2f));
        }
    }

    static void clam(Canvas c, Pix px, float cx, float bottom, boolean open, boolean pearl, float time) {
        int shell = 0xFFF2A0C0, dark = 0xFFC8688E;
        px.oval(c, cx, bottom - 3, 7, 3.5f, Pix.OUTLINE);
        px.oval(c, cx, bottom - 3, 6, 2.8f, shell);
        if (open) {
            px.poly(c, Pix.OUTLINE, cx - 7, bottom - 4, cx + 7, bottom - 4, cx + 5, bottom - 11, cx - 5, bottom - 11);
            px.poly(c, shell, cx - 6, bottom - 4.5f, cx + 6, bottom - 4.5f, cx + 4, bottom - 10, cx - 4, bottom - 10);
            px.rect(c, cx - 3, bottom - 9, 1, 4, dark);
            px.rect(c, cx + 2, bottom - 9, 1, 4, dark);
            if (pearl) {
                px.ball(c, cx, bottom - 5, 2.2f, WHITE);
                px.rect(c, cx - 1, bottom - 6, 1, 1, 0xFFBFEFFF);
            }
        } else {
            px.rect(c, cx - 4, bottom - 5, 1, 3, dark);
            px.rect(c, cx, bottom - 5, 1, 3, dark);
            px.rect(c, cx + 4, bottom - 5, 1, 3, dark);
        }
    }

    static void starfish(Canvas c, Pix px, float cx, float cy) {
        float[] pts = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float r = i % 2 == 0 ? 6.5f : 2.8f;
            pts[i * 2] = cx + (float) Math.cos(a) * r;
            pts[i * 2 + 1] = cy + (float) Math.sin(a) * r;
        }
        float[] o = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float r = i % 2 == 0 ? 8f : 3.8f;
            o[i * 2] = cx + (float) Math.cos(a) * r;
            o[i * 2 + 1] = cy + (float) Math.sin(a) * r;
        }
        px.poly(c, Pix.OUTLINE, o);
        px.poly(c, 0xFFFF8A3D, pts);
        px.rect(c, cx - 1, cy - 1, 2, 2, 0xFFFFC080);
    }

    static void seahorse(Canvas c, Pix px, float cx, float cy, float time) {
        float sw = (float) Math.sin(time * 4) * 1;
        int col = 0xFFFFC23D, dark = 0xFFE08A1E;
        px.box(c, cx - 2, cy - 8, 5, 5, col);
        px.rect(c, cx + 3, cy - 6, 4, 2, col);
        px.rect(c, cx - 1, cy - 7, 1, 1, Pix.OUTLINE);
        px.box(c, cx - 2, cy - 3, 5, 6, col);
        px.rect(c, cx - 2, cy - 1, 5, 1, dark);
        px.rect(c, cx - 2, cy + 3, 4, 3, col);
        px.rect(c, cx - 4 + sw, cy + 5, 3, 3, col);
        px.rect(c, cx - 5 + sw, cy + 6, 2, 2, dark);
        px.rect(c, cx - 4, cy - 4, 2, 5, 0xFFFF7A5A);
        px.rect(c, cx - 3, cy - 9, 3, 1, 0xFFFF7A5A);
    }

    /** An air bubble ring with a coin in it. */
    static void ring(Canvas c, Pix px, float cx, float cy, float time, float seed) {
        float p = (float) Math.sin(time * 5 + seed) * 0.6f;
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + time * 0.5f;
            px.circle(c, cx + (float) Math.cos(a) * (8 + p), cy + (float) Math.sin(a) * (8 + p), 1.6f, 0xCCFFFFFF);
        }
        px.circle(c, cx, cy, 6, 0x33FFFFFF);
        px.sprite(c, px.coin, cx - 3, cy - 3, 1);
    }

    /** A whale shark seen far away, facing left: about 100 wide. */
    static void whaleShark(Canvas c, Pix px, float cx, float cy, float time) {
        int body = 0xFF3C74A8, belly = 0xFF9CC4DC, spot = 0xFFD8EEF8;
        float sw = (float) Math.sin(time * 1.5f) * 3;
        px.poly(c, body, cx + 40, cy, cx + 58 + sw, cy - 16, cx + 52 + sw, cy - 2, cx + 60 + sw, cy + 12, cx + 38, cy + 4);
        px.oval(c, cx, cy, 46, 11, body);
        px.oval(c, cx - 4, cy + 4, 38, 6, belly);
        px.poly(c, body, cx - 4, cy - 8, cx + 8, cy - 8, cx + 2, cy - 22);
        px.poly(c, body, cx - 12, cy + 8, cx + 4, cy + 8, cx - 8, cy + 18);
        px.rect(c, cx - 44, cy - 2, 6, 2, Pix.OUTLINE);
        px.rect(c, cx - 36, cy - 4, 2, 2, 0xFF1A1A2E);
        for (int i = 0; i < 12; i++) {
            px.rect(c, cx - 30 + (i % 6) * 12 + (i / 6) * 5, cy - 7 + (i / 6) * 6 + (i % 3), 2, 2, spot);
        }
    }

    /** A sunken ship tilted on the sand, about 80 wide and 50 high. sx is the middle, fy the sand. */
    static void ship(Canvas c, Pix px, float sx, float fy) {
        int wood = 0xFF8A5A2E, dark = 0xFF5E3A1A, light = 0xFFB07A44;
        // masts
        px.rect(c, sx - 12, fy - 52, 3, 36, dark);
        px.rect(c, sx + 14, fy - 40, 3, 26, dark);
        px.poly(c, 0xFFE8DEC8, sx - 9, fy - 50, sx + 10, fy - 44, sx + 4, fy - 30, sx - 9, fy - 28);
        px.rect(c, sx - 6, fy - 44, 8, 1, 0xFFC8B898);
        px.poly(c, 0xFFD9CDB0, sx + 17, fy - 38, sx + 28, fy - 30, sx + 17, fy - 22);
        px.rect(c, sx - 10, fy - 54, 6, 3, 0xFF22262E);
        // hull
        px.poly(c, Pix.OUTLINE, sx - 42, fy - 24, sx + 44, fy - 18, sx + 30, fy + 2, sx - 30, fy + 3);
        px.poly(c, wood, sx - 40, fy - 22, sx + 42, fy - 17, sx + 29, fy, sx - 29, fy + 1);
        px.poly(c, light, sx - 40, fy - 22, sx + 42, fy - 17, sx + 41, fy - 14, sx - 39, fy - 18);
        for (int i = 0; i < 4; i++) {
            px.ball(c, sx - 24 + i * 15, fy - 11 + i * 0.6f, 2.4f, 0xFF7ED0F0);
            px.rect(c, sx - 25 + i * 15, fy - 12 + i * 0.6f, 1, 1, WHITE);
        }
        px.rect(c, sx - 38, fy - 8, 72, 1, dark);
        // a hole in the planks
        px.rect(c, sx + 8, fy - 20, 6, 3, 0xFF16222E);
    }

    /** A pointing arrow for the controls: up (dir -1) or down (dir 1). */
    static void arrow(Canvas c, Pix px, float cx, float cy, int dir, int color) {
        px.poly(c, Pix.OUTLINE, cx - 9, cy - dir * 3, cx + 9, cy - dir * 3, cx, cy + dir * 9);
        px.poly(c, color, cx - 7, cy - dir * 3 + dir * 1, cx + 7, cy - dir * 3 + dir * 1, cx, cy + dir * 7);
    }
}
