package com.g12k.papai;

/** The tap beats of the fine cutscene: when they stop the step, what counts as a hit, hint and assist. */
public final class FineBeatsTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        FineBeats b = new FineBeats();
        k.check(!b.blocks(FineStage.ARRIVE, 5f), "the arrival has no beat");
        k.check(!b.blocks(FineStage.OFFICER_OUT, 0.5f), "before the hold point the step runs");
        k.check(b.blocks(FineStage.OFFICER_OUT, FineBeats.HOLD[1]), "at the hold point the step waits");
        k.check(!b.tap(FineStage.OFFICER_OUT, 1f, 100, 100, 150, 100), "a tap off target does nothing");
        k.check(b.tap(FineStage.OFFICER_OUT, 1f, 120, 100, 100, 100), "a tap on the target is a hit");
        k.check(!b.blocks(FineStage.OFFICER_OUT, 1.5f) && b.taken(FineStage.OFFICER_OUT), "after the hit the step runs on");
        k.check(!b.tap(FineStage.OFFICER_OUT, 1f, 100, 100, 100, 100), "a second tap on a taken beat is ignored");
        k.check(b.count == 1, "one beat counted");
        FineBeats c = new FineBeats();
        int s = FineStage.TICKET;
        float t = FineBeats.HOLD[s];
        boolean early = false;
        for (float w = 0; w < FineBeats.HINT_AFTER - 0.1f; w += BonusKit.DT) early |= c.update(BonusKit.DT, s, t);
        k.check(!early && !c.hint(), "no hint at first");
        for (float w = 0; w < 0.3f; w += BonusKit.DT) c.update(BonusKit.DT, s, t);
        k.check(c.hint(), "the hint shows after about 2 s");
        boolean assisted = false;
        for (float w = 0; w < FineBeats.ASSIST_AFTER; w += BonusKit.DT) assisted |= c.update(BonusKit.DT, s, t);
        k.check(assisted && c.assisted() && c.assists == 1 && c.taken(s), "the beat is done for an idle child after 7 s");
        k.check(!c.hint(), "the hint clears after the assist");
        k.check(FineBeats.total() == 7, "seven beats in the scene");
        boolean labels = true;
        for (int i = 1; i < FineBeats.HOLD.length; i++) labels &= FineBeats.label(i).length() > 0 && FineBeats.label(i).equals(FineBeats.label(i).toUpperCase());
        k.check(labels, "every beat has an upper case label");
        boolean inside = true;
        for (int i = 0; i < FineBeats.HOLD.length; i++) inside &= FineBeats.HOLD[i] < FineStage.DUR[i];
        k.check(inside, "every hold point lies inside its step");
        k.finish("FineBeatsTest");
    }
}
