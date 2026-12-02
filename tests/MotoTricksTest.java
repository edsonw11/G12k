package com.g12k.papai;

import com.g12k.papai.racing.MotoTricks;
import com.g12k.papai.racing.SwipeInput;

/** MotoTricks and SwipeInput: the speed feel, the ramp jump, the air tricks and their coins, the pad turbo, the coin arcs, the drag. */
public class MotoTricksTest {
    static boolean failed;
    static final float DT = 1f / 60f;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        // speed feel
        check("more lines, longer and faster with speed", MotoTricks.lineCount(1f) > MotoTricks.lineCount(0.2f) + 10
                && MotoTricks.lineLength(1f) > MotoTricks.lineLength(0.2f) && MotoTricks.lineRate(1f) > MotoTricks.lineRate(0.2f));
        check("the camera sinks with speed (the road rushes) but only a little", MotoTricks.cameraHeight(1f) < MotoTricks.cameraHeight(0f)
                && MotoTricks.cameraHeight(1f) > 0.7f && MotoTricks.cameraHeight(0f) == 1f);
        check("speed01 stays between 0 and 1", MotoTricks.speed01(9000, 5000) == 1f && MotoTricks.speed01(-5, 5000) == 0f && MotoTricks.speed01(1, 0) == 0f);

        // the ramp is a real jump: much higher and longer than a hop
        float rampHeight = MotoTricks.RAMP_VY * MotoTricks.RAMP_VY / (2 * MotoTricks.GRAVITY), hopHeight = MotoRules.HOP_VY * MotoRules.HOP_VY / (2 * MotoTricks.GRAVITY);
        check("a ramp jump is at least twice as high as a hop (" + (int) rampHeight + " vs " + (int) hopHeight + ")", rampHeight > hopHeight * 2f);
        check("and there is time for both tricks in the air", 2f * MotoTricks.RAMP_VY / MotoTricks.GRAVITY > MotoTricks.FLIP_TIME + MotoTricks.WHEELIE_TIME + 0.2f);

        // a clean flip pays
        MotoTricks t = new MotoTricks();
        check("no trick on the ground", !t.start(MotoTricks.Trick.FLIP, 0f) && !t.running());
        check("a flip starts in the air", t.start(MotoTricks.Trick.FLIP, 50f) && t.running());
        check("only one trick at a time", !t.start(MotoTricks.Trick.WHEELIE, 50f));
        float maxRoll = 0;
        for (int i = 0; i < 20; i++) {
            t.update(DT);
            maxRoll = Math.max(maxRoll, t.roll());
        }
        check("the bike rolls while it flips", maxRoll > 20f && t.roll() < 360f);
        for (int i = 0; i < 60; i++) t.update(DT);
        check("the flip ends and the bike is level again", !t.running() && t.roll() == 0f);
        MotoTricks.Landing l = t.land();
        check("landing a finished flip pays " + MotoTricks.FLIP_COINS + " coins and is clean", l.coins == MotoTricks.FLIP_COINS && l.clean && l.stagger == 0f && l.tricks == 1);
        check("the next jump starts fresh", !t.land().clean);

        // the wheelie trick and the combo
        MotoTricks c = new MotoTricks();
        c.startNext(60f);
        for (int i = 0; i < 60; i++) c.update(DT);
        check("the trick button does the flip first, then the wheelie", c.startNext(60f) && c.current() == MotoTricks.Trick.WHEELIE);
        float nose = 0;
        for (int i = 0; i < 20; i++) {
            c.update(DT);
            nose = Math.max(nose, c.nose());
        }
        check("the nose goes up during the wheelie trick", nose > 0.5f);
        for (int i = 0; i < 60; i++) c.update(DT);
        check("a flip and a wheelie are not repeated in the same jump", !c.startNext(60f));
        MotoTricks.Landing both = c.land();
        check("both tricks pay and add a combo", both.coins == MotoTricks.FLIP_COINS + MotoTricks.WHEELIE_COINS + MotoTricks.COMBO_COINS && both.tricks == 2);

        // landing in the middle of a flip: safe, no coins, a gentle stagger
        MotoTricks cut = new MotoTricks();
        cut.start(MotoTricks.Trick.FLIP, 40f);
        for (int i = 0; i < 10; i++) cut.update(DT);
        MotoTricks.Landing safe = cut.land();
        check("landing in the middle of a flip is safe: no coins, no crash, a short gentle stagger",
                safe.coins == 0 && !safe.clean && safe.stagger > 0f && safe.stagger < MotoRules.STAGGER && MotoTricks.STAGGER_SPEED > MotoRules.STAGGER_SPEED);
        check("and the bike is level and ready after it", cut.roll() == 0f && !cut.running());
        check("a trick needs some height", !new MotoTricks().start(MotoTricks.Trick.FLIP, MotoTricks.MIN_TRICK_HEIGHT - 1f));

        // the pad and the arcs
        check("a pad gives a free turbo and never shortens a longer one", MotoTricks.padTurbo(0f) == MotoTricks.PAD_TURBO_TIME && MotoTricks.padTurbo(5f) == 5f);
        check("an arc is a hill: low at the ends, high in the middle", MotoTricks.arcLift(0, 9) < 1f && MotoTricks.arcLift(8, 9) < 1f
                && Math.abs(MotoTricks.arcLift(4, 9) - MotoTricks.ARC_PEAK) < 0.1f);
        check("a ramp jump is high enough to take the top of the arc", rampHeight > MotoTricks.ARC_PEAK - MotoTricks.ARC_TOLERANCE + 20f);
        check("an arc coin needs height, a ground coin does not", !MotoTricks.reaches(0f, 60f) && MotoTricks.reaches(50f, 60f) && MotoTricks.reaches(0f, 0f));
        boolean lanes = true;
        for (int i = 0; i < 6; i++) lanes &= MotoTricks.courseLane(i) >= 0 && MotoTricks.courseLane(i) <= 2 && MotoTricks.courseLane(i) != MotoTricks.courseLane(i + 1);
        check("the ramps walk across the three lanes", lanes);
        check("the arc sits between the ramp and the pad", MotoTricks.ARC_FROM > MotoTricks.RAMP_AT
                && MotoTricks.ARC_FROM + (MotoTricks.ARC_COINS - 1) * MotoTricks.ARC_STEP < MotoTricks.PAD_AT && MotoTricks.PAD_AT < MotoTricks.COURSE_CYCLE);

        // the drag
        SwipeInput s = new SwipeInput();
        s.down(100, 100);
        check("a small move does nothing", s.move(105, 102) == SwipeInput.Gesture.NONE);
        check("a drag to the right steers right", s.move(100 + SwipeInput.DRAG_STEP + 1, 100) == SwipeInput.Gesture.RIGHT);
        check("the next step needs more travel", s.move(100 + SwipeInput.DRAG_STEP + 3, 100) == SwipeInput.Gesture.NONE);
        check("a drag back steers left", s.move(100, 100) == SwipeInput.Gesture.LEFT);
        check("after a drag the lift is not a tap", s.up() == SwipeInput.Gesture.NONE);
        s.down(50, 100);
        check("a short touch is a tap", s.up() == SwipeInput.Gesture.TAP);
        s.down(50, 100);
        check("a swipe up is a flip gesture", s.move(52, 100 - SwipeInput.SWIPE_MIN - 1) == SwipeInput.Gesture.UP);
        s.down(50, 100);
        check("a swipe down is a wheelie gesture", s.move(50, 100 + SwipeInput.SWIPE_MIN + 1) == SwipeInput.Gesture.DOWN);
        check("a move without a finger down does nothing", new SwipeInput().move(0, 0) == SwipeInput.Gesture.NONE && new SwipeInput().up() == SwipeInput.Gesture.NONE);
        System.out.println(failed ? "MOTO TRICKS FAILED" : "MOTO TRICKS PASSED");
        if (failed) System.exit(1);
    }
}
