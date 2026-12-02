package com.g12k.papai.racing;

/** A short speed boost while the button is held, then a cooldown. Holding through the cooldown starts the next boost by itself. */
public final class BoostTimer {
    public static final float MAX = 1.2f, COOLDOWN = 3.5f, FACTOR = 1.45f;

    private boolean active;
    private float left, cool;

    /** Advances time. Returns true on the frame a boost starts. */
    public boolean tick(float dt, boolean held) {
        if (active) {
            left -= dt;
            if (left <= 0f || !held) end();
            return false;
        }
        cool = Math.max(0f, cool - dt);
        if (held && cool <= 0f) {
            active = true;
            left = MAX;
            return true;
        }
        return false;
    }

    private void end() {
        active = false;
        left = 0f;
        cool = COOLDOWN;
    }

    public boolean active() {
        return active;
    }

    /** Speed multiplier now. */
    public float factor() {
        return active ? FACTOR : 1f;
    }

    /** 0..1: how full the button is (1 is ready, it fills again during the cooldown). */
    public float ready() {
        if (active) return left / MAX;
        return 1f - cool / COOLDOWN;
    }
}
