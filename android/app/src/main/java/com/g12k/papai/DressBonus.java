package com.g12k.papai;

/**
 * Get dressed: the boy stands in his pajamas. Drag the four pieces onto him in the right order: the shirt, the shorts,
 * the socks and the shoes. Each piece snaps on his body with a sparkle. A piece out of order wiggles back and the next
 * piece pulses as a hint. At the end he wears the red jersey with the blue stripe and the navy shorts, and cheers.
 * Rules only, no Android classes: the drawing lives in DressBonusView.
 */
final class DressBonus extends Bonus {
    static final int SHIRT = 0, SHORTS = 1, SOCKS = 2, SHOES = 3;
    static final int PIECES = 4;
    static final String[] NAME = {"CAMISA", "SHORT", "MEIAS", "TÊNIS"};
    static final float ITEM = 26;              // size of a piece in the tray
    static final float FEET_Y = 168, FIG_H = 100; // the boy (see BoyArt.figure)
    static final float BODY_HALF_W = 46;       // a drop anywhere this close to his middle (x) lands on him: forgiving on purpose
    static final float BODY_TOP = 46;          // and below this y, down to his feet
    static final float SNAP_TIME = 0.7f;
    /** Where each piece lands on the body, as a height above his feet (in virtual pixels). */
    static final float[] TARGET_UP = {52, 28, 8, 4};

    final float cx = viewW / 2f;
    final int[] order = new int[PIECES];       // which piece sits in each tray spot: order[i] is the piece id of item i
    final float[] x = new float[PIECES], y = new float[PIECES], homeX = new float[PIECES], homeY = new float[PIECES];
    final float[] shake = new float[PIECES];
    final boolean[] used = new boolean[PIECES];
    int held = -1, wornCount;
    float offX, offY, pulse, snapT, sparkX, sparkY;

    DressBonus(Game game, long seed) {
        super(game, seed);
        // the four tray spots: two columns on each side of the boy, two rows. The pieces take 4 of the 8 spots at random.
        float[] cols = {cx - 56, cx - 92, cx + 56, cx + 92};
        float[] rows = {64, 118};
        int[] spots = new int[8];
        for (int i = 0; i < 8; i++) spots[i] = i;
        shuffle(spots);
        int[] ids = {SHIRT, SHORTS, SOCKS, SHOES};
        shuffle(ids);
        for (int i = 0; i < PIECES; i++) {
            order[i] = ids[i];
            int s = spots[i];
            homeX[i] = cols[s % 4] + rnd.nextInt(5) - 2;
            homeY[i] = rows[s / 4] + rnd.nextInt(5) - 2;
            x[i] = homeX[i];
            y[i] = homeY[i];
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
        return "VESTIR A ROUPA";
    }

    /** Never 1 before the last piece is on. */
    @Override
    float progress() {
        if (wornCount >= PIECES) return 1f;
        return Math.min(0.99f, wornCount / (float) PIECES);
    }

    /** The piece the boy needs now (the shirt first, the shoes last), or -1 when he is dressed. */
    int nextPiece() {
        return wornCount < PIECES ? wornCount : -1;
    }

    /** The tray item that holds a piece. */
    int itemOf(int piece) {
        for (int i = 0; i < PIECES; i++) if (order[i] == piece) return i;
        return -1;
    }

    boolean worn(int piece) {
        return piece < wornCount;
    }

    boolean onBoy(float px, float py) {
        return Math.abs(px - cx) <= BODY_HALF_W && py >= BODY_TOP && py <= FEET_Y + 12;
    }

    int itemAt(float px, float py) {
        for (int i = PIECES - 1; i >= 0; i--) {
            if (used[i]) continue;
            if (Math.abs(px - x[i]) <= ITEM / 2 + 3 && Math.abs(py - y[i]) <= ITEM / 2 + 3) return i;
        }
        return -1;
    }

    private void dress(int i, boolean byChild) {
        used[i] = true;
        int piece = order[i];
        wornCount++;
        snapT = SNAP_TIME;
        sparkX = cx;
        sparkY = FEET_Y - TARGET_UP[piece];
        sound(Game.S_COIN);
        say("pt", NAME[piece]);
        if (wornCount >= PIECES) sound(Game.S_UNLOCK);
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
            if (order[i] == nextPiece()) {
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

    /** One step, only when autoHelp is on (the tests): in the game the child must dress him, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        int p = nextPiece();
        if (p >= 0) dress(itemOf(p), false);
    }

    @Override
    void tick(float dt) {
        pulse = Math.max(0, pulse - dt);
        snapT = Math.max(0, snapT - dt);
        for (int i = 0; i < PIECES; i++) shake[i] = Math.max(0, shake[i] - dt);
    }
}
