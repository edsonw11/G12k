package com.g12k.papai;

/**
 * What the child did in the node being played, for the clear card: coins gained, hits taken, photos. Coins are seen by
 * watching the coin counter (so the stages and the cars count too, with no hook inside them). No Android classes.
 */
final class RunTally {
    int gained, hits, photos;
    private int last;
    private boolean started;

    void begin(int coinsNow) {
        gained = 0;
        hits = 0;
        photos = 0;
        last = coinsNow;
        started = true;
    }

    boolean started() {
        return started;
    }

    void stop() {
        started = false;
    }

    /** Called every frame with the coin counter: a rise is coins gained; a fall is a hit when the screen has no own hit count. */
    void observe(int coinsNow, boolean dropsAreHits) {
        if (!started) return;
        if (coinsNow > last) gained += coinsNow - last;
        else if (coinsNow < last && dropsAreHits) hits++;
        last = coinsNow;
    }

    /** A hit counted by the rules themselves (a bump on foot, even with no coin to lose). */
    void hit() {
        if (started) hits++;
    }
}
