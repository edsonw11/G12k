package com.g12k.papai;

/**
 * Change clothes: the weather in the window is hot, rainy or cold. Drag the clothes that fit the weather onto the boy
 * (in pajamas) and each one snaps on its body slot. A wrong piece wiggles back and the weather icon pulses as a hint.
 */
final class DressBonus extends Bonus {
    static final int HOT = 0, RAIN = 1, COLD = 2;
    static final int HEAD = 0, TOP = 1, BOTTOM = 2, FEET = 3, HAND = 4, NECK = 5;
    static final int NEEDED = 4;
    static final float ITEM = 24;

    // 0 t-shirt, 1 shorts, 2 cap, 3 sandals, 4 raincoat, 5 boots, 6 umbrella, 7 pants, 8 coat, 9 beanie, 10 scarf, 11 sneakers
    static final String[] NAME = {"CAMISETA", "SHORT", "BONÉ", "SANDÁLIA", "CAPA DE CHUVA", "BOTA", "GUARDA-CHUVA", "CALÇA",
        "CASACO", "TOUCA", "CACHECOL", "TÊNIS"};
    static final int[] SLOT = {TOP, BOTTOM, HEAD, FEET, TOP, FEET, HAND, BOTTOM, TOP, HEAD, NECK, FEET};
    static final int[][] RIGHT = {
        {0, 1, 2, 3},
        {4, 5, 6, 7},
        {8, 9, 10, 7, 11}};
    static final String[] TITLE = {"TROCAR DE ROUPA"};

    final int weather, n = 6;
    final float cx = viewW / 2f;
    final int[] item = new int[n];
    final float[] x = new float[n], y = new float[n], homeX = new float[n], homeY = new float[n], shake = new float[n];
    final boolean[] used = new boolean[n];
    final int[] worn = {-1, -1, -1, -1, -1, -1}; // clothing id per slot
    int held = -1, wornCount;
    float offX, offY, pulse, snapT;

    DressBonus(Game game, long seed) {
        super(game, seed);
        weather = rnd.nextInt(3);
        int[] right = RIGHT[weather].clone();
        shuffle(right);
        boolean[] isRight = new boolean[12];
        for (int id : RIGHT[weather]) isRight[id] = true;
        int[] wrong = new int[12];
        int wn = 0;
        for (int id = 0; id < 12; id++) if (!isRight[id]) wrong[wn++] = id;
        int[] w2 = new int[wn];
        System.arraycopy(wrong, 0, w2, 0, wn);
        shuffle(w2);
        for (int i = 0; i < NEEDED; i++) item[i] = right[i];
        for (int i = NEEDED; i < n; i++) item[i] = w2[i - NEEDED];
        // random spots: 3 rows x 4 columns (2 on each side of the boy), pick 6 of the 12
        int[] spots = new int[12];
        for (int i = 0; i < 12; i++) spots[i] = i;
        shuffle(spots);
        int[] order = new int[n];
        for (int i = 0; i < n; i++) order[i] = i;
        shuffle(order);
        float[] cols = {cx - 96, cx - 62, cx + 62, cx + 96};
        float[] rows = {60, 96, 132};
        for (int i = 0; i < n; i++) {
            int s = spots[i];
            int slotIndex = order[i];
            homeX[slotIndex] = cols[s % 4] + rnd.nextInt(5) - 2;
            homeY[slotIndex] = rows[s / 4] + rnd.nextInt(5) - 2;
            x[slotIndex] = homeX[slotIndex];
            y[slotIndex] = homeY[slotIndex];
        }
    }

    private void shuffle(int[] a) {
        for (int i = a.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
    }

    @Override
    String title() {
        return TITLE[0];
    }

    boolean fits(int i) {
        for (int id : RIGHT[weather]) if (id == item[i]) return true;
        return false;
    }

    @Override
    float progress() {
        return Math.min(1f, wornCount / (float) NEEDED);
    }

    boolean onBoy(float px, float py) {
        return Math.abs(px - cx) <= 26 && py >= 52 && py <= 128;
    }

    int itemAt(float px, float py) {
        for (int i = n - 1; i >= 0; i--) {
            if (used[i]) continue;
            if (Math.abs(px - x[i]) <= ITEM / 2 + 3 && Math.abs(py - y[i]) <= ITEM / 2 + 3) return i;
        }
        return -1;
    }

    /** First right piece still in the pile, or -1. */
    int firstRight() {
        for (int i = 0; i < n; i++) if (!used[i] && fits(i)) return i;
        return -1;
    }

    private void dress(int i, boolean byChild) {
        used[i] = true;
        worn[SLOT[item[i]]] = item[i];
        wornCount++;
        snapT = 0.6f;
        sound(Game.S_COIN);
        say("pt", NAME[item[i]]);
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
        if (onBoy(x[i], y[i])) {
            if (fits(i)) {
                dress(i, true);
                return;
            }
            shake[i] = 0.6f;
            pulse = 1.5f;
            sound(Game.S_BOING);
        }
        x[i] = homeX[i];
        y[i] = homeY[i];
    }

    @Override
    void help() {
        int i = firstRight();
        if (i >= 0) dress(i, false);
    }

    @Override
    void tick(float dt) {
        pulse = Math.max(0, pulse - dt);
        snapT = Math.max(0, snapT - dt);
        for (int i = 0; i < n; i++) shake[i] = Math.max(0, shake[i] - dt);
    }
}
