package com.g12k.papai;

/**
 * Where the answer cards and buttons of a bonus go, in virtual pixels, centred on the screen.
 * Two neighbours always keep MIN_GAP between them, so a child's tap lands on one card only. No Android classes.
 */
final class ChoiceLayout {
    /** The smallest gap between two touch targets: 4 mm, about 12 virtual pixels (1 vpx = 0.353 mm). */
    static final float MIN_GAP = 12f;
    /** Space kept free at each side of the screen. */
    static final float SIDE = 4f;

    private ChoiceLayout() {
    }

    /** The width of each of n cards: at most maxW, and n cards with MIN_GAP between them fit inside the screen. */
    static float width(int n, float viewW, float maxW) {
        return Math.min(maxW, (viewW - 2 * SIDE - (n - 1) * MIN_GAP) / Math.max(1, n));
    }

    /** {x, y, w, h} of card i of n, in one row centred on the screen. */
    static float[] rect(int i, int n, float viewW, float maxW, float y, float h) {
        float w = width(n, viewW, maxW);
        float x = viewW / 2f - (n * w + (n - 1) * MIN_GAP) / 2 + i * (w + MIN_GAP);
        return new float[]{x, y, w, h};
    }
}
