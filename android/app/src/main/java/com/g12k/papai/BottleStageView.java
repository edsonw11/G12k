package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the giant toy room: wallpaper, planks, ladders, the naughty cat with the bottle, the toys, the pair and the HUD. */
final class BottleStageView implements StageView {
    private static final int WALL = 0xFFFFE3C2, WALL_STRIPE = 0xFFFFD6A8, RUG = 0xFF7FC8A9, RUG_DARK = 0xFF5AA888;
    private static final int SKIN = 0xFFF6CCA6;

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        BottleStage s = (BottleStage) stage;
        int w = s.viewW;
        background(c, px, s, w);
        // the ground rug and the toy box where the toys end
        px.rect(c, 0, BottleStage.BASE_Y[0], w, 180 - BottleStage.BASE_Y[0], RUG);
        for (int x = 0; x < w; x += 12) px.rect(c, x + 3, BottleStage.BASE_Y[0] + 3, 6, 2, RUG_DARK);
        px.rect(c, 0, BottleStage.BASE_Y[0], w, 1, Pix.OUTLINE);
        // planks and their wall brackets
        for (int k = 1; k < BottleStage.FLOORS; k++) {
            float xa = s.x0[k], xb = s.x1[k];
            for (float bx = xa + 18; bx < xb - 10; bx += 70) {
                float by = s.floorY(k, bx) + 5;
                px.poly(c, BottleArt.WOOD_DARK, bx, by, bx + 6, by, bx, by + 8);
            }
            BottleArt.plank(c, px, xa, s.floorY(k, xa), xb, s.floorY(k, xb));
        }
        for (int k = 0; k < BottleStage.TOP; k++) BottleArt.ladder(c, px, s.ladderX[k], s.ladderTop(k), s.ladderBottom(k));
        px.box(c, 0, BottleStage.BASE_Y[0] - 14, 18, 14, 0xFFE5484D);
        px.rect(c, 0, BottleStage.BASE_Y[0] - 14, 18, 3, 0xFFFFD23F);
        // pillows waiting on planks
        for (float[] p : s.pillows) {
            float bob = (float) Math.sin(s.time * 4 + p[0]) * 1;
            BottleArt.pillow(c, px, p[0], s.floorY((int) p[1], p[0]) - 1 + bob, 12, 7);
        }
        catAndBottle(c, px, s);
        for (BottleStage.Roller r : s.things) toy(c, px, s, r);
        boy(c, px, s, w);
        companion(c, px, s);
        pops(c, px, s);
        hints(c, px, s, w);
        hud(c, px, s, w);
    }

    private void background(Canvas c, Pix px, BottleStage s, int w) {
        px.rect(c, 0, 0, w, 180, WALL);
        for (int x = 0; x < w; x += 16) px.rect(c, x, 0, 6, 180, WALL_STRIPE);
        // a far window with drifting clouds (slow parallax)
        float wx = w * 0.62f, wy = 20;
        px.box(c, wx, wy, 54, 40, 0xFF9ED8FF);
        float cl = (s.time * 3) % 70;
        px.oval(c, wx + cl - 8, wy + 14, 9, 4, 0xFFFFFFFF);
        px.oval(c, wx + (cl + 35) % 70 - 8, wy + 28, 7, 3, 0xFFFFFFFF);
        px.rect(c, wx - 1, wy - 1, 56, 1, Pix.OUTLINE);
        px.rect(c, wx + 26, wy, 2, 40, 0xFFFFFFFF);
        px.rect(c, wx, wy + 19, 54, 2, 0xFFFFFFFF);
        px.rect(c, wx - 4, wy + 40, 62, 3, BottleArt.WOOD_DARK);
        // far toys in the back (they drift a little with the companion for depth)
        float par = (s.x - w / 2f) * -0.04f;
        for (int i = 0; i < 4; i++) {
            float bx = par + w * (0.1f + i * 0.27f);
            px.rect(c, bx, 160, 14, 12, 0x33A9682F);
            px.rect(c, bx + 3, 152, 8, 8, 0x22E5484D);
        }
    }

    private void catAndBottle(Canvas c, Pix px, BottleStage s) {
        float floorY = s.floorY(BottleStage.TOP, s.catX);
        // the bottle stand
        float bx = s.bottleX, by = s.floorY(BottleStage.TOP, bx);
        if (!s.bottleHeld && !s.boyHasBottle) {
            px.box(c, bx - 7, by - 4, 14, 4, BottleArt.WOOD_LIGHT);
            BottleArt.bottle(c, px, bx, by - 4, 1);
            if (((int) (s.time * 3)) % 2 == 0) px.sprite(c, px.star, bx + 4, by - 26, 1);
        }
        // the naughty cat: pushes with a paw, grins; after the grab it meows and hops around
        boolean push = s.catPush > 0;
        float hop = s.phase != BottleStage.PLAY ? Math.abs((float) Math.sin(s.time * 8)) * 5 : 0;
        var b = push || ((int) (s.time * 2)) % 2 == 0 ? px.cat1 : px.cat0;
        float cx = s.catX - b.getWidth() / 2f + (push ? 2 : 0);
        px.sprite(c, b, cx, floorY - b.getHeight() - hop, 1);
        if (push) px.rect(c, s.catX + b.getWidth() / 2f, floorY - 6, 4, 3, 0xFFFFFFFF);
    }

    private void toy(Canvas c, Pix px, BottleStage s, BottleStage.Roller r) {
        float cy = r.cy(), spin = r.x * r.dir / r.r();
        switch (r.kind) {
            case BottleStage.BALL:
                BottleArt.ball(c, px, r.x, cy, r.r(), BottleArt.BALL_COLORS[(int) (r.speed * 10) % 4], spin);
                break;
            case BottleStage.ORANGE:
                BottleArt.orange(c, px, r.x, cy, r.r(), spin);
                break;
            case BottleStage.DUCK:
                BottleArt.duck(c, px, r.x, cy, r.dir);
                break;
            default:
                BottleArt.car(c, px, r.x, cy, r.dir, s.time);
        }
    }

    private void boy(Canvas c, Pix px, BottleStage s, int w) {
        float ground = BottleStage.BASE_Y[0];
        float hop = s.endHop();
        float kx = s.boyX - 6, ky = ground - 24 - hop;
        // big cushion he sits on
        px.sprite(c, px.kid0, kx, ky, 1);
        px.roundBox(c, kx - 4, ground - 9 - hop, 20, 9, 3, 0xFFB07CF0);
        px.rect(c, kx - 2, ground - 8 - hop, 16, 1, 0xFFD3B5FF);
        if (!s.boyHasBottle) {
            // sad face: hide the smile, draw a frown and a tear
            px.rect(c, kx + 6, ky + 7, 4, 3, SKIN);
            px.rect(c, kx + 7, ky + 8, 2, 1, Pix.OUTLINE);
            px.rect(c, kx + 6, ky + 9, 1, 1, Pix.OUTLINE);
            px.rect(c, kx + 9, ky + 9, 1, 1, Pix.OUTLINE);
            if (((int) (s.time * 2)) % 3 == 0) px.rect(c, kx + 9, ky + 6, 1, 2, 0xFF6EC6FF);
            // thought bubble with the bottle
            float tx = s.boyX - 14, ty = ky - 24 + (float) Math.sin(s.time * 3);
            px.ball(c, s.boyX - 2, ky - 3, 1.5f, 0xFFFFFFFF);
            px.ball(c, s.boyX - 6, ky - 8, 2.5f, 0xFFFFFFFF);
            px.ball(c, tx, ty, 11, 0xFFFFFFFF);
            BottleArt.bottle(c, px, tx, ty + 8, 1);
        } else {
            BottleArt.bottle(c, px, kx + 14, ky + 15, 1);
        }
        if (s.game.companion == Game.C_TRIO) {
            var bia = px.comp[Game.C_BIA][((int) (s.time * 4)) % 2 == 0 ? 0 : 2];
            float cheer = Math.abs((float) Math.sin(s.time * 5)) * 4 + hop;
            px.spriteFlipped(c, bia, Math.min(w - 4 - bia.getWidth(), s.boyX + 8), ground - bia.getHeight() - cheer, 1);
        }
    }

    private void companion(Canvas c, Pix px, BottleStage s) {
        int who = s.game.companion == Game.C_TRIO ? Game.C_PEDRO : s.game.companion;
        boolean walking = s.hold != 0 || s.helping() || s.phase == BottleStage.RETURN;
        int f = s.air ? 2 : s.climbing ? ((int) (s.feet / 5)) % 2 : walking && ((int) (s.time * 8)) % 2 == 1 ? 1 : 0;
        var b = px.comp[who][f];
        float hop = s.endHop();
        float bx = s.x - b.getWidth() / 2f, by = s.feet - b.getHeight() - hop;
        if (s.phase == BottleStage.GIVE) bx = Math.min(bx, s.boyX - 14 - b.getWidth());
        boolean visible = s.blink <= 0 || ((int) (s.blink * 12)) % 2 == 0;
        if (visible) {
            BottleStageArt.squashBegin(c, s.x, s.feet, s.squash());
            if (s.face < 0 && !s.climbing) px.spriteFlipped(c, b, bx, by, 1);
            else px.sprite(c, b, bx, by, 1);
            BottleStageArt.squashEnd(c);
        }
        if (s.dizzy > 0 || s.blink > 0.9f) BottleArt.dizzy(c, px, s.x, by - 2, s.time);
        if (s.pillowTime > 0) {
            float a = (float) Math.sin(s.time * 14);
            float px0 = s.x + s.face * (8 + a * 4), py0 = by + 8 - a * 4;
            boolean last = s.pillowTime < 1.5f && ((int) (s.time * 10)) % 2 == 0;
            if (!last) BottleArt.pillow(c, px, px0, py0, 12, 7);
        }
        if (s.bottleHeld) {
            BottleArt.bottle(c, px, s.x, by - 1, 1);
            if (s.phase == BottleStage.GRAB) px.sparkle(c, s.x, by - 10, Math.min(1, s.phaseTime));
        }
    }

    private void pops(Canvas c, Pix px, BottleStage s) {
        for (BottleStage.Pop p : s.pops) {
            if (p.kind == 3) {
                px.sprite(c, px.coin, p.x - 4, p.y - 4, 1);
            } else if (p.kind == 0) {
                px.text(c, p.text, p.x, p.y, 1, 0xFFFFD23F);
            } else if (p.kind == 1) {
                px.sparkle(c, p.x, p.y, p.t);
                if (p.text != null) px.text(c, p.text, p.x, p.y - 12, 1, 0xFFFFFFFF);
            } else {
                px.sprite(c, px.heart, p.x - 4, p.y, 1);
            }
        }
    }

    private void hints(Canvas c, Pix px, BottleStage s, int w) {
        if (s.phase == BottleStage.PLAY) {
            jumpButton(c, px, s);
            float[] d = s.downButton();
            BottleStageArt.downButton(c, px, d[0], d[1], d[2], s.time, s.canDrop(), s.canDrop() && s.toyClose());
        }
        if (s.atLadder() || (s.phase == BottleStage.PLAY && s.climbing && s.floor < BottleStage.TOP && s.feet > s.ladderBottom(s.floor) - 3)) {
            float[] b = s.upButton();
            BottleArt.upButton(c, px, b[0], b[1], b[2], s.time);
            if (s.showHint()) px.hand(c, b[0] + 2, b[1] + 4 + (float) Math.sin(s.time * 8) * 2);
        }
        if (!s.showHint() || s.atLadder() || s.climbing) return;
        int dir = s.helperDir();
        float pulse = (float) Math.sin(s.time * 6) * 2;
        float ay = 120;
        BottleArt.arrow(c, px, w / 8f, ay, -1, dir < 0 ? 0xFFFFD23F : 0xCCFFFFFF);
        BottleArt.arrow(c, px, w * 7 / 8f, ay, 1, dir > 0 ? 0xFFFFD23F : 0xCCFFFFFF);
        float hx = dir < 0 ? w / 8f : w * 7 / 8f;
        px.hand(c, hx + pulse, ay + 6);
    }

    /** The big round button in the corner: JUMP, or climb at a ladder, with a flashing PULE! when a toy comes close. */
    private void jumpButton(Canvas c, Pix px, BottleStage s) {
        float[] b = s.jumpButton();
        boolean climb = s.atLadder();
        boolean close = s.toyClose();
        BottleStageArt.jumpButton(c, px, b[0], b[1], b[2], s.time, climb, close);
        if (close && ((int) (s.time * 6)) % 2 == 0) {
            float bounce = (float) Math.abs(Math.sin(s.time * 9)) * 3;
            px.text(c, "PULE!", b[0] - 4, b[1] - b[2] - 12 - bounce, 1, 0xFFFFD23F);
        }
        if (s.showHint() && !climb && !close) px.hand(c, b[0] + 2, b[1] + 6 + (float) Math.sin(s.time * 8) * 2);
    }

    private void hud(Canvas c, Pix px, BottleStage s, int w) {
        px.sprite(c, px.coin, 3, 3, 1);
        px.text(c, String.valueOf(s.game.coins), 12 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 4, 1, 0xFFFFFFFF);
        float bx = 40, bw = w - 40 - 48;
        px.box(c, bx, 5, bw, 5, 0xFF6A4A3A);
        px.rect(c, bx, 5, bw * s.progress(), 5, 0xFF5BD36B);
        BottleArt.bottle(c, px, bx + bw + 5, 20, 1);
    }
}
