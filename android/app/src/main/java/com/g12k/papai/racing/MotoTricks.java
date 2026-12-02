package com.g12k.papai.racing;

/**
 * The fun rules of the motorbike ride, all pure: the speed feel (lines, low camera), the ramp jump, the air tricks (a flip or a
 * wheelie) that pay coins when landed cleanly, the free turbo of a boost pad and the coin arcs above the ramps.
 * A landing is never a crash: a trick that is not finished only gives a gentle stagger. No Android classes.
 */
public final class MotoTricks {
    public enum Trick { NONE, FLIP, WHEELIE }

    /** What a landing gives: coins for the clean tricks, and a short gentle stagger when a trick was cut short. */
    public static final class Landing {
        public final int coins, tricks;
        public final boolean clean;
        public final float stagger;

        Landing(int coins, int tricks, boolean clean, float stagger) {
            this.coins = coins;
            this.tricks = tricks;
            this.clean = clean;
            this.stagger = stagger;
        }
    }

    /** Upward speed of a ramp jump (the road gravity is 320): about 105 units high and 1.6 s in the air. */
    public static final float RAMP_VY = 260f;
    public static final float GRAVITY = 320f;
    public static final float MIN_TRICK_HEIGHT = 10f;  // the bike must be this high to start a trick
    public static final float FLIP_TIME = 0.55f, WHEELIE_TIME = 0.6f;
    public static final int FLIP_COINS = 3, WHEELIE_COINS = 2, COMBO_COINS = 2;
    public static final float STAGGER_TIME = 0.35f;    // a gentle slowdown after a cut short trick
    public static final float STAGGER_SPEED = 0.8f;    // speed factor while it lasts (a crash is 0.6)
    public static final float PAD_TURBO_TIME = 1.4f;   // a boost pad: a free turbo of this length
    public static final float WHEELIE_PITCH = 28f;     // degrees the nose goes up at the top of a wheelie trick
    public static final float ARC_PEAK = 62f, ARC_TOLERANCE = 28f; // coin arcs: height of the top, how low the bike may be to take one
    public static final int COURSE_CYCLE = 90;         // segments between two ramps of the ride course
    public static final int RAMP_AT = 0, ARC_FROM = 14, ARC_COINS = 9, ARC_STEP = 4, PAD_AT = 62;

    private Trick current = Trick.NONE;
    private float progress;
    private boolean flipDone, wheelieDone;
    private int done, coins;

    public void reset() {
        current = Trick.NONE;
        progress = 0;
        flipDone = wheelieDone = false;
        done = coins = 0;
    }

    /** Starts a trick in the air (high enough, none running). Returns true when it started. */
    public boolean start(Trick trick, float jumpY) {
        if (trick == Trick.NONE || current != Trick.NONE || jumpY < MIN_TRICK_HEIGHT) return false;
        if (trick == Trick.FLIP && flipDone || trick == Trick.WHEELIE && wheelieDone) return false;
        current = trick;
        progress = 0;
        return true;
    }

    /** The trick button: a flip first, then a wheelie. */
    public boolean startNext(float jumpY) {
        return start(Trick.FLIP, jumpY) || start(Trick.WHEELIE, jumpY);
    }

    /** Advances the running trick; a finished one counts for the landing. */
    public void update(float dt) {
        if (current == Trick.NONE) return;
        progress += dt / (current == Trick.FLIP ? FLIP_TIME : WHEELIE_TIME);
        if (progress < 1f) return;
        if (current == Trick.FLIP) {
            flipDone = true;
            coins += FLIP_COINS;
        } else {
            wheelieDone = true;
            coins += WHEELIE_COINS;
        }
        done++;
        current = Trick.NONE;
        progress = 0;
    }

    public Trick current() {
        return current;
    }

    public boolean running() {
        return current != Trick.NONE;
    }

    /** The roll of the bike in degrees (0 when there is no flip), smooth: it starts and ends slowly. */
    public float roll() {
        if (current != Trick.FLIP) return 0f;
        float k = progress;
        return 360f * (k * k * (3f - 2f * k));
    }

    /** How far the nose is up (0..1) during a wheelie trick. */
    public float nose() {
        return current == Trick.WHEELIE ? (float) Math.sin(Math.PI * Math.min(1f, progress)) : 0f;
    }

    /** The landing: coins for every finished trick (plus a combo when both were done), a gentle stagger for a cut short one. */
    public Landing land() {
        boolean cut = current != Trick.NONE;
        int pay = coins + (flipDone && wheelieDone ? COMBO_COINS : 0);
        Landing l = new Landing(cut ? 0 : pay, done, !cut && done > 0, cut ? STAGGER_TIME : 0f);
        reset();
        return l;
    }

    // ------------------------------------------------------------------ the speed feel

    /** Speed as a share of the top speed of the bike, 0..1. */
    public static float speed01(float speed, float top) {
        return top <= 0 ? 0f : Math.max(0f, Math.min(1f, speed / top));
    }

    /** How many speed lines at the edges: few when slow, many when fast. */
    public static int lineCount(float s01) {
        return 4 + Math.round(26f * clamp(s01));
    }

    /** The length of a speed line in units: longer with speed. */
    public static float lineLength(float s01) {
        return 6f + 30f * clamp(s01);
    }

    /** The share of the camera height at this speed: the camera sinks a little, so the road rushes by faster. */
    public static float cameraHeight(float s01) {
        return 1f - 0.22f * clamp(s01);
    }

    /** How fast the lines travel (cycles per second). */
    public static float lineRate(float s01) {
        return 1.2f + 2.6f * clamp(s01);
    }

    // ------------------------------------------------------------------ pads, ramps and arcs

    /** The free turbo time after a boost pad: it never shortens a longer turbo that is running. */
    public static float padTurbo(float boostLeft) {
        return Math.max(boostLeft, PAD_TURBO_TIME);
    }

    /** Height of coin k of an arc of n coins above a ramp: a smooth hill. */
    public static float arcLift(int k, int n) {
        if (n <= 1) return ARC_PEAK;
        return ARC_PEAK * (float) Math.sin(Math.PI * k / (n - 1));
    }

    /** True when the bike is high enough to take a coin of the arc at this lift. */
    public static boolean reaches(float jumpY, float lift) {
        return lift <= 0 || jumpY >= lift - ARC_TOLERANCE;
    }

    /** The ramp lane of cycle number c (0, 1, 2, ...): it walks across the three lanes. */
    public static int courseLane(int c) {
        return (c * 2 + 1) % 3;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
