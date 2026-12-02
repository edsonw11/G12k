package com.g12k.papai;

/**
 * Which fingers are down and where, by pointer id: a second finger never hides the first one, and lifting one of two
 * fingers leaves the other one down. The first finger still down is the primary one (the one the single finger screens
 * follow). Up to MAX fingers. No Android classes.
 */
public final class TouchTracker {
    public static final int MAX = 10;

    private final int[] ids = new int[MAX];
    private final float[] xs = new float[MAX];
    private final float[] ys = new float[MAX];
    private final long[] order = new long[MAX];
    private int n;
    private long counter;

    private int slot(int id) {
        for (int i = 0; i < n; i++) if (ids[i] == id) return i;
        return -1;
    }

    /** A finger went down (a repeated down of the same id just moves it). False when there is no room left. */
    boolean down(int id, float x, float y) {
        int s = slot(id);
        if (s < 0) {
            if (n == MAX) return false;
            s = n++;
            ids[s] = id;
            order[s] = counter++;
        }
        xs[s] = x;
        ys[s] = y;
        return true;
    }

    /** A finger moved; false when that finger is not down. */
    boolean move(int id, float x, float y) {
        int s = slot(id);
        if (s < 0) return false;
        xs[s] = x;
        ys[s] = y;
        return true;
    }

    /** A finger went up; false when it was not down. Afterwards remaining() tells how many are still on the screen. */
    boolean up(int id) {
        int s = slot(id);
        if (s < 0) return false;
        n--;
        ids[s] = ids[n];
        xs[s] = xs[n];
        ys[s] = ys[n];
        order[s] = order[n];
        return true;
    }

    /** The system cancelled the touch: every finger is gone. */
    void clear() {
        n = 0;
    }

    /** Fingers on the screen now. */
    int count() {
        return n;
    }

    boolean any() {
        return n > 0;
    }

    boolean has(int id) {
        return slot(id) >= 0;
    }

    float x(int id) {
        int s = slot(id);
        return s < 0 ? 0 : xs[s];
    }

    float y(int id) {
        int s = slot(id);
        return s < 0 ? 0 : ys[s];
    }

    /** The id of the finger that has been down the longest, or -1 when none. */
    int primary() {
        int best = -1;
        for (int i = 0; i < n; i++) if (best < 0 || order[i] < order[best]) best = i;
        return best < 0 ? -1 : ids[best];
    }

    /** The id of the most recent finger still down, or -1. */
    int latest() {
        int best = -1;
        for (int i = 0; i < n; i++) if (best < 0 || order[i] > order[best]) best = i;
        return best < 0 ? -1 : ids[best];
    }

    /** Number of fingers inside the rectangle {x, y, w, h}. */
    int countIn(float[] r) {
        int k = 0;
        for (int i = 0; i < n; i++) if (xs[i] >= r[0] && xs[i] < r[0] + r[2] && ys[i] >= r[1] && ys[i] < r[1] + r[3]) k++;
        return k;
    }

    /** True when a finger is down in the left half (side < 0) or the right half (side > 0) of a screen viewW wide. */
    boolean downOnSide(int side, int viewW) {
        for (int i = 0; i < n; i++) if ((xs[i] < viewW / 2f) == (side < 0)) return true;
        return false;
    }
}
