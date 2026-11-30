package com.g12k.papai;

/**
 * Hearts for an action stage: rules only, no Android classes, reusable by any stage. The player starts with MAX hearts.
 * A hit costs one heart and opens a short invulnerable window (BLINK seconds) in which more hits do nothing. The last
 * heart lost reports EMPTY: the stage then restarts and calls refill(). A heart pickup heals one, never above MAX.
 * Nothing here takes coins or ends the game.
 */
final class LivesRules {
    static final int MAX = 3;
    static final float BLINK = 1.5f;      // invulnerable seconds after a hit
    static final float REFILL_T = 1.2f;   // the refill animation (hearts light up one by one)

    enum Result {IGNORED, HURT, EMPTY}

    private int hearts = MAX;
    private float invulnerable, refillLeft;
    private int lost, restarts;

    int hearts() {
        return hearts;
    }

    int lost() {
        return lost;
    }

    int restarts() {
        return restarts;
    }

    boolean empty() {
        return hearts == 0;
    }

    boolean invulnerable() {
        return invulnerable > 0f;
    }

    /** Seconds of invulnerability left (the blink). */
    float blinkLeft() {
        return invulnerable;
    }

    /** One hit: IGNORED while blinking or already empty, HURT when a heart is lost, EMPTY when the last one goes. */
    Result hit() {
        if (hearts == 0 || invulnerable > 0f) return Result.IGNORED;
        hearts--;
        lost++;
        if (hearts == 0) return Result.EMPTY;
        invulnerable = BLINK;
        return Result.HURT;
    }

    /** A heart pickup: true when it healed (below MAX and not empty), false when the hearts were full. */
    boolean heal() {
        if (hearts == 0 || hearts >= MAX) return false;
        hearts++;
        return true;
    }

    /** After a restart: full hearts, no blink, and the refill animation starts. */
    void refill() {
        hearts = MAX;
        invulnerable = 0f;
        refillLeft = REFILL_T;
        restarts++;
    }

    /** 0..1: how far the refill animation is (1 when not refilling). */
    float refillProgress() {
        return refillLeft <= 0f ? 1f : 1f - refillLeft / REFILL_T;
    }

    boolean refilling() {
        return refillLeft > 0f;
    }

    /** How many hearts are drawn right now (they light up one by one while refilling). */
    int shown() {
        if (refillLeft <= 0f) return hearts;
        return Math.min(hearts, (int) Math.ceil(refillProgress() * hearts));
    }

    void tick(float dt) {
        invulnerable = Math.max(0f, invulnerable - dt);
        refillLeft = Math.max(0f, refillLeft - dt);
    }
}
