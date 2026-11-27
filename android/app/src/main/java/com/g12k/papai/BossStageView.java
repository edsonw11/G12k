package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the boss arena: the school behind the locked gate, DOUTOR PARAFUSO, his attacks and their warnings, the pair, the HUD. */
final class BossStageView implements StageView {
    private static final int SKY = 0xFF8FD3FF, SKY_TOP = 0xFF6EC0F5, SKY_ANGRY = 0xFFFFB896, SKY_ANGRY_TOP = 0xFFF58A72;
    private static final int GRASS = 0xFF6CC24A, GRASS_D = 0xFF4E9A36, WALK = 0xFFE2D2B0, WALK_D = 0xFFC4B28C;

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        BossStage s = (BossStage) stage;
        int w = s.viewW;
        float g = BossStage.GROUND;
        boolean angry = s.bossAngry() && s.state != BossStage.ST_DEFEAT;
        // sky, clouds, far hills
        px.rect(c, 0, 0, w, 180, angry ? SKY_ANGRY : SKY);
        px.rect(c, 0, 0, w, 30, angry ? SKY_ANGRY_TOP : SKY_TOP);
        for (int i = 0; i < 4; i++) {
            float cx = ((s.time * (5 + i * 2) + i * 113) % (w + 80)) - 40, cy = 20 + i * 11;
            px.oval(c, cx, cy, 16, 5, 0xFFFFFFFF);
            px.oval(c, cx + 9, cy - 3, 9, 5, 0xFFFFFFFF);
        }
        for (int i = 0; i < 4; i++) px.oval(c, i * w / 3f, g - 20, w / 4f, 26, i % 2 == 0 ? 0xFF8ED06A : 0xFF7CC25A);

        float sx = s.shake > 0 ? (float) Math.sin(s.time * 70) * 2 : 0;
        c.save();
        c.translate(sx, 0);
        BossArt.school(c, px, w, g, s.time);
        BossArt.gate(c, px, w, g, s.lockBroken, s.time);
        // side trees
        tree(c, px, 10, g);
        tree(c, px, w - 12, g);
        // ground
        px.rect(c, 0, g - 2, w, 4, GRASS);
        px.rect(c, 0, g + 2, w, 180 - g, WALK);
        for (float x = 0; x < w; x += 16) px.rect(c, x, g + 2, 1, 26, WALK_D);
        px.rect(c, 0, g + 12, w, 1, WALK_D);
        px.rect(c, 0, g + 1, w, 1, GRASS_D);

        drops(c, px, s);
        warnings(c, px, s);
        boss(c, px, s);
        attacks(c, px, s);
        pair(c, px, s);
        for (BossStage.Fruit f : s.fruits) sprite(c, px, px.fruit[f.kind], f.x, f.y);
        particles(c, px, s);
        for (BossStage.FloatText t : s.texts) px.text(c, t.text, t.x, t.y, 1, 0xFFFFE14A);
        c.restore();

        bossLine(c, px, s);
        hud(c, px, s);
        hints(c, px, s);
    }

    private static void tree(Canvas c, Pix px, float x, float g) {
        px.box(c, x - 2, g - 20, 4, 20, 0xFF8A5A3A);
        px.ball(c, x, g - 26, 10, 0xFF4FAE3C);
        px.ball(c, x - 4, g - 30, 5, 0xFF6CC24A);
    }

    private static void sprite(Canvas c, Pix px, Bitmap b, float cx, float cy) {
        px.sprite(c, b, cx - b.getWidth() / 2f, cy - b.getHeight() / 2f, 1);
    }

    private static boolean flash(Stage s, float rate) {
        return ((int) (s.time * rate)) % 2 == 0;
    }

    private void boss(Canvas c, Pix px, BossStage s) {
        float t = s.time;
        if (s.state == BossStage.ST_DEFEAT) {
            if (s.umbrella) {
                BossArt.brokenMachine(c, px, s.bx, s.machineY, 0, t);
                BossArt.umbrellaMan(c, px, s.umbX, s.umbY, t);
            } else if (s.spinning) {
                BossArt.brokenMachine(c, px, s.bx, s.by, s.machineSpin, t);
            } else {
                BossArt.boss(c, px, s.bx, s.by, t, true, true, false, BossArt.ARM_IDLE, 1, true);
            }
            return;
        }
        // shadow on the ground
        float sh = Math.max(6, 30 - (BossStage.GROUND - s.by) * 0.12f);
        px.oval(c, s.bx, BossStage.GROUND + 1, sh, 3, 0x55000000);
        int pose = BossArt.ARM_IDLE, side = 1;
        for (BossStage.Attack a : s.attacks) {
            if (!a.released() && (a.kind == BossStage.SPRING || a.kind == BossStage.BOMB || a.kind == BossStage.GEAR)) {
                pose = BossArt.ARM_HOLD;
                side = a.side;
            }
        }
        if (s.action == BossStage.B_SLAM) pose = s.actionT < s.warnFor(BossStage.WAVE) ? BossArt.ARM_UP : BossArt.ARM_SLAM;
        float bx = s.bx, by = s.by;
        if (s.action == BossStage.B_DIVE_WARN) bx += (float) Math.sin(t * 60) * 1.5f;
        boolean laugh = s.laugh > 0 || s.state == BossStage.ST_INTRO || s.state == BossStage.ST_TAUNT;
        BossArt.boss(c, px, bx, by, t, s.bossAngry(), s.hurt > 0, laugh, pose, side, false);
        if (s.hurt > 0.4f && flash(s, 20)) px.oval(c, bx, by, 30, 22, 0x55FFFFFF);
    }

    private void warnings(Canvas c, Pix px, BossStage s) {
        float g = BossStage.GROUND;
        for (BossStage.Attack a : s.attacks) {
            if (a.released()) continue;
            boolean on = flash(s, 10);
            switch (a.kind) {
                case BossStage.SPRING:
                case BossStage.BOMB:
                    px.oval(c, a.x, g + 1, 7, 2.5f, on ? 0x88FF3030 : 0x55000000);
                    break;
                case BossStage.WAVE:
                    if (on) {
                        float d = (1 - a.warn / a.warnTotal) * 26;
                        px.poly(c, 0xCCFFE14A, a.x + a.dir * (14 + d), g - 5, a.x + a.dir * (8 + d), g - 9, a.x + a.dir * (8 + d), g - 1);
                    }
                    px.text(c, "!", s.bx, s.by - 66, 2, 0xFFFFE14A);
                    break;
                case BossStage.DIVE: {
                    float k = 1 - a.warn / a.warnTotal;
                    px.oval(c, a.x, g, 10 + k * 18, 3 + k * 3, on ? 0x99FF2020 : 0x66000000);
                    px.text(c, "!!", s.bx, s.by - 66, 2, 0xFFFF4040);
                    break;
                }
                default:
                    break;
            }
            if (a.kind != BossStage.WAVE && a.kind != BossStage.DIVE && on) {
                px.circle(c, a.x, a.y, 9, 0x66FFFFFF);
                px.text(c, "!", a.x, a.y - 20, 1, 0xFFFFE14A);
            }
        }
    }

    private void attacks(Canvas c, Pix px, BossStage s) {
        float t = s.time;
        for (BossStage.Attack a : s.attacks) {
            switch (a.kind) {
                case BossStage.SPRING: {
                    float st = a.released() ? Math.max(-2, Math.min(3, a.vy / 60)) : 0;
                    for (int i = 0; i < 3; i++) {
                        float y = a.y + 4 - i * (3 + st * 0.5f);
                        px.oval(c, a.x, y, 5.5f, 2, Pix.OUTLINE);
                        px.oval(c, a.x, y, 4.5f, 1.2f, BossArt.METAL_L);
                    }
                    px.box(c, a.x - 4, a.y - 6 - st, 8, 2, 0xFFE0443A);
                    break;
                }
                case BossStage.BOMB: {
                    if (a.pop > 0) {
                        px.circle(c, a.x, a.y, 18 * (1 - a.pop / 0.25f) + 4, 0x88FFFFFF);
                        break;
                    }
                    boolean late = a.onGround && a.fuse < 0.8f && flash(s, 14);
                    float step = a.onGround ? (float) Math.sin(t * 20) * 1.5f : 0;
                    px.line(c, a.x - 3, a.y + 4, a.x - 3 + step, a.y + 7, 2, Pix.OUTLINE);
                    px.line(c, a.x + 3, a.y + 4, a.x + 3 - step, a.y + 7, 2, Pix.OUTLINE);
                    px.ball(c, a.x, a.y, 5.5f, late ? 0xFFE0443A : 0xFF2E3A66);
                    px.rect(c, a.x - 3, a.y - 3, 2, 2, 0xFF8090D0);
                    // wind-up key turning
                    float kw = 4 * (float) Math.abs(Math.cos(t * 8));
                    px.rect(c, a.x - 0.5f, a.y - 9, 1, 4, Pix.OUTLINE);
                    px.oval(c, a.x - kw / 2 - 1, a.y - 10, kw / 2 + 1, 2, BossArt.BRASS);
                    px.oval(c, a.x + kw / 2 + 1, a.y - 10, kw / 2 + 1, 2, BossArt.BRASS);
                    if (a.onGround && flash(s, 8)) px.circle(c, a.x + 4, a.y - 5, 1.2f, 0xFFFFE14A);
                    break;
                }
                case BossStage.WAVE: {
                    if (!a.released()) break;
                    float d = a.vx < 0 ? -1 : 1;
                    px.poly(c, Pix.OUTLINE, a.x - d * 6, a.y + 1, a.x + d * 5, a.y + 1, a.x + d * 1, a.y - 11, a.x - d * 3, a.y - 7);
                    px.poly(c, 0xFFFFE14A, a.x - d * 5, a.y, a.x + d * 4, a.y, a.x + d * 1, a.y - 9, a.x - d * 3, a.y - 6);
                    px.poly(c, 0xFFFFFFFF, a.x - d * 2, a.y, a.x + d * 2, a.y, a.x + d * 1, a.y - 5);
                    px.ball(c, a.x - d * 9, a.y - 2, 2, 0xFFC4B28C);
                    break;
                }
                case BossStage.GEAR: {
                    float sp = t * 14;
                    for (int i = 0; i < 8; i++) {
                        double an = sp + i * Math.PI / 4;
                        px.ball(c, a.x + (float) Math.cos(an) * 6, a.y + (float) Math.sin(an) * 6, 1.6f, BossArt.METAL_D);
                    }
                    px.ball(c, a.x, a.y, 5.5f, BossArt.METAL);
                    px.circle(c, a.x, a.y, 2, Pix.OUTLINE);
                    break;
                }
                default:
                    break;
            }
        }
    }

    private void drops(Canvas c, Pix px, BossStage s) {
        for (BossStage.Drop d : s.drops) {
            if (d.landed && d.life < 1.2f && flash(s, 10)) continue;
            if (d.kind == 0) {
                if (!d.landed) {
                    // a little leaf parachute
                    px.oval(c, d.x, d.y - 9, 6, 2.5f, 0xFF4FAE3C);
                    px.line(c, d.x - 5, d.y - 8, d.x, d.y - 3, 1, Pix.OUTLINE);
                    px.line(c, d.x + 5, d.y - 8, d.x, d.y - 3, 1, Pix.OUTLINE);
                }
                sprite(c, px, px.fruit[d.fruit], d.x, d.y);
            } else {
                for (int i = 0; i < 3; i++) sprite(c, px, px.fruit[i], d.x - 5 + i * 5, d.y - 6);
                px.roundBox(c, d.x - 9, d.y - 4, 18, 9, 2, 0xFFC08040);
                px.rect(c, d.x - 8, d.y - 1, 16, 1, 0xFF8A5A2A);
                px.rect(c, d.x - 8, d.y + 2, 16, 1, 0xFF8A5A2A);
                if (flash(s, 3)) px.sparkle(c, d.x, d.y - 6, (s.time % 1));
            }
        }
    }

    private void pair(Canvas c, Pix px, BossStage s) {
        if (s.blink > 0 && flash(s, 12)) return;
        Game g = s.game;
        float feet = s.feetY();
        float x = s.px + (s.wobble > 0 ? (float) Math.sin(s.time * 40) * 2 * s.wobble / BossStage.WOBBLE : 0);
        px.oval(c, s.px, BossStage.GROUND + 1, s.halfW() + 2, 2.5f, 0x44000000);
        boolean air = s.jumpH > 0;
        int frame = air ? 2 : s.holdDir != 0 && ((int) (s.runAnim * 8)) % 2 == 1 ? 1 : 0;
        Bitmap kid = air ? px.kidJump : frame == 1 ? px.kid1 : px.kid0;
        int f = s.facing;
        if (g.trio()) {
            draw(c, px, px.comp[Game.C_PEDRO][frame], x - f * 14, feet, f);
            draw(c, px, px.comp[Game.C_BIA][frame], x, feet, f);
            draw(c, px, kid, x + f * 14, feet, f);
        } else {
            draw(c, px, px.comp[g.companion][frame], x - f * 8, feet, f);
            draw(c, px, kid, x + f * 7, feet, f);
        }
        if (s.throwAnim > 0) sprite(c, px, px.fruit[0], x + f * 9, feet - 34);
    }

    private static void draw(Canvas c, Pix px, Bitmap b, float cx, float feet, int facing) {
        float x = cx - b.getWidth() / 2f, y = feet - b.getHeight();
        if (facing < 0) px.spriteFlipped(c, b, x, y, 1);
        else px.sprite(c, b, x, y, 1);
    }

    private void particles(Canvas c, Pix px, BossStage s) {
        for (BossStage.Particle p : s.particles) {
            float k = p.life / p.max;
            switch (p.kind) {
                case 0:
                    px.rect(c, p.x, p.y, ((int) p.spin) % 2 == 0 ? 3 : 2, 2, p.color);
                    break;
                case 1:
                    px.circle(c, p.x, p.y, 3 + (1 - k) * 6, 0x99707078);
                    break;
                case 2:
                    px.box(c, p.x - 2, p.y - 2, 4, 3, ((int) p.spin) % 2 == 0 ? BossArt.METAL : BossArt.BRASS);
                    break;
                default:
                    px.sprite(c, px.star, p.x - 3, p.y - 3, 1);
                    break;
            }
        }
    }

    private void bossLine(Canvas c, Pix px, BossStage s) {
        if (s.lineT <= 0 || s.line1 == null) return;
        float x = s.state == BossStage.ST_DEFEAT && s.umbrella ? s.umbX : s.bx;
        float y = s.state == BossStage.ST_DEFEAT && s.umbrella ? s.umbY - 62 : s.by - 56;
        int lines = s.line2 == null ? 1 : 2;
        int tw = Math.max(Pix.textWidth(s.line1, 1), s.line2 == null ? 0 : Pix.textWidth(s.line2, 1));
        float bw = tw + 8, bh = lines * 9 + 5;
        y = Math.max(30, Math.min(120, y));
        float bx0 = Math.max(3, Math.min(s.viewW - bw - 3, x - bw / 2));
        if (y < 30 + bh && bx0 + bw > s.viewW - 32) bx0 = s.viewW - 32 - bw;
        px.roundBox(c, bx0, y, bw, bh, 3, 0xFFFFFFFF);
        float tx = Math.max(bx0 + 4, Math.min(bx0 + bw - 4, x));
        px.poly(c, 0xFFFFFFFF, tx - 3, y + bh, tx + 3, y + bh, tx, y + bh + 4);
        int col = s.bossAngry() ? 0xFFE0443A : 0xFF7A3AB0;
        px.text(c, s.line1, bx0 + bw / 2, y + 3, 1, col);
        if (s.line2 != null) px.text(c, s.line2, bx0 + bw / 2, y + 12, 1, col);
    }

    private void hud(Canvas c, Pix px, BossStage s) {
        int w = s.viewW;
        // coins
        px.sprite(c, px.coin, 4, 4, 1);
        px.text(c, String.valueOf(s.game.coins), 4 + px.coin.getWidth() + 4 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 5, 1, 0xFFFFE14A);
        // boss health: the bar of the current phase and three phase lights
        if (s.state != BossStage.ST_DEFEAT) {
            float bw = Math.min(110, w - 130), x0 = w / 2f - bw / 2, y0 = 6;
            BossArt.man(c, px, x0 - 9, y0 + 12, s.time, s.bossAngry(), s.hurt > 0, false, false);
            px.box(c, x0, y0, bw, 6, 0xFF402020);
            float k = s.state == BossStage.ST_TAUNT ? 0 : s.phaseHp / (float) BossStage.PHASE_HP[s.phase];
            px.rect(c, x0, y0, bw * k, 6, s.hurt > 0.4f ? 0xFFFFFFFF : 0xFFE0443A);
            px.rect(c, x0, y0, bw * k, 2, 0xFFFF8A7A);
            for (int i = 0; i < 3; i++) {
                boolean done = i < s.phase || i == s.phase && s.state == BossStage.ST_TAUNT;
                px.ball(c, w / 2f - 10 + i * 10, y0 + 13, 2.5f, done ? 0xFF7CD95B : i == s.phase ? 0xFFFFE14A : 0xFF606060);
            }
        }
        // the big FRUIT button with the throws left
        float bx = s.buttonX(), by = s.buttonY();
        boolean empty = s.ammo == 0;
        float pulse = s.showThrowHint() && flash(s, 4) ? 1.5f : 0;
        px.ball(c, bx, by, 16 + pulse, empty ? 0xFF9A9A9A : 0xFFFF8A3D);
        px.circle(c, bx - 5, by - 6, 4, empty ? 0xFFBEBEBE : 0xFFFFB27A);
        Bitmap fr = px.fruit[0];
        px.sprite(c, fr, bx - fr.getWidth(), by - fr.getHeight(), 2);
        for (int i = 0; i < BossStage.MAX_AMMO; i++) {
            float ix = bx - 22 - i * 7, iy = 172;
            if (i < s.ammo) px.sprite(c, px.fruit[i % 4], ix - fr.getWidth() / 2f, iy - fr.getHeight() / 2f, 1);
            else px.circle(c, ix, iy, 1.5f, 0x66000000);
        }
    }

    private void hints(Canvas c, Pix px, BossStage s) {
        int w = s.viewW;
        if (s.showHint()) {
            float a = (float) Math.sin(s.time * 6) * 3;
            px.poly(c, 0xCCFFFFFF, 6 + a, 120, 20 + a, 110, 20 + a, 130);
            px.poly(c, 0xCCFFFFFF, w - 6 - a, 104, w - 20 - a, 94, w - 20 - a, 114);
            px.poly(c, 0xCCFFFFFF, w / 2f, 112 - a, w / 2f - 10, 124 - a, w / 2f + 10, 124 - a);
            int step = ((int) (s.time / 1.3f)) % 3;
            if (step == 0) px.hand(c, 22, 134);
            else if (step == 1) px.hand(c, w / 2f, 130);
            else px.hand(c, s.buttonX(), s.buttonY());
        } else if (s.showThrowHint()) {
            px.hand(c, s.buttonX() + (float) Math.sin(s.time * 8) * 2, s.buttonY());
        }
    }
}
