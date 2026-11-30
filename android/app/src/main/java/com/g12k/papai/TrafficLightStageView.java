package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Draws the crossing: the sky with clouds and birds, the far side (houses, shops, the school in the last round), the lights,
 * the street with its zebra and the cars, the pair holding hands at the curb, the buttons, the word card, the car counter,
 * the HUD and the final stars.
 */
final class TrafficLightStageView implements StageView {
    static final float FAR_WALK = 80, ROAD_TOP = 92, MID = 117, ROAD_BOTTOM = 142, NEAR_WALK = 146;
    static final float FAR_BASE = TrafficLightTraffic.FAR_BASE, NEAR_BASE = TrafficLightTraffic.NEAR_BASE, FEET_START = 156, FEET_END = 89, WIRE = 20;
    static final float BUTTON_Y = 160, GO_Y = 168;
    private static final int[] SKY = {0xFF7CC8F8, 0xFF90D2FA, 0xFFA6DCFB, 0xFFBDE6FC};
    private static final int[] WORD_BG = {0xEE2E7D32, 0xEEC79100, 0xEEC62828, 0xEEE0A000};
    private static final int[] HOUSE_WALLS = {0xFFFFE0B2, 0xFFB3E5FC, 0xFFF8BBD0, 0xFFC8E6C9, 0xFFFFF9C4};
    private static final int[] ROOFS = {0xFFD84315, 0xFF6D4C41, 0xFF1565C0};
    private static final String[][] SHOPS = {{"PADARIA", "FRUTAS"}, {"FLORES", "SORVETE"}, {"LIVROS", "PADARIA"}};

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        TrafficLightStage s = (TrafficLightStage) stage;
        int w = s.viewW;
        sky(c, px, s, w);
        farSide(c, px, s, w);
        wire(c, px, s, w);
        street(c, px, s, w);
        depthSorted(c, px, s);
        buttons(c, px, s, w);
        wordCard(c, px, s, w);
        counter(c, px, s, w);
        pops(c, px, s);
        hint(c, px, s, w);
        hud(c, px, s, w);
        finalPanel(c, px, s, w);
        fade(c, px, s, w);
    }

    // ------------------------------------------------------------------ the world

    private void sky(Canvas c, Pix px, TrafficLightStage s, int w) {
        for (int i = 0; i < SKY.length; i++) px.rect(c, 0, i * 20, w, 20, SKY[i]);
        px.rect(c, 0, 80, w, 12, SKY[SKY.length - 1]);
        px.ball(c, 30, 30, 9, 0xFFFFE680);
        px.ball(c, 30, 30, 6.5f, 0xFFFFF4B0);
        for (int i = 0; i < s.life.clouds.length; i++) TrafficLightArt.cloud(c, px, s.life.clouds[i], 18 + (i % 2) * 16, 0.8f + (i % 3) * 0.2f);
        for (TrafficLightLife.Bird b : s.life.birds) {
            if (b.perch <= 0) TrafficLightArt.bird(c, px, b.x, b.y, b.flap, false, b.vx > 0 ? 1 : -1);
        }
    }

    private void farSide(Canvas c, Pix px, TrafficLightStage s, int w) {
        float zx = s.traffic.zebraX;
        int round = s.rules.round;
        // far trees behind everything
        for (float x = 8; x < w; x += 46) TrafficLightArt.tree(c, px, x + (round * 13) % 20, FAR_WALK - 2, 30, s.time);
        if (round >= TrafficLightRules.ROUNDS - 1) {
            TrafficLightArt.house(c, px, zx - 120, FAR_WALK, 40, HOUSE_WALLS[2], ROOFS[1]);
            TrafficLightArt.school(c, px, zx, FAR_WALK, s.time);
            TrafficLightArt.house(c, px, zx + 82, FAR_WALK, 40, HOUSE_WALLS[4], ROOFS[0]);
        } else {
            String[] names = SHOPS[round % SHOPS.length];
            TrafficLightArt.house(c, px, zx - 140, FAR_WALK, 40, HOUSE_WALLS[round], ROOFS[round % ROOFS.length]);
            TrafficLightArt.shop(c, px, zx - 92, FAR_WALK, 48, HOUSE_WALLS[(round + 3) % HOUSE_WALLS.length], round == 0 ? 0xFFE53935 : 0xFF8E24AA, names[0]);
            TrafficLightArt.tree(c, px, zx, FAR_WALK, 40, s.time);
            TrafficLightArt.shop(c, px, zx + 44, FAR_WALK, 48, HOUSE_WALLS[(round + 1) % HOUSE_WALLS.length], round == 0 ? 0xFF43A047 : 0xFFFF8F00, names[1]);
            TrafficLightArt.house(c, px, zx + 100, FAR_WALK, 40, HOUSE_WALLS[(round + 2) % HOUSE_WALLS.length], ROOFS[(round + 1) % ROOFS.length]);
        }
        // the far sidewalk
        px.rect(c, 0, FAR_WALK, w, ROAD_TOP - FAR_WALK, 0xFFD7CCC8);
        for (float x = 0; x < w; x += 12) px.rect(c, x, FAR_WALK, 1, ROAD_TOP - FAR_WALK, 0xFFBCAAA4);
        px.rect(c, 0, ROAD_TOP - 2, w, 2, 0xFF9E9E9E);
        for (TrafficLightLife.Walker k : s.life.walkers) {
            TrafficLightArt.person(c, px, k.x, FAR_WALK + 9, k.shirt, k.skin, k.hair, k.child, k.step, k.dir);
            if (k.dog) {
                Bitmap d = ((int) (k.step * 2)) % 2 == 0 ? px.dog0 : px.dog1;
                float dx = k.x + k.dir * 12;
                if (k.dir > 0) px.sprite(c, d, dx - d.getWidth() / 2f, FAR_WALK + 9 - d.getHeight(), 1);
                else px.spriteFlipped(c, d, dx - d.getWidth() / 2f, FAR_WALK + 9 - d.getHeight(), 1);
                px.line(c, k.x + k.dir * 2, FAR_WALK - 3, dx, FAR_WALK + 9 - d.getHeight() + 3, 0.6f, 0xFFD32F2F);
            }
        }
        // the poles of the two lights stand on the far sidewalk
        float carX = zx - 36, walkX = zx + 30;
        px.box(c, carX - 1.5f, 72, 3, FAR_WALK + 8 - 72, 0xFF546E7A);
        px.box(c, walkX - 1.5f, 74, 3, FAR_WALK + 8 - 74, 0xFF546E7A);
        TrafficLightArt.trafficLight(c, px, carX, 28, s.rules.light, s.time);
        TrafficLightArt.walkSignal(c, px, walkX, 40, s.rules.walkGreen(), s.rules.countdown(), s.rules.state == TrafficLightRules.WOBBLE, s.time);
    }

    private void wire(Canvas c, Pix px, TrafficLightStage s, int w) {
        for (float x = 0; x < w; x += 4) {
            float y = WIRE + (float) Math.sin(x / w * Math.PI) * 4;
            px.rect(c, x, y, 4, 1, 0xFF37474F);
        }
        for (TrafficLightLife.Bird b : s.life.birds) {
            if (b.perch > 0) TrafficLightArt.bird(c, px, b.x, WIRE + (float) Math.sin(b.x / w * Math.PI) * 4, 0, true, b.vx > 0 ? 1 : -1);
        }
    }

    private void street(Canvas c, Pix px, TrafficLightStage s, int w) {
        float zx = s.traffic.zebraX;
        px.rect(c, 0, ROAD_TOP, w, ROAD_BOTTOM - ROAD_TOP, 0xFF5F6670);
        px.rect(c, 0, ROAD_TOP, w, 1, 0xFF4A5058);
        // lane marks: a dashed middle line and painted arrows (one way in round 1)
        for (float x = 0; x < w; x += 18) {
            if (Math.abs(x + 5 - zx) < 26) continue;
            px.rect(c, x, MID - 1, 10, 2, s.traffic.lanes > 1 ? 0xFFFFD54F : 0xFFE0E0E0);
        }
        arrowMark(c, px, zx - 70, NEAR_BASE - 8, 1);
        if (s.traffic.lanes > 1) arrowMark(c, px, zx + 70, FAR_BASE - 8, -1);
        // stop lines and the zebra
        float st0 = s.traffic.stopX(0), st1 = s.traffic.stopX(1);
        px.rect(c, st0 + 1, MID + 1, 2, ROAD_BOTTOM - MID - 2, 0xFFF5F5F5);
        if (s.traffic.lanes > 1) px.rect(c, st1 - 3, ROAD_TOP + 1, 2, MID - ROAD_TOP - 2, 0xFFF5F5F5);
        float half = TrafficLightTraffic.ZEBRA_HALF - 2;
        for (float y = ROAD_TOP + 2; y < ROAD_BOTTOM - 2; y += 6) px.rect(c, zx - half, y, half * 2, 3, 0xFFF5F5F5);
        // the near curb and sidewalk, a strip of grass with flowers
        px.rect(c, 0, ROAD_BOTTOM, w, NEAR_WALK - ROAD_BOTTOM, 0xFFBDBDBD);
        px.rect(c, 0, ROAD_BOTTOM, w, 1, 0xFFEEEEEE);
        px.rect(c, 0, NEAR_WALK, w, 180 - NEAR_WALK, 0xFFE0D6CF);
        for (float x = 0; x < w; x += 14) px.rect(c, x, NEAR_WALK, 1, 180 - NEAR_WALK, 0xFFCBBFB6);
        px.rect(c, 0, 176, w, 4, 0xFF7CB342);
        for (float x = 6; x < w; x += 22) px.ball(c, x, 176, 1.4f, ((int) x / 22) % 2 == 0 ? 0xFFFF80AB : 0xFFFFEB3B);
        // the yellow tactile tiles at the curb where they cross
        px.rect(c, zx - half, NEAR_WALK, half * 2, 3, 0xFFFFD54F);
    }

    private void arrowMark(Canvas c, Pix px, float x, float y, int dir) {
        px.rect(c, x - 6, y - 0.5f, 10, 1.5f, 0xCCFFFFFF);
        px.poly(c, 0xCCFFFFFF, x + dir * 8, y + 0.2f, x + dir * 3, y - 3, x + dir * 3, y + 3.5f);
    }

    /** Things in depth order: far cars, the pair and the neighbor between the lanes, near cars. */
    private void depthSorted(Canvas c, Pix px, TrafficLightStage s) {
        float feet = pairFeet(s);
        float nFeet = neighborFeet(s);
        boolean pairDrawn = false, neighborDrawn = s.life.neighborGone;
        float[] bases = {FAR_BASE, NEAR_BASE, 999};
        for (int layer = 0; layer < 3; layer++) {
            float base = bases[layer];
            if (!neighborDrawn && nFeet <= base) {
                neighbor(c, px, s, nFeet);
                neighborDrawn = true;
            }
            if (!pairDrawn && feet <= base) {
                pair(c, px, s, feet);
                pairDrawn = true;
            }
            if (layer < 2) cars(c, px, s, layer == 0 ? 1 : 0);
        }
    }

    private void cars(Canvas c, Pix px, TrafficLightStage s, int lane) {
        float base = lane == 0 ? NEAR_BASE : FAR_BASE;
        for (TrafficLightTraffic.Car car : s.traffic.cars) {
            if (car.lane != lane) continue;
            float bounce = car.v > 5 && ((int) (car.wheel / 6)) % 2 == 0 ? -0.5f : 0;
            TrafficLightArt.vehicle(c, px, car.kind, car.color, car.lo(), base + bounce, car.dir(), car.wheel, s.time);
            if (car.tapped) { // the number the child gave this car
                float bx = (car.lo() + car.hi()) / 2, by = base - CarCounter.HEIGHT[car.kind] - 10 + (s.time < 0 ? 0 : (float) Math.sin(s.time * 5 + car.number) * 1f);
                px.ball(c, bx, by, 6, 0xFFFFD23F);
                px.text(c, String.valueOf(car.number), bx, by - 3, 1, 0xFF2B1D1A);
            } else if (s.rules.state == TrafficLightRules.WAIT && !s.rules.walkGreen() && car.v > 0 && s.counter.count < 2) {
                float bx = (car.lo() + car.hi()) / 2, by = base - CarCounter.HEIGHT[car.kind] - 10;
                px.circle(c, bx, by, 5 + 1.5f * (float) Math.abs(Math.sin(s.time * 5)), 0x55FFE680);
            }
            if (car.honk > 0) {
                float cx = (car.lo() + car.hi()) / 2;
                float y = base - (car.kind == TrafficLightTraffic.BUS ? 42 : 30) - (1 - car.honk) * 6;
                px.text(c, "BI BI!", cx, y, 1, 0xFFFFEB3B);
            }
        }
    }

    static float pairFeet(TrafficLightStage s) {
        TrafficLightRules r = s.rules;
        if (r.state == TrafficLightRules.WOBBLE) {
            float k = Math.min(1f, r.stateTime / TrafficLightRules.WOBBLE_TIME);
            return FEET_START - (float) Math.sin(k * Math.PI) * 7;
        }
        float t = r.crossT();
        return FEET_START + (FEET_END - FEET_START) * t;
    }

    private static float neighborFeet(TrafficLightStage s) {
        float t = Math.min(1f, s.life.neighborT);
        return FEET_END + 1 + (FEET_START - FEET_END - 1) * t;
    }

    private void neighbor(Canvas c, Pix px, TrafficLightStage s, float feet) {
        float t = s.life.neighborT;
        float x = s.traffic.zebraX + 12 + Math.max(0, t - 1) * 120;
        boolean moving = t > 0;
        TrafficLightArt.person(c, px, x, feet, s.life.neighborShirt, 1, 2, false, moving ? s.time * 1.6f : 0, 1);
        px.box(c, x + 3, feet - 11, 4, 5, 0xFFFFF3E0); // the grocery bag
        px.rect(c, x + 4, feet - 13, 2, 2, 0xFF66BB6A);
    }

    private void pair(Canvas c, Pix px, TrafficLightStage s, float feet) {
        TrafficLightRules r = s.rules;
        float zx = s.traffic.zebraX;
        boolean walking = r.state == TrafficLightRules.CROSSING;
        boolean step = walking && ((int) (s.time * 7)) % 2 == 1;
        float shake = r.state == TrafficLightRules.WOBBLE ? (float) Math.sin(r.stateTime * 40) * 1.2f : 0;
        boolean faceLeft = r.lookTime > 0 && r.lookDir < 0;
        boolean trio = s.game.companion == Game.C_TRIO;
        int who = trio ? Game.C_PEDRO : s.game.companion;
        float compX = zx - 7 + shake, boyX = zx + 6 + shake;
        Bitmap comp = px.comp[who][step ? 1 : 0];
        Bitmap kid = step ? px.kid1 : px.kid0;
        // the joined hands
        float handY = feet - kid.getHeight() * 0.48f;
        px.rect(c, compX + 2, handY, boyX - compX - 4, 2, 0xFFF6CCA6);
        draw(c, px, comp, compX, feet, faceLeft);
        draw(c, px, kid, boyX, feet, faceLeft);
        if (trio) {
            Bitmap bia = px.comp[Game.C_BIA][step ? 1 : 0];
            px.rect(c, boyX + 2, handY, 8, 2, 0xFFF6CCA6);
            draw(c, px, bia, boyX + 12, feet, faceLeft);
        }
        // looking: a big eye above the heads, its pupil to that side
        if (r.lookTime > 0) {
            float ey = feet - comp.getHeight() - 10;
            px.oval(c, zx, ey, 7, 4.5f, Pix.OUTLINE);
            px.oval(c, zx, ey, 6, 3.6f, 0xFFFFFFFF);
            px.ball(c, zx + r.lookDir * 3, ey, 2, 0xFF3E2723);
            px.poly(c, 0xFFFFEB3B, zx + r.lookDir * 14, ey, zx + r.lookDir * 9, ey - 3, zx + r.lookDir * 9, ey + 3);
        }
    }

    private static void draw(Canvas c, Pix px, Bitmap b, float cx, float feet, boolean faceLeft) {
        float x = cx - b.getWidth() / 2f, y = feet - b.getHeight();
        if (faceLeft) px.spriteFlipped(c, b, x, y, 1);
        else px.sprite(c, b, x, y, 1);
    }

    // ------------------------------------------------------------------ the controls and the learning

    private void buttons(Canvas c, Pix px, TrafficLightStage s, int w) {
        TrafficLightRules r = s.rules;
        if (r.state == TrafficLightRules.ARRIVED || r.state == TrafficLightRules.DONE) return;
        boolean walk = r.walkGreen();
        float beat = (float) Math.abs(Math.sin(s.time * 6));
        float nag = s.nagTime > 0 ? 1 : 0;
        float pl = walk && !r.lookedLeft ? Math.max(beat * 0.6f, nag * beat) : 0;
        float pr = walk && !r.lookedRight ? Math.max(beat * 0.6f, nag * beat) : 0;
        TrafficLightArt.lookButton(c, px, 24, BUTTON_Y, -1, walk && r.lookedLeft, pl);
        TrafficLightArt.lookButton(c, px, w - 24, BUTTON_Y, 1, walk && r.lookedRight, pr);
        boolean ready = walk && r.lookedLeft && r.lookedRight;
        if (r.state != TrafficLightRules.CROSSING) TrafficLightArt.goButton(c, px, s.traffic.zebraX, GO_Y, ready, ready ? beat : 0, s.time);
    }

    private void wordCard(Canvas c, Pix px, TrafficLightStage s, int w) {
        if (s.wordTime <= 0 || s.word < 0) return;
        String[] words = TrafficLightStage.WORDS[s.word];
        float x0 = 40, x1 = s.traffic.zebraX - 32;
        float cw = Math.max(Pix.textWidth(words[0], 1), Math.max(Pix.textWidth(words[1], 1), Pix.textWidth(words[2], 1))) + 6;
        cw = Math.min(Math.max(cw, 40), x1 - x0 + 6);
        float cx = (x0 + x1) / 2;
        float pop = s.wordTime > TrafficLightStage.WORD_TIME - 0.2f ? 2 : 0;
        px.roundBox(c, cx - cw / 2, 147 - pop, cw, 29, 3, WORD_BG[s.word]);
        px.text(c, words[0], cx, 149 - pop, 1, 0xFFFFFFFF);
        px.text(c, words[1], cx, 158 - pop, 1, 0xFFFFF59D);
        px.text(c, words[2], cx, 167 - pop, 1, 0xFFFFCC80);
    }

    private void counter(Canvas c, Pix px, TrafficLightStage s, int w) {
        if (s.counted <= 0 || s.rules.state == TrafficLightRules.DONE) return;
        float x = s.traffic.zebraX + 30;
        float bounce = s.countPop > 0 ? (float) Math.sin(s.countPop / 0.4f * Math.PI) * 3 : 0;
        TrafficLightArt.carIcon(c, px, x, 152, 1);
        String n = String.valueOf(s.counted);
        px.text(c, n, x + 18 + Pix.textWidth(n, 2) / 2f, 149 - bounce, 2, 0xFFFFFFFF);
    }

    private void pops(Canvas c, Pix px, TrafficLightStage s) {
        for (TrafficLightStage.Pop p : s.pops) {
            if (p.sparkle) px.sparkle(c, p.x, p.y + 8, Math.min(1, p.t));
            px.text(c, p.text, p.x, p.y, p.text.length() <= 2 ? 2 : 1, 0xFFFFD23F);
        }
    }

    private void hint(Canvas c, Pix px, TrafficLightStage s, int w) {
        TrafficLightTraffic.Car target = s.rules.state == TrafficLightRules.WAIT && !s.rules.walkGreen() ? s.counter.hint(s.traffic) : null;
        if (target != null) {
            float bob = (float) Math.abs(Math.sin(s.time * 5)) * 3;
            px.hand(c, (target.lo() + target.hi()) / 2f, CarCounter.base(target.lane) - 14 + bob);
        }
        int h = s.rules.hint();
        if (h == TrafficLightRules.HINT_NONE) return;
        float bob = (float) Math.abs(Math.sin(s.time * 5)) * 3;
        if (h == TrafficLightRules.HINT_LEFT) px.hand(c, 26, BUTTON_Y + 4 + bob);
        else if (h == TrafficLightRules.HINT_RIGHT) px.hand(c, w - 22, BUTTON_Y + 4 + bob);
        else px.hand(c, s.traffic.zebraX + 14, GO_Y + 2 + bob);
    }

    // ------------------------------------------------------------------ HUD and the end

    private void hud(Canvas c, Pix px, TrafficLightStage s, int w) {
        px.sprite(c, px.coin, 3, 3, 1);
        String coins = String.valueOf(s.game.coins);
        px.text(c, coins, 12 + Pix.textWidth(coins, 1) / 2f, 4, 1, 0xFFFFFFFF);
        for (int i = 0; i < TrafficLightRules.ROUNDS; i++) TrafficLightArt.bigStar(c, px, 48 + i * 12, 7, 4.5f, i < s.rules.crossed);
    }

    private void finalPanel(Canvas c, Pix px, TrafficLightStage s, int w) {
        TrafficLightRules r = s.rules;
        boolean end = (r.state == TrafficLightRules.ARRIVED && r.crossed >= TrafficLightRules.ROUNDS) || r.state == TrafficLightRules.DONE;
        if (!end) {
            if (r.state == TrafficLightRules.ARRIVED) for (int i = 0; i < 3; i++) px.sparkle(c, s.traffic.zebraX + (i - 1) * 16, FEET_END - 30, (r.stateTime * 0.8f + i * 0.2f) % 1f);
            return;
        }
        float t = r.state == TrafficLightRules.DONE ? 10 : r.stateTime;
        float cx = w / 2f, top = 96;
        px.roundBox(c, cx - 70, top, 140, 50, 5, 0xEE1E3A5F);
        px.text(c, "MUITO BEM!", cx, top + 4, 2, 0xFFFFD23A);
        for (int i = 0; i < 3; i++) {
            boolean shown = t > 0.4f + i * 0.35f;
            float rr = shown ? 7 + (float) Math.max(0, 1 - (t - 0.4f - i * 0.35f) * 4) * 4 : 7;
            TrafficLightArt.bigStar(c, px, cx - 24 + i * 24, top + 32, rr, shown && i < r.stars());
        }
        for (int i = 0; i < 8; i++) { // confetti
            float fx = (i * 53 + t * 60) % w, fy = (i * 29 + t * 70) % 90;
            px.rect(c, fx, fy, 2, 3, TrafficLightArt.SHIRTS[i % TrafficLightArt.SHIRTS.length]);
        }
    }

    /** A soft white fade between two streets. */
    private void fade(Canvas c, Pix px, TrafficLightStage s, int w) {
        TrafficLightRules r = s.rules;
        float a = 0;
        if (r.state == TrafficLightRules.ARRIVED && r.crossed < TrafficLightRules.ROUNDS) a = Math.max(0, (r.stateTime - (TrafficLightRules.ARRIVE_TIME - 0.4f)) / 0.4f);
        else if (r.round > 0 && s.time - s.roundStart < 0.4f) a = 1 - (s.time - s.roundStart) / 0.4f;
        if (a <= 0) return;
        int alpha = Math.min(255, (int) (a * 255));
        px.rect(c, 0, 0, w, 180, (alpha << 24) | 0xFFFFFF);
    }
}
