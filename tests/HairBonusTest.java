package com.g12k.papai;

/** Comb the hair bonus: the contract every bonus follows, plus the rules of the tufts and the comb. */
public final class HairBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("hair", HairBonus::new);
        combingFlattensATuftInTwoStrokes(k);
        combingAwayFromTheHairDoesNothing(k);
        tuftsAreRandomAndCountedRight(k);
        k.finish("HairBonusTest");
    }

    static void combingFlattensATuftInTwoStrokes(BonusKit k) {
        HairBonus b = new HairBonus(BonusKit.game(320), 7);
        HairBonus.Tuft t = b.tufts[0];
        float p0 = b.progress();
        b.onDown(b.midX(t), b.midY(t));
        for (int n = 0; n < 80 && t.strokes > 0; n++) {
            float x = b.midX(t) + (n % 2 == 0 ? 6 : -6), y = b.midY(t);
            b.onMove(x, y);
            b.update(BonusKit.DT);
        }
        b.onUp(b.midX(t), b.midY(t));
        k.check(t.strokes == 0, "combing back and forth over a tuft flattens it");
        k.check(b.progress() > p0, "a flat tuft moves the progress bar");
        k.check(t.spark > 0, "a tuft that becomes flat sparkles");
    }

    static void combingAwayFromTheHairDoesNothing(BonusKit k) {
        HairBonus b = new HairBonus(BonusKit.game(320), 7);
        b.onDown(10, 170);
        for (int n = 0; n < 80; n++) b.onMove(10 + (n % 2) * 6, 170);
        b.onUp(10, 170);
        k.check(b.progress() == 0, "combing far from the hair does nothing");
    }

    static void tuftsAreRandomAndCountedRight(BonusKit k) {
        boolean allInRange = true;
        int firstDifferent = 0;
        float firstX = -1;
        for (long seed = 1; seed <= 5; seed++) {
            HairBonus b = new HairBonus(BonusKit.game(320), seed);
            if (b.tufts.length < HairBonus.MIN_TUFTS || b.tufts.length > HairBonus.MAX_TUFTS) allInRange = false;
            float x = b.tufts[0].baseX;
            if (firstX < 0) firstX = x;
            else if (x != firstX) firstDifferent++;
        }
        k.check(allInRange, "every seed gives 8 to 12 tufts");
        k.check(firstDifferent > 0, "different seeds place the tufts at different random angles");
    }
}
