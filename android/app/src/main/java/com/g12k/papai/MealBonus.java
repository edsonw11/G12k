package com.g12k.papai;

/**
 * A meal with three variants, each its own scene: breakfast (kitchen in the morning sun), lunch (school cafeteria) and
 * dinner (home at night, family lamp on). Everyone at the table is fed, not only the boy: the boy, the companion (or the
 * two of them) and at dinner the family. Each person shows a thought bubble with the food they want (a picture, the word
 * in Portuguese, English and Spanish). The child drags that food to that person (anywhere on the face or chest): the
 * right person chews happily, and the voice says the word. Another person shakes the head politely and says what they
 * want. When everyone has eaten, a dessert round starts, again one wish for each person, and then "HUMMM!" ends it.
 * Rules only, no Android classes: the drawing lives in MealBonusView.
 */
final class MealBonus extends Bonus {
    static final int BREAKFAST = 0, LUNCH = 1, DINNER = 2;
    static final int FOOD_KINDS = 17;              // foods that have a name and a picture (see FoodArt)
    static final int BOY = -1;                     // the id of the boy in who[]
    static final float CHEW_TIME = 0.9f;           // seconds one person chews a food
    static final float ITEM = 30;                  // the touch size of a food on the table
    static final float FEET_Y = 172;               // the feet of the people (the table hides their legs)
    static final float TABLE_Y = 128;              // the top of the table in front of them
    static final float ROW_Y = 150;                // the foods wait on the table in one row at this height
    static final float INTRO_TIME = 1.6f;          // seconds the word SOBREMESA stays on screen

    // 0..12 meals, 13..16 desserts
    static final String[] NAME = {"LEITE", "PÃO", "BANANA", "CEREAL", "SUCO",
        "ARROZ", "FEIJÃO", "FRANGO", "SALADA",
        "SOPA", "MACARRÃO", "LEGUMES", "ÁGUA",
        "BOLINHO", "SORVETE", "MELANCIA", "BISCOITO"};
    static final String[] EN = {"MILK", "BREAD", "BANANA", "CEREAL", "JUICE",
        "RICE", "BEANS", "CHICKEN", "SALAD",
        "SOUP", "PASTA", "VEGETABLES", "WATER",
        "CUPCAKE", "ICE CREAM", "WATERMELON", "COOKIE"};
    static final String[] ES = {"LECHE", "PAN", "PLÁTANO", "CEREAL", "JUGO",
        "ARROZ", "FRIJOLES", "POLLO", "ENSALADA",
        "SOPA", "PASTA", "VERDURAS", "AGUA",
        "MAGDALENA", "HELADO", "SANDÍA", "GALLETA"};
    /** The foods of each meal the people can ask for. */
    static final int[][] MEAL_FOODS = {
        {0, 1, 2, 3, 4},
        {5, 6, 7, 8, 4},
        {9, 10, 11, 12}};
    /** The desserts of the second round: every person asks for a different one. */
    static final int[] DESSERTS = {13, 14, 15, 16};
    static final String[] MEAL_TITLE_KEY = {"bonus.meal.title_breakfast", "bonus.meal.title_lunch", "bonus.meal.title_dinner"};
    /** The family that joins the table at dinner, in the order they sit down (the companion never sits twice). */
    private static final int[] FAMILY = {Game.C_MAMAE, Game.C_PAPAI, Game.C_VOVO_A, Game.C_TIA};

    final int meal, diners, need;
    final float cx = viewW / 2f;
    final int[] who;                 // BOY or a Game.C_* for each seat, left to right
    final float[] seatX, seatH;      // where each person sits and how tall the figure is
    final float halfW;               // a drop this near a seat (sideways) is for that person
    final int[] want, wantDessert;   // the food each person asks for in each round
    final boolean[] fed;             // already took the food of this round
    final float[] chewT, noT, joy;   // chewing, shaking the head, celebrating
    final int[] chewFood;
    int round, eatenCount, lastFood = -1, lastFed = -1;
    float introT, nameT, yumT;
    boolean yum;

    // the foods on the table (they change when the dessert comes)
    int n;
    int[] food;
    float[] x, y, homeX, homeY, shake;
    boolean[] eaten;
    int held = -1;
    float offX, offY;

    /** The breakfast (the morning routine screen). */
    MealBonus(Game game, long seed) {
        this(game, seed, BREAKFAST);
    }

    MealBonus(Game game, long seed, int meal) {
        this(game, seed, meal, defaultDiners(game, meal));
    }

    /** Explicit number of people at the table, from 1 (only the boy) to 4. */
    MealBonus(Game game, long seed, int meal, int diners) {
        super(game, seed);
        this.meal = meal;
        this.diners = Math.max(1, Math.min(4, diners));
        need = this.diners * 2;
        who = seatOrder(game, this.diners);
        int d = this.diners;
        seatX = new float[d];
        seatH = new float[d];
        float sp = d == 1 ? 80 : Math.min(d == 2 ? 92 : 86, (viewW - 16) / (float) d);
        halfW = Math.max(20, Math.min(34, sp / 2));
        for (int i = 0; i < d; i++) {
            seatX[i] = cx + (i - (d - 1) / 2f) * sp;
            seatH[i] = (d <= 2 ? 100 : d == 3 ? 92 : 84) + (who[i] == BOY ? 6 : 0);
        }
        want = new int[d];
        wantDessert = new int[d];
        fed = new boolean[d];
        chewT = new float[d];
        noT = new float[d];
        joy = new float[d];
        chewFood = new int[d];
        java.util.Arrays.fill(chewFood, -1);
        for (int i = 0; i < 6; i++) rnd.nextInt(); // neighbor seeds give similar first numbers: skip them
        int[] pool = shuffled(MEAL_FOODS[meal]);
        int[] sweets = shuffled(DESSERTS);
        for (int i = 0; i < d; i++) {
            want[i] = pool[i];
            wantDessert[i] = sweets[i];
        }
        // the table: what they ask for, and one more food nobody asked for (so there is something to choose)
        int extra = pool.length > d ? 1 : 0;
        int[] list = new int[d + extra];
        for (int i = 0; i < list.length; i++) list[i] = pool[i];
        setTable(shuffled(list));
    }

    /** How many sit at the table by default: the boy and the companion(s), plus the family at dinner (4 on a wide screen, 3 on a narrow one). */
    static int defaultDiners(Game game, int meal) {
        int with = game.companion == Game.C_TRIO ? 3 : 2;
        if (meal != DINNER) return with;
        return Math.min(game.viewW >= 320 ? 4 : 3, with + 2);
    }

    /** Who sits where, left to right: the boy stays near the middle, the others sit around him (companion first, then the family). */
    private static int[] seatOrder(Game game, int diners) {
        java.util.List<Integer> others = new java.util.ArrayList<>();
        if (game.companion == Game.C_TRIO) {
            others.add(Game.C_PEDRO);
            others.add(Game.C_BIA);
        } else {
            others.add(game.companion);
        }
        for (int f : FAMILY) if (!others.contains(f)) others.add(f);
        java.util.LinkedList<Integer> seats = new java.util.LinkedList<>();
        seats.add(BOY);
        for (int i = 0; i < diners - 1; i++) {
            if (i % 2 == 0) seats.addLast(others.get(i)); else seats.addFirst(others.get(i));
        }
        int[] out = new int[diners];
        for (int i = 0; i < diners; i++) out[i] = seats.get(i);
        return out;
    }

    private int[] shuffled(int[] src) {
        int[] a = src.clone();
        for (int i = a.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        return a;
    }

    /** Puts these foods on the table in one row, each on its own plate. */
    private void setTable(int[] list) {
        n = list.length;
        food = list;
        x = new float[n];
        y = new float[n];
        homeX = new float[n];
        homeY = new float[n];
        shake = new float[n];
        eaten = new boolean[n];
        held = -1;
        float sp = Math.min(62, (viewW - 14) / (float) n);
        for (int i = 0; i < n; i++) {
            homeX[i] = cx + (i - (n - 1) / 2f) * sp;
            homeY[i] = ROW_Y;
            x[i] = homeX[i];
            y[i] = homeY[i];
        }
    }

    @Override
    String title() {
        return Lines.get(MEAL_TITLE_KEY[meal]);
    }

    /** The food this person asks for in this round. */
    int wantOf(int d) {
        return round == 0 ? want[d] : wantDessert[d];
    }

    /** The three words of the thought bubble of a person: Portuguese, English, Spanish. Null when they are not asking. */
    String[] bubbleWords(int d) {
        if (fed[d]) return null;
        int f = wantOf(d);
        return new String[]{NAME[f], EN[f], ES[f]};
    }

    boolean chewing(int d) {
        return chewT[d] > 0;
    }

    boolean anyChewing() {
        for (float t : chewT) if (t > 0) return true;
        return false;
    }

    boolean dessertRound() {
        return round == 1;
    }

    /** How many people still wait for their food in this round. */
    int hungry() {
        int k = 0;
        for (boolean f : fed) if (!f) k++;
        return k;
    }

    /** The first person who still waits, or -1. */
    int nextDiner() {
        for (int d = 0; d < diners; d++) if (!fed[d]) return d;
        return -1;
    }

    /** The table item holding the food this person asks for, or -1. */
    int itemFor(int d) {
        for (int i = 0; i < n; i++) if (!eaten[i] && food[i] == wantOf(d)) return i;
        return -1;
    }

    /** Food swallowed by everybody so far: it reaches 1 only when the last dessert is swallowed. */
    @Override
    float progress() {
        if (eatenCount >= need) return 1f;
        return Math.min(0.99f, eatenCount / (float) need);
    }

    float faceY(int d) {
        return FEET_Y - seatH[d] + seatH[d] * 0.2f;
    }

    /** The middle of the mouth of a person: the head center plus half a head radius. */
    float mouthY(int d) {
        return FEET_Y - seatH[d] + seatH[d] * 0.304f;
    }

    /** The person a dropped food is for: anywhere on the face or chest above the table counts, and a loose drop is forgiven. -1 when it is not near anybody. */
    int targetDiner(float px, float py) {
        if (py > TABLE_Y + 6 || py < Bonus.TOP) return -1;
        int best = -1;
        float bestDx = halfW + 1;
        for (int d = 0; d < diners; d++) {
            float dx = Math.abs(px - seatX[d]);
            if (dx <= halfW && dx < bestDx) {
                best = d;
                bestDx = dx;
            }
        }
        return best;
    }

    /** True when the held food is over this person: they open their mouth for it. */
    boolean mouthOpen(int d) {
        return held >= 0 && !fed[d] && targetDiner(x[held], y[held]) == d;
    }

    boolean accepts(int d, int i) {
        return !fed[d] && !chewing(d) && food[i] == wantOf(d);
    }

    int itemAt(float px, float py) {
        for (int i = n - 1; i >= 0; i--) {
            if (eaten[i]) continue;
            if (Math.abs(px - x[i]) <= ITEM / 2 + 3 && Math.abs(py - y[i]) <= ITEM / 2 + 3) return i;
        }
        return -1;
    }

    /** This person takes the food and chews it: it counts when they swallow. */
    private void eat(int d, int i, boolean byChild) {
        eaten[i] = true;
        fed[d] = true;
        chewFood[d] = food[i];
        chewT[d] = CHEW_TIME;
        lastFood = food[i];
        lastFed = d;
        nameT = 1.6f;
        sound(Game.S_FRUIT);
        say("pt", NAME[food[i]]);
        if (byChild) progressed();
    }

    /** The wrong person: they shake the head politely and say what they want. */
    private void refuse(int d, int i) {
        shake[i] = 0.5f;
        noT[d] = 0.9f;
        sound(Game.S_BOING);
        say("pt", fed[d] ? Lines.get("bonus.meal.full") : Lines.get("bonus.meal.want", "food", NAME[wantOf(d)]));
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
        int d = targetDiner(x[i], y[i]);
        if (d >= 0) {
            if (accepts(d, i)) {
                eat(d, i, true);
                return;
            }
            refuse(d, i);
        }
        x[i] = homeX[i];
        y[i] = homeY[i];
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must feed them, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        for (int d = 0; d < diners; d++) {
            if (fed[d] || chewing(d)) continue;
            int i = itemFor(d);
            if (i >= 0) {
                eat(d, i, false);
                return;
            }
        }
    }

    private void startDessert() {
        round = 1;
        java.util.Arrays.fill(fed, false);
        setTable(shuffled(wantDessert));
        introT = INTRO_TIME;
        say("pt", "SOBREMESA");
        sound(Game.S_COIN);
    }

    @Override
    void tick(float dt) {
        nameT = Math.max(0, nameT - dt);
        introT = Math.max(0, introT - dt);
        if (yum) yumT += dt;
        for (int i = 0; i < n; i++) shake[i] = Math.max(0, shake[i] - dt);
        for (int d = 0; d < diners; d++) {
            noT[d] = Math.max(0, noT[d] - dt);
            joy[d] = Math.max(0, joy[d] - dt);
            if (chewT[d] > 0) {
                chewT[d] -= dt;
                if (chewT[d] <= 0) swallow(d);
            }
        }
    }

    private void swallow(int d) {
        chewT[d] = 0;
        chewFood[d] = -1;
        eatenCount++;
        joy[d] = 1.1f;
        sound(Game.S_COIN);
        if (hungry() > 0 || anyChewing()) return;
        if (round == 0) {
            startDessert();
        } else {
            yum = true;
            say("pt", "HUMMM");
        }
    }
}
