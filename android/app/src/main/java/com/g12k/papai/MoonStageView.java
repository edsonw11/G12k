package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the Moon: black sky with stars and the big blue Earth, far mountains, the gray ground, the family in astronaut suits. */
final class MoonStageView implements StageView {
    static final float GROUND = 138;
    private static final int[] SKY = {0xFF04050E, 0xFF070A1C, 0xFF0A0F2A, 0xFF101840};
    private static final int[] CRYSTALS = {0xFF5CE0F0, 0xFFE05AE8, 0xFF8AF06A};

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        MoonStage s = (MoonStage) stage;
        int w = s.viewW;
        float cam = Math.round(s.camX());
        sky(c, px, s, w, cam);
        mountains(c, px, w, cam);
        cave(c, px, s, w, cam);
        ground(c, px, w, cam);
        craters(c, px, s, w, cam);
        prints(c, px, s, w, cam);
        pads(c, px, s, w, cam);
        racer(c, px, s, cam);
        items(c, px, s, w, cam);
        rockets(c, px, s, cam);
        flag(c, px, s, cam);
        rover(c, px, s, cam);
        truck(c, px, s, cam);
        shadows(c, px, s, w, cam);
        meteors(c, px, s, w, cam);
        strikes(c, px, s, w, cam);
        family(c, px, s, cam);
        speedLines(c, px, s, w);
        puffs(c, px, s, cam);
        sparks(c, px, s, cam);
        pops(c, px, s, cam);
        warning(c, px, s, w);
        hints(c, px, s, cam);
        countdown(c, px, s, w);
        hud(c, px, s, w);
        if (s.padShown()) ControlsOverlay.draw(c, px, s.pad, w, s.game.safeL, s.game.safeR, "PULAR");
        wordCard(c, px, s, w);
    }

    private static int hash(int i) {
        int v = i * 0x9E3779B1;
        v ^= v >>> 15;
        v *= 0x85EBCA6B;
        v ^= v >>> 13;
        return v & 0x7fffffff;
    }

    private void sky(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (int i = 0; i < SKY.length; i++) px.rect(c, 0, i * 36, w, 36, SKY[i]);
        px.rect(c, 0, 144, w, 40, SKY[3]);
        for (int i = 0; i < 70; i++) {
            int hsh = hash(i + 7);
            float sx = ((hsh % 997) / 997f * (w + 60) - cam * 0.03f) % (w + 60);
            if (sx < 0) sx += w + 60;
            sx -= 30;
            float sy = 4 + (hash(i + 99) % 120);
            boolean big = i % 9 == 0;
            float tw = (float) Math.sin(s.time * 3 + i);
            int col = tw > 0.6f ? 0xFFFFFFFF : 0xFFB8C4F0;
            px.rect(c, sx, sy, big ? 2 : 1, big ? 2 : 1, col);
            if (big && tw > 0) {
                px.rect(c, sx - 1, sy + 0.5f, 4, 1, 0x88FFFFFF);
                px.rect(c, sx + 0.5f, sy - 1, 1, 4, 0x88FFFFFF);
            }
        }
        MoonArt.earth(c, px, Math.round(w * 0.36f - cam * 0.01f), 46, 16);
    }

    private void mountains(Canvas c, Pix px, int w, float cam) {
        // far range
        float par = cam * 0.12f;
        for (int x = -48; x < w + 96; x += 48) {
            int i = (int) Math.floor((x + par) / 48f);
            float bx = i * 48 - par;
            float mh = 22 + hash(i) % 22;
            px.poly(c, 0xFF4B4A6A, bx - 6, GROUND, bx + 24, GROUND - mh, bx + 54, GROUND);
            px.poly(c, 0xFF63628A, bx + 24, GROUND - mh, bx + 54, GROUND, bx + 22, GROUND);
        }
        // near hills
        float par2 = cam * 0.35f;
        for (int x = -40; x < w + 80; x += 40) {
            int i = (int) Math.floor((x + par2) / 40f);
            float bx = i * 40 - par2;
            float mh = 8 + hash(i + 31) % 10;
            px.oval(c, bx + 20, GROUND, 24, mh, 0xFF8A8690);
        }
    }

    private void ground(Canvas c, Pix px, int w, float cam) {
        px.rect(c, 0, GROUND, w, 180 - GROUND, MoonArt.MOON);
        px.rect(c, 0, GROUND, w, 2, MoonArt.MOON_LIGHT);
        px.rect(c, 0, 158, w, 22, MoonArt.MOON_DARK);
        px.rect(c, 0, 172, w, 8, MoonArt.MOON_DEEP);
        int a = (int) Math.floor(cam / 16f) - 1;
        for (int i = a; i < a + w / 16 + 3; i++) {
            int hsh = hash(i * 3 + 1);
            float sx = i * 16 + hsh % 14 - cam;
            float sy = GROUND + 8 + hash(i * 5 + 2) % 28;
            if (hsh % 3 == 0) px.oval(c, sx, sy, 4, 1.5f, MoonArt.MOON_DARK);
            else px.rect(c, sx, sy, 2, 1, MoonArt.MOON_LIGHT);
        }
    }

    private void craters(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (MoonStage.Crater cr : s.craters) {
            if (cr.x1 - cam < -10 || cr.x0 - cam > w + 10) continue;
            MoonArt.crater(c, px, cr.x0 - cam, cr.x1 - cam, GROUND);
        }
    }

    private void prints(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (float[] p : s.prints) {
            float sx = p[0] - cam;
            if (sx < -4 || sx > w + 4) continue;
            MoonArt.footprint(c, px, sx, GROUND, p[1] > 0);
        }
    }

    /** The racing alien and the finish line. */
    private void racer(Canvas c, Pix px, MoonStage s, float cam) {
        float fx = MoonStage.RACE_B - cam;
        if (fx > -20 && fx < s.viewW + 20) MoonArt.finishLine(c, px, fx, GROUND + 3, s.time);
        if (s.raceState == MoonStage.R_NONE) return;
        float ax = s.alienX - cam;
        if (ax < -20 || ax > s.viewW + 20) return;
        boolean running = s.alienX < MoonStage.RACE_B + 29;
        MoonArt.alienRunner(c, px, ax, GROUND + 3, s.alienT, running, !running);
    }

    private void pads(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (MoonStage.Pad p : s.pads) {
            float sx = p.x - cam;
            if (sx < -12 || sx > w + 12) continue;
            MoonArt.pad(c, px, sx, GROUND + 4, p.squash, s.time);
        }
    }

    /** The crystal cave: a dark wall with glowing crystals, stalactites and rocky pillars at both ends. */
    private void cave(Canvas c, Pix px, MoonStage s, int w, float cam) {
        float a = MoonStage.CAVE_X - cam, b = a + MoonStage.CAVE_W;
        if (b < -20 || a > w + 20) return;
        float x0 = Math.max(a, -2), x1 = Math.min(b, w + 2);
        px.rect(c, x0, 0, x1 - x0, GROUND, 0xFF1A1233);
        px.rect(c, x0, 0, x1 - x0, 22, 0xFF110B24);
        for (int i = 0; i < MoonStage.CAVE_W / 18; i++) {
            float sx = a + 9 + i * 18;
            if (sx < -12 || sx > w + 12) continue;
            int hs = hash(i + 500);
            float th = 12 + hs % 22;
            px.poly(c, 0xFF2A1D4A, sx - 6, 20, sx + 6, 20, sx, 20 + th);
            float gy = 62 + hash(i + 600) % 50;
            float tw = (float) Math.sin(s.time * 3 + i);
            int col = CRYSTALS[hs % 3];
            px.poly(c, Pix.OUTLINE, sx - 4, gy + 1, sx, gy - 14, sx + 4, gy + 1);
            px.poly(c, col, sx - 3, gy, sx, gy - 12, sx + 3, gy);
            if (tw > 0.5f) px.rect(c, sx - 1, gy - 8, 1, 3, 0xFFFFFFFF);
        }
        float glow = 0.5f + 0.5f * (float) Math.sin(s.time * 2);
        px.rect(c, x0, GROUND - 14, x1 - x0, 14, ((int) (40 + glow * 30) << 24) | 0xC050E0);
        // rocky pillars at both ends
        px.poly(c, 0xFF3A3050, a - 14, 0, a + 12, 0, a + 4, 52, a - 4, 96, a - 14, GROUND);
        px.poly(c, 0xFF3A3050, b + 14, 0, b - 12, 0, b - 4, 52, b + 4, 96, b + 14, GROUND);
        px.poly(c, 0xFF54486E, a - 14, 0, a - 2, 0, a - 6, 60, a - 14, GROUND);
        px.poly(c, 0xFF54486E, b + 14, 0, b + 2, 0, b + 6, 60, b + 14, GROUND);
    }

    private void items(Canvas c, Pix px, MoonStage s, int w, float cam) {
        float gy = GROUND + 3;
        for (MoonStage.Item it : s.items) {
            if (it.taken) continue;
            float sx = it.x - cam;
            if (sx < -12 || sx > w + 12) continue;
            if (it.kind == MoonStage.STAR) {
                float bob = (float) Math.sin(s.time * 3 + it.x) * 2;
                float sy = gy - it.h + bob;
                px.circle(c, sx, sy, 6, 0x33FFE680);
                px.sprite(c, px.star, sx - 3.5f, sy - 3.5f, 1);
            } else if (it.kind == MoonStage.BIG) {
                MoonArt.bigCrystal(c, px, sx, gy, s.time);
            } else if (it.kind == MoonStage.CRYSTAL) {
                MoonArt.crystal(c, px, sx, gy, s.time, CRYSTALS[((int) it.x / 7) % 3]);
            } else {
                MoonArt.rock(c, px, sx, gy, it.variant);
                if ((int) (s.time * 3 + it.variant) % 6 == 0) {
                    px.rect(c, sx + 2, gy - 11, 1, 3, 0xFFFFFFFF);
                    px.rect(c, sx + 1, gy - 10, 3, 1, 0xFFFFFFFF);
                }
            }
        }
    }

    private void rockets(Canvas c, Pix px, MoonStage s, float cam) {
        float x0 = MoonStage.ROCKET_X - cam;
        if (x0 > -30) MoonArt.rocket(c, px, x0, GROUND + 4 + s.rocket0Off(), s.rocket0Flame(), s.rocket0Door(), s.time);
        float x2 = MoonStage.ROCKET2_X - cam;
        if (x2 < s.viewW + 30) {
            MoonArt.rocket(c, px, x2 + s.rocket2OffX(), GROUND + 4 + s.rocket2OffY(), s.rocket2Flame(), s.rocket2Door(), s.time);
        }
    }

    private void flag(Canvas c, Pix px, MoonStage s, float cam) {
        float fx = MoonStage.FLAG_X - cam;
        if (fx < -30 || fx > s.viewW + 30) return;
        MoonArt.flag(c, px, fx, GROUND + 3, s.flagUp || s.flagDone ? 1 : s.flagHeight, s.time);
    }

    private void rover(Canvas c, Pix px, MoonStage s, float cam) {
        if (s.phase == MoonStage.RIDING && s.vehicle == MoonStage.ROVER) return;
        float rx = s.roverX - cam;
        if (rx < -30 || rx > s.viewW + 30) return;
        MoonArt.rover(c, px, rx, GROUND + 4, s.time, false);
    }

    private void truck(Canvas c, Pix px, MoonStage s, float cam) {
        if (s.phase == MoonStage.RIDING && s.vehicle == MoonStage.TRUCK) return;
        float tx = s.truckX - cam;
        if (tx < -40 || tx > s.viewW + 40) return;
        MoonArt.truck(c, px, tx, GROUND + 4, s.time, false, null);
    }

    private void meteors(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (MoonStage.Meteor m : s.meteors) {
            float sx = m.x - cam;
            if (sx < -20 || sx > w + 20) continue;
            float y = GROUND + 3 - s.meteorHeight(m);
            if (m.hit) {
                float t = m.hitT;
                if (t > 1) continue;
                MoonArt.meteor(c, px, sx + t * 30, y - t * 40 + t * t * 60, s.time + t * 3);
            } else {
                MoonArt.meteor(c, px, sx, y, s.time);
            }
        }
    }

    /** The red shadows on the ground where the shower meteors will land. */
    private void shadows(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (MoonStage.Strike k : s.strikes) {
            if (k.done) continue;
            float sx = k.tx - cam;
            if (sx < -20 || sx > w + 20) continue;
            float q = k.t / MoonStage.STRIKE_FALL;
            boolean on = ((int) (s.time * 12)) % 2 == 0 || q > 0.6f;
            px.oval(c, sx, GROUND + 5, 5 + q * 6, 2 + q * 1.5f, on ? 0x88FF3A30 : 0x55FF8A30);
            px.oval(c, sx, GROUND + 5, 2 + q * 3, 1, 0xCCFFE05A);
        }
    }

    /** The meteors of the shower, falling from the top right. */
    private void strikes(Canvas c, Pix px, MoonStage s, int w, float cam) {
        for (MoonStage.Strike k : s.strikes) {
            if (k.done) continue;
            float q = k.t / MoonStage.STRIKE_FALL;
            float sx = k.tx - cam + (1 - q) * 70;
            float sy = GROUND + 3 - (1 - q) * (GROUND + 24);
            if (sx < -20 || sx > w + 90) continue;
            MoonArt.meteor(c, px, sx, sy, s.time + k.tx);
        }
    }

    /** Fast horizontal streaks when riding or boosted. */
    private void speedLines(Canvas c, Pix px, MoonStage s, int w) {
        boolean riding = s.phase == MoonStage.RIDING && s.rideT > 0.5f;
        if (!riding && !(s.boost > 0 && !s.air)) return;
        for (int i = 0; i < 9; i++) {
            float sy = 30 + hash(i + 40) % 100;
            float len = 14 + hash(i + 70) % 16;
            float sx = ((hash(i + 10) % w) - s.time * (riding ? 420 : 300)) % (w + 40);
            if (sx < 0) sx += w + 40;
            px.rect(c, sx - 20, sy, len, 1, 0x66FFFFFF);
        }
    }

    private void sparks(Canvas c, Pix px, MoonStage s, float cam) {
        for (MoonStage.Spark k : s.sparks) {
            int a = Math.max(0, Math.min(255, (int) ((1 - k.t / 0.7f) * 255)));
            float r = k.t < 0.25f ? 2 : 1;
            px.rect(c, k.x - cam - r / 2, GROUND + 3 - k.y - r / 2, r, r, (a << 24) | (k.color & 0xFFFFFF));
        }
    }

    /** The meteor shower warning: red blinking edges and a big word. */
    private void warning(Canvas c, Pix px, MoonStage s, int w) {
        float k = s.warning();
        if (k <= 0) return;
        int a = (int) (k * 110);
        px.rect(c, 0, 0, 6, 180, (a << 24) | 0xFF2020);
        px.rect(c, w - 6, 0, 6, 180, (a << 24) | 0xFF2020);
        px.rect(c, 0, 0, w, 4, (a << 24) | 0xFF2020);
        px.rect(c, 0, 176, w, 4, (a << 24) | 0xFF2020);
        px.text(c, "CUIDADO!", w / 2f, 56, 3, k > 0.5f ? 0xFFFF5A4A : 0xFFFFD23F);
        px.text(c, "METEOROS! PULA!", w / 2f, 84, 1, 0xFFFFFFFF);
    }

    private void family(Canvas c, Pix px, MoonStage s, float cam) {
        if (s.phase == MoonStage.LANDING || s.inRocket || s.finished()) return;
        boolean trio = s.game.companion == Game.C_TRIO;
        boolean riding = s.phase == MoonStage.RIDING && s.rideT >= 0.5f && s.vehicle == MoonStage.ROVER;
        boolean truckRide = s.phase == MoonStage.RIDING && s.rideT >= 0.5f && s.vehicle == MoonStage.TRUCK;
        if (s.blink > 0 && ((int) (s.time * 14)) % 2 == 0) return;
        float bx = s.x - cam;
        int frame = s.walkFrame();
        boolean air = s.air || (s.phase == MoonStage.RIDING && s.rideT < 0.5f);
        boolean clip = s.pit > 0.5f;
        if (clip) {
            c.save();
            c.clipRect(0, 0, s.viewW, GROUND + 3);
        }
        float gy = GROUND + 3;
        if (truckRide) {
            int[] who = trio ? new int[]{Game.C_PEDRO, Game.C_BIA, -1} : new int[]{s.game.companion, -1};
            MoonArt.truck(c, px, bx, gy - s.rh + 1, s.time, true, who);
        } else if (riding) {
            float ry = gy - s.rh;
            MoonArt.rover(c, px, bx, ry + 1, s.time, true);
            // the passengers sit in the open seat (the rover body is drawn over their legs)
            c.save();
            c.clipRect(0, 0, s.viewW, ry - 9);
            float[] off = trio ? new float[]{-13, 0, 13} : new float[]{-8, 8};
            drawFamily(c, px, s, bx, ry - 9, off, 0, false);
            c.restore();
            MoonArt.rover(c, px, bx, ry + 1, s.time, true);
        } else {
            float[] off = trio ? new float[]{-34, -18, 0} : new float[]{-18, 0};
            float fyBase = gy;
            drawFamily(c, px, s, bx, fyBase, off, frame, air);
        }
        if (clip) c.restore();
    }

    /** Draws the family left to right; the last is always the boy. In the lift the companions follow a little late. */
    private void drawFamily(Canvas c, Pix px, MoonStage s, float bx, float baseY, float[] off, int frame, boolean air) {
        boolean trio = s.game.companion == Game.C_TRIO;
        int n = off.length;
        boolean riding = s.phase == MoonStage.RIDING && s.rideT >= 0.5f;
        for (int i = 0; i < n; i++) {
            int who;
            int lagIndex;
            if (i == n - 1) {
                who = -1;
                lagIndex = 0;
            } else if (trio) {
                who = i == 0 ? Game.C_PEDRO : Game.C_BIA;
                lagIndex = i == 0 ? 2 : 1;
            } else {
                who = s.game.companion;
                lagIndex = 1;
            }
            float lift = riding ? 0 : s.lift(lagIndex);
            boolean a = riding ? false : lift > 1;
            int fr = (frame + i) % 3 == 0 && frame > 0 ? 2 : frame;
            MoonArt.member(c, px, bx + off[i], baseY - lift, who, a ? 0 : fr, a, s.facingRight);
        }
    }

    private void puffs(Canvas c, Pix px, MoonStage s, float cam) {
        for (MoonStage.Puff p : s.puffs) {
            float a = Math.max(0, 1 - p.t / 1.1f);
            MoonArt.dust(c, px, p.x - cam, GROUND + 3 - p.y, p.r + p.t * 2, a * 0.9f);
        }
    }

    private void pops(Canvas c, Pix px, MoonStage s, float cam) {
        for (MoonStage.Pop p : s.pops) {
            float sx = p.x - cam;
            if (p.sparkle) px.sparkle(c, sx, p.y, Math.min(1, p.t));
            px.text(c, p.text, sx, p.y - 14, 1, 0xFFFFD23F);
        }
    }

    private void hints(Canvas c, Pix px, MoonStage s, float cam) {
        if (!s.showHint()) return;
        float pulse = (float) Math.sin(s.time * 8) * 2;
        if (s.phase == MoonStage.ROVER_WAIT && s.vehicle == MoonStage.TRUCK) {
            px.hand(c, MoonStage.TRUCK_X - cam, GROUND - 52 + pulse);
            px.text(c, "PICAPE LUNAR!", MoonStage.TRUCK_X - cam, GROUND - 66, 1, 0xFFFFD23F);
        } else if (s.phase == MoonStage.ROVER_WAIT) {
            px.hand(c, MoonStage.ROVER_X - cam, GROUND - 38 + pulse);
        } else if (s.phase == MoonStage.FLAG_WAIT) {
            px.hand(c, MoonStage.FLAG_X - cam, GROUND - 48 + pulse);
        } else {
            MoonArt.upArrow(c, px, s.x - cam, GROUND - 52 + pulse, 0xFFFFD23F);
            px.hand(c, s.viewW / 2f + pulse, 152);
            px.text(c, "TAP", s.viewW / 2f, 172, 1, 0xFFFFFFFF);
        }
    }

    private void countdown(Canvas c, Pix px, MoonStage s, int w) {
        if (s.phase != MoonStage.COUNT || s.countT < MoonStage.COUNT_IN) return;
        float t = (s.countT - MoonStage.COUNT_IN) % MoonStage.COUNT_STEP;
        int sc = t < 0.15f ? 8 : 6;
        px.text(c, String.valueOf(s.countNum), w / 2f, 52, sc, 0xFFFFD23F);
    }

    private void hud(Canvas c, Pix px, MoonStage s, int w) {
        px.sprite(c, px.coin, 3, 3, 1);
        px.text(c, String.valueOf(s.game.coins), 12 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 4, 1, 0xFFFFFFFF);
        float bx = 40, bw = w - 40 - 48;
        px.box(c, bx, 5, bw, 5, 0xFF2A3A78);
        px.rect(c, bx, 5, bw * s.progress(), 5, 0xFFFFD23F);
        px.ball(c, bx + bw * s.progress(), 7.5f, 3, 0xFFFFFFFF);
        px.ball(c, bx + bw + 8, 20, 5, MoonArt.MOON_LIGHT);
        px.rect(c, bx + bw + 6, 19, 2, 2, MoonArt.MOON_DARK);
        if (s.comboT > 0 && s.combo >= 2) {
            int big = s.comboT > 1.3f ? 4 : 3;
            int col = s.combo >= 5 ? 0xFFFF8A2B : 0xFFFFD23F;
            px.text(c, "COMBO", 26, 14, 1, 0xFFFFFFFF);
            px.text(c, "x" + s.combo, 26, 24, big, col);
        }
    }

    private void wordCard(Canvas c, Pix px, MoonStage s, int w) {
        if (s.wordTime <= 0) return;
        float cw = Math.max(Pix.textWidth(s.wordEn, 2), Pix.textWidth(s.wordEs, 1)) + 14;
        float cx = w / 2f;
        px.roundBox(c, cx - cw / 2, 15, cw, 31, 4, 0xDD2A3A78);
        px.text(c, s.wordEn, cx, 18, 2, 0xFFFFFFFF);
        px.text(c, s.wordEs, cx, 35, 1, 0xFFFFD23F);
    }
}
