package com.g12k.papai;

import android.graphics.Canvas;

/**
 * The foods of the meal screens, drawn as vector shapes through Pix (so they stay smooth on the 32 bit canvas): a clear
 * silhouette with a dark outline, a soft shade on the lower side and a small highlight on the upper left, steam on the
 * hot dishes. draw() paints one food about 26 pixels wide centered at cx,cy; s scales it (1 is the size on the table).
 * Food ids: 0 milk, 1 bread, 2 banana, 3 cereal, 4 juice, 5 rice, 6 beans, 7 chicken, 8 salad, 9 soup, 10 pasta,
 * 11 vegetables, 12 water, 13 cupcake, 14 ice cream, 15 watermelon, 16 cookie.
 */
final class FoodArt {
    static final int COUNT = MealBonus.FOOD_KINDS;
    private static final int OUT = Pix.OUTLINE, SHINE = 0x78FFFFFF, STEAM = 0xA0FFFFFF;

    private FoodArt() {
    }

    /** True for the dishes that are served hot (they smoke). */
    static boolean hot(int id) {
        return id == 5 || id == 6 || id == 7 || id == 9 || id == 10;
    }

    static void draw(Canvas c, Pix px, int id, float cx, float cy, float s, float time) {
        switch (id) {
            case 0: milk(c, px, cx, cy, s); break;
            case 1: bread(c, px, cx, cy, s); break;
            case 2: banana(c, px, cx, cy, s); break;
            case 3: cereal(c, px, cx, cy, s); break;
            case 4: glass(c, px, cx, cy, s, 0xFFFF9A20, 0xFFE07808, true); break;
            case 5: rice(c, px, cx, cy, s); break;
            case 6: beans(c, px, cx, cy, s); break;
            case 7: chicken(c, px, cx, cy, s); break;
            case 8: salad(c, px, cx, cy, s); break;
            case 9: soup(c, px, cx, cy, s); break;
            case 10: pasta(c, px, cx, cy, s); break;
            case 11: vegetables(c, px, cx, cy, s); break;
            case 12: glass(c, px, cx, cy, s, 0xFF6EC6FF, 0xFF3FA0E8, false); break;
            case 13: cupcake(c, px, cx, cy, s); break;
            case 14: iceCream(c, px, cx, cy, s); break;
            case 15: watermelon(c, px, cx, cy, s); break;
            default: cookie(c, px, cx, cy, s);
        }
        if (hot(id)) steam(c, px, cx, cy - 9 * s, s, time);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** A rounded body: dark outline, shade, then the lit color shifted up and left, then a highlight. */
    private static void blob(Canvas c, Pix px, float cx, float cy, float rx, float ry, int base, int shade) {
        px.oval(c, cx, cy, rx + 1, ry + 1, OUT);
        px.oval(c, cx, cy, rx, ry, shade);
        px.oval(c, cx - rx * 0.06f, cy - ry * 0.1f, rx * 0.9f, ry * 0.86f, base);
        px.oval(c, cx - rx * 0.36f, cy - ry * 0.5f, rx * 0.3f, ry * 0.16f, SHINE);
    }

    /** A soft puff of steam: three wisps that rise, sway and fade. */
    private static void steam(Canvas c, Pix px, float cx, float cy, float s, float time) {
        for (int k = 0; k < 3; k++) {
            float t = (time * 0.7f + k * 0.33f) % 1f;
            float x = cx + (k - 1) * 6 * s + (float) Math.sin(time * 3 + k * 2) * 1.6f * s;
            float y = cy - t * 13 * s;
            int a = (int) (0xA0 * (1 - t));
            px.circle(c, x, y, (1.4f + t * 1.6f) * s, (a << 24) | (STEAM & 0xFFFFFF));
            px.circle(c, x + 1.2f * s, y - 2.4f * s, (1.1f + t) * s, (a / 2 << 24) | (STEAM & 0xFFFFFF));
        }
    }

    /** A bowl seen a little from above: body with shade, a shiny rim, and an inner color (contents go on top). */
    private static void bowl(Canvas c, Pix px, float cx, float cy, float s, int color, int shade, int inner) {
        px.roundBox(c, cx - 11 * s, cy - 1 * s, 22 * s, 11 * s, 5 * s, shade);
        px.round(c, cx - 11 * s, cy - 1 * s, 16 * s, 9.5f * s, 4.5f * s, color);
        px.rect(c, cx - 8 * s, cy + 3 * s, 1.6f * s, 3.5f * s, SHINE);
        px.oval(c, cx, cy - 1 * s, 12 * s, 4.2f * s, OUT);
        px.oval(c, cx, cy - 1 * s, 11 * s, 3.5f * s, 0xFFFFFFFF);
        px.oval(c, cx, cy - 0.8f * s, 9.6f * s, 2.7f * s, inner);
    }

    private static void banana(Canvas c, Pix px, float cx, float cy, float s) {
        int n = 9;
        float[] out = new float[n * 4], inn = new float[n * 4], sh = new float[n * 4];
        float r = 15 * s;
        for (int k = 0; k < n; k++) {
            double a = -0.95 + k * (1.9 / (n - 1));
            float w = (1.2f + 4.4f * (float) Math.cos(a * 1.35)) * s;
            float x = cx + r * (float) Math.sin(a), y = cy - 6 * s + r * (float) Math.cos(a) - r * 0.55f + 6 * s;
            float nx = (float) Math.sin(a), ny = (float) Math.cos(a);
            out[k * 2] = x + nx * (w + 1);
            out[k * 2 + 1] = y + ny * (w + 1);
            inn[k * 2] = x - nx * (w + 1);
            inn[k * 2 + 1] = y - ny * (w + 1);
            sh[k * 2] = x + nx * w;
            sh[k * 2 + 1] = y + ny * w;
        }
        float[] pts = new float[n * 4];
        for (int k = 0; k < n; k++) {
            pts[k * 2] = out[k * 2];
            pts[k * 2 + 1] = out[k * 2 + 1];
            pts[(2 * n - 1 - k) * 2] = inn[k * 2];
            pts[(2 * n - 1 - k) * 2 + 1] = inn[k * 2 + 1];
        }
        px.poly(c, OUT, pts);
        // yellow body: the same band one pixel thinner
        float[] body = new float[n * 4], low = new float[n * 4];
        for (int k = 0; k < n; k++) {
            double a = -0.95 + k * (1.9 / (n - 1));
            float w = (1.2f + 4.4f * (float) Math.cos(a * 1.35)) * s;
            float x = cx + r * (float) Math.sin(a), y = cy + r * (float) Math.cos(a) - r * 0.55f;
            float nx = (float) Math.sin(a), ny = (float) Math.cos(a);
            body[k * 2] = x + nx * w;
            body[k * 2 + 1] = y + ny * w;
            body[(2 * n - 1 - k) * 2] = x - nx * w;
            body[(2 * n - 1 - k) * 2 + 1] = y - ny * w;
            low[k * 2] = x + nx * w;
            low[k * 2 + 1] = y + ny * w;
            low[(2 * n - 1 - k) * 2] = x + nx * w * 0.15f;
            low[(2 * n - 1 - k) * 2 + 1] = y + ny * w * 0.15f;
        }
        px.poly(c, 0xFFFFD83A, body);
        px.poly(c, 0xFFE8AE18, low);
        for (int k = 1; k < n - 2; k++) { // highlight along the top edge
            double a = -0.95 + k * (1.9 / (n - 1)), b = -0.95 + (k + 1) * (1.9 / (n - 1));
            px.line(c, cx + r * (float) Math.sin(a) - 1.5f * s * (float) Math.sin(a), cy + r * (float) Math.cos(a) - r * 0.55f - 2.2f * s * (float) Math.cos(a),
                cx + r * (float) Math.sin(b) - 1.5f * s * (float) Math.sin(b), cy + r * (float) Math.cos(b) - r * 0.55f - 2.2f * s * (float) Math.cos(b), Math.max(1, 1.2f * s), SHINE);
        }
        double a0 = -0.95, a1 = 0.95;
        px.circle(c, cx + r * (float) Math.sin(a0), cy + r * (float) Math.cos(a0) - r * 0.55f, 1.6f * s, 0xFF7A4A22);
        px.circle(c, cx + r * (float) Math.sin(a1), cy + r * (float) Math.cos(a1) - r * 0.55f, 1.6f * s, 0xFF7A4A22);
    }

    private static void milk(Canvas c, Pix px, float cx, float cy, float s) {
        px.poly(c, OUT, cx - 6 * s, cy - 3 * s, cx - 4 * s, cy - 10 * s, cx + 4 * s, cy - 10 * s, cx + 6 * s, cy - 3 * s);
        px.poly(c, 0xFFD6E6F8, cx - 5 * s, cy - 3.5f * s, cx - 3 * s, cy - 9 * s, cx + 3 * s, cy - 9 * s, cx + 5 * s, cy - 3.5f * s);
        px.poly(c, 0xFFFFFFFF, cx - 5 * s, cy - 3.5f * s, cx - 3 * s, cy - 9 * s, cx, cy - 9 * s, cx, cy - 3.5f * s);
        px.box(c, cx - 5.5f * s, cy - 3 * s, 11 * s, 14 * s, 0xFFD2E0F0);
        px.rect(c, cx - 5.5f * s, cy - 3 * s, 8 * s, 14 * s, 0xFFFFFFFF);
        px.rect(c, cx - 5.5f * s, cy + 1.5f * s, 11 * s, 5 * s, 0xFF3DA9F5);
        px.rect(c, cx - 5.5f * s, cy + 1.5f * s, 8 * s, 5 * s, 0xFF62BDFF);
        px.ball(c, cx, cy + 4 * s, 1.7f * s, 0xFFFFFFFF);
        px.rect(c, cx - 4 * s, cy - 2 * s, 1.4f * s, 3 * s, SHINE);
        // a small glass of milk beside the carton
        px.poly(c, OUT, cx + 6 * s, cy + 1 * s, cx + 13 * s, cy + 1 * s, cx + 12 * s, cy + 11 * s, cx + 7 * s, cy + 11 * s);
        px.poly(c, 0xFFFFFFFF, cx + 6.8f * s, cy + 2 * s, cx + 12.2f * s, cy + 2 * s, cx + 11.2f * s, cy + 10 * s, cx + 7.8f * s, cy + 10 * s);
        px.rect(c, cx + 7.5f * s, cy + 3 * s, 1.1f * s, 5 * s, 0xFFB8D0EA);
    }

    private static void bread(Canvas c, Pix px, float cx, float cy, float s) {
        px.roundBox(c, cx - 12 * s, cy - 2 * s, 24 * s, 11 * s, 4 * s, 0xFFC27C30);
        blob(c, px, cx, cy - 3 * s, 12.5f * s, 7.5f * s, 0xFFEBB05A, 0xFFC27C30);
        for (int k = -1; k <= 1; k++) px.line(c, cx + k * 6 * s - 1.5f * s, cy - 6 * s, cx + k * 6 * s + 1.5f * s, cy - 1 * s, Math.max(1, 1.2f * s), 0xFFB06A20);
        px.rect(c, cx - 11 * s, cy + 5 * s, 22 * s, 1.2f * s, 0xFFFFE0A8); // the soft crumb at the bottom edge
    }

    private static void cereal(Canvas c, Pix px, float cx, float cy, float s) {
        bowl(c, px, cx, cy, s, 0xFFFF7A8A, 0xFFC84A62, 0xFFFFFFFF);
        px.oval(c, cx, cy - 1 * s, 9.2f * s, 2.5f * s, 0xFFFDF4E0);
        float[][] o = {{-5, -2.2f}, {-1.5f, -1.4f}, {2.5f, -2.4f}, {5.2f, -1.2f}, {-3.4f, 0.2f}, {0.8f, 0.6f}};
        for (float[] p : o) {
            px.circle(c, cx + p[0] * s, cy + p[1] * s - 1.2f * s, 2.1f * s, OUT);
            px.circle(c, cx + p[0] * s, cy + p[1] * s - 1.2f * s, 1.6f * s, 0xFFE8A030);
            px.circle(c, cx + p[0] * s, cy + p[1] * s - 1.2f * s, 0.6f * s, 0xFFFDF4E0);
        }
    }

    /** A drinking glass: juice (with a straw and an orange slice) or plain water (with ice). */
    private static void glass(Canvas c, Pix px, float cx, float cy, float s, int liquid, int shade, boolean juice) {
        px.poly(c, OUT, cx - 8 * s, cy - 10 * s, cx + 8 * s, cy - 10 * s, cx + 6 * s, cy + 11 * s, cx - 6 * s, cy + 11 * s);
        px.poly(c, 0xFFEAF6FF, cx - 7 * s, cy - 9 * s, cx + 7 * s, cy - 9 * s, cx + 5 * s, cy + 10 * s, cx - 5 * s, cy + 10 * s);
        px.poly(c, shade, cx - 6.5f * s, cy - 3 * s, cx + 6.5f * s, cy - 3 * s, cx + 5 * s, cy + 10 * s, cx - 5 * s, cy + 10 * s);
        px.poly(c, liquid, cx - 6.5f * s, cy - 3 * s, cx + 3 * s, cy - 3 * s, cx + 2 * s, cy + 10 * s, cx - 5 * s, cy + 10 * s);
        px.oval(c, cx, cy - 3 * s, 6.5f * s, 1.5f * s, 0x66FFFFFF);
        px.rect(c, cx - 5 * s, cy - 8 * s, 1.5f * s, 8 * s, SHINE);
        if (juice) {
            px.line(c, cx + 2 * s, cy - 4 * s, cx + 5 * s, cy - 14 * s, Math.max(1.4f, 2 * s), OUT);
            px.line(c, cx + 2 * s, cy - 4 * s, cx + 5 * s, cy - 14 * s, Math.max(1, 1.2f * s), 0xFFFF4A5A);
            px.ball(c, cx + 8 * s, cy - 9 * s, 4 * s, 0xFFFF9A20);
            px.circle(c, cx + 8 * s, cy - 9 * s, 2.6f * s, 0xFFFFC860);
            px.rect(c, cx + 7.6f * s, cy - 12 * s, 0.8f * s, 6 * s, 0xFFFF9A20);
        } else {
            px.rect(c, cx - 3.5f * s, cy + 0 * s, 4 * s, 4 * s, 0xBBFFFFFF);
            px.rect(c, cx + 0.5f * s, cy + 4 * s, 3.4f * s, 3.4f * s, 0x99FFFFFF);
        }
    }

    private static void rice(Canvas c, Pix px, float cx, float cy, float s) {
        bowl(c, px, cx, cy, s, 0xFF4AB0FF, 0xFF2878C8, 0xFFE8EEF4);
        blob(c, px, cx, cy - 3.5f * s, 8.6f * s, 5.2f * s, 0xFFFFFFFF, 0xFFD8DCD0);
        float[][] g = {{-4, -5.5f}, {-1, -7}, {2, -5.2f}, {4.5f, -3.4f}, {-5.5f, -3}, {0.5f, -3}, {-2.5f, -1.8f}};
        for (float[] p : g) px.rect(c, cx + p[0] * s, cy + p[1] * s, 1.8f * s, 1f * s, 0xFFC8CCBC);
    }

    private static void beans(Canvas c, Pix px, float cx, float cy, float s) {
        bowl(c, px, cx, cy, s, 0xFFFF7A8A, 0xFFC84A62, 0xFF6B3A1F);
        px.oval(c, cx, cy - 1.6f * s, 8.6f * s, 2.3f * s, 0xFF4A2812);
        float[][] b = {{-6, -3}, {-2.5f, -4.2f}, {1.5f, -3.6f}, {5, -2.6f}, {-4, -1.2f}, {0, -1.6f}, {3.5f, -0.8f}};
        for (float[] p : b) {
            px.oval(c, cx + p[0] * s, cy + p[1] * s - 1 * s, 2.7f * s, 2f * s, OUT);
            px.oval(c, cx + p[0] * s, cy + p[1] * s - 1 * s, 2.2f * s, 1.5f * s, 0xFF8A4A24);
            px.oval(c, cx + p[0] * s - 0.6f * s, cy + p[1] * s - 1.6f * s, 0.9f * s, 0.5f * s, 0xFFC8844C);
        }
    }

    private static void chicken(Canvas c, Pix px, float cx, float cy, float s) {
        // the bone sticks out to the lower right with two knobs at its end
        px.line(c, cx + 2 * s, cy + 2 * s, cx + 10 * s, cy + 8 * s, 5 * s, OUT);
        px.line(c, cx + 2 * s, cy + 2 * s, cx + 10 * s, cy + 8 * s, 3.2f * s, 0xFFFFF4E0);
        px.ball(c, cx + 10.5f * s, cy + 6 * s, 2.3f * s, 0xFFFFF4E0);
        px.ball(c, cx + 11.5f * s, cy + 9.5f * s, 2.3f * s, 0xFFFFF4E0);
        blob(c, px, cx - 3 * s, cy - 1 * s, 10.5f * s, 9 * s, 0xFFE0903C, 0xFFB45E1C);
        px.oval(c, cx - 5 * s, cy + 2 * s, 3 * s, 2 * s, 0x55FFD890);
        px.line(c, cx - 8 * s, cy - 3 * s, cx - 4 * s, cy - 6 * s, Math.max(1, 1.2f * s), 0xFFFFD890);
    }

    private static void salad(Canvas c, Pix px, float cx, float cy, float s) {
        bowl(c, px, cx, cy, s, 0xFF7AD870, 0xFF3E9E46, 0xFF5CC050);
        blob(c, px, cx - 4 * s, cy - 3 * s, 5.5f * s, 3.8f * s, 0xFF78D060, 0xFF3E9E46);
        blob(c, px, cx + 3.5f * s, cy - 3.6f * s, 6 * s, 4 * s, 0xFF5CBE50, 0xFF2E8B3A);
        px.ball(c, cx - 1.5f * s, cy - 5 * s, 2.6f * s, 0xFFFF4A3A);
        px.circle(c, cx - 2.2f * s, cy - 5.8f * s, 0.8f * s, SHINE);
        px.ball(c, cx + 6 * s, cy - 1.8f * s, 1.9f * s, 0xFFFFA020);
        px.ball(c, cx - 6.5f * s, cy - 1.6f * s, 1.9f * s, 0xFFC8F080);
    }

    private static void soup(Canvas c, Pix px, float cx, float cy, float s) {
        bowl(c, px, cx, cy, s, 0xFFFF7A8A, 0xFFC84A62, 0xFFFFA838);
        px.oval(c, cx, cy - 1 * s, 9.2f * s, 2.5f * s, 0xFFFFB84A);
        px.oval(c, cx - 3 * s, cy - 1.6f * s, 3 * s, 0.7f * s, 0x80FFE0A0);
        px.rect(c, cx - 5 * s, cy - 2.4f * s, 2.2f * s, 1.8f * s, 0xFFE86A1C);
        px.rect(c, cx + 1 * s, cy - 1.6f * s, 2.2f * s, 1.8f * s, 0xFFE86A1C);
        px.circle(c, cx + 5 * s, cy - 2 * s, 1.1f * s, 0xFF5CBE50);
        px.circle(c, cx - 1.5f * s, cy - 0.6f * s, 1f * s, 0xFF5CBE50);
    }

    private static void pasta(Canvas c, Pix px, float cx, float cy, float s) {
        px.oval(c, cx, cy + 3 * s, 13 * s, 7 * s, OUT);
        px.oval(c, cx, cy + 3 * s, 12 * s, 6 * s, 0xFFFFFFFF);
        blob(c, px, cx, cy + 0.5f * s, 9 * s, 6 * s, 0xFFFFDD6A, 0xFFE0B040);
        for (int k = -2; k <= 2; k++) {
            px.line(c, cx + k * 3.4f * s - 2 * s, cy - 4 * s, cx + k * 3.4f * s + 2 * s, cy + 5 * s, Math.max(1, 1.1f * s), 0xFFE8B848);
        }
        blob(c, px, cx - 0.5f * s, cy - 2.4f * s, 4.8f * s, 3.2f * s, 0xFFFF5A3C, 0xFFC83020);
        px.poly(c, 0xFF3EA040, cx + 1 * s, cy - 5.6f * s, cx + 4 * s, cy - 8 * s, cx + 5 * s, cy - 5 * s);
    }

    private static void vegetables(Canvas c, Pix px, float cx, float cy, float s) {
        // broccoli on the left
        px.rect(c, cx - 7.5f * s, cy + 1 * s, 3.4f * s, 8 * s, OUT);
        px.rect(c, cx - 7 * s, cy + 1 * s, 2.4f * s, 8 * s, 0xFF9CD860);
        blob(c, px, cx - 10 * s, cy - 2 * s, 4.6f * s, 4 * s, 0xFF3AA048, 0xFF1E7030);
        blob(c, px, cx - 3 * s, cy - 2 * s, 4.6f * s, 4 * s, 0xFF3AA048, 0xFF1E7030);
        blob(c, px, cx - 6.5f * s, cy - 5.5f * s, 5.2f * s, 4.4f * s, 0xFF4CB85A, 0xFF2A8A3C);
        // carrot on the right
        px.poly(c, OUT, cx + 1 * s, cy - 5 * s, cx + 12 * s, cy - 3 * s, cx + 4 * s, cy + 11 * s);
        px.poly(c, 0xFFE0680C, cx + 2 * s, cy - 3.8f * s, cx + 10.6f * s, cy - 2.4f * s, cx + 4.2f * s, cy + 9 * s);
        px.poly(c, 0xFFFF9A2C, cx + 2 * s, cy - 3.8f * s, cx + 8 * s, cy - 2.8f * s, cx + 4 * s, cy + 6 * s);
        px.line(c, cx + 3.5f * s, cy - 1 * s, cx + 6 * s, cy - 0.6f * s, Math.max(1, s), 0xFFE0680C);
        px.line(c, cx + 4 * s, cy + 3 * s, cx + 6 * s, cy + 3.2f * s, Math.max(1, s), 0xFFE0680C);
        px.poly(c, 0xFF3EA040, cx + 6 * s, cy - 4 * s, cx + 5 * s, cy - 9 * s, cx + 8 * s, cy - 4 * s);
        px.poly(c, 0xFF5CBE50, cx + 8 * s, cy - 4 * s, cx + 11 * s, cy - 8 * s, cx + 11 * s, cy - 3 * s);
    }

    private static void cupcake(Canvas c, Pix px, float cx, float cy, float s) {
        px.poly(c, OUT, cx - 9 * s, cy - 1 * s, cx + 9 * s, cy - 1 * s, cx + 6.5f * s, cy + 11 * s, cx - 6.5f * s, cy + 11 * s);
        px.poly(c, 0xFFFF8AB0, cx - 8 * s, cy, cx + 8 * s, cy, cx + 5.6f * s, cy + 10 * s, cx - 5.6f * s, cy + 10 * s);
        px.poly(c, 0xFFE05A88, cx + 2 * s, cy, cx + 8 * s, cy, cx + 5.6f * s, cy + 10 * s, cx + 3 * s, cy + 10 * s);
        for (int k = -2; k <= 2; k++) px.line(c, cx + k * 3 * s, cy + 1 * s, cx + k * 2.2f * s, cy + 9.6f * s, Math.max(1, 0.9f * s), 0xFFFFC4D8);
        blob(c, px, cx, cy - 2.6f * s, 10 * s, 5.2f * s, 0xFFFFF0C8, 0xFFE8CC90);
        blob(c, px, cx, cy - 7 * s, 7 * s, 4.2f * s, 0xFFFFFFFF, 0xFFF0DCB0);
        px.ball(c, cx + 0.5f * s, cy - 11.5f * s, 2.4f * s, 0xFFFF3A4A);
        px.circle(c, cx - 0.2f * s, cy - 12.2f * s, 0.8f * s, SHINE);
        px.rect(c, cx - 5 * s, cy - 3 * s, 1.4f * s, 1f * s, 0xFF3DA9F5);
        px.rect(c, cx + 3 * s, cy - 2 * s, 1.4f * s, 1f * s, 0xFFFFC030);
        px.rect(c, cx - 1 * s, cy - 4.4f * s, 1.4f * s, 1f * s, 0xFFFF4A5A);
    }

    private static void iceCream(Canvas c, Pix px, float cx, float cy, float s) {
        px.poly(c, OUT, cx - 7 * s, cy - 1 * s, cx + 7 * s, cy - 1 * s, cx, cy + 14 * s);
        px.poly(c, 0xFFE0A048, cx - 6 * s, cy - 0.2f * s, cx + 6 * s, cy - 0.2f * s, cx, cy + 12 * s);
        px.poly(c, 0xFFB87A2C, cx + 1 * s, cy - 0.2f * s, cx + 6 * s, cy - 0.2f * s, cx, cy + 12 * s);
        px.line(c, cx - 4 * s, cy + 1 * s, cx + 2 * s, cy + 8 * s, Math.max(1, 0.9f * s), 0xFFFFD890);
        px.line(c, cx + 4 * s, cy + 1 * s, cx - 2 * s, cy + 8 * s, Math.max(1, 0.9f * s), 0xFFFFD890);
        blob(c, px, cx, cy - 3 * s, 8.4f * s, 5.4f * s, 0xFFFF9AC0, 0xFFE0609A);
        blob(c, px, cx, cy - 9 * s, 6.6f * s, 5f * s, 0xFFFFF4C8, 0xFFE8D090);
        px.ball(c, cx + 1 * s, cy - 14 * s, 2.2f * s, 0xFFFF3A4A);
        px.circle(c, cx - 4 * s, cy - 2 * s, 1.5f * s, 0xFFFF9AC0);
    }

    private static void watermelon(Canvas c, Pix px, float cx, float cy, float s) {
        int n = 13;
        float r = 14 * s, oy = cy - 6 * s;
        px.poly(c, OUT, arc(cx, oy, r + 1, n));
        px.poly(c, 0xFF2E8B3A, arc(cx, oy, r, n));
        px.poly(c, 0xFFF0FAD8, arc(cx, oy, r - 1.8f * s, n));
        px.poly(c, 0xFFFF4A5A, arc(cx, oy, r - 3.2f * s, n));
        px.poly(c, 0xFFE02E48, arcLow(cx, oy, r - 3.2f * s, n));
        float[][] sd = {{-6, 3}, {-1, 6}, {5, 3}, {-3, 0.5f}, {2, 1}, {8, 0}};
        for (float[] p : sd) px.oval(c, cx + p[0] * s, oy + p[1] * s + 1 * s, 0.9f * s, 1.5f * s, 0xFF2B1D1A);
        px.rect(c, cx - 8 * s, oy + 0.6f * s, 3 * s, 1f * s, SHINE);
    }

    /** The lower half of a disc as a polygon (the flat side on top). */
    private static float[] arc(float cx, float cy, float r, int n) {
        float[] p = new float[(n + 1) * 2];
        for (int k = 0; k <= n; k++) {
            double a = Math.PI * k / n;
            p[k * 2] = cx + r * (float) Math.cos(a);
            p[k * 2 + 1] = cy + r * (float) Math.sin(a);
        }
        return p;
    }

    /** A thin lower rim of the same half disc: the shade of the red flesh. */
    private static float[] arcLow(float cx, float cy, float r, int n) {
        float[] p = new float[(n + 1) * 4];
        for (int k = 0; k <= n; k++) {
            double a = Math.PI * k / n;
            p[k * 2] = cx + r * (float) Math.cos(a);
            p[k * 2 + 1] = cy + r * (float) Math.sin(a);
            p[(2 * n + 1 - k) * 2] = cx + (r - 2.4f) * (float) Math.cos(a);
            p[(2 * n + 1 - k) * 2 + 1] = cy + (r - 2.4f) * (float) Math.sin(a);
        }
        return p;
    }

    private static void cookie(Canvas c, Pix px, float cx, float cy, float s) {
        blob(c, px, cx, cy, 11.5f * s, 10 * s, 0xFFE8B060, 0xFFB87A30);
        float[][] ch = {{-5, -4}, {3, -5.5f}, {6, 1}, {-1, 1}, {-6, 4}, {2, 6}};
        for (float[] p : ch) {
            px.circle(c, cx + p[0] * s, cy + p[1] * s, 1.9f * s, 0xFF4A2812);
            px.circle(c, cx + p[0] * s - 0.5f * s, cy + p[1] * s - 0.6f * s, 0.6f * s, 0xFF8A5A34);
        }
    }
}
