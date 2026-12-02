package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import com.g12k.papai.platform.PlankMotion;

/** Draws the rope bridge over the river: sky, far beach, river, planks, ropes, creatures, the pair and the HUD. */
final class BridgeStageView implements StageView {
    static final float DECK = 106, WATER = BridgeStage.WATER_Y;
    private static final int[] SKY = {0xFF8FD8FF, 0xFFA6E0FF, 0xFFBDE9FF, 0xFFD3F1FF};
    private static final int[] FISH_COLORS = {0xFFFF9F43, 0xFF5CC8F0, 0xFFE05AA8};

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        BridgeStage s = (BridgeStage) stage;
        int w = s.viewW;
        float cam = s.cam();
        background(c, px, s, w, cam);
        river(c, px, s, w, cam);
        fishes(c, px, s, cam);
        deck(c, px, s, w, cam);
        sky(c, px, s, cam);
        characters(c, px, s, cam);
        // the water in front: the boy goes half under it
        px.rect(c, 0, WATER + 3, w, 180 - WATER - 3, 0x884AA8E0);
        for (int x = -((int) cam % 16); x < w; x += 16) px.rect(c, x, WATER + 3 + ((x / 16) % 2) * 2, 6, 1, 0x99FFFFFF);
        splash(c, px, s, cam);
        pops(c, px, s, cam);
        hints(c, px, s, cam);
        hud(c, px, s, w);
        wordCard(c, px, s, w);
    }

    private static float deckY(BridgeStage s, float wx) {
        return DECK + s.sway(wx);
    }

    private void background(Canvas c, Pix px, BridgeStage s, int w, float cam) {
        for (int i = 0; i < SKY.length; i++) px.rect(c, 0, i * 20, w, 20, SKY[i]);
        px.rect(c, 0, 80, w, 60, 0xFFE2F6FF);
        px.ball(c, w - 50, 44, 11, 0xFFFFE680);
        px.ball(c, w - 50, 44, 8, 0xFFFFF2B0);
        for (int i = 0; i < 4; i++) {
            float cx = ((i * 97 + s.time * 3 - cam * 0.05f) % (w + 80) + w + 80) % (w + 80) - 40;
            BridgeArt.cloud(c, px, cx, 30 + (i % 2) * 22, 1 + (i % 3) * 0.2f);
        }
        // far sea and a far beach with palms (slow parallax)
        px.rect(c, 0, 92, w, 26, 0xFF5CB8EA);
        px.rect(c, 0, 92, w, 1, 0xFF9AD8F8);
        float par = cam * 0.2f;
        for (int x = -40; x < w + 40; x += 64) {
            float bx = x - par % 64;
            px.oval(c, bx + 24, 118, 40, 8, BridgeArt.SAND);
            BridgeArt.palm(c, px, bx + 14, 117, 16);
            BridgeArt.palm(c, px, bx + 40, 117, 12);
        }
    }

    private void river(Canvas c, Pix px, BridgeStage s, int w, float cam) {
        px.rect(c, 0, WATER, w, 180 - WATER, BridgeArt.WATER);
        px.rect(c, 0, WATER, w, 2, BridgeArt.WATER_LIGHT);
        for (int r = 0; r < 3; r++) {
            for (int x = -32; x < w + 32; x += 32) {
                float wx = x + (r * 11) - ((cam * (0.8f + r * 0.1f)) % 32) + (float) Math.sin(s.time * 2 + r) * 2;
                px.rect(c, wx, 150 + r * 10, 10, 1, BridgeArt.WATER_LIGHT);
            }
        }
        px.rect(c, 0, 172, w, 8, BridgeArt.WATER_DEEP);
    }

    private void fishes(Canvas c, Pix px, BridgeStage s, float cam) {
        for (BridgeStage.Fish f : s.fishes) {
            float hgt = BridgeStage.fishHeight(f);
            if (hgt < 0) continue;
            float vy = f.vy - GRAV() * f.t;
            float fx = f.x0 + f.vx * f.t - cam;
            BridgeArt.fish(c, px, fx, WATER - hgt, (int) f.dir, vy, FISH_COLORS[((int) Math.abs(f.x0) / 7) % 3]);
            if (BridgeTaps.fishTappable(f)) glint(c, px, fx, WATER - hgt, s.time);
        }
    }

    /** A soft pulsing ring that says: tap me. */
    private static void glint(Canvas c, Pix px, float x, float y, float t) {
        float r = 11 + 2 * (float) Math.abs(Math.sin(t * 6));
        px.circle(c, x, y, r, 0x33FFE680);
        px.circle(c, x, y - r + 2, 1.6f, 0xFFFFF3A0);
    }

    private static float GRAV() {
        return BridgeStage.GRAVITY * 0.45f;
    }

    private void deck(Canvas c, Pix px, BridgeStage s, int w, float cam) {
        // the start dock and the end beach
        float x0 = -cam;
        if (x0 > 0) {
            px.rect(c, 0, DECK + 4, Math.min(w, x0), WATER - DECK - 1, BridgeArt.SAND);
            px.rect(c, 0, DECK + 4, Math.min(w, x0), 1, BridgeArt.SAND_DARK);
        }
        float endX = BridgeStage.LENGTH - cam;
        if (endX < w) {
            float ex = Math.max(0, endX);
            px.rect(c, ex, DECK + 4, w - ex, WATER + 3 - DECK - 4, BridgeArt.SAND);
            px.rect(c, ex, DECK + 4, w - ex, 1, BridgeArt.SAND_DARK);
            px.rect(c, ex, DECK + 5, 1, WATER - DECK - 2, Pix.OUTLINE);
            for (int i = 0; i < 3; i++) BridgeArt.palm(c, px, endX + 14 + i * 26, DECK + 5, 30 - i * 3);
        }
        // planks, hanging ropes under the deck, posts
        int a = Math.max(0, (int) Math.floor(cam / BridgeStage.PLANK) - 1);
        int b = Math.min(BridgeStage.PLANKS - 1, (int) Math.ceil((cam + w) / BridgeStage.PLANK));
        float prevX = 0, prevY = 0;
        boolean first = true;
        for (int i = a; i <= b; i++) {
            float wx = i * BridgeStage.PLANK;
            float sx = wx - cam;
            float y = deckY(s, wx + 4);
            int st = s.plank[i];
            // the low rope runs under the whole bridge
            if (!first) BridgeArt.rope(c, px, prevX, prevY + 5, sx + 4, y + 5);
            prevX = sx + 4;
            prevY = y;
            first = false;
            if (st == BridgeStage.SOLID) {
                BridgeArt.plank(c, px, sx, y, false, 0);
            } else if (st == BridgeStage.CRACKED) {
                boolean shaking = s.shaking(i);
                float shake = shaking ? (float) Math.sin(s.time * 60) * 1.3f : 0;
                BridgeArt.plank(c, px, sx, y + (shaking ? (float) Math.abs(Math.sin(s.time * 45)) : 0), true, shake);
            } else if (st == BridgeStage.MOVER) {
                float tilt = PlankMotion.tilt(i, s.time, s.moveSeed);
                float slide = PlankMotion.slide(i, s.time, s.moveSeed);
                BridgeArt.movingPlank(c, px, sx + slide, y + tilt * 5, tilt);
            } else if (st == BridgeStage.FELL) {
                float t = s.fall[i];
                float fy = y + t * t * 260 + t * 20;
                if (fy < WATER + 6) px.box(c, sx + t * 4, fy, 8, 4, BridgeArt.WOOD);
            }
        }
        for (int k = 0; k < s.posts.size(); k++) {
            int i = s.posts.get(k);
            float wx = i * BridgeStage.PLANK;
            float sx = wx - cam;
            if (sx < -14 || sx > w + 14) continue;
            float y = deckY(s, wx + 4);
            BridgeArt.post(c, px, sx + 2, y);
            if (s.crabs.get(k)) BridgeArt.crab(c, px, sx + 4, y - 19, s.time, k);
        }
        float flagX = BridgeStage.CHECKPOINT_PLANK * BridgeStage.PLANK - cam;
        if (flagX > -16 && flagX < w + 16) BridgeArt.flag(c, px, flagX + 3, deckY(s, flagX + cam + 4));
        // the high hand rope
        float lastX = 0, lastY = 0;
        for (float sx = -4; sx <= w + 8; sx += 8) {
            float y = deckY(s, sx + cam) - 16;
            if (sx > -4) BridgeArt.rope(c, px, lastX, lastY, sx, y);
            lastX = sx;
            lastY = y;
        }
    }

    private void sky(Canvas c, Pix px, BridgeStage s, float cam) {
        for (BridgeStage.Gull g : s.gulls) {
            BridgeArt.gull(c, px, g.x - cam, g.y, s.time + g.speed);
            if (!g.tapped) glint(c, px, g.x - cam, g.y, s.time);
        }
        for (BridgeStage.Feather f : s.feathers) BridgeArt.feather(c, px, f.x - cam, deckY(s, f.x) - f.h, f.t);
        for (BridgeStage.Coin k : s.coins) {
            if (k.taken) continue;
            float sx = k.x - cam;
            if (sx < -10 || sx > s.viewW + 10) continue;
            float y = deckY(s, k.x) - k.h;
            if (k.ring) {
                BridgeArt.ring(c, px, sx, y, s.time);
            } else {
                float bob = (float) Math.sin(s.time * 5 + k.x) * 1.2f;
                px.sprite(c, px.coin, sx - 3, y - 3 + bob, 1);
            }
        }
    }

    private void characters(Canvas c, Pix px, BridgeStage s, float cam) {
        // the companion (the trio: Pedro and Beatriz)
        boolean trio = s.game.companion == Game.C_TRIO;
        companion(c, px, s, cam, trio ? Game.C_PEDRO : s.game.companion, s.compX);
        if (trio) companion(c, px, s, cam, Game.C_BIA, s.compX - 13);
        // the boy
        float fy = deckY(s, s.x) - s.h;
        float sx = s.x - cam;
        if (s.state == BridgeStage.RIDING) {
            if (s.rescueKind == BridgeStage.TURTLE_RIDE) BridgeArt.turtle(c, px, sx, WATER + 1);
            else BridgeArt.fish(c, px, sx, WATER + 1, 1, 0, FISH_COLORS[0]);
        }
        boolean visible = s.blink <= 0 || ((int) (s.blink * 12)) % 2 == 0;
        if (!visible) return;
        Bitmap kid = s.air || s.state == BridgeStage.FALLING || (s.state == BridgeStage.RIDING && s.h > -30) ? px.kidJump
                : s.state == BridgeStage.WALKING && ((int) (s.time * 6)) % 2 == 1 ? px.kid1 : px.kid0;
        float by = fy - kid.getHeight();
        if (s.state == BridgeStage.RIDING && s.h <= -30) by = WATER - kid.getHeight() + 4;
        px.sprite(c, kid, sx - kid.getWidth() / 2f, by, 1);
    }

    private void companion(Canvas c, Pix px, BridgeStage s, float cam, int who, float cx) {
        float lift = s.compLift(cx);
        int f = lift > 1.5f ? 2 : ((int) (s.time * 6 + cx * 0.1f)) % 2 == 1 ? 1 : 0;
        Bitmap b = px.comp[who][f];
        float fy = deckY(s, cx) - lift;
        px.sprite(c, b, cx - cam - b.getWidth() / 2f, fy - b.getHeight(), 1);
    }

    private void splash(Canvas c, Pix px, BridgeStage s, float cam) {
        if (s.state == BridgeStage.FALLING && s.h < -30 || s.state == BridgeStage.SWIMMING && s.stateTime < 0.6f) {
            float t = s.state == BridgeStage.SWIMMING ? s.stateTime : 0;
            float sx = s.x - cam;
            for (int i = -3; i <= 3; i++) {
                float dy = (float) Math.sin(t * 7 + i) * 3;
                px.ball(c, sx + i * 3, WATER - 8 - (4 - Math.abs(i)) * 2 - dy - t * 6, 1.6f, 0xFFD8F4FF);
            }
        }
    }

    private void pops(Canvas c, Pix px, BridgeStage s, float cam) {
        for (BridgeStage.Pop p : s.pops) {
            float sx = p.x - cam;
            if (p.sparkle) px.sparkle(c, sx, p.y, Math.min(1, p.t));
            px.text(c, p.text, sx, p.y - 14, 1, 0xFFFFD23F);
        }
    }

    private void hints(Canvas c, Pix px, BridgeStage s, float cam) {
        if (!s.showHint()) return;
        int i = s.nextHazard(s.x);
        float sx = s.x - cam;
        float hz = i * BridgeStage.PLANK - cam;
        float pulse = (float) Math.sin(s.time * 8) * 2;
        BridgeArt.upArrow(c, px, sx, deckY(s, s.x) - 56 + pulse, hz - s.x + cam < 30 ? 0xFFFFD23F : 0xCCFFFFFF);
        px.hand(c, s.viewW / 2f + pulse, 152);
        px.text(c, "TAP", s.viewW / 2f, 172, 1, 0xFFFFFFFF);
    }

    private void hud(Canvas c, Pix px, BridgeStage s, int w) {
        px.sprite(c, px.coin, 3, 3, 1);
        px.text(c, String.valueOf(s.game.coins), 12 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 4, 1, 0xFFFFFFFF);
        float bx = 40, bw = w - 40 - 48;
        px.box(c, bx, 5, bw, 5, 0xFF2A78B8);
        px.rect(c, bx, 5, bw * s.progress(), 5, 0xFFFFD23F);
        px.ball(c, bx + bw * s.progress(), 7.5f, 3, 0xFFFFFFFF);
        BridgeArt.palm(c, px, bx + bw + 8, 22, 12);
    }

    private void wordCard(Canvas c, Pix px, BridgeStage s, int w) {
        if (s.wordTime <= 0) return;
        float cw = Math.max(Pix.textWidth(s.wordEn, 2), Pix.textWidth(s.wordEs, 1)) + 14;
        float cx = w / 2f;
        px.roundBox(c, cx - cw / 2, 15, cw, 31, 4, 0xDD2A5A8A);
        px.text(c, s.wordEn, cx, 18, 2, 0xFFFFFFFF);
        px.text(c, s.wordEs, cx, 35, 1, 0xFFFFD23F);
    }
}
