package com.g12k.papai;

/**
 * The checkpoint flags of a long run: one at 1/3 and one at 2/3 of the way. Passing one saves it (with the letters
 * collected until then); after a restart of the same node the run continues from the last flag reached, never from
 * the node start. A run too short for flags has none. No Android classes.
 */
public final class CheckpointRules {
    public static final int COUNT = 2;
    /** A run shorter than this has no checkpoints. */
    static final float MIN_LENGTH = 600f;

    final float start, end;
    private final float[] at;
    private int reached;
    private int lettersMask;

    CheckpointRules(float start, float end) {
        this(start, end, -1, 0);
    }

    /** A run being resumed: `reached` is the index of the last flag reached (-1: none) and `lettersMask` the letters kept. */
    CheckpointRules(float start, float end, int reached, int lettersMask) {
        this.start = start;
        this.end = end;
        boolean has = end - start >= MIN_LENGTH;
        at = new float[has ? COUNT : 0];
        for (int i = 0; i < at.length; i++) at[i] = start + (end - start) * (i + 1) / (COUNT + 1);
        this.reached = Math.max(-1, Math.min(at.length - 1, reached));
        this.lettersMask = this.reached < 0 ? 0 : lettersMask;
    }

    int count() {
        return at.length;
    }

    float at(int i) {
        return at[i];
    }

    /** The index of the last flag reached (-1: none). */
    int reached() {
        return reached;
    }

    int lettersMask() {
        return lettersMask;
    }

    /** True while flag i was already passed. */
    boolean passed(int i) {
        return i <= reached;
    }

    /** Where a restarted run puts the pair: the last flag reached, or the start. */
    float restartX() {
        return reached < 0 ? start : at[reached];
    }

    /** The pair is at x with these letters: returns the index of a flag newly reached, or -1. */
    int update(float x, int lettersNow) {
        if (reached + 1 < at.length && x >= at[reached + 1]) {
            reached++;
            lettersMask = lettersNow;
            return reached;
        }
        return -1;
    }
}
