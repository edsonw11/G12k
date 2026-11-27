package com.g12k.papai;

/**
 * A meal at random (breakfast, lunch or dinner): drag the healthy foods of that meal to the plate, then tap the plate
 * to eat. A treat (candy, soda) dropped on the plate just bounces back. Each food that lands on the plate is spoken aloud.
 */
final class MealBonus extends Bonus {
    static final int BREAKFAST = 0, LUNCH = 1, DINNER = 2;
    static final int BITES = 5;
    static final float PLATE_R = 26, ITEM = 24;
    static final int TREAT_FIRST = 18;

    // 0..17 healthy, 18..20 treats
    static final String[] NAME = {"LEITE", "PÃO", "BANANA", "OVO", "MAMÃO", "SUCO",
        "ARROZ", "FEIJÃO", "FRANGO", "SALADA", "CENOURA", "TOMATE",
        "SOPA", "MACARRÃO", "BRÓCOLIS", "PEIXE", "BATATA", "MAÇÃ",
        "DOCE", "REFRIGERANTE", "PIRULITO"};
    static final int[][] MEAL_FOODS = {
        {0, 1, 2, 3, 4, 5, 17},
        {6, 7, 8, 9, 10, 11, 2},
        {12, 13, 14, 15, 11, 17, 1}};
    static final String[] MEAL_TITLE = {"CAFÉ DA MANHÃ", "ALMOÇO", "JANTAR"};

    final int meal, need, n;
    final float cx = viewW / 2f, plateX, plateY = 80;
    final int[] food;
    final float[] x, y, homeX, homeY, shake;
    final boolean[] placed;
    final int[] plateSlot;
    int held = -1, placedCount, bites, nameFood = -1;
    float nameT, offX, offY, eatPulse;
    boolean eating;

    MealBonus(Game game, long seed) {
        super(game, seed);
        plateX = cx;
        meal = rnd.nextInt(3);
        need = 3 + rnd.nextInt(2);
        int treats = 1 + rnd.nextInt(2);
        int[] pool = MEAL_FOODS[meal].clone();
        for (int i = pool.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = pool[i];
            pool[i] = pool[j];
            pool[j] = t;
        }
        n = 6 + treats;
        food = new int[n];
        for (int i = 0; i < 6; i++) food[i] = pool[i];
        int t0 = rnd.nextInt(3);
        for (int i = 0; i < treats; i++) food[6 + i] = TREAT_FIRST + (t0 + i) % 3;
        for (int i = n - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = food[i];
            food[i] = food[j];
            food[j] = t;
        }
        x = new float[n];
        y = new float[n];
        homeX = new float[n];
        homeY = new float[n];
        shake = new float[n];
        placed = new boolean[n];
        plateSlot = new int[n];
        float sp = Math.min(56, (viewW - 24) / 4f);
        for (int i = 0; i < n; i++) {
            homeX[i] = cx + ((i % 4) - 1.5f) * sp + rnd.nextInt(5) - 2;
            homeY[i] = (i < 4 ? 124 : 156) + rnd.nextInt(5) - 2;
            x[i] = homeX[i];
            y[i] = homeY[i];
        }
    }

    @Override
    String title() {
        return MEAL_TITLE[meal];
    }

    boolean isTreat(int i) {
        return food[i] >= TREAT_FIRST;
    }

    @Override
    float progress() {
        if (!eating) return 0.6f * placedCount / need;
        return 0.6f + 0.4f * bites / BITES;
    }

    boolean onPlate(float px, float py) {
        return Math.hypot(px - plateX, py - plateY) <= PLATE_R + 6;
    }

    int itemAt(float px, float py) {
        for (int i = n - 1; i >= 0; i--) {
            if (placed[i]) continue;
            if (Math.abs(px - x[i]) <= ITEM / 2 + 3 && Math.abs(py - y[i]) <= ITEM / 2 + 3) return i;
        }
        return -1;
    }

    /** First healthy food still in the tray, or -1. */
    int firstRight() {
        for (int i = 0; i < n; i++) if (!placed[i] && !isTreat(i)) return i;
        return -1;
    }

    private void land(int i, boolean byChild) {
        placed[i] = true;
        plateSlot[i] = placedCount;
        placedCount++;
        x[i] = plateX;
        y[i] = plateY;
        nameFood = food[i];
        nameT = 1.2f;
        sound(Game.S_FRUIT);
        say("pt", NAME[food[i]]);
        if (byChild) progressed();
        if (placedCount >= need) eating = true;
    }

    private void bite(boolean byChild) {
        if (bites >= BITES) return;
        bites++;
        eatPulse = 0.3f;
        sound(Game.S_TALK_LO);
        if (byChild) progressed();
    }

    @Override
    void onDown(float px, float py) {
        if (eating) {
            if (onPlate(px, py)) bite(true);
            return;
        }
        held = itemAt(px, py);
        if (held >= 0) {
            offX = x[held] - px;
            offY = y[held] - py;
        }
    }

    @Override
    void onMove(float px, float py) {
        if (held < 0) return;
        x[held] = px + offX;
        y[held] = py + offY;
    }

    @Override
    void onUp(float px, float py) {
        if (held < 0) return;
        int i = held;
        held = -1;
        if (onPlate(x[i], y[i])) {
            if (isTreat(i)) {
                shake[i] = 0.5f;
                sound(Game.S_BOING);
            } else {
                land(i, true);
                return;
            }
        }
        x[i] = homeX[i];
        y[i] = homeY[i];
    }

    @Override
    void help() {
        if (!eating) {
            int i = firstRight();
            if (i >= 0) land(i, false);
        } else {
            bite(false);
        }
    }

    @Override
    void tick(float dt) {
        nameT = Math.max(0, nameT - dt);
        eatPulse = Math.max(0, eatPulse - dt);
        for (int i = 0; i < n; i++) shake[i] = Math.max(0, shake[i] - dt);
    }
}
