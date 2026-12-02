package com.g12k.papai.platform;

/**
 * One jump of the boy. A short tap makes a small hop. Holding the button a little longer keeps him rising, so the jump
 * is higher and longer, up to a cap: holding for ever is no better than holding for HOLD_MAX seconds.
 */
public final class JumpArc {
    public static final float TAKEOFF_V = 140f, GRAVITY = 420f;
    /** While held (up to HOLD_MAX seconds) the lift cancels gravity, so he keeps his speed. */
    public static final float HOLD_MAX = 0.18f;

    private float height, velocity, held;
    private boolean airborne;

    /** Starts a jump from the deck. */
    public void start() {
        airborne = true;
        height = 0;
        velocity = TAKEOFF_V;
        held = 0;
    }

    /** Starts in the middle of a jump (for a stage that was moved by hand). */
    public void startAt(float startHeight, float startVelocity) {
        start();
        height = startHeight;
        velocity = startVelocity;
    }

    /** Moves the jump forward by dt. Returns true on the step where he lands. */
    public boolean step(float dt, boolean button) {
        if (!airborne) return false;
        float g = GRAVITY;
        if (button && held < HOLD_MAX && velocity > 0) {
            held += Math.min(dt, HOLD_MAX - held);
            g = 0;
        }
        velocity -= g * dt;
        height += velocity * dt;
        if (height <= 0) {
            height = 0;
            velocity = 0;
            airborne = false;
            return true;
        }
        return false;
    }

    public boolean airborne() {
        return airborne;
    }

    public float height() {
        return height;
    }

    public float velocity() {
        return velocity;
    }

    /** Peak height of a jump where the button is held for this many seconds. */
    public static float peak(float holdSeconds) {
        JumpArc a = new JumpArc();
        a.start();
        float top = 0;
        for (float t = 0; a.airborne(); t += 0.001f) {
            a.step(0.001f, t < holdSeconds);
            top = Math.max(top, a.height());
        }
        return top;
    }

    /** How far he travels forward in a jump (hold in seconds, speed in pixels per second in the air). */
    public static float distance(float holdSeconds, float airSpeed) {
        JumpArc a = new JumpArc();
        a.start();
        float t = 0;
        while (a.airborne()) {
            a.step(0.001f, t < holdSeconds);
            t += 0.001f;
        }
        return t * airSpeed;
    }
}
