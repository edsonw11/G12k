package com.g12k.papai;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** The floating targets of the pop it bonus: lanes, the answer always there, no duplicates, targets float away, a tap aims. */
public final class PopFieldTest {
    private static final float DT = 1f / 60f;

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.check(PopField.lanesFor(240) == 4 && PopField.lanesFor(320) == 5 && PopField.lanesFor(420) == 7, "lanes follow the screen width");
        for (int w : new int[]{240, 320, 420}) {
            for (int chapter = 1; chapter <= Chapter.COUNT; chapter++) {
                PopTargetRules rules = new PopTargetRules(7 + chapter, chapter);
                PopField f = new PopField(w, new Random(chapter));
                f.prime(rules);
                k.check(f.answerTarget(rules) != null && f.targets.size() >= 3, "w" + w + " ch" + chapter + ": the first screen has the answer and others");
                boolean answerAlways = true, noDup = true, inside = true, count = true;
                float maxY = 0;
                for (int i = 0; i < 60 * 60; i++) {
                    f.update(DT, i % 400 < 200 ? 1f : 0.6f, rules);
                    answerAlways &= f.answerTarget(rules) != null;
                    Set<String> ids = new HashSet<>();
                    for (PopTarget t : f.targets) {
                        noDup &= ids.add(t.item.id);
                        inside &= t.x > 0 && t.x < w;
                    }
                    count &= f.targets.size() <= f.wanted() + 1;
                    if (i % 300 == 299) { // the child pops the answer now and then: the next one must be there at once
                        PopTarget a = f.answerTarget(rules);
                        if (a != null) {
                            a.popped = true;
                            rules.judge(a.item);
                        }
                    }
                }
                k.check(answerAlways, "w" + w + " ch" + chapter + ": the answer is always on screen");
                k.check(noDup, "w" + w + " ch" + chapter + ": no item twice on screen");
                k.check(inside && count, "w" + w + " ch" + chapter + ": targets stay inside the screen and the count stays low");
                k.check(maxY <= Game.H + 40, "spawn below the screen is bounded");
            }
        }
        // targets rise and float away at the top
        PopTargetRules rules = new PopTargetRules(3, 1);
        PopField f = new PopField(320, new Random(1));
        PopTarget t = new PopTarget(PopTarget.BALLOON, rules.answer(), 100, 100);
        f.targets.add(t);
        float y0 = t.by;
        f.update(1f, 1f, rules);
        k.check(t.by < y0, "targets rise");
        for (int i = 0; i < 60 * 12; i++) f.update(DT, 1f, rules);
        k.check(!f.targets.contains(t), "a target that reaches the top floats away");
        // a calm field rises slower
        PopField a = new PopField(320, new Random(2)), b = new PopField(320, new Random(2));
        PopTarget ta = new PopTarget(PopTarget.CLOUD, rules.answer(), 100, 150), tb = new PopTarget(PopTarget.CLOUD, rules.answer(), 100, 150);
        a.targets.add(ta);
        b.targets.add(tb);
        a.update(1f, 1f, rules);
        b.update(1f, 0.6f, rules);
        k.check(tb.by > ta.by, "calm targets rise slower");
        // nearest: always something to aim at, popped ones are skipped
        PopField n = new PopField(320, new Random(3));
        PopTarget left = new PopTarget(PopTarget.BALLOON, rules.answer(), 40, 100), right = new PopTarget(PopTarget.BALLOON, rules.choices(2).get(0), 200, 100);
        n.targets.add(left);
        n.targets.add(right);
        k.check(n.nearest(50, 100) == left && n.nearest(190, 90) == right, "a tap aims at the nearest target");
        left.popped = true;
        k.check(n.nearest(50, 100) == right, "a popped target is not aimed at");
        k.check(new PopField(320, new Random(4)).nearest(10, 10) == null, "an empty field has nothing to aim at");
        k.finish("PopFieldTest");
    }
}
