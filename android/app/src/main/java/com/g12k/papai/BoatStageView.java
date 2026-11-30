package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the boat trip: sky, far coast, islands and lighthouses, the harbor with the statue, the sea lanes, the boat and the HUD. */
final class BoatStageView implements StageView {
    private static final float H = BoatStage.HORIZON;
    private static final SceneTheme.Mood MOOD = new SceneTheme.Mood();

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        BoatStage b = (BoatStage) s;
        int w = b.viewW;
        float t = b.time;
        sky(c, px, b, w);
        coast(c, px, b, w, t);
        landmarks(c, px, b, w, t);
        harbor(c, px, b, w, t);
        sea(c, px, b, w, t);
        nearSea(c, px, b, w, t);
        for (BoatStage.Obj o : b.objs) {
            if (o.kind == BoatStage.K_WAVE) BoatArt.wave(c, px, o.x - b.dist, t);
        }
        for (BoatStage.Obj o : b.objs) if (o.friend() && o.kind != BoatStage.K_GULL) one(c, px, b, o, t);
        boolean boatDone = false;
        int boatLane = nearest(b.by);
        for (int l = 0; l < 3; l++) {
            for (BoatStage.Obj o : b.objs) {
                if (o.lane == l && !o.friend() && o.kind != BoatStage.K_WAVE) one(c, px, b, o, t);
            }
            if (l == boatLane) {
                boat(c, px, b, t);
                boatDone = true;
            }
        }
        if (!boatDone) boat(c, px, b, t);
        for (BoatStage.Obj o : b.objs) if (o.kind == BoatStage.K_GULL) one(c, px, b, o, t);
        for (BoatStage.Pop p : b.pops) pop(c, px, b, p);
        labels(c, px, b, w);
        hud(c, px, b, w);
        arrows(c, px, b, w);
    }

    private static int nearest(float y) {
        int best = 0;
        for (int i = 1; i < 3; i++) if (Math.abs(BoatStage.LANE_Y[i] - y) < Math.abs(BoatStage.LANE_Y[best] - y)) best = i;
        return best;
    }

    private void sky(Canvas c, Pix px, BoatStage b, int w) {
        px.rect(c, 0, 0, w, 40, 0xFF63BEF2);
        px.rect(c, 0, 40, w, 30, 0xFF86D0F6);
        px.rect(c, 0, 70, w, H - 70 + 2, 0xFFB2E3FA);
        px.ball(c, w - 60, 40, 9, 0xFFFFE680);
        float off = b.dist * 0.1f;
        for (int i = (int) Math.floor(off / 100f) - 1; i < off / 100f + w / 100f + 2; i++) {
            int h = BoatArt.hash(i * 17);
            BoatArt.cloud(c, px, i * 100f - off + h % 40, 24 + h % 36, 0.8f + (h % 5) * 0.12f);
        }
    }

    /** Far sea scenery in layers: tiny sailboats and islands on the horizon, a shore with palms, rocks and buoys nearer. */
    private void coast(Canvas c, Pix px, BoatStage b, int w, float t) {
        // a pale haze of far land on the horizon
        float off = b.dist * 0.08f;
        for (int i = (int) Math.floor(off / 60f) - 1; i * 60f - off < w + 60; i++) {
            int h = BoatArt.hash(i * 5 + 3);
            if (h % 3 == 0) continue;
            px.oval(c, i * 60f - off + 30, H + 2, 26 + h % 12, 3 + h % 4, 0xFF9CC8D8);
        }
        ScenicArt.layer(c, px, SceneTheme.BOAT, SceneTheme.LAYER_FAR, w, b.dist, 0.1f, 96f, H + 3, 0.5f, t, MOOD, true);
        ScenicArt.layer(c, px, SceneTheme.BOAT, SceneTheme.LAYER_MID, w, b.dist, 0.28f, 150f, H + 7, 0.8f, t, MOOD, true);
    }

    private void nearSea(Canvas c, Pix px, BoatStage b, int w, float t) {
        ScenicArt.layer(c, px, SceneTheme.BOAT, SceneTheme.LAYER_NEAR, w, b.dist, 0.5f, 170f, H + 20, 1f, t, MOOD, true);
    }

    private void landmarks(Canvas c, Pix px, BoatStage b, int w, float t) {
        for (BoatStage.Landmark l : b.landmarks) {
            float x = l.x - BoatStage.ISLAND_PAR * b.dist;
            if (x < -60 || x > w + 60) continue;
            if (l.kind == BoatStage.ISLAND) BoatArt.island(c, px, x, H + 6, l.variant, t);
            else BoatArt.lighthouse(c, px, x, H + 5, t);
        }
    }

    /** The finale: the Statue of Liberty on its island with green hills and palms behind it (no city buildings at sea). */
    private void harbor(Canvas c, Pix px, BoatStage b, int w, float t) {
        float sx = b.statueX - b.cityPar * b.dist;
        if (sx > w + 140) return;
        float x0 = sx + 36;
        for (int i = 0; i < 9; i++) {
            int h = BoatArt.hash(i * 11 + 7);
            float x = x0 + i * 40f;
            if (x > w + 60 || x + 50 < -10) continue;
            px.oval(c, x + 20, H + 9, 34 + h % 12, 9 + (h >> 3) % 9, i % 2 == 0 ? 0xFF4FA860 : 0xFF3F9650);
            BoatArt.palm(c, px, x + 8 + h % 12, H + 8, 16 + (h >> 5) % 8, t + i);
        }
        px.rect(c, Math.max(0, x0 - 6), H + 8, w, 2, 0xFFF0D58C);
        BoatArt.statue(c, px, sx, H + 10, t);
    }

    private void sea(Canvas c, Pix px, BoatStage b, int w, float t) {
        px.rect(c, 0, H, w, 180 - H, 0xFF3FA9E0);
        px.rect(c, 0, 116, w, 64, 0xFF2F96D2);
        px.rect(c, 0, 150, w, 30, 0xFF2584C2);
        // wave strokes by lane, scrolling with the water
        for (int l = 0; l < 3; l++) {
            float y = BoatStage.LANE_Y[l] + 4;
            float cell = 26;
            float off = b.dist % (cell * 40);
            for (int i = (int) Math.floor(off / cell) - 1; i * cell - off < w + cell; i++) {
                int h = BoatArt.hash(i * 3 + l * 101 + (int) (b.dist / (cell * 40)) * 7);
                float x = i * cell - off + h % 14;
                float yy = y + (float) Math.sin(t * 2f + i + l) * 1.2f;
                px.rect(c, x, yy, 7 + h % 6, 1, 0x88FFFFFF);
            }
        }
        // horizon glitter: steady little sun marks that scroll with the water (no blinking)
        for (int i = 0; i < 6; i++) {
            float x = ((BoatArt.hash(i) % w) - b.dist * 0.6f) % w;
            if (x < 0) x += w;
            px.rect(c, x, H + 3 + i * 2, 3, 1, 0x99FFFFFF);
        }
    }

    private void one(Canvas c, Pix px, BoatStage b, BoatStage.Obj o, float t) {
        float sx = o.x - b.dist;
        if (sx < -50 || sx > b.viewW + 50) return;
        float wl = o.y + 1f + (float) Math.sin(t * 2f + o.ph) * 1.2f;
        switch (o.kind) {
            case BoatStage.K_BUOY:
                BoatArt.buoy(c, px, sx, wl, t + o.ph);
                break;
            case BoatStage.K_LOG:
                BoatArt.log(c, px, sx, wl, t + o.ph);
                break;
            case BoatStage.K_ROCK:
                BoatArt.rock(c, px, sx, o.y + 1f, o.variant == 1, t + o.ph);
                break;
            case BoatStage.K_WHALE:
                BoatArt.whale(c, px, sx, o.y + 1f, t + o.ph);
                break;
            case BoatStage.K_COIN:
                if (!o.taken) px.sprite(c, px.coin, sx - px.coin.getWidth() / 2f, o.y - px.coin.getHeight() / 2f + (float) Math.sin(t * 5 + o.ph) * 1.5f, 1);
                break;
            case BoatStage.K_FRUIT:
                if (!o.taken) {
                    Bitmap2.fruit(c, px, sx, o.y + (float) Math.sin(t * 3 + o.ph) * 1.5f, o.variant);
                }
                break;
            case BoatStage.K_CHEST:
                if (!o.taken) BoatArt.chest(c, px, sx, o.y + 4f, t + o.ph);
                break;
            case BoatStage.K_BOTTLE:
                if (!o.taken) BoatArt.bottle(c, px, sx, o.y + 6f, t + o.ph);
                break;
            case BoatStage.K_DOLPHIN: {
                float p = (o.age + o.ph) * 2.6f;
                float rise = Math.max(0f, (float) Math.sin(p));
                BoatArt.dolphin(c, px, sx, b.friendY(o), t, rise, Math.cos(p) > 0);
                break;
            }
            case BoatStage.K_GULL:
                BoatArt.gull(c, px, sx, b.friendY(o), t + o.ph);
                break;
            case BoatStage.K_TURTLE:
                BoatArt.turtle(c, px, sx, b.friendY(o), t + o.ph);
                break;
            default: {
                float p = (o.age + o.ph) % 2.4f;
                if (p < 0.9f) BoatArt.fish(c, px, sx, b.friendY(o), p < 0.45f);
                else px.oval(c, sx, o.y + 4, 4, 1, 0x88FFFFFF);
            }
        }
    }

    /** A tiny helper so the fruit bubble code stays out of the switch. */
    private static final class Bitmap2 {
        static void fruit(Canvas c, Pix px, float x, float y, int v) {
            android.graphics.Bitmap f = px.fruit[v % 4];
            px.sprite(c, f, x - f.getWidth() / 2f, y - f.getHeight() / 2f, 1);
        }
    }

    private void boat(Canvas c, Pix px, BoatStage b, float t) {
        if (b.blink > 0 && ((int) (b.blink * 12) % 2 == 0)) return;
        float jump = b.height;
        float wl = b.by + 2f + b.bob - jump;
        float tilt = (float) Math.cos(t * 2.3f) * 2.2f + (b.wobble > 0 ? (float) Math.sin(t * 30) * 7f * Math.min(1f, b.wobble) : 0f);
        if (b.height > 0f) tilt -= BoatStage.clampf(b.vh / 15f, -6f, 6f);
        float x = BoatStage.PX;
        px.oval(c, x, b.by + 5, 22, 3, 0x33000000);
        c.save();
        c.rotate(tilt, x, wl);
        BoatArt.Seat seat = BoatArt.seat(b.boat, x, wl);
        BoatArt.family(c, px, b.game, seat.x, seat.rail, t, b.waving());
        switch (b.boat) {
            case BoatStage.SPEEDBOAT:
                BoatArt.speedboat(c, px, x, wl, t);
                break;
            case BoatStage.SAILBOAT:
                BoatArt.sailboat(c, px, x, wl, t, 0.5f + 0.5f * (float) Math.sin(t * 0.7f));
                break;
            default:
                BoatArt.ferry(c, px, x, wl, t);
        }
        c.restore();
        // the bow wave and foam over the hull bottom
        float fw = b.boat == BoatStage.FERRY ? 30f : 22f;
        for (int i = -3; i <= 3; i++) {
            px.circle(c, x + i * fw / 3.5f, wl + 3 + (float) Math.sin(t * 6 + i) * 0.8f, 2.4f, BoatArt.FOAM);
        }
        if (jump > 1f) px.oval(c, x, b.by + 4, 18, 2, 0x66FFFFFF);
    }

    private void pop(Canvas c, Pix px, BoatStage b, BoatStage.Pop p) {
        float sx = p.x - b.dist;
        float u = p.age / 0.6f;
        if (p.type == 1) {
            for (int i = 0; i < 7; i++) {
                float a = (i - 3) * 0.5f;
                float yy = p.y - 6 - (float) Math.sin(Math.min(1f, u) * Math.PI) * (8 + (i % 3) * 4);
                px.circle(c, sx + a * 14 * u, yy + u * 4, 2f - u, 0xFFDDF4FF);
            }
        } else {
            px.sparkle(c, sx, p.y, u);
            if (p.type == 2) px.sparkle(c, sx, p.y - 4, u * 0.5f);
        }
    }

    private void labels(Canvas c, Pix px, BoatStage b, int w) {
        if (b.statueT > 0f) {
            float a = Math.min(1f, b.statueT / 0.6f);
            int y = 24;
            px.text(c, "ESTÁTUA DA LIBERDADE", w / 2f, y, 1, 0xFFFFFFFF);
            px.text(c, "NOVA YORK", w / 2f, y + 12, 2, 0xFFFFE04A);
            if (a < 0.2f) return;
        } else if (b.labelT > 0f) {
            float u = b.labelT / 2.4f;
            float y = 24 + (1f - Math.min(1f, u * 4f)) * -4f;
            px.text(c, b.labelEn, w / 2f, y, 2, 0xFFFFFFFF);
            px.text(c, b.labelEs, w / 2f, y + 17, 1, 0xFFFFE04A);
        }
    }

    private void hud(Canvas c, Pix px, BoatStage b, int w) {
        px.sprite(c, px.coin, 4, 3, 1);
        px.text(c, "x" + b.game.coins, 28, 4, 1, 0xFFFFE04A);
        float bw = Math.min(150, w - 130);
        float bx = (w - bw) / 2f - 10;
        px.box(c, bx, 6, bw, 5, 0xFF3C4A63);
        px.rect(c, bx, 6, bw * b.progress(), 5, 0xFF59C36A);
        px.rect(c, bx + bw - 1, 3, 2, 11, 0xFFFFFFFF);
        px.ball(c, bx + bw * b.progress(), 8.5f, 3, b.boat == BoatStage.FERRY ? 0xFF2D3F63 : BoatArt.RED);
    }

    private void arrows(Canvas c, Pix px, BoatStage b, int w) {
        if (!b.showArrows()) return;
        float pulse = (float) Math.sin(b.time * 6);
        float x = BoatStage.PX;
        arrow(c, px, x, Math.max(44f, b.boatY() - 34f), -1, pulse);
        px.hand(c, x + 26, 140f + ((b.time % 1.2f) < 0.3f ? 4f : 0f));
    }

    private void arrow(Canvas c, Pix px, float x, float y, int dir, float pulse) {
        float yy = y + dir * pulse * 2f;
        px.poly(c, Pix.OUTLINE, x - 11, yy + dir * 6 + 1, x + 11, yy + dir * 6 + 1, x, yy - dir * 8 - 1);
        px.poly(c, 0xFFFFE04A, x - 9, yy + dir * 6, x + 9, yy + dir * 6, x, yy - dir * 7);
    }
}
