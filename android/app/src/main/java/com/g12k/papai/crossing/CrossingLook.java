package com.g12k.papai.crossing;

/** The look sideways action: it shows the cars of the street for a moment, then rests a little. No Android classes. */
public final class CrossingLook {
    public static final float LOOK_TIME = 1.8f, COOLDOWN = 0.4f, FADE = 0.25f;

    private float time, cool;

    /** Starts a look. False while one runs or the eye still rests. */
    public boolean start() {
        if (time > 0 || cool > 0) return false;
        time = LOOK_TIME;
        return true;
    }

    public void tick(float dt) {
        if (time > 0) {
            time -= dt;
            if (time <= 0) {
                time = 0;
                cool = COOLDOWN;
            }
        } else if (cool > 0) {
            cool -= dt;
        }
    }

    public boolean active() {
        return time > 0;
    }

    /** 0..1: how much of the street is shown (it fades in and out at the ends of a look). */
    public float reveal() {
        if (time <= 0) return 0;
        return Math.min(1f, Math.min(time, LOOK_TIME - time) / FADE);
    }

    public void reset() {
        time = 0;
        cool = 0;
    }
}
