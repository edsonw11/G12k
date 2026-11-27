package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the monster hunt: the park areas that scroll, the family with the blaster, the monsters, effects and the HUD. */
final class MonsterStageView implements StageView {
    static final float GROUND = MonsterStage.FEET_Y;

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        MonsterStage m = (MonsterStage) s;
        int w = m.viewW;
        sky(c, px, m, w);
        for (int i = 0; i < MonsterStage.AREAS; i++) {
            float ox = i * w - m.scroll;
            if (ox > w || ox + w < 0) continue;
            area(c, px, i, ox, w, m.time);
        }
        for (MonsterStage.Pickup p : m.pickups) MonsterArt.pickup(c, px, p, m.time);
        family(c, px, m);
        for (MonsterStage.Monster mo : m.monsters) MonsterArt.monster(c, px, mo, m.time);
        effects(c, px, m);
        hud(c, px, m, w);
        banners(c, px, m, w);
        hints(c, px, m, w);
    }

    private void sky(Canvas c, Pix px, MonsterStage m, int w) {
        px.rect(c, 0, 0, w, 50, 0xFF7CC8F0);
        px.rect(c, 0, 50, w, 50, 0xFF9AD8F6);
        px.rect(c, 0, 100, w, 80, 0xFFBDE6F8);
        px.circle(c, w - 60, 40, 9, 0xFFFFE27A);
        float cc = m.scroll * 0.2f + m.time * 2f;
        for (int i = -1; i < w / 100 + 2; i++) {
            float x = i * 100f + MonsterArt.hash(i) % 40 - (cc % 100f);
            float y = 40 + MonsterArt.hash(i + 7) % 24;
            px.oval(c, x, y, 16, 5, 0xFFFFFFFF);
            px.oval(c, x + 10, y - 4, 10, 5, 0xFFFFFFFF);
        }
    }

    private static void tree(Canvas c, Pix px, float x, float g, float s) {
        px.box(c, x - 2, g - 22 * s, 4, 22 * s, 0xFF8A5A3A);
        px.ball(c, x, g - 28 * s, 11 * s, 0xFF4FAE3C);
        px.ball(c, x - 5 * s, g - 32 * s, 6 * s, 0xFF6CC24A);
    }

    private void area(Canvas c, Pix px, int a, float ox, int w, float time) {
        // ground
        int top = a == 3 ? 0xFFEBD28A : a == 1 ? 0xFFC9C3B8 : 0xFF6CCB5A;
        int low = a == 3 ? 0xFFD9BC6A : a == 1 ? 0xFFA8A296 : 0xFF58B648;
        px.rect(c, ox, 140, w, 40, top);
        px.rect(c, ox, GROUND + 4, w, 24, low);
        px.rect(c, ox, 139, w, 1, Pix.OUTLINE);
        for (int i = 0; i < w / 14 + 1; i++) {
            px.rect(c, ox + i * 14 + MonsterArt.hash(i + a * 50) % 6, 160 + MonsterArt.hash(i + a) % 14, 3, 1, low);
        }
        // far trees
        for (int i = 0; i < 3; i++) tree(c, px, ox + 40 + i * (w / 3f) + MonsterArt.hash(i + a * 9) % 30, 128, 0.7f);
        switch (a) {
            case 0: { // playground: swings and slide
                float sx = ox + w * 0.55f;
                px.line(c, sx - 14, 142, sx - 8, 104, 2f, 0xFFD6483C);
                px.line(c, sx + 14, 142, sx + 8, 104, 2f, 0xFFD6483C);
                px.rect(c, sx - 10, 103, 20, 3, 0xFFD6483C);
                px.rect(c, sx - 6, 104, 1, 22, Pix.OUTLINE);
                px.box(c, sx - 8, 126, 6, 2, 0xFFFFD43C);
                px.rect(c, sx + 5, 104, 1, 18, Pix.OUTLINE);
                px.box(c, sx + 3, 122, 6, 2, 0xFFFFD43C);
                float lx = ox + w * 0.82f;
                px.box(c, lx, 112, 10, 3, 0xFF3C8CE8);
                px.rect(c, lx + 1, 115, 2, 25, 0xFF8A5A3A);
                px.poly(c, 0xFFFFD43C, lx + 10, 112, lx + 26, 140, lx + 20, 140, lx + 10, 118);
                break;
            }
            case 1: { // fountain
                float fx = ox + w * 0.6f;
                px.oval(c, fx, 138, 30, 7, Pix.OUTLINE);
                px.oval(c, fx, 137, 29, 6, 0xFF9AA4B0);
                px.oval(c, fx, 136, 25, 5, 0xFF5AB4F0);
                px.box(c, fx - 3, 112, 6, 24, 0xFFB8C0CC);
                px.oval(c, fx, 112, 12, 3, 0xFF9AA4B0);
                for (int i = 0; i < 5; i++) {
                    float k = (time * 0.8f + i * 0.2f) % 1f;
                    px.circle(c, fx + (i - 2) * 5 * k, 108 - 8 * (1 - (2 * k - 1) * (2 * k - 1)) + 10 * k, 1.6f, 0xFFBFE6FF);
                }
                px.box(c, ox + w * 0.2f, 128, 22, 3, 0xFF8A5A3A);
                px.rect(c, ox + w * 0.2f + 2, 131, 2, 8, Pix.OUTLINE);
                px.rect(c, ox + w * 0.2f + 18, 131, 2, 8, Pix.OUTLINE);
                break;
            }
            case 2: { // picnic
                float bx = ox + w * 0.5f;
                for (int r = 0; r < 3; r++) for (int q = 0; q < 6; q++) px.rect(c, bx - 30 + q * 10, 142 + r * 5, 10, 5, (r + q) % 2 == 0 ? 0xFFE8483C : 0xFFFFFFFF);
                px.round(c, bx - 6, 130, 14, 10, 2, 0xFFC8884A);
                px.rect(c, bx - 4, 126, 10, 4, 0xFF8A5A3A);
                px.ball(c, bx + 18, 138, 3, 0xFFE8483C);
                tree(c, px, ox + w * 0.85f, 142, 1.1f);
                break;
            }
            default: { // sandbox
                float bx = ox + w * 0.55f;
                px.box(c, bx - 34, 140, 68, 22, 0xFFF2DC9A);
                px.rect(c, bx - 36, 138, 72, 3, 0xFF8A5A3A);
                px.rect(c, bx - 36, 162, 72, 3, 0xFF8A5A3A);
                px.poly(c, Pix.OUTLINE, bx - 10, 140, bx - 6, 126, bx + 6, 126, bx + 10, 140);
                px.poly(c, 0xFFE8C46A, bx - 9, 140, bx - 5, 127, bx + 5, 127, bx + 9, 140);
                px.rect(c, bx - 1, 120, 1, 7, Pix.OUTLINE);
                px.rect(c, bx, 120, 5, 3, 0xFFE8483C);
                px.box(c, bx + 20, 134, 8, 6, 0xFF3C8CE8);
                break;
            }
        }
    }

    private void family(Canvas c, Pix px, MonsterStage s) {
        float wob = s.wobble > 0 ? (float) Math.sin(s.time * 50) * 1.5f : 0;
        float f = GROUND + 6;
        Game g = s.game;
        if (g.companion == Game.C_TRIO) {
            draw(c, px, px.comp[Game.C_PEDRO][0], MonsterStage.COMP_X - 12 + wob, f);
            draw(c, px, px.comp[Game.C_BIA][0], MonsterStage.COMP_X + wob, f);
        } else {
            draw(c, px, px.comp[g.companion][0], MonsterStage.COMP_X + wob, f);
        }
        draw(c, px, px.kid0, MonsterStage.BOY_X + wob, f);
        // the bubble blaster in the boy's hands
        float bx = MonsterStage.BOY_X + 6, by = 124;
        px.box(c, bx, by, 9, 5, 0xFF3C8CE8);
        px.rect(c, bx + 9, by + 1, 3, 3, 0xFFBFE6FF);
        px.rect(c, bx + 1, by + 5, 3, 4, 0xFFFFD43C);
        if (s.powerT > 0) px.circle(c, bx + 13, by + 2, 3 + (float) Math.sin(s.time * 20), 0xA0FFF1A0);
    }

    private static void draw(Canvas c, Pix px, Bitmap b, float cx, float feet) {
        px.sprite(c, b, cx - b.getWidth() / 2f, feet - b.getHeight(), 1);
    }

    private void effects(Canvas c, Pix px, MonsterStage s) {
        for (MonsterStage.Puff p : s.puffs) MonsterArt.puff(c, px, p.x, p.y, p.t);
        for (MonsterStage.Splash p : s.splashes) MonsterArt.splash(c, px, p);
        for (MonsterStage.Shot p : s.shots) MonsterArt.shot(c, px, p);
        for (MonsterStage.Flyer f : s.flyers) px.sprite(c, px.star, f.x - 3, f.y - 3, 1);
        if (s.suckT > 0) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + s.time * 8;
                float r = 14 + 30 * ((s.time * 2 + i * 0.13f) % 1f);
                px.circle(c, s.suckX + (float) Math.cos(a) * r, s.suckY + (float) Math.sin(a) * r * 0.7f, 1.5f, 0xFFBFE6FF);
            }
            px.ball(c, s.suckX, s.suckY, 6, 0xFF9B55D8);
        }
        for (MonsterStage.Float2 f : s.floats) px.text(c, f.text, f.x, f.y, 1, f.color);
    }

    private void hud(Canvas c, Pix px, MonsterStage s, int w) {
        px.sprite(c, px.coin, 4, 4, 1);
        String n = String.valueOf(s.game.coins);
        px.text(c, n, 4 + px.coin.getWidth() + 4 + Pix.textWidth(n, 1) / 2f, 5, 1, 0xFFFFE14A);
        float bw = Math.min(110, w - 120), x0 = 40, y0 = 6;
        px.box(c, x0, y0, bw, 6, 0xFF402020);
        px.rect(c, x0, y0, bw * s.progress(), 6, 0xFF6CCB5A);
        px.rect(c, x0, y0, bw * s.progress(), 2, 0xFFA8EE8A);
        for (int i = 0; i < MonsterStage.WAVES; i++) px.rect(c, x0 + bw * (i + 1) / MonsterStage.WAVES - 1, y0, 1, 6, 0xFF402020);
        if (s.powerT > 0) {
            px.sprite(c, px.star, x0, y0 + 9, 1);
            px.rect(c, x0 + 8, y0 + 11, s.powerT / 8f * 40, 3, 0xFFFFE27A);
        }
    }

    private void banners(Canvas c, Pix px, MonsterStage s, int w) {
        if (s.bannerT > 0 && s.bannerColor >= 0) {
            int col = MonsterArt.MAIN[s.bannerColor];
            float cx = w / 2f - 10;
            px.text(c, MonsterStage.EN_COLORS[s.bannerColor], cx, 24, 3, col);
            px.text(c, MonsterStage.ES_COLORS[s.bannerColor], cx, 50, 2, 0xFFFFFFFF);
            px.ball(c, cx - Pix.textWidth(MonsterStage.EN_COLORS[s.bannerColor], 3) / 2f - 10, 33, 5, col);
        }
        if (s.countT > 0 && s.countWave >= 0) {
            int n = Math.min(s.countWave + 1, 3);
            float k = 1f - s.countT / 3.2f;
            for (int i = 0; i < n; i++) {
                if (k * 3.4f < i * 0.9f + 0.2f) continue;
                float cx = w / 2f + (i - (n - 1) / 2f) * 62;
                px.text(c, MonsterStage.EN_NUM[i], cx, 66, 2, 0xFFFFE14A);
                px.text(c, MonsterStage.ES_NUM[i], cx, 84, 1, 0xFFFFFFFF);
            }
        }
    }

    private void hints(Canvas c, Pix px, MonsterStage s, int w) {
        if (s.finished() || s.countT > 0) return;
        boolean idle = s.time - s.lastTap > 3f;
        if (s.time < 6f && s.taps == 0 || idle) {
            MonsterStage.Monster target = null;
            for (MonsterStage.Monster m : s.monsters) if (m.state == 0 && (target == null || m.x < target.x)) target = m;
            float x = target != null ? target.x : w * 0.6f, y = target != null ? target.y - 2 : 110;
            float bob = (float) Math.abs(Math.sin(s.time * 5)) * 4;
            px.hand(c, x, y + 8 + bob);
        }
    }
}
