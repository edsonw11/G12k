package com.g12k.papai.input;

/**
 * Where the touch controls sit: the JUMP button on the dominant hand side (a small see-through circle like the motorbike
 * buttons: about 11.5 mm across, faint at rest and brighter while pressed, no plate and no text) and the
 * zone where a floating joystick may start (the other side, 42 percent of the width). Right handed by default; the left
 * handed layout is the exact mirror. Rects are {x, y, w, h}, circles are {cx, cy, r}, in virtual pixels
 * (1 vpx = 0.353 mm). No Android classes.
 */
public final class ActionButtonLayout {
    /** Visual diameter 11.5 mm (radius about 16.3 vpx), touch radius 17 mm, centre 138 down, 4 mm of air to the screen edge side. */
    public static final float VISUAL_R = 11.5f / 0.353f / 2f, TOUCH_R = 24f, CENTER_Y = 138f, EDGE = 17f;
    /** The opacity of the button: faint at rest, brighter while it is pressed. */
    public static final float REST_ALPHA = 0.3f, PRESSED_ALPHA = 0.7f;
    /** The stick zone: 42 percent of the width, from below the title band to the bottom. */
    public static final float ZONE_FRACTION = 0.42f, ZONE_TOP = 56f, SCREEN_H = 180f;

    private ActionButtonLayout() {
    }

    /** Horizontal centre of the JUMP button. */
    public static float jumpX(int viewW, int safeL, int safeR, boolean leftHanded) {
        return leftHanded ? safeL + EDGE + TOUCH_R : viewW - safeR - EDGE - TOUCH_R;
    }

    /** The touch circle of the JUMP button: larger than what is drawn. */
    public static float[] jumpTouch(int viewW, int safeL, int safeR, boolean leftHanded) {
        return new float[]{jumpX(viewW, safeL, safeR, leftHanded), CENTER_Y, TOUCH_R};
    }

    /** The drawn circle of the JUMP button. */
    public static float[] jumpVisual(int viewW, int safeL, int safeR, boolean leftHanded) {
        return new float[]{jumpX(viewW, safeL, safeR, leftHanded), CENTER_Y, VISUAL_R};
    }

    /** The opacity of the button: faint at rest, brighter while it is pressed. */
    public static float alpha(boolean pressed) {
        return pressed ? PRESSED_ALPHA : REST_ALPHA;
    }

    /** The square {x, y, w, h} around the drawn circle of the JUMP button. */
    public static float[] jumpBox(int viewW, int safeL, int safeR, boolean leftHanded) {
        float cx = jumpX(viewW, safeL, safeR, leftHanded);
        return new float[]{cx - VISUAL_R, CENTER_Y - VISUAL_R, 2 * VISUAL_R, 2 * VISUAL_R};
    }

    /** The zone where a finger down creates the joystick: the side opposite to the button. */
    public static float[] stickZone(int viewW, int safeL, int safeR, boolean leftHanded) {
        float w = ZONE_FRACTION * viewW;
        float x = leftHanded ? viewW - safeR - w : safeL;
        return new float[]{x, ZONE_TOP, w, SCREEN_H - ZONE_TOP};
    }

    /** True when the point (x, y) is inside the circle {cx, cy, r}. */
    public static boolean inCircle(float[] circle, float x, float y) {
        float dx = x - circle[0], dy = y - circle[1];
        return dx * dx + dy * dy <= circle[2] * circle[2];
    }

    /** True when the two rects {x, y, w, h} overlap. */
    public static boolean overlap(float[] a, float[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }
}
