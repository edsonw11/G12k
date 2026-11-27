package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the space trip: launch pad, deep space with parallax stars and nebulas, the hazards, the galaxy, the way back to Earth and the HUD. */
final class SpaceStageView implements StageView {
    static final int DEEP = 0xFF050818, DAY = 0xFF6EC1F0;

    @Override
    public void draw(Canvas c, Pix px, Stage st) {
        SpaceStage s = (SpaceStage) st;
        int w = s.viewW;
        sky(c, px, s, w);
        space(c, px, s, w);
        bodies(c, px, s, w);
        if (s.galaxyK > 0.01f) galaxy(c, px, s, w);
        if (s.phase == SpaceStage.P_COUNT || s.phase == SpaceStage.P_LIFT) pad(c, px, s, w);
        if (s.phase >= SpaceStage.P_REENTRY) earthSide(c, px, s, w);
        objects(c, px, s);
        ships(c, px, s);
        effects(c, px, s);
        hud(c, px, s, w);
        banners(c, px, s, w);
        hints(c, px, s);
    }

    private static int alpha(int argb, float k) {
        int a = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, k)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private void sky(Canvas c, Pix px, SpaceStage s, int w) {
        float k = s.skyK;
        px.rect(c, 0, 0, w, 60, SpaceArt.mix(DEEP, DAY, k));
        px.rect(c, 0, 60, w, 60, SpaceArt.mix(0xFF0A0F2A, 0xFF8ED2F4, k));
        px.rect(c, 0, 120, w, 60, SpaceArt.mix(0xFF101638, 0xFFB4E2F8, k));
    }

    private void space(Canvas c, Pix px, SpaceStage s, int w) {
        float dark = 1f - s.skyK;
        if (dark <= 0.02f) return;
        // nebulas: big soft colored clouds, the slowest layer
        int[] neb = {0x40B050E0, 0x3050C8E8, 0x30E86AB8, 0x30FFA050};
        for (int i = 0; i < 4; i++) {
            float x = wrap(i * 150f + SpaceArt.hash(i) % 60 - s.bgScroll * 0.05f, w + 160) - 80;
            float y = 25 + (SpaceArt.hash(i + 5) % 120);
            px.oval(c, x, y, 62, 24, alpha(neb[i], dark));
            px.oval(c, x + 20, y - 8, 40, 16, alpha(neb[(i + 1) % 4], dark));
        }
        // three star layers: far, middle, near streaks
        float[] speed = {0.1f, 0.25f, 0.6f};
        int[] count = {30, 20, 12};
        for (int l = 0; l < 3; l++) {
            for (int i = 0; i < count[l]; i++) {
                int h = SpaceArt.hash(i * 17 + l * 101);
                float x = wrap((h % 1000) / 1000f * (w + 40) - s.bgScroll * speed[l], w + 40) - 20;
                float y = 4 + (SpaceArt.hash(h) % 172);
                int col = alpha(l == 0 ? 0xFF8A94C8 : l == 1 ? 0xFFD0D8F8 : 0xFFFFFFFF, dark);
                float len = l == 2 ? 1 + Math.min(10f, s.scrollV * 0.12f) : 1;
                px.rect(c, x, y, l == 0 ? 1 : l == 1 ? 1.5f : len, l == 2 ? 1.5f : 1, col);
                if (l == 1 && i % 5 == 0 && ((int) (s.time * 2) + i) % 3 == 0) px.rect(c, x - 1, y + 0.2f, 3, 0.6f, col);
            }
        }
    }

    private static float wrap(float v, float m) {
        float r = v % m;
        return r < 0 ? r + m : r;
    }

    private void bodies(Canvas c, Pix px, SpaceStage s, int w) {
        if (s.phase == SpaceStage.P_OUT && s.earthR() > 2) {
            float y = 150 - Math.min(60f, s.dist * 0.03f);
            SpaceArt.earth(c, px, s.earthX(), y, s.earthR());
            if (s.dist < 400) SpaceArt.moon(c, px, s.earthX() + 90, 40, 5);
        }
        if (s.phase == SpaceStage.P_COUNT || s.phase == SpaceStage.P_LIFT) SpaceArt.moon(c, px, w * 0.78f, 36 + s.skyK * 0, 6);
        if (s.sunOn && s.sunX > -50) SpaceArt.sun(c, px, s.sunX, 46, 24, s.time);
        if (s.moonOn && s.moonX > -60) SpaceArt.moon(c, px, s.moonX, s.moonY, 38);
        if (s.stationOn && s.stationX > -40) SpaceArt.station(c, px, s.stationX, s.stationY, s.time);
        if (s.phase == SpaceStage.P_BACK) {
            float e = s.earthK * s.earthK * (3 - 2 * s.earthK);
            float r = 8 + 72 * e;
            SpaceArt.earth(c, px, w * 0.1f + e * w * 0.12f, 100, r);
        }
    }

    private void galaxy(Canvas c, Pix px, SpaceStage s, int w) {
        float k = s.galaxyK;
        SpaceArt.galaxy(c, px, w, k, s.time);
        px.rect(c, 0, 0, w, 180, alpha(0x30A050E8, k));
        float cx = w * 0.8f, cy = 176f, r = 58f;
        float rise = (1f - k) * 70f;
        SpaceArt.alienPlanet(c, px, cx, cy + rise, r);
        SpaceArt.gate(c, px, w * 0.55f, 92 + rise, s.time);
        SpaceArt.saucer(c, px, w * 0.28f + (float) Math.sin(s.time * 0.8f) * 12, 30 + rise, s.time);
        if (k > 0.8f) {
            for (int i = 0; i < 3; i++) {
                float ax = cx - 24 + i * 24;
                float dx = ax - cx;
                float feet = cy - (float) Math.sqrt(r * r - dx * dx) + 2;
                SpaceArt.alien(c, px, ax, feet, i, s.time);
            }
        }
    }

    private void pad(Canvas c, Pix px, SpaceStage s, int w) {
        float drop = (1f - s.skyK) * 190f;
        float g = 150 + drop;
        // the city far away and the grass
        SpaceArt.city(c, px, w, g - 6, 3);
        px.rect(c, 0, g, w, 40, 0xFF6CCB5A);
        px.rect(c, 0, g - 1, w, 1, Pix.OUTLINE);
        // pad and gantry tower
        float x = s.padX();
        px.box(c, x - 22, g - 5, 44, 6, 0xFF8A94A8);
        px.rect(c, x - 22, g - 5, 44, 2, 0xFFB8C0CC);
        px.box(c, x + 22, g - 74, 7, 70, 0xFFE8A038);
        for (int i = 0; i < 5; i++) px.line(c, x + 22, g - 74 + i * 14, x + 29, g - 60 + i * 14, 1f, Pix.OUTLINE);
        px.rect(c, x + 14, g - 66, 10, 3, 0xFFE8A038);
        if (s.phase == SpaceStage.P_COUNT) { // smoke from the engines
            float shake = (float) Math.sin(s.time * 40) * Math.min(1f, s.phaseT / 3f);
            px.circle(c, x - 4 + shake, g - 6, 5, 0x66FFFFFF);
        }
    }

    private void earthSide(Canvas c, Pix px, SpaceStage s, int w) {
        // clouds streak upward while the ship falls through the sky
        if (s.phase == SpaceStage.P_REENTRY || s.phase == SpaceStage.P_LAND) {
            float speed = s.phase == SpaceStage.P_REENTRY ? 90f : 14f;
            float base = s.phase == SpaceStage.P_REENTRY ? s.phaseT : s.phaseT * 0.15f;
            for (int i = 0; i < 7; i++) {
                float x = (SpaceArt.hash(i * 3) % (w + 20)) - 10;
                float y = 190 - wrap(SpaceArt.hash(i * 5 + 1) % 200 + base * speed, 220) + 20;
                SpaceArt.cloud(c, px, x, y, 0.8f + (i % 3) * 0.3f);
            }
        }
        if (s.groundRise > 0) {
            float top = 150 + (1f - s.groundRise) * 80f;
            SpaceArt.city(c, px, w, top, 7);
        }
    }

    // ---------------------------------------------------------------- things

    private void objects(Canvas c, Pix px, SpaceStage s) {
        for (SpaceStage.Planet p : s.planets) SpaceArt.planet(c, px, p.kind, p.x, p.y, p.r, s.time);
        for (SpaceStage.Star t : s.stars) SpaceArt.star(c, px, t);
        for (SpaceStage.Power p : s.powers) SpaceArt.power(c, px, p, s.game);
        int i = 0;
        for (SpaceStage.Meteor m : s.meteors) SpaceArt.meteor(c, px, m, (i++) + (m.big ? 7 : 3));
        for (SpaceStage.Comet k : s.comets) {
            if (k.warn > 0) SpaceArt.warn(c, px, s.facing > 0 ? s.viewW - 10 : 10, k.y, s.time);
            else SpaceArt.comet(c, px, k, s.time, s.facing);
        }
        for (SpaceStage.Robot r : s.robots) SpaceArt.robot(c, px, r);
        for (SpaceStage.Bubble b : s.bubbles) SpaceArt.bubble(c, px, b);
        for (SpaceStage.Shot t : s.shots) SpaceArt.laser(c, px, t, s.facing);
    }

    private void ships(Canvas c, Pix px, SpaceStage s) {
        Game g = s.game;
        boolean blink = s.invuln > 0 && ((int) (s.time * 14)) % 2 == 0;
        float wob = s.wobble > 0 ? (float) Math.sin(s.time * 50) * 2f * Math.min(1f, s.wobble * 2) : 0;
        int ph = s.phase;
        // re-entry fire
        if (s.heatK > 0.02f) {
            double a = Math.toRadians(s.tilt);
            float nx = s.shipX + (float) Math.cos(a) * 24, ny = s.shipY + (float) Math.sin(a) * 24;
            px.circle(c, nx, ny, 22 * s.heatK, alpha(0x70FF7A2A, s.heatK));
            px.circle(c, nx, ny, 15 * s.heatK, alpha(0xA0FFB02A, s.heatK));
            px.circle(c, nx, ny, 8 * s.heatK, alpha(0xC0FFF0A0, s.heatK));
            for (int i = 0; i < 6; i++) {
                float t = (s.time * 3 + i * 0.17f) % 1f;
                px.circle(c, s.shipX - (float) Math.cos(a) * (20 + t * 40) + (i % 2) * 4, s.shipY - (float) Math.sin(a) * (20 + t * 40), 5 * (1 - t), alpha(0xB0FF8A2A, 1 - t));
            }
        }
        if (ph == SpaceStage.P_LAND || ph == SpaceStage.P_WAVE) {
            if (ph == SpaceStage.P_LAND && s.phaseT < SpaceStage.LAND_T * 0.7f) SpaceArt.parachute(c, px, s.shipX, s.shipY - 44);
        }
        if (s.buddyOn && !blink) SpaceArt.ship(c, px, g, s.buddyX, s.buddyY, 0, s.facing, s.time, 1f, true);
        boolean flame = ph == SpaceStage.P_LIFT || ph == SpaceStage.P_OUT || ph == SpaceStage.P_GALAXY || ph == SpaceStage.P_TURN || ph == SpaceStage.P_BACK;
        float shake = ph == SpaceStage.P_COUNT ? (float) Math.sin(s.time * 45) * 0.7f * Math.min(1f, s.phaseT / 3f) : 0f;
        float flip = ph == SpaceStage.P_TURN ? s.scaleX : s.facing;
        if (!blink) {
            float ty = s.tilt + (s.wobble > 0 ? wob * 5f : 0);
            SpaceArt.ship(c, px, g, s.shipX + wob + shake, s.shipY, ty, flip, s.time, flame ? 1f : 0f, false);
        }
        if (s.shieldT > 0) SpaceArt.shield(c, px, s.shipX, s.shipY, s.time, s.shieldT);
        if (ph == SpaceStage.P_LAND || ph == SpaceStage.P_WAVE) legs(c, px, s);
        if (ph == SpaceStage.P_WAVE) family(c, px, s);
    }

    private void legs(Canvas c, Pix px, SpaceStage s) {
        float k = ph(s) ? 1f : s.legsK;
        float x = s.shipX, y = s.shipY + 14;
        float out = 6 + 7 * k, down = 14 + 5 * k;
        px.line(c, x - 6, y, x - 6 - out, y + down, 3f, Pix.OUTLINE);
        px.line(c, x + 6, y, x + 6 + out, y + down, 3f, Pix.OUTLINE);
        px.line(c, x - 6, y, x - 6 - out, y + down, 1.4f, 0xFFB8C0CC);
        px.line(c, x + 6, y, x + 6 + out, y + down, 1.4f, 0xFFB8C0CC);
        px.rect(c, x - 9 - out, y + down, 7, 2, Pix.OUTLINE);
        px.rect(c, x + 3 + out, y + down, 7, 2, Pix.OUTLINE);
    }

    private static boolean ph(SpaceStage s) {
        return s.phase == SpaceStage.P_WAVE;
    }

    private static void person(Canvas c, Pix px, Bitmap b, float cx, float feet, float time, float seed) {
        px.sprite(c, b, cx - b.getWidth() / 2f, feet - b.getHeight(), 1);
        float sx = cx + b.getWidth() / 2f - 2, sy = feet - b.getHeight() + 10;
        float wave = (float) Math.sin(time * 10 + seed) * 3f;
        px.line(c, sx, sy, sx + 4 + wave, sy - 9, 2.4f, Pix.OUTLINE);
        px.line(c, sx, sy, sx + 4 + wave, sy - 9, 1.2f, 0xFFF6CCA6);
    }

    private void family(Canvas c, Pix px, SpaceStage s) {
        float feet = 152, x = s.shipX;
        Game g = s.game;
        if (g.companion == Game.C_TRIO) {
            person(c, px, px.comp[Game.C_PEDRO][0], x - 42, feet, s.time, 0);
            person(c, px, px.comp[Game.C_BIA][0], x - 28, feet, s.time, 1.3f);
        } else {
            person(c, px, px.comp[g.companion][0], x - 36, feet, s.time, 0);
        }
        person(c, px, px.kid0, x + 36, feet, s.time, 2.1f);
        if (s.phaseT > 0.4f) for (int i = 0; i < 3; i++) px.sprite(c, px.heart, x - 8 + i * 8, 40 - (s.phaseT * 6 + i * 5) % 14, 1);
    }

    private void effects(Canvas c, Pix px, SpaceStage s) {
        for (SpaceStage.Puff p : s.puffs) SpaceArt.puff(c, px, p);
        for (SpaceStage.Float2 f : s.floats) px.text(c, f.text, f.x, f.y, 1, f.color);
    }

    // ---------------------------------------------------------------- HUD

    private void hud(Canvas c, Pix px, SpaceStage s, int w) {
        px.sprite(c, px.coin, 4, 4, 1);
        String n = String.valueOf(s.game.coins);
        px.text(c, n, 4 + px.coin.getWidth() + 4 + Pix.textWidth(n, 1) / 2f, 5, 1, 0xFFFFE14A);
        float bw = Math.min(110, w - 130), x0 = 40, y0 = 6;
        px.box(c, x0, y0, bw, 6, 0xFF1A2040);
        px.rect(c, x0, y0, bw * s.progress(), 6, 0xFF7C8CF0);
        px.rect(c, x0, y0, bw * s.progress(), 2, 0xFFBCC8FF);
        px.sprite(c, px.star, x0 + bw * Math.min(1f, s.progress()) - 3, y0, 1);
        // the star counter: the goal of the trip
        if (s.phase >= SpaceStage.P_OUT && s.phase <= SpaceStage.P_BACK) {
            String t = s.starsGot + "/" + SpaceStage.GOAL_STARS;
            px.sprite(c, px.star, x0, 16, 1);
            px.text(c, t, x0 + 10 + Pix.textWidth(t, 1) / 2f, 17, 1, s.starsGot >= SpaceStage.GOAL_STARS ? 0xFF7CF0A0 : 0xFFFFFFFF);
        }
        if (s.superT > 0) px.text(c, "SUPER!", x0 + 70, 17, 1, 0xFFFFE14A);
        if (s.buddyOn) px.rect(c, x0, 27, s.buddyT / 15f * 30, 2, 0xFFD070E8);
        if (s.shieldT > 0) px.rect(c, x0, 30, s.shieldT / 8f * 30, 2, 0xFF5AC8FF);
    }

    private void banners(Canvas c, Pix px, SpaceStage s, int w) {
        if (s.phase == SpaceStage.P_COUNT) {
            int d = s.countDigit();
            float pulse = 1f - (s.phaseT % SpaceStage.COUNT_DIGIT) / SpaceStage.COUNT_DIGIT;
            String[] en = {"", "ONE", "TWO", "THREE"};
            String[] es = {"", "UNO", "DOS", "TRES"};
            px.text(c, String.valueOf(d), w / 2f, 34, pulse > 0.6f ? 7 : 6, 0xFFFFE14A);
            px.text(c, en[d], w / 2f, 84, 2, 0xFFFFFFFF);
            px.text(c, es[d], w / 2f, 102, 1, 0xFFBCC8FF);
        } else if (s.phase == SpaceStage.P_LIFT && s.phaseT < 1.4f) {
            px.text(c, "GO!", w / 2f, 40, 5, 0xFF7CF0A0);
        }
        if (s.wordT > 0 && !(s.phase == SpaceStage.P_COUNT || (s.phase == SpaceStage.P_LIFT && s.phaseT < 1.4f))) { // never over the countdown
            px.text(c, s.wordEn, w / 2f, 20, 3, 0xFFFFE14A);
            px.text(c, s.wordEs, w / 2f, 45, 2, 0xFFFFFFFF);
        }
    }

    private void hints(Canvas c, Pix px, SpaceStage s) {
        if (!s.controllable() || s.finished()) return;
        boolean idle = s.time - s.lastTouch > 3f;
        if (!idle || s.touching) return;
        float t = s.time * 2.2f;
        float hx = s.shipX + 22 + (float) Math.sin(t) * 6, hy = s.shipY + 4 + (float) Math.cos(t * 0.8f) * 12;
        px.hand(c, hx, hy);
        // arrows: up and down
        float ax = s.shipX - 2;
        px.poly(c, 0xCCFFFFFF, ax, s.shipY - 26, ax - 4, s.shipY - 21, ax + 4, s.shipY - 21);
        px.poly(c, 0xCCFFFFFF, ax, s.shipY + 26, ax - 4, s.shipY + 21, ax + 4, s.shipY + 21);
    }
}
