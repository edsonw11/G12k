package com.g12k.papai;

import com.g12k.papai.crossing.CrossingLight;
import com.g12k.papai.crossing.CrossingLook;
import com.g12k.papai.crossing.CrossingRules;

/** The pure rules of the street crossing: the light cycle, safe or not, the bump and the retry, the look, the three rounds. */
public final class CrossingRulesTest {
    static final float DT = 1f / 60f;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        lightCycle(k);
        walkWaitsForTheZebraAndIsHeld(k);
        roundsGetQuicker(k);
        safeDecision(k);
        steppingOnRedBumpsBack(k);
        steppingWithACarNearBumps(k);
        retryAfterTheBump(k);
        carHitMidStreetBumps(k);
        lookRevealsForAMoment(k);
        threeRoundsComplete(k);
        idleChildIsHelped(k);
        colorWordsInBothLanguages(k);
        k.finish("CrossingRulesTest");
    }

    static void tickFor(CrossingRules r, float seconds, float forward, float threat) {
        for (float t = 0; t < seconds; t += DT) r.tick(DT, forward, threat, true, false);
    }

    static void toWalk(CrossingRules r) {
        for (float t = 0; t < 40 && !r.light.walk(); t += DT) r.tick(DT, 0, CrossingRules.NO_THREAT, true, false);
    }

    static void lightCycle(StageKit k) {
        CrossingLight l = new CrossingLight(0);
        k.check(l.color() == CrossingLight.GREEN && !l.walk(), "it starts with the cars on green");
        int[] seen = new int[4];
        float[] at = new float[4];
        float t = 0;
        int last = l.phase;
        for (; t < 30 && !l.walk(); t += DT) {
            l.tick(DT, true, false);
            if (l.phase != last) {
                at[l.phase] = t;
                seen[l.phase]++;
                last = l.phase;
            }
        }
        k.check(seen[CrossingLight.P_YELLOW] == 1 && seen[CrossingLight.P_RED] == 1 && seen[CrossingLight.P_WALK] == 1, "green, yellow, red, then the walk");
        k.check(Math.abs(at[CrossingLight.P_YELLOW] - CrossingLight.greenTime(0)) < 0.05f, "the green lasts " + CrossingLight.greenTime(0) + " s");
        k.check(Math.abs(at[CrossingLight.P_RED] - at[CrossingLight.P_YELLOW] - CrossingLight.YELLOW_TIME) < 0.05f, "the yellow lasts " + CrossingLight.YELLOW_TIME + " s");
        k.check(at[CrossingLight.P_WALK] - at[CrossingLight.P_RED] >= CrossingLight.RED_MIN - 0.05f, "all red lasts at least " + CrossingLight.RED_MIN + " s");
        k.check(l.color() == CrossingLight.RED && l.walk(), "the lamp is red while the walkers go");
        for (t = 0; t < CrossingLight.walkTime(0) + 0.1f; t += DT) l.tick(DT, true, false);
        k.check(l.phase == CrossingLight.P_GREEN, "after the walk the cars get green again");
    }

    static void walkWaitsForTheZebraAndIsHeld(StageKit k) {
        CrossingLight l = new CrossingLight(0);
        for (float t = 0; t < 12; t += DT) l.tick(DT, false, false);
        k.check(l.phase == CrossingLight.P_RED, "all red waits while a car is on the zebra");
        l.tick(DT, true, false);
        k.check(l.walk(), "the walk comes when the zebra is clear");
        for (float t = 0; t < 30; t += DT) l.tick(DT, true, true);
        k.check(l.walk(), "the walk is held while the pair is on the street");
    }

    static void roundsGetQuicker(StageKit k) {
        k.check(CrossingLight.greenTime(0) > CrossingLight.greenTime(1) && CrossingLight.greenTime(1) > CrossingLight.greenTime(2), "the green is shorter every round");
        k.check(CrossingLight.walkTime(0) > CrossingLight.walkTime(2), "the walk is shorter in the last round");
        k.check(CrossingLight.carSpeed(0) < CrossingLight.carSpeed(1) && CrossingLight.carSpeed(1) < CrossingLight.carSpeed(2), "the cars are faster every round");
    }

    static void safeDecision(StageKit k) {
        k.check(CrossingRules.isSafe(true, CrossingRules.NO_THREAT), "walk light and no car is safe");
        k.check(!CrossingRules.isSafe(false, CrossingRules.NO_THREAT), "no walk light is not safe even without a car");
        k.check(!CrossingRules.isSafe(true, CrossingRules.DANGER - 1), "walk light with a car near is not safe");
        k.check(CrossingRules.isSafe(true, CrossingRules.DANGER), "a car just far enough is safe");
        k.check(CrossingRules.laneAt(0.27f) == 0 && CrossingRules.laneAt(0.64f) == 1 && CrossingRules.laneAt(0f) == -1 && CrossingRules.laneAt(1f) == -1, "the pair is in a lane only on the road");
    }

    static void steppingOnRedBumpsBack(StageKit k) {
        CrossingRules r = new CrossingRules();
        int bump = 0;
        for (float t = 0; t < 3 && bump == 0; t += DT) {
            if ((r.tick(DT, 1f, CrossingRules.NO_THREAT, true, false) & CrossingRules.EV_BUMP) != 0) bump++;
        }
        k.check(bump == 1 && r.state == CrossingRules.BUMPED && r.bumpReason == CrossingRules.R_LIGHT, "walking on the cars' green bumps the pair back (light)");
        k.check(r.bumps == 1 && !r.perfect, "the bump is counted and the round is not perfect");
        tickFor(r, CrossingRules.BUMP_TIME + 0.1f, 0, CrossingRules.NO_THREAT);
        k.check(r.state == CrossingRules.PLAY && r.t == 0, "after the bump the pair is back at the curb");
        k.check(r.crossed == 0, "a bump never ends the stage");
    }

    static void steppingWithACarNearBumps(StageKit k) {
        CrossingRules r = new CrossingRules();
        toWalk(r);
        int ev = 0;
        for (float t = 0; t < 2 && (ev & CrossingRules.EV_BUMP) == 0; t += DT) ev |= r.tick(DT, 1f, 40f, true, false);
        k.check((ev & CrossingRules.EV_BUMP) != 0 && r.bumpReason == CrossingRules.R_CAR, "stepping out with a car near bumps back (car)");
    }

    static void retryAfterTheBump(StageKit k) {
        CrossingRules r = new CrossingRules();
        for (float t = 0; t < 1 && r.state != CrossingRules.BUMPED; t += DT) r.tick(DT, 1f, CrossingRules.NO_THREAT, true, false);
        tickFor(r, CrossingRules.BUMP_TIME + 0.1f, 0, CrossingRules.NO_THREAT);
        toWalk(r);
        tickFor(r, 5, 1f, CrossingRules.NO_THREAT);
        k.check(r.crossed == 1 && r.bumps == 1, "after the bump a safe retry crosses");
    }

    static void carHitMidStreetBumps(StageKit k) {
        CrossingRules r = new CrossingRules();
        toWalk(r);
        for (float t = 0; t < 1.2f; t += DT) r.tick(DT, 1f, CrossingRules.NO_THREAT, true, false);
        float t0 = r.t;
        k.check(CrossingRules.laneAt(t0) == 0 && r.state == CrossingRules.PLAY, "the pair is in the near lane (t " + t0 + ")");
        int ev = r.tick(DT, 1f, CrossingRules.NO_THREAT, true, true);
        k.check((ev & CrossingRules.EV_BUMP) != 0 && r.state == CrossingRules.BUMPED, "a car on the zebra bumps the pair in its lane");
        tickFor(r, CrossingRules.BUMP_TIME + 0.1f, 0, CrossingRules.NO_THREAT);
        k.check(r.t == 0, "the pair goes back to the near curb");
    }

    static void lookRevealsForAMoment(StageKit k) {
        CrossingLook look = new CrossingLook();
        k.check(look.reveal() == 0 && !look.active(), "nothing is shown before a look");
        k.check(look.start() && look.active(), "a look starts");
        k.check(!look.start(), "no second look while one runs");
        for (float t = 0; t < CrossingLook.LOOK_TIME / 2; t += DT) look.tick(DT);
        k.check(look.reveal() == 1f, "the street is fully shown in the middle of the look");
        for (float t = 0; t < CrossingLook.LOOK_TIME / 2 + 0.05f; t += DT) look.tick(DT);
        k.check(!look.active() && look.reveal() == 0, "the look ends by itself");
        k.check(!look.start(), "the eye rests a moment");
        for (float t = 0; t < CrossingLook.COOLDOWN + 0.1f; t += DT) look.tick(DT);
        k.check(look.start(), "then it can look again");
        CrossingRules r = new CrossingRules();
        k.check(!r.looked && r.lookAround() && r.looked && r.look.active(), "the rules remember the child looked");
    }

    static void threeRoundsComplete(StageKit k) {
        CrossingRules r = new CrossingRules();
        int events = 0;
        boolean done = false, lateSeen = false;
        for (float t = 0; t < 200 && !done; t += DT) {
            if (r.state == CrossingRules.PLAY && r.light.walk() && !r.look.active() && r.t == 0) r.lookAround();
            float forward = r.light.walk() ? 1f : 0f;
            if (r.t >= CrossingRules.STEP_OFF) forward = 1f;
            int ev = r.tick(DT, forward, CrossingRules.NO_THREAT, true, false);
            if (r.lateCarDue()) {
                lateSeen = true;
                r.lateCarSent();
            }
            if ((ev & CrossingRules.EV_ROUND) != 0) events++;
            if ((ev & CrossingRules.EV_DONE) != 0) done = true;
        }
        k.check(done && r.state == CrossingRules.DONE && r.crossed == CrossingRules.ROUNDS, "three safe crossings complete the stage");
        k.check(events == 2 && r.round == 2, "two round changes in between");
        k.check(r.progress() == 1f && r.stars() == 3 && r.bumps == 0, "no bump gives three stars");
        k.check(lateSeen, "a late car is asked for from the second street on");
    }

    static void idleChildIsHelped(StageKit k) {
        CrossingRules r = new CrossingRules();
        boolean assisted = false, done = false;
        float t = 0;
        for (; t < 200 && !done; t += DT) {
            int ev = r.tick(DT, 0, CrossingRules.NO_THREAT, true, false);
            if ((ev & CrossingRules.EV_ASSIST) != 0) assisted = true;
            if ((ev & CrossingRules.EV_DONE) != 0) done = true;
        }
        k.check(assisted && done && r.crossed == CrossingRules.ROUNDS, "a child who does nothing is helped across all three streets (" + (int) t + " s)");
        k.check(r.progress() == 1f, "and the progress is full");
    }

    static void colorWordsInBothLanguages(StageKit k) {
        LineCatalog en = new LineCatalog(FileLineSource.ofProject(), "en"), es = new LineCatalog(FileLineSource.ofProject(), "es"),
                pt = new LineCatalog(FileLineSource.ofProject(), "pt");
        k.check(CrossingWords.color(en, CrossingLight.RED).equals("RED") && CrossingWords.color(en, CrossingLight.YELLOW).equals("YELLOW")
                && CrossingWords.color(en, CrossingLight.GREEN).equals("GREEN"), "English: RED, YELLOW, GREEN");
        k.check(CrossingWords.color(es, CrossingLight.RED).equals("ROJO") && CrossingWords.color(es, CrossingLight.YELLOW).equals("AMARILLO")
                && CrossingWords.color(es, CrossingLight.GREEN).equals("VERDE"), "Spanish: ROJO, AMARILLO, VERDE");
        k.check(CrossingWords.color(pt, CrossingLight.RED).equals("VERMELHO"), "Portuguese keeps its word");
        String hint = CrossingWords.bumpHint(en, CrossingLight.GREEN, CrossingRules.R_LIGHT);
        k.check(hint.startsWith("GREEN!"), "the hint after a bump says the color word: " + hint);
        k.check(CrossingWords.bumpHint(es, CrossingLight.YELLOW, CrossingRules.R_LIGHT).startsWith("AMARILLO!"), "the Spanish hint says AMARILLO");
        k.check(CrossingWords.bumpHint(en, CrossingLight.RED, CrossingRules.R_CAR).startsWith("RED!"), "a car near on red says RED and a car comes");
    }
}
