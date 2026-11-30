package com.g12k.papai;

/**
 * What a level clear card shows: stars, coins, letters, photos. Always at least one star (finishing is enough).
 * Star 1: finished. Star 2: enough coins (or half of the letters). Star 3: at most one hit. Bonus star: the whole word
 * was collected. So the best is 4 stars, and an idle child still gets 1. No Android classes.
 */
final class LevelResult {
    static final int MAX_STARS = 4;
    static final int HITS_FOR_STAR = 1;

    final int coins, coinGoal, lettersGot, lettersTotal, hits, photos;

    LevelResult(int coins, int coinGoal, int lettersGot, int lettersTotal, int hits, int photos) {
        this.coins = Math.max(0, coins);
        this.coinGoal = Math.max(1, coinGoal);
        this.lettersTotal = Math.max(0, lettersTotal);
        this.lettersGot = Math.max(0, Math.min(this.lettersTotal, lettersGot));
        this.hits = Math.max(0, hits);
        this.photos = Math.max(0, photos);
    }

    boolean wordComplete() {
        return lettersTotal > 0 && lettersGot == lettersTotal;
    }

    boolean coinStar() {
        return coins >= coinGoal || (lettersTotal > 0 && lettersGot * 2 >= lettersTotal);
    }

    boolean cleanStar() {
        return hits <= HITS_FOR_STAR;
    }

    /** 1 to 4. */
    int stars() {
        return 1 + (coinStar() ? 1 : 0) + (cleanStar() ? 1 : 0) + (wordComplete() ? 1 : 0);
    }
}
