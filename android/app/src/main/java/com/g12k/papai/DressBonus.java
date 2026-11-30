package com.g12k.papai;

/**
 * Get dressed: the boy stands in his pajamas. Drag the pieces onto him one kind at a time: the shirt, the shorts, the socks,
 * the shoes, a cap and the school bag. For socks, shoes and cap the tray offers three colors and the child picks the one he
 * likes: whatever he picks is what the boy wears. Each piece snaps on his body with a sparkle and the boy turns around to
 * show it off. A drop away from the boy sends the piece back. At the end he cheers.
 * Rules only, no Android classes: the drawing lives in DressBonusView.
 */
final class DressBonus extends Bonus {
    static final int SHIRT = 0, SHORTS = 1, SOCKS = 2, SHOES = 3, CAP = 4, BAG = 5;
    static final int PIECES = 6;
    /** How many colors the tray offers for each kind (1 means a single piece). */
    static final int[] VARIANTS = {1, 1, 3, 3, 3, 1};
    static final String[] NAME = {"CAMISA", "SHORT", "MEIAS", "TÊNIS", "BONÉ", "MOCHILA"};
    static final int MAX_CARDS = 3;
    static final float ITEM = 26;              // size of a piece in the tray
    static final float FEET_Y = 168, FIG_H = 100; // the boy (see BoyArt.figure)
    static final float BODY_HALF_W = 46;       // a drop anywhere this close to his middle (x) lands on him: forgiving on purpose
    static final float BODY_TOP = 30;          // and below this y, down to his feet (the cap goes on his head)
    static final float SNAP_TIME = 0.7f, TURN_TIME = 0.9f;
    /** Where each piece lands on the body, as a height above his feet (in virtual pixels). */
    static final float[] TARGET_UP = {52, 28, 8, 4, 86, 56};

    final float cx = viewW / 2f;
    /** The pieces in the tray now: the colors of the current kind, each card has its own place. */
    int cards;
    final int[] variant = new int[MAX_CARDS];
    final float[] x = new float[MAX_CARDS], y = new float[MAX_CARDS], homeX = new float[MAX_CARDS], homeY = new float[MAX_CARDS];
    final float[] shake = new float[MAX_CARDS];
    /** The color the child picked for each kind (-1 until it is worn). */
    final int[] chosen = new int[PIECES];
    int held = -1, wornCount;
    float offX, offY, pulse, snapT, turnT, sparkX, sparkY;

    DressBonus(Game game, long seed) {
        super(game, seed);
        java.util.Arrays.fill(chosen, -1);
        layoutTray();
    }

    /** Puts the colors of the current kind on random spots on both sides of the boy. */
    private void layoutTray() {
        int piece = Math.min(wornCount, PIECES - 1);
        cards = VARIANTS[piece];
        float[] cols = {cx - 56, cx - 92, cx + 56, cx + 92};
        float[] rows = {64, 118};
        int[] spots = new int[8];
        for (int i = 0; i < 8; i++) spots[i] = i;
        shuffle(spots);
        for (int i = 0; i < MAX_CARDS; i++) {
            shake[i] = 0;
            if (i >= cards) {
                variant[i] = -1;
                continue;
            }
            variant[i] = i;
            int s = spots[i];
            homeX[i] = cols[s % 4] + rnd.nextInt(5) - 2;
            homeY[i] = rows[s / 4] + rnd.nextInt(5) - 2;
            x[i] = homeX[i];
            y[i] = homeY[i];
        }
        held = -1;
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
        return Lines.get("bonus.dress.title");
    }

    /** Never 1 before the last piece is on. */
    @Override
    float progress() {
        if (wornCount >= PIECES) return 1f;
        return Math.min(0.99f, wornCount / (float) PIECES);
    }

    /** The kind the boy needs now (the shirt first, the bag last), or -1 when he is dressed. */
    int nextPiece() {
        return wornCount < PIECES ? wornCount : -1;
    }

    boolean worn(int piece) {
        return piece < wornCount;
    }

    boolean onBoy(float px, float py) {
        return Math.abs(px - cx) <= BODY_HALF_W && py >= BODY_TOP && py <= FEET_Y + 12;
    }

    int itemAt(float px, float py) {
        for (int i = cards - 1; i >= 0; i--) {
            if (Math.abs(px - x[i]) <= ITEM / 2 + 3 && Math.abs(py - y[i]) <= ITEM / 2 + 3) return i;
        }
        return -1;
    }

    private void dress(int i, boolean byChild) {
        int piece = wornCount;
        chosen[piece] = variant[i];
        wornCount++;
        snapT = SNAP_TIME;
        turnT = TURN_TIME;
        sparkX = cx;
        sparkY = FEET_Y - TARGET_UP[piece];
        sound(Game.S_COIN);
        say("pt", NAME[piece]);
        if (wornCount >= PIECES) {
            sound(Game.S_UNLOCK);
            cards = 0;
            held = -1;
        } else {
            layoutTray();
        }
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
            dress(i, true);
            return;
        }
        shake[i] = 0.4f;
        sound(Game.S_BOING);
        x[i] = homeX[i];
        y[i] = homeY[i];
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must dress him, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        if (nextPiece() >= 0) dress(0, false);
    }

    /** True while the boy turns around to show the new piece. */
    boolean turning() {
        return turnT > 0;
    }

    /** 0..1 along the turn. */
    float turnFraction() {
        return 1f - turnT / TURN_TIME;
    }

    @Override
    void tick(float dt) {
        pulse = Math.max(0, pulse - dt);
        snapT = Math.max(0, snapT - dt);
        turnT = Math.max(0, turnT - dt);
        for (int i = 0; i < MAX_CARDS; i++) shake[i] = Math.max(0, shake[i] - dt);
    }
}
