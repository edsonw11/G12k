package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the driver stage: a long side scrolling city with parallax, the open taxi with the boy and his companion, the HUD. Pix shapes only. */
final class TaxiStageView implements StageView {
    static final float SIDE_Y = 112f, ROAD_Y = 126f, FOOT_Y = 123f, CAR_Y = 158f, FAR_Y = 142f;

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        TaxiStage t = (TaxiStage) s;
        int w = t.viewW;
        float cam = t.cam;
        sky(c, px, t, w, cam);
        buildings(c, px, t, w, cam);
        street(c, px, t, w, cam);
        zone(c, px, t, w, cam);
        people(c, px, t, w, cam);
        roadThings(c, px, t, w, cam);
        traffic(c, px, t, w, cam);
        car(c, px, t, cam);
        markers(c, px, t, w, cam);
        popsAndBubbles(c, px, t, w, cam);
        hud(c, px, t, w);
        hints(c, px, t, w);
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
        // far hills
        float hc = cam * 0.15f;
        for (int i = (int) Math.floor(hc / 90f) - 1; i < (hc + w) / 90f + 2; i++) {
            float x = i * 90f - hc;
            px.oval(c, x + 45, SIDE_Y + 4, 62, 22 + TaxiArt.hash(i + 7) % 14, 0xFF9CCB8A);
        }
        // far skyline
        float sc = cam * 0.3f;
        for (int i = (int) Math.floor(sc / 26f) - 1; i < (sc + w) / 26f + 1; i++) {
            int hgt = 22 + TaxiArt.hash(i) % 34;
            float x = i * 26f - sc;
            px.rect(c, x, SIDE_Y - hgt, 24, hgt, i % 2 == 0 ? 0xFFA9C4DC : 0xFFB8CFE4);
            for (int r = 0; r < hgt / 12; r++) px.rect(c, x + 4, SIDE_Y - hgt + 4 + r * 10, 4, 4, 0xFFD8EAF6);
        }
    }

    private void buildings(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        // generic shops and houses and trees along the street
        for (int i = (int) Math.floor(cam / 70f) - 1; i < (cam + w) / 70f + 1; i++) {
            float wx = i * 70f + 20 + TaxiArt.hash(i) % 16;
            if (nearThing(t, wx, 62)) continue;
            float x = sx(wx, cam);
            int k = TaxiArt.hash(i + 31) % 5;
            if (k == 0) {
                px.rect(c, x - 1, SIDE_Y - 14, 2, 14, TaxiArt.BROWN);
                px.ball(c, x, SIDE_Y - 20, 8, 0xFF3FA84A);
            } else {
                TaxiArt.town(px, c, TaxiArt.hash(i), x, SIDE_Y);
            }
        }
        TaxiStage.Place dest = t.riding && t.hasTarget() ? t.placeById(t.destId[t.rides]) : null;
        for (TaxiStage.Place p : t.places) {
            float x = sx(p.x, cam);
            if (x < -40 || x > w + 40) continue;
            TaxiArt.building(px, c, p.id, x, SIDE_Y);
            if (p == dest) {
                float bob = (float) Math.sin(t.time * 5) * 2;
                px.poly(c, 0xFFFFE27A, x - 5, SIDE_Y - 70 + bob, x + 5, SIDE_Y - 70 + bob, x, SIDE_Y - 62 + bob);
            }
        }
    }

    private boolean nearThing(TaxiStage t, float wx, float gap) {
        for (TaxiStage.Place p : t.places) if (Math.abs(p.x - wx) < gap) return true;
        for (float p : t.pickX) if (Math.abs(p - wx) < gap) return true;
        for (TaxiStage.Light l : t.lights) if (Math.abs(l.x - wx) < gap * 0.5f) return true;
        return false;
    }

    private void street(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        px.rect(c, 0, SIDE_Y, w, 14, 0xFFC9C3B8);
        px.rect(c, 0, SIDE_Y + 12, w, 2, 0xFFA8A296);
        int first = (int) Math.floor(cam / 20f) - 1;
        for (int i = first; i < (cam + w) / 20f + 1; i++) px.rect(c, i * 20f - cam, SIDE_Y, 1, 12, 0xFFB0AA9E);
        px.rect(c, 0, ROAD_Y, w, 46, 0xFF5A5F6A);
        px.rect(c, 0, ROAD_Y, w, 2, 0xFF7A7F8A);
        px.rect(c, 0, 172, w, 8, 0xFF6CCB5A);
        px.rect(c, 0, 171, w, 1, Pix.OUTLINE);
        int d0 = (int) Math.floor(cam / 36f) - 1;
        for (int i = d0; i < (cam + w) / 36f + 1; i++) px.rect(c, i * 36f - cam, 150, 20, 2, 0xFFF4F0D0);
        // lamps
        for (int i = (int) Math.floor(cam / 75f) - 1; i < (cam + w) / 75f + 1; i++) {
            float wx = i * 75f + 50 + TaxiArt.hash(i + 5) % 12;
            if (i % 2 != 0 || nearThing(t, wx, 30)) continue;
            float x = sx(wx, cam);
            px.rect(c, x - 1, SIDE_Y - 24, 2, 24, 0xFF5A5F6A);
            px.rect(c, x - 1, SIDE_Y - 25, 6, 2, 0xFF5A5F6A);
            px.circle(c, x + 5, SIDE_Y - 22, 2, 0xFFFFE27A);
        }
    }

    /** The glowing zone on the road where the car has to stop, with two little flags. */
    private void zone(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        if (!t.hasTarget()) return;
        float r = t.zoneR();
        float x = sx(t.targetX(), cam);
        if (x + r < -4 || x - r > w + 4) return;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t.time * 5);
        int alpha = 0x50 + (int) (pulse * 0x50);
        int glow = (alpha << 24) | (t.riding ? 0x6CE05A : 0xFFE27A);
        int edge = t.riding ? 0xFF6CE05A : 0xFFFFE27A;
        px.rect(c, x - r, 146, r * 2, 26, glow);
        px.rect(c, x - r, 146, r * 2, 1.5f, edge);
        px.rect(c, x - r, 170.5f, r * 2, 1.5f, edge);
        for (int i = 0; i < 2; i++) {
            float fx = x + (i == 0 ? -r : r);
            px.rect(c, fx - 1, 120, 2, 52, 0xFF5A5F6A);
            float fl = fx - (i == 0 ? 0 : 14) - 1;
            if (c instanceof HdCanvas) px.round(c, fl, 119, 16, 12, 2.5f, Pix.OUTLINE); // 32 bits: soft corners
            else px.poly(c, Pix.OUTLINE, fl, 119, fl + 16, 119, fl + 16, 131, fl, 131);
            px.rect(c, fx - (i == 0 ? 0 : 13), 120, 13, 10, edge);
            px.rect(c, fx - (i == 0 ? -4 : 8), 122, 5, 6, Pix.WHITE);
        }
        // big arrows pointing down into the zone
        float bob = (float) Math.sin(t.time * 6) * 2;
        px.poly(c, Pix.OUTLINE, x - 8, 98 + bob, x + 8, 98 + bob, x + 8, 108 + bob, x + 13, 108 + bob, x, 120 + bob, x - 13, 108 + bob, x - 8, 108 + bob);
        px.poly(c, edge, x - 6.5f, 99.5f + bob, x + 6.5f, 99.5f + bob, x + 6.5f, 109.5f + bob, x + 10.5f, 109.5f + bob, x, 118 + bob, x - 10.5f, 109.5f + bob, x - 6.5f, 109.5f + bob);
    }

    private void people(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        if (t.hasTarget() && !t.riding) {
            float x = sx(t.pickX[t.rides], cam);
            if (t.pickT < 0 && x > -30 && x < w + 30) {
                TaxiArt.person(px, c, t.ptype[t.rides], x, FOOT_Y, t.time, true);
                // a big pin over the waving passenger
                float bob = (float) Math.abs(Math.sin(t.time * 4)) * 4;
                TaxiArt.pin(px, c, x, 70 - bob, 14);
            }
        }
        if (t.pickT >= 0) {
            float k = t.pickT / 0.8f;
            float x = sx(t.pickFrom + (t.carX - t.pickFrom) * k, cam);
            TaxiArt.person(px, c, t.ptype[Math.max(0, t.rides)], x, FOOT_Y + k * 30, t.time, false);
        }
        if (t.dropT >= 0) {
            float k = t.dropT / 1.8f;
            TaxiStage.Place p = t.placeById(t.dropDest);
            float tx = p != null ? p.x : t.dropX + 60;
            float x = sx(t.dropX + (tx - t.dropX) * Math.min(1f, k * 1.3f), cam);
            float y = FOOT_Y + 30 * (1f - Math.min(1f, k * 3f));
            if (k < 0.8f) TaxiArt.person(px, c, t.dropType, x, y, t.time, k > 0.45f);
            if (k > 0.1f) px.sparkle(c, x, 92, Math.min(1f, k));
        }
    }

    private void roadThings(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        for (TaxiStage.Bump b : t.bumps) {
            float x = sx(b.x, cam);
            if (x > -95 && x < w + 20) TaxiArt.bump(px, c, x);
        }
        for (TaxiStage.Crossing k : t.crossings) {
            float x = sx(k.x, cam);
            if (x < -40 || x > w + 40) continue;
            TaxiArt.zebra(px, c, x);
            TaxiArt.crossSign(px, c, x - 36);
        }
        for (TaxiStage.Light l : t.lights) {
            float x = sx(l.x, cam);
            if (x > -30 && x < w + 20) TaxiArt.light(px, c, x, t.isRed(l));
        }
        for (TaxiStage.Coin k : t.coins) {
            float x = sx(k.x, cam);
            if (k.taken || x < -10 || x > w + 10) continue;
            float spin = (float) Math.abs(Math.cos(t.time * 4 + k.x * 0.1f));
            float cw = px.coin.getWidth(), ch = px.coin.getHeight();
            float y = CAR_Y - 42 - k.y + (float) Math.sin(t.time * 3 + k.x) * 1.5f;
            if (spin > 0.35f) px.sprite(c, px.coin, x - cw / 2, y - ch / 2, 1);
            else px.rect(c, x - 1, y - ch / 2, 2, ch, 0xFFFFD43B);
        }
    }

    private void traffic(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        for (TaxiStage.Other o : t.others) {
            if (!o.spawned || o.gone) continue;
            float x = sx(o.x, cam);
            if (x > -40 && x < w + 40) TaxiArt.other(px, c, x, FAR_Y, o.color, o.beepT, -o.x * 0.2f);
        }
        for (TaxiStage.Crossing k : t.crossings) {
            float x = sx(k.x, cam);
            if (x < -30 || x > w + 30) continue;
            if (k.animal()) {
                if (k.t < 0) continue;
                if (k.kind == TaxiStage.DUCK) TaxiArt.ducks(px, c, x, k.progress(), t.time);
                else TaxiArt.crosser(px, c, k.kind, x, k.progress(), t.time);
            } else {
                // the pedestrian waits on the near grass, then walks over the zebra and waves thank you
                float y = 171 - (k.t < 0 ? 0 : k.progress() * 42);
                if (k.done && k.after > TaxiStage.WAVE_T) continue;
                TaxiArt.person(px, c, k.look, x, y, t.time, k.done);
                if (k.done) px.text(c, "OBRIGADO!", x, y - 38, 1, 0xFFFFFFFF);
            }
        }
    }

    private void car(Canvas c, Pix px, TaxiStage t, float cam) {
        float x = t.carX - cam;
        float v = Math.abs(t.speed) / TaxiStage.VMAX;
        float bob = (float) Math.sin(t.carX * 0.35f) * 0.6f * v;
        float wob = t.wobbleT > 0 ? (float) Math.sin(t.wobbleT * 40) * 1.2f : 0;
        float hop = t.hopT > 0 ? -(float) Math.sin((1f - t.hopT / 0.5f) * Math.PI) * 5f : 0;
        float yb = CAR_Y + bob + wob + hop;
        if (t.speed > 5) {
            for (int i = 0; i < 3; i++) {
                float k = ((t.time * 2 + i * 0.33f) % 1f);
                px.circle(c, x - 36 - k * 14, yb - 3 - k * 6, 1.5f + k * 2, 0xFFD8DCE4);
            }
        }
        TaxiArt.car(px, c, x, yb, t.carX * 0.2f, t.time, t.riding ? t.ptype[t.rides] : -1, riders(px, t.game), t.lean, t.backing, ((int) (t.time * 3)) % 2 == 0);
        if (t.honkT > 0) {
            float k = 1f - t.honkT / 0.5f;
            for (int i = 0; i < 3; i++) {
                float r = 5 + i * 5 + k * 6;
                px.line(c, x + 38 + r, yb - 14 - r * 0.5f, x + 40 + r, yb - 14, 1, 0xFFFFFFFF);
                px.line(c, x + 40 + r, yb - 14, x + 38 + r, yb - 14 + r * 0.5f, 1, 0xFFFFFFFF);
            }
            px.text(c, "BIP BIP!", x + 56, yb - 46, 1, 0xFFFFE27A);
        }
        if (t.backing) px.text(c, "RÉ! RÉ!", x, yb - 52, 1, 0xFFFFFFFF);
        if (t.finished()) px.sparkle(c, x, yb - 24, (t.finishedTime * 1.5f) % 1f);
    }

    /** The companion (or the two of the trio) first, the boy last: they sit from the back to the front. */
    private Bitmap[] riders(Pix px, Game g) {
        if (g.companion == Game.C_TRIO) return new Bitmap[]{px.comp[Game.C_BIA][0], px.comp[Game.C_PEDRO][0], px.kid0};
        return new Bitmap[]{px.comp[g.companion][0], px.kid0};
    }

    /** The big pointers: the place bubble over the destination, and an edge bubble when the target is off screen. */
    private void markers(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        if (!t.hasTarget()) return;
        float x = sx(t.targetX(), cam);
        float pulse = (float) Math.sin(t.time * 4);
        if (t.riding) {
            if (x > 14 && x < w - 14) {
                bigBubble(c, px, x, 40 + pulse * 2, t.destId[t.rides], 26);
            } else if (x >= w - 14) {
                edgeBubble(c, px, w - 22, 76, t.destId[t.rides], pulse);
            }
        } else if (x >= w - 14) {
            float ey = 76;
            px.roundBox(c, w - 34, ey - 12, 24, 24, 5, 0xFFFFFFFF);
            TaxiArt.pin(px, c, w - 22, ey + 9 - Math.abs(pulse) * 2, 14);
            arrow(c, px, w - 8 + pulse * 1.5f, ey);
        }
    }

    private void edgeBubble(Canvas c, Pix px, float x, float y, int id, float pulse) {
        px.roundBox(c, x - 12, y - 12, 24, 24, 5, Pix.WHITE);
        TaxiArt.icon(px, c, id, x, y, 20);
        arrow(c, px, x + 14 + pulse * 1.5f, y);
    }

    private void arrow(Canvas c, Pix px, float x, float y) {
        px.poly(c, Pix.OUTLINE, x - 5, y - 7, x + 3, y, x - 5, y + 7);
        px.poly(c, 0xFFFFE27A, x - 3.5f, y - 5, x + 1, y, x - 3.5f, y + 5);
    }

    /** A big speech bubble with the picture of a place, tail pointing down to x,y+size. */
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
        if (t.nameT > 0 && t.nameKind >= 0) {
            // the name of the crossing animal in English and Spanish, joined with a dash (the font has no slash)
            String name = TaxiStage.label(t.nameKind);
            int sc = Pix.textWidth(name, 2) + 16 <= w - 8 ? 2 : 1;
            int tw = Pix.textWidth(name, sc) + 14;
            float x = w / 2f, y = 40;
            px.roundBox(c, x - tw / 2f, y, tw, sc == 2 ? 20 : 14, 6, 0xFF3A2E5A);
            px.text(c, name, x, y + (sc == 2 ? 4 : 3), sc, 0xFFFFE27A);
        }
        if (t.learnT > 0 && t.learnId >= 0) {
            float k = Math.min(1f, (3.4f - t.learnT) * 5f);
            String en = TaxiStage.EN[t.learnId], es = TaxiStage.ES[t.learnId];
            int tw = Math.max(Pix.textWidth(en, 2), Pix.textWidth(es, 1)) + 44;
            float x = w / 2f, y = 54 - (1f - k) * 20;
            px.roundBox(c, x - tw / 2f, y, tw, 34, 6, 0xFF3A2E5A);
            TaxiArt.icon(px, c, t.learnId, x - tw / 2f + 18, y + 17, 22);
            px.text(c, en, x + 14, y + 6, 2, 0xFFFFE27A);
            px.text(c, es, x + 14, y + 23, 1, Pix.WHITE);
        } else if (t.bubbleT > 0 && !t.bubble.isEmpty()) {
            int tw = Pix.textWidth(t.bubble, 1) + 10;
            float x = Math.max(tw / 2f + 2, Math.min(w - tw / 2f - 2, w / 2f));
            px.roundBox(c, x - tw / 2f, 60, tw, 12, 4, 0xFF3A2E5A);
            px.text(c, t.bubble, x, 63, 1, Pix.WHITE);
        }
    }

    // ---------------------------------------------------------------- HUD

    private void hud(Canvas c, Pix px, TaxiStage t, int w) {
        px.sprite(c, px.coin, 3, 2, 1);
        px.text(c, String.valueOf(t.game.coins), 24 + Pix.textWidth(String.valueOf(t.game.coins), 1) / 2f, 5, 1, 0xFFFFE27A);
        float x0 = 46;
        for (int i = 0; i < TaxiStage.RIDES; i++) {
            float x = x0 + i * 12;
            boolean done = i < t.rides;
            boolean now = i == t.rides && t.riding;
            px.ball(c, x, 4, 2.5f, done || now ? TaxiArt.SKIN : 0xFFB8BECA);
            px.roundBox(c, x - 3.5f, 8, 7, 5, 2, done ? 0xFF4CB85A : now ? 0xFFFFD43B : 0xFF8A8F9A);
        }
        float fx = x0 + TaxiStage.RIDES * 12 + 8;
        if (t.riding) {
            int fc = t.face == 3 ? 0xFF6CE05A : t.face == 2 ? 0xFFFFD43B : 0xFFFF9A4A;
            px.ball(c, fx, 8, 5f, fc);
            px.rect(c, fx - 2.5f, 6, 1.5f, 2, Pix.OUTLINE);
            px.rect(c, fx + 1, 6, 1.5f, 2, Pix.OUTLINE);
            px.rect(c, fx - 2, t.face == 3 ? 10 : 10.5f, 4, 1, Pix.OUTLINE);
        }
        if (!t.hasTarget()) return;
        // the target panel: icon, arrow, distance and a bar that shrinks as we get closer
        float mx = 4, mw = w - 38, my = 17;
        px.roundBox(c, mx, my, mw, 16, 4, 0xFF3A3F4A);
        float pulse = (float) Math.sin(t.time * 6);
        if (t.riding) {
            px.roundBox(c, mx + 3, my + 2, 12, 12, 3, Pix.WHITE);
            TaxiArt.icon(px, c, t.destId[t.rides], mx + 9, my + 8, 10);
        } else {
            px.roundBox(c, mx + 3, my + 2, 12, 12, 3, Pix.WHITE);
            TaxiArt.pin(px, c, mx + 9, my + 14, 7);
        }
        boolean behind = t.targetX() < t.carX;
        float ax = mx + 22 + (behind ? -pulse : pulse) * 1.5f;
        if (behind) px.poly(c, 0xFFFFE27A, ax + 5, my + 4, ax, my + 8, ax + 5, my + 12);
        else px.poly(c, 0xFFFFE27A, ax, my + 4, ax + 5, my + 8, ax, my + 12);
        String d = t.meters() + " M";
        px.text(c, d, mx + 32 + Pix.textWidth(d, 1) / 2f, my + 4.5f, 1, Pix.WHITE);
        float bx = mx + 32 + Pix.textWidth("999 M", 1) + 6, bw = mw - (bx - mx) - 6;
        if (bw > 14) {
            float seg = Math.max(1f, Math.abs(t.targetX() - t.legStart()));
            float left = Math.max(0f, Math.min(1f, t.distToTarget() / seg));
            px.rect(c, bx, my + 5.5f, bw, 5, 0xFF1E222A);
            px.rect(c, bx, my + 5.5f, bw * left, 5, t.riding ? 0xFF6CE05A : 0xFFFFE27A);
            px.box(c, bx + bw * left - 3, my + 4, 6, 8, TaxiArt.YELLOW);
        }
        if (t.stars > 0) px.text(c, "x" + t.stars, fx + 24, 5, 1, Pix.WHITE);
    }

    private void hints(Canvas c, Pix px, TaxiStage t, int w) {
        boolean show = t.time < 6f || (t.idle > 2.5f && !t.finished());
        if (!show || t.hold) return;
        float pulse = (float) Math.abs(Math.sin(t.time * 4));
        float rx = w * 0.75f, lx = w * 0.25f;
        px.rect(c, w / 2f, 174, w / 2f, 6, 0x30FFFFFF);
        px.rect(c, 0, 174, w / 2f, 6, 0x20FFFFFF);
        // go arrow on the right half
        float a = rx - 22 + pulse * 6;
        px.poly(c, Pix.OUTLINE, a - 1, 90, a + 19, 90, a + 19, 86, a + 33, 94.5f, a + 19, 103, a + 19, 99, a - 1, 99);
        px.poly(c, 0xFF4CD860, a, 91, a + 20, 91, a + 20, 88, a + 31, 94.5f, a + 20, 101, a + 20, 98, a, 98);
        px.hand(c, rx + 18, 92 - pulse * 3);
        // horn on the left half
        px.poly(c, Pix.OUTLINE, lx - 12, 91, lx - 6, 91, lx + 1, 85, lx + 1, 104, lx - 6, 98, lx - 12, 98);
        px.poly(c, 0xFFFFD43B, lx - 11, 92, lx - 5, 92, lx, 87, lx, 102, lx - 5, 97, lx - 11, 97);
        for (int i = 0; i < 2; i++) px.line(c, lx + 4 + i * 5, 90 - i, lx + 6 + i * 5, 94.5f, 1, 0xFFFFFFFF);
        px.hand(c, lx + 14, 92 + pulse * 2);
    }
}
