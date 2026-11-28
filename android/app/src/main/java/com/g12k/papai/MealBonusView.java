package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the three meal scenes: the kitchen in the morning sun (breakfast), the school cafeteria with a tray (lunch) and
 * home at night with the family lamp on (dinner). The boy sits big at the table (he opens his mouth for the food in
 * the child's hand, chews it and smiles), the companion sits with him, and the name of the food shows in Portuguese,
 * English and Spanish while he eats.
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
        label(c, px, b);
        if (b.meal == MealBonus.DINNER) lampLight(c, px, b);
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
            drawFood(c, px, menu[i], 6 + bw * (0.27f + 0.46f * (i % 2)), 45 + (i / 2) * 18, 0.7f);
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

    /** The chair, the family sitting with him and the boy. */
    private void people(Canvas c, Pix px, MealBonus b) {
        float cx = b.cx;
        boolean cheer = b.joy > 0 || b.chewing();
        float h = 92, feet = 164;
        if (b.meal == MealBonus.DINNER) { // the whole family around the table
            int[] who = {Game.C_MAMAE, Game.C_PAPAI, Game.C_VOVO_A, Game.C_TIA};
            int shown = 0;
            for (int i = 0; i < who.length && shown < (b.viewW >= 320 ? 2 : 1); i++) {
                int p = who[i];
                if (p == b.game.companion || (b.game.companion == Game.C_TRIO && (p == Game.C_PEDRO || p == Game.C_BIA))) continue;
                sit(c, px, p, cx - 74 - shown * 50, feet - shown * 2, 84 - shown * 6, cheer, b.time + shown);
                shown++;
            }
        }
        int comp = b.game.companion;
        if (comp == Game.C_TRIO) {
            sit(c, px, Game.C_PEDRO, cx + 62, feet, h * 0.95f, cheer, b.time);
            sit(c, px, Game.C_BIA, Math.min(b.viewW - 18, cx + 94), feet, h * 0.9f, cheer, b.time + 1);
        } else {
            sit(c, px, comp, Math.min(b.viewW - 26, cx + 72), feet, h, cheer, b.time);
        }
        boy(c, px, b);
    }

    /** Someone sitting at the table: the table hides the legs, the arms cheer when the boy eats. */
    private void sit(Canvas c, Pix px, int who, float x, float feet, float h, boolean cheer, float time) {
        float sway = (float) Math.sin(time * 3 + x) * 0.05f;
        pose.legL = pose.legR = 0;
        pose.reachL = pose.reachR = null;
        pose.armL = cheer ? 2.3f + (float) Math.sin(time * 14) * 0.2f : 0.3f + sway;
        pose.armR = cheer ? 2.3f - (float) Math.sin(time * 14) * 0.2f : 0.3f - sway;
        FamilyArt.figure(c, px, who, x, feet, h, pose, time);
    }

    private void boy(Canvas c, Pix px, MealBonus b) {
        float cx = b.cx, feet = MealBonus.FEET_Y, h = MealBonus.FIG_H;
        boolean chew = b.chewing();
        boolean open = b.mouthOpen() && !chew;
        float bounce = chew ? -Math.abs((float) Math.sin(b.time * 18)) * 0.8f : b.joy > 0 ? -Math.abs((float) Math.sin(b.joy * 12)) * 1.5f : 0;
        look.outfit = b.meal == MealBonus.BREAKFAST ? BoyArt.OUT_PAJAMA : BoyArt.OUT_JERSEY;
        look.pajama = 0;
        look.hair = b.meal == MealBonus.BREAKFAST ? BoyArt.HAIR_MESSY : BoyArt.HAIR_COMBED;
        look.legL = look.legR = 0;
        look.reachL = look.reachR = null;
        float sway = (float) Math.sin(b.time * 3) * 0.04f;
        look.armL = 0.35f + sway;
        look.armR = 0.35f - sway;
        look.lookX = 0;
        look.lookY = 0.3f;
        if (b.noT > 0) {
            // a treat: he shakes his head
            look.mouth = BoyArt.MOUTH_OH;
            look.eyes = BoyArt.EYES_CLOSED;
            look.lookX = (float) Math.sin(b.time * 30);
        } else if (chew) {
            look.mouth = ((int) (b.time * 7)) % 2 == 0 ? BoyArt.MOUTH_SMILE : BoyArt.MOUTH_OPEN;
            look.eyes = BoyArt.EYES_HAPPY;
        } else if (open) {
            look.mouth = BoyArt.MOUTH_YAWN;
            look.eyes = BoyArt.EYES_AUTO;
        } else if (b.joy > 0) {
            look.mouth = BoyArt.MOUTH_GIGGLE;
            look.eyes = BoyArt.EYES_HAPPY;
        } else {
            look.mouth = BoyArt.MOUTH_SMILE;
            look.eyes = BoyArt.EYES_AUTO;
        }
        if (b.held >= 0) {
            look.lookX = Math.max(-1, Math.min(1, (b.x[b.held] - cx) / 40f));
            look.lookY = Math.max(-1, Math.min(1, (b.y[b.held] - MealBonus.MOUTH_Y) / 40f));
            look.reachR = new float[]{b.x[b.held] + (b.x[b.held] < cx ? 4 : -4), b.y[b.held] + 2};
        }
        // the chair back behind him
        int chair = b.meal == MealBonus.LUNCH ? 0xFFF08A30 : b.meal == MealBonus.DINNER ? D_WOOD : 0xFF3D7BE0;
        int chairSh = b.meal == MealBonus.LUNCH ? 0xFFC8661A : b.meal == MealBonus.DINNER ? D_WOOD_SH : 0xFF2A5AB0;
        px.roundBox(c, cx - 27, 92, 54, 48, 8, chair);
        px.rect(c, cx - 23, 96, 6, 40, chairSh);
        px.rect(c, cx + 17, 96, 6, 40, chairSh);
        BoyArt.figure(c, px, cx, feet + bounce, h, look, b.time);
        if (chew) { // the cheeks puff a little while he chews
            float r = 0.2f * h, hy = feet - h + r + bounce;
            float puff = r * 0.2f + (float) Math.abs(Math.sin(b.time * 7)) * 0.8f;
            px.ball(c, cx - r * 0.7f, hy + r * 0.45f, puff, BoyArt.SKIN);
            px.ball(c, cx + r * 0.7f, hy + r * 0.45f, puff, BoyArt.SKIN);
        }
        if (b.joy > 0) {
            px.sparkle(c, cx - 28, MealBonus.MOUTH_Y - 14, 1 - b.joy / 0.7f);
            px.sparkle(c, cx + 28, MealBonus.MOUTH_Y - 18, (1 - b.joy / 0.7f + 0.4f) % 1f);
        }
        if (chew) crumbs(c, px, b);
    }

    /** A few crumbs fly out while he chews. */
    private static void crumbs(Canvas c, Pix px, MealBonus b) {
        float t = (b.time * 5) % 1f;
        for (int k = -1; k <= 1; k += 2) {
            px.rect(c, b.cx + k * (8 + t * 8), MealBonus.MOUTH_Y + 6 + t * 7, 2, 2, 0xFFE0A050);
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

    /** A plate under each place of the table (it stays there empty when the food is eaten). Not at lunch: the tray is the plate. */
    private static void plates(Canvas c, Pix px, MealBonus b) {
        if (b.meal == MealBonus.LUNCH) return;
        int rim = b.meal == MealBonus.DINNER ? 0xFF5A78C8 : 0xFFFFFFFF, in = b.meal == MealBonus.DINNER ? 0xFF8AA4E8 : 0xFFEAF2FA;
        for (int i = 0; i < b.n; i++) {
            px.oval(c, b.homeX[i], b.homeY[i] + 4, 15, 8, OUTLINE);
            px.oval(c, b.homeX[i], b.homeY[i] + 4, 14, 7, rim);
            px.oval(c, b.homeX[i], b.homeY[i] + 4, 10, 4.5f, in);
        }
    }

    // ------------------------------------------------------------------------------------------------ the foods

    private static void foods(Canvas c, Pix px, MealBonus b) {
        if (b.chewing()) { // the food slides into his mouth and gets smaller
            float in = (MealBonus.CHEW_TIME - b.chewT) / 0.3f;
            if (in < 1) drawFood(c, px, b.chewFood, b.cx, MealBonus.MOUTH_Y + 2, 1.1f * (1 - in));
        }
        // the dessert waits, with a shine, until the healthy foods are gone
        for (int i = 0; i < b.n; i++) {
            if (b.eaten[i] || i == b.held) continue;
            float sx = b.x[i] + (b.shake[i] > 0 ? (float) Math.sin(b.shake[i] * 50) * 3 : 0);
            drawFood(c, px, b.food[i], sx, b.y[i], 1.0f);
            if (b.isDessert(i) && b.accepts(i)) px.sparkle(c, sx, b.y[i] - 4, (b.time * 1.3f) % 1f);
        }
        if (b.held >= 0) drawFood(c, px, b.food[b.held], b.x[b.held], b.y[b.held] - 3, 1.4f);
    }

    /** The name of the food he eats: Portuguese big, English and Spanish under it. */
    private static void label(Canvas c, Pix px, MealBonus b) {
        if (b.nameT <= 0 || b.nameFood < 0) return;
        String pt = MealBonus.NAME[b.nameFood];
        String other = MealBonus.EN[b.nameFood] + " - " + MealBonus.ES[b.nameFood];
        int big = Pix.textWidth(pt, 2) <= b.viewW - 24 ? 2 : 1;
        float bw = Math.max(Pix.textWidth(pt, big), Pix.textWidth(other, 1)) + 14;
        float top = 27;
        px.roundBox(c, b.cx - bw / 2, top, bw, 29, 5, 0xFF3A2B6A);
        px.text(c, pt, b.cx, top + 3, big, 0xFFFFFFFF);
        px.text(c, other, b.cx, top + 20, 1, 0xFFFFE070);
    }

    private static void hint(Canvas c, Pix px, MealBonus b) {
        if (!b.showHint() || b.chewing()) return;
        float wig = (float) Math.sin(b.time * 8) * 4;
        if (b.held >= 0) {
            px.hand(c, b.cx + wig, MealBonus.MOUTH_Y + 6);
            return;
        }
        int i = b.firstRight();
        if (i >= 0) px.hand(c, b.x[i] + wig, b.y[i] - 4);
    }

    /** A food icon about 20 pixels big centered at cx,cy; s scales it. */
    static void drawFood(Canvas c, Pix px, int id, float cx, float cy, float s) {
        switch (id) {
            case 0: // milk carton
                px.box(c, cx - 5 * s, cy - 8 * s, 10 * s, 16 * s, 0xFFFFFFFF);
                px.rect(c, cx - 5 * s, cy - 8 * s, 10 * s, 5 * s, 0xFF3DA9F5);
                px.rect(c, cx - 2 * s, cy + 1 * s, 4 * s, 4 * s, 0xFF3DA9F5);
                break;
            case 1: // bread
                px.roundBox(c, cx - 9 * s, cy - 5 * s, 18 * s, 11 * s, 5 * s, 0xFFE0A050);
                px.rect(c, cx - 5 * s, cy - 2 * s, 3 * s, 1 * s, 0xFFB87830);
                px.rect(c, cx + 1 * s, cy - 2 * s, 3 * s, 1 * s, 0xFFB87830);
                break;
            case 2: // banana
                px.poly(c, Pix.OUTLINE, cx - 10 * s, cy - 5 * s, cx - 2 * s, cy + 5 * s, cx + 6 * s, cy + 5 * s, cx + 10 * s, cy - 4 * s,
                    cx + 12 * s, cy - 3 * s, cx + 8 * s, cy + 8 * s, cx - 3 * s, cy + 8 * s, cx - 11 * s, cy);
                px.poly(c, 0xFFFFE040, cx - 9 * s, cy - 4 * s, cx - 2 * s, cy + 4 * s, cx + 6 * s, cy + 4 * s, cx + 9 * s, cy - 3 * s,
                    cx + 10 * s, cy - 2 * s, cx + 7 * s, cy + 6 * s, cx - 3 * s, cy + 6 * s, cx - 10 * s, cy);
                break;
            case 4: // orange juice
                px.box(c, cx - 5 * s, cy - 7 * s, 10 * s, 15 * s, 0xFFFFFFFF);
                px.rect(c, cx - 5 * s, cy - 3 * s, 10 * s, 11 * s, 0xFFFF9020);
                px.line(c, cx + 2 * s, cy - 6 * s, cx + 6 * s, cy - 11 * s, Math.max(1, 2 * s), 0xFFE03030);
                break;
            case 5: // rice
                bowl(c, px, cx, cy, s, 0xFF3DA9F5);
                px.oval(c, cx, cy - 2 * s, 8 * s, 5 * s, 0xFFFFFFFF);
                px.rect(c, cx - 3 * s, cy - 3 * s, 1.5f * s, 1 * s, 0xFFD8D8D0);
                px.rect(c, cx + 2 * s, cy - 2 * s, 1.5f * s, 1 * s, 0xFFD8D8D0);
                break;
            case 6: // beans
                bowl(c, px, cx, cy, s, 0xFFE0606A);
                px.oval(c, cx, cy - 2 * s, 8 * s, 5 * s, 0xFF6B3A1F);
                px.rect(c, cx - 3 * s, cy - 3 * s, 2 * s, 1 * s, 0xFF9A5A30);
                px.rect(c, cx + 2 * s, cy - 2 * s, 2 * s, 1 * s, 0xFF9A5A30);
                break;
            case 7: // chicken drumstick
                px.rect(c, cx + 2 * s, cy + 2 * s, 8 * s, 3 * s, Pix.OUTLINE);
                px.rect(c, cx + 3 * s, cy + 3 * s, 7 * s, 1.5f * s, 0xFFFFFFFF);
                px.ball(c, cx - 2 * s, cy - 1 * s, 7 * s, 0xFFC87A30);
                px.rect(c, cx - 5 * s, cy - 4 * s, 3 * s, 2 * s, 0xFFE8A050);
                break;
            case 8: // salad
                px.oval(c, cx, cy, 11 * s, 8 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 10 * s, 7 * s, 0xFF5CC050);
                px.ball(c, cx - 4 * s, cy - 1 * s, 2.5f * s, 0xFFE03030);
                px.ball(c, cx + 4 * s, cy + 1 * s, 2 * s, 0xFFFFA020);
                break;
            case 9: // soup
                bowl(c, px, cx, cy, s, 0xFFE0606A);
                px.oval(c, cx, cy - 2 * s, 8 * s, 4 * s, 0xFFFFA020);
                px.rect(c, cx - 3 * s, cy - 9 * s, 1 * s, 4 * s, 0xFFFFFFFF);
                px.rect(c, cx + 2 * s, cy - 10 * s, 1 * s, 5 * s, 0xFFFFFFFF);
                break;
            case 10: // pasta
                px.oval(c, cx, cy, 11 * s, 8 * s, Pix.OUTLINE);
                px.oval(c, cx, cy, 10 * s, 7 * s, 0xFFFFE070);
                px.rect(c, cx - 7 * s, cy - 3 * s, 14 * s, 1 * s, 0xFFD8B040);
                px.rect(c, cx - 6 * s, cy + 1 * s, 12 * s, 1 * s, 0xFFD8B040);
                px.ball(c, cx, cy - 1 * s, 3 * s, 0xFFE03030);
                break;
            case 3: // cereal bowl with milk
                bowl(c, px, cx, cy, s, 0xFFE0606A);
                px.oval(c, cx, cy - 2 * s, 8 * s, 4.5f * s, 0xFFFFFFFF);
                px.ball(c, cx - 4 * s, cy - 3 * s, 1.8f * s, 0xFFE0A030);
                px.ball(c, cx + 1 * s, cy - 2 * s, 1.8f * s, 0xFFE0A030);
                px.ball(c, cx + 5 * s, cy - 3 * s, 1.8f * s, 0xFFE0A030);
                px.circle(c, cx - 1 * s, cy - 4 * s, 1 * s, 0xFFB87820);
                break;
            case 11: // vegetables: broccoli and carrot
                px.rect(c, cx - 7 * s, cy + 1 * s, 3 * s, 7 * s, 0xFF8FD060);
                px.ball(c, cx - 10 * s, cy - 2 * s, 4 * s, 0xFF2E8B3A);
                px.ball(c, cx - 4 * s, cy - 2 * s, 4 * s, 0xFF2E8B3A);
                px.ball(c, cx - 7 * s, cy - 5 * s, 4 * s, 0xFF3AA048);
                px.poly(c, Pix.OUTLINE, cx + 1 * s, cy - 5 * s, cx + 11 * s, cy - 3 * s, cx + 3 * s, cy + 9 * s);
                px.poly(c, 0xFFFF8A20, cx + 2 * s, cy - 4 * s, cx + 9 * s, cy - 3 * s, cx + 3.5f * s, cy + 6 * s);
                px.rect(c, cx + 8 * s, cy - 7 * s, 2 * s, 4 * s, 0xFF40A040);
                break;
            case 12: // glass of water
                px.poly(c, Pix.OUTLINE, cx - 7 * s, cy - 8 * s, cx + 7 * s, cy - 8 * s, cx + 5 * s, cy + 8 * s, cx - 5 * s, cy + 8 * s);
                px.poly(c, 0xFFE8F6FF, cx - 6 * s, cy - 7 * s, cx + 6 * s, cy - 7 * s, cx + 4 * s, cy + 7 * s, cx - 4 * s, cy + 7 * s);
                px.poly(c, 0xFF6EC6FF, cx - 5.5f * s, cy - 2 * s, cx + 5.5f * s, cy - 2 * s, cx + 4 * s, cy + 7 * s, cx - 4 * s, cy + 7 * s);
                px.rect(c, cx - 4 * s, cy - 6 * s, 1.5f * s, 6 * s, 0xAAFFFFFF);
                break;
            case 13: // cupcake
                px.poly(c, Pix.OUTLINE, cx - 8 * s, cy - 1 * s, cx + 8 * s, cy - 1 * s, cx + 6 * s, cy + 8 * s, cx - 6 * s, cy + 8 * s);
                px.poly(c, 0xFFE8A050, cx - 7 * s, cy, cx + 7 * s, cy, cx + 5 * s, cy + 7 * s, cx - 5 * s, cy + 7 * s);
                px.rect(c, cx - 3 * s, cy + 1 * s, 1 * s, 6 * s, 0xFFC87A30);
                px.rect(c, cx + 2 * s, cy + 1 * s, 1 * s, 6 * s, 0xFFC87A30);
                px.ball(c, cx, cy - 3 * s, 8 * s, 0xFFFF9AC0);
                px.ball(c, cx, cy - 8 * s, 4 * s, 0xFFFFC0DC);
                px.ball(c, cx, cy - 12 * s, 2 * s, 0xFFE03030);
                break;
            case 14: // candy
                px.poly(c, Pix.OUTLINE, cx - 11 * s, cy - 5 * s, cx - 4 * s, cy, cx - 11 * s, cy + 5 * s);
                px.poly(c, Pix.OUTLINE, cx + 11 * s, cy - 5 * s, cx + 4 * s, cy, cx + 11 * s, cy + 5 * s);
                px.poly(c, 0xFFFF5FA0, cx - 10 * s, cy - 4 * s, cx - 4 * s, cy, cx - 10 * s, cy + 4 * s);
                px.poly(c, 0xFFFF5FA0, cx + 10 * s, cy - 4 * s, cx + 4 * s, cy, cx + 10 * s, cy + 4 * s);
                px.ball(c, cx, cy, 6 * s, 0xFFFF8AC0);
                px.rect(c, cx - 3 * s, cy - 1 * s, 6 * s, 1.5f * s, 0xFFFFFFFF);
                break;
            case 15: // soda can
                px.box(c, cx - 5 * s, cy - 8 * s, 10 * s, 16 * s, 0xFFD03030);
                px.rect(c, cx - 5 * s, cy - 8 * s, 10 * s, 2 * s, 0xFFC0C0C8);
                px.rect(c, cx - 5 * s, cy - 1 * s, 10 * s, 3 * s, 0xFFFFFFFF);
                break;
            default: // lollipop
                px.rect(c, cx - 1 * s, cy, 2 * s, 11 * s, 0xFFFFFFFF);
                px.ball(c, cx, cy - 3 * s, 7 * s, 0xFFA060E0);
                px.circle(c, cx, cy - 3 * s, 4 * s, 0xFFFFD040);
                px.circle(c, cx, cy - 3 * s, 1.5f * s, 0xFFFF5FA0);
        }
    }

    private static void bowl(Canvas c, Pix px, float cx, float cy, float s, int color) {
        px.roundBox(c, cx - 9 * s, cy - 1 * s, 18 * s, 9 * s, 4 * s, color);
    }
}
