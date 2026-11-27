package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Draws the picture of every word of the language bonus with Pix shapes. A picture lives in a box of about 44x44 units
 * around its center; k scales it (1 for a card, about 1.5 for the learn screen). Colors are paint splats.
 */
final class WordArt {
    private static final int SKIN = 0xFFF6CCA6, SKIN_DARK = 0xFFD9A070, WHITE = 0xFFFFFFFF, DARK = Pix.OUTLINE;

    private WordArt() {
    }

    /** A drawing frame: shapes are given around the center in units and scaled by k. */
    private static final class F {
        final Canvas c;
        final Pix px;
        final float cx, cy, k;

        F(Canvas c, Pix px, float cx, float cy, float k) {
            this.c = c;
            this.px = px;
            this.cx = cx;
            this.cy = cy;
            this.k = k;
        }

        float x(float v) {
            return cx + v * k;
        }

        float y(float v) {
            return cy + v * k;
        }

        void rect(float x, float y, float w, float h, int col) {
            px.rect(c, x(x), y(y), w * k, h * k, col);
        }

        void box(float x, float y, float w, float h, int col) {
            px.box(c, x(x), y(y), w * k, h * k, col);
        }

        void round(float x, float y, float w, float h, float r, int col) {
            px.roundBox(c, x(x), y(y), w * k, h * k, r * k, col);
        }

        void ball(float x, float y, float r, int col) {
            px.ball(c, x(x), y(y), r * k, col);
        }

        void circle(float x, float y, float r, int col) {
            px.circle(c, x(x), y(y), r * k, col);
        }

        void oval(float x, float y, float rx, float ry, int col) {
            px.oval(c, x(x), y(y), rx * k, ry * k, Pix.OUTLINE);
            px.oval(c, x(x), y(y), Math.max(0.5f, rx * k - 1), Math.max(0.5f, ry * k - 1), col);
        }

        void line(float x1, float y1, float x2, float y2, float w, int col) {
            px.line(c, x(x1), y(y1), x(x2), y(y2), Math.max(1, w * k), col);
        }

        void poly(int col, float... p) {
            float[] q = new float[p.length];
            for (int i = 0; i < p.length; i += 2) {
                q[i] = x(p[i]);
                q[i + 1] = y(p[i + 1]);
            }
            px.poly(c, col, q);
        }

        /** Polygon with a dark outline: the same shape a bit bigger under it. */
        void polyBox(int col, float... p) {
            float[] big = new float[p.length];
            for (int i = 0; i < p.length; i += 2) {
                big[i] = p[i] + Math.signum(p[i]) * 1f / k;
                big[i + 1] = p[i + 1] + Math.signum(p[i + 1]) * 1f / k;
            }
            poly(DARK, big);
            poly(col, p);
        }

        /** A sprite centered at x,y with a whole number scale: base is the scale at k = 1. */
        void sprite(Bitmap b, float x, float y, float base) {
            int s = Math.max(1, Math.round(base * k));
            px.sprite(c, b, x(x) - b.getWidth() * s / 2f, y(y) - b.getHeight() * s / 2f, s);
        }
    }

    /** The main color of a color picture ("c_red"...), also used by the balloons. */
    static int colorOf(String pic) {
        switch (pic) {
            case "c_red": return 0xFFE53935;
            case "c_blue": return 0xFF2F80ED;
            case "c_yellow": return 0xFFFFD60A;
            case "c_green": return 0xFF3CB44B;
            case "c_orange": return 0xFFFF8C1A;
            case "c_purple": return 0xFF8E4FD6;
            case "c_pink": return 0xFFFF7AB6;
            case "c_black": return 0xFF3A3A44;
            case "c_white": return 0xFFFFFFFF;
            default: return 0xFFCCCCCC;
        }
    }

    /** Draws the picture with id pic centered at cx, cy. t is a time in seconds for little animations. */
    static void draw(Canvas c, Pix px, String pic, float cx, float cy, float k, float t) {
        F f = new F(c, px, cx, cy, k);
        switch (pic) {
            case "dog":
                f.sprite(((int) (t * 3)) % 2 == 0 ? px.dog0 : px.dog1, 0, 0, 2);
                break;
            case "cat":
                f.sprite(((int) (t * 3)) % 2 == 0 ? px.cat0 : px.cat1, 0, 0, 3);
                break;
            case "bird":
                f.poly(DARK, -18, 10, -6, 4, -6, 12);
                f.poly(0xFF2F80ED, -17, 10, -7, 5, -7, 11);
                f.ball(0, 4, 10, 0xFF4DA3FF);
                f.ball(8, -6, 7, 0xFF4DA3FF);
                f.poly(DARK, 13, -9, 21, -5, 13, -3);
                f.poly(0xFFFF9F1C, 14, -8, 19, -5, 14, -4);
                f.circle(9, -8, 1.6f, WHITE);
                f.circle(9.5f, -8, 0.8f, DARK);
                f.oval(-2, 5, 6, 4, 0xFF2F80ED);
                f.line(-2, 13, -2, 19, 1, 0xFFFF9F1C);
                f.line(3, 13, 3, 19, 1, 0xFFFF9F1C);
                break;
            case "fish":
                f.polyBox(0xFFFF8C1A, -10, 0, -22, -10, -22, 10);
                f.oval(2, 0, 14, 9, 0xFFFF8C1A);
                f.poly(0xFFFFD60A, -2, -7, 4, -14, 10, -6);
                f.circle(9, -2, 2.4f, WHITE);
                f.circle(9.6f, -2, 1.2f, DARK);
                f.rect(14, 3, 3, 1, DARK);
                f.ball(18, -16, 2, 0xFFBFE6FF);
                f.ball(14, -20, 1.5f, 0xFFBFE6FF);
                break;
            case "cow":
                f.line(-14, 8, -14, 18, 3, DARK);
                f.line(-6, 8, -6, 18, 3, DARK);
                f.line(6, 8, 6, 18, 3, DARK);
                f.line(14, 8, 14, 18, 3, DARK);
                f.box(-18, -8, 34, 18, WHITE);
                f.rect(-12, -6, 7, 6, DARK);
                f.rect(2, -2, 8, 7, DARK);
                f.box(-24, -12, 12, 14, WHITE);
                f.rect(-24, -3, 12, 5, 0xFFFFB6C1);
                f.rect(-21, -1, 2, 2, DARK);
                f.rect(-16, -1, 2, 2, DARK);
                f.rect(-22, -8, 2, 2, DARK);
                f.rect(-26, -15, 3, 4, 0xFFFFD60A);
                f.rect(-14, -15, 3, 4, 0xFFFFD60A);
                f.rect(16, -6, 3, 8, DARK);
                break;
            case "horse":
                f.line(-14, 8, -14, 19, 3, DARK);
                f.line(-6, 8, -6, 19, 3, DARK);
                f.line(8, 8, 8, 19, 3, DARK);
                f.line(15, 8, 15, 19, 3, DARK);
                f.box(-17, -8, 36, 17, 0xFFA0642D);
                f.poly(DARK, 12, -9, 20, -9, 24, -22, 16, -22);
                f.poly(0xFFA0642D, 13, -9, 19, -9, 23, -21, 17, -21);
                f.box(17, -24, 11, 8, 0xFFA0642D);
                f.rect(14, -22, 4, 10, 0xFF4A2A10);
                f.rect(24, -22, 2, 2, DARK);
                f.rect(-22, -6, 5, 14, 0xFF4A2A10);
                break;
            case "duck":
                f.oval(0, 15, 20, 5, 0xFF4DA3FF);
                f.ball(-2, 4, 12, 0xFFFFD60A);
                f.ball(8, -9, 8, 0xFFFFD60A);
                f.poly(DARK, 14, -10, 23, -8, 14, -4);
                f.poly(0xFFFF8C1A, 15, -9, 21, -8, 15, -5);
                f.circle(10, -11, 1.6f, DARK);
                f.oval(-6, 4, 6, 4, 0xFFE6B800);
                break;
            case "pig":
                f.poly(DARK, -16, -10, -8, -17, -6, -8);
                f.poly(0xFFFF9EB5, -15, -10, -9, -15, -8, -9);
                f.poly(DARK, 16, -10, 8, -17, 6, -8);
                f.poly(0xFFFF9EB5, 15, -10, 9, -15, 8, -9);
                f.ball(0, 0, 17, 0xFFFFA8C0);
                f.oval(0, 4, 8, 6, 0xFFFF7A9C);
                f.rect(-4, 3, 2, 4, DARK);
                f.rect(2, 3, 2, 4, DARK);
                f.circle(-8, -5, 2, DARK);
                f.circle(8, -5, 2, DARK);
                break;
            case "apple":
                f.sprite(px.fruit[0], 0, 0, 3);
                break;
            case "banana":
                f.sprite(px.fruit[1], 0, 0, 3);
                break;
            case "orange":
                f.sprite(px.fruit[2], 0, 0, 3);
                break;
            case "strawberry":
                f.sprite(px.fruit[3], 0, 0, 3);
                break;
            case "milk":
                f.polyBox(0xFF2F80ED, -11, -8, 0, -20, 11, -8);
                f.box(-11, -8, 22, 28, WHITE);
                f.rect(-11, -2, 22, 10, 0xFF2F80ED);
                f.ball(0, 3, 3, WHITE);
                break;
            case "bread":
                f.round(-20, -9, 40, 22, 9, 0xFFD9923A);
                f.line(-9, -6, -4, 8, 2, 0xFFA8641C);
                f.line(1, -6, 6, 8, 2, 0xFFA8641C);
                f.line(11, -6, 15, 8, 2, 0xFFA8641C);
                break;
            case "water":
                f.polyBox(0xFF4DA3FF, 0, -20, -11, 2, 11, 2);
                f.ball(0, 6, 11, 0xFF4DA3FF);
                f.circle(-4, 4, 3, 0xFFBFE6FF);
                break;
            case "c_red":
            case "c_blue":
            case "c_yellow":
            case "c_green":
            case "c_orange":
            case "c_purple":
            case "c_pink":
            case "c_black":
            case "c_white": {
                int col = colorOf(pic);
                f.ball(0, 0, 14, col);
                f.ball(-13, -9, 6, col);
                f.ball(14, -7, 5, col);
                f.ball(10, 12, 6, col);
                f.ball(-10, 12, 4, col);
                f.circle(0, 0, 14, col);
                f.circle(-4, -5, 4, shade(col));
                f.ball(18, 16, 2.5f, col);
                break;
            }
            case "n1":
            case "n2":
            case "n3":
            case "n4":
            case "n5":
                apples(f, pic.charAt(1) - '0', 0);
                break;
            case "hand":
                hand(f, 0, 2, 1.3f);
                break;
            case "foot":
                f.oval(0, 6, 9, 14, SKIN);
                f.oval(-1, -6, 7, 7, SKIN);
                for (int i = 0; i < 5; i++) f.ball(-8 + i * 4.5f, -13 + Math.abs(i - 1) * 1.2f, 2.8f - i * 0.2f, SKIN);
                f.circle(-4, 15, 3, SKIN_DARK);
                break;
            case "nose":
                f.ball(0, 0, 20, SKIN);
                f.circle(-8, -8, 2, DARK);
                f.circle(8, -8, 2, DARK);
                f.ball(0, 2, 7, 0xFFFF8FA0);
                f.circle(-3, 5, 1.4f, DARK);
                f.circle(3, 5, 1.4f, DARK);
                f.rect(-6, 14, 12, 2, 0xFFC0504D);
                break;
            case "eyes":
                f.oval(-11, 0, 10, 12, WHITE);
                f.oval(11, 0, 10, 12, WHITE);
                f.circle(-9, 1, 5, 0xFF3A8FD6);
                f.circle(13, 1, 5, 0xFF3A8FD6);
                f.circle(-9, 1, 2.5f, DARK);
                f.circle(13, 1, 2.5f, DARK);
                f.rect(-18, -16, 14, 2, DARK);
                f.rect(4, -16, 14, 2, DARK);
                break;
            case "mouth":
                f.oval(0, 0, 18, 11, 0xFFE0606A);
                f.rect(-12, -7, 24, 5, WHITE);
                f.oval(0, 6, 9, 4, 0xFFF08A96);
                break;
            case "ear":
                f.ball(-6, 0, 20, SKIN);
                f.oval(10, 0, 9, 15, SKIN);
                f.oval(10, 0, 4.5f, 9, SKIN_DARK);
                f.ball(10, 15, 3.5f, SKIN);
                break;
            case "car":
                f.round(-20, -2, 40, 13, 4, 0xFFE53935);
                f.round(-10, -12, 21, 11, 4, 0xFFE53935);
                f.rect(-7, -10, 7, 7, 0xFFBFE6FF);
                f.rect(2, -10, 7, 7, 0xFFBFE6FF);
                f.ball(-11, 11, 5, DARK);
                f.ball(11, 11, 5, DARK);
                f.circle(-11, 11, 2, 0xFFCCCCCC);
                f.circle(11, 11, 2, 0xFFCCCCCC);
                f.rect(17, 1, 3, 3, 0xFFFFD60A);
                break;
            case "ball":
                f.ball(0, 0, 16, WHITE);
                f.poly(0xFFE53935, 0, 0, 16, 0, 8, -13.8f);
                f.poly(0xFF2F80ED, 0, 0, -8, -13.8f, -16, 0);
                f.poly(0xFFFFD60A, 0, 0, 8, 13.8f, -8, 13.8f);
                f.circle(-6, -8, 2, WHITE);
                break;
            case "house":
                f.box(-15, -4, 30, 22, 0xFFF2C879);
                f.polyBox(0xFFE53935, -20, -4, 0, -22, 20, -4);
                f.box(-4, 6, 8, 12, 0xFF8B5A2B);
                f.box(7, 3, 6, 6, 0xFFBFE6FF);
                f.box(-13, 3, 6, 6, 0xFFBFE6FF);
                f.box(9, -20, 5, 8, 0xFF8B5A2B);
                break;
            case "sun":
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    f.line((float) Math.cos(a) * 13, (float) Math.sin(a) * 13, (float) Math.cos(a) * 21, (float) Math.sin(a) * 21, 2.5f, 0xFFFF9F1C);
                }
                f.ball(0, 0, 11, 0xFFFFD60A);
                f.circle(-4, -2, 1.5f, DARK);
                f.circle(4, -2, 1.5f, DARK);
                f.rect(-3, 4, 6, 1.5f, DARK);
                break;
            case "moon":
                moon(f);
                break;
            case "tree":
                f.box(-4, 4, 8, 17, 0xFF8B5A2B);
                f.ball(-9, -2, 10, 0xFF3CB44B);
                f.ball(9, -2, 10, 0xFF3CB44B);
                f.ball(0, -11, 11, 0xFF3CB44B);
                f.circle(-9, -2, 10, 0xFF3CB44B);
                f.circle(9, -2, 10, 0xFF3CB44B);
                f.circle(0, -9, 10, 0xFF3CB44B);
                f.circle(-4, -12, 2.5f, 0xFF7BE07B);
                break;
            case "book":
                f.box(-14, -17, 28, 34, 0xFF2F80ED);
                f.rect(-11, -14, 3, 28, 0xFF1C5BB5);
                f.rect(-6, -13, 17, 26, WHITE);
                f.rect(-3, -8, 11, 2, 0xFFE53935);
                f.rect(-3, -3, 11, 2, 0xFF3A3A44);
                f.rect(-3, 2, 8, 2, 0xFF3A3A44);
                break;
            case "shoe":
                f.round(-16, -14, 15, 20, 3, 0xFFE53935);
                f.round(-16, -4, 33, 12, 5, 0xFFE53935);
                f.box(-17, 6, 36, 6, WHITE);
                f.line(-12, -9, -6, -9, 1.5f, WHITE);
                f.line(-12, -5, -4, -5, 1.5f, WHITE);
                f.line(2, 0, 10, 0, 1.5f, WHITE);
                break;
            case "mom":
                f.sprite(px.comp[Game.C_MAMAE][0], 0, 0, 2);
                break;
            case "dad":
                f.sprite(px.comp[Game.C_PAPAI][0], 0, 0, 2);
                break;
            case "grandma":
                f.sprite(px.comp[Game.C_VOVO_A][0], 0, 0, 2);
                break;
            case "grandpa":
                f.sprite(px.comp[Game.C_VOVO][0], 0, 0, 2);
                break;
            case "brother":
                f.sprite(px.comp[Game.C_PEDRO][0], 0, 0, 2);
                break;
            case "s_morning":
                f.box(-22, -22, 44, 44, 0xFF8FD3FF);
                for (int i = 0; i < 7; i++) {
                    double a = Math.PI + i * Math.PI / 6;
                    f.line((float) Math.cos(a) * 11, 8 + (float) Math.sin(a) * 11, (float) Math.cos(a) * 19, 8 + (float) Math.sin(a) * 19, 2, 0xFFFF9F1C);
                }
                f.circle(0, 8, 10, 0xFFFFD60A);
                f.rect(-22, 8, 44, 14, 0xFF3CB44B);
                f.rect(-22, 8, 44, 2, 0xFF2E8B3A);
                f.circle(-14, -14, 3, WHITE);
                f.circle(-10, -14, 3, WHITE);
                break;
            case "s_night":
                f.box(-22, -22, 44, 44, 0xFF1B2A5E);
                moonShape(f, 2, 0, 0xFF1B2A5E);
                f.circle(-14, -12, 1.5f, WHITE);
                f.circle(-8, 8, 1.5f, WHITE);
                f.circle(14, 12, 1.5f, WHITE);
                f.circle(-15, 14, 1, WHITE);
                break;
            case "s_hello":
                f.box(-22, -22, 44, 44, 0xFFB8F0B0);
                f.sprite(px.kid0, -11, 5, 1.5f);
                hand(f, 10, -3, 0.8f);
                f.line(3, -17, 0, -20, 1.5f, 0xFFFF9F1C);
                f.line(16, -19, 19, -21, 1.5f, 0xFFFF9F1C);
                f.line(21, -9, 18, -9, 1.5f, 0xFFFF9F1C);
                break;
            case "s_thanks":
                f.box(-22, -22, 44, 44, 0xFFFFD6E8);
                f.box(-11, -6, 22, 17, 0xFFE53935);
                f.rect(-2, -6, 4, 17, 0xFFFFD60A);
                f.rect(-11, 1, 22, 3, 0xFFFFD60A);
                f.ball(-4, -9, 4, 0xFFFFD60A);
                f.ball(4, -9, 4, 0xFFFFD60A);
                f.ball(-14, 14, 5, SKIN);
                f.ball(14, 14, 5, SKIN);
                break;
            case "s_love":
                f.box(-22, -22, 44, 44, 0xFFFFC2D6);
                heart(f, 0, 2, 1f);
                f.sprite(px.heart, -15, -15, 1);
                f.sprite(px.heart, 15, -12, 1);
                break;
            case "s_bye":
                f.box(-22, -22, 44, 44, 0xFFC9B6F2);
                hand(f, -6, -2, 0.9f);
                f.line(5, -16, 10, -19, 1.5f, WHITE);
                f.line(8, -8, 14, -8, 1.5f, WHITE);
                f.line(5, 0, 10, 3, 1.5f, WHITE);
                f.sprite(px.kid0, 14, 8, 1);
                f.rect(8, 17, 4, 2, 0xFFE6E0F5);
                break;
            case "s_please":
                f.box(-22, -22, 44, 44, 0xFFFFE9A8);
                f.ball(0, -5, 13, SKIN);
                f.circle(-5, -7, 3.5f, WHITE);
                f.circle(5, -7, 3.5f, WHITE);
                f.circle(-5, -6.5f, 2, DARK);
                f.circle(5, -6.5f, 2, DARK);
                f.circle(-9, -1, 2, 0xFFFF8FA0);
                f.circle(9, -1, 2, 0xFFFF8FA0);
                f.rect(-2, 2, 4, 2, 0xFFC0504D);
                f.ball(-3, 15, 5, SKIN);
                f.ball(3, 15, 5, SKIN);
                break;
            default:
                f.ball(0, 0, 14, 0xFFCCCCCC);
        }
    }

    private static int shade(int col) {
        int r = Math.min(255, ((col >> 16) & 255) + 70), g = Math.min(255, ((col >> 8) & 255) + 70), b = Math.min(255, (col & 255) + 70);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** A row of apples, centered on x. */
    private static void apples(F f, int count, float y) {
        float step = 9;
        float x0 = -(count - 1) * step / 2f;
        for (int i = 0; i < count; i++) f.sprite(f.px.fruit[0], x0 + i * step, y, 1);
    }

    private static void hand(F f, float x, float y, float s) {
        f.round(x - 9 * s, y - 2 * s, 18 * s, 18 * s, 5 * s, SKIN);
        for (int i = 0; i < 4; i++) f.round(x - 9 * s + i * 4.6f * s, y - 15 * s + Math.abs(i - 1.5f) * 2 * s, 4 * s, 15 * s, 2 * s, SKIN);
        f.round(x - 14 * s, y + 3 * s, 6 * s, 11 * s, 3 * s, SKIN);
        f.rect(x - 8 * s, y + 1 * s, 16 * s, 1 * s, SKIN);
    }

    private static void heart(F f, float x, float y, float s) {
        int red = 0xFFE53935;
        f.poly(DARK, x - 16 * s, y - 1 * s, x + 16 * s, y - 1 * s, x, y + 19 * s);
        f.circle(x - 8 * s, y - 6 * s, 9 * s, DARK);
        f.circle(x + 8 * s, y - 6 * s, 9 * s, DARK);
        f.poly(red, x - 15 * s, y - 1 * s, x + 15 * s, y - 1 * s, x, y + 17 * s);
        f.circle(x - 8 * s, y - 6 * s, 8 * s, red);
        f.circle(x + 8 * s, y - 6 * s, 8 * s, red);
        f.circle(x - 11 * s, y - 9 * s, 2 * s, 0xFFFF9A9A);
    }

    private static void moonShape(F f, float x, float y, int bg) {
        f.circle(x, y, 14, DARK);
        f.circle(x, y, 13, 0xFFFFE066);
        f.circle(x + 7, y - 4, 11, bg);
    }

    private static void moon(F f) {
        f.box(-22, -22, 44, 44, 0xFF1B2A5E);
        moonShape(f, 0, 0, 0xFF1B2A5E);
        f.circle(14, 12, 1.5f, WHITE);
        f.circle(-14, -14, 1.5f, WHITE);
    }

    /** A basket with n apples: the answer of the count rounds. */
    static void basket(Canvas c, Pix px, int n, float cx, float cy, float k) {
        F f = new F(c, px, cx, cy, k);
        float[][] at = {{-9, -14}, {1, -14}, {11, -14}, {-4, -6}, {6, -6}};
        for (int i = 0; i < n; i++) f.sprite(px.fruit[0], at[i][0], at[i][1], 1);
        f.polyBox(0xFFC98A3C, -17, -2, 17, -2, 13, 16, -13, 16);
        f.line(-16, 3, 16, 3, 1.2f, 0xFF8B5A2B);
        f.line(-15, 9, 15, 9, 1.2f, 0xFF8B5A2B);
        f.line(-8, -2, -6, 16, 1.2f, 0xFF8B5A2B);
        f.line(4, -2, 5, 16, 1.2f, 0xFF8B5A2B);
    }

    /** A balloon of one color. */
    static void balloon(Canvas c, Pix px, int color, float cx, float cy, float k) {
        F f = new F(c, px, cx, cy, k);
        f.line(0, 16, 1, 30, 1, 0xFF8A8A8A);
        f.poly(DARK, -3, 22, 3, 22, 0, 16);
        f.oval(0, 0, 14, 17, color);
        f.poly(color, -3, 21, 3, 21, 0, 17);
        f.circle(-6, -8, 3, shade(color));
    }

    /** The pop of a balloon: bits flying out. t from 0 to 1. */
    static void pop(Canvas c, Pix px, int color, float cx, float cy, float t) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            float r = 6 + t * 24;
            px.ball(c, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, Math.max(0.5f, 4 - t * 3), color);
        }
    }
}
