package com.g12k.papai;

import android.graphics.Canvas;

/** Drawing helpers for the taxi stage: place icons, buildings, passengers, the car, traffic lights. Pix shapes only. */
final class TaxiArt {
    static final int[] HOUSE = {0xFFE04848, 0xFF4A7BE0, 0xFFF2CE3A, 0xFF4CB85A};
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
        if (id < 4) {
            px.poly(c, Pix.OUTLINE, x - 1 * u, y + 5.6f * u, x + 6 * u, y - 1 * u, x + 13 * u, y + 5.6f * u);
            px.poly(c, 0xFF8E3B2E, x, y + 5 * u, x + 6 * u, y, x + 12 * u, y + 5 * u);
            px.box(c, x + 1.5f * u, y + 5 * u, 9 * u, 6 * u, HOUSE[id]);
            px.rect(c, x + 5 * u, y + 7.5f * u, 2.2f * u, 3.5f * u, 0xFF6B4226);
            px.rect(c, x + 2.4f * u, y + 6.5f * u, 2 * u, 2 * u, SKY);
            px.rect(c, x + 8 * u, y + 6.5f * u, 2 * u, 2 * u, SKY);
        } else if (id == TaxiStage.HOSPITAL) {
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

    /** A building standing on baseY, centered at cx, about 44 wide. */
    static void building(Pix px, Canvas c, int id, float cx, float baseY) {
        float x = cx - 22;
        if (id < 4) {
            px.poly(c, Pix.OUTLINE, x - 2, baseY - 26, cx, baseY - 49, x + 46, baseY - 26);
            px.poly(c, 0xFF8E3B2E, x - 1, baseY - 27, cx, baseY - 47, x + 45, baseY - 27);
            px.box(c, x + 3, baseY - 27, 38, 27, HOUSE[id]);
            px.box(c, cx - 4, baseY - 15, 8, 15, 0xFF6B4226);
            px.box(c, x + 7, baseY - 21, 8, 8, SKY);
            px.box(c, x + 29, baseY - 21, 8, 8, SKY);
        } else if (id == TaxiStage.HOSPITAL) {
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

    static void light(Pix px, Canvas c, float x, boolean red) {
        px.rect(c, x - 1, 78, 2, 46, 0xFF5A5F6A);
        px.box(c, x - 4, 64, 8, 19, 0xFF2A2E38);
        px.circle(c, x, 68, 2.2f, red ? 0xFFFF3A3A : 0xFF5A2A2A);
        px.circle(c, x, 73, 2.2f, 0xFF5A4A2A);
        px.circle(c, x, 78, 2.2f, red ? 0xFF234A2A : 0xFF3AE05A);
        px.rect(c, x - 18, 128, 2, 16, WHITE);
        for (int i = 0; i < 4; i++) px.rect(c, x - 6 + i * 4, 129, 2, 14, 0xFFEDEDED);
    }

    static void cone(Pix px, Canvas c, float x, float y, boolean down) {
        if (down) {
            px.poly(c, Pix.OUTLINE, x - 6, y - 1, x + 6, y - 5, x + 6, y + 1, x - 6, y + 1);
            px.poly(c, 0xFFFF7A1A, x - 5, y, x + 5, y - 4, x + 5, y, x - 5, y);
            return;
        }
        px.poly(c, Pix.OUTLINE, x - 5, y + 1, x - 1.5f, y - 13, x + 1.5f, y - 13, x + 5, y + 1);
        px.poly(c, 0xFFFF7A1A, x - 4, y, x - 1, y - 12, x + 1, y - 12, x + 4, y);
        px.rect(c, x - 2.5f, y - 7, 5, 2, WHITE);
        px.box(c, x - 6, y - 1, 12, 2, 0xFFFF7A1A);
    }

    static void puddle(Pix px, Canvas c, float x, float y) {
        px.oval(c, x, y, 14, 3.2f, 0xFF3C8AC8);
        px.oval(c, x - 3, y - 0.8f, 7, 1.2f, 0xFF9AD8F0);
    }

    static void pigeon(Pix px, Canvas c, float x, float y, float fly, float t) {
        if (fly < 0) {
            px.ball(c, x, y - 3, 2.8f, 0xFF9AA0B0);
            px.ball(c, x + 3, y - 6, 1.7f, 0xFF7A8090);
            px.rect(c, x + 4.5f, y - 6, 2, 1, 0xFFFFB02A);
            px.rect(c, x - 0.5f, y - 1, 1, 2, 0xFFE87A5A);
            return;
        }
        float fx = x + fly * 40, fy = y - 4 - fly * 50;
        float flap = (float) Math.sin(t * 25) * 4;
        px.ball(c, fx, fy, 2.6f, 0xFF9AA0B0);
        px.line(c, fx, fy, fx - 4, fy - 3 + flap, 2, 0xFFB8BECA);
        px.line(c, fx, fy, fx + 4, fy - 3 - flap, 2, 0xFFB8BECA);
    }

    // ---------------------------------------------------------------- car

    static void boyHead(Pix px, Canvas c, float cx, float cy) {
        px.ball(c, cx, cy, 3.8f, SKIN);
        px.rect(c, cx - 3.8f, cy - 4.2f, 7.6f, 2.8f, 0xFF6B4226);
        px.rect(c, cx + 0.5f, cy - 0.8f, 1, 1.4f, Pix.OUTLINE);
        px.rect(c, cx + 2, cy + 1.5f, 1.6f, 0.8f, 0xFFC0504A);
    }

    /** The taxi, faces right. cx is the middle, yb the bottom of the body (wheel centers). passenger -1 for none. */
    static void car(Pix px, Canvas c, float cx, float yb, float roll, float t, int passenger, boolean reverse, boolean blink) {
        float x0 = cx - 27;
        for (int i = 0; i < 2; i++) {
            float wx = x0 + (i == 0 ? 12 : 42);
            px.ball(c, wx, yb, 5.2f, 0xFF2A2E38);
            px.circle(c, wx, yb, 2.4f, 0xFFB8BECA);
            float a = roll;
            px.line(c, wx - (float) Math.cos(a) * 2.2f, yb - (float) Math.sin(a) * 2.2f, wx + (float) Math.cos(a) * 2.2f, yb + (float) Math.sin(a) * 2.2f, 1, 0xFF5A5F6A);
        }
        px.poly(c, Pix.OUTLINE, x0 + 8, yb - 9, x0 + 13, yb - 21, x0 + 40, yb - 21, x0 + 46, yb - 9);
        px.poly(c, YELLOW, x0 + 9, yb - 9, x0 + 14, yb - 20, x0 + 39, yb - 20, x0 + 44.5f, yb - 9);
        px.box(c, x0 + 15, yb - 18, 12, 8, SKY);
        px.box(c, x0 + 29, yb - 18, 11, 8, SKY);
        if (passenger >= 0) head(px, c, passenger, x0 + 21, yb - 14);
        boyHead(px, c, x0 + 35, yb - 14);
        px.roundBox(c, x0, yb - 11, 54, 9, 3, YELLOW);
        for (int i = 0; i < 18; i++) if (i % 2 == 0) px.rect(c, x0 + i * 3, yb - 6, 3, 2, Pix.OUTLINE);
        px.rect(c, x0 + 50, yb - 10, 4, 3, 0xFFFFF7B0);
        px.rect(c, x0, yb - 10, 2, 3, reverse ? WHITE : 0xFFE03030);
        px.box(c, x0 + 14, yb - 30, 26, 9, WHITE);
        px.text(c, "TÁXI", x0 + 27, yb - 29, 1, 0xFFFFD43B);
        if (blink) px.rect(c, x0 + 14, yb - 31, 26, 1, 0xFFFFFFFF);
    }
}
