package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the three meal scenes: the kitchen in the morning sun (breakfast), the school cafeteria (lunch) and home at
 * night with the family lamp on (dinner). Everybody at the table sits big in a chair with a thought bubble over the
 * head: the picture of the food they want and its name in Portuguese, English and Spanish. They open the mouth for the
 * food in the child's hand, chew happily (heart and coin), or shake the head politely at the wrong food.
 */
final class MealBonusView implements BonusView {
    private static final int OUTLINE = Pix.OUTLINE;
    // breakfast
    private static final int K_WALL = 0xFFFFE6A8, K_TILE = 0xFFFFF4D0, K_TILE_LINE = 0xFFEBCB82, K_WOOD = 0xFFD9A066, K_WOOD_SH = 0xFFB87C44;
    // lunch
    private static final int C_WALL = 0xFFCDEBD6, C_TILE = 0xFFE9F6EE, C_TILE_LINE = 0xFF9CCDB0, C_STEEL = 0xFFB4C4D4, C_STEEL_SH = 0xFF8AA0B8;
    // dinner
    private static final int D_WALL = 0xFF3A3470, D_WALL_LOW = 0xFF4B3F86, D_WOOD = 0xFFA8703C, D_WOOD_SH = 0xFF84542A, LAMP = 0xFFFFD36A;

    private final BoyArt.Look look = new BoyArt.Look();
    private final FamilyArt.Pose pose = new FamilyArt.Pose();

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        MealBonus b = (MealBonus) bonus;
        switch (b.meal) {
            case MealBonus.LUNCH: cafeteria(c, px, b); break;
            case MealBonus.DINNER: livingNight(c, px, b); break;
            default: kitchen(c, px, b);
        }
        people(c, px, b);
        switch (b.meal) {
            case MealBonus.LUNCH: tableLunch(c, px, b); break;
            case MealBonus.DINNER: tableDinner(c, px, b); break;
            default: tableBreakfast(c, px, b);
        }
        plates(c, px, b);
        foods(c, px, b);
        if (b.meal == MealBonus.DINNER) lampLight(c, px, b);
        bubbles(c, px, b);
        rewards(c, px, b);
        banners(c, px, b);
        hint(c, px, b);
    }

    // ------------------------------------------------------------------------------------------------ the three rooms

    /** Breakfast: a kitchen full of morning sun with cabinets, a window, a clock and a fruit shelf. */
    private void kitchen(Canvas c, Pix px, MealBonus b) {
        int w = b.viewW;
        float cx = b.cx;
        px.rect(c, 0, Bonus.TOP, w, MealBonus.TABLE_Y - Bonus.TOP, K_WALL);
        // tiles on the lower wall
        px.rect(c, 0, 98, w, MealBonus.TABLE_Y - 98, K_TILE);
        for (float x = 0; x < w; x += 12) px.rect(c, x, 98, 1, MealBonus.TABLE_Y - 98, K_TILE_LINE);
        for (float y = 98; y < MealBonus.TABLE_Y; y += 10) px.rect(c, 0, y, w, 1, K_TILE_LINE);
        px.rect(c, 0, 97, w, 2, OUTLINE);
        // the window with the sun and its rays on the wall
        float wx = w - 58, wy = 30;
        px.poly(c, 0x30FFF0A0, wx + 4, wy + 34, wx + 40, wy + 34, wx - 30, 96, wx - 90, 96);
        px.box(c, wx, wy, 46, 38, 0xFF9AD8FF);
        px.ball(c, wx + 14, wy + 12, 7, 0xFFFFE040);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + b.time * 0.4;
            px.line(c, wx + 14 + (float) Math.cos(a) * 9, wy + 12 + (float) Math.sin(a) * 9, wx + 14 + (float) Math.cos(a) * 12.5f, wy + 12 + (float) Math.sin(a) * 12.5f, 1, 0xFFFFE040);
        }
        px.rect(c, wx, wy + 28, 46, 10, 0xFF7AC070);
        px.oval(c, wx + 34, wy + 20, 8, 3, 0xFFFFFFFF);
        px.rect(c, wx + 22, wy, 2, 38, OUTLINE);
        px.rect(c, wx, wy + 18, 46, 2, OUTLINE);
        px.rect(c, wx - 3, wy + 38, 52, 3, K_WOOD_SH);
        // the cabinets on the left
        float cw = Math.min(70, cx - 56);
        px.box(c, 4, 28, cw, 36, K_WOOD);
        px.rect(c, 4 + cw / 2 - 1, 28, 2, 36, K_WOOD_SH);
        px.rect(c, 4 + cw / 2 - 5, 52, 2, 6, OUTLINE);
        px.rect(c, 4 + cw / 2 + 3, 52, 2, 6, OUTLINE);
        // a fruit shelf and mugs on the counter
        px.rect(c, 4, 84, cw, 3, K_WOOD_SH);
        px.ball(c, 14, 79, 5, 0xFFE03030);
        px.ball(c, 25, 80, 4.5f, 0xFFFFA020);
        px.roundBox(c, 4 + cw - 16, 76, 8, 8, 2, 0xFF3DA9F5);
        // the clock above him: seven o'clock
        px.ball(c, cx, 42, 10, 0xFFFFFFFF);
        px.line(c, cx, 42, cx, 35, 1.5f, OUTLINE);
        px.line(c, cx, 42, cx + 5, 45, 1.5f, 0xFFE03030);
        px.circle(c, cx, 42, 1.5f, OUTLINE);
    }

    /** Lunch: the school cafeteria: a menu board with the foods, the serving counter, a clock and a banner. */
    private void cafeteria(Canvas c, Pix px, MealBonus b) {
        int w = b.viewW;
        float cx = b.cx;
        px.rect(c, 0, Bonus.TOP, w, MealBonus.TABLE_Y - Bonus.TOP, C_WALL);
        px.rect(c, 0, 92, w, MealBonus.TABLE_Y - 92, C_TILE);
        for (float x = 0; x < w; x += 14) px.rect(c, x, 92, 1, MealBonus.TABLE_Y - 92, C_TILE_LINE);
        for (float y = 92; y < MealBonus.TABLE_Y; y += 12) px.rect(c, 0, y, w, 1, C_TILE_LINE);
        px.rect(c, 0, 91, w, 2, OUTLINE);
        // the serving counter with big pots, behind the boy
        px.box(c, 0, 100, w, 14, C_STEEL);
        px.rect(c, 0, 100, w, 3, 0xFFE0EAF4);
        px.rect(c, 0, 110, w, 4, C_STEEL_SH);
        float[] pots = {cx - 100, cx + 96};
        for (float p : pots) {
            if (p < 22 || p > w - 22) continue;
            px.roundBox(c, p - 14, 86, 28, 16, 4, 0xFF8090A8);
            px.rect(c, p - 14, 90, 28, 2, 0xFFB0BED0);
            px.rect(c, p - 4, 82, 8, 4, OUTLINE);
            px.rect(c, p - 8 + (float) Math.sin(b.time * 3) * 1, 76, 1, 5, 0x88FFFFFF);
            px.rect(c, p + 3 + (float) Math.sin(b.time * 3 + 1) * 1, 74, 1, 6, 0x88FFFFFF);
        }
        // the menu board: the foods of the day, in little
        float bw = Math.min(86, cx - 46);
        px.box(c, 6, 28, bw, 44, 0xFF2F5A48);
        px.rect(c, 6, 28, bw, 3, 0xFFB87C44);
        int[] menu = MealBonus.MEAL_FOODS[MealBonus.LUNCH];
        for (int i = 0; i < 4; i++) {
            FoodArt.draw(c, px, menu[i], 6 + bw * (0.27f + 0.46f * (i % 2)), 46 + (i / 2) * 18, 0.6f, 0);
        }
        // the clock and a school banner on the right
        px.ball(c, b.viewW - 24, 44, 11, 0xFFFFFFFF);
        px.line(c, b.viewW - 24, 44, b.viewW - 24, 36, 1.5f, OUTLINE);
        px.line(c, b.viewW - 24, 44, b.viewW - 17, 44, 1.5f, OUTLINE);
        px.circle(c, b.viewW - 24, 44, 1.5f, 0xFFE03030);
        px.poly(c, 0xFFFFC030, b.viewW - 60, 28, b.viewW - 40, 28, b.viewW - 50, 46);
        px.ball(c, b.viewW - 50, 34, 3, 0xFFE03030);
    }

    /** Dinner: the living room at night, the window with the moon, family photos and the warm lamp above the table. */
    private void livingNight(Canvas c, Pix px, MealBonus b) {
        int w = b.viewW;
        float cx = b.cx;
        px.rect(c, 0, Bonus.TOP, w, MealBonus.TABLE_Y - Bonus.TOP, D_WALL);
        px.rect(c, 0, 96, w, MealBonus.TABLE_Y - 96, D_WALL_LOW);
        px.rect(c, 0, 95, w, 2, OUTLINE);
        for (float x = 8; x < w; x += 24) px.circle(c, x, 62, 1.2f, 0xFF554AA0);
        // the window at night
        float wx = 8, wy = 30;
        px.box(c, wx, wy, 40, 34, 0xFF141B4D);
        px.ball(c, wx + 24, wy + 12, 7, 0xFFF4F0C0);
        px.circle(c, wx + 28, wy + 9, 6, 0xFF141B4D);
        px.rect(c, wx + 6, wy + 8, 2, 2, 0xFFFFFFFF);
        px.rect(c, wx + 12, wy + 22, 2, 2, 0xFFFFFFFF);
        px.rect(c, wx + 32, wy + 24, 2, 2, 0xFFFFFFFF);
        px.rect(c, wx + 19, wy, 2, 34, OUTLINE);
        px.rect(c, wx, wy + 16, 40, 2, OUTLINE);
        px.poly(c, 0xFFE0606A, wx - 3, wy - 3, wx + 9, wy - 3, wx + 3, wy + 38, wx - 3, wy + 38);
        // family photos on the wall
        float fx = w - 44;
        px.box(c, fx, 32, 28, 22, 0xFFFFE9C8);
        px.ball(c, fx + 9, 42, 4, BoyArt.SKIN);
        px.ball(c, fx + 19, 42, 4, BoyArt.SKIN);
        px.rect(c, fx + 5, 36, 8, 2, 0xFF7A4A26);
        px.rect(c, fx + 15, 36, 8, 2, 0xFFF0CE78);
        px.box(c, fx - 30, 38, 18, 16, 0xFFFFE9C8);
        px.ball(c, fx - 21, 46, 4, BoyArt.SKIN);
        // the lamp cord and its shade; the glow is drawn over everything later
        px.rect(c, cx - 0.5f, Bonus.TOP, 1, 18, OUTLINE);
        px.poly(c, OUTLINE, cx - 13, 56, cx + 13, 56, cx + 7, 40, cx - 7, 40);
        px.poly(c, 0xFFE0606A, cx - 12, 55, cx + 12, 55, cx + 6, 41, cx - 6, 41);
        px.oval(c, cx, 56, 9, 2, LAMP);
    }

    /** The warm light of the family lamp falls over the table and the faces. */
    private void lampLight(Canvas c, Pix px, MealBonus b) {
        float cx = b.cx;
        px.poly(c, 0x28FFD36A, cx - 10, 57, cx + 10, 57, cx + 96, MealBonus.TABLE_Y, cx - 96, MealBonus.TABLE_Y);
        px.oval(c, cx, MealBonus.TABLE_Y + 2, 96, 12, 0x20FFD36A);
    }
    // ------------------------------------------------------------------------------------------------ the people

    /** Everybody at the table: each in their own chair, the boy drawn last (in front). */
    private void people(Canvas c, Pix px, MealBonus b) {
        boolean anyJoy = b.yum;
        for (float j : b.joy) if (j > 0) anyJoy = true;
        for (int d = 0; d < b.diners; d++) if (b.who[d] != MealBonus.BOY) person(c, px, b, d, anyJoy);
        for (int d = 0; d < b.diners; d++) if (b.who[d] == MealBonus.BOY) person(c, px, b, d, anyJoy);
    }

    private void person(Canvas c, Pix px, MealBonus b, int d, boolean anyJoy) {
        float h = b.seatH[d], k = h / 104f, feet = MealBonus.FEET_Y;
        boolean chew = b.chewing(d), refuse = b.noT[d] > 0;
        boolean cheer = b.joy[d] > 0 || chew || b.yum;
        float bounce = chew ? -Math.abs((float) Math.sin(b.time * 18)) * 0.8f
            : b.joy[d] > 0 || b.yum ? -Math.abs((float) Math.sin((b.yum ? b.yumT * 0.9f : b.joy[d]) * 12)) * 1.6f : 0;
        float sx = b.seatX[d] + (refuse ? (float) Math.sin(b.time * 34) * 2.4f * Math.min(1, b.noT[d] / 0.5f) : 0);
        // the chair back behind them
        int chair = b.meal == MealBonus.LUNCH ? 0xFFF08A30 : b.meal == MealBonus.DINNER ? D_WOOD : 0xFF3D7BE0;
        int chairSh = b.meal == MealBonus.LUNCH ? 0xFFC8661A : b.meal == MealBonus.DINNER ? D_WOOD_SH : 0xFF2A5AB0;
        px.roundBox(c, b.seatX[d] - 27 * k, feet - 76 * k, 54 * k, 48 * k, 8 * k, chair);
        px.rect(c, b.seatX[d] - 23 * k, feet - 72 * k, 6 * k, 40 * k, chairSh);
        px.rect(c, b.seatX[d] + 17 * k, feet - 72 * k, 6 * k, 40 * k, chairSh);
        float sway = (float) Math.sin(b.time * 3 + d) * 0.04f;
        if (b.who[d] == MealBonus.BOY) {
            boy(c, px, b, d, sx, bounce, cheer, sway);
        } else {
            float wave = (float) Math.sin(b.time * 14) * 0.2f;
            pose.legL = pose.legR = 0;
            pose.reachL = pose.reachR = null;
            pose.armL = cheer || anyJoy && d % 2 == 0 ? 2.3f + wave : 0.3f + sway;
            pose.armR = cheer || anyJoy && d % 2 == 0 ? 2.3f - wave : 0.3f - sway;
            FamilyArt.figure(c, px, b.who[d], sx, feet + bounce, h, pose, b.time + d);
        }
        float r = 0.2f * h, hy = feet - h + r + bounce;
        if (chew) { // the cheeks puff a little while they chew
            float puff = r * 0.2f + (float) Math.abs(Math.sin(b.time * 7 + d)) * 0.8f;
            px.ball(c, sx - r * 0.7f, hy + r * 0.45f, puff, BoyArt.SKIN);
            px.ball(c, sx + r * 0.7f, hy + r * 0.45f, puff, BoyArt.SKIN);
            float t = (b.time * 5) % 1f;
            for (int s = -1; s <= 1; s += 2) px.rect(c, sx + s * (8 + t * 8), b.mouthY(d) + 6 + t * 7, 2, 2, 0xFFE0A050);
        }
        if (refuse) { // a polite "no": two small swish lines by the head
            float t = 1 - b.noT[d] / 0.9f;
            px.line(c, sx + r + 4, hy - 2 + t * 2, sx + r + 9, hy - 5 + t * 2, 1.5f, 0xFFFFFFFF);
            px.line(c, sx + r + 4, hy + 3 + t * 2, sx + r + 9, hy + 6 + t * 2, 1.5f, 0xFFFFFFFF);
        }
    }

    private void boy(Canvas c, Pix px, MealBonus b, int d, float sx, float bounce, boolean cheer, float sway) {
        boolean chew = b.chewing(d), open = b.mouthOpen(d) && !chew;
        look.outfit = b.meal == MealBonus.BREAKFAST ? BoyArt.OUT_PAJAMA : BoyArt.OUT_JERSEY;
        look.pajama = 0;
        look.backpack = b.meal == MealBonus.LUNCH; // the school cafeteria: the backpack stays on
        look.hair = b.meal == MealBonus.BREAKFAST ? BoyArt.HAIR_MESSY : BoyArt.HAIR_COMBED;
        look.legL = look.legR = 0;
        look.reachL = look.reachR = null;
        look.armL = cheer ? 2.3f + (float) Math.sin(b.time * 14) * 0.2f : 0.35f + sway;
        look.armR = cheer ? 2.3f - (float) Math.sin(b.time * 14) * 0.2f : 0.35f - sway;
        look.lookX = 0;
        look.lookY = 0.3f;
        if (b.noT[d] > 0) {
            look.mouth = BoyArt.MOUTH_OH;
            look.eyes = BoyArt.EYES_CLOSED;
            look.lookX = (float) Math.sin(b.time * 30);
        } else if (chew) {
            look.mouth = ((int) (b.time * 7)) % 2 == 0 ? BoyArt.MOUTH_SMILE : BoyArt.MOUTH_OPEN;
            look.eyes = BoyArt.EYES_HAPPY;
        } else if (open) {
            look.mouth = BoyArt.MOUTH_YAWN;
            look.eyes = BoyArt.EYES_AUTO;
        } else if (b.joy[d] > 0 || b.yum) {
            look.mouth = BoyArt.MOUTH_GIGGLE;
            look.eyes = BoyArt.EYES_HAPPY;
        } else {
            look.mouth = BoyArt.MOUTH_SMILE;
            look.eyes = BoyArt.EYES_AUTO;
        }
        if (b.held >= 0 && b.noT[d] <= 0) {
            look.lookX = Math.max(-1, Math.min(1, (b.x[b.held] - sx) / 40f));
            look.lookY = Math.max(-1, Math.min(1, (b.y[b.held] - b.mouthY(d)) / 40f));
        }
        BoyArt.figure(c, px, sx, MealBonus.FEET_Y + bounce, b.seatH[d], look, b.time);
    }

    // ------------------------------------------------------------------------------------------------ the thought bubbles

    private static final int BUBBLE = 0xFF3A2B6A, BUBBLE_DESSERT = 0xFF8A2F6A, BUBBLE_EATEN = 0xFF2E6A48, PAPER = 0xFFFFF4D8;
    private static final int SIDE_PIC = 20;

    /** Width of a bubble with the picture beside the three words: used to decide when the bubbles must be compact. */
    private static float fullWidth(int food) {
        int tw = Math.max(Pix.textWidth(MealBonus.NAME[food], 1), Math.max(Pix.textWidth(MealBonus.EN[food], 1), Pix.textWidth(MealBonus.ES[food], 1)));
        return SIDE_PIC + 4 + tw + 6;
    }

    /** True when the people sit too close for the big bubbles: they show the picture and the Portuguese word only. */
    private static boolean compact(MealBonus b) {
        if (b.diners < 2) return false;
        float sp = b.seatX[1] - b.seatX[0] + 4;
        for (int d = 0; d < b.diners; d++) {
            if (fullWidth(b.want[d]) > sp || fullWidth(b.wantDessert[d]) > sp) return true;
        }
        return false;
    }

    private void bubbles(Canvas c, Pix px, MealBonus b) {
        if (b.yum) return;
        boolean small = compact(b);
        for (int d = 0; d < b.diners; d++) {
            boolean eatenCard = b.fed[d] && d == b.lastFed && b.nameT > 0 && b.lastFood >= 0;
            if (!eatenCard && b.fed[d]) continue;
            int f = eatenCard ? b.lastFood : b.wantOf(d);
            int color = eatenCard ? BUBBLE_EATEN : b.dessertRound() ? BUBBLE_DESSERT : BUBBLE;
            float wob = b.noT[d] > 0 ? (float) Math.sin(b.time * 34) * 2 : 0;
            bubble(c, px, b, d, f, color, small, wob);
        }
        if (small && b.held >= 0) { // the three words of the food in the child's hand
            int f = b.food[b.held];
            String line = MealBonus.EN[f] + " - " + MealBonus.ES[f];
            float bw = Math.max(Pix.textWidth(MealBonus.NAME[f], 1), Pix.textWidth(line, 1)) + 12;
            px.roundBox(c, b.cx - bw / 2, 26, bw, 19, 4, BUBBLE);
            px.text(c, MealBonus.NAME[f], b.cx, 29, 1, 0xFFFFFFFF);
            px.text(c, line, b.cx, 37, 1, 0xFFFFE070);
        }
    }

    /** One thought bubble over a person: the picture of the food, then its name in Portuguese, English and Spanish. */
    private void bubble(Canvas c, Pix px, MealBonus b, int d, int f, int color, boolean small, float wob) {
        float sx = b.seatX[d], headTop = MealBonus.FEET_Y - b.seatH[d];
        float bob = (float) Math.sin(b.time * 3 + d * 1.7f) * 1.2f;
        String pt = MealBonus.NAME[f], en = MealBonus.EN[f], es = MealBonus.ES[f];
        float bw, bh;
        if (small) {
            bw = Math.max(Pix.textWidth(pt, 1), 24) + 8;
            bh = 33;
        } else {
            bw = fullWidth(f);
            bh = 31;
        }
        float left = Math.max(2, Math.min(b.viewW - bw - 2, sx - bw / 2)) + wob;
        float top = Math.max(26, headTop - 9 - bh) + bob;
        // the little dots that lead to the head
        float tx = sx + (left + bw / 2 - sx) * 0.3f;
        px.ball(c, tx, top + bh + 3.5f, 1.6f, color);
        px.ball(c, sx, top + bh + 7.5f, 1.1f, color);
        px.roundBox(c, left, top, bw, bh, 7, color);
        px.rect(c, left + 5, top + 2, bw - 10, 1, 0x33FFFFFF); // a soft light on the top edge
        if (small) {
            px.ball(c, left + bw / 2, top + 13, 10.5f, PAPER);
            FoodArt.draw(c, px, f, left + bw / 2, top + 13, 0.74f, b.time);
            px.text(c, pt, left + bw / 2, top + 25, 1, 0xFFFFFFFF);
        } else {
            px.ball(c, left + 3 + 10, top + bh / 2, 10, PAPER);
            FoodArt.draw(c, px, f, left + 3 + 10, top + bh / 2, 0.7f, b.time);
            float textX = left + SIDE_PIC + 4 + (bw - SIDE_PIC - 4 - 3) / 2;
            px.text(c, pt, textX, top + 3, 1, 0xFFFFFFFF);
            px.text(c, en, textX, top + 12, 1, 0xFFFFE070);
            px.text(c, es, textX, top + 21, 1, 0xFF9EF0FF);
        }
    }

    /** A heart and a coin pop up over the person who has just swallowed. */
    private static void rewards(Canvas c, Pix px, MealBonus b) {
        for (int d = 0; d < b.diners; d++) {
            if (b.joy[d] <= 0) continue;
            float t = 1 - b.joy[d] / 1.1f;
            float sx = b.seatX[d], y = b.mouthY(d) - 8 - t * 24;
            px.sprite(c, px.heart, sx - 14 - px.heart.getWidth() / 2f, y, 1);
            px.sprite(c, px.coin, sx + 8 - px.coin.getWidth() / 2f, y - 5 + (float) Math.sin(t * 9) * 1.5f, 1);
            px.sparkle(c, sx, b.mouthY(d) - 6, t);
        }
    }

    // ------------------------------------------------------------------------------------------------ the tables

    /** Breakfast: a red and white checked cloth. */
    private static void tableBreakfast(Canvas c, Pix px, MealBonus b) {
        int w = b.viewW;
        float y = MealBonus.TABLE_Y;
        px.rect(c, 0, y - 1, w, 1, OUTLINE);
        px.rect(c, 0, y, w, Game.H - y, 0xFFFFF6EA);
        for (float yy = y; yy < Game.H; yy += 8) {
            for (float x = (((int) ((yy - y) / 8)) % 2) * 8; x < w; x += 16) px.rect(c, x, yy, 8, Math.min(8, Game.H - yy), 0xFFF4A09A);
        }
        px.rect(c, 0, y, w, 2, 0xFFD9706A);
    }

    /** Lunch: a blue cafeteria table with a big gray tray in compartments. */
    private static void tableLunch(Canvas c, Pix px, MealBonus b) {
        int w = b.viewW;
        float y = MealBonus.TABLE_Y;
        px.rect(c, 0, y - 1, w, 1, OUTLINE);
        px.rect(c, 0, y, w, Game.H - y, 0xFF6EA8E0);
        px.rect(c, 0, y, w, 4, 0xFF4A86C4);
        px.roundBox(c, 4, y + 5, w - 8, Game.H - y - 7, 7, 0xFFD6DAE4);
        px.roundBox(c, 8, y + 9, w - 16, Game.H - y - 15, 5, 0xFFB8BFCE);
        px.rect(c, 10, y + 11, w - 20, 1, 0xFFE8ECF4);
    }

    /** Dinner: a wooden table with a cream place mat, warm in the lamp light. */
    private static void tableDinner(Canvas c, Pix px, MealBonus b) {
        int w = b.viewW;
        float y = MealBonus.TABLE_Y;
        px.rect(c, 0, y - 1, w, 1, OUTLINE);
        px.rect(c, 0, y, w, Game.H - y, D_WOOD);
        px.rect(c, 0, y, w, 4, 0xFFC48850);
        px.rect(c, 0, y + 4, w, 1, D_WOOD_SH);
        px.roundBox(c, 6, y + 8, w - 12, Game.H - y - 10, 6, 0xFFFFE9C8);
        for (float x = 14; x < w - 14; x += 18) px.rect(c, x, y + 11, 8, 1, 0xFFF0CC90);
    }
    /** A plate under every food of the table (it stays there empty when the food is eaten). */
    private static void plates(Canvas c, Pix px, MealBonus b) {
        boolean dinner = b.meal == MealBonus.DINNER;
        int rim = dinner ? 0xFF5A78C8 : 0xFFFFFFFF, mid = dinner ? 0xFFEAF0FF : 0xFFF4F8FC, in = dinner ? 0xFFC6D4F4 : 0xFFDCE6F0;
        for (int i = 0; i < b.n; i++) {
            float x = b.homeX[i], y = b.homeY[i] + 9;
            px.oval(c, x + 1, y + 2, 18, 8.5f, 0x30000000);
            px.oval(c, x, y, 18, 8.5f, OUTLINE);
            px.oval(c, x, y, 17, 7.6f, rim);
            px.oval(c, x, y, 14.5f, 6.2f, mid);
            px.oval(c, x, y + 0.6f, 11.5f, 4.6f, in);
        }
    }

    // ------------------------------------------------------------------------------------------------ the foods

    private static void foods(Canvas c, Pix px, MealBonus b) {
        for (int d = 0; d < b.diners; d++) {
            if (!b.chewing(d)) continue; // the food slides into the mouth and gets smaller
            float in = (MealBonus.CHEW_TIME - b.chewT[d]) / 0.3f;
            if (in < 1) FoodArt.draw(c, px, b.chewFood[d], b.seatX[d], b.mouthY(d) + 2, 1.0f * (1 - in), b.time);
        }
        for (int i = 0; i < b.n; i++) {
            if (b.eaten[i] || i == b.held) continue;
            float sx = b.x[i] + (b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0);
            FoodArt.draw(c, px, b.food[i], sx, b.y[i], 1.12f, b.time + i);
        }
        if (b.held >= 0) {
            px.oval(c, b.x[b.held], b.y[b.held] + 14, 11, 3.5f, 0x35000000);
            FoodArt.draw(c, px, b.food[b.held], b.x[b.held], b.y[b.held] - 5, 1.6f, b.time);
        }
    }

    /** SOBREMESA when the dessert comes, HUMMM! after the last bite. */
    private static void banners(Canvas c, Pix px, MealBonus b) {
        if (b.yum) {
            float pulse = 1 + (float) Math.sin(b.yumT * 10) * 0.05f;
            float bw = Pix.textWidth("HUMMM!", 3) + 18;
            px.roundBox(c, b.cx - bw / 2, 28, bw, 29, 8, BUBBLE_DESSERT);
            px.text(c, "HUMMM!", b.cx, 35 - (pulse - 1) * 30, 3, 0xFFFFE070);
            px.sparkle(c, b.cx - bw / 2 - 6, 42, (b.yumT * 1.2f) % 1f);
            px.sparkle(c, b.cx + bw / 2 + 6, 42, (b.yumT * 1.2f + 0.5f) % 1f);
            return;
        }
        if (b.introT > 0) {
            String s = "SOBREMESA!";
            float bw = Pix.textWidth(s, 2) + 16;
            px.roundBox(c, b.cx - bw / 2, 28, bw, 21, 7, BUBBLE_DESSERT);
            px.text(c, s, b.cx, 33, 2, 0xFFFFE070);
        }
    }

    /** The hint: a hand carries the food of the first hungry person to them. */
    private static void hint(Canvas c, Pix px, MealBonus b) {
        if (!b.showHint() || b.yum) return;
        float wig = (float) Math.sin(b.time * 8) * 3;
        int d = b.nextDiner(), i = d < 0 ? -1 : b.itemFor(d);
        if (d < 0 || i < 0) return;
        if (b.held >= 0) {
            int w = -1;
            for (int k = 0; k < b.diners; k++) if (!b.fed[k] && b.wantOf(k) == b.food[b.held]) w = k;
            if (w >= 0) px.hand(c, b.seatX[w] + wig, b.mouthY(w) + 4);
            return;
        }
        float t = (b.time * 0.8f) % 1f, e = t * t * (3 - 2 * t);
        float tx = b.seatX[d], ty = b.mouthY(d) + 4;
        px.hand(c, b.homeX[i] + (tx - b.homeX[i]) * e, b.homeY[i] - 2 + (ty - b.homeY[i] + 2) * e);
    }
}
