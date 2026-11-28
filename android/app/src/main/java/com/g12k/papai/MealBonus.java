package com.g12k.papai;

/**
 * A meal with three variants, each its own scene and menu: breakfast (kitchen in the morning sun), lunch (school
 * cafeteria with a tray) and dinner (home at night, family lamp on). The boy sits big at the table. Drag each healthy
 * food to him: anywhere on his face or chest feeds him, he opens wide, chews, smiles, and the food name is spoken in
 * Portuguese and shown with English and Spanish. A treat (candy, soda...) makes him shake his head and goes back. At
 * dinner a small dessert waits until every healthy food is eaten and is the last bite.
 * Rules only, no Android classes: the drawing lives in MealBonusView.
 */
final class MealBonus extends Bonus {
    static final int BREAKFAST = 0, LUNCH = 1, DINNER = 2;
    static final float CHEW_TIME = 0.9f;           // seconds he chews one food
    static final float ITEM = 24;
    static final float FEET_Y = 168, FIG_H = 104;  // the boy (see BoyArt.figure): the table hides his legs
    static final float TABLE_Y = 128;              // the top of the table, in front of him
    static final float MOUTH_Y = FEET_Y - FIG_H + 0.2f * FIG_H * 1.52f; // the middle of his mouth: head center plus 0.52 radius
    static final float MOUTH_NEAR = 44;            // a food this close to his mouth makes him open it
    static final float FACE_HALF_W = 36, FACE_TOP = 58, FACE_BOTTOM = MOUTH_Y + 26; // a drop anywhere on his face and chest is fed to him

    static final int DESSERT = 13, TREAT_FIRST = 14;
    // 0..12 healthy, 13 dessert, 14..16 treats
    static final String[] NAME = {"LEITE", "PÃO", "BANANA", "CEREAL", "SUCO",
        "ARROZ", "FEIJÃO", "FRANGO", "SALADA",
        "SOPA", "MACARRÃO", "LEGUMES", "ÁGUA",
        "BOLINHO", "DOCE", "REFRIGERANTE", "PIRULITO"};
    static final String[] EN = {"MILK", "BREAD", "BANANA", "CEREAL", "JUICE",
        "RICE", "BEANS", "CHICKEN", "SALAD",
        "SOUP", "PASTA", "VEGETABLES", "WATER",
        "CUPCAKE", "CANDY", "SODA", "LOLLIPOP"};
    static final String[] ES = {"LECHE", "PAN", "PLÁTANO", "CEREAL", "JUGO",
        "ARROZ", "FRIJOLES", "POLLO", "ENSALADA",
        "SOPA", "PASTA", "VERDURAS", "AGUA",
        "MAGDALENA", "CARAMELO", "REFRESCO", "PIRULETA"};
    /** The healthy foods of each meal. */
    static final int[][] MEAL_FOODS = {
        {0, 1, 2, 3, 4},
        {5, 6, 7, 8, 4},
        {9, 10, 11, 12}};
    /** The treats offered to trick him: he never eats them. */
    static final int[][] MEAL_TREATS = {{14, 15}, {16, 15}, {14}};
    static final String[] MEAL_TITLE = {"CAFÉ DA MANHÃ", "ALMOÇO", "JANTAR"};

    final int meal, need, n, healthy;
    final float cx = viewW / 2f;
    final int[] food;
    final float[] x, y, homeX, homeY, shake;
    final boolean[] eaten;
    int held = -1, eatenCount, chewFood = -1, nameFood = -1;
    float nameT, offX, offY, chewT, noT, joy;

    /** The breakfast (the morning routine screen). */
    MealBonus(Game game, long seed) {
        this(game, seed, BREAKFAST);
    }

    MealBonus(Game game, long seed, int meal) {
        super(game, seed);
        this.meal = meal;
        int[] list = MEAL_FOODS[meal];
        healthy = list.length;
        boolean dessert = meal == DINNER;
        need = healthy + (dessert ? 1 : 0);
        int[] treats = MEAL_TREATS[meal];
        n = need + treats.length;
        food = new int[n];
        int k = 0;
        for (int f : list) food[k++] = f;
        if (dessert) food[k++] = DESSERT;
        for (int t : treats) food[k++] = t;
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
        eaten = new boolean[n];
        int perRow = (n + 1) / 2;
        float sp = Math.min(84, (viewW - 24) / (float) perRow);
        for (int i = 0; i < n; i++) {
            int row = i / perRow, col = i % perRow;
            int inRow = row == 0 ? perRow : n - perRow;
            homeX[i] = cx + (col - (inRow - 1) / 2f) * sp + rnd.nextInt(5) - 2;
            homeY[i] = (row == 0 ? 143 : 166) + rnd.nextInt(3) - 1;
            x[i] = homeX[i];
            y[i] = homeY[i];
        }
    }

    @Override
    String title() {
        return MEAL_TITLE[meal];
    }

    /** A treat that tricks him: never eaten. */
    boolean isTreat(int i) {
        return food[i] >= TREAT_FIRST;
    }

    /** The dinner dessert: eaten last, after every healthy food. */
    boolean isDessert(int i) {
        return food[i] == DESSERT;
    }

    /** Healthy foods still on the table. */
    int healthyLeft() {
        int left = 0;
        for (int i = 0; i < n; i++) if (!eaten[i] && !isTreat(i) && !isDessert(i)) left++;
        return left;
    }

    /** He takes this food: healthy ones always, the dessert only when the healthy foods are gone, treats never. */
    boolean accepts(int i) {
        if (isTreat(i)) return false;
        return !isDessert(i) || healthyLeft() == 0;
    }

    /** Food swallowed so far: it only reaches 1 when the last food is swallowed. */
    @Override
    float progress() {
        if (eatenCount >= need) return 1f;
        return Math.min(0.99f, eatenCount / (float) need);
    }

    boolean chewing() {
        return chewT > 0;
    }

    /** True when the held food is close enough to his mouth that he opens it. */
    boolean mouthOpen() {
        return held >= 0 && (nearMouth(x[held], y[held], MOUTH_NEAR) || onFace(x[held], y[held]));
    }

    /** The whole face and chest area counts as his mouth: a loose drop is forgiven. */
    boolean onFace(float px, float py) {
        return Math.abs(px - cx) <= FACE_HALF_W && py >= FACE_TOP && py <= FACE_BOTTOM;
    }

    boolean nearMouth(float px, float py, float r) {
        return Math.hypot(px - cx, py - MOUTH_Y) <= r;
    }

    int itemAt(float px, float py) {
        for (int i = n - 1; i >= 0; i--) {
            if (eaten[i]) continue;
            if (Math.abs(px - x[i]) <= ITEM / 2 + 3 && Math.abs(py - y[i]) <= ITEM / 2 + 3) return i;
        }
        return -1;
    }

    /** The next food he wants: a healthy one, or the dessert once they are all gone. -1 when nothing is left. */
    int firstRight() {
        for (int i = 0; i < n; i++) if (!eaten[i] && accepts(i)) return i;
        return -1;
    }

    /** He takes a food in his mouth and chews it: it is swallowed when the chewing ends. */
    private void eat(int i, boolean byChild) {
        eaten[i] = true;
        chewFood = food[i];
        chewT = CHEW_TIME;
        nameFood = food[i];
        nameT = 1.6f;
        sound(Game.S_FRUIT);
        say("pt", NAME[food[i]]);
        if (byChild) progressed();
    }

    @Override
    void onDown(float px, float py) {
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
        if (onFace(x[i], y[i]) && !chewing()) {
            if (accepts(i)) {
                eat(i, true);
                return;
            }
            shake[i] = 0.5f; // a treat, or the dessert too early: he shakes his head and it waits
            noT = 0.8f;
            sound(Game.S_BOING);
        }
        x[i] = homeX[i];
        y[i] = homeY[i];
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must feed him, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp || chewing()) return;
        int i = firstRight();
        if (i >= 0) eat(i, false);
    }

    @Override
    void tick(float dt) {
        nameT = Math.max(0, nameT - dt);
        noT = Math.max(0, noT - dt);
        joy = Math.max(0, joy - dt);
        if (chewT > 0) {
            chewT -= dt;
            if (chewT <= 0) {
                chewT = 0;
                chewFood = -1;
                eatenCount++;
                joy = 0.7f;
                sound(Game.S_COIN);
            }
        }
        for (int i = 0; i < n; i++) shake[i] = Math.max(0, shake[i] - dt);
    }
}
