package com.g12k.papai.platform;

/**
 * How a moving plank behaves: a pure function of the plank index, the time and the bridge seed. A moving plank slides a few
 * pixels side to side, then tilts down for a moment (the child cannot stand on it), then comes back up. The cycle is slow
 * enough to see it coming: the tilt starts gently, so there is a warning before the plank is really gone.
 */
public final class PlankMotion {
    /** Seconds of one full cycle. */
    public static final float PERIOD = 3.6f;
    /** Fraction of the cycle where the plank starts tilting, where it is fully down, and where it comes back. */
    static final float TILT_START = 0.55f, DOWN_START = 0.70f, UP_START = 0.85f;
    /** The plank holds a person while it is tilted less than this. */
    public static final float HOLD_LIMIT = 0.5f;
    /** Sideways slide in pixels, at most. */
    public static final float SLIDE = 3f;

    private PlankMotion() {
    }

    /** Where the plank is in its cycle, 0..1 (every plank has its own start so they do not move together). */
    public static float phase(int index, float time, long seed) {
        float offset = (((index * 7919L) ^ (seed * 104729L)) & 1023) / 1024f;
        float p = (time / PERIOD + offset) % 1f;
        return p < 0 ? p + 1 : p;
    }

    /** 0 flat, 1 fully tilted down. */
    public static float tilt(int index, float time, long seed) {
        float p = phase(index, time, seed);
        if (p < TILT_START) return 0;
        if (p < DOWN_START) return (p - TILT_START) / (DOWN_START - TILT_START);
        if (p < UP_START) return 1;
        return 1 - (p - UP_START) / (1 - UP_START);
    }

    /** Sideways offset in pixels, -SLIDE..SLIDE. */
    public static float slide(int index, float time, long seed) {
        return SLIDE * (float) Math.sin(phase(index, time, seed) * 2 * Math.PI);
    }

    /** True while the plank can be stood on. */
    public static boolean holds(int index, float time, long seed) {
        return tilt(index, time, seed) < HOLD_LIMIT;
    }
}
