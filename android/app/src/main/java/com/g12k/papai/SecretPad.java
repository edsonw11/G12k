package com.g12k.papai;

/**
 * A secret pad of the chapter map: a small door hanging off the path next to the run node that gave the key (SecretKeys:
 * the word of that run was completed). It shows only after the key and never locks anything: the main path does not need
 * it. Entering it plays one random bonus from the POP and learning pool (Bonuses.SECRET), then a star and extra coins; it
 * can be played again. No Android classes.
 */
final class SecretPad {
    /** The marker counts as next to the door when it is this close to the anchor node (path units). */
    static final float NEAR = 0.6f;
    /** How long the door takes to pop out when the key is earned. */
    static final float REVEAL_TIME = 1.2f;
    /** Extra coins for a bonus played behind the door (the node coins come on top). */
    static final int COINS = 8;

    /** The run node the door hangs next to (it holds the key). */
    final int anchor;
    /** The door was entered and finished once: it keeps a star. */
    boolean opened;
    /** Seconds since the door appeared (REVEAL_TIME and more: fully there). */
    float reveal = REVEAL_TIME;

    SecretPad(int anchor, boolean opened) {
        this.anchor = anchor;
        this.opened = opened;
    }

    /** True when the marker (path position) stands next to the door, so a tap on it goes in. */
    boolean near(float pos) {
        return Math.abs(pos - anchor) <= NEAR;
    }

    /** True while the door is still popping out. */
    boolean revealing() {
        return reveal < REVEAL_TIME;
    }

    /** What the door opens: only a bonus of the secret pool, never a stage (Game.strict uses it). */
    boolean announces(boolean isStage, int kind) {
        return !isStage && Bonuses.in(Bonuses.SECRET, kind);
    }
}
