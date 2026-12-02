package com.g12k.papai;

/**
 * Where the language chip of the title screen goes, in virtual pixels: top right, left of the sound button and of the place the exit chip takes while playing.
 * At least 7 mm tall (1 vpx = 0.353 mm) and MIN_GAP away from the sound button. No Android classes.
 */
final class LanguageChipLayout {
    static final float W = 26f, H = 20f, TOP = 3f;

    private LanguageChipLayout() {
    }

    /** {x, y, w, h}: the sound button starts at viewW - safeR - 26 and the exit chip (20 wide, 22 further left) at viewW - safeR - 48: this one ends MIN_GAP before that. */
    static float[] rect(int viewW, int safeR) {
        return new float[]{viewW - safeR - 48 - ChoiceLayout.MIN_GAP - W, TOP, W, H};
    }
}
