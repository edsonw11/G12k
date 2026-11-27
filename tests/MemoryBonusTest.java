package com.g12k.papai;

/** Memory bonus: the pair rules, the peek at the start, the reward. */
public final class MemoryBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("memory", MemoryBonus::new);
        sizeAndLayout(k);
        pairStaysUp(k);
        mismatchFlipsBack(k);
        peekBlocksTaps(k);
        helpFindsAPair(k);
        k.check(new MemoryBonus(BonusKit.game(320), 1).reward() == Game.POWER_MAGNET, "the reward is the coin magnet");
        k.finish("MemoryBonusTest");
    }

    static void run(Bonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static void tap(MemoryBonus b, int i) {
        b.onDown(b.cardX(i) + MemoryBonus.CARD_W / 2f, b.cardY(i) + MemoryBonus.CARD_H / 2f);
        b.onUp(0, 0);
    }

    static int partner(MemoryBonus b, int i) {
        for (int j = 0; j < b.n; j++) if (j != i && b.sym[j] == b.sym[i]) return j;
        return -1;
    }

    static int stranger(MemoryBonus b, int i) {
        for (int j = 0; j < b.n; j++) if (b.sym[j] != b.sym[i]) return j;
        return -1;
    }

    static void sizeAndLayout(BonusKit k) {
        k.check(new MemoryBonus(BonusKit.game(240), 3).n == 6, "6 cards on a narrow screen");
        k.check(new MemoryBonus(BonusKit.game(420), 3).n == 8, "8 cards on a wide screen");
        boolean fits = true;
        for (int w : new int[]{240, 320, 420}) {
            MemoryBonus b = new MemoryBonus(BonusKit.game(w), 5);
            for (int i = 0; i < b.n; i++) {
                if (b.cardX(i) < 0 || b.cardX(i) + MemoryBonus.CARD_W > w || b.cardY(i) < Bonus.TOP || b.cardY(i) + MemoryBonus.CARD_H > Game.H) fits = false;
            }
        }
        k.check(fits && MemoryBonus.CARD_W >= 28 && MemoryBonus.CARD_H >= 34, "cards fit the screen and are big");
        MemoryBonus b = new MemoryBonus(BonusKit.game(320), 9);
        int[] count = new int[MemoryBonus.SYMBOLS];
        for (int s : b.sym) count[s]++;
        boolean pairs = true;
        for (int cnt : count) if (cnt != 0 && cnt != 2) pairs = false;
        k.check(pairs, "every picture appears exactly twice");
    }

    static void pairStaysUp(BonusKit k) {
        MemoryBonus b = new MemoryBonus(BonusKit.game(320), 7);
        run(b, 2.5f);
        k.check(!b.faceUp(0), "cards are face down after the peek");
        tap(b, 0);
        k.check(b.faceUp(0) && b.progress() == 0, "the first tap turns a card up");
        int p = partner(b, 0);
        tap(b, p);
        run(b, 3f);
        k.check(b.matched[0] && b.matched[p] && b.faceUp(0) && b.faceUp(p), "a pair stays face up");
        k.check(b.progress() == 1f / b.pairs(), "a pair moves the progress bar");
    }

    static void mismatchFlipsBack(BonusKit k) {
        MemoryBonus b = new MemoryBonus(BonusKit.game(320), 7);
        run(b, 2.5f);
        int s = stranger(b, 0);
        tap(b, 0);
        tap(b, s);
        run(b, 0.5f);
        k.check(b.faceUp(0) && b.faceUp(s), "a wrong pair stays visible for a while");
        run(b, 0.6f);
        k.check(!b.faceUp(0) && !b.faceUp(s) && b.progress() == 0, "a wrong pair flips back, no progress");
        k.check(b.game.sounds.contains(Game.S_WHOOSH), "the flip back whooshes");
    }

    static void peekBlocksTaps(BonusKit k) {
        MemoryBonus b = new MemoryBonus(BonusKit.game(240), 2);
        k.check(b.faceUp(0) && b.faceUp(5), "all cards are face up at the start");
        tap(b, 0);
        k.check(b.first < 0, "taps during the peek do nothing");
    }

    static void helpFindsAPair(BonusKit k) {
        MemoryBonus b = new MemoryBonus(BonusKit.game(240), 4);
        run(b, 2.5f);
        b.help();
        k.check(b.progress() > 0, "help flips one pair for the child");
    }
}
