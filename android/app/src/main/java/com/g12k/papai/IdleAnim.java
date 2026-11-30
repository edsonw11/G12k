package com.g12k.papai;

/** The little shows the boy and his companion put on when the map is left alone (no Android classes). */
enum IdleAnim {
    SOMERSAULT(1.0f, false),
    SPIN_JUMP(0.9f, false),
    DANCE(1.8f, false),
    WAVE(1.4f, false),
    STRETCH(1.4f, false),
    LOOK_AROUND(1.6f, false),
    FOOT_TAP(1.5f, false),
    /** Only in the night chapters. */
    YAWN(1.8f, true);

    /** Seconds the animation lasts. */
    final float duration;
    final boolean nightOnly;

    IdleAnim(float duration, boolean nightOnly) {
        this.duration = duration;
        this.nightOnly = nightOnly;
    }
}
