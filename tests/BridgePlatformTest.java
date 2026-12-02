package com.g12k.papai;

import com.g12k.papai.platform.Checkpoint;
import com.g12k.papai.platform.GapRules;
import com.g12k.papai.platform.JumpArc;
import com.g12k.papai.platform.PlankMotion;

/** The bridge platform rules: moving planks, gaps and landing, the jump with hold, the halfway checkpoint, and the stage using them. */
public final class BridgePlatformTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        plankMotionIsPure(k);
        plankMotionTimesTheLanding(k);
        jumpHoldIsHigherAndCapped(k);
        wideGapNeedsAHold(k);
        landingCheck(k);
        checkpointRules(k);
        bridgeHasMovingPlanksAndACheckpoint(k);
        movingPlankDropsTheBoy(k);
        landingOnATiltedPlankFalls(k);
        stageHoldJumpsHigher(k);
        fallAfterTheCheckpointRestartsThere(k);
        k.finish("BridgePlatformTest");
    }

    static void plankMotionIsPure(StageKit k) {
        k.check(PlankMotion.tilt(5, 1.7f, 9) == PlankMotion.tilt(5, 1.7f, 9), "the same plank, time and seed give the same tilt");
        k.check(PlankMotion.tilt(5, 1.7f, 9) == PlankMotion.tilt(5, 1.7f + PlankMotion.PERIOD, 9), "the motion repeats after one period");
        boolean differs = false;
        for (int i = 0; i < 20; i++) if (PlankMotion.phase(i, 0, 1) != PlankMotion.phase(i, 0, 2)) differs = true;
        k.check(differs, "another seed gives another timing");
        k.check(PlankMotion.phase(3, 0, 1) != PlankMotion.phase(4, 0, 1), "neighbour planks do not move together");
        boolean ok = true;
        for (float t = 0; t < 8; t += 0.01f) {
            float tilt = PlankMotion.tilt(2, t, 3);
            float slide = PlankMotion.slide(2, t, 3);
            if (tilt < 0 || tilt > 1 || Math.abs(slide) > PlankMotion.SLIDE + 0.001f) ok = false;
        }
        k.check(ok, "tilt stays in 0..1 and the slide stays within a few pixels");
    }

    static void plankMotionTimesTheLanding(StageKit k) {
        float up = 0, down = 0, longestDown = 0, run = 0;
        boolean warned = true, prevHolds = true;
        float prevTilt = 0;
        for (float t = 0; t < PlankMotion.PERIOD; t += 0.01f) {
            boolean holds = PlankMotion.holds(0, t, 5);
            float tilt = PlankMotion.tilt(0, t, 5);
            if (holds) up += 0.01f;
            else down += 0.01f;
            run = holds ? 0 : run + 0.01f;
            longestDown = Math.max(longestDown, run);
            if (prevHolds && !holds && prevTilt <= 0) warned = false; // it must tilt gradually, never snap
            prevHolds = holds;
            prevTilt = tilt;
        }
        k.check(up > 1.5f && down > 0.5f, "a moving plank is up for a while and down for a while (" + up + " s up, " + down + " s down)");
        k.check(longestDown < 1.6f, "it is never down for long (" + longestDown + " s)");
        k.check(warned, "the tilt starts before the plank stops holding (a warning to see)");
    }

    static void jumpHoldIsHigherAndCapped(StageKit k) {
        float tap = JumpArc.peak(0), mid = JumpArc.peak(0.09f), full = JumpArc.peak(JumpArc.HOLD_MAX), forever = JumpArc.peak(5);
        k.check(tap >= 15 && tap < 30, "a tap is a small hop (" + tap + " px)");
        k.check(mid > tap + 3 && full > mid + 3, "holding longer jumps higher (" + tap + " < " + mid + " < " + full + ")");
        k.check(Math.abs(forever - full) < 0.5f, "holding for ever is capped (" + forever + " vs " + full + ")");
        k.check(full < 70, "the highest jump stays gentle (" + full + " px)");
        JumpArc a = new JumpArc();
        k.check(!a.airborne() && !a.step(DT, true), "a jump that did not start does nothing");
        a.start();
        boolean landed = false;
        for (float t = 0; t < 2 && !landed; t += DT) landed = a.step(DT, false);
        k.check(landed && a.height() == 0 && !a.airborne(), "a jump always ends on the deck level");
        JumpArc b = new JumpArc();
        b.start();
        float vyHeld = 0, vyFree = 0;
        JumpArc c = new JumpArc();
        c.start();
        for (int i = 0; i < 6; i++) {
            b.step(DT, true);
            c.step(DT, false);
        }
        vyHeld = b.velocity();
        vyFree = c.velocity();
        k.check(vyHeld > vyFree, "while held he keeps rising faster than a free jump");
    }

    static void wideGapNeedsAHold(StageKit k) {
        float tap = JumpArc.distance(0, BridgeStage.AIR_SPEED), held = JumpArc.distance(JumpArc.HOLD_MAX, BridgeStage.AIR_SPEED);
        float wide = 4 * BridgeStage.PLANK;
        k.check(tap > 3 * BridgeStage.PLANK + 6, "a tap clears a gap of three planks with room (" + tap + " px)");
        k.check(tap < wide + BridgeStage.PLANK, "a tap alone is not safe over a gap of four planks (" + tap + " px)");
        k.check(held > wide + BridgeStage.PLANK, "a long hold clears four planks with room (" + held + " px)");
    }

    static void landingCheck(StageKit k) {
        java.util.function.IntPredicate deck = i -> i < 10 || i > 13;
        k.check(GapRules.lands(79, 8, deck) && !GapRules.lands(82, 8, deck) && GapRules.lands(112, 8, deck), "landing is fine on a plank and a fall over the gap");
        k.check(GapRules.plankAt(-1, 8) == -1 && GapRules.plankAt(16, 8) == 2, "plank index under a world x");
        k.check(GapRules.clears(70, 50, 8, deck) && !GapRules.clears(70, 20, 8, deck), "a jump clears a gap only when it ends on a plank");
    }

    static void checkpointRules(StageKit k) {
        Checkpoint c = new Checkpoint(800);
        k.check(!c.reached() && c.respawn(500, 540) == 540, "before the checkpoint a fall goes ahead, never back to the start");
        c.update(799);
        k.check(!c.reached(), "just before the plank it is not reached");
        c.update(804);
        k.check(c.reached(), "standing on the plank reaches it");
        k.check(c.respawn(900, 930) == 800, "after it, a fall restarts at the checkpoint");
        k.check(c.respawn(900, 930) == 800, "the second fall at the same place restarts there too");
        k.check(c.respawn(900, 930) == 930, "the third fall in a row carries him past the trouble");
        Checkpoint d = new Checkpoint(800);
        d.update(800);
        int back = 0;
        for (int i = 0; i < 20; i++) {
            d.update(1000 + i * 20); // he moves on past every fall, so no streak builds up
            if (d.respawn(1000 + i * 20, 1030 + i * 20) == 800) back++;
        }
        k.check(back == Checkpoint.MAX_TOTAL_RETURNS, "returns to the checkpoint are limited in all (" + back + ")");
        k.check(c.respawn(10, 20) >= 20, "a restart is never earlier than the safe plank once the returns are used");
    }

    static BridgeStage quiet(long seed) {
        BridgeStage s = BridgeStageTest.quiet(320, seed);
        return s;
    }

    static int first(BridgeStage s, int kind, int from) {
        for (int i = from; i < BridgeStage.PLANKS; i++) if (s.plank[i] == kind) return i;
        return -1;
    }

    static void bridgeHasMovingPlanksAndACheckpoint(StageKit k) {
        int withMovers = 0;
        boolean cpSolid = true, early = true;
        for (long seed = 1; seed <= 6; seed++) {
            BridgeStage s = quiet(seed);
            if (first(s, BridgeStage.MOVER, 0) >= 0) withMovers++;
            for (int i = BridgeStage.CHECKPOINT_PLANK - 4; i <= BridgeStage.CHECKPOINT_PLANK + 4; i++) if (s.plank[i] != BridgeStage.SOLID) cpSolid = false;
            int m = first(s, BridgeStage.MOVER, 0);
            if (m >= 0 && m < BridgeStage.PLANKS * 0.12f) early = false;
        }
        k.check(withMovers >= 5, "the bridges have moving planks (" + withMovers + " of 6)");
        k.check(cpSolid, "the checkpoint plank and its neighbours are solid");
        k.check(early, "moving planks start after the easy opening");
        BridgeStage s = quiet(1);
        k.check(s.checkpoint.x() > BridgeStage.LENGTH * 0.45f && s.checkpoint.x() < BridgeStage.LENGTH * 0.55f, "the checkpoint is halfway");
    }

    /** Finds a time where the mover is standing (flat) or tilted down. */
    static float timeWhen(BridgeStage s, int i, boolean holds) {
        for (float t = 0; t < 8; t += 0.01f) if (PlankMotion.holds(i, t, s.moveSeed) == holds) return t;
        return -1;
    }

    static void movingPlankDropsTheBoy(StageKit k) {
        BridgeStage s = quiet(1);
        int m = first(s, BridgeStage.MOVER, 0);
        float up = timeWhen(s, m, true);
        s.time = up;
        k.check(s.standable(m), "a flat moving plank can be stood on");
        s.time = timeWhen(s, m, false);
        k.check(!s.standable(m), "a tilted moving plank cannot");
        BridgeStage t = quiet(1);
        // wait on the plank until it tilts: the boy falls in
        t.time = up;
        t.x = m * BridgeStage.PLANK + 3;
        boolean fell = false;
        for (float e = 0; e < 5 && !fell; e += DT) {
            t.x = m * BridgeStage.PLANK + 3;
            t.update(DT);
            fell = t.falls > 0;
        }
        k.check(fell, "standing on a moving plank when it tilts drops him in the water");
    }

    static void landingOnATiltedPlankFalls(StageKit k) {
        BridgeStage s = quiet(1);
        int m = first(s, BridgeStage.MOVER, 0);
        s.time = timeWhen(s, m, false);
        s.state = BridgeStage.WALKING;
        s.x = m * BridgeStage.PLANK + 3;
        s.air = true;
        s.arc.startAt(1, -50);
        s.h = 1;
        for (int i = 0; i < 12 && s.air; i++) s.update(DT);
        k.check(s.falls == 1 && s.state == BridgeStage.FALLING, "landing on a tilted plank is a fall");
        BridgeStage t = quiet(1);
        t.time = timeWhen(t, m, true);
        t.state = BridgeStage.WALKING;
        t.x = m * BridgeStage.PLANK + 3;
        t.air = true;
        t.arc.startAt(1, -50);
        t.h = 1;
        for (int i = 0; i < 12 && t.air; i++) t.update(DT);
        k.check(t.falls == 0 && !t.air, "landing on a flat moving plank is safe");
    }

    static float peakOf(BridgeStage s, boolean hold) {
        s.onDown(0, 0);
        if (!hold) s.onUp(0, 0);
        float top = 0;
        for (float t = 0; t < 1.5f; t += DT) {
            s.update(DT);
            top = Math.max(top, s.h);
            if (s.state != BridgeStage.WALKING) break;
        }
        return top;
    }

    static void stageHoldJumpsHigher(StageKit k) {
        float tap = peakOf(quiet(1), false), held = peakOf(quiet(1), true);
        k.check(held > tap + 5, "in the stage, holding the touch jumps higher (" + tap + " vs " + held + ")");
        BridgeStage s = quiet(1);
        s.onDown(0, 0);
        s.onUp(0, 0);
        k.check(s.air && s.jumps == 1, "a tap still jumps at once");
    }

    static void fallAfterTheCheckpointRestartsThere(StageKit k) {
        BridgeStage s = quiet(2);
        int g = first(s, BridgeStage.GAP, BridgeStage.CHECKPOINT_PLANK + 5);
        s.x = s.checkpoint.x();
        s.update(DT);
        k.check(s.checkpoint.reached(), "walking over the middle plank reaches the checkpoint");
        s.x = g * BridgeStage.PLANK - 2;
        boolean ride = false;
        for (float t = 0; t < 12 && !(ride && s.state == BridgeStage.WALKING); t += DT) {
            s.update(DT);
            if (s.state == BridgeStage.RIDING) ride = true;
        }
        k.check(ride && s.state == BridgeStage.WALKING, "the rescue brings him back to the bridge");
        k.check(Math.abs(s.x - s.checkpoint.x()) < 1, "after the checkpoint he restarts there (" + (int) s.x + " vs " + (int) s.checkpoint.x() + ")");
        BridgeStage e = quiet(2);
        int g1 = first(e, BridgeStage.GAP, 20);
        e.x = g1 * BridgeStage.PLANK - 2;
        boolean r2 = false;
        for (float t = 0; t < 12 && !(r2 && e.state == BridgeStage.WALKING); t += DT) {
            e.update(DT);
            if (e.state == BridgeStage.RIDING) r2 = true;
        }
        k.check(e.x > g1 * BridgeStage.PLANK, "before the checkpoint a fall goes ahead of the hole, never to the start");
        k.check(e.game.coins >= 0, "the coin cost stays gentle");
    }
}
