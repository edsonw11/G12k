package com.g12k.papai;

/**
 * The letters of one run: the word, where every letter floats, which ones were collected. Rules only: placing and
 * collecting are driven by RunGoals. A letter may be collected in any order. No Android classes.
 */
final class LetterSet {
    static final float W = 12f, H = 14f;

    final WordPicker.Pick pick;
    final float[] x, y;
    private final boolean[] got;
    private int count;
    /** The letter that was collected last and how long ago (the HUD slot pops). */
    int lastIndex = -1;
    float lastTime = 9f;

    LetterSet(WordPicker.Pick pick) {
        this.pick = pick;
        int n = pick.length();
        x = new float[n];
        y = new float[n];
        got = new boolean[n];
    }

    int size() {
        return got.length;
    }

    boolean got(int i) {
        return got[i];
    }

    int gotCount() {
        return count;
    }

    boolean complete() {
        return count == got.length;
    }

    void place(int i, float px, float py) {
        x[i] = px;
        y[i] = py;
    }

    /** True when the letter was new. */
    boolean collect(int i) {
        if (got[i]) return false;
        got[i] = true;
        count++;
        lastIndex = i;
        lastTime = 0;
        return true;
    }

    int mask() {
        int m = 0;
        for (int i = 0; i < got.length; i++) if (got[i]) m |= 1 << i;
        return m;
    }

    /** Puts back the letters kept by a checkpoint. */
    void restore(int mask) {
        count = 0;
        for (int i = 0; i < got.length; i++) {
            got[i] = (mask >> i & 1) != 0;
            if (got[i]) count++;
        }
    }

    void update(float dt) {
        lastTime += dt;
    }

    String letter(int i) {
        return pick.letter(i);
    }
}
