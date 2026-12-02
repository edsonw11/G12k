package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import com.g12k.papai.racing.RaceCoin;
import com.g12k.papai.racing.RaceObstacle;
import com.g12k.papai.racing.TaxiRaceRules;

/** Draws the taxi race: a side scrolling city with a three lane road, the open taxi, the obstacles, the coin lines and the HUD. Pix shapes only. */
final class TaxiStageView implements StageView {
    private String arrivedText;

    static final float SIDE_Y = 100f, ROAD_Y = 114f, FOOT_Y = 110f;

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        TaxiStage t = (TaxiStage) s;
        int w = t.viewW;
        float cam = t.cam;
        sky(c, px, t, w, cam);
        buildings(c, px, t, w, cam);
        street(c, px, t, w, cam);
        finishLine(c, px, t, w, cam);
        people(c, px, t, w, cam);
        lanes(c, px, t, w, cam);
        markers(c, px, t, w, cam);
        popsAndBubbles(c, px, t, w, cam);
        hud(c, px, t, w);
        controls(c, px, t, w);
    }

    private static float sx(float wx, float cam) {
        return wx - cam;
    }

    // ---------------------------------------------------------------- scenery

    private void sky(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        px.rect(c, 0, 0, w, 40, 0xFF7CC8F0);
        px.rect(c, 0, 40, w, 40, 0xFF9AD8F6);
        px.rect(c, 0, 80, w, 40, 0xFFBDE6F8);
        px.circle(c, w - 52, 44, 9, 0xFFFFE27A);
        float cc = cam * 0.08f;
        for (int i = (int) Math.floor(cc / 110f) - 1; i < (cc + w) / 110f + 1; i++) {
            float x = i * 110f + TaxiArt.hash(i) % 50 - cc;
            float y = 34 + TaxiArt.hash(i + 99) % 26;
            px.oval(c, x, y, 16, 5, 0xFFFFFFFF);
            px.oval(c, x + 10, y - 4, 10, 5, 0xFFFFFFFF);
        }
        float hc = cam * 0.15f;
        for (int i = (int) Math.floor(hc / 90f) - 1; i < (hc + w) / 90f + 2; i++) {
            float x = i * 90f - hc;
            px.oval(c, x + 45, SIDE_Y + 4, 62, 22 + TaxiArt.hash(i + 7) % 14, 0xFF9CCB8A);
        }
        float sc = cam * 0.3f;
        for (int i = (int) Math.floor(sc / 26f) - 1; i < (sc + w) / 26f + 1; i++) {
            int hgt = 22 + TaxiArt.hash(i) % 34;
            float x = i * 26f - sc;
            px.rect(c, x, SIDE_Y - hgt, 24, hgt, i % 2 == 0 ? 0xFFA9C4DC : 0xFFB8CFE4);
            for (int r = 0; r < hgt / 12; r++) px.rect(c, x + 4, SIDE_Y - hgt + 4 + r * 10, 4, 4, 0xFFD8EAF6);
        }
    }

    private void buildings(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        for (int i = (int) Math.floor(cam / 70f) - 1; i < (cam + w) / 70f + 1; i++) {
            float wx = i * 70f + 20 + TaxiArt.hash(i) % 16;
            if (nearPlace(t, wx, 62)) continue;
            float x = sx(wx, cam);
            int k = TaxiArt.hash(i + 31) % 5;
            if (k == 0) {
                px.rect(c, x - 1, SIDE_Y - 14, 2, 14, TaxiArt.BROWN);
                px.ball(c, x, SIDE_Y - 20, 8, 0xFF3FA84A);
            } else {
                TaxiArt.town(px, c, TaxiArt.hash(i), x, SIDE_Y);
            }
        }
        for (TaxiStage.Place p : t.places) {
            float x = sx(p.x, cam);
            if (x < -40 || x > w + 40) continue;
            TaxiArt.building(px, c, p.id, x, SIDE_Y);
            if (p.id == t.destId) {
                float bob = (float) Math.sin(t.time * 5) * 2;
                px.poly(c, 0xFFFFE27A, x - 5, SIDE_Y - 70 + bob, x + 5, SIDE_Y - 70 + bob, x, SIDE_Y - 62 + bob);
            }
        }
    }

    private boolean nearPlace(TaxiStage t, float wx, float gap) {
        for (TaxiStage.Place p : t.places) if (Math.abs(p.x - wx) < gap) return true;
        return Math.abs(TaxiStage.PICK_X - wx) < gap * 0.5f;
    }

    private void street(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        px.rect(c, 0, SIDE_Y, w, 14, 0xFFC9C3B8);
        px.rect(c, 0, SIDE_Y + 12, w, 2, 0xFFA8A296);
        int first = (int) Math.floor(cam / 20f) - 1;
        for (int i = first; i < (cam + w) / 20f + 1; i++) px.rect(c, i * 20f - cam, SIDE_Y, 1, 12, 0xFFB0AA9E);
        px.rect(c, 0, ROAD_Y, w, 60, 0xFF5A5F6A);
        px.rect(c, 0, ROAD_Y, w, 2, 0xFF7A7F8A);
        px.rect(c, 0, 174, w, 6, 0xFF6CCB5A);
        px.rect(c, 0, 173, w, 1, Pix.OUTLINE);
        // dashed lines between the three lanes: they stream by faster than the scenery, so the car feels fast
        int d0 = (int) Math.floor(cam / 36f) - 1;
        for (int i = d0; i < (cam + w) / 36f + 1; i++) {
            px.rect(c, i * 36f - cam, TaxiStage.laneY(0.5f) - 6, 20, 2, 0xFFF4F0D0);
            px.rect(c, i * 36f - cam, TaxiStage.laneY(1.5f) - 6, 20, 2, 0xFFF4F0D0);
        }
        for (int i = (int) Math.floor(cam / 75f) - 1; i < (cam + w) / 75f + 1; i++) {
            float wx = i * 75f + 50 + TaxiArt.hash(i + 5) % 12;
            if (i % 2 != 0 || nearPlace(t, wx, 30)) continue;
            float x = sx(wx, cam);
            px.rect(c, x - 1, SIDE_Y - 24, 2, 24, 0xFF5A5F6A);
            px.rect(c, x - 1, SIDE_Y - 25, 6, 2, 0xFF5A5F6A);
            px.circle(c, x + 5, SIDE_Y - 22, 2, 0xFFFFE27A);
        }
    }

    /** The chequered finish line across the road with a banner. */
    private void finishLine(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        float x = sx(t.finishX(), cam);
        if (x < -30 || x > w + 30) return;
        for (int i = 0; i < 10; i++) {
            px.rect(c, x - 4, ROAD_Y + i * 6, 4, 6, i % 2 == 0 ? 0xFFFFFFFF : 0xFF2A2E38);
            px.rect(c, x, ROAD_Y + i * 6, 4, 6, i % 2 == 0 ? 0xFF2A2E38 : 0xFFFFFFFF);
        }
        px.rect(c, x - 2, 72, 2, 42, 0xFF5A5F6A);
        if (arrivedText == null) arrivedText = Lines.get("stage.taxi.arrived"); // resolved once, not every frame
        int tw = Pix.textWidth(arrivedText, 1) + 8;
        px.roundBox(c, x - tw - 2, 66, tw, 12, 3, 0xFFE03030);
        px.text(c, arrivedText, x - tw / 2f - 2, 69, 1, Pix.WHITE);
    }

    private void people(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        if (t.boarding) {
            float k = Math.max(0f, Math.min(1f, (t.boardT - TaxiStage.WAVE_TIME) / TaxiStage.WALK_TIME));
            float x = sx(TaxiStage.PICK_X + (t.carX() - TaxiStage.PICK_X) * k, cam);
            TaxiArt.person(px, c, t.ptype, x, FOOT_Y + k * 30, t.time, k == 0f);
            if (k == 0f) {
                float bob = (float) Math.abs(Math.sin(t.time * 4)) * 4;
                TaxiArt.pin(px, c, x, 60 - bob, 14);
            }
        }
        if (t.dropT >= 0) {
            float k = t.dropT / 1.8f;
            TaxiStage.Place p = t.places.get(0);
            float x = sx(t.dropX + (p.x - t.dropX) * Math.min(1f, k * 1.3f), cam);
            float y = FOOT_Y + 30 * (1f - Math.min(1f, k * 3f));
            if (k < 0.8f) TaxiArt.person(px, c, t.ptype, x, y, t.time, k > 0.45f);
            if (k > 0.1f) px.sparkle(c, x, 92, Math.min(1f, k));
        }
    }

    // ---------------------------------------------------------------- the three lanes

    /** Everything on the road, lane by lane from the far lane to the near one, so a near thing hides a far one. */
    private void lanes(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        TaxiRaceRules r = t.race;
        for (int lane = 0; lane < 3; lane++) {
            for (RaceCoin k : r.coins()) {
                float x = sx(k.x, cam);
                if (k.lane != lane || k.taken || x < -10 || x > w + 10) continue;
                float spin = (float) Math.abs(Math.cos(t.time * 4 + k.x * 0.1f));
                float cw = px.coin.getWidth(), ch = px.coin.getHeight();
                float y = TaxiStage.laneY(lane) - 10 + (float) Math.sin(t.time * 3 + k.x) * 1.5f;
                if (TaxiLayout.coinUnderPlate(w, t.game.safeR, x, y, Math.max(cw, ch) / 2)) continue; // keep the button area clear
                if (spin > 0.35f) px.sprite(c, px.coin, x - cw / 2, y - ch / 2, 1);
                else px.rect(c, x - 1, y - ch / 2, 2, ch, 0xFFFFD43B);
            }
            for (RaceObstacle o : r.obstacles()) {
                if (Math.round(o.laneAt(r.time())) != lane) continue;
                float x = sx(o.xAt(r.time()), cam);
                if (x > -40 && x < w + 40) obstacle(c, px, t, o, x);
            }
            if (Math.round(r.lanePos()) == lane) car(c, px, t, cam);
        }
    }

    private void obstacle(Canvas c, Pix px, TaxiStage t, RaceObstacle o, float x) {
        float time = t.race.time();
        float yb = TaxiStage.laneY(o.laneAt(time));
        switch (o.kind()) {
            case CONE:
                TaxiArt.cone(px, c, x, yb);
                break;
            case SLOW_CAR:
                TaxiArt.other(px, c, x, yb, TaxiArt.hash((int) o.x0) % 2 == 0 ? 0xFFE04848 : 0xFF4A7BE0, 0, -time * 3f, 1);
                break;
            case ANIMAL:
                RaceObstacle.Animal a = (RaceObstacle.Animal) o;
                if (a.animal == TaxiStage.DUCK) TaxiArt.ducks(px, c, x, yb + 4, t.time);
                else TaxiArt.animal(px, c, a.animal, x, yb + 4, 1f, a.crossing() ? t.time * 7 : 0f);
                break;
            default:
                RaceObstacle.Light l = (RaceObstacle.Light) o;
                TaxiArt.laneLight(px, c, x, yb, l.redAt(time), 0.5f + 0.5f * (float) Math.sin(t.time * 8));
                break;
        }
    }

    private void car(Canvas c, Pix px, TaxiStage t, float cam) {
        TaxiRaceRules r = t.race;
        float x = t.carX() - cam;
        float bob = (float) Math.sin(t.carX() * 0.35f) * 0.6f * Math.min(1f, r.speed() / 100f);
        float wob = t.wobbleT > 0 ? (float) Math.sin(t.wobbleT * 40) * 1.6f : 0;
        float yb = TaxiStage.laneY(r.lanePos()) + bob + wob;
        if (r.blinking() && ((int) (t.time * 10)) % 2 == 0) return;
        if (r.speed() > 5) {
            for (int i = 0; i < 3; i++) {
                float k = ((t.time * 2 + i * 0.33f) % 1f);
                px.circle(c, x - 36 - k * 14, yb - 3 - k * 6, 1.5f + k * 2, 0xFFD8DCE4);
            }
        }
        if (r.boosting()) {
            for (int i = 0; i < 4; i++) {
                float k = ((t.time * 6 + i * 0.25f) % 1f);
                px.rect(c, x - 40 - k * 40, yb - 22 + i * 7, 18 + k * 10, 1.5f, 0xFFFFFFFF);
            }
            float f = (float) Math.abs(Math.sin(t.time * 30));
            px.poly(c, 0xFFFF8A1A, x - 33, yb - 8, x - 44 - f * 5, yb - 5, x - 33, yb - 2);
            px.poly(c, 0xFFFFE27A, x - 33, yb - 7, x - 39 - f * 3, yb - 5, x - 33, yb - 3);
        }
        TaxiArt.car(px, c, x, yb, t.carX() * 0.2f, t.time, t.riding ? t.ptype : -1, riders(px, t.game), t.lean, false, ((int) (t.time * 3)) % 2 == 0);
        if (t.finished()) px.sparkle(c, x, yb - 24, (t.finishedTime * 1.5f) % 1f);
    }

    /** The companion (or the two of the trio) first, the boy last: they sit from the back to the front. */
    private Bitmap[] riders(Pix px, Game g) {
        if (g.companion == Game.C_TRIO) return new Bitmap[]{px.comp[Game.C_BIA][0], px.comp[Game.C_PEDRO][0], px.kid0};
        return new Bitmap[]{px.comp[g.companion][0], px.kid0};
    }

    /** Warning signs before an animal starts crossing and the place bubble over the finish. */
    private void markers(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        TaxiRaceRules r = t.race;
        for (RaceObstacle o : r.obstacles()) {
            if (o.kind() != RaceObstacle.Kind.ANIMAL || ((RaceObstacle.Animal) o).crossing()) continue;
            float x = sx(o.x0, cam);
            if (x < 20 || x > w - 10 || o.x0 < t.carX()) continue;
            float y = TaxiStage.laneY(o.laneAt(0)) - 46 + (float) Math.sin(t.time * 8) * 1.5f;
            px.poly(c, Pix.OUTLINE, x - 8, y + 12, x + 8, y + 12, x, y - 3);
            px.poly(c, 0xFFFFD43B, x - 6, y + 10.5f, x + 6, y + 10.5f, x, y);
            px.rect(c, x - 0.8f, y + 3.5f, 1.6f, 3.5f, Pix.OUTLINE);
            px.rect(c, x - 0.8f, y + 8, 1.6f, 1.6f, Pix.OUTLINE);
        }
        float x = sx(t.finishX(), cam);
        float pulse = (float) Math.sin(t.time * 4);
        if (t.riding && x > 14 && x < w - 14) bigBubble(c, px, x, 40 + pulse * 2, t.destId, 26);
    }

    /** A big speech bubble with the picture of a place, tail pointing down. */
    private void bigBubble(Canvas c, Pix px, float x, float y, int id, float size) {
        px.roundBox(c, x - size / 2 - 3, y - size / 2 - 3, size + 6, size + 6, 6, Pix.WHITE);
        px.poly(c, Pix.OUTLINE, x - 6, y + size / 2 + 3, x + 6, y + size / 2 + 3, x, y + size / 2 + 12);
        px.poly(c, Pix.WHITE, x - 4.5f, y + size / 2 + 2, x + 4.5f, y + size / 2 + 2, x, y + size / 2 + 9.5f);
        TaxiArt.icon(px, c, id, x, y, size - 2);
    }

    private void popsAndBubbles(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        for (TaxiStage.Pop p : t.pops) {
            float x = Math.max(34, Math.min(w - 34, sx(p.x, cam)));
            px.text(c, p.text, x, p.y - p.t * 22, 1, p.color);
        }
        int shown = shownBubble(t);
        if (shown == TaxiHintRules.ANIMAL) {
            String name = TaxiStage.label(t.nameKind);
            int sc = Pix.textWidth(name, 2) + 16 <= w - 8 ? 2 : 1;
            int tw = Pix.textWidth(name, sc) + 14;
            float x = w / 2f, y = 40;
            px.roundBox(c, x - tw / 2f, y, tw, sc == 2 ? 20 : 14, 6, 0xFF3A2E5A);
            px.text(c, name, x, y + (sc == 2 ? 4 : 3), sc, 0xFFFFE27A);
        }
        if (shown == TaxiHintRules.LEARN) {
            float k = Math.min(1f, (3.4f - t.learnT) * 5f);
            String en = TaxiStage.EN[t.learnId], es = TaxiStage.ES[t.learnId];
            int tw = Math.max(Pix.textWidth(en, 2), Pix.textWidth(es, 1)) + 44;
            float x = w / 2f, y = 54 - (1f - k) * 20;
            px.roundBox(c, x - tw / 2f, y, tw, 34, 6, 0xFF3A2E5A);
            TaxiArt.icon(px, c, t.learnId, x - tw / 2f + 18, y + 17, 22);
            px.text(c, en, x + 14, y + 6, 2, 0xFFFFE27A);
            px.text(c, es, x + 14, y + 23, 1, Pix.WHITE);
        } else if (shown == TaxiHintRules.LINE) {
            int tw = Pix.textWidth(t.bubble, 1) + 10;
            float x = Math.max(tw / 2f + 2, Math.min(w - tw / 2f - 2, w / 2f));
            px.roundBox(c, x - tw / 2f, 60, tw, 12, 4, 0xFF3A2E5A);
            px.text(c, t.bubble, x, 63, 1, Pix.WHITE);
        }
    }

    private static int shownBubble(TaxiStage t) {
        return TaxiHintRules.bubble(t.learnT > 0 && t.learnId >= 0, t.nameT > 0 && t.nameKind >= 0, lineShown(t));
    }

    private static boolean lineShown(TaxiStage t) {
        return t.bubbleT > 0 && !t.bubble.isEmpty();
    }

    // ---------------------------------------------------------------- HUD and controls

    private void hud(Canvas c, Pix px, TaxiStage t, int w) {
        px.sprite(c, px.coin, 3, 2, 1);
        px.text(c, String.valueOf(t.game.coins), 24 + Pix.textWidth(String.valueOf(t.game.coins), 1) / 2f, 5, 1, 0xFFFFE27A);
        // the road bar: the taxi slides to the place
        float bx = 46, bw = w - 46 - 38, by = 5;
        px.rect(c, bx, by, bw, 5, 0xFF1E222A);
        px.rect(c, bx, by, bw * t.race.progress(), 5, 0xFF6CE05A);
        px.box(c, bx + bw * t.race.progress() - 4, by - 2, 8, 9, TaxiArt.YELLOW);
        TaxiArt.icon(px, c, t.destId, bx + bw + 8, by + 2.5f, 12);
    }

    private void controls(Canvas c, Pix px, TaxiStage t, int w) {
        TaxiRaceRules r = t.race;
        float[] b = t.boostRect(), pl = TaxiLayout.plate(w, t.game.safeR), lb = TaxiLayout.label(w, t.game.safeR);
        float ready = r.boostReady();
        boolean on = r.boosting() || t.boostHeld;
        int fill = ready >= 1f ? 0xFF4CD860 : 0xFFE0A030;
        px.roundBox(c, pl[0], pl[1], pl[2], pl[3], 6, 0xFF1E222A); // the dark plate: the button and its label read over any scenery
        px.roundBox(c, b[0], b[1], b[2], b[3], 6, on ? 0xFFFFE27A : 0xFF3A3F4A);
        px.rect(c, b[0] + 4, b[1] + b[3] - 8, (b[2] - 8) * ready, 4, fill);
        px.poly(c, 0xFFFFE27A, b[0] + b[2] / 2 - 2, b[1] + 3, b[0] + b[2] / 2 + 5, b[1] + 3, b[0] + b[2] / 2 + 1, b[1] + 10,
            b[0] + b[2] / 2 + 6, b[1] + 10, b[0] + b[2] / 2 - 4, b[1] + 21, b[0] + b[2] / 2 - 1, b[1] + 13, b[0] + b[2] / 2 - 6, b[1] + 13);
        if (!TaxiHintRules.showArrows(t.boarding, t.riding, t.finished(), lineShown(t), t.time, t.idle)) return;
        float pulse = (float) Math.abs(Math.sin(t.time * 4));
        float cx = t.carScreenX(), cy = TaxiStage.laneY(r.lanePos()) - 14;
        // arrows ahead of the car, only for the lanes it can still go to: swipe or tap
        if (TaxiLayout.arrowUseful(r.lane(), -1)) arrow(c, px, TaxiLayout.arrow(cx, cy, -1), -1, pulse);
        if (TaxiLayout.arrowUseful(r.lane(), 1)) arrow(c, px, TaxiLayout.arrow(cx, cy, 1), 1, pulse);
        px.hand(c, cx + 56, cy + 6 - pulse * 8);
        px.text(c, "TURBO", lb[0], lb[1], 1, 0xFFFFFFFF);
    }

    /** A small green arrow pointing up (dir -1) or down (dir +1), nudging a little in its direction. */
    private void arrow(Canvas c, Pix px, float[] at, int dir, float pulse) {
        float x = at[0], y = at[1] + dir * pulse * 2, d = dir;
        px.poly(c, Pix.OUTLINE, x - 8, y - d * 4, x + 8, y - d * 4, x, y + d * 7);
        px.poly(c, 0xFF4CD860, x - 6, y - d * 3, x + 6, y - d * 3, x, y + d * 5);
    }
}
