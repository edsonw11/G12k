package com.g12k.papai;

/** Which twin of a sprite the 32 bit canvas draws: pure rule, so it can be tested without Android. */
final class HdChoice {
    private HdChoice() {
    }

    /**
     * Magnification is the real size on the screen buffer: destination size times the canvas scale divided by the
     * source size. Returns 1 (the original), 2 (the 2x twin) or 4 (the 4x twin, when the sprite is blown up more than 2x).
     */
    static int pick(float magnification) {
        if (magnification > 2f) return 4;
        if (magnification > 0.75f) return 2;
        return 1;
    }
}
