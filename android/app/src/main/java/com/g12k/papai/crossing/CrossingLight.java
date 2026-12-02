package com.g12k.papai.crossing;

/**
 * The traffic light of the street crossing (no Android classes, no game object). The cars see green, then yellow, then red; the
 * walkers may go while the cars are on red. The walk waits for the zebra to be clear, and it is held while the pair is on
 * the street, so the light never turns green on them. Every round is quicker than the one before.
 */
public final class CrossingLight {
    /** The color the lamp shows (also the lit lamp index from the top: red, yellow, green). */
    public static final int RED = 0, YELLOW = 1, GREEN = 2;
    /** The phases: the cars go, the cars slow down, all red until the zebra is clear, the walkers go. */
    public static final int P_GREEN = 0, P_YELLOW = 1, P_RED = 2, P_WALK = 3;
    public static final int EV_CHANGED = 1, EV_WALK = 2;
    public static final float YELLOW_TIME = 1.6f, RED_MIN = 1.0f;
    static final float[] GREEN_TIME = {5f, 4f, 3.2f};
    static final float[] WALK_TIME = {9f, 7.5f, 6.5f};
    static final float[] CAR_SPEED = {1f, 1.3f, 1.6f};

    public int phase = P_GREEN;
    public float phaseTime;
    private int round;

    public CrossingLight(int round) {
        reset(round);
    }

    /** A new street: the cars go first. */
    public void reset(int round) {
        this.round = clamp(round);
        phase = P_GREEN;
        phaseTime = 0;
    }

    private static int clamp(int round) {
        return Math.max(0, Math.min(GREEN_TIME.length - 1, round));
    }

    /** How fast the cars of the round drive, 1 for the first street. */
    public static float carSpeed(int round) {
        return CAR_SPEED[clamp(round)];
    }

    public static float greenTime(int round) {
        return GREEN_TIME[clamp(round)];
    }

    public static float walkTime(int round) {
        return WALK_TIME[clamp(round)];
    }

    /** The color of the lamp: green and yellow as they are, red for the all red and the walk. */
    public int color() {
        return phase == P_GREEN ? GREEN : phase == P_YELLOW ? YELLOW : RED;
    }

    public boolean walk() {
        return phase == P_WALK;
    }

    /** Seconds left of the walk window (0 when the walkers do not go). */
    public float walkLeft() {
        return phase == P_WALK ? Math.max(0, WALK_TIME[round] - phaseTime) : 0;
    }

    /** About how many seconds until the walkers go (0 while they go). */
    public int secondsToWalk() {
        switch (phase) {
            case P_GREEN: return (int) Math.ceil(GREEN_TIME[round] - phaseTime + YELLOW_TIME + RED_MIN);
            case P_YELLOW: return (int) Math.ceil(YELLOW_TIME - phaseTime + RED_MIN);
            case P_RED: return (int) Math.ceil(Math.max(0, RED_MIN - phaseTime));
            default: return 0;
        }
    }

    /** One frame. zebraClear: no car on the zebra. hold: the pair is on the street (the walk lasts). Returns EV_ flags. */
    public int tick(float dt, boolean zebraClear, boolean hold) {
        phaseTime += dt;
        switch (phase) {
            case P_GREEN:
                if (phaseTime >= GREEN_TIME[round]) return go(P_YELLOW, 0);
                return 0;
            case P_YELLOW:
                if (phaseTime >= YELLOW_TIME) return go(P_RED, 0);
                return 0;
            case P_RED:
                if (phaseTime >= RED_MIN && zebraClear) return go(P_WALK, EV_WALK);
                return 0;
            default:
                if (phaseTime >= WALK_TIME[round] && !hold) return go(P_GREEN, 0);
                return 0;
        }
    }

    private int go(int next, int extra) {
        phase = next;
        phaseTime = 0;
        return EV_CHANGED | extra;
    }
}
