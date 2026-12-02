package com.g12k.papai;

/**
 * How the boy moves on the motorbike, apart from the bike body: he leans a little with the bike, looks into the curve, holds the
 * bars, pulls forward on the wheelie and crouches in the air. Only the boy rides, so he sits in the middle of the seat and is
 * always fully visible from behind. Angles are degrees, lifts are screen units. No Android classes.
 */
final class MotoPose {
    // where the boy sits on the bike (screen units, y grows down): the middle of the seat
    static final float BOY_X = 0f, BOY_HIP_Y = -31f, BOY_HEAD_UP = 18f, BOY_HELMET_R = 6.4f;
    static final float SEAT_HALF_W = 7.5f; // the seat half width: the boy never sits wider than this

    static float boyHeadX() {
        return BOY_X;
    }

    static float boyHeadY() {
        return BOY_HIP_Y - BOY_HEAD_UP;
    }

    float driverLean, driverPitch, headTurn, steer, armLift, crouch;

    void reset() {
        driverLean = driverPitch = headTurn = steer = armLift = crouch = 0;
    }

    /**
     * lean is the bike lean (degrees, positive to the right), jumpY the height in the air, wheelie 0..1, time the clock of the
     * ride, wobble true while the bike staggers after a crash.
     */
    void update(float dt, float lean, float jumpY, float wheelie, float time, boolean wobble) {
        dt = Math.max(0f, Math.min(0.1f, dt));
        float wob = wobble ? (float) Math.sin(time * 28f) * 9f : 0f;
        driverLean = lean * 0.3f + wob;
        headTurn = Math.max(-1f, Math.min(1f, lean / 24f));
        steer = lean * 0.5f + wob * 0.5f;
        armLift = wheelie;
        driverPitch = -(2f + 7f * wheelie) - Math.min(jumpY, 40f) * 0.03f;
        float target = jumpY > 4f ? 1f : 0f;
        crouch += (target - crouch) * (1f - (float) Math.exp(-dt / 0.12f));
    }
}
