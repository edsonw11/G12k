package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the porch with a rug, a big friendly cartoon dog that sits and waits (soft whine bubble, wagging tail, tongue out),
 * the cat with its milk, the two bowls, and the big boy who holds the food bag and the water bottle and pours them. The dog
 * eats with a crunch and shows DOG and PERRO, the cat drinks, and at the end the boy pets the dog, which jumps and barks.
 */
final class FeedPetsBonusView implements BonusView {
    private static final int WALL = 0xFFFFF1D6, WALL_DOT = 0xFFFFE6BC, BASE = 0xFFFFFFFF, FLOOR = 0xFFEBC8A0, FLOOR_LINE = 0xFFD9AE80;
    private static final int SKY = 0xFFA8E2FF, SUN = 0xFFFFE040, CURTAIN = 0xFFF08A8A, CURTAIN_SH = 0xFFD66A6A, FRAME = 0xFFFFFFFF;
    private static final int RUG = 0xFF8FC4E8, RUG_RIM = 0xFF6FA6D2, SHADOW = 0xFFCFA67A;
    private static final int FUR = 0xFFD9A05B, FUR_SH = 0xFFB97C3A, FUR_LT = 0xFFF6DBAA, EAR = 0xFF9A5A2A, NOSE = 0xFF2B1D1A;
    private static final int TONGUE = 0xFFF0707E, MOUTH = 0xFF6A1F2B, BROW = 0xFF8A4F22, CHEEK = 0xFFF5A3A0;
    private static final int COLLAR = 0xFFE0463C, TAG = 0xFFFFD84A;
    private static final int CAT = 0xFFF2A04A, CAT_STRIPE = 0xFFD27A25, CAT_LT = 0xFFFCE3C0, CAT_EYE = 0xFF7FD36B, PINK = 0xFFF59AA0;
    private static final int FOOD_BOWL = 0xFFE0463C, FOOD_BOWL_SH = 0xFFB8302A, WATER_BOWL = 0xFF3DA9F5, WATER_BOWL_SH = 0xFF2A82C8;
    private static final int EMPTY_FOOD = 0xFF6B3E26, EMPTY_WATER = 0xFF35607E, KIBBLE = 0xFF9A5A2A, KIBBLE_HI = 0xFFC98A4A;
    private static final int WATER = 0xFF9FE0FF, WATER_HI = 0xFFE4F7FF, MILK = 0xFFFFFFFF, MILK_SH = 0xFFDDE8F2;
    private static final int BAG = 0xFFF2A93B, BAG_TOP = 0xFFD9822B, BOTTLE = 0xFF3DA9F5, BOTTLE_SH = 0xFF2A82C8, CAP = 0xFFE0463C;
    private static final int WHITE = 0xFFFFFFFF, HEART = 0xFFFF5A78, GLOW = 0xFFFFF08A;
    private static final float BAG_TILT = 70f, BOTTLE_TILT = -70f;

    private final BoyArt.Look look = new BoyArt.Look();
    private float bagTilt, bottleTilt, lastTime;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        FeedPetsBonus b = (FeedPetsBonus) bonus;
        float dt = Math.max(0, Math.min(0.1f, b.time - lastTime));
        lastTime = b.time;
        ease(b, dt);
        room(c, px, b);
        cat(c, px, b);
        dog(c, px, b);
        bowls(c, px, b);
        boy(c, px, b);
        if (b.fed()) floorItems(c, px, b);
        else items(c, px, b);
        effects(c, px, b);
        hint(c, px, b);
    }

    private void ease(FeedPetsBonus b, float dt) {
        float k = Math.min(1, dt * 14);
        boolean bagTip = b.pouring == FeedPetsBonus.BAG || (b.held == FeedPetsBonus.BAG && b.inDropArea(b.bagX, b.bagY));
        boolean bottleTip = b.pouring == FeedPetsBonus.BOTTLE || (b.held == FeedPetsBonus.BOTTLE && b.inDropArea(b.bottleX, b.bottleY));
        bagTilt += ((bagTip ? BAG_TILT : 0) - bagTilt) * k;
        bottleTilt += ((bottleTip ? BOTTLE_TILT : 0) - bottleTilt) * k;
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float clamp(float v) {
        return Math.max(-1, Math.min(1, v));
    }

    private static void ovalBox(Canvas c, Pix px, float cx, float cy, float rx, float ry, int color) {
        px.oval(c, cx, cy, rx + 1, ry + 1, Pix.OUTLINE);
        px.oval(c, cx, cy, rx, ry, color);
    }

    private static void rotOval(Canvas c, Pix px, float cx, float cy, float rx, float ry, float deg, int color) {
        c.save();
        c.rotate(deg, cx, cy);
        ovalBox(c, px, cx, cy, rx, ry, color);
        c.restore();
    }

    private static void heart(Canvas c, Pix px, float x, float y, float s, int color) {
        for (int pass = 0; pass < 2; pass++) {
            float r = s * 0.55f + (pass == 0 ? 1f : 0f);
            int col = pass == 0 ? Pix.OUTLINE : color;
            float e = pass == 0 ? 1f : 0f;
            px.circle(c, x - s * 0.5f, y - s * 0.3f, r, col);
            px.circle(c, x + s * 0.5f, y - s * 0.3f, r, col);
            px.poly(c, col, x - s * 1.02f - e, y - s * 0.1f, x + s * 1.02f + e, y - s * 0.1f, x, y + s * 1.15f + e);
        }
    }

    // ------------------------------------------------------------------------------------------------ the room

    private void room(Canvas c, Pix px, FeedPetsBonus b) {
        float floorY = 138;
        px.rect(c, 0, Bonus.TOP, b.viewW, floorY - Bonus.TOP, WALL);
        for (float y = Bonus.TOP + 8; y < floorY - 4; y += 14) {
            for (float x = ((int) (y / 14) % 2) * 10 + 4; x < b.viewW; x += 20) px.circle(c, x, y, 1.6f, WALL_DOT);
        }
        px.rect(c, 0, floorY - 5, b.viewW, 5, BASE);
        px.rect(c, 0, floorY - 5, b.viewW, 1, FLOOR_LINE);
        px.rect(c, 0, floorY, b.viewW, Game.H - floorY, FLOOR);
        for (float y = floorY + 14; y < Game.H; y += 14) px.rect(c, 0, y, b.viewW, 1, FLOOR_LINE);
        // a window with a sun and curtains, above the cat
        float wx = Math.min(b.viewW - 62, b.catX - 22), wy = 36;
        px.box(c, wx, wy, 44, 40, SKY);
        px.ball(c, wx + 14, wy + 14, 6, SUN);
        px.rect(c, wx + 21, wy, 2, 40, FRAME);
        px.rect(c, wx, wy + 19, 44, 2, FRAME);
        px.poly(c, CURTAIN, wx - 3, wy - 3, wx + 10, wy - 3, wx + 3, wy + 44, wx - 3, wy + 44);
        px.poly(c, CURTAIN, wx + 47, wy - 3, wx + 34, wy - 3, wx + 41, wy + 44, wx + 47, wy + 44);
        px.rect(c, wx + 2, wy + 10, 2, 32, CURTAIN_SH);
        px.rect(c, wx + 40, wy + 10, 2, 32, CURTAIN_SH);
        // a framed picture of a bone, above the dog's seat, far from the boy
        float fx = Math.max(78, b.dogX - 70);
        px.box(c, fx, 40, 24, 20, 0xFFFFFFFF);
        px.rect(c, fx + 6, 49, 12, 3, 0xFFE8D9C4);
        px.ball(c, fx + 5, 47.5f, 2.4f, 0xFFE8D9C4);
        px.ball(c, fx + 5, 53.5f, 2.4f, 0xFFE8D9C4);
        px.ball(c, fx + 19, 47.5f, 2.4f, 0xFFE8D9C4);
        px.ball(c, fx + 19, 53.5f, 2.4f, 0xFFE8D9C4);
        // the rug under the dog and its bowls, and the boy's shadow
        px.oval(c, b.dogX, 152, 64, 15, RUG_RIM);
        px.oval(c, b.dogX, 152, 60, 12, RUG);
        px.oval(c, b.boyX, FeedPetsBonus.BOY_FEET + 3, 22, 4, SHADOW);
    }

    // ------------------------------------------------------------------------------------------------ the bowls

    private void bowls(Canvas c, Pix px, FeedPetsBonus b) {
        float by = FeedPetsBonus.BOWL_Y;
        // a soft glow behind the bowl that waits for what the child is carrying
        float pulse = 2 + sin(b.time * 8) * 1.5f;
        if (b.held == FeedPetsBonus.BAG) px.oval(c, b.foodX(), by, 19 + pulse, 10 + pulse * 0.6f, GLOW);
        if (b.held == FeedPetsBonus.BOTTLE) px.oval(c, b.waterX(), by, 19 + pulse, 10 + pulse * 0.6f, GLOW);
        foodBowl(c, px, b.foodX(), by, b.food, b.eatT > 0 ? b.time : -1);
        waterBowl(c, px, b.waterX(), by, b.water, b.eatT > 0 || b.pouring == FeedPetsBonus.BOTTLE ? b.time : -1);
        if (b.pouring == FeedPetsBonus.BAG && b.pourT > FeedPetsBonus.POUR_TIME - 0.15f) px.sparkle(c, b.foodX(), by - 10, 1 - (b.pourT - (FeedPetsBonus.POUR_TIME - 0.15f)) / 0.15f);
    }

    private static void foodBowl(Canvas c, Pix px, float cx, float cy, int level, float chewTime) {
        px.oval(c, cx, cy + 6, 14, 3.5f, SHADOW);
        ovalBox(c, px, cx, cy + 3, 12, 6, FOOD_BOWL_SH);
        ovalBox(c, px, cx, cy, 14, 7, FOOD_BOWL);
        px.oval(c, cx, cy, 11, 5, EMPTY_FOOD);
        // kibble in three heaps: one more with every pour
        float[][] heap = {{-5, -1.5f}, {5, -1.5f}, {0, -3f}};
        for (int k = 0; k < level; k++) {
            for (int j = 0; j < 4; j++) {
                float ox = heap[k][0] + (j % 2) * 3 - 1.5f, oy = heap[k][1] - (j / 2) * 2 + 1;
                px.ball(c, cx + ox, cy + oy, 2f, (j + k) % 2 == 0 ? KIBBLE : KIBBLE_HI);
            }
        }
        // a white bone on the rim tells which bowl is for the food
        px.rect(c, cx - 4, cy + 4, 8, 2, WHITE);
        px.circle(c, cx - 4, cy + 4, 1.6f, WHITE);
        px.circle(c, cx - 4, cy + 6, 1.6f, WHITE);
        px.circle(c, cx + 4, cy + 4, 1.6f, WHITE);
        px.circle(c, cx + 4, cy + 6, 1.6f, WHITE);
        if (chewTime >= 0) {
            for (int k = 0; k < 4; k++) {
                float t = (chewTime * 4 + k * 0.25f) % 1f;
                px.circle(c, cx - 10 + k * 7 + sin(k * 2.3f) * 3, cy - 3 - sin(t * 3.14f) * 10, 1.4f, KIBBLE);
            }
        }
    }

    private static void waterBowl(Canvas c, Pix px, float cx, float cy, boolean full, float splashTime) {
        px.oval(c, cx, cy + 6, 14, 3.5f, SHADOW);
        ovalBox(c, px, cx, cy + 3, 12, 6, WATER_BOWL_SH);
        ovalBox(c, px, cx, cy, 14, 7, WATER_BOWL);
        px.oval(c, cx, cy, 11, 5, full ? WATER : EMPTY_WATER);
        if (full) {
            px.rect(c, cx - 6, cy - 2, 5, 1, WATER_HI);
            px.rect(c, cx + 1, cy + 1, 5, 1, WATER_HI);
        }
        // a white drop on the rim tells which bowl is for the water
        px.circle(c, cx, cy + 5.5f, 2.2f, WHITE);
        px.poly(c, WHITE, cx - 1.8f, cy + 4.6f, cx + 1.8f, cy + 4.6f, cx, cy + 2f);
        if (splashTime >= 0 && full) {
            float t = (splashTime * 3) % 1f;
            px.circle(c, cx - 4 + t * 8, cy - 2 - sin(t * 3.14f) * 5, 1.2f, WATER_HI);
        }
    }

    // ------------------------------------------------------------------------------------------------ the dog

    private void dog(Canvas c, Pix px, FeedPetsBonus b) {
        float t = b.time, cx = b.dogX;
        boolean eating = b.eatT > 0, happy = b.petted;
        float hop = 0;
        if (happy) hop = -Math.abs(sin(b.doneTime * 8)) * (b.doneTime < 4 ? 14 : 6);
        float feet = FeedPetsBonus.DOG_FEET + hop;
        px.oval(c, cx, FeedPetsBonus.DOG_FEET + 3, 25 + hop * 0.3f, 5, SHADOW);
        // tail: it wags slowly while he waits and very fast when he is glad
        float sp = happy ? 24 : eating ? 22 : b.perkT > 0 ? 12 : 5, amp = happy || eating ? 0.55f : 0.3f;
        float a = -1.0f + sin(t * sp) * amp;
        float tx0 = cx + 15, ty0 = feet - 8;
        float mx = tx0 + (float) Math.cos(a + 0.55f) * 12, my = ty0 + (float) Math.sin(a + 0.55f) * 12;
        float ex = mx + (float) Math.cos(a - 0.3f) * 13, ey = my + (float) Math.sin(a - 0.3f) * 13;
        BoyArt.limb(c, px, tx0, ty0, mx, my, 7, FUR);
        BoyArt.limb(c, px, mx, my, ex, ey, 6, FUR);
        px.circle(c, ex, ey, 3.2f, FUR_LT);
        // body, haunches, chest and front legs
        ovalBox(c, px, cx, feet - 24, 17, 24, FUR);
        ovalBox(c, px, cx - 15, feet - 9, 11, 10, FUR_SH);
        ovalBox(c, px, cx + 15, feet - 9, 11, 10, FUR_SH);
        ovalBox(c, px, cx - 18, feet - 2.5f, 7, 3.5f, FUR_LT);
        ovalBox(c, px, cx + 18, feet - 2.5f, 7, 3.5f, FUR_LT);
        px.oval(c, cx, feet - 24, 9, 17, FUR_LT);
        for (int s = -1; s <= 1; s += 2) {
            BoyArt.limb(c, px, cx + s * 8, feet - 30, cx + s * 8, feet - 5, 9, FUR);
            ovalBox(c, px, cx + s * 8, feet - 2.5f, 6.5f, 3.8f, FUR_LT);
            px.rect(c, cx + s * 8 - 0.5f, feet - 4.5f, 1, 2.5f, FUR_SH);
        }
        // head: low over the bowl while he eats, a curious tilt while he waits
        float hx = cx, hy = feet - 50, tilt = sin(t * 1.6f) * 7;
        if (eating) {
            hx = cx - 12;
            hy = feet - 26 + sin(t * 14) * 1.8f;
            tilt = -12;
        } else if (happy) {
            tilt = sin(b.doneTime * 8) * 8;
        }
        float target = !b.foodLeft() && b.waterLeft() ? 1 : -1;
        float lookX = eating || happy ? 0 : clamp(target * 0.7f), lookY = eating || happy ? 0 : 0.8f;
        // the collar, then the head over it
        px.line(c, hx - 11, hy + 16.5f, hx + 11, hy + 16.5f, 4.5f, Pix.OUTLINE);
        px.line(c, hx - 11, hy + 16.5f, hx + 11, hy + 16.5f, 3f, COLLAR);
        px.ball(c, hx, hy + 21, 2.6f, TAG);
        c.save();
        c.rotate(tilt, hx, hy + 10);
        head(c, px, b, hx, hy, lookX, lookY, eating, happy);
        c.restore();
        if (b.perkT > 0) {
            // a soft whine: two small drops of worry
            px.circle(c, hx + 20, hy - 12, 1.6f, WATER_HI);
        }
    }

    private void head(Canvas c, Pix px, FeedPetsBonus b, float hx, float hy, float lookX, float lookY, boolean eating, boolean happy) {
        float t = b.time;
        boolean glad = eating || happy;
        // floppy ears behind the head: they swing when he is glad or perks them up when he listens
        float flap = glad ? sin(t * 16) * 9 : 0, perk = b.perkT > 0 ? -28 : 0;
        rotOval(c, px, hx - 20, hy + 5, 7.5f, 13, 16 + flap + perk, EAR);
        rotOval(c, px, hx + 20, hy + 5, 7.5f, 13, -16 - flap - perk, EAR);
        ovalBox(c, px, hx, hy, 18, 17, FUR);
        // a darker patch over one eye, a light muzzle
        px.oval(c, hx + 8, hy - 5, 6.5f, 6, FUR_SH);
        px.oval(c, hx, hy + 7, 11, 8, FUR_LT);
        // eyes: big, with two shines; closed in a happy arch while he eats or is petted
        for (int s = -1; s <= 1; s += 2) {
            float ex = hx + s * 8, ey = hy - 4;
            if (glad || BoyArt.blinking(t)) {
                px.line(c, ex - 4, ey + 2, ex, ey - 2, 1.8f, Pix.OUTLINE);
                px.line(c, ex, ey - 2, ex + 4, ey + 2, 1.8f, Pix.OUTLINE);
            } else {
                ovalBox(c, px, ex, ey, 5.4f, 6.4f, WHITE);
                px.circle(c, ex + lookX * 1.6f, ey + lookY * 1.8f, 3.7f, NOSE);
                px.circle(c, ex + lookX * 1.6f - 1.3f, ey + lookY * 1.8f - 1.5f, 1.5f, WHITE);
                px.circle(c, ex + lookX * 1.6f + 1.2f, ey + lookY * 1.8f + 1.4f, 0.8f, WHITE);
                // soft begging eyebrows while he waits: the inner ends are raised
                px.line(c, ex + s * 5, ey - 8f, ex - s * 3.5f, ey - 11f, 1.6f, BROW);
            }
            if (glad) px.circle(c, hx + s * 13, hy + 6, 2.6f, CHEEK);
        }
        // nose with a shine
        ovalBox(c, px, hx, hy + 2.5f, 4.6f, 3.3f, NOSE);
        px.circle(c, hx - 1.6f, hy + 1.6f, 1.1f, WHITE);
        // mouth
        float my = hy + 9;
        px.line(c, hx, hy + 5.5f, hx, my - 0.5f, 1.3f, Pix.OUTLINE);
        if (eating) {
            // chewing: the mouth opens and closes, crumbs jump
            float open = 1.8f + Math.abs(sin(t * 14)) * 3.2f;
            px.oval(c, hx, my + open * 0.6f, 5.5f, open, MOUTH);
            px.oval(c, hx, my + open * 1.1f, 3.2f, open * 0.5f, TONGUE);
        } else if (happy) {
            float open = 4 + Math.abs(sin(b.doneTime * 8)) * 1.5f;
            px.oval(c, hx, my + open * 0.6f, 6.5f, open, MOUTH);
            px.oval(c, hx, my + open * 1.3f, 4f, open * 0.55f, TONGUE);
        } else {
            px.line(c, hx, my + 0.5f, hx - 5.5f, my - 1.2f, 1.3f, Pix.OUTLINE);
            px.line(c, hx, my + 0.5f, hx + 5.5f, my - 1.2f, 1.3f, Pix.OUTLINE);
            // the tongue peeks out and pants a little
            float pant = 3.2f + sin(t * 5) * 0.8f;
            px.oval(c, hx + 1, my + 2 + pant * 0.5f, 2.8f, pant, Pix.OUTLINE);
            px.oval(c, hx + 1, my + 2 + pant * 0.5f, 2f, pant - 0.8f, TONGUE);
            px.rect(c, hx + 0.5f, my + 2.2f, 1, pant * 0.8f, 0xFFD85A6A);
        }
    }

    // ------------------------------------------------------------------------------------------------ the cat

    private void cat(Canvas c, Pix px, FeedPetsBonus b) {
        float t = b.time, cx = b.catX, feet = FeedPetsBonus.DOG_FEET;
        boolean lap = b.catT > 0, content = b.fed() && !lap;
        px.oval(c, cx + 2, feet + 3, 17, 4, SHADOW);
        // the saucer with its milk: it goes down while the cat laps
        float my = feet + 4;
        ovalBox(c, px, b.milkX, my + 1, 12, 5, 0xFFBFD9F2);
        px.oval(c, b.milkX, my, 9, 3.4f, b.fed() ? (lap ? MILK_SH : MILK_SH) : MILK);
        if (!b.fed()) px.rect(c, b.milkX - 4, my - 1, 4, 1, WHITE);
        else px.oval(c, b.milkX, my + 0.5f, 6, 1.6f, MILK_SH);
        // tail swaying behind
        float sw = sin(t * 2.2f) * 0.35f;
        BoyArt.limb(c, px, cx - 9, feet - 5, cx - 19, feet - 9 + sw * 6, 5, CAT);
        BoyArt.limb(c, px, cx - 19, feet - 9 + sw * 6, cx - 21, feet - 22 + sw * 10, 5, CAT);
        px.circle(c, cx - 21, feet - 22 + sw * 10, 2.6f, CAT_STRIPE);
        // body, haunch, chest and paws
        ovalBox(c, px, cx, feet - 14, 11, 14, CAT);
        px.oval(c, cx + 1, feet - 12, 6, 10, CAT_LT);
        ovalBox(c, px, cx - 8, feet - 6, 7, 7, CAT);
        for (int k = 0; k < 3; k++) px.rect(c, cx - 11, feet - 18 + k * 4, 4, 1, CAT_STRIPE);
        ovalBox(c, px, cx + 4, feet - 2, 4.5f, 3, CAT_LT);
        ovalBox(c, px, cx - 3, feet - 2, 4.5f, 3, CAT_LT);
        // head: it dips to the saucer while it laps
        float hx = cx + 1, hy = feet - 30, tilt = sin(t * 1.3f) * 4;
        if (lap) {
            hx = cx + 15;
            hy = feet - 8 + sin(t * 12) * 1.2f;
            tilt = 24;
        }
        c.save();
        c.rotate(tilt, hx, hy + 8);
        for (int s = -1; s <= 1; s += 2) {
            px.poly(c, Pix.OUTLINE, hx + s * 11.5f, hy - 2, hx + s * 10f, hy - 18, hx + s * 0.5f, hy - 8);
            px.poly(c, CAT, hx + s * 10.5f, hy - 3, hx + s * 9.2f, hy - 16, hx + s * 1.5f, hy - 8);
            px.poly(c, PINK, hx + s * 9.2f, hy - 5, hx + s * 8.4f, hy - 13, hx + s * 3.5f, hy - 8);
        }
        ovalBox(c, px, hx, hy, 12.5f, 10.5f, CAT);
        for (int k = -1; k <= 1; k++) px.rect(c, hx + k * 3 - 0.5f, hy - 10, 1.2f, 4, CAT_STRIPE);
        px.oval(c, hx, hy + 5, 6, 4, CAT_LT);
        for (int s = -1; s <= 1; s += 2) {
            float ex = hx + s * 5.5f, ey = hy - 1;
            if (lap || content || BoyArt.blinking(t + 1)) {
                px.line(c, ex - 3, ey + 1.5f, ex, ey - 1.5f, 1.5f, Pix.OUTLINE);
                px.line(c, ex, ey - 1.5f, ex + 3, ey + 1.5f, 1.5f, Pix.OUTLINE);
            } else {
                ovalBox(c, px, ex, ey, 3.6f, 4.2f, CAT_EYE);
                px.oval(c, ex, ey, 1.1f, 3.4f, NOSE);
                px.circle(c, ex - 1.2f, ey - 1.6f, 1.1f, WHITE);
            }
            // whiskers
            px.line(c, hx + s * 8, hy + 4, hx + s * 15, hy + 2, 0.9f, Pix.OUTLINE);
            px.line(c, hx + s * 8, hy + 6, hx + s * 15, hy + 7, 0.9f, Pix.OUTLINE);
        }
        px.poly(c, PINK, hx - 2, hy + 3, hx + 2, hy + 3, hx, hy + 5);
        px.line(c, hx, hy + 5, hx, hy + 6.2f, 1, Pix.OUTLINE);
        px.line(c, hx - 3.4f, hy + 5.6f, hx - 1.7f, hy + 7.2f, 1, Pix.OUTLINE);
        px.line(c, hx - 1.7f, hy + 7.2f, hx, hy + 6.2f, 1, Pix.OUTLINE);
        px.line(c, hx + 3.4f, hy + 5.6f, hx + 1.7f, hy + 7.2f, 1, Pix.OUTLINE);
        px.line(c, hx + 1.7f, hy + 7.2f, hx, hy + 6.2f, 1, Pix.OUTLINE);
        if (lap && ((int) (t * 9)) % 2 == 0) px.oval(c, hx, hy + 9, 2, 2.6f, TONGUE);
        c.restore();
    }

    // ------------------------------------------------------------------------------------------------ the boy

    private void boy(Canvas c, Pix px, FeedPetsBonus b) {
        float x = b.boyX, feet = FeedPetsBonus.BOY_FEET, h = FeedPetsBonus.BOY_H, u = h / 100f;
        boolean pleased = b.fed();
        float swing = b.walking ? sin(b.walk * 18) : 0;
        float bob = b.walking ? -Math.abs(swing) * 1.5f : 0;
        look.outfit = BoyArt.OUT_JERSEY;
        look.hair = BoyArt.HAIR_COMBED;
        look.pajama = 0;
        look.legL = swing * 0.45f;
        look.legR = -swing * 0.45f;
        look.eyes = pleased ? BoyArt.EYES_HAPPY : BoyArt.EYES_AUTO;
        look.mouth = pleased ? BoyArt.MOUTH_GIGGLE : BoyArt.MOUTH_SMILE;
        look.lookX = 0.6f;
        look.lookY = 0.1f;
        int active = b.held != FeedPetsBonus.NONE ? b.held : b.pouring;
        if (active == FeedPetsBonus.BAG) {
            look.lookX = clamp((b.bagX - x) / 40f);
            look.lookY = clamp((b.bagY - 90) / 40f);
        } else if (active == FeedPetsBonus.BOTTLE) {
            look.lookX = clamp((b.bottleX - x) / 40f);
            look.lookY = clamp((b.bottleY - 90) / 40f);
        }
        look.armL = 0.25f;
        look.armR = 0.25f;
        look.reachL = look.reachR = null;
        float[] grabL = null, grabR = null;
        if (b.fed()) {
            // the items rest on the floor: his right hand reaches the dog's head and pats it
            float headTop = FeedPetsBonus.DOG_FEET - 67 + (b.petted ? -Math.abs(sin(b.doneTime * 8)) * (b.doneTime < 4 ? 14 : 6) : 0);
            float amp = b.petted ? 3 : 1.2f;
            grabR = new float[]{b.dogX - 15 + sin(b.time * 12) * 1.5f, headTop + 2 + sin(b.time * (b.petted ? 16 : 5)) * amp};
            if (Math.abs(x + 14.5f * u - grabR[0]) < 40) look.reachR = grabR;
            else grabR = null;
            look.lookX = clamp((b.dogX - x) / 40f);
            look.lookY = -0.2f;
        } else {
            grabR = new float[]{b.bagX - 4, b.bagY - 5};
            grabL = new float[]{b.bottleX + 4, b.bottleY - 5};
            look.reachR = grabR;
            look.reachL = grabL;
        }
        BoyArt.figure(c, px, x, feet + bob, h, look, b.time);
        // an arm that cannot reach what the child drags stretches a little, cartoon style
        if (grabR != null) stretch(c, px, x + 14.5f * u, feet + bob - 60 * u, grabR, 34 * u, u);
        if (grabL != null) stretch(c, px, x - 14.5f * u, feet + bob - 60 * u, grabL, 34 * u, u);
    }

    /** From where the short arm ends, a thin skin colored limb up to the hand target. */
    private static void stretch(Canvas c, Pix px, float sx, float sy, float[] to, float reach, float u) {
        float dx = to[0] - sx, dy = to[1] - sy, d = (float) Math.hypot(dx, dy);
        if (d <= reach + 0.5f) return;
        float k = reach / d;
        BoyArt.limb(c, px, sx + dx * k, sy + dy * k, to[0], to[1], 6.5f * u, BoyArt.SKIN);
        px.circle(c, to[0], to[1], 4.2f * u, BoyArt.SKIN);
    }

    // ------------------------------------------------------------------------------------------------ what he carries

    /** The food bag and the water bottle in his hands, tipped over the bowl, with the kibble or the water falling in. */
    private void items(Canvas c, Pix px, FeedPetsBonus b) {
        float bx = b.bagX + (b.bagShake > 0 ? sin(b.bagShake * 60) * 3 : 0), by = b.bagY;
        float tx = b.bottleX + (b.bottleShake > 0 ? sin(b.bottleShake * 60) * 3 : 0), ty = b.bottleY;
        bag(c, px, bx, by, bagTilt);
        bottle(c, px, tx, ty, bottleTilt);
        float bowlTop = FeedPetsBonus.BOWL_Y - 3;
        if (b.pouring == FeedPetsBonus.BAG) {
            float mx = bx + 12 * sin((float) Math.toRadians(bagTilt)), my = by - 12 * (float) Math.cos(Math.toRadians(bagTilt));
            for (int k = 0; k < 7; k++) {
                float t = (b.time * 2.6f + k / 7f) % 1f;
                px.ball(c, mx + sin(k * 2.1f) * 2, my + 2 + t * (bowlTop - my - 2), 1.5f, k % 2 == 0 ? KIBBLE : KIBBLE_HI);
            }
        } else if (b.pouring == FeedPetsBonus.BOTTLE) {
            float mx = tx - 15 * sin((float) Math.toRadians(-bottleTilt)), my = ty - 15 * (float) Math.cos(Math.toRadians(-bottleTilt));
            px.rect(c, mx - 1.5f, my + 1, 3, bowlTop - my - 1, WATER);
            for (int k = 0; k < 5; k++) {
                float t = (b.time * 3 + k * 0.2f) % 1f;
                px.circle(c, mx + sin(k * 3f) * 3, my + t * (bowlTop - my), 1.4f, WATER_HI);
            }
        }
    }

    private static void bag(Canvas c, Pix px, float x, float y, float tilt) {
        c.save();
        c.rotate(tilt, x, y);
        px.roundBox(c, x - 11, y - 12, 22, 25, 4, BAG);
        px.rect(c, x - 10, y - 11, 20, 5, BAG_TOP);
        px.rect(c, x - 8, y - 12.5f, 16, 2, 0xFFFFD27A);
        px.roundBox(c, x - 7, y - 3, 14, 11, 3, WHITE);
        // a bone on the label
        px.rect(c, x - 4, y + 1, 8, 2.4f, 0xFFB98A5A);
        px.circle(c, x - 4, y + 0.8f, 1.5f, 0xFFB98A5A);
        px.circle(c, x - 4, y + 3.6f, 1.5f, 0xFFB98A5A);
        px.circle(c, x + 4, y + 0.8f, 1.5f, 0xFFB98A5A);
        px.circle(c, x + 4, y + 3.6f, 1.5f, 0xFFB98A5A);
        c.restore();
    }

    private static void bottle(Canvas c, Pix px, float x, float y, float tilt) {
        c.save();
        c.rotate(tilt, x, y);
        px.roundBox(c, x - 7, y - 10, 14, 22, 5, BOTTLE);
        px.rect(c, x - 5, y - 8, 2, 16, WATER_HI);
        px.box(c, x - 3.5f, y - 14.5f, 7, 4, CAP);
        px.roundBox(c, x - 6, y - 1, 12, 8, 2, WHITE);
        px.circle(c, x, y + 3.6f, 2.2f, BOTTLE_SH);
        px.poly(c, BOTTLE_SH, x - 1.8f, y + 2.8f, x + 1.8f, y + 2.8f, x, y);
        c.restore();
    }

    /** After the meal the boy puts the bag and the bottle on the floor, near the porch, to pet the dog with a free hand. */
    private void floorItems(Canvas c, Pix px, FeedPetsBonus b) {
        bag(c, px, 22, FeedPetsBonus.BOY_FEET - 8, 0);
        bottle(c, px, 44, FeedPetsBonus.BOY_FEET - 7, 0);
    }

    // ------------------------------------------------------------------------------------------------ feedback

    private void effects(Canvas c, Pix px, FeedPetsBonus b) {
        // the whine: a small bubble with a question mark until the dog is fed
        if (!b.fed()) {
            float bob = sin(b.time * 3) * 2, bx = b.dogX + 22, by = 58 + bob;
            px.circle(c, bx - 6, by + 24, 1.6f, Pix.OUTLINE);
            px.circle(c, bx - 3, by + 20, 2.4f, Pix.OUTLINE);
            px.circle(c, bx - 6, by + 24, 1, WHITE);
            px.circle(c, bx - 3, by + 20, 1.6f, WHITE);
            px.roundBox(c, bx - 1, by, 20, 20, 7, WHITE);
            px.text(c, "?", bx + 9, by + 3, 2, 0xFF3D7BE0);
        }
        // DOG and PERRO while he eats
        if (b.wordT > 0) {
            float pop = Math.min(1, (FeedPetsBonus.EAT_TIME + 1.2f - b.wordT) * 6);
            float w = 70 * (0.6f + 0.4f * pop), hgt = 36 * (0.6f + 0.4f * pop), x = b.dogX - w / 2, y = 30;
            px.roundBox(c, x, y, w, hgt, 9, WHITE);
            if (pop >= 1) {
                px.text(c, "DOG", b.dogX, y + 4, 2, 0xFF3D7BE0);
                px.text(c, "PERRO", b.dogX, y + 20, 2, 0xFFE0463C);
            }
        }
        if (b.petted) {
            // barks and floating hearts after the pat
            if (((int) (b.doneTime * 3)) % 2 == 0) {
                px.roundBox(c, b.dogX + 20, 64, 36, 16, 6, WHITE);
                px.text(c, "AU AU!", b.dogX + 38, 68, 1, 0xFFE0463C);
            }
            for (int k = 0; k < 5; k++) {
                float t = (b.doneTime * 0.7f + k * 0.2f) % 1f;
                heart(c, px, b.dogX + 6 + sin(k * 2.7f) * 24, 82 - t * 40, 3 + (1 - t) * 2.5f, HEART);
            }
            px.sparkle(c, b.dogX + 38, 84, (b.doneTime * 1.2f) % 1f);
            px.sparkle(c, b.dogX + 36, 104, (b.doneTime * 1.2f + 0.5f) % 1f);
        }
        for (float[] h : b.hearts) heart(c, px, h[0], h[1], 4, HEART);
    }

    /** Hints: a hand that slides from the item to its bowl, or waits above the bowl while it is dragged, or taps the dog. */
    private static void hint(Canvas c, Pix px, FeedPetsBonus b) {
        if (!b.showHint() || b.pouring != FeedPetsBonus.NONE) return;
        float wiggle = sin(b.time * 8) * 3;
        if (b.petReady()) {
            px.hand(c, b.dogX + wiggle, 96 + Math.abs(wiggle));
            return;
        }
        if (b.fed()) return;
        boolean bagNext = b.foodLeft();
        if (b.held != FeedPetsBonus.NONE) {
            float tx = b.held == FeedPetsBonus.BAG ? b.foodX() : b.waterX();
            px.hand(c, tx + wiggle, FeedPetsBonus.BOWL_Y - 26);
        } else {
            float ix = bagNext ? b.bagX : b.bottleX, iy = bagNext ? b.bagY : b.bottleY;
            float tx = bagNext ? b.foodX() : b.waterX(), ty = FeedPetsBonus.BOWL_Y - 26;
            float t = (b.time * 0.9f) % 1f;
            t = t * t * (3 - 2 * t);
            px.hand(c, ix + (tx - ix) * t, iy - 4 + (ty - iy + 4) * t);
        }
    }
}
