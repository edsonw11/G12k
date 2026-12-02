package com.g12k.papai.combat;

/**
 * The gentle "no hearts left" moment of the helicopter: rules only, no Android classes. It hovers dizzy for DIZZY_T
 * seconds, then the caller refills the hearts and play continues from the same spot. Losing costs a few coins,
 * never below zero. Nothing here restarts the screen.
 */
public final class HeliDizzy {
    public static final float DIZZY_T = 1.5f;
    public static final int COIN_LOSS = 3;

    private float left;

    /** The coins lost for one dizzy moment: COIN_LOSS, but never more than the child has. */
    public static int coinLoss(int coins) {
        return Math.max(0, Math.min(COIN_LOSS, coins));
    }

    public void start() {
        left = DIZZY_T;
    }

    public void update(float dt) {
        left = Math.max(0f, left - dt);
    }

    public boolean active() {
        return left > 0f;
    }

    public float left() {
        return left;
    }
}
