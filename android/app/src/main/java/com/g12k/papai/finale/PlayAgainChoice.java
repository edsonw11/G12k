package com.g12k.papai.finale;

/**
 * The question after the credits: JOGAR DE NOVO? with a SIM and a NÃO button. Yes restarts the week, no goes back to the title.
 * A child who leaves the tablet is answered NO after IDLE_LIMIT seconds. No Android classes, no link to the game class.
 */
public final class PlayAgainChoice {
    public enum Answer { NONE, YES, NO }

    public static final float IDLE_LIMIT = 30f;
    public static final float BUTTON_W = 84f, BUTTON_H = 34f, BUTTON_Y = 112f, GAP = 18f;

    private Answer answer = Answer.NONE;
    private float time;

    /** The SIM button {x, y, w, h} for a screen of that width. */
    public static float[] yesRect(float viewW) {
        return new float[]{viewW / 2f - GAP / 2f - BUTTON_W, BUTTON_Y, BUTTON_W, BUTTON_H};
    }

    /** The NÃO button {x, y, w, h}. */
    public static float[] noRect(float viewW) {
        return new float[]{viewW / 2f + GAP / 2f, BUTTON_Y, BUTTON_W, BUTTON_H};
    }

    private static boolean inside(float[] r, float x, float y) {
        return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
    }

    /** A tap: answers when it hits a button. Returns the answer so far. */
    public Answer tap(float x, float y, float viewW) {
        if (answer != Answer.NONE) return answer;
        if (inside(yesRect(viewW), x, y)) answer = Answer.YES;
        else if (inside(noRect(viewW), x, y)) answer = Answer.NO;
        return answer;
    }

    public void update(float dt) {
        if (answer != Answer.NONE) return;
        time += dt;
        if (time >= IDLE_LIMIT) answer = Answer.NO;
    }

    public Answer answer() {
        return answer;
    }

    public boolean decided() {
        return answer != Answer.NONE;
    }
}
