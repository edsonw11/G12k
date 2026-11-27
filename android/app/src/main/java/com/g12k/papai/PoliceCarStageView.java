package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Draws the police car stage from inside the car: the street through the windshield (a pseudo 3D road), the rain and
 * the wipers, the night, the flashing lights on the edges, and the dashboard with its big round buttons and the wheel.
 */
final class PoliceCarStageView implements StageView {
    private static final float HY = 46f, LW = 52f;
    private final List<PoliceCarStage.Obj> sorted = new ArrayList<>();

    private static float f(float z) {
        return 1f / (1f + z / 10f);
    }

    private static float sy(float z) {
        return HY + (PoliceCarStage.DASH_Y - HY) * f(z);
    }

    private static float sx(PoliceCarStage s, float lane, float z) {
        return s.viewW / 2f + (lane - s.lanePos) * LW * f(z);
    }

    @Override
    public void draw(Canvas c, Pix px, Stage st) {
        PoliceCarStage s = (PoliceCarStage) st;
        int w = s.viewW;
        float dash = PoliceCarStage.DASH_Y;
        c.save();
        if (s.wobble > 0) c.translate((float) Math.sin(s.time * 45) * s.wobble * 3f, 0);
        sky(c, px, s, w);
        scenery(c, px, s, w);
        objects(c, px, s);
        c.restore();
        glass(c, px, s, w);
        crew(c, px, s, w);
        dashboard(c, px, s, w);
        hud(c, px, s, w);
    }

    private void sky(Canvas c, Pix px, PoliceCarStage s, int w) {
        float n = s.nightF, r = s.rainF * 0.6f;
        int top = PoliceCarArt.mix(PoliceCarArt.mix(0xFF6FC3F2, 0xFF8C9BA8, r), 0xFF0B1030, n);
        int bot = PoliceCarArt.mix(PoliceCarArt.mix(0xFFBFE6FB, 0xFFB5BFC8, r), 0xFF1B2A5A, n);
        for (int i = 0; i < 4; i++) px.rect(c, 0, i * HY / 4f, w, HY / 4f + 1, PoliceCarArt.mix(top, bot, i / 3f));
        if (n > 0.3f) {
            for (int i = 0; i < 14; i++) {
                int h = s.hash(i + 900);
                px.rect(c, h % w, (h >> 8) % 30, 1, 1, PoliceCarArt.alpha(Pix.WHITE, (int) (n * 255)));
            }
            px.circle(c, w * 0.78f, 18, 6, PoliceCarArt.mix(0xFFFFFF99, 0xFF1B2A5A, 1 - n));
        } else if (r < 0.3f) {
            px.circle(c, w * 0.78f, 18, 8, 0xFFFFE066);
        }
        // far skyline, slowly sliding with the lane
        float off = s.dist * 0.15f - (s.lanePos - 1f) * 8f;
        int first = (int) Math.floor(off / 18f);
        float shift = off - first * 18f;
        for (int i = 0; i <= w / 18 + 1; i++) {
            int h = s.hash(first + i + 400);
            int bh = 10 + h % 22;
            int col = PoliceCarArt.mix(PoliceCarArt.mix(0xFF9FB4C8, 0xFF8895A2, r), 0xFF1A2040, n);
            px.rect(c, i * 18 - shift, HY - bh, 17, bh, col);
            if (n > 0.4f) px.rect(c, i * 18 - shift + 4, HY - bh + 4, 3, 3, 0xFFFFE28A);
        }
    }

    private void scenery(Canvas c, Pix px, PoliceCarStage s, int w) {
        int grass = PoliceCarArt.mix(0xFF58B85A, 0xFF6F8C74, s.rainF * 0.5f);
        px.rect(c, 0, HY, w, PoliceCarStage.DASH_Y - HY + 4, grass);
        // kerb and road
        float zf = 400f;
        px.poly(c, 0xFFD9D4C4, sx(s, -0.72f, zf), sy(zf), sx(s, 2.72f, zf), sy(zf), sx(s, 2.72f, 0), sy(0) + 6, sx(s, -0.72f, 0), sy(0) + 6);
        px.poly(c, 0xFF5A5F6B, sx(s, -0.6f, zf), sy(zf), sx(s, 2.6f, zf), sy(zf), sx(s, 2.6f, 0), sy(0) + 6, sx(s, -0.6f, 0), sy(0) + 6);
        float m = s.dist % 10f;
        for (int b = 0; b < 2; b++) {
            float lane = 0.5f + b;
            for (int k = 0; k < 9; k++) {
                float z0 = k * 10f - m, z1 = z0 + 4f;
                if (z1 <= 0.3f) continue;
                z0 = Math.max(z0, 0.3f);
                float h0 = 1.3f * f(z0) + 0.3f, h1 = 1.3f * f(z1) + 0.3f;
                px.poly(c, 0xFFF4F1E4, sx(s, lane, z0) - h0, sy(z0), sx(s, lane, z0) + h0, sy(z0), sx(s, lane, z1) + h1, sy(z1), sx(s, lane, z1) - h1, sy(z1));
            }
        }
        // trees, bushes and houses on both sides, far to near
        int m0 = (int) Math.floor(s.dist / 12f);
        for (int j = 8; j >= 0; j--) {
            int n = m0 + j;
            float z = n * 12f - s.dist;
            if (z < 0.6f || z > 100f) continue;
            for (int side = 0; side < 2; side++) {
                int h = s.hash(n * 2 + side);
                int kind = h % 6;
                if (kind == 5) continue;
                float lane = side == 0 ? -1.3f - ((h >> 4) % 3) * 0.45f : 3.3f + ((h >> 4) % 3) * 0.45f;
                float k = f(z) * 1.5f, x = sx(s, lane, z), y = sy(z);
                if (kind <= 1) PoliceCarArt.tree(c, px, x, y, k);
                else if (kind == 2) PoliceCarArt.house(c, px, x + (side == 0 ? -10 : 10) * k, y, k, new int[]{0xFFF0D9A8, 0xFFB9D6EE, 0xFFF4B5A0}[(h >> 8) % 3]);
                else px.ball(c, x, y - 4 * k, 5 * k, 0xFF3F9E4A);
            }
        }
    }

    private void objects(Canvas c, Pix px, PoliceCarStage s) {
        float range = s.visibleRange();
        sorted.clear();
        for (PoliceCarStage.Obj o : s.objs) {
            float z = o.pos - s.dist;
            if (z > -2.5f && z < range) sorted.add(o);
        }
        final float d = s.dist;
        Collections.sort(sorted, (a, b) -> Float.compare(b.pos, a.pos));
        for (PoliceCarStage.Obj o : sorted) {
            float z = Math.max(0.3f, o.pos - d), k = f(z), y = sy(z);
            switch (o.type) {
                case PoliceCarStage.CAR:
                    if (o.hit) {
                        if (o.t < 0.9f) PoliceCarArt.car(c, px, sx(s, o.lane, z) + o.t * 60f, y - o.t * 14f, k, PoliceCarArt.CAR_BODY[o.color % 5], 0);
                    } else {
                        PoliceCarArt.car(c, px, sx(s, o.lane, z), y, k, PoliceCarArt.CAR_BODY[o.color % 5], 0);
                    }
                    break;
                case PoliceCarStage.PUPPY:
                    puppy(c, px, s, o, z, k, y);
                    break;
                case PoliceCarStage.CAT:
                    cat(c, px, s, o, z, k, y);
                    break;
                case PoliceCarStage.LIGHT:
                    PoliceCarArt.trafficLight(c, px, sx(s, 2.95f, z), y, k * 1.5f, o.state == 1);
                    break;
                default:
                    PoliceCarArt.thief(c, px, sx(s, o.lane, z), y, k * 1.1f, s.time, o.state >= 1);
                    if (o.state >= 1 && s.lineT > 0) {
                        float bx = sx(s, o.lane, z), by = y - 50 * k * 1.1f;
                        int tw = Pix.textWidth(s.thiefLine, 1);
                        px.roundBox(c, bx - tw / 2f - 3, by - 10, tw + 6, 11, 3, Pix.WHITE);
                        px.text(c, s.thiefLine, bx, by - 8, 1, 0xFFC0392B);
                    }
                    if (o.state == 2) {
                        for (int i = 0; i < 4; i++) {
                            float p = Math.min(1f, o.t * 0.8f + i * 0.1f);
                            px.sprite(c, px.coin, sx(s, o.lane, z) + (s.viewW / 2f - sx(s, o.lane, z)) * p - 3, y - 20 * k * 1.1f + (PoliceCarStage.DASH_Y - y + 20 * k) * p - (float) Math.sin(p * Math.PI) * 12, 1);
                        }
                    }
                    break;
            }
        }
    }

    private void puppy(Canvas c, Pix px, PoliceCarStage s, PoliceCarStage.Obj o, float z, float k, float y) {
        Bitmap b = (((int) (s.time * 6)) % 2 == 0 || o.state != 1) ? px.dog0 : px.dog1;
        int sc = k > 0.55f ? 2 : 1;
        float x = sx(s, o.x, z) - b.getWidth() * sc / 2f;
        float yy = y - b.getHeight() * sc;
        if (o.speed < 0) px.spriteFlipped(c, b, x, yy, sc);
        else px.sprite(c, b, x, yy, sc);
        if (o.state == 1) px.text(c, "?", x + b.getWidth() * sc / 2f, yy - 9, 1, 0xFFFFE066);
    }

    private void cat(Canvas c, Pix px, PoliceCarStage s, PoliceCarStage.Obj o, float z, float k, float y) {
        float lane = o.x < 0 ? -1.9f : 3.9f, x = sx(s, lane, z), kk = k * 1.6f;
        PoliceCarArt.tree(c, px, x, y, kk);
        Bitmap b = ((int) (s.time * 3)) % 2 == 0 ? px.cat0 : px.cat1;
        int sc = k > 0.55f ? 2 : 1;
        float up = o.state <= 1 ? 1f : (o.state == 2 ? 1f - Math.min(1f, o.stopT / 1.2f) : 0f);
        float cy = y - b.getHeight() * sc - (6 + 18 * up) * kk;
        float cxp = x - b.getWidth() * sc / 2f + (o.state >= 2 ? (o.x < 0 ? 1 : -1) * 8 * kk * (1 - up) : 0);
        px.sprite(c, b, cxp, cy, sc);
        if (o.state >= 1 && o.state <= 2) PoliceCarArt.ladder(c, px, x + (o.x < 0 ? 9 : -9) * kk, y, kk, o.state == 1 ? s.ladderT : 1f);
    }

    private void glass(Canvas c, Pix px, PoliceCarStage s, int w) {
        float dash = PoliceCarStage.DASH_Y;
        // dark and headlights
        if (s.nightF > 0.01f) {
            px.rect(c, 0, 0, w, dash, PoliceCarArt.alpha(0xFF000020, (int) (s.nightF * (s.lightsOn ? 95 : 185))));
            if (s.lightsOn) {
                px.poly(c, PoliceCarArt.alpha(0xFFFFF3A0, (int) (s.nightF * 70)), w / 2f - 16, dash, w / 2f - 70, HY + 6, w / 2f + 70, HY + 6, w / 2f + 16, dash);
            }
        }
        // rain streaks
        if (s.rainF > 0.1f) {
            int n = (int) (26 * s.rainF);
            for (int i = 0; i < n; i++) {
                float x = (i * 61 + 13) % w, y = (s.time * 120f + i * 23f) % dash;
                px.line(c, x, y, x - 2, y + 6, 1, 0x88FFFFFF);
            }
        }
        // drops
        for (float[] d : s.drops) {
            float x = d[0] * w, y = 6 + d[1] * (dash - 16);
            px.circle(c, x, y, d[2] + 0.5f, 0xCCD8EEFF);
            px.rect(c, x - 1, y - 1, 1, 1, Pix.WHITE);
        }
        // mist when the glass is wet
        float wet = 1f - s.visibility();
        if (wet > 0.02f) px.rect(c, 0, 0, w, dash, PoliceCarArt.alpha(0xFFC4CCD4, (int) (wet * 170)));
        // wipers
        if (s.wipersOn || s.bladeX > 0f) {
            float tipX = s.bladeX * w, baseX = w / 2f + (tipX - w / 2f) * 0.6f;
            px.line(c, baseX, dash, tipX, 14, 2, 0xFF1E1F22);
            px.line(c, baseX + 1, dash, tipX + 1, 14, 1, 0xFF6B7078);
        }
        // red and blue flashing lights on the edges
        if (s.lightsOn) {
            boolean a = ((int) (s.time * 4)) % 2 == 0;
            int left = a ? 0xFFFF2A2A : 0xFF2A5BFF, right = a ? 0xFF2A5BFF : 0xFFFF2A2A;
            for (int i = 0; i < 6; i++) {
                int al = 170 - i * 28;
                px.rect(c, i * 3, 0, 3, dash, PoliceCarArt.alpha(left, al));
                px.rect(c, w - (i + 1) * 3, 0, 3, dash, PoliceCarArt.alpha(right, al));
            }
        }
        // frame
        px.rect(c, 0, 0, w, 2, PoliceCarArt.DARK);
        px.rect(c, 0, 0, 2, dash, PoliceCarArt.DARK);
        px.rect(c, w - 2, 0, 2, dash, PoliceCarArt.DARK);
        // steering hint arrows
        if (s.time < 6f || s.idleTime > PoliceCarStage.IDLE_AFTER) {
            float p = (float) Math.sin(s.time * 6) * 3f;
            px.poly(c, 0xCCFFFFFF, 8 - p, 78, 22 - p, 66, 22 - p, 90);
            px.poly(c, 0xCCFFFFFF, w - 8 + p, 78, w - 22 + p, 66, w - 22 + p, 90);
        }
    }

    private void crew(Canvas c, Pix px, PoliceCarStage s, int w) {
        float base = PoliceCarStage.DASH_Y + 6f, cx = w / 2f;
        Bitmap boy = ((int) (s.time * 3)) % 2 == 0 ? px.kid0 : px.kid1;
        px.sprite(c, boy, cx - 74, base - boy.getHeight(), 1);
        if (s.game.companion == Game.C_TRIO) {
            Bitmap a = px.comp[Game.C_PEDRO][0], b = px.comp[Game.C_BIA][0];
            px.sprite(c, a, cx + 46, base - a.getHeight(), 1);
            px.sprite(c, b, cx + 64, base - b.getHeight(), 1);
        } else {
            Bitmap b = px.comp[s.game.companion][0];
            px.sprite(c, b, cx + 54, base - b.getHeight(), 1);
        }
    }

    private void dashboard(Canvas c, Pix px, PoliceCarStage s, int w) {
        float dash = PoliceCarStage.DASH_Y, cx = w / 2f;
        px.rect(c, 0, dash - 1, w, 1, Pix.OUTLINE);
        px.rect(c, 0, dash, w, 180 - dash, PoliceCarArt.PANEL);
        px.rect(c, 0, dash, w, 3, PoliceCarArt.PANEL_LIGHT);
        px.roundBox(c, 2, 118, cx - PoliceCarStage.WHEEL_R - 10, 60, 5, 0xFF30343F);
        px.roundBox(c, cx + PoliceCarStage.WHEEL_R + 8, 118, w - cx - PoliceCarStage.WHEEL_R - 10, 60, 5, 0xFF30343F);
        // speedometer and the stars won
        float gx = w - 24, gy = 163;
        px.ball(c, gx, gy, 11, 0xFFE9EEF2);
        float ang = (float) Math.PI * (1.15f + Math.min(1f, s.speed / 14f) * 0.7f);
        px.line(c, gx, gy, gx + (float) Math.cos(ang) * 8, gy + (float) Math.sin(ang) * 8, 1.5f, 0xFFE03A3A);
        for (int i = 0; i < Math.min(4, s.stars); i++) px.sprite(c, px.star, cx + PoliceCarStage.WHEEL_R + 12 + i * 9, 168, 1);
        // wheel
        float turn = Math.max(-0.7f, Math.min(0.7f, (s.lane - s.lanePos) * 0.5f));
        PoliceCarArt.wheel(c, px, cx, PoliceCarStage.WHEEL_Y, PoliceCarStage.WHEEL_R, turn, s.stars, px.star);
        // buttons
        int hint = s.hint();
        for (int i = 0; i < PoliceCarStage.BUTTONS; i++) {
            boolean on = i == PoliceCarStage.SIREN ? s.sirenOn : i == PoliceCarStage.LIGHTS ? s.lightsOn
                    : i == PoliceCarStage.WIPERS ? s.wipersOn : i == PoliceCarStage.HORN ? s.horn > 0 : s.brakeHeld;
            PoliceCarArt.button(c, px, i, s.btnX(i), s.btnY(i), on, i == hint, s.time);
        }
        if (s.showHand()) px.hand(c, s.btnX(hint) + 2, s.btnY(hint) - 2 + (float) Math.sin(s.time * 7) * 2);
    }

    private void hud(Canvas c, Pix px, PoliceCarStage s, int w) {
        px.sprite(c, px.coin, 3, 4, 1);
        String cs = "x" + s.game.coins;
        px.text(c, cs, 15 + Pix.textWidth(cs, 1) / 2f, 5, 1, Pix.WHITE);
        float x0 = 48, x1 = w - 36, y = 5;
        px.box(c, x0, y, x1 - x0, 5, 0xFF30343F);
        float p = s.progress();
        px.rect(c, x0, y, (x1 - x0) * p, 5, 0xFF4FB26B);
        px.rect(c, x0 + (x1 - x0) * PoliceCarStage.PART2 / PoliceCarStage.END, y - 1, 1, 7, Pix.WHITE);
        px.rect(c, x0 + (x1 - x0) * PoliceCarStage.PART3 / PoliceCarStage.END, y - 1, 1, 7, Pix.WHITE);
        px.ball(c, x0 + (x1 - x0) * p, y + 2.5f, 3, 0xFF2D6BE0);
        if (s.thiefActive()) {
            float bw = 60, bx = w / 2f - bw / 2f;
            px.box(c, bx, 14, bw, 4, 0xFF30343F);
            px.rect(c, bx, 14, bw * Math.min(1f, s.pressure / 4.5f), 4, ((int) (s.time * 6)) % 2 == 0 ? 0xFF2D6BE0 : 0xFFE03A3A);
        }
        if (s.bannerT > 0) {
            px.text(c, s.banner, w / 2f, 56, 2, Pix.WHITE);
            if (!s.banner2.isEmpty()) px.text(c, s.banner2, w / 2f, 74, 2, 0xFFFFE066);
        }
    }
}
