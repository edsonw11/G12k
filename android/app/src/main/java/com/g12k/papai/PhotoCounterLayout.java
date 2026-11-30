package com.g12k.papai;

/** Where the photo album counter of the safari sits: top right, on a second row under the exit chip, so it hides neither the chip nor the progress bar. */
final class PhotoCounterLayout {
    static final float PAD = 3f, HEIGHT = 12f, GAP = 3f;

    private PhotoCounterLayout() {
    }

    /** Top of the text: under the exit chip (the chip ends at y 23). */
    static float textY() {
        return 23f + GAP + 2f;
    }

    /** Left edge of the text: the frame ends where the exit chip ends, so it lines up with it. */
    static float textX(int viewW, int safeR, float textWidth) {
        float[] chip = Exit.chipRect(viewW, safeR);
        return chip[0] + chip[2] - PAD - textWidth;
    }

    /** The frame as x, y, w, h. */
    static float[] frame(int viewW, int safeR, float textWidth) {
        return new float[]{textX(viewW, safeR, textWidth) - PAD, textY() - 2f, textWidth + 2 * PAD, HEIGHT};
    }
}
