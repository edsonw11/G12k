package com.g12k.papai;

/**
 * Where the two buttons of the motorbike ride sit and how they look: small see-through circles (no dark plate, no text label),
 * about 11.5 mm across on a phone (1 vpx is 0.353 mm), faint at rest and brighter while pressed. The touch area is bigger than
 * the drawing. No Android classes.
 */
final class MotoButtonLayout {
    static final float JUMP_FROM_RIGHT = 30f, GAS_FROM_RIGHT = 84f;
    static final float MM_PER_VPX = 0.353f, VISIBLE_MM = 11.5f;
    static final float RADIUS = VISIBLE_MM / MM_PER_VPX / 2f; // the visible circle, about 16.3 vpx
    static final float REST_ALPHA = 0.3f, PRESSED_ALPHA = 0.7f;

    private MotoButtonLayout() {
    }

    static float jumpX(int viewW, int safeR) {
        return viewW - JUMP_FROM_RIGHT - safeR;
    }

    static float gasX(int viewW, int safeR) {
        return viewW - GAS_FROM_RIGHT - safeR;
    }

    /** The visible diameter in millimeters on a phone. */
    static float visibleMm() {
        return RADIUS * 2f * MM_PER_VPX;
    }

    /** The opacity of a button: faint at rest, brighter while it is pressed. */
    static float alpha(boolean pressed) {
        return pressed ? PRESSED_ALPHA : REST_ALPHA;
    }

    /** The visible circle of a button as {x, y, w, h}. */
    static float[] circle(float cx, float cy) {
        return new float[]{cx - RADIUS, cy - RADIUS, 2 * RADIUS, 2 * RADIUS};
    }

    static float[] jumpCircle(int viewW, int safeR) {
        return circle(jumpX(viewW, safeR), Drive.MOTO_JUMP_Y);
    }

    static float[] gasCircle(int viewW, int safeR) {
        return circle(gasX(viewW, safeR), Drive.MOTO_GAS_Y);
    }

    static boolean overlap(float[] a, float[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }
}
