package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the city ride: parallax skyline, shops with painted signs, a park, a bike lane, the vehicle with its riders, the HUD. */
final class CityRideStageView implements StageView {
    static final float SIDE_BASE = 122f, ROAD_Y = 124f, LANE_TOP = 143f, LANE_BOTTOM = 168f, GY = 158f;
    static final int[] WALLS = {0xFFF2D6A8, 0xFFBFE0F0, 0xFFF4B8B8, 0xFFCFEBC0, 0xFFE8C8F0, 0xFFF8E48A};
    static final int[] AWNINGS = {0xFFE04848, 0xFF4A7BE0, 0xFF4CB85A, 0xFFE8A030, 0xFFB05AC8};
    static final int[] SHOP_WALL = {0xFFFFE0B0, 0xFFB8E0F8, 0xFFFFC8C8};

    @Override
    public void draw(Canvas c, Pix px, Stage st) {
        CityRideStage s = (CityRideStage) st;
        int w = s.viewW;
        float cam = s.x - s.riderScreenX();
        sky(c, px, s, w, cam);
        skyline(c, px, w, cam);
        frontRow(c, px, s, w, cam);
        road(c, px, s, w, cam);
        laneThings(c, px, s, w, cam);
        rider(c, px, s, cam);
        effects(c, px, s, w, cam);
        hud(c, px, s, w);
        wordCard(c, px, s, w);
        hints(c, px, s, w);
    }

    private static float sx(float wx, float cam) {
        return wx - cam;
    }

    // ---------------------------------------------------------------- background

    private void sky(Canvas c, Pix px, CityRideStage s, int w, float cam) {
        px.rect(c, 0, 0, w, 40, 0xFF6EC0F0);
        px.rect(c, 0, 40, w, 40, 0xFF92D4F6);
        px.rect(c, 0, 80, w, 44, 0xFFBDE6F8);
        px.circle(c, w - 54, 46, 9, 0xFFFFE27A);
        float cc = cam * 0.08f;
        for (int i = (int) Math.floor(cc / 120f) - 1; i < (cc + w) / 120f + 1; i++) {
            float x = i * 120f + CityRideArt.hash(i) % 50 - cc;
            float y = 36 + CityRideArt.hash(i + 77) % 24;
            px.oval(c, x, y, 16, 5, WHITE());
            px.oval(c, x + 10, y - 4, 10, 5, WHITE());
        }
    }

    private static int WHITE() {
        return 0xFFFFFFFF;
    }

    private void skyline(Canvas c, Pix px, int w, float cam) {
        float far = cam * 0.2f;
        for (int i = (int) Math.floor(far / 24f) - 1; i < (far + w) / 24f + 1; i++) {
            int hgt = 28 + CityRideArt.hash(i) % 40;
            float x = i * 24f - far;
            px.rect(c, x, SIDE_BASE - hgt, 22, hgt, i % 2 == 0 ? 0xFFA9C4DC : 0xFFB8CFE4);
            for (int r = 0; r < hgt / 12; r++) px.rect(c, x + 4, SIDE_BASE - hgt + 4 + r * 10, 4, 4, 0xFFD8EAF6);
        }
        float mid = cam * 0.45f;
        for (int i = (int) Math.floor(mid / 34f) - 1; i < (mid + w) / 34f + 1; i++) {
            int h = CityRideArt.hash(i * 3 + 1);
            int hgt = 36 + h % 36;
            float x = i * 34f - mid;
            int col = WALLS[h % WALLS.length];
            px.box(c, x, SIDE_BASE - hgt, 31, hgt, col);
            for (int r = 0; r < (hgt - 6) / 11; r++) {
                for (int q = 0; q < 3; q++) px.rect(c, x + 4 + q * 9, SIDE_BASE - hgt + 5 + r * 11, 5, 6, 0xFF9AD8F0);
            }
            if (h % 3 == 0) px.rect(c, x + 14, SIDE_BASE - hgt - 8, 2, 8, 0xFF5A5F6A);
        }
    }

    private boolean nearLandmark(CityRideStage s, float wx, float gap) {
        for (CityRideStage.Landmark l : s.landmarks) if (Math.abs(l.x - wx) < gap) return true;
        return false;
    }

    private void frontRow(Canvas c, Pix px, CityRideStage s, int w, float cam) {
        px.rect(c, 0, SIDE_BASE, w, ROAD_Y - SIDE_BASE + 2, 0xFFC9C3B8);
        for (int i = (int) Math.floor(cam / 20f) - 1; i < (cam + w) / 20f + 1; i++) px.rect(c, i * 20f - cam, SIDE_BASE, 1, 4, 0xFFB0AA9E);
        for (int i = Math.max(0, (int) Math.floor(cam / 66f) - 1); i < (cam + w) / 66f + 1; i++) {
            int h = CityRideArt.hash(i * 7 + 5);
            float wx = i * 66f + 36 + h % 10;
            float x = sx(wx, cam);
            if (x < -40 || x > w + 40 || nearLandmark(s, wx, 64) || wx > s.len - 50) continue;
            if (h % 5 == 0) {
                for (int k = -1; k <= 1; k += 2) {
                    px.rect(c, x + k * 12 - 1.5f, SIDE_BASE - 20, 3, 20, CityRideArt.BROWN);
                    px.ball(c, x + k * 12, SIDE_BASE - 24, 8, k < 0 ? CityRideArt.GREEN : 0xFF2E9A44);
                }
            } else {
                float sw = 40 + h % 12, sh = 36 + h % 14;
                CityRideArt.shop(px, c, x, SIDE_BASE, sw, sh, SHOP_WALL[h % SHOP_WALL.length], AWNINGS[(h >> 4) % AWNINGS.length], -1, (h >> 8) % 4);
            }
        }
        for (CityRideStage.Landmark l : s.landmarks) {
            float x = sx(l.x, cam);
            if (x < -60 || x > w + 60) continue;
            switch (l.id) {
                case CityRideStage.L_BUS:
                    CityRideArt.parkedBus(px, c, x, ROAD_Y + 10);
                    break;
                case CityRideStage.L_TRUCK:
                    CityRideArt.parkedTruck(px, c, x, ROAD_Y + 10);
                    break;
                case CityRideStage.L_PARK:
                    CityRideArt.park(px, c, x, SIDE_BASE);
                    break;
                case CityRideStage.L_LIGHT:
                    CityRideArt.trafficLight(px, c, x, ROAD_Y + 4, s.time);
                    break;
                default:
                    CityRideArt.shop(px, c, x, SIDE_BASE, 52, 46, 0xFFFFD0A0, AWNINGS[l.id % AWNINGS.length], l.id, 0);
                    break;
            }
            if (l.shown && s.wordT > 0 && s.wordId == l.id) px.poly(c, 0xFFFFE27A, x - 4, 60 + (float) Math.sin(s.time * 6) * 2, x + 4, 60 + (float) Math.sin(s.time * 6) * 2, x, 66 + (float) Math.sin(s.time * 6) * 2);
        }
    }

    private void road(Canvas c, Pix px, CityRideStage s, int w, float cam) {
        px.rect(c, 0, ROAD_Y, w, 56, 0xFF5A5F6A);
        px.rect(c, 0, ROAD_Y, w, 2, 0xFF7A7F8A);
        for (int i = (int) Math.floor(cam / 40f) - 1; i < (cam + w) / 40f + 1; i++) px.rect(c, i * 40f - cam, 134, 20, 2, 0xFFF4F0D0);
        // the bike lane
        px.rect(c, 0, LANE_TOP, w, LANE_BOTTOM - LANE_TOP, 0xFF4E8F5A);
        px.rect(c, 0, LANE_TOP, w, 1, 0xFFF4F0F0);
        px.rect(c, 0, LANE_BOTTOM, w, 1, 0xFFF4F0F0);
        for (int i = (int) Math.floor(cam / 90f) - 1; i < (cam + w) / 90f + 1; i++) CityRideArt.laneBike(px, c, i * 90f + 45 - cam, 154);
        px.rect(c, 0, LANE_BOTTOM + 1, w, 12, 0xFF6CCB5A);
        px.rect(c, 0, LANE_BOTTOM + 1, w, 1, Pix.OUTLINE);
        // the finish: a banner across the lane
        float fx = sx(s.len, cam);
        if (fx > -20 && fx < w + 20) {
            px.rect(c, fx - 2, 100, 3, LANE_BOTTOM - 100, 0xFFE8E8F0);
            px.rect(c, fx + 12, 100, 3, LANE_BOTTOM - 100, 0xFFE8E8F0);
            for (int i = 0; i < 7; i++) for (int j = 0; j < 2; j++) px.rect(c, fx - 2 + i * 2.6f, 100 + j * 3, 2.6f, 3, (i + j) % 2 == 0 ? Pix.OUTLINE : 0xFFFFFFFF);
            for (int j = 0; j < 12; j++) px.rect(c, fx + 4, LANE_TOP + j * 2, 3, 2, j % 2 == 0 ? Pix.OUTLINE : 0xFFFFFFFF);
        }
    }

    // ---------------------------------------------------------------- lane

    private void laneThings(Canvas c, Pix px, CityRideStage s, int w, float cam) {
        for (CityRideStage.Ramp r : s.ramps) {
            float x = sx(r.x, cam);
            if (x > -40 && x < w + 40) CityRideArt.ramp(px, c, x, GY + 2);
        }
        for (CityRideStage.Pigeon g : s.pigeons) {
            float x = sx(g.x, cam);
            if (x > -40 && x < w + 40) CityRideArt.pigeon(px, c, x, 130, g.fly, s.time);
        }
        for (CityRideStage.Obstacle o : s.obstacles) {
            float x = sx(o.x, cam);
            if (x < -40 || x > w + 40) continue;
            switch (o.kind) {
                case CityRideStage.CONE:
                    CityRideArt.cone(px, c, x, GY, o.done && s.crushable(o));
                    break;
                case CityRideStage.POTHOLE:
                    CityRideArt.pothole(px, c, x, GY);
                    break;
                case CityRideStage.PUDDLE:
                    CityRideArt.puddle(px, c, x, GY);
                    break;
                case CityRideStage.SKATER:
                    CityRideArt.skater(px, c, x, GY, o.doneT, o.done, s.time);
                    break;
                case CityRideStage.BOX:
                    CityRideArt.box(px, c, x, GY, o.done);
                    break;
                default:
                    CityRideArt.junkCar(px, c, x, GY, o.done);
                    break;
            }
        }
        for (CityRideStage.Pickup p : s.pickups) {
            if (p.taken) continue;
            float x = sx(p.x, cam);
            if (x < -10 || x > w + 10) continue;
            float bob = (float) Math.sin(s.time * 6 + p.x * 0.1f) * 1.2f;
            float y = GY - p.y + bob;
            if (p.kind == CityRideStage.FRUIT) px.sprite(c, px.fruit[p.fruit], x - px.fruit[p.fruit].getWidth() / 2f, y - px.fruit[p.fruit].getHeight() / 2f, 1);
            else if (p.kind == CityRideStage.STAR) px.sprite(c, px.star, x - px.star.getWidth() / 2f, y - px.star.getHeight() / 2f, 1);
            else px.sprite(c, px.coin, x - px.coin.getWidth() / 2f, y - px.coin.getHeight() / 2f, 1);
        }
    }

    private void rider(Canvas c, Pix px, CityRideStage s, float cam) {
        float x = s.riderScreenX();
        px.oval(c, x, GY + 1.5f, Math.max(8f, 20f - s.h * 0.2f), 2.6f, 0x44000000);
        boolean hidden = s.invuln > 0 && s.wobbleT <= 0 && ((int) (s.time * 14)) % 2 == 0;
        if (!hidden) CityRideArt.ride(px, c, s, x, GY);
        if (s.finished()) px.sparkle(c, x, GY - 30, (s.finishedTime * 1.5f) % 1f);
    }

    private void effects(Canvas c, Pix px, CityRideStage s, int w, float cam) {
        float x = s.riderScreenX();
        if (s.splashT > 0) {
            float k = 1f - s.splashT / 0.7f;
            for (int i = 0; i < 8; i++) {
                float a = 0.3f + i * 0.35f;
                float dx = (float) Math.cos(a) * (6 + k * 18);
                float dy = -(float) Math.sin(a) * (4 + k * 16) + k * k * 16;
                px.circle(c, x + dx - 4, GY - 2 + dy, 1.6f, 0xFF9AD8F6);
            }
        }
        if (s.crashT > 0) {
            float k = 1f - s.crashT / 0.6f;
            px.text(c, "CRASH!", x + 10, 70 - k * 12, 2, 0xFFFF9A4A);
            for (int i = 0; i < 6; i++) {
                float a = i * 1.05f;
                px.rect(c, x + 28 + (float) Math.cos(a) * (6 + k * 20), GY - 10 + (float) Math.sin(a) * (4 + k * 10) + k * k * 14, 3, 3, 0xFFC9975A);
            }
        }
        if (s.burstT > 0) px.sparkle(c, x + 4, GY - 34, 1f - s.burstT / 0.8f);
        if (s.vehicle == CityRideStage.MOTORBIKE && s.speed > 5) {
            for (int i = 0; i < 3; i++) {
                float k = (s.time * 3 + i * 0.33f) % 1f;
                px.circle(c, x - 22 - k * 12, GY - 8 - k * 4 - s.h, 1.2f + k * 2f, 0xFFD8DCE4);
            }
        }
        for (CityRideStage.Pop p : s.pops) {
            float px0 = Math.max(26, Math.min(w - 36, sx(p.x, cam)));
            px.text(c, p.text, px0, p.y - p.t * 22, 1, p.color);
        }
    }

    // ---------------------------------------------------------------- HUD

    private void hud(Canvas c, Pix px, CityRideStage s, int w) {
        px.sprite(c, px.coin, 3, 2, 1);
        String coins = String.valueOf(s.game.coins);
        px.text(c, coins, 24 + Pix.textWidth(coins, 1) / 2f, 5, 1, 0xFFFFE27A);
        if (s.stars > 0) {
            px.sprite(c, px.star, 56, 3, 1);
            px.text(c, "x" + s.stars, 76, 5, 1, Pix.WHITE);
        }
        float mx = 4, mw = w - 38, my = 14;
        px.roundBox(c, mx, my, mw, 8, 3, 0xFF3A3F4A);
        float fill = (mw - 4) * s.progress();
        if (fill > 1) px.round(c, mx + 2, my + 2, fill, 4, 2, 0xFF4CD860);
        for (CityRideStage.Landmark l : s.landmarks) {
            float lx = mx + 2 + (mw - 4) * (l.x / s.len);
            px.rect(c, lx, my + 1, 1, 6, l.shown ? 0xFFFFE27A : 0xFF6A707C);
        }
        float vx = mx + 2 + fill;
        px.ball(c, vx, my + 4, 3.2f, vehicleColor(s));
        px.rect(c, mx + mw - 4, my - 3, 1, 6, WHITE());
        px.rect(c, mx + mw - 3, my - 3, 4, 3, 0xFFFF4A4A);
    }

    static int vehicleColor(CityRideStage s) {
        switch (s.vehicle) {
            case CityRideStage.BIKE:
                return CityRideArt.RED;
            case CityRideStage.TRICYCLE:
                return 0xFFE8A030;
            case CityRideStage.MOTORBIKE:
                return 0xFFE8A030;
            case CityRideStage.MONSTER_TRUCK:
                return CityRideArt.BLUE;
            default:
                return s.paint == 0 ? 0xFFD62828 : 0xFF7E8DA8;
        }
    }

    private void wordCard(Canvas c, Pix px, CityRideStage s, int w) {
        if (s.wordT <= 0 || s.wordId < 0) return;
        String en = CityRideStage.EN[s.wordId], es = CityRideStage.ES[s.wordId];
        float k = Math.min(1f, (3.2f - s.wordT) / 0.25f);
        float tw = Math.max(Pix.textWidth(en, 2), Pix.textWidth(es, 1));
        float pw = tw + 36, cx = (w - 30) / 2f, y = 32 - 30 * (1 - k);
        float x = cx - pw / 2f;
        px.roundBox(c, x, y, pw, 27, 5, 0xFF3A2E5A);
        px.roundBox(c, x + 3, y + 4, 19, 19, 3, 0xFFFFFFFF);
        CityRideArt.icon(px, c, s.wordId, x + 12.5f, y + 13.5f, 16);
        float tx = x + 26 + (pw - 28) / 2f;
        px.text(c, en, tx, y + 3, 2, 0xFFFFFFFF);
        px.text(c, es, tx, y + 18, 1, 0xFFFFE27A);
    }

    private void hints(Canvas c, Pix px, CityRideStage s, int w) {
        boolean show = s.time < 6f || (s.idle > 2.5f && !s.finished());
        if (!show || s.hold) return;
        float pulse = (float) Math.abs(Math.sin(s.time * 4));
        float rx = w * 0.75f, lx = w * 0.25f;
        float y = 171;
        px.rect(c, w / 2f, 169, w / 2f, 11, 0x30FFFFFF);
        px.rect(c, 0, 169, w / 2f, 11, 0x20FFFFFF);
        px.rect(c, w / 2f, 169, 1, 11, 0x55FFFFFF);
        // go: arrow to the right
        float a = rx - 22 + pulse * 6;
        px.poly(c, Pix.OUTLINE, a - 1, y - 3, a + 19, y - 3, a + 19, y - 6, a + 31, y, a + 19, y + 6, a + 19, y + 3, a - 1, y + 3);
        px.poly(c, 0xFF4CD860, a, y - 2, a + 20, y - 2, a + 20, y - 4.5f, a + 29, y, a + 20, y + 4.5f, a + 20, y + 2, a, y + 2);
        px.hand(c, rx + 18, y - 4 - pulse * 3);
        // jump: arrow up
        float up = pulse * 3;
        px.poly(c, Pix.OUTLINE, lx - 10, y + 5 - up, lx - 10, y - 1 - up, lx - 13, y - 1 - up, lx - 6, y - 9 - up, lx + 1, y - 1 - up, lx - 2, y - 1 - up, lx - 2, y + 5 - up);
        px.poly(c, 0xFFFFD43B, lx - 9, y + 4 - up, lx - 9, y - up, lx - 11.5f, y - up, lx - 6, y - 7.5f - up, lx - 0.5f, y - up, lx - 3, y - up, lx - 3, y + 4 - up);
        px.hand(c, lx + 12, y - 4 + pulse * 2);
    }
}
