package com.g12k.papai;

/**
 * The passage between two screens, so a small child always sees where he is going: a circle closes on the boy, a card
 * says what comes next ("HORA DO BANHO!", "VAMOS DE BARCO!"), the circle opens on the new screen. The game is paused
 * meanwhile. No Android classes.
 */
final class Transition {
    static final float CLOSE = 0.45f, HOLD = 1.0f, OPEN = 0.45f;
    static final float TOTAL = CLOSE + HOLD + OPEN;

    private float t = -1;
    private Runnable middle;
    private boolean inMiddle;
    String caption = "";

    boolean active() {
        return t >= 0;
    }

    /**
     * Closes, runs `middle` (the screen changes there), shows the caption, then opens. A passage started while the screen is
     * already closed (from the change of another passage) stays closed: no flash of the screen in between.
     */
    void start(String caption, Runnable middle) {
        if (active() && this.middle != null) { // a new passage while one is closing: do the pending change first
            Runnable m = this.middle;
            this.middle = null;
            m.run();
        }
        boolean closed = active() && inMiddle;
        this.caption = caption == null ? "" : caption;
        this.middle = middle;
        t = closed ? CLOSE : 0;
    }

    void update(float dt) {
        if (!active()) return;
        t += dt;
        if (middle != null && t >= CLOSE) runMiddle();
        if (t >= (caption.isEmpty() ? CLOSE + OPEN : TOTAL)) t = -1;
    }

    /** For the tests and the skip button: the change happens now and the passage ends. */
    void finishNow() {
        for (int i = 0; i < 8 && middle != null; i++) runMiddle(); // a change may start the next passage
        t = -1;
    }

    /** SAIR in the middle of a passage: it stops and the pending change never happens. */
    void cancel() {
        middle = null;
        t = -1;
    }

    private void runMiddle() {
        Runnable m = middle;
        middle = null;
        inMiddle = true;
        try {
            m.run();
        } finally {
            inMiddle = false;
        }
    }

    /** 0 = the screen is fully open, 1 = fully closed. */
    float cover() {
        if (!active()) return 0;
        float open = caption.isEmpty() ? CLOSE : CLOSE + HOLD;
        if (t < CLOSE) return t / CLOSE;
        if (t < open) return 1;
        return Math.max(0, 1 - (t - open) / OPEN);
    }

    /** True while the caption card is shown. */
    boolean showCaption() {
        return active() && !caption.isEmpty() && t >= CLOSE * 0.6f && t < CLOSE + HOLD + OPEN * 0.3f;
    }

    float time() {
        return t;
    }
}
