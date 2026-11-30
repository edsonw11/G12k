package com.g12k.papai;

/** What a toy hit costs in the bottle climb: a few coins and, at first, one plank back. Kind: it never ends the stage. */
final class BottlePenalty {
    /** Coins lost per hit, and the number of hits that also push the companion one plank down; later hits only cost coins. */
    static final int COIN_LOSS = 2, FALLS_ALLOWED = 3;

    private BottlePenalty() {
    }

    /** Coins taken away: never more than the child holds, so the total never goes below zero. */
    static int coinsLost(int coins) {
        return Math.max(0, Math.min(COIN_LOSS, coins));
    }

    /** True when this hit (hitNumber counts from 1) sends the companion one plank down: needs a plank below. */
    static boolean fallsBack(int floor, int hitNumber) {
        return floor > 0 && hitNumber <= FALLS_ALLOWED;
    }
}
