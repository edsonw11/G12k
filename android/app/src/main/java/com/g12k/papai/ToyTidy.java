package com.g12k.papai;

import java.util.Random;

/**
 * Toys scattered on the floor that the child taps to tidy: each one hops into the toy box. Pure rules, no Android classes.
 * Kinds: 0 ball, 1 block, 2 little car (the view draws them).
 */
final class ToyTidy {
    static final int COUNT = 3;
    static final float HIT = 12f, FLY_TIME = 0.55f;

    final float[] x = new float[COUNT], y = new float[COUNT];
    final int[] kind = new int[COUNT];
    final float[] fly = new float[COUNT];      // seconds since tapped, -1 while it lies on the floor
    final float boxX, boxY;
    private boolean[] tidied = new boolean[COUNT];

    /** left is the left side of the room: the box stands at left + 16, the toys are spread to its right on a floor line y. */
    ToyTidy(Random rnd, float left, float floorY) {
        boxX = left + 16f;
        boxY = floorY - 4f;
        float[] slots = {50f, 108f, 150f};
        int first = rnd.nextInt(3);
        for (int i = 0; i < COUNT; i++) {
            x[i] = left + slots[i] + rnd.nextInt(11) - 5;
            y[i] = floorY + rnd.nextInt(5) - 2;
            kind[i] = (first + i) % 3;
            fly[i] = -1f;
        }
    }

    /** A tap: returns the index of the toy tidied, or -1. */
    int tap(float tx, float ty) {
        int best = -1;
        float bd = HIT * HIT;
        for (int i = 0; i < COUNT; i++) {
            if (tidied[i]) continue;
            float dx = tx - x[i], dy = ty - y[i], d = dx * dx + dy * dy;
            if (d <= bd) {
                bd = d;
                best = i;
            }
        }
        if (best >= 0) {
            tidied[best] = true;
            fly[best] = 0f;
        }
        return best;
    }

    void tick(float dt) {
        for (int i = 0; i < COUNT; i++) if (fly[i] >= 0f && fly[i] < FLY_TIME) fly[i] = Math.min(FLY_TIME, fly[i] + dt);
    }

    int tidiedCount() {
        int n = 0;
        for (boolean t : tidied) if (t) n++;
        return n;
    }

    boolean allTidy() {
        return tidiedCount() == COUNT;
    }

    boolean tidied(int i) {
        return tidied[i];
    }

    /** 0..1 of the toys tidied. */
    float fraction() {
        return tidiedCount() / (float) COUNT;
    }

    /** Current drawing position of a toy: on the floor, or on its hop into the box. */
    float drawX(int i) {
        if (fly[i] < 0f) return x[i];
        float u = Math.min(1f, fly[i] / FLY_TIME);
        return x[i] + (boxX - x[i]) * u;
    }

    float drawY(int i) {
        if (fly[i] < 0f) return y[i];
        float u = Math.min(1f, fly[i] / FLY_TIME);
        return y[i] + (boxY - y[i]) * u - (float) Math.sin(Math.PI * u) * 26f;
    }

    /** True while the toy is still visible (on the floor or hopping; inside the box it disappears). */
    boolean visible(int i) {
        return fly[i] < FLY_TIME;
    }

    /** The next toy to tap (for the hint hand), or null. */
    float[] next() {
        for (int i = 0; i < COUNT; i++) if (!tidied[i]) return new float[]{x[i], y[i] - 4f};
        return null;
    }

    /** Tidies one toy without a finger (the help of the tests). */
    void help() {
        for (int i = 0; i < COUNT; i++) {
            if (!tidied[i]) {
                tidied[i] = true;
                fly[i] = 0f;
                return;
            }
        }
    }
}
