package com.g12k.papai;

import java.util.Random;

/**
 * The rules of the crossing at the school gate, without cars or drawing (no Android classes):
 * the light cycle (cars green, yellow, all red, the walking man green), the pair at the curb, looking left and right,
 * GO, crossing on the zebra and the three rounds. There is no fail state: a GO on red is a gentle wobble back to the curb,
 * an idle child gets a hint hand and then the companion helps (looks for him and walks).
 */
final class TrafficLightRules {
    // the car light (the walking man is green only in WALK)
    static final int CAR_GREEN = 0, CAR_YELLOW = 1, ALL_RED = 2, WALK = 3;
    // the pair
    static final int WAIT = 0, WOBBLE = 1, CROSSING = 2, ARRIVED = 3, DONE = 4;
    // what a GO tap did
    static final int IGNORED = 0, EARLY = 1, NEED_LOOK = 2, GO = 3;
    // where the hint hand points
    static final int HINT_NONE = 0, HINT_LEFT = 1, HINT_RIGHT = 2, HINT_GO = 3;
    // events returned by tick (bit mask)
    static final int EV_LIGHT = 1, EV_WALK = 2, EV_ARRIVED = 4, EV_ROUND = 8, EV_DONE = 16, EV_ASSIST = 32, EV_LOOK = 64;

    static final int ROUNDS = 3;
    static final float YELLOW_TIME = 1.6f, ALL_RED_TIME = 0.8f, WALK_TIME = 7f, WOBBLE_TIME = 0.9f, CROSS_TIME = 3.2f,
            ARRIVE_TIME = 2.2f, FINAL_TIME = 3.4f, HINT_IDLE = 3f, ASSIST_IDLE = 12f, LOOK_TIME = 0.8f, NAGS_BEFORE_HELP = 2,
            MISSED_HELP_AFTER = 2f;

    private final Random rnd;

    int light = CAR_GREEN;
    float lightTime, greenTime;
    int state = WAIT;
    float stateTime;
    /** The round being played, from 0 up to the last one. */
    int round;
    int crossed, earlyTaps, perfectRounds;
    /** No GO on red in this round yet. */
    boolean perfect = true;
    boolean lookedLeft, lookedRight;
    /** The way the pair is looking (-1 left, 1 right) while lookTime runs. */
    int lookDir;
    float lookTime;
    float idle;
    boolean assisting;
    float assistTime;
    int nags;
    /** Walking men of this round that went by without crossing: from the second one the companion helps. */
    int missedWalks;

    TrafficLightRules(Random rnd) {
        this.rnd = rnd;
        greenTime = greenFor(0);
    }

    /** Seconds of green for the cars: short at first, longer later (more cars to count, the bus). */
    float greenFor(int r) {
        return r == 0 ? 5f + rnd.nextFloat() : 6f + rnd.nextFloat() * 2f;
    }

    boolean walkGreen() {
        return light == WALK;
    }

    /** Whole seconds shown on the walking man timer: until green while waiting, until red while walking. */
    int countdown() {
        float left;
        switch (light) {
            case CAR_GREEN: left = greenTime - lightTime + YELLOW_TIME + ALL_RED_TIME; break;
            case CAR_YELLOW: left = YELLOW_TIME - lightTime + ALL_RED_TIME; break;
            case ALL_RED: left = ALL_RED_TIME - lightTime; break;
            default: left = WALK_TIME - lightTime; break;
        }
        return Math.max(0, (int) Math.ceil(left));
    }

    /** 0..1 along the zebra while crossing, 1 once on the far side. */
    float crossT() {
        if (state == CROSSING) return Math.min(1f, stateTime / CROSS_TIME);
        return state == ARRIVED || state == DONE ? 1f : 0f;
    }

    float progress() {
        if (state == DONE) return 1f;
        float part = state == CROSSING ? crossT() * 0.9f : 0f;
        return Math.min(1f, (crossed + part) / ROUNDS);
    }

    /** 1 to 3 stars: one for every round without a GO on red (never less than one). */
    int stars() {
        return Math.max(1, perfectRounds);
    }

    boolean lastRound() {
        return round >= ROUNDS - 1;
    }

    int hint() {
        if (state != WAIT || assisting || light != WALK || idle < HINT_IDLE) return HINT_NONE;
        if (!lookedLeft) return HINT_LEFT;
        if (!lookedRight) return HINT_RIGHT;
        return HINT_GO;
    }

    /** A tap on an arrow: the pair looks that way. It counts only while the walking man is green. */
    boolean tapLook(int dir) {
        idle = 0;
        if (state != WAIT || assisting) return false;
        look(dir);
        if (light != WALK) return false;
        if (dir < 0) lookedLeft = true;
        else lookedRight = true;
        return true;
    }

    private void look(int dir) {
        lookDir = dir < 0 ? -1 : 1;
        lookTime = LOOK_TIME;
    }

    /** A tap on GO. */
    int tapGo() {
        idle = 0;
        if (state != WAIT || assisting) return IGNORED;
        if (light != WALK) {
            setState(WOBBLE);
            earlyTaps++;
            perfect = false;
            return EARLY;
        }
        if (!(lookedLeft && lookedRight)) {
            nags++;
            if (nags >= NAGS_BEFORE_HELP) startAssist(); // the companion shows how: look left, look right, go
            return NEED_LOOK;
        }
        setState(CROSSING);
        return GO;
    }

    private void startAssist() {
        assisting = true;
        assistTime = 0;
    }

    private void setState(int s) {
        state = s;
        stateTime = 0;
    }

    private void setLight(int l) {
        light = l;
        lightTime = 0;
    }

    /** One frame. zebraClear: no car on the zebra (the walking man waits for it). */
    int tick(float dt, boolean zebraClear) {
        int ev = 0;
        stateTime += dt;
        lightTime += dt;
        if (lookTime > 0) lookTime -= dt;
        if (state == WAIT) idle += dt;
        ev |= tickLight(zebraClear);
        ev |= tickPair(dt);
        return ev;
    }

    private int tickLight(boolean zebraClear) {
        switch (light) {
            case CAR_GREEN:
                if (lightTime >= greenTime) {
                    setLight(CAR_YELLOW);
                    return EV_LIGHT;
                }
                return 0;
            case CAR_YELLOW:
                if (lightTime >= YELLOW_TIME) {
                    setLight(ALL_RED);
                    return EV_LIGHT;
                }
                return 0;
            case ALL_RED:
                if (lightTime >= ALL_RED_TIME && zebraClear) {
                    setLight(WALK);
                    lookedLeft = false;
                    lookedRight = false;
                    nags = 0;
                    return EV_LIGHT | EV_WALK;
                }
                return 0;
            default:
                // the cars wait while the pair is on the zebra or the companion is helping
                boolean hold = state == CROSSING || assisting;
                if (lightTime >= WALK_TIME && !hold) {
                    if (state == WAIT) missedWalks++;
                    setLight(CAR_GREEN);
                    greenTime = greenFor(round);
                    return EV_LIGHT;
                }
                return 0;
        }
    }

    private int tickPair(float dt) {
        switch (state) {
            case WAIT: return tickWait(dt);
            case WOBBLE:
                if (stateTime >= WOBBLE_TIME) setState(WAIT);
                return 0;
            case CROSSING:
                if (stateTime >= CROSS_TIME) {
                    crossed++;
                    if (perfect) perfectRounds++;
                    setState(ARRIVED);
                    return EV_ARRIVED;
                }
                return 0;
            case ARRIVED:
                if (stateTime >= (crossed >= ROUNDS ? FINAL_TIME : ARRIVE_TIME)) {
                    if (crossed >= ROUNDS) {
                        setState(DONE);
                        return EV_DONE;
                    }
                    nextRound();
                    return EV_ROUND;
                }
                return 0;
            default:
                return 0;
        }
    }

    private int tickWait(float dt) {
        int ev = 0;
        boolean stuck = idle >= ASSIST_IDLE || (missedWalks > 0 && lightTime >= MISSED_HELP_AFTER);
        if (!assisting && light == WALK && stuck && WALK_TIME - lightTime > 1f) {
            startAssist();
            ev |= EV_ASSIST;
        }
        if (!assisting) return ev;
        if (light != WALK) { // should not happen (the walk is held), but never cross on red
            assisting = false;
            return ev;
        }
        float before = assistTime;
        assistTime += dt;
        if (before == 0 && !lookedLeft) {
            look(-1);
            lookedLeft = true;
            ev |= EV_LOOK;
        }
        if (before < LOOK_TIME && assistTime >= LOOK_TIME && !lookedRight) {
            look(1);
            lookedRight = true;
            ev |= EV_LOOK;
        }
        if (assistTime >= LOOK_TIME * 2) {
            lookedLeft = true;
            lookedRight = true;
            assisting = false;
            idle = 0;
            setState(CROSSING);
        }
        return ev;
    }

    private void nextRound() {
        round++;
        perfect = true;
        lookedLeft = false;
        lookedRight = false;
        nags = 0;
        missedWalks = 0;
        idle = 0;
        assisting = false;
        setState(WAIT);
        setLight(CAR_GREEN);
        greenTime = greenFor(round);
    }
}
