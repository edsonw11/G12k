package com.g12k.papai;

import com.g12k.papai.finale.CelebrationRules;
import com.g12k.papai.finale.CelebrationRules.State;

/** The party: seeded confetti timing, a burst and a cheer for every tap, then the photo with its flash. */
public final class CelebrationRulesTest {
    static final float DT = 1f / 60f;

    private static int[] trace(long seed) {
        CelebrationRules r = new CelebrationRules(seed, 320, 180);
        int[] counts = new int[10];
        for (int i = 0; i < 10 * 60; i++) {
            r.update(DT);
            if (i % 60 == 59) counts[i / 60] = r.pieces().size();
        }
        return counts;
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.check(java.util.Arrays.equals(trace(7), trace(7)), "party: the same seed gives the same confetti");
        k.check(!java.util.Arrays.equals(trace(7), trace(8)), "party: another seed, other timing");

        CelebrationRules r = new CelebrationRules(3, 320, 180);
        k.check(r.state() == State.PARTY && r.pieces().isEmpty() && r.flash() == 0, "party: starts calm");
        for (int i = 0; i < 120; i++) r.update(DT);
        k.check(!r.pieces().isEmpty(), "party: confetti comes by itself");

        CelebrationRules t = new CelebrationRules(3, 320, 180);
        k.check(t.tap(100, 90) && t.pieces().size() == CelebrationRules.TAP_PIECES, "party: a tap throws a burst of confetti");
        k.check(t.takeCheers() == 1 && t.takeCheers() == 0, "party: a tap makes one cheer");
        boolean around = true;
        for (CelebrationRules.Piece p : t.pieces()) around &= p.x == 100 && p.y == 90;
        k.check(around, "party: the burst starts under the finger");
        float y0 = t.pieces().get(0).y;
        for (int i = 0; i < 60; i++) t.update(DT);
        k.check(t.pieces().size() > 0 && t.pieces().get(0).y != y0, "party: the confetti moves and falls");
        for (int i = 0; i < 60 * 6; i++) t.update(DT);
        k.check(t.pieces().size() < CelebrationRules.TAP_PIECES * 3, "party: the confetti goes away");

        CelebrationRules p = new CelebrationRules(5, 320, 180);
        for (int i = 0; i < CelebrationRules.TAPS_FOR_PHOTO; i++) p.tap(50 + i * 30, 80);
        k.check(p.taps() == CelebrationRules.TAPS_FOR_PHOTO && p.state() == State.PARTY, "party: the taps are counted");
        p.update(DT);
        k.check(p.state() == State.PHOTO && p.flash() > 0.9f && p.takePhotoShot() && !p.takePhotoShot(), "party: enough taps take the group photo with a flash");
        k.check(!p.tap(10, 10), "party: no more taps count during the photo");
        for (int i = 0; i < 60 * 1; i++) p.update(DT);
        k.check(p.flash() == 0 && p.state() == State.PHOTO, "party: the flash fades");
        for (int i = 0; i < 60 * 4; i++) p.update(DT);
        k.check(p.done(), "party: the photo ends the party");

        CelebrationRules idle = new CelebrationRules(9, 320, 180);
        float time = 0;
        while (!idle.done() && time < 60) {
            idle.update(DT);
            time += DT;
        }
        k.check(idle.done() && time <= CelebrationRules.PARTY_MAX + CelebrationRules.PHOTO_TIME + 0.5f, "party: a child who does not tap still gets the photo (" + (int) time + " s)");
        k.finish("CelebrationRulesTest");
    }
}
