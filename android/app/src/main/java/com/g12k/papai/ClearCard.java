package com.g12k.papai;

/**
 * The level clear card timeline: a flag drops in, the stars light up one by one, the coins count up, the letters of the
 * word show, then it waits a moment. It ends by itself (never longer than MAX seconds) and a tap on it skips ahead: the
 * first tap shows everything, the next one goes on. So a child who does nothing is never stuck. No Android classes.
 */
final class ClearCard {
    static final float FLAG_T = 0.7f, STAR_T = 0.55f, COUNT_T = 0.8f, LETTERS_T = 0.8f, HOLD_T = 1.2f, MAX = 6f;
    /** Taps before this are ignored (an early tap of the run must not skip the card). */
    static final float TAP_GUARD = 0.8f;

    final LevelResult result;
    float time;
    private boolean ended;

    ClearCard(LevelResult result) {
        this.result = result;
    }

    float starsStart() {
        return FLAG_T + 0.2f;
    }

    float countStart() {
        return starsStart() + STAR_T * result.stars();
    }

    float lettersStart() {
        return countStart() + COUNT_T;
    }

    /** When everything is shown. */
    float allShownAt() {
        return result.lettersTotal > 0 ? lettersStart() + LETTERS_T : lettersStart();
    }

    /** When the card ends by itself. */
    float endAt() {
        return Math.min(MAX, allShownAt() + HOLD_T);
    }

    void update(float dt) {
        time += dt;
    }

    /** The flag height 0..1 (it drops in with a small bounce at the end). */
    float flag() {
        return Math.max(0, Math.min(1f, time / FLAG_T));
    }

    /** Stars lit so far (0..result.stars()). */
    int starsShown() {
        if (time < starsStart()) return 0;
        return Math.min(result.stars(), 1 + (int) ((time - starsStart()) / STAR_T));
    }

    /** The coins counted so far, rising to the result. */
    int coinsShown() {
        if (time < countStart()) return 0;
        float k = Math.min(1f, (time - countStart()) / COUNT_T);
        return Math.round(result.coins * k);
    }

    /** Letters lit so far, one by one. */
    int lettersShown() {
        if (result.lettersTotal == 0 || time < lettersStart()) return 0;
        float k = Math.min(1f, (time - lettersStart()) / LETTERS_T);
        return Math.min(result.lettersGot, (int) Math.ceil(result.lettersGot * k));
    }

    boolean allShown() {
        return time >= allShownAt();
    }

    /** A tap: the first one shows everything at once, the next one ends the card. */
    void tap() {
        if (time < TAP_GUARD) return;
        if (!allShown()) time = allShownAt();
        else ended = true;
    }

    boolean done() {
        return ended || time >= endAt();
    }
}
