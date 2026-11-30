package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the boss arena: a calm sky and the locked school gate, DOUTOR PARAFUSO, his few big slow attacks with a ring where they land, the pair, a big health bar. */
final class BossStageView implements StageView {
    private static final int SKY = 0xFF9ADCFF, SKY_TOP = 0xFF7CCBFA, SKY_ANGRY = 0xFFFFC6A6, SKY_ANGRY_TOP = 0xFFFFA586;
    private static final int GRASS = 0xFF6CC24A, GRASS_D = 0xFF4E9A36, WALK = 0xFFE9DCBC;

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        BossStage s = (BossStage) stage;
        int w = s.viewW;
        float g = BossStage.GROUND;
        boolean angry = s.bossAngry() && s.state != BossStage.ST_DEFEAT;
        px.rect(c, 0, 0, w, 180, angry ? SKY_ANGRY : SKY);
        px.rect(c, 0, 0, w, 40, angry ? SKY_ANGRY_TOP : SKY_TOP);
        for (int i = 0; i < 2; i++) {
            float cx = ((s.time * (4 + i * 3) + i * 170) % (w + 100)) - 50, cy = 50 + i * 24;
            px.oval(c, cx, cy, 20, 6, 0xFFFFFFFF);
            px.oval(c, cx + 10, cy - 4, 11, 6, 0xFFFFFFFF);
        }
        px.oval(c, w * 0.25f, g - 8, w * 0.4f, 24, 0xFF8ED06A);
        px.oval(c, w * 0.8f, g - 6, w * 0.45f, 22, 0xFF7CC25A);

        float sx = s.shake > 0 ? (float) Math.sin(s.time * 70) * 1.5f : 0;
        c.save();
        c.translate(sx, 0);
        BossArt.gate(c, px, w, g, s.lockBroken, s.time);
        if (c instanceof HdCanvas) { // 32 bits: a soft rounded grass band over a shaded walkway
            px.rect(c, 0, g + 2, w, 180 - g, WALK);
            px.rail(c, -4, g - 2.5f, w + 8, 5, GRASS);
            px.rail(c, -4, g + 1, w + 8, 1.6f, GRASS_D);
            px.round(c, 0, g + 3.5f, w, 2.5f, 1.2f, 0x22B89A62);
        } else {
            px.rect(c, 0, g - 2, w, 4, GRASS);
            px.rect(c, 0, g + 1, w, 1, GRASS_D);
            px.rect(c, 0, g + 2, w, 180 - g, WALK);
        }

        rings(c, px, s);
        boss(c, px, s);
        attacks(c, px, s);
        pair(c, px, s);
        for (BossStage.Fruit f : s.fruits) {
            Bitmap b = px.fruit[f.kind];
            px.sprite(c, b, f.x - b.getWidth(), f.y - b.getHeight(), 2);
        }
        puffs(c, px, s);
        c.restore();

        bossLine(c, px, s);
        hud(c, px, s);
        hints(c, px, s);
    }

    private static boolean flash(Stage s, float rate) {
        return ((int) (s.time * rate)) % 2 == 0;
    }

    private static int alpha(int color, float k) {
        int a = Math.max(0, Math.min(255, (int) (255 * k)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    private void rings(Canvas c, Pix px, BossStage s) {
        float g = BossStage.GROUND;
        for (BossStage.Attack a : s.attacks) {
            if (a.landed) continue;
            boolean on = flash(s, 6);
            if (a.kind == BossStage.DIVE) {
                float k = a.released() ? 1 : 1 - a.warn / a.warnTotal;
                BossArt.ring(c, px, a.tx, g - 3, a.radius, k, on);
            } else if (a.released()) {
                BossArt.ring(c, px, a.tx, g - 3, a.radius, Math.min(1, a.age / a.flight), on);
            }
        }
    }

    private void boss(Canvas c, Pix px, BossStage s) {
        float t = s.time;
        if (s.state == BossStage.ST_DEFEAT) {
            if (s.umbrella) {
                BossArt.umbrellaMan(c, px, s.umbX, s.umbY, t);
            } else {
                float shake = (float) Math.sin(t * 50) * 1.5f;
                BossArt.boss(c, px, s.bx + shake, s.by, t, true, true, false, BossArt.ARM_IDLE, 1, true);
            }
            return;
        }
        float sh = Math.max(8, 30 - (BossStage.GROUND - s.by) * 0.12f);
        px.oval(c, s.bx, BossStage.GROUND + 3, sh, 3, 0x33000000);
        int pose = BossArt.ARM_IDLE, side = 1;
        boolean warning = false;
        for (BossStage.Attack a : s.attacks) {
            if (a.released()) continue;
            warning = true;
            if (a.kind == BossStage.BALL) {
                pose = BossArt.ARM_HOLD;
                side = s.px < s.bx ? -1 : 1;
            } else if (a.kind == BossStage.GEARS) {
                pose = BossArt.ARM_UP;
            }
        }
        float bx = s.bx, by = s.by;
        if (warning && s.diveT >= 0) bx += (float) Math.sin(t * 60) * 1.5f;
        boolean laugh = s.laugh > 0 || s.state == BossStage.ST_INTRO || s.state == BossStage.ST_TAUNT;
        BossArt.boss(c, px, bx, by, t, s.bossAngry(), s.hurt > 0, laugh, pose, side, false);
        if (warning && flash(s, 8)) px.oval(c, bx, by, 34, 24, 0x66FFFFFF);
        if (s.hurt > 0.3f && flash(s, 16)) px.oval(c, bx, by, 34, 24, 0x55FFFFFF);
        if (warning) BossArt.warningSign(c, px, bx + (bx > s.viewW / 2f ? -44 : 44), by - 34);
        if (warning && pose == BossArt.ARM_HOLD) BossArt.toyBall(c, px, bx + side * 23, by + 19, t);
    }

    private void attacks(Canvas c, Pix px, BossStage s) {
        for (BossStage.Attack a : s.attacks) {
            if (a.landed || !a.released() || a.kind == BossStage.DIVE) continue;
            if (a.kind == BossStage.BALL) BossArt.toyBall(c, px, a.x, a.y, s.time);
            else BossArt.bigGear(c, px, a.x, a.y, s.time);
        }
    }

    private void pair(Canvas c, Pix px, BossStage s) {
        if (s.blink > 0 && flash(s, 12)) return;
        Game g = s.game;
        float feet = BossStage.GROUND;
        float x = s.px + (s.wobble > 0 ? (float) Math.sin(s.time * 40) * 2 * s.wobble / BossStage.WOBBLE : 0);
        px.oval(c, s.px, feet + 1, s.halfW() + 2, 2.5f, 0x33000000);
        boolean moving = s.holdDir != 0 || s.targetX >= 0;
        int frame = moving && ((int) (s.runAnim * 8)) % 2 == 1 ? 1 : 0;
        Bitmap kid = frame == 1 ? px.kid1 : px.kid0;
        int f = s.facing;
        if (g.trio()) {
            draw(c, px, px.comp[Game.C_PEDRO][frame], x - f * 14, feet, f);
            draw(c, px, px.comp[Game.C_BIA][frame], x, feet, f);
            draw(c, px, kid, x + f * 14, feet, f);
        } else {
            draw(c, px, px.comp[g.companion][frame], x - f * 8, feet, f);
            draw(c, px, kid, x + f * 7, feet, f);
        }
        if (s.throwAnim > 0) {
            Bitmap b = px.fruit[0];
            px.sprite(c, b, x + f * 9 - b.getWidth(), feet - 38 - b.getHeight(), 2);
        }
    }

    private static void draw(Canvas c, Pix px, Bitmap b, float cx, float feet, int facing) {
        float x = cx - b.getWidth() / 2f, y = feet - b.getHeight();
        if (facing < 0) px.spriteFlipped(c, b, x, y, 1);
        else px.sprite(c, b, x, y, 1);
    }

    private void puffs(Canvas c, Pix px, BossStage s) {
        for (BossStage.Puff p : s.puffs) {
            float k = p.life / p.max;
            switch (p.kind) {
                case 0: {
                    float r = p.size * (1 + (1 - k) * 0.9f);
                    px.circle(c, p.x, p.y, r + 1, alpha(0xFF50505C, Math.min(1, k * 1.5f)));
                    px.circle(c, p.x, p.y, r, alpha(p.color, Math.min(1, k * 1.5f)));
                    break;
                }
                case 1:
                    px.sprite(c, px.star, p.x - px.star.getWidth(), p.y - px.star.getHeight(), 2);
                    break;
                default:
                    px.rect(c, p.x, p.y, 4, 3, p.color);
                    break;
            }
        }
    }

    private void bossLine(Canvas c, Pix px, BossStage s) {
        if (s.lineT <= 0 || s.line1 == null) return;
        float x = s.state == BossStage.ST_DEFEAT && s.umbrella ? s.umbX : s.bx;
        int lines = s.line2 == null ? 1 : 2;
        int tw = Math.max(Pix.textWidth(s.line1, 1), s.line2 == null ? 0 : Pix.textWidth(s.line2, 1));
        float bw = tw + 8, bh = lines * 9 + 5;
        float y = 26;
        if (s.state == BossStage.ST_DEFEAT && s.umbrella) y = Math.max(26, s.umbY - 56);
        float bx0 = Math.max(3, Math.min(s.viewW - bw - 3, x - bw / 2));
        px.roundBox(c, bx0, y, bw, bh, 3, 0xFFFFFFFF);
        float tx = Math.max(bx0 + 5, Math.min(bx0 + bw - 5, x));
        px.poly(c, 0xFFFFFFFF, tx - 3, y + bh, tx + 3, y + bh, tx, y + bh + 4);
        int col = s.bossAngry() ? 0xFFE0443A : 0xFF7A3AB0;
        px.text(c, s.line1, bx0 + bw / 2, y + 3, 1, col);
        if (s.line2 != null) px.text(c, s.line2, bx0 + bw / 2, y + 12, 1, col);
    }

    private void hud(Canvas c, Pix px, BossStage s) {
        int w = s.viewW;
        px.sprite(c, px.coin, 3, 3, 1);
        px.text(c, String.valueOf(s.game.coins), 3 + px.coin.getWidth() + 3 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 4, 1, 0xFFFFE14A);
        // one big health bar for the whole fight, in three marked parts
        if (s.state != BossStage.ST_DEFEAT) {
            float x0 = 44, bw = Math.min(190, w - 44 - 36), y0 = 5, bh = 11;
            px.box(c, x0, y0, bw, bh, 0xFF402020);
            int total = 0, left = 0;
            for (int i = 0; i < 3; i++) {
                total += BossStage.PHASE_HP[i];
                if (i > s.phase) left += BossStage.PHASE_HP[i];
            }
            left += Math.max(0, s.phaseHp);
            float k = left / (float) total;
            int col = s.phase == 0 ? 0xFF7CD95B : s.phase == 1 ? 0xFFFFB23F : 0xFFE0443A;
            px.rect(c, x0, y0, bw * k, bh, s.hurt > 0.3f && flash(s, 16) ? 0xFFFFFFFF : col);
            px.rect(c, x0, y0, bw * k, 3, 0x55FFFFFF);
            for (int i = 1; i < 3; i++) px.rect(c, x0 + bw * i / 3f - 1, y0, 2, bh, Pix.OUTLINE);
            // his little face at the left end of the bar
            px.ball(c, x0 - 8, y0 + 5, 7, s.bossAngry() ? BossArt.SKIN_ANGRY : BossArt.SKIN);
            px.rect(c, x0 - 13, y0 + 3, 10, 3, Pix.OUTLINE);
            px.rect(c, x0 - 12, y0 + 4, 3, 1, BossArt.LENS);
            px.rect(c, x0 - 7, y0 + 4, 3, 1, BossArt.LENS);
            px.rect(c, x0 - 12, y0 + 7, 8, 2, BossArt.MOUSTACHE);
        }
        // the fruits ready to throw, big, bottom left; the next one grows while it charges
        for (int i = 0; i < BossStage.MAX_AMMO; i++) {
            float ix = 14 + i * 18, iy = 168;
            if (i < s.ammo) {
                Bitmap b = px.fruit[i % 4];
                px.sprite(c, b, ix - b.getWidth(), iy - b.getHeight(), 2);
            } else {
                float k = i == s.ammo ? s.recharge / BossStage.RECHARGE : 0;
                px.circle(c, ix, iy, 7, 0x44000000);
                if (k > 0) px.circle(c, ix, iy, 7 * k, 0xAAFFFFFF);
            }
        }
    }

    private void hints(Canvas c, Pix px, BossStage s) {
        int w = s.viewW;
        if (s.showHint()) {
            float a = (float) Math.sin(s.time * 6) * 3;
            // two big arrows for walking, a hand for the tap
            px.poly(c, 0xCCFFFFFF, 8 + a, 100, 24 + a, 88, 24 + a, 112);
            px.poly(c, 0xCCFFFFFF, w - 8 - a, 100, w - 24 - a, 88, w - 24 - a, 112);
            int step = ((int) (s.time / 1.5f)) % 3;
            if (step == 0) px.hand(c, 22, 118);
            else if (step == 1) px.hand(c, w - 22, 118);
            else px.hand(c, w / 2f, 124);
        } else if (s.showThrowHint()) {
            px.hand(c, w / 2f + (float) Math.sin(s.time * 8) * 2, 124);
        }
    }
}
