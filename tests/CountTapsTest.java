package com.g12k.papai;

/** Counting by touch: numbers in order, never twice, complete at the required count. */
public final class CountTapsTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        CountTaps c = new CountTaps(10);
        c.reset(3);
        k.check(!c.complete() && c.fraction() == 0f, "nothing counted at first");
        k.check(c.tap(4) == 1 && c.tap(0) == 2, "the numbers follow the order of the taps, not of the places");
        k.check(c.tap(4) == 0 && c.counted == 2, "an object is counted only once");
        k.check(c.counted(0) && !c.counted(1), "counted objects are remembered");
        k.check(c.fraction() > 0.6f && c.fraction() < 0.7f, "two of three is two thirds");
        k.check(c.tap(7) == 3 && c.complete() && c.fraction() == 1f, "the third tap completes the counting");
        k.check(c.tap(2) == 0 && c.counted == 3, "no more numbers after the required count");
        k.check(c.tap(-1) == 0 && c.tap(10) == 0, "taps outside the objects do nothing");
        c.reset(0);
        k.check(c.complete() && c.fraction() == 1f && c.tap(1) == 0, "a question with nothing to count is complete at once");
        c.reset(2);
        boolean[] el = new boolean[10];
        el[3] = true;
        el[5] = true;
        k.check(c.next(el) == 3, "next points at the first eligible object");
        c.tap(3);
        k.check(c.next(el) == 5, "then the next one");
        c.tap(5);
        k.check(c.next(el) == -1, "then none");
        k.finish("CountTapsTest");
    }
}
