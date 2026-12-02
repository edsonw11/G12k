package com.g12k.papai.input;

/**
 * The charge of a jump: hold the button to charge, release to jump. A quick tap gives a small hop (MIN_POWER), a full hold
 * gives the whole jump (1). The power multiplies the jump speed. No Android classes.
 */
public final class JumpCharge {
    public static final float MIN_POWER = 0.6f, FULL_T = 0.35f;

    private boolean charging;
    private float held;

    public void start() {
        charging = true;
        held = 0;
    }

    public void tick(float dt) {
        if (charging) held = Math.min(FULL_T, held + dt);
    }

    public boolean charging() {
        return charging;
    }

    /** 0..1: how full the charge bar is. */
    public float fill() {
        return charging ? held / FULL_T : 0;
    }

    /** Releases the charge: the jump power MIN_POWER..1, and the charge resets. 0 when nothing was charging. */
    public float release() {
        if (!charging) return 0;
        float power = MIN_POWER + (1 - MIN_POWER) * (held / FULL_T);
        cancel();
        return power;
    }

    public void cancel() {
        charging = false;
        held = 0;
    }
}
