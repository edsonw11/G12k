package com.g12k.papai;

/** When each person blinks: every one has their own period and phase, so the family never blinks together. */
final class Blink {
    private Blink() {
    }

    private static final float CYCLE = 4.2f, SLOT = 0.42f, LENGTH = 0.12f;

    /**
     * who is a Game.C_* value, or -1 for the boy. Every 4.2 s each person blinks once, inside their own 0.42 s slot of the
     * cycle and at a jittered moment of it, so no two people ever blink at the same time. A blink lasts 0.12 s.
     */
    static boolean closed(float time, int who) {
        int slot = who < 0 ? 9 : Math.min(who, 8);
        int cycle = (int) (time / CYCLE);
        float jitter = ((cycle * 7 + slot * 13) % 10) / 10f * (SLOT - LENGTH);
        float at = time - cycle * CYCLE - (slot * SLOT + jitter);
        return at >= 0 && at < LENGTH;
    }
}
