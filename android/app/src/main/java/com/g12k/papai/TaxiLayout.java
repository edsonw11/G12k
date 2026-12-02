package com.g12k.papai;

/**
 * Where the taxi controls sit: the boost button, the dark plate behind it and its TURBO label (the same idea as MotoButtonLayout),
 * and the two hint arrows beside the car. Rects are {x, y, w, h} in screen units. No Android classes.
 */
final class TaxiLayout {
    static final float BTN_W = 46f, BTN_H = 30f, BTN_FROM_RIGHT = 50f, BTN_Y = 146f;
    static final float PLATE_PAD = 3f, LABEL_ROOM = 13f, PLATE_BELOW = 3f;
    static final float ARROW_AHEAD = 36f, ARROW_STEP = 13f;

    private TaxiLayout() {
    }

    /** The boost button in the bottom right corner. */
    static float[] boost(int viewW, int safeR) {
        return new float[]{viewW - BTN_FROM_RIGHT - safeR, BTN_Y, BTN_W, BTN_H};
    }

    /** The plate behind the button and the label above it. */
    static float[] plate(int viewW, int safeR) {
        float[] b = boost(viewW, safeR);
        float top = b[1] - LABEL_ROOM, bottom = b[1] + b[3] + PLATE_BELOW;
        return new float[]{b[0] - PLATE_PAD, top, b[2] + 2 * PLATE_PAD, bottom - top};
    }

    /** Where the TURBO label is centered: inside the plate, above the button. */
    static float[] label(int viewW, int safeR) {
        float[] b = boost(viewW, safeR);
        return new float[]{b[0] + b[2] / 2, b[1] - 9};
    }

    /** True when a coin drawn at (x, y) with this radius would sit under the plate, so it is not drawn there. */
    static boolean coinUnderPlate(int viewW, int safeR, float x, float y, float radius) {
        float[] p = plate(viewW, safeR);
        return x + radius > p[0] && x - radius < p[0] + p[2] && y + radius > p[1] && y - radius < p[1] + p[3];
    }

    /** The center of the arrow for lane change dir (-1 up, +1 down) beside the car, ahead of it: it stays on the road. */
    static float[] arrow(float carX, float carCenterY, int dir) {
        return new float[]{carX + ARROW_AHEAD, carCenterY + dir * ARROW_STEP};
    }

    /** An arrow only shows for a lane the car can still move to: none up from the top lane, none down from the bottom lane. */
    static boolean arrowUseful(int lane, int dir) {
        return dir < 0 ? lane > 0 : lane < 2;
    }
}
