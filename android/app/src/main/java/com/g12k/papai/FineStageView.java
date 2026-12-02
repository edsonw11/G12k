package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Draws the fine cutscene in side view: a street with parallax houses and trees, the sidewalk in front, the police car,
 * the officer, the family and their car, the tow truck, and the floating MULTA text.
 */
final class FineStageView implements StageView {
    private static final float ROAD_TOP = 120f, CURB = 152f, SIDEWALK = 155f;

    private static float mod(float v, float m) {
        float r = v % m;
        return r < 0 ? r + m : r;
    }

    @Override
    public void draw(Canvas c, Pix px, Stage st) {
        FineStage s = (FineStage) st;
        int w = s.viewW;
        sky(c, px, s, w);
        street(c, px, s, w);
        if (s.towOn && s.towY < 141f) tow(c, px, s);
        if (s.policeL < w) FineArt.police(c, px, s.policeL, FineStage.BASE, s.lights, ((int) (s.time * 4)) % 2, s.doorPoliceOpen);
        if (s.carOn) familyCar(c, px, s);
        if (s.towOn && s.towY >= 141f) tow(c, px, s);
        if (s.towOn) FineArt.cable(c, px, s.tipX, s.tipY, s.cableX, s.cableY, s.cableLower);
        sidewalk(c, px, s, w);
        people(c, px, s);
        effects(c, px, s, w);
        hud(c, px, s, w);
    }

    private void sky(Canvas c, Pix px, FineStage s, int w) {
        for (int i = 0; i < 5; i++) px.rect(c, 0, i * 20, w, 21, FineArt.mix(0xFF7FD0F5, 0xFFD6F0FB, i / 4f));
        px.circle(c, w * 0.25f, 24, 9, 0xFFFFE066);
        float period = w + 90f;
        for (int i = 0; i < 3; i++) {
            float x = mod(s.scn[i] % w + s.time * 3f - s.scroll * 0.05f, period) - 45f;
            float y = 14 + (s.scn[i + 3] % 28);
            px.oval(c, x, y, 16, 5, Pix.WHITE);
            px.oval(c, x + 8, y - 4, 10, 5, Pix.WHITE);
        }
        // far hills, slowest layer
        float hp = w + 120f;
        for (int i = 0; i < 4; i++) {
            float x = mod(i * (hp / 4f) - s.scroll * 0.12f, hp) - 60f;
            px.oval(c, x, 118, 50 + s.scn[10 + i] % 20, 28 + s.scn[14 + i] % 12, 0xFF8FCB8A);
        }
    }

    private void street(Canvas c, Pix px, FineStage s, int w) {
        // houses and trees: two parallax layers behind the road
        int n = (w + 80) / 46 + 1;
        float period = n * 46f;
        int[] cols = {0xFFF0D9A8, 0xFFB9D6EE, 0xFFF4B5A0, 0xFFCDE8B0, 0xFFE8C8F0};
        int[] roofs = {0xFFB5483A, 0xFF7A5AA8, 0xFF3F7FB0};
        px.rect(c, 0, 108, w, ROAD_TOP - 108, 0xFF58B85A);
        for (int i = 0; i < n; i++) {
            int h = s.scn[20 + i % 20];
            float x = mod(i * 46f + 20 - s.scroll * 0.35f, period) - 40f;
            float hw = 26 + (h % 3) * 6, hh = 22 + ((h >> 4) % 3) * 7;
            FineArt.house(c, px, x, 116, hw, hh, cols[(h >> 8) % cols.length], roofs[(h >> 12) % roofs.length]);
        }
        for (int i = 0; i < n; i++) {
            int h = s.scn[40 + i % 20];
            float x = mod(i * 46f + 43 + (h % 8) - s.scroll * 0.7f, period) - 40f;
            if ((h >> 4) % 3 == 0) continue;
            FineArt.tree(c, px, x, 121, 0.9f + (h % 3) * 0.12f);
        }
        // the road with a dashed line, and the curb
        px.rect(c, 0, ROAD_TOP, w, CURB - ROAD_TOP, 0xFF5A5F6B);
        for (float x = -mod(s.scroll, 24f); x < w; x += 24) px.rect(c, x, 127, 12, 1, 0xFFF4F1E4);
        px.rect(c, 0, CURB, w, SIDEWALK - CURB, 0xFFD9D4C4);
        px.rect(c, 0, CURB, w, 1, Pix.OUTLINE);
    }

    private void sidewalk(Canvas c, Pix px, FineStage s, int w) {
        px.rect(c, 0, SIDEWALK, w, 180 - SIDEWALK, 0xFFE3DCCB);
        px.rect(c, 0, 168, w, 1, 0xFFCFC7B2);
        for (float x = -mod(s.scroll, 28f); x < w; x += 28) px.rect(c, x, SIDEWALK, 1, 180 - SIDEWALK, 0xFFCFC7B2);
    }

    private void familyCar(Canvas c, Pix px, FineStage s) {
        c.save();
        if (s.carTilt > 0.01f) c.rotate(-s.carTilt, s.carL + 10f, FineStage.BASE);
        if (s.classicCar) FineArt.classicCar(c, px, s.carL, FineStage.BASE, s.doorCarOpen);
        else FineArt.pickup(c, px, s.carL, FineStage.BASE, s.doorCarOpen);
        c.restore();
        // the passengers still inside show their heads in the window
        if (s.step < FineStage.PASSENGERS_OUT || s.doorCarOpen || s.step == FineStage.PASSENGERS_OUT) {
            float hy = FineStage.BASE - (s.classicCar ? 22f : 18f);
            for (int i = 0; i < s.people; i++) {
                if (s.pOut[i]) continue;
                px.ball(c, s.seatX(i), hy, 3f, FineArt.SKIN);
                px.rect(c, s.seatX(i) - 3, hy - 4, 6, 2, i == s.people - 1 ? 0xFF6B4A2B : 0xFF3A3A44);
            }
        }
    }

    private void tow(Canvas c, Pix px, FineStage s) {
        FineArt.tow(c, px, s.towX, s.towY, s.towColor, s.time);
    }

    private Bitmap frame(Pix px, FineStage s, int i, boolean moving) {
        boolean alt = moving && ((int) (s.time * 8)) % 2 == 1;
        if (i < s.comps.length) return px.comp[s.comps[i]][alt ? 1 : 0];
        return alt ? px.kid1 : px.kid0;
    }

    private void people(Canvas c, Pix px, FineStage s) {
        if (s.officerShown) FineArt.officer(c, px, s.officerX, s.officerFeet, s.officerDir, s.officerPose, s.time, s.mustache);
        for (int i = 0; i < s.people; i++) {
            if (!s.pOut[i]) continue;
            Bitmap b = frame(px, s, i, s.pMoving[i]);
            float feet = s.pFeet[i];
            float bob = 0;
            if (s.waving) bob = Math.abs((float) Math.sin(s.time * 7f + i)) * 2f;
            px.oval(c, s.pX[i], FineStage.FEET, 6, 2, 0x33000000);
            float left = s.pX[i] - b.getWidth() / 2f, top = feet - b.getHeight() - bob;
            if (s.pDir[i] > 0) px.sprite(c, b, left, top, 1);
            else px.spriteFlipped(c, b, left, top, 1);
            if (s.waving) {
                float hx = s.pX[i] + 7f, hy = top + 8f + (float) Math.sin(s.time * 10f + i) * 3f;
                px.line(c, s.pX[i] + 3, top + 14, hx, hy, 1.5f, Pix.OUTLINE);
                px.ball(c, hx, hy, 2f, FineArt.SKIN);
            }
        }
        if (s.ticketOn) FineArt.ticket(c, px, s.ticketX, s.ticketY);
    }

    private void effects(Canvas c, Pix px, FineStage s, int w) {
        if (s.step == FineStage.TICKET && s.stepT > 0.8f && s.stepT < 3.5f) {
            float t = s.stepT - 0.8f;
            float pop = t < 0.25f ? t / 0.25f : 1f;
            float wob = (float) Math.sin(s.time * 9f) * 2f;
            float y = 36 + wob;
            String m = "MULTA!";
            px.text(c, m, w / 2f + 1, y + 1, 3, 0xFF8A1D16);
            px.text(c, m, w / 2f, y, 3, 0xFFFF4A3D);
            if (s.stepT > 1.3f) {
                float cy = y + 27;
                px.sprite(c, px.coin, w / 2f - 24, cy - 1, 2);
                px.text(c, "-10", w / 2f + 10, cy, 2, 0xFFFFE066);
            }
            if (pop < 1f) px.sparkle(c, w / 2f, y + 8, pop);
        }
        if (s.officerSays() && s.officerShown) {
            FineArt.bubble(c, px, "DEVAGAR NA PRÓXIMA!", s.officerX, s.officerFeet - 62, w);
        }
        for (float[] k : s.sparks) px.sparkle(c, k[0], k[1], k[2]);
        if (s.holding() && !s.finished()) beat(c, px, s);
        else if (s.idle() && !s.finished()) {
            float bob = (float) Math.sin(s.time * 6f) * 2f;
            if (s.towOn && s.towX < w - 20) px.hand(c, s.towX + 30, s.towY + 4 + bob);
            else if (s.policeL < w - 10 && s.policeL > 0) px.hand(c, s.policeL + 25, FineStage.BASE + 4 + bob);
        }
    }

    /** The glowing target the scene waits on: a pulsing ring, its word, and a hand when the child waits. */
    private void beat(Canvas c, Pix px, FineStage s) {
        float x = s.targetX(), y = s.targetY();
        float pulse = 0.5f + 0.5f * (float) Math.sin(s.time * 7f);
        float r = 13f + pulse * 4f;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + s.time * 1.5f;
            float dx = (float) Math.cos(a) * r, dy = (float) Math.sin(a) * r;
            px.rect(c, x + dx - 1, y + dy - 1, 3, 3, i % 2 == 0 ? 0xFFFFE066 : Pix.WHITE);
        }
        px.text(c, FineBeats.label(s.step), Math.max(24, Math.min(s.viewW - 24, x)), Math.max(30, y - 30), 2, 0xFFFFE066);
        if (s.beats.hint()) px.hand(c, x, y + 4 + (float) Math.sin(s.time * 6f) * 2f);
    }

    private void hud(Canvas c, Pix px, FineStage s, int w) {
        px.sprite(c, px.coin, 3, 3, 1);
        px.text(c, String.valueOf(s.game.coins), 3 + px.coin.getWidth() + 3 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 5, 1, Pix.WHITE);
        float bx = 50, bw = w - 100, by = 5;
        px.box(c, bx, by, bw, 5, 0xFF3C4250);
        px.rect(c, bx, by, bw * s.progress(), 5, 0xFFF2C230);
    }
}
