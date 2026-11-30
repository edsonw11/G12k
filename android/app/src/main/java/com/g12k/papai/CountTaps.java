package com.g12k.papai;

/**
 * Counting by touch: the child taps the objects one by one and each gets the next number (1, 2, 3...). Pure rules, no Android
 * classes. The screen decides which objects may be counted (eligible) and how many are required; this class remembers the
 * numbers, never counts an object twice and says when the counting is complete.
 */
final class CountTaps {
    final int[] number;
    int counted, required;

    CountTaps(int capacity) {
        number = new int[capacity];
    }

    /** A new question: nothing counted, `required` objects to count (0 means no counting is needed). */
    void reset(int required) {
        java.util.Arrays.fill(number, 0);
        counted = 0;
        this.required = required;
    }

    /** Counts object i. Returns its number (1..required), or 0 when it was already counted or everything is counted. */
    int tap(int i) {
        if (i < 0 || i >= number.length || number[i] > 0 || complete()) return 0;
        number[i] = ++counted;
        return number[i];
    }

    boolean complete() {
        return counted >= required;
    }

    boolean counted(int i) {
        return number[i] > 0;
    }

    float fraction() {
        return required == 0 ? 1f : Math.min(1f, counted / (float) required);
    }

    /** The first object, in order, that may be counted and was not. -1 when none. eligible[i] tells which objects are in play. */
    int next(boolean[] eligible) {
        for (int i = 0; i < number.length; i++) if (eligible[i] && number[i] == 0) return i;
        return -1;
    }
}
