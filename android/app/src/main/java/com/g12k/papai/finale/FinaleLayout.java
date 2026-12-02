package com.g12k.papai.finale;

/**
 * Where the finale texts sit: the credits hint row at the bottom (the scrolling credits are drawn only above it) and the
 * dark plate behind the question JOGAR DE NOVO?. Rects are {x, y, w, h} in virtual pixels. No Android classes, no link to the game class.
 */
public final class FinaleLayout {
    public static final float SCREEN_H = 180f;
    public static final float HINT_H = 14f;
    /** The scrolling credits are clipped to the area above this line. */
    public static final float CREDITS_BOTTOM = SCREEN_H - HINT_H;
    /** The plate covers the question title row (drawn at y 56, two times the pixel font). */
    public static final float QUESTION_TITLE_Y = 56f, QUESTION_Y = 50f, QUESTION_H = 26f;

    private FinaleLayout() {
    }

    /** The credits hint row: the full width of the screen, at the bottom, below the scrolling text. */
    public static float[] creditsHint(float viewW) {
        return new float[]{0f, CREDITS_BOTTOM, viewW, HINT_H};
    }

    /** The dark plate behind the question text: the full width, around the title row. */
    public static float[] questionPlate(float viewW) {
        return new float[]{0f, QUESTION_Y, viewW, QUESTION_H};
    }
}
