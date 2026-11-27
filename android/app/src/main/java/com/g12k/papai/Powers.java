package com.g12k.papai;

/** The powers won in the bonus puzzles: the coin magnet (for some seconds) and the shield (takes a few bumps). */
final class Powers {
    static final int NONE = 0, MAGNET = 1, SHIELD = 2;
    static final float MAGNET_TIME = 25f;
    static final int SHIELD_HITS = 3;

    float magnetTime;
    int shieldHits;

    void give(int power) {
        if (power == MAGNET) magnetTime = MAGNET_TIME;
        if (power == SHIELD) shieldHits = SHIELD_HITS;
    }

    boolean magnetOn() {
        return magnetTime > 0;
    }

    /** Uses one shield hit if there is one. Returns true when the shield took the bump. */
    boolean useShield() {
        if (shieldHits <= 0) return false;
        shieldHits--;
        return true;
    }

    void update(float dt) {
        magnetTime = Math.max(0, magnetTime - dt);
    }

    void clear() {
        magnetTime = 0;
        shieldHits = 0;
    }
}
