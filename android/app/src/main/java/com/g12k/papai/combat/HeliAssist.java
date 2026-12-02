package com.g12k.papai.combat;

/**
 * One thumb assist for the helicopter: rules only, no Android classes. When the child has not fired for IDLE_AFTER
 * seconds the helicopter fires for them, but only when there is a target in front and not faster than INTERVAL. Any
 * shot of the child (a tap on the fire zone or on a target) switches the assist off again. The assist shots never
 * count as the child firing, so the assist keeps going until the child really fires.
 */
public final class HeliAssist {
    public static final float IDLE_AFTER = 5f;
    public static final float INTERVAL = 1.2f;

    private float sinceChild, sinceAssist = INTERVAL;
    private int assistShots;

    /** Time passes (call it only while the child can shoot). */
    public void update(float dt) {
        sinceChild += dt;
        sinceAssist += dt;
    }

    /** The child fired by hand: the assist waits again. */
    public void childFired() {
        sinceChild = 0f;
    }

    /** True while the child has not fired for IDLE_AFTER seconds (the assist flag). */
    public boolean active() {
        return sinceChild >= IDLE_AFTER;
    }

    /** True once when the assist should fire now: active, a target in front, the gun ready and the interval over. */
    public boolean shouldFire(boolean gunReady, boolean targetInFront) {
        if (!active() || !gunReady || !targetInFront || sinceAssist < INTERVAL) return false;
        sinceAssist = 0f;
        assistShots++;
        return true;
    }

    public int assistShots() {
        return assistShots;
    }

    /** Back to the start (a new screen). */
    public void reset() {
        sinceChild = 0f;
        sinceAssist = INTERVAL;
    }
}
