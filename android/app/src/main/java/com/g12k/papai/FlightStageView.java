package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the flight: sky, three parallax layers, the ground strip, the obstacles, the aircraft and the HUD. */
final class FlightStageView implements StageView {
    private static final int GRAY = 0xFF4A4D55;
    /** The chapter (day, sunset, night) at the camera: only the helicopter changes it, the plane stays in the day. */
    private final SceneTheme.Mood mood = new SceneTheme.Mood();

    private static final float[] ZERO = {0f};

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        FlightStage f = (FlightStage) s;
        int w = f.viewW;
        float t = f.time;
        if (f.helicopter) mood.at(f.worldX(), f.zoneStart);
        else mood.at(0f, ZERO);
        if (f.helicopter) {
            ScenicArt.heliSky(c, px, mood, w, f.dist, t);
            ScenicArt.layer(c, px, SceneTheme.HELI, SceneTheme.LAYER_FAR, w, f.dist, 0.2f, 26f, FlightStage.GY + 2, 1f, t, mood, false);
            ScenicArt.layer(c, px, SceneTheme.HELI, SceneTheme.LAYER_MID, w, f.dist, 0.5f, 46f, FlightStage.GY + 2, 1f, t, mood, false);
            ScenicArt.layer(c, px, SceneTheme.HELI, SceneTheme.LAYER_NEAR, w, f.dist, 0.8f, 70f, FlightStage.GY + 1, 1f, t, mood, true);
        } else {
            sky(c, px, f, w);
            far(c, px, f, w);
            mid(c, px, f, w, t);
        }
        ground(c, px, f, w);
        airport(c, px, f, w, t);
        objects(c, px, f, w, t);
        guide(c, px, f, w);
        if (f.helicopter) targets(c, px, f, t);
        aircraft(c, px, f, t);
        if (f.helicopter) shots(c, px, f, t);
        for (FlightStage.Pop p : f.pops) {
            float sx = p.x - f.dist;
            px.sparkle(c, sx, p.y, p.age / 0.6f);
            if (p.star) px.sparkle(c, sx, p.y, p.age / 0.6f * 0.5f);
        }
        for (FlightStage.Obj o : f.objs) {
            if (o.bolt()) {
                c.drawColor(0x40FFFFFF);
                break;
            }
        }
        smoke(c, px, f);
        label(c, px, f, w);
        hud(c, px, f, w);
        if (f.helicopter) shootHud(c, px, f, w, t);
        arrows(c, px, f, w);
        messages(c, px, f, w);
    }

    private void sky(Canvas c, Pix px, FlightStage f, int w) {
        px.rect(c, 0, 0, w, 60, 0xFF63BEF2);
        px.rect(c, 0, 60, w, 40, 0xFF86D0F6);
        px.rect(c, 0, 100, w, 80, 0xFFB2E3FA);
        px.ball(c, w - 52, 38, 9, 0xFFFFE680);
        // slow clouds
        float off = f.dist * 0.12f;
        for (int i = (int) Math.floor(off / 90f) - 1; i < off / 90f + w / 90f + 2; i++) {
            int h = FlightArt.hash(i * 31);
            float x = i * 90f - off + h % 40;
            float y = 24 + h % 50;
            px.oval(c, x, y, 18, 6, 0xCCFFFFFF);
            px.oval(c, x + 9, y - 4, 10, 6, 0xCCFFFFFF);
        }
    }

    private void far(Canvas c, Pix px, FlightStage f, int w) {
        final int cell = 24;
        float off = f.dist * 0.25f;
        for (int i = (int) Math.floor(off / cell); i * cell - off < w + cell; i++) {
            float x = i * cell - off;
            int h = FlightArt.hash(i);
            int z = f.zoneAt(x + f.dist);
            float base = FlightStage.GY - 4;
            switch (z) {
                case FlightStage.CITY:
                    px.rect(c, x, base - 22 - h % 30, cell - 2, 40, 0xFF9DB4D2);
                    break;
                case FlightStage.FOREST:
                    px.circle(c, x + 10, base - 4, 14 + h % 6, 0xFF5BA866);
                    break;
                case FlightStage.BEACH:
                    px.rect(c, x, 120, cell, 40, 0xFF4FB0E6);
                    if (h % 3 == 0) px.rect(c, x + 6, 122 + h % 9, 8, 1, 0xFFBFE9FB);
                    break;
                case FlightStage.FARM:
                    px.oval(c, x + 12, base + 4, 30, 14 + h % 10, 0xFFA8D664);
                    break;
                default:
                    px.poly(c, 0xFF9AA4C4, x - 12, base + 6, x + 12, base - 38 - h % 30, x + 36, base + 6);
                    px.poly(c, 0xFFFFFFFF, x + 12, base - 38 - h % 30, x + 18, base - 28 - h % 30, x + 12, base - 31 - h % 30, x + 6, base - 28 - h % 30);
            }
        }
    }

    private void mid(Canvas c, Pix px, FlightStage f, int w, float t) {
        final int cell = 40;
        float off = f.dist * 0.55f;
        float base = FlightStage.GY + 2;
        for (int i = (int) Math.floor(off / cell) - 1; i * cell - off < w + cell; i++) {
            float x = i * cell - off;
            int h = FlightArt.hash(i + 777);
            int z = f.zoneAt(x + f.dist);
            switch (z) {
                case FlightStage.CITY:
                    float bh = 16 + h % 26;
                    px.box(c, x + 4, base - bh, 24, bh, 0xFF7C93B6);
                    for (float wy = base - bh + 4; wy < base - 4; wy += 6) {
                        px.rect(c, x + 8, wy, 3, 3, 0xFFFFF2A0);
                        px.rect(c, x + 19, wy, 3, 3, 0xFFD7E3F5);
                    }
                    break;
                case FlightStage.FOREST:
                    px.rect(c, x + 14, base - 8, 3, 8, 0xFF7A4E2C);
                    px.ball(c, x + 15, base - 14 - h % 6, 9, 0xFF3C9A48);
                    break;
                case FlightStage.BEACH:
                    px.rect(c, x, base - 22, cell, 22, 0xFF5FBDF0);
                    for (int k = 0; k < 3; k++) {
                        float wx = x + k * 13 + (float) Math.sin(t * 2 + k + i) * 2;
                        px.rect(c, wx, base - 14 + k * 4, 7, 1, 0xFFFFFFFF);
                    }
                    if (h % 6 == 0) boat(c, px, x + 12, base - 20 + (float) Math.sin(t * 2 + i) * 1.5f);
                    if (h % 6 == 3) surfer(c, px, x + 14, base - 12 + (float) Math.sin(t * 3 + i) * 1.5f);
                    break;
                case FlightStage.FARM:
                    if (h % 4 == 0) {
                        px.box(c, x + 6, base - 20, 26, 20, 0xFFD2574A);
                        px.poly(c, 0xFF9C3A32, x + 4, base - 20, x + 19, base - 30, x + 34, base - 20);
                    } else {
                        px.rect(c, x, base - 6, cell, 2, 0xFF8A5A32);
                        for (int k = 0; k < 4; k++) px.rect(c, x + k * 10, base - 9, 2, 9, 0xFF8A5A32);
                    }
                    break;
                default:
                    px.poly(c, 0xFF3F7A4E, x + 12, base, x + 18, base - 18 - h % 8, x + 24, base);
                    px.poly(c, 0xFF2F6A40, x + 5, base, x + 10, base - 12, x + 15, base);
            }
        }
    }

    private void boat(Canvas c, Pix px, float x, float y) {
        px.poly(c, Pix.OUTLINE, x - 8, y, x + 9, y, x + 6, y + 5, x - 5, y + 5);
        px.poly(c, 0xFFE8503A, x - 7, y + 1, x + 8, y + 1, x + 5, y + 4, x - 4, y + 4);
        px.rect(c, x, y - 10, 1, 10, Pix.OUTLINE);
        px.poly(c, 0xFFFFFFFF, x + 2, y - 10, x + 8, y - 1, x + 2, y - 1);
    }

    private void surfer(Canvas c, Pix px, float x, float y) {
        px.oval(c, x, y + 3, 9, 2, 0xFFF5B342);
        px.rect(c, x - 1, y - 4, 2, 6, 0xFFE8503A);
        px.ball(c, x, y - 6, 2, 0xFFF6CCA6);
    }

    private void ground(Canvas c, Pix px, FlightStage f, int w) {
        float gy = FlightStage.GY;
        for (int sx = 0; sx < w; sx += 4) {
            float wx = sx + f.dist;
            int z = f.zoneAt(wx);
            int col, top;
            switch (z) {
                case FlightStage.CITY:
                    col = 0xFF6B6F7A;
                    top = 0xFF8A8E99;
                    break;
                case FlightStage.FOREST:
                    col = 0xFF3E8E41;
                    top = 0xFF58B05A;
                    break;
                case FlightStage.BEACH:
                    col = 0xFFF0D58C;
                    top = 0xFFFBE8A8;
                    break;
                case FlightStage.FARM:
                    col = ((int) Math.floor(wx / 24f) % 2 == 0) ? 0xFF8CC152 : 0xFFD9B84A;
                    top = 0xFF9ED35E;
                    break;
                default:
                    col = 0xFF6E8F5A;
                    top = 0xFF8AAE72;
            }
            if (f.helicopter) {
                col = ScenicArt.tint(col, mood);
                top = ScenicArt.tint(top, mood);
            }
            px.rect(c, sx, gy, 4, 30, col);
            px.rect(c, sx, gy, 4, 3, top);
            if (z == FlightStage.CITY && ((int) Math.floor(wx / 16f)) % 2 == 0) px.rect(c, sx, gy + 15, 4, 1, 0xFFFFE680);
            if (z == FlightStage.FOREST) {
                float rv = gy + 16 + (float) Math.sin(wx * 0.05f) * 4;
                px.rect(c, sx, rv, 4, 7, 0xFF3DA9F5);
                px.rect(c, sx, rv, 4, 1, 0xFFBFE9FB);
            }
            if (z == FlightStage.BEACH) px.rect(c, sx, gy - 3, 4, 3, 0xFF6FC6F5);
        }
        px.rect(c, 0, gy + 29, w, 1, Pix.OUTLINE);
    }

    private void airport(Canvas c, Pix px, FlightStage f, int w, float t) {
        if (f.helicopter) {
            pad(c, px, 70f - f.dist, w, t);
            pad(c, px, f.padX - f.dist, w, t);
            return;
        }
        runway(c, px, -400f - f.dist, 650f - f.dist, w);
        runway(c, px, f.runwayX - f.dist, f.runwayX + FlightStage.RUNWAY_LEN - f.dist, w);
        threshold(c, px, f.runwayX - f.dist, w);
    }

    private void runway(Canvas c, Pix px, float x0, float x1, int w) {
        float gy = FlightStage.GY;
        if (x1 < 0 || x0 > w) return;
        float a = Math.max(x0, -10), b = Math.min(x1, w + 10);
        px.rect(c, a, gy - 1, b - a, 12, GRAY);
        px.rect(c, a, gy - 1, b - a, 1, 0xFFFFFFFF);
        for (float x = x0 + 8; x < x1 - 10; x += 26) {
            if (x > -20 && x < w) px.rect(c, x, gy + 5, 12, 2, 0xFFFFFFFF);
        }
        for (float x = x0; x < x1; x += 40) {
            if (x > -10 && x < w) px.rect(c, x, gy + 11, 2, 2, 0xFFFFE04A);
        }
    }

    /** The numbers and bars at the start of the runway. */
    private void threshold(Canvas c, Pix px, float x, int w) {
        if (x < -60 || x > w + 20) return;
        float gy = FlightStage.GY;
        for (int i = 0; i < 4; i++) px.rect(c, x + 4 + i * 4, gy + 1, 2, 8, 0xFFFFFFFF);
        for (int i = 0; i < 5; i++) px.rect(c, x - 14 + (i % 2) * 4, gy - 2 + i * 3, 3, 2, 0xFFFFE04A);
    }

    private void pad(Canvas c, Pix px, float cx, int w, float t) {
        if (cx < -60 || cx > w + 60) return;
        float top = FlightStage.PAD_TOP;
        px.box(c, cx - 36, top, 72, FlightStage.GY + 3 - top, 0xFFB8A6C9);
        for (float wy = top + 8; wy < FlightStage.GY - 6; wy += 9) {
            for (float wx = cx - 30; wx < cx + 28; wx += 12) px.rect(c, wx, wy, 6, 4, 0xFFFFF2A0);
        }
        px.rect(c, cx - 36, top - 2, 72, 3, 0xFF8A8E99);
        px.oval(c, cx, top - 1, 20, 3, 0xFF4A4D55);
        px.rect(c, cx - 8, top - 3, 2, 5, 0xFFFFFFFF);
        px.rect(c, cx + 6, top - 3, 2, 5, 0xFFFFFFFF);
        px.rect(c, cx - 6, top - 1, 12, 1, 0xFFFFFFFF);
        px.rect(c, cx + 30, top - 8, 1, 7, Pix.OUTLINE);
        px.rect(c, cx + 29, top - 10, 3, 3, 0xFFE84040);
    }

    private void objects(Canvas c, Pix px, FlightStage f, int w, float t) {
        for (int pass = 0; pass < 3; pass++) {
            for (FlightStage.Obj o : f.objs) {
                float sx = o.x - f.dist;
                if (sx < -50 || sx > w + 50 || o.taken) continue;
                boolean deco = o.kind >= FlightStage.K_COW;
                boolean pick = o.kind >= FlightStage.K_COIN && !deco;
                if (pass == 0 && !deco) continue;
                if (pass == 1 && deco) continue;
                if (pass == 1 && !o.ground()) continue;
                if (pass == 2 && (o.ground() || deco)) continue;
                one(c, px, o, sx, t, pick);
            }
        }
    }

    private void one(Canvas c, Pix px, FlightStage.Obj o, float sx, float t, boolean pick) {
        float top = o.y - o.hh;
        switch (o.kind) {
            case FlightStage.K_BUILDING:
                FlightArt.building(c, px, sx - o.hw - 2, top, o.hw * 2 + 4, o.len, o.variant, (int) o.x, mood, t);
                break;
            case FlightStage.K_TREE:
                FlightArt.tree(c, px, sx, top - 2, o.len, o.variant);
                break;
            case FlightStage.K_PALM:
                FlightArt.palm(c, px, sx, top - 4, o.len, t);
                break;
            case FlightStage.K_SILO:
                FlightArt.silo(c, px, sx - o.hw, top - 4, o.hw * 2);
                break;
            case FlightStage.K_BARN:
                FlightArt.barn(c, px, sx - o.hw - 2, top - 4, o.hw * 2 + 4);
                break;
            case FlightStage.K_PEAK:
                FlightArt.peak(c, px, sx, top - 2, o.len, o.hw * 2 + 14);
                break;
            case FlightStage.K_BIRD:
            case FlightStage.K_GULL:
                FlightArt.bird(c, px, sx, o.y, t + o.ph, o.kind == FlightStage.K_GULL);
                break;
            case FlightStage.K_BALLOON:
                FlightArt.balloon(c, px, sx, o.y, o.variant);
                break;
            case FlightStage.K_KITE:
                FlightArt.kite(c, px, sx, o.y, o.variant, FlightStage.GY, t);
                break;
            case FlightStage.K_STORM:
                FlightArt.storm(c, px, o, sx);
                break;
            case FlightStage.K_CRANE:
                crane(c, px, sx, o.len, t);
                break;
            case FlightStage.K_BRIDGE:
                bridge(c, px, sx, o.len, o.hw);
                break;
            case FlightStage.K_RING:
                ring(c, px, sx, o.y, o.hh, t);
                break;
            case FlightStage.K_COIN:
                px.sprite(c, px.coin, sx - px.coin.getWidth() / 2f, o.y - px.coin.getHeight() / 2f, 1);
                break;
            case FlightStage.K_FRUIT:
                FlightArt.bubbleFruit(c, px, sx, o.y, o.variant, t);
                break;
            case FlightStage.K_HEART:
                TargetArt.heart(c, px, sx, o.y + (float) Math.sin(t * 4f + o.ph) * 1.5f, 5.5f, true);
                px.sparkle(c, sx, o.y, (t * 1.5f) % 1f * 0.5f);
                break;
            case FlightStage.K_STAR:
                FlightArt.goldStar(c, px, sx, o.y, t);
                break;
            case FlightStage.K_COW:
                FlightArt.cow(c, px, sx, o.y);
                break;
            case FlightStage.K_UMBRELLA:
                FlightArt.umbrella(c, px, sx, o.y, o.variant);
                break;
            case FlightStage.K_BUSH:
                FlightArt.bush(c, px, sx, o.y, o.variant);
                break;
            default:
                FlightArt.car(c, px, sx, o.y, o.variant);
        }
    }

    /** A crane hanging a load: a lattice mast from the top, a cable, a hook and a container. */
    private void crane(Canvas c, Pix px, float x, float len, float t) {
        float bottom = len;
        float sway = (float) Math.sin(t * 2f) * 1.5f;
        px.rect(c, x - 14, 0, 28, 5, Pix.OUTLINE);
        px.rect(c, x - 13, 0, 26, 4, 0xFFF5C542);
        px.rect(c, x - 3, 0, 6, bottom - 14, Pix.OUTLINE);
        px.rect(c, x - 2, 0, 4, bottom - 15, 0xFFF5C542);
        for (float y = 4; y < bottom - 18; y += 6) px.line(c, x - 2, y, x + 2, y + 5, 1, 0xFFB5841E);
        px.rect(c, x + sway, bottom - 15, 1, 6, Pix.OUTLINE);
        px.box(c, x - 7 + sway, bottom - 9, 14, 9, 0xFFE8503A);
        px.rect(c, x - 7 + sway, bottom - 6, 14, 1, 0x55000000);
    }

    /** A bridge deck with steel trusses and cables going up. */
    private void bridge(Canvas c, Pix px, float x, float len, float hw) {
        float bottom = len;
        px.box(c, x - hw, bottom - 10, hw * 2, 10, 0xFFD9573F);
        for (float bx = x - hw + 2; bx < x + hw - 4; bx += 6) px.line(c, bx, bottom - 9, bx + 4, bottom - 2, 1, 0xFF7A2A1E);
        px.rect(c, x - hw, bottom - 12, hw * 2, 2, 0xFFFFFFFF);
        px.rect(c, x - hw + 3, 0, 4, bottom - 12, Pix.OUTLINE);
        px.rect(c, x - hw + 4, 0, 2, bottom - 12, 0xFFB8452F);
        px.rect(c, x + hw - 7, 0, 4, bottom - 12, Pix.OUTLINE);
        px.rect(c, x + hw - 6, 0, 2, bottom - 12, 0xFFB8452F);
        px.line(c, x - hw + 5, 4, x, bottom - 12, 1, 0xFF7A2A1E);
        px.line(c, x + hw - 5, 4, x, bottom - 12, 1, 0xFF7A2A1E);
    }

    /** A golden ring seen from the side (a thin tall oval). */
    private void ring(Canvas c, Pix px, float x, float y, float hh, float t) {
        px.oval(c, x, y, 4.5f, hh + 1f, Pix.OUTLINE);
        px.oval(c, x, y, 3.5f, hh, 0xFFFFD84A);
        px.oval(c, x, y, 1.5f, hh - 3f, 0xFFFFF2A0);
        px.oval(c, x, y, 0.8f, hh - 3.5f, 0x4463BEF2);
        px.sparkle(c, x, y - hh + (t * 12f) % (hh * 2f), 0.6f);
    }

    private void smoke(Canvas c, Pix px, FlightStage f) {
        for (FlightStage.Puff p : f.puffs) {
            float u = p.age / 1.4f;
            int a = (int) (200 * (1f - u)) & 0xFF;
            float r = p.r * (1f + u);
            px.ball(c, p.x - f.dist, p.y, r, (a << 24) | 0x555B66);
            px.ball(c, p.x - f.dist - r / 3f, p.y - r / 3f, r * 0.6f, (a << 24) | 0x8A909C);
        }
    }

    /** The glide path: dots, a green band and a marker that moves ahead of the plane. */
    private void guide(Canvas c, Pix px, FlightStage f, int w) {
        if (f.helicopter || !f.landingPhase() || f.phase == FlightStage.AROUND) return;
        float wx = f.worldX();
        for (float x = Math.max(wx, f.approachX()); x < f.touchX(); x += 12f) {
            float sx = x - f.dist;
            if (sx < 0 || sx > w) continue;
            float py = f.pathY(x);
            px.rect(c, sx - 1, py - FlightStage.BAND, 2, 1, 0x55FFFFFF);
            px.rect(c, sx - 1, py + FlightStage.BAND, 2, 1, 0x55FFFFFF);
            px.ball(c, sx, py, 1.6f, 0xFFFFE04A);
        }
        float ay = f.pathY(wx + 16f);
        boolean ok = Math.abs(f.y - ay) <= FlightStage.BAND;
        float mx = FlightStage.PX + 16f;
        px.ball(c, mx, ay, 3.5f, Pix.OUTLINE);
        px.ball(c, mx, ay, 2.6f, ok ? 0xFF59C36A : 0xFFFFA63A);
    }

    private void messages(Canvas c, Pix px, FlightStage f, int w) {
        if (f.phase == FlightStage.PREPARE) {
            px.text(c, f.helicopter ? f.tryAgainText : f.prepareText, w / 2f, f.helicopter ? 44 : 52, 2, f.helicopter ? 0xFFFFE04A : 0xFFFFFFFF);
            int n = 3 - (int) (f.phaseT / FlightStage.PREPARE_T * 3f);
            if (n >= 1) px.text(c, "" + n, w / 2f, 76, 3, 0xFFFFE04A);
        } else if (f.phase == FlightStage.CRASH) {
            px.text(c, f.helicopter ? f.crashHeliText : f.crashText, w / 2f, 52, 2, 0xFFFFFFFF);
        }
        if (f.landMsgT > 0f) px.text(c, f.landMsg, w / 2f, 40, 1, 0xFFFFE04A);
        if (!f.helicopter && f.phase == FlightStage.ROLLOUT && !f.touching && f.f > 0.05f) {
            px.text(c, f.brakeText, w / 2f, 60, 2, 0xFFFFFFFF);
            px.hand(c, w / 2f + 30, 100);
        }
        if (!f.helicopter && f.phase == FlightStage.LANDING && !f.touching && f.y > f.pathY(f.worldX()) + FlightStage.BAND) {
            px.hand(c, FlightStage.PX + 30, Math.min(150f, f.y + 24f));
        }
    }

    private void aircraft(Canvas c, Pix px, FlightStage f, float t) {
        if (f.blink > 0 && ((int) (f.blink * 12) % 2 == 0)) return;
        float wob = f.wobble > 0 ? (float) Math.sin(t * 30) * 0.18f * f.wobble / 1.5f : 0f;
        float tilt = f.onGround() ? 0f : FlightStage.clamp(f.vy / 160f, -0.3f, 0.3f);
        if (f.phase == FlightStage.CRASH) tilt = f.helicopter ? f.phaseT * 9f : Math.min(0.9f, f.phaseT * 3f) + (float) Math.sin(t * 20) * 0.05f;
        float ay = f.y + (f.wobble > 0 ? (float) Math.sin(t * 25) * 1.5f : 0f);
        if (f.invincible > 0) {
            px.sparkle(c, FlightStage.PX - 14, ay - 8, (t * 2f) % 1f);
            px.sparkle(c, FlightStage.PX + 14, ay + 6, (t * 2f + 0.5f) % 1f);
        }
        float spin = f.phase == FlightStage.GROUND && !f.helicopter ? 0f : t;
        if (f.helicopter) {
            FlightArt.helicopter(c, px, f.game, FlightStage.PX, ay, tilt + wob, f.onGround(), 0xFFF28C38, t);
        } else {
            FlightArt.plane(c, px, f.game, FlightStage.PX, ay, tilt + wob, f.onGround() || f.phase == FlightStage.CLIMB, 0xFFE8503A, t + spin);
        }
        float shadow = FlightStage.GY + 6;
        px.oval(c, FlightStage.PX, shadow, 14 - (FlightStage.GY - f.y) / 14f, 2, 0x33000000);
    }

    private void label(Canvas c, Pix px, FlightStage f, int w) {
        if (f.labelT <= 0) return;
        float u = f.labelT / 2.6f;
        float y = 38 + (1f - u) * -8f;
        px.text(c, FlightStage.EN[f.labelKind], w / 2f, y, 2, 0xFFFFFFFF);
        px.text(c, FlightStage.ES[f.labelKind], w / 2f, y + 17, 1, 0xFFFFE04A);
    }

    private void hud(Canvas c, Pix px, FlightStage f, int w) {
        px.sprite(c, px.coin, 4, 3, 1);
        px.text(c, "x" + f.game.coins, 28, 4, 1, 0xFFFFE04A);
        float bw = Math.min(150, w - 130);
        float bx = (w - bw) / 2f - 10;
        px.box(c, bx, 6, bw, 5, 0xFF3C4A63);
        px.rect(c, bx, 6, bw * f.progress(), 5, 0xFF59C36A);
        px.rect(c, bx + bw - 1, 3, 2, 11, 0xFFFFFFFF);
        float mx = bx + bw * f.progress();
        px.ball(c, mx, 8.5f, 3, f.helicopter ? 0xFFF28C38 : 0xFFE8503A);
    }

    private void targets(Canvas c, Pix px, FlightStage f, float t) {
        for (PopTarget tg : f.targets) {
            float sx = tg.x - f.dist;
            if (sx < -40 || sx > f.viewW + 40) continue;
            TargetArt.target(c, px, tg, sx, t);
        }
    }

    private void shots(Canvas c, Pix px, FlightStage f, float t) {
        for (PopShooter.Shot s : f.gun.shots) TargetArt.shot(c, px, s, s.x - f.dist, t);
        for (PopShooter.Foam fo : f.gun.foams) TargetArt.foam(c, px, fo);
        for (PopShooter.Bit b : f.gun.bits) TargetArt.bit(c, px, b, b.x - f.dist);
    }

    /** Hearts, the prompt banner, the FIRE button and the small messages of the helicopter. */
    private void shootHud(Canvas c, Pix px, FlightStage f, int w, float t) {
        TargetArt.hearts(c, px, 8, 21, f.soft() ? LivesRules.MAX : f.lives.shown(), LivesRules.MAX, f.hitFlash, t);
        TargetArt.goalCounter(c, px, 8, 36, f.shootGoal.remaining());
        if (f.phase == FlightStage.CRUISE || f.phase == FlightStage.CLIMB) {
            String text = f.rules.banner();
            float bx = Math.max(40f, (w - TargetArt.bannerWidth(text)) / 2f);
            TargetArt.banner(c, px, text, bx, 16, f.rules.hits(), PopTargetRules.HITS);
            TargetArt.fireButton(c, px, f.fireX(), FlightStage.FIRE_Y, FlightStage.FIRE_W, FlightStage.FIRE_H, f.fireFlash > 0f, f.gun.ready(), t);
        }
        if (f.tryMsgT > 0f) px.text(c, f.tryMsg, w / 2f, 46, 2, 0xFFFFE04A);
        if (f.roundMsgT > 0f) px.text(c, f.roundText, w / 2f, 62, 2, 0xFFFFFFFF);
    }

    private void arrows(Canvas c, Pix px, FlightStage f, int w) {
        if (!f.showArrows()) return;
        float pulse = (float) Math.sin(f.time * 6);
        float ax = FlightStage.PX;
        float ay = Math.max(40f, f.y - 24f);
        FlightArt.arrow(c, px, ax, ay, -1, pulse);
        float hy = Math.min(150f, f.y + 28f + ((f.time % 1.2f) < 0.3f ? 4f : 0f));
        px.hand(c, ax + 24, hy);
    }
}
