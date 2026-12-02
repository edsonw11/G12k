package com.g12k.papai.crossing;

/**
 * The rules of the street crossing (no Android classes, no game object). The pair stands at the near curb and the child walks it
 * with the stick toward the far side. Stepping onto the street is safe only while the walkers have their light and no car
 * is near; otherwise the pair bumps gently back to the curb with a hint (no fail state, only a retry). Three streets, each
 * with quicker cars and a shorter walk; crossing all of them completes the stage. An idle child is helped across.
 */
public final class CrossingRules {
    public static final int ROUNDS = 3;
    public static final int PLAY = 0, BUMPED = 1, ARRIVED = 2, DONE = 3;
    public static final int R_NONE = 0, R_LIGHT = 1, R_CAR = 2;
    public static final int EV_LIGHT = 1, EV_WALK = 2, EV_BUMP = 4, EV_ARRIVED = 8, EV_ROUND = 16, EV_DONE = 32, EV_ASSIST = 64, EV_LOOK = 128;
    /** No car near: the threat distance then. */
    public static final float NO_THREAT = Float.MAX_VALUE;
    /** A car closer than this (in px, to the zebra) is a danger; the pair speed in streets per second; where the street starts. */
    public static final float DANGER = 110f, SPEED = 0.3f, STEP_OFF = 0.04f;
    public static final float BUMP_TIME = 1.1f, ARRIVE_TIME = 2f, FINAL_TIME = 3f, ASSIST_IDLE = 4f;

    public final CrossingLight light = new CrossingLight(0);
    public final CrossingLook look = new CrossingLook();
    public int state = PLAY;
    public int round;
    public int crossed, perfectRounds, bumps, bumpReason;
    /** How far the pair is along the street, 0 at the near curb, 1 at the far side. */
    public float t;
    public float stateTime;
    public boolean assisting, looked, perfect = true;
    private float bumpFrom, idle;
    private boolean lateDue, lateSent;

    /** The decision of a step onto the street: the walkers must have their light and no car may be near. */
    public static boolean isSafe(boolean walkLight, float threat) {
        return walkLight && threat >= DANGER;
    }

    /** The lane of the street the pair stands in at t: 0 the near lane, 1 the far lane, -1 on a curb or the middle line. */
    public static int laneAt(float t) {
        if (t >= 0.17f && t <= 0.40f) return 0;
        if (t >= 0.52f && t <= 0.80f) return 1;
        return -1;
    }

    /** The child pressed the look button. */
    public boolean lookAround() {
        if (state != PLAY || !look.start()) return false;
        looked = true;
        return true;
    }

    /** True once at the start of a walk (from the second street on): one late car runs the red light. */
    public boolean lateCarDue() {
        return lateDue;
    }

    public void lateCarSent() {
        lateDue = false;
        lateSent = true;
    }

    /** True when the child may walk now. */
    public boolean walkLight() {
        return light.walk();
    }

    public float progress() {
        if (state == DONE) return 1f;
        return Math.min(0.999f, (crossed + (state == ARRIVED ? 0 : t)) / ROUNDS);
    }

    public int stars() {
        return Math.max(1, perfectRounds);
    }

    /**
     * One frame. forward: the stick pushed up, -1..1. threat: the distance of the nearest car coming (NO_THREAT when none).
     * zebraClear: no car on the zebra. hit: a car is on the zebra in the lane the pair stands in. Returns EV_ flags.
     */
    public int tick(float dt, float forward, float threat, boolean zebraClear, boolean hit) {
        int ev = 0;
        stateTime += dt;
        look.tick(dt);
        if (state == PLAY || state == BUMPED) ev |= tickLight(dt, zebraClear);
        switch (state) {
            case PLAY: return ev | tickPlay(dt, forward, threat, hit);
            case BUMPED:
                float k = Math.min(1f, stateTime / BUMP_TIME);
                t = bumpFrom * (1 - k * k);
                if (stateTime >= BUMP_TIME) {
                    t = 0;
                    setState(PLAY);
                }
                return ev;
            case ARRIVED:
                if (stateTime >= (crossed >= ROUNDS ? FINAL_TIME : ARRIVE_TIME)) {
                    if (crossed >= ROUNDS) {
                        setState(DONE);
                        return ev | EV_DONE;
                    }
                    nextRound();
                    return ev | EV_ROUND;
                }
                return ev;
            default:
                return ev;
        }
    }

    private int tickLight(float dt, boolean zebraClear) {
        boolean hold = state == PLAY && t >= STEP_OFF;
        boolean wasWalk = light.walk();
        int le = light.tick(dt, zebraClear, hold);
        int ev = 0;
        if ((le & CrossingLight.EV_CHANGED) != 0) ev |= EV_LIGHT;
        if ((le & CrossingLight.EV_WALK) != 0) {
            ev |= EV_WALK;
            idle = 0;
            lateDue = round >= 1 && !lateSent;
        }
        if (wasWalk && !light.walk()) idle = 0;
        return ev;
    }

    private int tickPlay(float dt, float forward, float threat, boolean hit) {
        int ev = 0;
        float f = assisting ? 1f : Math.max(-1f, Math.min(1f, forward));
        if (!assisting) {
            if (Math.abs(f) < 0.05f && light.walk()) idle += dt;
            else idle = 0;
            boolean room = t >= STEP_OFF || light.walkLeft() > 1f;
            boolean clear = t >= STEP_OFF || isSafe(true, threat);
            if (idle >= ASSIST_IDLE && light.walk() && room && clear) {
                assisting = true;
                look.start();
                looked = true;
                ev |= EV_ASSIST | EV_LOOK;
            }
        }
        float before = t;
        t = Math.max(0f, Math.min(1f, t + f * SPEED * dt));
        if (before < STEP_OFF && t >= STEP_OFF && !isSafe(light.walk(), threat)) {
            return ev | bump(light.walk() ? R_CAR : R_LIGHT);
        }
        if (t > STEP_OFF && hit && laneAt(t) >= 0) return ev | bump(R_CAR);
        if (t >= 1f) {
            t = 1f;
            crossed++;
            if (perfect && looked) perfectRounds++;
            assisting = false;
            setState(ARRIVED);
            return ev | EV_ARRIVED;
        }
        return ev;
    }

    private int bump(int reason) {
        bumps++;
        bumpReason = reason;
        perfect = false;
        assisting = false;
        idle = 0;
        bumpFrom = t;
        setState(BUMPED);
        return EV_BUMP;
    }

    private void setState(int s) {
        state = s;
        stateTime = 0;
    }

    private void nextRound() {
        round++;
        t = 0;
        perfect = true;
        looked = false;
        idle = 0;
        lateDue = false;
        lateSent = false;
        look.reset();
        light.reset(round);
        setState(PLAY);
    }
}
