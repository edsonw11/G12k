package com.g12k.papai.combat;

/**
 * Hearts of a fighter (the boy or the boss): rules only, no Android classes. A hit costs one heart and opens a short
 * invulnerable window in which more hits do nothing. The last heart lost reports EMPTY: the caller then restarts the
 * current phase and calls refill(). Nothing here takes coins or ends a stage.
 */
public final class Hearts {
    public enum Result { IGNORED, HURT, EMPTY }

    public static final float BLINK = 1.5f;

    private final int max;
    private final float blink;
    private int hearts, lost;
    private float invulnerable;

    public Hearts(int max, float blinkSeconds) {
        this.max = max;
        this.blink = blinkSeconds;
        this.hearts = max;
    }

    public int hearts() {
        return hearts;
    }

    public int max() {
        return max;
    }

    /** Hearts lost since the start (refills do not reset it). */
    public int lost() {
        return lost;
    }

    public boolean empty() {
        return hearts == 0;
    }

    public boolean invulnerable() {
        return invulnerable > 0f;
    }

    public float blinkLeft() {
        return invulnerable;
    }

    public void update(float dt) {
        invulnerable = Math.max(0f, invulnerable - dt);
    }

    /** One hit: IGNORED while blinking or already empty, HURT when a heart goes, EMPTY when the last one goes. */
    public Result hit() {
        if (hearts == 0 || invulnerable > 0f) return Result.IGNORED;
        hearts--;
        lost++;
        if (hearts == 0) return Result.EMPTY;
        invulnerable = blink;
        return Result.HURT;
    }

    /** Back to full hearts, with a short protected window. */
    public void refill() {
        hearts = max;
        invulnerable = Math.max(blink, 1f);
    }
}
