package com.g12k.papai;

import com.g12k.papai.combat.HeliAssist;
import com.g12k.papai.combat.HeliDizzy;
import com.g12k.papai.combat.HeliGoalRules;

/** The pure helicopter rules: the one thumb assist, the shooting goal and the dizzy moment. */
public final class HeliRulesTest {
    static final float DT = 1f / 60f;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        assist(k);
        goal(k);
        dizzy(k);
        k.finish("HeliRulesTest");
    }

    static void assist(StageKit k) {
        HeliAssist a = new HeliAssist();
        for (float t = 0; t < HeliAssist.IDLE_AFTER - 0.2f; t += DT) a.update(DT);
        k.check(!a.active() && !a.shouldFire(true, true), "assist: quiet before 5 s");
        for (float t = 0; t < 0.4f; t += DT) a.update(DT);
        k.check(a.active(), "assist: flagged after 5 s without a shot of the child");
        k.check(!a.shouldFire(false, true), "assist: waits while the gun cools down");
        k.check(!a.shouldFire(true, false), "assist: waits while there is no target in front");
        k.check(a.shouldFire(true, true) && a.assistShots() == 1, "assist: fires at a target in front");
        k.check(!a.shouldFire(true, true), "assist: not twice in a row");
        for (float t = 0; t < HeliAssist.INTERVAL + 0.1f; t += DT) a.update(DT);
        k.check(a.active() && a.shouldFire(true, true), "assist: its own shots do not switch it off");
        a.childFired();
        k.check(!a.active() && !a.shouldFire(true, true), "assist: a shot of the child switches it off");
        for (float t = 0; t < HeliAssist.IDLE_AFTER + 0.1f; t += DT) a.update(DT);
        k.check(a.active(), "assist: comes back after 5 more idle seconds");
        a.reset();
        k.check(!a.active(), "assist: reset switches it off");
    }

    static void goal(StageKit k) {
        HeliGoalRules g = new HeliGoalRules();
        k.check(g.goal() == 8 && g.remaining() == 8 && !g.reached(), "goal: 8 targets to hit at the start");
        boolean early = false;
        for (int i = 0; i < 7; i++) early |= g.hit();
        k.check(!early && g.remaining() == 1 && !g.reached(), "goal: 7 hits do not reach it, 1 remaining");
        k.check(g.hit() && g.reached() && g.remaining() == 0, "goal: the 8th hit reaches it");
        k.check(!g.hit() && g.hits() == 8 && g.remaining() == 0, "goal: more hits change nothing");
        k.check(new HeliGoalRules(0).goal() == 1, "goal: never below one target");
    }

    static void dizzy(StageKit k) {
        HeliDizzy d = new HeliDizzy();
        k.check(!d.active(), "dizzy: idle at the start");
        d.start();
        k.check(d.active() && d.left() == HeliDizzy.DIZZY_T && HeliDizzy.DIZZY_T == 1.5f, "dizzy: lasts 1.5 s");
        for (float t = 0; t < 1.4f; t += DT) d.update(DT);
        k.check(d.active(), "dizzy: still hovering at 1.4 s");
        for (float t = 0; t < 0.2f; t += DT) d.update(DT);
        k.check(!d.active(), "dizzy: over after 1.5 s");
        k.check(HeliDizzy.coinLoss(20) == 3 && HeliDizzy.coinLoss(2) == 2 && HeliDizzy.coinLoss(0) == 0 && HeliDizzy.coinLoss(-4) == 0, "dizzy: a few coins, never below 0");
    }
}
