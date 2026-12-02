package com.g12k.papai.notes;

/** The NOTA button of the -dev build: small and see through (faint at rest, brighter pressed), low on the left, no plate. No Android classes. */
public final class NoteButtonLayout {
    public static final float W = 30, H = 12, MARGIN = 3, REST_ALPHA = 0.3f, PRESSED_ALPHA = 0.7f;
    /** The touch area is bigger than the drawing. */
    public static final float GROW = 4;

    private NoteButtonLayout() {
    }

    /** The visible button as {x, y, w, h}. */
    public static float[] rect(int safeL, float viewH) {
        return new float[]{safeL + MARGIN, viewH - H - MARGIN, W, H};
    }

    public static boolean hit(int safeL, float viewH, float x, float y) {
        float[] r = rect(safeL, viewH);
        return x >= r[0] - GROW && x <= r[0] + r[2] + GROW && y >= r[1] - GROW && y <= r[1] + r[3] + GROW;
    }

    public static float alpha(boolean pressed) {
        return pressed ? PRESSED_ALPHA : REST_ALPHA;
    }
}
