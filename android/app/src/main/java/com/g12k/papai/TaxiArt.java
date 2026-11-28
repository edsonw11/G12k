package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Drawing helpers for the taxi stage: place icons, buildings, passengers, the car, traffic lights, ducks. Pix shapes only. */
final class TaxiArt {
    static final int SKIN = 0xFFF6CCA6, GREY = 0xFF9AA0A8, DARK = 0xFF3A3F4A, WHITE = 0xFFFFFFFF;
    static final int YELLOW = 0xFFFFD43B, SKY = 0xFF9AD8F0, BROWN = 0xFF8A5A33;

    private TaxiArt() {
    }

    static int hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7fffffff;
    }

    /** A small picture of a place, centered at cx,cy, about s pixels wide (12 is the base size). */
    static void icon(Pix px, Canvas c, int id, float cx, float cy, float s) {
        float u = s / 12f, x = cx - 6 * u, y = cy - 6 * u;
        if (id == TaxiStage.HOSPITAL) {
            px.box(c, x + 0.5f * u, y + 1 * u, 11 * u, 10 * u, WHITE);
            px.rect(c, x + 5 * u, y + 2.5f * u, 2 * u, 7 * u, 0xFFE03030);
            px.rect(c, x + 2.5f * u, y + 5 * u, 7 * u, 2 * u, 0xFFE03030);
        } else if (id == TaxiStage.PARK) {
            px.rect(c, x + 5 * u, y + 7 * u, 2 * u, 4.5f * u, BROWN);
            px.ball(c, cx, y + 4.5f * u, 4.2f * u, 0xFF3FA84A);
            px.rect(c, x + 1 * u, y + 11 * u, 10 * u, 1.5f * u, 0xFF6CCB5A);
        } else if (id == TaxiStage.BEACH) {
            px.rect(c, x + 0, y + 9.5f * u, 12 * u, 2.5f * u, 0xFFF2D58A);
            px.rect(c, x + 5.5f * u, y + 3 * u, 1.2f * u, 7 * u, BROWN);
            px.poly(c, Pix.OUTLINE, x - 0.5f * u, y + 4.5f * u, x + 6 * u, y - 1 * u, x + 12.5f * u, y + 4.5f * u);
            px.poly(c, 0xFFE84848, x, y + 4 * u, x + 6 * u, y - 0.2f * u, x + 12 * u, y + 4 * u);
            px.poly(c, WHITE, x + 4 * u, y + 4 * u, x + 6 * u, y - 0.2f * u, x + 8 * u, y + 4 * u);
        } else if (id == TaxiStage.SCHOOL) {
            px.box(c, x + 0.5f * u, y + 4 * u, 11 * u, 7 * u, 0xFFD2603E);
            px.rect(c, x + 5.5f * u, y + 0.5f * u, 1 * u, 4 * u, Pix.OUTLINE);
            px.rect(c, x + 6.5f * u, y + 0.5f * u, 3 * u, 2 * u, 0xFF4A7BE0);
            px.rect(c, x + 5 * u, y + 7.5f * u, 2 * u, 3.5f * u, 0xFF6B4226);
            px.rect(c, x + 2 * u, y + 6 * u, 2 * u, 2 * u, SKY);
            px.rect(c, x + 8 * u, y + 6 * u, 2 * u, 2 * u, SKY);
        } else if (id == TaxiStage.BAKERY) {
            px.oval(c, cx, cy + 0.5f * u, 6.2f * u, 4 * u, Pix.OUTLINE);
            px.oval(c, cx, cy + 0.5f * u, 5.4f * u, 3.2f * u, 0xFFD9923E);
            for (int i = -1; i <= 1; i++) px.line(c, cx + i * 2.2f * u - 0.8f * u, cy - 1.8f * u, cx + i * 2.2f * u + 0.8f * u, cy + 2.5f * u, Math.max(1, u), 0xFFF2C77A);
        } else {
            px.rect(c, x + 5.5f * u, y + 2 * u, 2.5f * u, 8 * u, 0xFFF2C14A);
            px.box(c, x + 4.5f * u, y + 0.5f * u, 5 * u, 3 * u, 0xFFF2C14A);
            px.rect(c, x + 5 * u, y + 0 * u, 1 * u, 1 * u, Pix.OUTLINE);
            px.rect(c, x + 8 * u, y + 0 * u, 1 * u, 1 * u, Pix.OUTLINE);
            px.rect(c, x + 6 * u, y + 5 * u, 1.2f * u, 1.2f * u, 0xFFB5651D);
            px.rect(c, x + 6.4f * u, y + 7.5f * u, 1.2f * u, 1.2f * u, 0xFFB5651D);
            px.box(c, x + 3.5f * u, y + 9.5f * u, 7 * u, 2.5f * u, 0xFFF2C14A);
        }
    }

    /** A map pin (red drop with a white dot) whose tip is at cx,tipY, about s pixels wide. */
    static void pin(Pix px, Canvas c, float cx, float tipY, float s) {
        float r = s * 0.5f, cy = tipY - s * 1.1f;
        px.poly(c, Pix.OUTLINE, cx - r * 0.95f, cy + r * 0.35f, cx + r * 0.95f, cy + r * 0.35f, cx, tipY + 1.5f);
        px.ball(c, cx, cy, r, 0xFFE83A3A);
        px.poly(c, 0xFFE83A3A, cx - r * 0.8f, cy + r * 0.4f, cx + r * 0.8f, cy + r * 0.4f, cx, tipY);
        px.circle(c, cx, cy, r * 0.42f, WHITE);
        px.rect(c, cx - r * 0.65f, cy - r * 0.75f, r * 0.5f, r * 0.3f, 0xFFFF9A9A);
    }

    /** A generic building of the street (a shop or a house), centered at cx, standing on baseY. */
    static void town(Pix px, Canvas c, int seed, float cx, float baseY) {
        int[] wall = {0xFFE8B89A, 0xFFB8D8E8, 0xFFF2D58A, 0xFFC8E0B0, 0xFFE0B8D8, 0xFFD8D0C0};
        int col = wall[seed % wall.length];
        boolean tall = seed % 3 == 0;
        float h = tall ? 40 : 28, w = tall ? 34 : 40, x = cx - w / 2;
        px.box(c, x, baseY - h, w, h, col);
        px.rect(c, x - 1, baseY - h - 3, w + 2, 3, 0xFF8E3B2E);
        int rows = tall ? 3 : 2;
        for (int r = 0; r < rows; r++) {
            for (int k = 0; k < 2; k++) px.box(c, x + 5 + k * (w - 16), baseY - h + 5 + r * 11, 6, 6, SKY);
        }
        px.box(c, cx - 3, baseY - 11, 6, 11, 0xFF6B4226);
        if (seed % 2 == 0) px.rect(c, x, baseY - 14, w, 3, seed % 4 == 0 ? 0xFFE84870 : 0xFF4A7BE0);
    }

    /** A building standing on baseY, centered at cx, about 44 wide. */
    static void building(Pix px, Canvas c, int id, float cx, float baseY) {
        float x = cx - 22;
        if (id == TaxiStage.HOSPITAL) {
            px.box(c, x, baseY - 42, 44, 42, 0xFFF4F4F8);
            px.box(c, cx - 5, baseY - 38, 10, 10, 0xFFE03030);
            px.rect(c, cx - 1, baseY - 36, 2, 6, WHITE);
            px.rect(c, cx - 3, baseY - 34, 6, 2, WHITE);
            for (int i = 0; i < 3; i++) px.box(c, x + 5 + i * 14, baseY - 22, 8, 7, SKY);
            px.box(c, cx - 5, baseY - 11, 10, 11, 0xFF8AB8D8);
        } else if (id == TaxiStage.PARK) {
            px.rect(c, x - 2, baseY - 8, 48, 8, 0xFF6CCB5A);
            px.rect(c, x - 2, baseY - 22, 48, 2, 0xFF8A5A33);
            for (int i = 0; i < 6; i++) px.rect(c, x + i * 8, baseY - 24, 2, 14, 0xFFD9B27A);
            px.rect(c, cx - 2, baseY - 28, 4, 22, BROWN);
            px.ball(c, cx, baseY - 38, 11, 0xFF3FA84A);
            px.ball(c, cx - 9, baseY - 30, 7, 0xFF4CB85A);
            px.ball(c, cx + 9, baseY - 30, 7, 0xFF4CB85A);
            px.box(c, x + 30, baseY - 11, 11, 3, 0xFF8A5A33);
        } else if (id == TaxiStage.BEACH) {
            px.rect(c, x - 4, baseY - 10, 52, 10, 0xFFF2D58A);
            px.rect(c, x - 4, baseY - 24, 52, 14, 0xFF3C9AE0);
            px.rect(c, x - 4, baseY - 24, 52, 2, 0xFF9AD8F0);
            px.rect(c, cx - 1, baseY - 36, 2, 30, BROWN);
            px.poly(c, Pix.OUTLINE, x + 5, baseY - 34, cx, baseY - 49, x + 39, baseY - 34);
            px.poly(c, 0xFFE84848, x + 6, baseY - 35, cx, baseY - 47, x + 38, baseY - 35);
            px.poly(c, WHITE, cx - 7, baseY - 35, cx, baseY - 47, cx + 7, baseY - 35);
        } else if (id == TaxiStage.SCHOOL) {
            px.box(c, x, baseY - 30, 44, 30, 0xFFD2603E);
            px.box(c, cx - 7, baseY - 40, 14, 12, 0xFFD2603E);
            px.rect(c, cx - 1, baseY - 52, 2, 12, Pix.OUTLINE);
            px.rect(c, cx + 1, baseY - 52, 8, 5, 0xFF4A7BE0);
            px.ball(c, cx, baseY - 35, 3, 0xFFFFE27A);
            for (int i = 0; i < 2; i++) {
                px.box(c, x + 4 + i * 28, baseY - 22, 8, 8, SKY);
            }
            px.box(c, cx - 4, baseY - 13, 8, 13, 0xFF6B4226);
        } else if (id == TaxiStage.BAKERY) {
            px.box(c, x, baseY - 32, 44, 32, 0xFFF2C9A0);
            for (int i = 0; i < 8; i++) px.rect(c, x + i * 5.5f, baseY - 31, 3, 7, i % 2 == 0 ? 0xFFE84870 : WHITE);
            px.box(c, x + 4, baseY - 20, 20, 12, SKY);
            px.box(c, x + 29, baseY - 17, 9, 17, 0xFF6B4226);
            icon(px, c, TaxiStage.BAKERY, x + 14, baseY - 14, 9);
        } else {
            px.box(c, x, baseY - 14, 44, 14, 0xFF8A5A33);
            for (int i = 0; i < 8; i++) px.rect(c, x + 3 + i * 5.5f, baseY - 13, 1, 12, 0xFF5E3A20);
            px.box(c, cx - 5, baseY - 44, 10, 31, 0xFFF2C14A);
            px.box(c, cx - 4, baseY - 52, 14, 8, 0xFFF2C14A);
            px.rect(c, cx + 7, baseY - 50, 2, 3, Pix.OUTLINE);
            px.rect(c, cx - 3, baseY - 54, 2, 3, Pix.OUTLINE);
            px.rect(c, cx - 1, baseY - 40, 3, 3, 0xFFB5651D);
            px.rect(c, cx + 2, baseY - 30, 3, 3, 0xFFB5651D);
            px.rect(c, cx, baseY - 22, 3, 3, 0xFFB5651D);
        }
    }

    // ---------------------------------------------------------------- people

    static void face(Pix px, Canvas c, float cx, float cy) {
        px.rect(c, cx - 2, cy - 1, 1, 1.4f, Pix.OUTLINE);
        px.rect(c, cx + 1, cy - 1, 1, 1.4f, Pix.OUTLINE);
        px.rect(c, cx - 1, cy + 1.5f, 2, 1, 0xFFC0504A);
    }

    /** A head with the hair, hat or wig of the passenger type, centered at cx,cy. */
    static void head(Pix px, Canvas c, int type, float cx, float cy) {
        px.ball(c, cx, cy, 4, SKIN);
        face(px, c, cx, cy);
        switch (type) {
            case TaxiStage.GRANDMA:
                px.rect(c, cx - 4, cy - 4, 8, 3, 0xFFD8D8E0);
                px.ball(c, cx, cy - 6, 2.5f, 0xFFD8D8E0);
                px.rect(c, cx - 3, cy - 1.5f, 6, 1, 0xFF4A4A5A);
                break;
            case TaxiStage.BRIEFCASE:
                px.rect(c, cx - 4, cy - 4.5f, 8, 3, 0xFF3A2A20);
                break;
            case TaxiStage.KID:
                px.rect(c, cx - 4, cy - 4.5f, 8, 3, 0xFF6B4226);
                px.rect(c, cx - 4.5f, cy - 2, 1.5f, 3, 0xFF6B4226);
                break;
            case TaxiStage.DOG_LADY:
                px.rect(c, cx - 4.5f, cy - 4.5f, 9, 3.5f, 0xFFF2C14A);
                px.rect(c, cx - 5, cy - 2, 2, 7, 0xFFF2C14A);
                px.rect(c, cx + 3, cy - 2, 2, 7, 0xFFF2C14A);
                break;
            case TaxiStage.WORKER:
                px.oval(c, cx, cy - 3, 5, 3.5f, 0xFFFFC21A);
                px.rect(c, cx - 5.5f, cy - 2, 11, 1.5f, 0xFFE8A800);
                break;
            case TaxiStage.CLOWN:
                px.ball(c, cx - 5, cy - 2, 2.5f, 0xFFE84848);
                px.ball(c, cx + 5, cy - 2, 2.5f, 0xFF4A7BE0);
                px.ball(c, cx, cy - 5.5f, 2.5f, 0xFFFFD43B);
                px.ball(c, cx + 0.5f, cy + 1, 1.6f, 0xFFE03030);
                break;
            default:
                px.box(c, cx - 4, cy - 8, 8, 5, WHITE);
                px.ball(c, cx - 3, cy - 9, 2.5f, WHITE);
                px.ball(c, cx + 3, cy - 9, 2.5f, WHITE);
                px.ball(c, cx, cy - 10, 2.7f, WHITE);
                break;
        }
    }

    /** A standing passenger with feet at footY. wave: waving the arm. */
    static void person(Pix px, Canvas c, int type, float cx, float footY, float t, boolean wave) {
        int body = new int[]{0xFF9A62C8, 0xFF3A4A6A, 0xFFE84848, 0xFFE878A8, 0xFFFF8A1A, 0xFF4AB86A, 0xFFF4F4F8}[type];
        float h = type == TaxiStage.KID ? 0.82f : 1f;
        float bob = wave ? (float) Math.abs(Math.sin(t * 6)) * 1.2f : 0;
        float fy = footY - bob;
        px.rect(c, cx - 3, fy - 6 * h, 2, 6 * h, DARK);
        px.rect(c, cx + 1, fy - 6 * h, 2, 6 * h, DARK);
        px.rect(c, cx - 4, fy - 1.5f, 4, 1.5f, type == TaxiStage.CLOWN ? 0xFFE84848 : Pix.OUTLINE);
        px.rect(c, cx, fy - 1.5f, 4, 1.5f, type == TaxiStage.CLOWN ? 0xFFE84848 : Pix.OUTLINE);
        px.roundBox(c, cx - 4, fy - 17 * h, 8, 11 * h, 2, body);
        if (type == TaxiStage.CLOWN) {
            px.rect(c, cx - 2, fy - 14, 2, 2, 0xFFFFD43B);
            px.rect(c, cx + 1, fy - 10, 2, 2, 0xFF4A7BE0);
        } else if (type == TaxiStage.BRIEFCASE) {
            px.rect(c, cx - 0.5f, fy - 16, 1.5f, 7, 0xFFE84848);
        } else if (type == TaxiStage.WORKER) {
            px.rect(c, cx - 4, fy - 11, 8, 1.5f, 0xFFFFF27A);
        } else if (type == TaxiStage.CHEF) {
            px.rect(c, cx - 3, fy - 15, 1, 1, Pix.OUTLINE);
            px.rect(c, cx - 3, fy - 12, 1, 1, Pix.OUTLINE);
        }
        head(px, c, type, cx, fy - 21 * h);
        // arms and props
        float sway = (float) Math.sin(t * 8);
        if (wave) {
            px.line(c, cx + 4, fy - 15 * h, cx + 8, fy - 24 - sway * 2, 2, SKIN);
        } else {
            px.line(c, cx + 4, fy - 15 * h, cx + 5, fy - 9, 2, SKIN);
        }
        px.line(c, cx - 4, fy - 15 * h, cx - 5, fy - 9, 2, SKIN);
        switch (type) {
            case TaxiStage.GRANDMA:
                px.line(c, cx - 7, fy - 12, cx - 7, fy, 1.5f, BROWN);
                px.rect(c, cx - 8.5f, fy - 13, 3, 1.5f, BROWN);
                break;
            case TaxiStage.BRIEFCASE:
                px.box(c, cx - 11, fy - 8, 7, 5, 0xFF8A5A33);
                break;
            case TaxiStage.KID:
                px.line(c, cx + 6, fy - 24, cx - 4, fy - 12, 0.8f, Pix.OUTLINE);
                px.ball(c, cx + 7, fy - 32 + sway * 0.6f, 4.5f, 0xFFE84848);
                px.rect(c, cx + 5, fy - 34, 1.5f, 1.5f, 0xFFFFB0B0);
                break;
            case TaxiStage.DOG_LADY:
                px.sprite(c, px.dog0, cx - 22, fy - px.dog0.getHeight() * 0.5f, 1);
                break;
            default:
                break;
        }
    }

    // ---------------------------------------------------------------- street

    /** A traffic light on the sidewalk pole at x (the pole stands at y 126), with its stop line and zebra on the road. */
    static void light(Pix px, Canvas c, float x, boolean red) {
        px.rect(c, x - 1, 88, 2, 38, 0xFF5A5F6A);
        px.box(c, x - 4, 66, 8, 22, 0xFF2A2E38);
        px.circle(c, x, 71, 2.6f, red ? 0xFFFF3A3A : 0xFF5A2A2A);
        px.circle(c, x, 77, 2.6f, 0xFF5A4A2A);
        px.circle(c, x, 83, 2.6f, red ? 0xFF234A2A : 0xFF3AE05A);
        px.rect(c, x - 24, 146, 3, 26, WHITE);
        for (int i = 0; i < 3; i++) px.rect(c, x - 17 + i * 5, 128, 3, 44, 0xFFEDEDED);
    }

    /** A speed bump across the road at x, with a warning sign on the sidewalk 80 pixels before it. */
    static void bump(Pix px, Canvas c, float x) {
        px.oval(c, x, 168, 18, 4.5f, Pix.OUTLINE);
        px.oval(c, x, 168, 17, 3.7f, 0xFFFFD43B);
        for (int i = -2; i <= 2; i++) px.rect(c, x + i * 6 - 1.5f, 165, 3, 6, 0xFF2A2E38);
        px.rect(c, x - 81, 100, 2, 26, 0xFF5A5F6A);
        px.poly(c, Pix.OUTLINE, x - 91, 102, x - 71, 102, x - 80.5f, 86);
        px.poly(c, 0xFFFFD43B, x - 88, 100.5f, x - 74, 100.5f, x - 80.5f, 90);
        px.rect(c, x - 81.5f, 93, 2, 4, Pix.OUTLINE);
        px.rect(c, x - 81.5f, 98, 2, 1.5f, Pix.OUTLINE);
    }

    private static void duck(Pix px, Canvas c, float x, float y, float size, boolean mama, float t) {
        float sway = (float) Math.sin(t) * 1.2f;
        int body = mama ? 0xFFF4F4F8 : 0xFFFFD43B;
        px.oval(c, x + sway, y - size * 0.6f, size * 0.95f, size * 0.75f, Pix.OUTLINE);
        px.oval(c, x + sway, y - size * 0.6f, size * 0.8f, size * 0.62f, body);
        px.ball(c, x + sway * 0.5f, y - size * 1.5f, size * 0.55f, body);
        px.rect(c, x + sway * 0.5f - size * 0.35f, y - size * 1.25f, size * 0.7f, size * 0.3f, 0xFFFF8A1A);
        px.rect(c, x + sway * 0.5f - size * 0.38f, y - size * 1.65f, 1, 1.2f, Pix.OUTLINE);
        px.rect(c, x + sway * 0.5f + size * 0.2f, y - size * 1.65f, 1, 1.2f, Pix.OUTLINE);
        px.rect(c, x - size * 0.5f, y - 0.5f, 1.5f, 1.5f, 0xFFFF8A1A);
        px.rect(c, x + size * 0.3f, y - 0.5f, 1.5f, 1.5f, 0xFFFF8A1A);
    }

    /** A duck family crossing the road at x: tt 0..1 is how far they are (0 on the near grass, 1 on the far sidewalk). */
    static void ducks(Pix px, Canvas c, float x, float tt, float time) {
        for (int k = 3; k >= 0; k--) {
            float p = Math.max(0f, Math.min(1f, tt * 1.25f - k * 0.09f));
            float y = 171 - p * 42;
            duck(px, c, x + (k == 0 ? 0 : (k - 2) * 6f), y, k == 0 ? 4.2f : 2.6f, k == 0, time * 9 + k * 1.7f);
        }
    }

    /** The white zebra stripes of a crossing, across the whole road at x. */
    static void zebra(Pix px, Canvas c, float x) {
        for (int i = 0; i < 4; i++) px.rect(c, x - 10 + i * 6, 128, 3.5f, 44, 0xFFEDEDED);
    }

    /** A crossing sign on the sidewalk: a blue square with a little walking person. */
    static void crossSign(Pix px, Canvas c, float x) {
        px.rect(c, x - 1, 104, 2, 22, 0xFF5A5F6A);
        px.box(c, x - 7, 90, 14, 14, 0xFF3A7BE0);
        px.ball(c, x, 94, 1.8f, WHITE);
        px.rect(c, x - 1.5f, 96, 3, 4, WHITE);
        px.line(c, x - 1, 100, x - 3, 103, 1, WHITE);
        px.line(c, x + 1, 100, x + 3, 103, 1, WHITE);
    }

    /** A friendly animal seen from the front, feet at (x, footY), s scales it (1 is the grown up). tt is the walk phase. */
    static void animal(Pix px, Canvas c, int kind, float x, float footY, float s, float tt) {
        float step = (float) Math.sin(tt);
        float bob = Math.abs(step) * 1.2f * s;
        float fy = footY - bob;
        if (kind == TaxiStage.GIRAFFE) giraffe(px, c, x, fy, s, step);
        else if (kind == TaxiStage.HIPPO) hippo(px, c, x, fy, s, step);
        else lion(px, c, x, fy, s, step);
    }

    private static void smile(Pix px, Canvas c, float x, float y, float w) {
        px.rect(c, x - w / 2, y, w, 1, Pix.OUTLINE);
        px.rect(c, x - w / 2 - 0.8f, y - 0.8f, 1, 1, Pix.OUTLINE);
        px.rect(c, x + w / 2 - 0.2f, y - 0.8f, 1, 1, Pix.OUTLINE);
    }

    private static void eyes(Pix px, Canvas c, float x, float y, float gap, float r) {
        px.ball(c, x - gap, y, r, WHITE);
        px.ball(c, x + gap, y, r, WHITE);
        px.ball(c, x - gap, y + 0.3f, r * 0.55f, Pix.OUTLINE);
        px.ball(c, x + gap, y + 0.3f, r * 0.55f, Pix.OUTLINE);
    }

    private static void giraffe(Pix px, Canvas c, float x, float fy, float s, float step) {
        int skin = 0xFFFFC83A, spot = 0xFFB8742A;
        for (int i = 0; i < 4; i++) {
            float lx = x + (i - 1.5f) * 4.2f * s, lift = (i % 2 == 0 ? step : -step) * 1.5f * s;
            px.rect(c, lx - 1.2f * s, fy - 16 * s - Math.max(0, lift), 2.4f * s, 16 * s, skin);
            px.rect(c, lx - 1.4f * s, fy - 1.5f * s - Math.max(0, lift), 2.8f * s, 1.5f * s, 0xFF6A4420);
        }
        px.oval(c, x, fy - 20 * s, 10 * s, 6.5f * s, Pix.OUTLINE);
        px.oval(c, x, fy - 20 * s, 9 * s, 5.6f * s, skin);
        px.ball(c, x - 4 * s, fy - 20 * s, 1.6f * s, spot);
        px.ball(c, x + 3 * s, fy - 19 * s, 1.4f * s, spot);
        px.rect(c, x - 3.2f * s, fy - 44 * s, 6.4f * s, 26 * s, Pix.OUTLINE);
        px.rect(c, x - 2.4f * s, fy - 44 * s, 4.8f * s, 26 * s, skin);
        for (int i = 0; i < 4; i++) px.ball(c, x + (i % 2 == 0 ? -0.8f : 0.9f) * s, fy - (24 + i * 5.5f) * s, 1.1f * s, spot);
        float hx = x + step * 0.6f * s, hy = fy - 47 * s;
        px.line(c, hx - 2.5f * s, hy - 4 * s, hx - 3 * s, hy - 8 * s, 1.2f, Pix.OUTLINE);
        px.line(c, hx + 2.5f * s, hy - 4 * s, hx + 3 * s, hy - 8 * s, 1.2f, Pix.OUTLINE);
        px.ball(c, hx - 3 * s, hy - 8.5f * s, 1.4f * s, spot);
        px.ball(c, hx + 3 * s, hy - 8.5f * s, 1.4f * s, spot);
        px.ball(c, hx - 4.5f * s, hy - 2 * s, 1.8f * s, skin);
        px.ball(c, hx + 4.5f * s, hy - 2 * s, 1.8f * s, skin);
        px.oval(c, hx, hy, 5 * s, 4.6f * s, Pix.OUTLINE);
        px.oval(c, hx, hy, 4.3f * s, 4f * s, skin);
        px.oval(c, hx, hy + 1.8f * s, 3 * s, 2 * s, 0xFFFFE8B0);
        eyes(px, c, hx, hy - 1.2f * s, 2 * s, Math.max(1f, 1.3f * s));
        smile(px, c, hx, hy + 2.6f * s, 2.4f * s);
    }

    private static void hippo(Pix px, Canvas c, float x, float fy, float s, float step) {
        int skin = 0xFF9A9EE0, dark = 0xFF7A7EC4, snout = 0xFFC4C6F4;
        for (int i = 0; i < 2; i++) {
            float lx = x + (i == 0 ? -1 : 1) * 8 * s, lift = (i == 0 ? step : -step) * 1.2f * s;
            px.rect(c, lx - 2.6f * s, fy - 5 * s - Math.max(0, lift), 5.2f * s, 5 * s, dark);
            px.rect(c, lx - 2.8f * s, fy - 1.4f * s - Math.max(0, lift), 5.6f * s, 1.4f * s, Pix.OUTLINE);
        }
        px.oval(c, x, fy - 12 * s, 15 * s, 10 * s, Pix.OUTLINE);
        px.oval(c, x, fy - 12 * s, 14 * s, 9 * s, skin);
        px.ball(c, x - 8 * s, fy - 22 * s, 2.4f * s, Pix.OUTLINE);
        px.ball(c, x + 8 * s, fy - 22 * s, 2.4f * s, Pix.OUTLINE);
        px.ball(c, x - 8 * s, fy - 22 * s, 1.6f * s, 0xFFFFB0C0);
        px.ball(c, x + 8 * s, fy - 22 * s, 1.6f * s, 0xFFFFB0C0);
        eyes(px, c, x, fy - 20 * s, 5 * s, Math.max(1f, 2f * s));
        px.oval(c, x, fy - 11 * s, 10 * s, 6.3f * s, Pix.OUTLINE);
        px.oval(c, x, fy - 11 * s, 9.2f * s, 5.6f * s, snout);
        px.rect(c, x - 5 * s, fy - 13 * s, 2 * s, 1.4f * s, Pix.OUTLINE);
        px.rect(c, x + 3 * s, fy - 13 * s, 2 * s, 1.4f * s, Pix.OUTLINE);
        smile(px, c, x, fy - 8 * s, 6 * s);
        px.rect(c, x - 1, fy - 7 * s, 1, 1.2f, WHITE);
        px.rect(c, x + 0.5f, fy - 7 * s, 1, 1.2f, WHITE);
    }

    private static void lion(Pix px, Canvas c, float x, float fy, float s, float step) {
        int fur = 0xFFF2B84A, mane = 0xFFC8741E, maneLight = 0xFFE0902E;
        // tail with a tuft
        float tx = x + 10 * s + step * 1.5f * s;
        px.line(c, x + 7 * s, fy - 8 * s, tx, fy - 14 * s, 1.4f, Pix.OUTLINE);
        px.ball(c, tx, fy - 15 * s, 2 * s, mane);
        for (int i = 0; i < 2; i++) {
            float lx = x + (i == 0 ? -1 : 1) * 4.5f * s, lift = (i == 0 ? step : -step) * 1.2f * s;
            px.rect(c, lx - 2 * s, fy - 8 * s - Math.max(0, lift), 4 * s, 8 * s, fur);
            px.rect(c, lx - 2.3f * s, fy - 1.6f * s - Math.max(0, lift), 4.6f * s, 1.6f * s, Pix.OUTLINE);
        }
        px.oval(c, x, fy - 12 * s, 9 * s, 6.5f * s, Pix.OUTLINE);
        px.oval(c, x, fy - 12 * s, 8.2f * s, 5.7f * s, fur);
        // the big mane around a round happy face
        float hy = fy - 22 * s;
        px.ball(c, x, hy, 11 * s, Pix.OUTLINE);
        px.ball(c, x, hy, 10 * s, mane);
        for (int i = 0; i < 8; i++) {
            float a = i * 0.785f + 0.39f;
            px.ball(c, x + (float) Math.cos(a) * 9 * s, hy + (float) Math.sin(a) * 9 * s, 2.6f * s, maneLight);
        }
        px.ball(c, x - 6 * s, hy - 7 * s, 2.4f * s, fur);
        px.ball(c, x + 6 * s, hy - 7 * s, 2.4f * s, fur);
        px.ball(c, x, hy + 0.5f * s, 6.4f * s, fur);
        px.oval(c, x, hy + 3 * s, 3.8f * s, 2.8f * s, 0xFFFFE8B0);
        px.ball(c, x, hy + 1.2f * s, 1.3f * s, 0xFF5A3020);
        eyes(px, c, x, hy - 2 * s, 2.6f * s, Math.max(1f, 1.5f * s));
        smile(px, c, x, hy + 4.6f * s, 4 * s);
        px.ball(c, x - 4.4f * s, hy + 2.4f * s, 1.2f * s, 0xFFFF9A8A);
        px.ball(c, x + 4.4f * s, hy + 2.4f * s, 1.2f * s, 0xFFFF9A8A);
    }

    /** The animal of a crossing with its baby (not for the lion and ducks), walking from the near grass to the sidewalk. */
    static void crosser(Pix px, Canvas c, int kind, float x, float tt, float time) {
        float p = Math.max(0f, Math.min(1f, tt));
        float y = 171 - p * 42, walk = time * 7;
        if (kind == TaxiStage.GIRAFFE || kind == TaxiStage.HIPPO) {
            float q = Math.max(0f, Math.min(1f, tt * 1.15f - 0.12f));
            float s = 0.6f;
            animal(px, c, kind, x + (kind == TaxiStage.GIRAFFE ? 15 : 17), 171 - q * 42, s, walk + 1.5f);
        }
        animal(px, c, kind, x, y, 1f, walk);
    }

    /** A passing car, drawn facing left (dir -1) or right (dir 1). beep shows the honk answer. */
    static void other(Pix px, Canvas c, float cx, float yb, int color, float beep, float roll) {
        int dir = -1;
        float s = dir;
        for (int i = 0; i < 2; i++) {
            float wx = cx + s * (i == 0 ? 14 : -14);
            px.ball(c, wx, yb, 4.2f, 0xFF2A2E38);
            px.circle(c, wx, yb, 1.8f, 0xFFB8BECA);
            float a = roll;
            px.line(c, wx - (float) Math.cos(a) * 1.6f, yb - (float) Math.sin(a) * 1.6f, wx + (float) Math.cos(a) * 1.6f, yb + (float) Math.sin(a) * 1.6f, 1, 0xFF5A5F6A);
        }
        px.poly(c, Pix.OUTLINE, cx + s * 11, yb - 8, cx + s * 6, yb - 17, cx - s * 12, yb - 17, cx - s * 17, yb - 8);
        px.poly(c, color, cx + s * 10, yb - 8, cx + s * 6, yb - 16, cx - s * 11, yb - 16, cx - s * 16, yb - 8);
        px.rect(c, cx + s * 2 - 6, yb - 15, 7, 6, SKY);
        px.rect(c, cx - s * 9 - 2, yb - 15, 7, 6, SKY);
        px.roundBox(c, cx - 23, yb - 10, 46, 8, 3, color);
        px.rect(c, cx + s * 21 - 1, yb - 9, 3, 3, 0xFFFFF7B0);
        px.rect(c, cx - s * 22 - 1, yb - 9, 3, 3, 0xFFE03030);
        if (beep > 0) {
            for (int i = 0; i < 2; i++) {
                float r = 4 + i * 4 + (0.7f - beep) * 6;
                px.line(c, cx + s * (22 + r), yb - 12 - r * 0.4f, cx + s * (24 + r), yb - 12, 1, WHITE);
                px.line(c, cx + s * (24 + r), yb - 12, cx + s * (22 + r), yb - 12 + r * 0.4f, 1, WHITE);
            }
            px.text(c, "BIIP!", cx + s * 30, yb - 30, 1, 0xFFFFE27A);
        }
    }

    // ---------------------------------------------------------------- car

    static void boyHead(Pix px, Canvas c, float cx, float cy) {
        px.ball(c, cx, cy, 3.8f, SKIN);
        px.rect(c, cx - 3.8f, cy - 4.2f, 7.6f, 2.8f, 0xFF6B4226);
        px.rect(c, cx + 0.5f, cy - 0.8f, 1, 1.4f, Pix.OUTLINE);
        px.rect(c, cx + 2, cy + 1.5f, 1.6f, 0.8f, 0xFFC0504A);
    }

    private static void rider(Pix px, Canvas c, Bitmap b, float cx, float feetY, float lean) {
        px.sprite(c, b, cx - b.getWidth() / 2f + lean, feetY - b.getHeight(), 1);
    }

    /**
     * The open yellow taxi, faces right. cx is the middle, yb the wheel centers. riders are the sprites seated from the back to
     * the front (the companion first, the boy last). passenger is the type of the customer (-1 for none). lean sways the riders.
     */
    static void car(Pix px, Canvas c, float cx, float yb, float roll, float t, int passenger, Bitmap[] riders, float lean,
                    boolean reverse, boolean blink) {
        float x0 = cx - 32;
        for (int i = 0; i < 2; i++) {
            float wx = x0 + (i == 0 ? 14 : 50);
            px.ball(c, wx, yb, 5.6f, 0xFF2A2E38);
            px.circle(c, wx, yb, 2.5f, 0xFFB8BECA);
            px.line(c, wx - (float) Math.cos(roll) * 2.3f, yb - (float) Math.sin(roll) * 2.3f, wx + (float) Math.cos(roll) * 2.3f, yb + (float) Math.sin(roll) * 2.3f, 1, 0xFF5A5F6A);
        }
        // back seat
        px.box(c, x0 + 1, yb - 22, 5, 11, 0xFFB8483A);
        float lx = Math.max(-3f, Math.min(3f, lean * 4f));
        if (passenger >= 0) {
            px.roundBox(c, x0 + 7 + lx, yb - 17, 8, 8, 2, 0xFF9A62C8);
            head(px, c, passenger, x0 + 11 + lx, yb - 21);
        }
        int n = riders.length;
        float feet = yb - 6;
        for (int i = 0; i < n; i++) {
            float rx = x0 + 44 - (n - 1 - i) * 14f;
            if (n == 3) rx = x0 + 44 - (n - 1 - i) * 11f;
            rider(px, c, riders[i], rx, feet, lx);
        }
        // steering wheel and windshield in front of the boy
        px.line(c, x0 + 49, yb - 18, x0 + 52, yb - 13, 1.5f, 0xFF2A2E38);
        px.poly(c, 0x80BFE8FA, x0 + 51, yb - 12, x0 + 55, yb - 12, x0 + 51, yb - 24, x0 + 49, yb - 24);
        px.line(c, x0 + 49.5f, yb - 24, x0 + 55, yb - 12, 1, Pix.OUTLINE);
        // body
        px.roundBox(c, x0, yb - 12, 64, 11, 3, YELLOW);
        px.poly(c, YELLOW, x0 + 42, yb - 12, x0 + 62, yb - 12, x0 + 62, yb - 6, x0 + 56, yb - 14);
        for (int i = 0; i < 20; i++) if (i % 2 == 0) px.rect(c, x0 + i * 3.2f, yb - 4, 3.2f, 2, Pix.OUTLINE);
        px.rect(c, x0 + 61, yb - 10, 3.5f, 3, 0xFFFFF7B0);
        px.rect(c, x0, yb - 10, 2.5f, 3, reverse ? WHITE : 0xFFE03030);
        px.text(c, "TÁXI", x0 + 28, yb - 11.5f, 1, WHITE);
        px.box(c, x0 + 46, yb - 27, 7, 3, blink ? 0xFFFFF27A : YELLOW);
    }
}
