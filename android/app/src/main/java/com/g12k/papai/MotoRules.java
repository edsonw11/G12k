package com.g12k.papai;

/**
 * The rules of the motorbike ride, kept apart from the road: a hop (tap) that clears low things, a wheelie boost on a held
 * button that is short and then needs a rest, and a gentle crash (a few coins and a short stagger, never a restart).
 * No Android classes.
 */
final class MotoRules {
    /** Upward speed of a hop (the road gravity is 320): about 35 units high and 0.9 s in the air. */
    static final float HOP_VY = 150f;
    static final float HOP_GAP = 0.25f;           // seconds between two hops
    static final float BOOST_TIME = 1.3f;         // the wheelie boost lasts this long at most
    static final float COOLDOWN = 2.4f;           // the rest after a full boost
    static final float COOLDOWN_MIN = 0.5f;       // the rest after a very short boost
    static final float BOOST_SPEED = 1.3f;        // speed factor while boosting
    static final float STAGGER = 0.6f;            // seconds of wobble after a crash (a car wobbles 0.9)
    static final float STAGGER_SPEED = 0.6f;      // speed factor while wobbling (a car slows to 0.45)
    static final int CRASH_COIN_LOSS = 3;
    static final float LOW_CLEAR = 4f, TALL_CLEAR = 10f; // height needed to pass a low thing or a tall one

    private float boostLeft, cooldown, hopGap;
    private boolean boosting;

    void reset() {
        boostLeft = 0;
        cooldown = 0;
        hopGap = 0;
        boosting = false;
    }

    /** A hop is allowed on the ground, after the short gap. Returns true when the hop starts (the caller sets the speed up). */
    boolean hop(float jumpY, float jumpVy) {
        if (jumpY > 0 || jumpVy > 0 || hopGap > 0) return false;
        hopGap = HOP_GAP;
        return true;
    }

    /** Called every frame: held is the gas button, grounded is true when the bike is on the road. */
    void update(float dt, boolean held, boolean grounded) {
        hopGap -= dt;
        if (boosting) {
            boostLeft -= dt;
            if (!held || boostLeft <= 0) stopBoost();
        } else if (cooldown > 0) {
            cooldown -= dt;
        } else if (held && grounded) {
            boosting = true;
            boostLeft = BOOST_TIME;
        }
    }

    private void stopBoost() {
        float used = Math.max(0f, Math.min(1f, 1f - boostLeft / BOOST_TIME));
        boosting = false;
        boostLeft = 0;
        cooldown = Math.max(COOLDOWN_MIN, COOLDOWN * used);
    }

    boolean boosting() {
        return boosting;
    }

    /** True when the boost can start right now. */
    boolean ready() {
        return !boosting && cooldown <= 0;
    }

    /** 1 while it is ready or boosting at the start, down to 0 at the end of the boost, and back up while resting. */
    float charge() {
        if (boosting) return Math.max(0f, boostLeft / BOOST_TIME);
        if (cooldown <= 0) return 1f;
        return Math.max(0f, 1f - cooldown / COOLDOWN);
    }

    float speedFactor() {
        return boosting ? BOOST_SPEED : 1f;
    }

    /** A crash ends the boost with a short rest: it never closes the ride. */
    void crash() {
        if (boosting) stopBoost();
        cooldown = Math.min(cooldown, 1f);
    }

    static int coinLoss(int coins) {
        return Math.max(0, Math.min(CRASH_COIN_LOSS, coins));
    }

    /** How high the bike must be to pass an obstacle kind (Drive.I_*): cones, logs and holes are low, the rest is tall. */
    static float clearHeight(int kind) {
        switch (kind) {
            case Drive.I_CONE:
            case Drive.I_LOG:
                return LOW_CLEAR;
            default:
                return TALL_CLEAR;
        }
    }

    static boolean clears(int kind, float jumpY) {
        return jumpY > clearHeight(kind);
    }
}
