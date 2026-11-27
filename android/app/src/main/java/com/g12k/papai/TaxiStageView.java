package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the taxi stage: a side view street that scrolls, the yellow car, passengers, places and the HUD. Pix shapes only. */
final class TaxiStageView implements StageView {
    static final float SIDE_Y = 112f, FOOT_Y = 124f, CAR_Y = 146f;

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        TaxiStage t = (TaxiStage) s;
        int w = t.viewW;
        float cam = t.carX - t.carScreenX();
        sky(c, px, t, w, cam);
        street(c, px, t, w, cam);
        places(c, px, t, w, cam);
        people(c, px, t, cam);
        roadThings(c, px, t, w, cam);
        car(c, px, t, cam);
        popsAndBubbles(c, px, t, w, cam);
        hud(c, px, t, w);
        hints(c, px, t, w);
    }

    private static float sx(float wx, float cam) {
        return wx - cam;
    }

    private void sky(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        px.rect(c, 0, 0, w, 40, 0xFF7CC8F0);
        px.rect(c, 0, 40, w, 40, 0xFF9AD8F6);
        px.rect(c, 0, 80, w, 40, 0xFFBDE6F8);
        px.circle(c, w - 52, 44, 9, 0xFFFFE27A);
        float cc = cam * 0.1f;
        for (int i = (int) Math.floor(cc / 110f) - 1; i < (cc + w) / 110f + 1; i++) {
            float x = i * 110f + TaxiArt.hash(i) % 50 - cc;
            float y = 34 + TaxiArt.hash(i + 99) % 26;
            px.oval(c, x, y, 16, 5, 0xFFFFFFFF);
            px.oval(c, x + 10, y - 4, 10, 5, 0xFFFFFFFF);
        }
        float sc = cam * 0.3f;
        for (int i = (int) Math.floor(sc / 26f) - 1; i < (sc + w) / 26f + 1; i++) {
            int hgt = 22 + TaxiArt.hash(i) % 34;
            float x = i * 26f - sc;
            px.rect(c, x, SIDE_Y - hgt, 24, hgt, i % 2 == 0 ? 0xFFA9C4DC : 0xFFB8CFE4);
            for (int r = 0; r < hgt / 12; r++) px.rect(c, x + 4, SIDE_Y - hgt + 4 + r * 10, 4, 4, 0xFFD8EAF6);
        }
    }

    private void street(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        px.rect(c, 0, SIDE_Y, w, 14, 0xFFC9C3B8);
        px.rect(c, 0, SIDE_Y + 12, w, 2, 0xFFA8A296);
        int first = (int) Math.floor(cam / 20f) - 1;
        for (int i = first; i < (cam + w) / 20f + 1; i++) px.rect(c, i * 20f - cam, SIDE_Y, 1, 12, 0xFFB0AA9E);
        px.rect(c, 0, 126, w, 46, 0xFF5A5F6A);
        px.rect(c, 0, 126, w, 2, 0xFF7A7F8A);
        px.rect(c, 0, 172, w, 8, 0xFF6CCB5A);
        px.rect(c, 0, 171, w, 1, Pix.OUTLINE);
        int d0 = (int) Math.floor(cam / 36f) - 1;
        for (int i = d0; i < (cam + w) / 36f + 1; i++) px.rect(c, i * 36f - cam, 152, 20, 2, 0xFFF4F0D0);
        // street trees and lamps on the sidewalk
        for (int i = (int) Math.floor(cam / 75f) - 1; i < (cam + w) / 75f + 1; i++) {
            float wx = i * 75f + 20 + TaxiArt.hash(i) % 20;
            if (nearThing(t, wx, 38)) continue;
            float x = sx(wx, cam);
            if (i % 2 == 0) {
                px.rect(c, x - 1, SIDE_Y - 12, 2, 12, TaxiArt.BROWN);
                px.ball(c, x, SIDE_Y - 17, 6, 0xFF3FA84A);
            } else {
                px.rect(c, x - 1, SIDE_Y - 26, 2, 26, 0xFF5A5F6A);
                px.rect(c, x - 1, SIDE_Y - 27, 6, 2, 0xFF5A5F6A);
                px.circle(c, x + 5, SIDE_Y - 24, 2, 0xFFFFE27A);
            }
        }
    }

    private boolean nearThing(TaxiStage t, float wx, float gap) {
        for (TaxiStage.Place p : t.places) if (Math.abs(p.x - wx) < gap) return true;
        for (float p : t.pickX) if (Math.abs(p - wx) < gap) return true;
        for (TaxiStage.Light l : t.lights) if (Math.abs(l.x - wx) < gap) return true;
        return false;
    }

    private void places(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        TaxiStage.Place dest = t.riding && t.hasTarget() ? t.destPlace() : null;
        for (TaxiStage.Place p : t.places) {
            float x = sx(p.x, cam);
            if (x < -40 || x > w + 40) continue;
            TaxiArt.building(px, c, p.id, x, SIDE_Y);
            if (p == dest) {
                float near = Math.abs(p.x - t.carX);
                boolean blink = near < 170 && ((int) (t.time * 5)) % 2 == 0;
                float bob = (float) Math.sin(t.time * 5) * 2;
                if (blink) {
                    px.rect(c, x - 25, SIDE_Y - 57, 50, 1, 0xFFFFE27A);
                    px.rect(c, x - 25, SIDE_Y + 1, 50, 1, 0xFFFFE27A);
                    px.rect(c, x - 25, SIDE_Y - 57, 1, 59, 0xFFFFE27A);
                    px.rect(c, x + 24, SIDE_Y - 57, 1, 59, 0xFFFFE27A);
                }
                px.poly(c, 0xFFFFE27A, x - 4, SIDE_Y - 66 + bob, x + 4, SIDE_Y - 66 + bob, x, SIDE_Y - 60 + bob);
            }
        }
    }

    private void people(Canvas c, Pix px, TaxiStage t, float cam) {
        if (t.hasTarget() && !t.riding) {
            float x = sx(t.pickX[t.rides], cam);
            float lift = (float) Math.sin(t.time * 6) * 0.8f;
            px.rect(c, x - 9, SIDE_Y + 11, 18, 2, 0xFFFFE27A);
            if (t.pickT < 0) {
                TaxiArt.person(px, c, t.ptype[t.rides], x, FOOT_Y - 2, t.time, true);
                bubble(c, px, x, 78 + lift, t.destId[t.rides], 18);
            }
        }
        if (t.pickT >= 0) {
            float k = t.pickT / 0.6f;
            float x = sx(t.pickFrom + (t.carX - t.pickFrom) * k, cam);
            TaxiArt.person(px, c, t.ptype[Math.max(0, t.rides)], x, FOOT_Y - 2 + k * 6, t.time, false);
        }
        if (t.dropT >= 0) {
            float k = t.dropT / 1.6f;
            TaxiStage.Place p = t.placeById(t.dropDest);
            float tx = p != null ? p.x : t.dropX + 60;
            float x = sx(t.dropX + (tx - t.dropX) * Math.min(1f, k * 1.4f), cam);
            if (k < 0.8f) TaxiArt.person(px, c, t.dropType, x, FOOT_Y - 4 - k * 6, t.time, k > 0.5f);
            if (k > 0.2f) px.sparkle(c, x, 92, Math.min(1f, k));
        }
        for (TaxiStage.Pigeon g : t.pigeons) {
            float x = sx(g.x, cam);
            if (x < -10 || x > t.viewW + 10) continue;
            TaxiArt.pigeon(px, c, x, SIDE_Y + 10, g.fly, t.time);
        }
    }

    /** A speech bubble with a picture of a place in it, tail pointing down to x,y+size. */
    private void bubble(Canvas c, Pix px, float x, float y, int id, float size) {
        px.roundBox(c, x - size / 2 - 2, y - size / 2 - 2, size + 4, size + 4, 4, Pix.WHITE);
        px.poly(c, Pix.OUTLINE, x - 4, y + size / 2 + 2, x + 4, y + size / 2 + 2, x, y + size / 2 + 8);
        px.poly(c, Pix.WHITE, x - 3, y + size / 2 + 1, x + 3, y + size / 2 + 1, x, y + size / 2 + 6);
        TaxiArt.icon(px, c, id, x, y, size - 2);
    }

    private void roadThings(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        for (TaxiStage.Light l : t.lights) {
            float x = sx(l.x, cam);
            if (x > -20 && x < w + 20) TaxiArt.light(px, c, x, t.isRed(l));
        }
        for (TaxiStage.Spot p : t.puddles) {
            float x = sx(p.x, cam);
            if (x > -20 && x < w + 20) TaxiArt.puddle(px, c, x, 150);
        }
        for (TaxiStage.Spot k : t.cones) {
            float x = sx(k.x, cam);
            if (x > -20 && x < w + 20) TaxiArt.cone(px, c, x, 150, k.used);
        }
    }

    private void car(Canvas c, Pix px, TaxiStage t, float cam) {
        float x = t.carScreenX();
        float v = Math.abs(t.speed) / TaxiStage.VMAX;
        float bob = (float) Math.sin(t.carX * 0.5f) * 0.7f * v;
        float wob = t.wobbleT > 0 ? (float) Math.sin(t.wobbleT * 40) * 1.5f : 0;
        int pass = t.riding ? t.ptype[t.rides] : -1;
        float yb = CAR_Y + bob + wob;
        // exhaust
        if (t.speed > 5) {
            for (int i = 0; i < 3; i++) {
                float k = ((t.time * 2 + i * 0.33f) % 1f);
                px.circle(c, x - 30 - k * 14, yb - 3 - k * 6, 1.5f + k * 2, 0xFFD8DCE4);
            }
        }
        TaxiArt.car(px, c, x, yb, t.carX * 0.2f, t.time, pass, t.backing, ((int) (t.time * 3)) % 2 == 0);
        if (t.riding) bubble(c, px, x + 6, 82, t.destId[t.rides], 14);
        if (t.splashT > 0) {
            float k = 1f - t.splashT / 0.7f;
            for (int i = 0; i < 7; i++) {
                float a = i * 0.45f;
                float dx = (float) Math.cos(a) * (6 + k * 16);
                float dy = -(float) Math.sin(a) * (4 + k * 16) + k * k * 14;
                px.circle(c, x + 14 + dx - 6, yb + 2 + dy - 6, 1.6f, 0xFF9AD8F6);
            }
        }
        if (t.honkT > 0) {
            float k = 1f - t.honkT / 0.5f;
            for (int i = 0; i < 3; i++) {
                float r = 5 + i * 5 + k * 6;
                px.line(c, x + 32 + r, yb - 12 - r * 0.5f, x + 34 + r, yb - 12, 1, 0xFFFFFFFF);
                px.line(c, x + 34 + r, yb - 12, x + 32 + r, yb - 12 + r * 0.5f, 1, 0xFFFFFFFF);
            }
            px.text(c, "BIP BIP!", x + 50, yb - 40, 1, 0xFFFFE27A);
        }
        if (t.backing) px.text(c, "RÉ! RÉ!", x, yb - 40, 1, 0xFFFFFFFF);
        if (t.finished()) px.sparkle(c, x, yb - 20, (t.finishedTime * 1.5f) % 1f);
    }

    private void popsAndBubbles(Canvas c, Pix px, TaxiStage t, int w, float cam) {
        for (TaxiStage.Pop p : t.pops) {
            float x = Math.max(24, Math.min(w - 24, sx(p.x, cam)));
            px.text(c, p.text, x, p.y - p.t * 22, 1, p.color);
        }
        if (t.bubbleT > 0 && !t.bubble.isEmpty()) {
            int tw = Pix.textWidth(t.bubble, 1) + 10;
            float x = Math.max(tw / 2f + 2, Math.min(w - tw / 2f - 2, w / 2f));
            px.roundBox(c, x - tw / 2f, 31, tw, 12, 4, 0xFF3A2E5A);
            px.text(c, t.bubble, x, 34, 1, Pix.WHITE);
        }
    }

    private void hud(Canvas c, Pix px, TaxiStage t, int w) {
        px.sprite(c, px.coin, 3, 2, 1);
        px.text(c, String.valueOf(t.game.coins), 24 + Pix.textWidth(String.valueOf(t.game.coins), 1) / 2f, 5, 1, 0xFFFFE27A);
        float x0 = 46;
        for (int i = 0; i < TaxiStage.RIDES; i++) {
            float x = x0 + i * 12;
            boolean done = i < t.rides;
            int col = done ? 0xFF4CB85A : (i == t.rides && t.riding ? 0xFFFFD43B : 0xFF8A8F9A);
            px.ball(c, x, 4, 2.5f, done || (i == t.rides && t.riding) ? TaxiArt.SKIN : 0xFFB8BECA);
            px.roundBox(c, x - 3.5f, 8, 7, 5, 2, col);
        }
        float fx = x0 + TaxiStage.RIDES * 12 + 10;
        if (t.riding) {
            int fc = t.face == 3 ? 0xFF6CE05A : t.face == 2 ? 0xFFFFD43B : 0xFFFF9A4A;
            px.ball(c, fx, 8, 5.5f, fc);
            px.rect(c, fx - 2.5f, 6, 1.5f, 2, Pix.OUTLINE);
            px.rect(c, fx + 1, 6, 1.5f, 2, Pix.OUTLINE);
            if (t.face == 3) {
                px.rect(c, fx - 2.5f, 10, 5, 1, Pix.OUTLINE);
                px.rect(c, fx - 3.5f, 9, 1, 1, Pix.OUTLINE);
                px.rect(c, fx + 2.5f, 9, 1, 1, Pix.OUTLINE);
            } else if (t.face == 2) {
                px.rect(c, fx - 2, 10.5f, 4, 1, Pix.OUTLINE);
            } else {
                px.rect(c, fx - 2.5f, 10.5f, 5, 1, Pix.OUTLINE);
                px.rect(c, fx - 3.5f, 11.5f, 1, 1, Pix.OUTLINE);
                px.rect(c, fx + 2.5f, 11.5f, 1, 1, Pix.OUTLINE);
            }
        }
        if (t.stars > 0) {
            px.sprite(c, px.star, fx + 12, 3, 1);
            px.text(c, "x" + t.stars, fx + 28, 5, 1, Pix.WHITE);
        }
        // mini map strip, keeps the top right corner free
        float mx = 4, mw = w - 38, my = 18;
        px.roundBox(c, mx, my, mw, 8, 3, 0xFF3A3F4A);
        float total = Math.max(1f, t.endX);
        if (t.hasTarget() && !t.riding) {
            float pxm = mx + 4 + (mw - 8) * Math.min(1f, t.pickX[t.rides] / total);
            px.ball(c, pxm, my + 4, 2.2f, TaxiArt.SKIN);
        }
        if (t.riding) {
            float dxm = mx + 4 + (mw - 8) * Math.min(1f, t.destPlace().x / total);
            TaxiArt.icon(px, c, t.destId[t.rides], dxm, my + 4, 10);
        }
        float cxm = mx + 4 + (mw - 8) * Math.max(0f, Math.min(1f, t.carX / total));
        px.box(c, cxm - 3, my + 2, 6, 4, TaxiArt.YELLOW);
    }

    private void hints(Canvas c, Pix px, TaxiStage t, int w) {
        boolean show = t.time < 6f || (t.idle > 2.5f && !t.finished());
        if (!show || t.hold) return;
        float pulse = (float) Math.abs(Math.sin(t.time * 4));
        float rx = w * 0.75f, lx = w * 0.25f;
        px.rect(c, w / 2f, 154, w / 2f, 17, 0x30FFFFFF);
        px.rect(c, 0, 154, w / 2f, 17, 0x20FFFFFF);
        px.rect(c, w / 2f, 154, 1, 17, 0x55FFFFFF);
        // go arrow on the right half
        float a = rx - 22 + pulse * 6;
        px.poly(c, Pix.OUTLINE, a - 1, 158, a + 19, 158, a + 19, 154, a + 33, 162.5f, a + 19, 171, a + 19, 167, a - 1, 167);
        px.poly(c, 0xFF4CD860, a, 159, a + 20, 159, a + 20, 156, a + 31, 162.5f, a + 20, 169, a + 20, 166, a, 166);
        px.hand(c, rx + 18, 160 - pulse * 3);
        // horn on the left half
        px.poly(c, Pix.OUTLINE, lx - 12, 159, lx - 6, 159, lx + 1, 153, lx + 1, 172, lx - 6, 166, lx - 12, 166);
        px.poly(c, 0xFFFFD43B, lx - 11, 160, lx - 5, 160, lx, 155, lx, 170, lx - 5, 165, lx - 11, 165);
        for (int i = 0; i < 2; i++) px.line(c, lx + 4 + i * 5, 158 - i, lx + 6 + i * 5, 162.5f, 1, 0xFFFFFFFF);
        px.hand(c, lx + 14, 160 + pulse * 2);
    }
}
