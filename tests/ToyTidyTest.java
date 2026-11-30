package com.g12k.papai;

import java.util.Random;

/** Toys on the floor go into the box when tapped; the cat spot reacts with a cooldown. */
public final class ToyTidyTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        ToyTidy t = new ToyTidy(new Random(5), 100, 168);
        k.check(t.tidiedCount() == 0 && !t.allTidy() && t.fraction() == 0f, "nothing is tidy at the start");
        boolean spread = true;
        for (int i = 1; i < ToyTidy.COUNT; i++) spread &= t.x[i] - t.x[i - 1] > 30f;
        k.check(spread, "toys lie apart so a finger picks one");
        k.check(t.tap(5, 5) == -1, "a tap far from every toy does nothing");
        int i0 = t.tap(t.x[0] + 4, t.y[0] - 3);
        k.check(i0 == 0 && t.tidied(0) && t.tidiedCount() == 1, "a tap on a toy tidies it");
        k.check(t.tap(t.x[0], t.y[0]) == -1, "the same toy cannot be tidied twice");
        float x0 = t.drawX(0);
        for (int i = 0; i < 20; i++) t.tick(0.02f);
        k.check(t.drawX(0) < x0 && t.drawY(0) < t.y[0], "the toy hops towards the box");
        for (int i = 0; i < 60; i++) t.tick(0.02f);
        k.check(!t.visible(0) && Math.abs(t.drawX(0) - t.boxX) < 0.01f, "the toy ends inside the box");
        float[] n = t.next();
        k.check(n != null && Math.abs(n[0] - t.x[1]) < 0.01f, "the hint points at the next toy");
        t.help();
        t.help();
        k.check(t.allTidy() && t.next() == null && t.fraction() == 1f, "help tidies the rest");
        TapSpot cat = new TapSpot(50, 50, 14, 1f);
        k.check(!cat.tap(100, 100) && cat.taps == 0, "a miss does not touch the cat");
        k.check(cat.tap(52, 48) && cat.taps == 1 && cat.reacting(0.5f), "a tap on the cat counts");
        k.check(!cat.tap(52, 48) && cat.taps == 1, "the cat needs a moment between taps");
        for (int i = 0; i < 60; i++) cat.tick(0.02f);
        k.check(cat.tap(52, 48) && cat.taps == 2 && !cat.reacting(0.0f), "after the cooldown it reacts again");
        k.finish("ToyTidyTest");
    }
}
