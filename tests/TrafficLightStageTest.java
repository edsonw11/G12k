package com.g12k.papai;

import com.g12k.papai.crossing.CrossingLight;
import com.g12k.papai.crossing.CrossingRules;
import com.g12k.papai.input.ActionButtonLayout;

/** The street crossing stage: the stick and the eye button, the safe step, the cars of the street, the words and a full run. */
public final class TrafficLightStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("traffic light", TrafficLightStage::new);
        lineCatalogs();
        stickWalksThePair(k);
        eyeButtonLooks(k);
        neverStepsOutOnUnsafe(k);
        impatientChildOnlyBumps(k);
        botCompletesThreeStreets(k);
        trafficThreatAndLateCar(k);
        carsStopAtTheLineOnRed(k);
        wordsFollowTheLanguage(k);
        k.finish("TrafficLightStageTest");
    }

    static void lineCatalogs() {
        Lines.install(new LineCatalog(FileLineSource.ofProject(), "en"));
    }

    static TrafficLightStage stage(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 10;
        return new TrafficLightStage(g, seed);
    }

    static void stick(TrafficLightStage s, boolean up) {
        if (!s.pad.stick.active()) s.fingerDown(1, 40, 120);
        s.fingerMove(1, 40, up ? 60 : 120);
    }

    static void tapEye(TrafficLightStage s) {
        float[] b = ActionButtonLayout.jumpTouch(s.viewW, s.game.safeL, s.game.safeR, false);
        s.fingerDown(2, b[0], b[1]);
        s.fingerUp(2);
    }

    /** One frame of a patient child: looks, then pushes the stick up when the walk light is on and the street is clear. */
    static void bot(TrafficLightStage s) {
        CrossingRules r = s.rules;
        boolean go = r.state == CrossingRules.PLAY && r.light.walk();
        if (go && r.t == 0 && !r.looked) tapEye(s);
        boolean safe = CrossingRules.isSafe(true, s.lastThreat);
        stick(s, go && (r.t >= CrossingRules.STEP_OFF || (r.looked && !r.look.active() && safe)));
        s.update(DT);
    }

    static void stickWalksThePair(StageKit k) {
        TrafficLightStage s = stage(320, 1);
        stick(s, true);
        k.check(s.pad.stick.axisY() < -0.9f, "the stick up is a full push forward");
        // wait for the walk and push: the pair moves along the street
        for (float t = 0; t < 40 && !s.rules.light.walk(); t += DT) s.update(DT);
        float t0 = s.rules.t;
        for (float t = 0; t < 1; t += DT) {
            stick(s, true);
            s.update(DT);
        }
        k.check(s.rules.t > t0 + 0.05f && s.rules.state == CrossingRules.PLAY, "the stick walks the pair toward the far side (t " + s.rules.t + ")");
    }

    static void eyeButtonLooks(StageKit k) {
        TrafficLightStage s = stage(320, 2);
        k.check(!s.rules.look.active(), "no look at the start");
        tapEye(s);
        k.check(s.rules.look.active() && s.rules.looked, "the eye button looks sideways");
        float[] c = ActionButtonLayout.jumpVisual(320, 0, 0, false);
        k.check(Math.abs(c[2] * 2 * MotoButtonLayout.MM_PER_VPX - MotoButtonLayout.VISIBLE_MM) < 0.1f, "the eye button is about 11.5 mm across");
        k.check(ActionButtonLayout.alpha(false) == 0.3f && ActionButtonLayout.alpha(true) == 0.7f, "it is see-through: 0.3 at rest, 0.7 pressed");
        run(s, CrossingLook_TIME() + 1);
        k.check(!s.rules.look.active(), "the look ends by itself");
    }

    static float CrossingLook_TIME() {
        return com.g12k.papai.crossing.CrossingLook.LOOK_TIME;
    }

    static void run(TrafficLightStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    /** Every step off the curb that is not a bump happens on the walkers' light with no car near. */
    static void neverStepsOutOnUnsafe(StageKit k) {
        boolean safe = true;
        for (long seed = 1; seed <= 4; seed++) {
            TrafficLightStage s = stage(seed % 2 == 0 ? 240 : 420, seed);
            for (float t = 0; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
                float before = s.rules.t;
                int bumps = s.rules.bumps;
                if (seed <= 2) bot(s);
                else {
                    stick(s, true);
                    s.update(DT);
                }
                boolean stepped = before < CrossingRules.STEP_OFF && s.rules.t >= CrossingRules.STEP_OFF && s.rules.bumps == bumps;
                if (stepped && !(s.rules.light.walk() && s.lastThreat >= CrossingRules.DANGER)) safe = false;
                if (s.rules.t >= CrossingRules.STEP_OFF && s.rules.state == CrossingRules.PLAY && !s.rules.light.walk()) safe = false;
            }
        }
        k.check(safe, "the pair only steps onto the street on the walk light with no car near, and the walk is held while they cross");
    }

    static void impatientChildOnlyBumps(StageKit k) {
        TrafficLightStage s = stage(320, 5);
        boolean bumped = false;
        float coins = s.game.coins;
        for (float t = 0; t < 12 && !bumped; t += DT) {
            stick(s, true);
            s.update(DT);
            if (s.rules.state == CrossingRules.BUMPED) bumped = true;
        }
        k.check(bumped && s.rules.bumps == 1, "pushing at once on the cars' green bumps the pair back");
        for (float t = 0; t < CrossingRules.BUMP_TIME + 0.2f; t += DT) {
            stick(s, false);
            s.update(DT);
        }
        k.check(s.game.coins >= coins && !s.finished(), "a bump takes no coins and never ends the stage");
        k.check(s.rules.t == 0 && s.rules.state == CrossingRules.PLAY, "after the bump the pair is at the curb, ready to try again");
    }

    static void botCompletesThreeStreets(StageKit k) {
        TrafficLightStage s = stage(320, 13);
        float t = 0;
        boolean fast = false;
        float speed0 = s.traffic.speedMul;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            bot(s);
            if (s.rules.round == 2) fast = s.traffic.speedMul > speed0;
        }
        k.check(s.finished() && s.rules.crossed == CrossingRules.ROUNDS, "three safe crossings finish the stage (" + (int) t + " s)");
        k.check(fast, "the cars are faster in the last street");
        k.check(s.rules.stars() >= 1 && s.progress() == 1f, "the stage is full when it ends");
        int perfect = s.rules.perfectRounds;
        k.check(s.game.coins == 10 + 3 * COINS(0) + perfect * TrafficLightStage.COINS_PERFECT + TrafficLightStage.COINS_END,
                "coins for every crossing, the perfect ones and the end (" + s.game.coins + ")");
        float idle = StageKit.idle(stage(320, 13));
        k.check(idle > 0 && t < idle, "the bot (" + (int) t + " s) is faster than the idle child (" + (int) idle + " s)");
    }

    static int COINS(int unused) {
        return TrafficLightStage.COINS_PER_CROSSING;
    }

    static void trafficThreatAndLateCar(StageKit k) {
        TrafficLightStage s = stage(320, 3);
        TrafficLightTraffic tr = s.traffic;
        tr.cars.clear();
        k.check(tr.threat(false) == CrossingRules.NO_THREAT, "an empty street has no threat");
        TrafficLightTraffic.Car c = tr.make(TrafficLightTraffic.CAR, 0);
        c.x = tr.zebraX - 60;
        tr.cars.add(c);
        float d = tr.threat(false);
        k.check(d > 30 && d < 60, "a car coming 60 px away is a threat of about " + d);
        c.v = 0;
        k.check(tr.threat(false) == CrossingRules.NO_THREAT, "a standing car is no threat");
        c.v = 40;
        c.x = tr.zebraX + TrafficLightTraffic.ZEBRA_HALF + 80;
        k.check(tr.threat(false) == CrossingRules.NO_THREAT, "a car that passed the zebra is no threat");
        k.check(!tr.carOnZebra(0), "no car on the zebra");
        c.x = tr.zebraX + 4;
        k.check(tr.carOnZebra(0) && !tr.carOnZebra(1), "a car body over the zebra is seen in its lane");
        tr.cars.clear();
        k.check(tr.spawnLate() && tr.cars.size() == 1 && tr.cars.get(0).runner, "a late motorbike appears in a free lane");
        TrafficLightTraffic.Car late = tr.cars.get(0);
        late.x = tr.zebraX - 200;
        for (int i = 0; i < 20; i++) tr.tick(DT, CrossingLight.P_RED, 1);
        k.check(late.v > 90 && tr.threat(true) < CrossingRules.NO_THREAT, "the late car runs the red light and it is a threat even on the walk");
    }

    static void carsStopAtTheLineOnRed(StageKit k) {
        TrafficLightStage s = stage(320, 10);
        for (float t = 0; t < 40 && !s.rules.light.walk(); t += DT) s.update(DT);
        run(s, 3);
        boolean behind = true;
        for (TrafficLightTraffic.Car c : s.traffic.cars) {
            if (c.lane == 0 && c.x < s.traffic.zebraX && c.x > s.traffic.stopX(0) + 1) behind = false;
            if (c.lane == 1 && c.x > s.traffic.zebraX && c.x < s.traffic.stopX(1) - 1) behind = false;
        }
        k.check(s.traffic.threat(true) == CrossingRules.NO_THREAT, "no car is coming while the walkers go");
        k.check(behind, "the cars that have not passed wait behind the stop line");
        k.check(s.traffic.lanes == 2, "the street has two lanes");
    }

    static void wordsFollowTheLanguage(StageKit k) {
        for (String lang : new String[]{"en", "es"}) {
            Lines.install(new LineCatalog(FileLineSource.ofProject(), lang));
            TrafficLightStage s = stage(320, 4);
            k.check(s.lampWord().equals(lang.equals("en") ? "GREEN" : "VERDE"), lang + ": the lamp starts with the word of green: " + s.lampWord());
            boolean sawYellow = false, spokeYellow = false;
            for (float t = 0; t < 12 && !sawYellow; t += DT) {
                s.update(DT);
                if (s.rules.light.color() == CrossingLight.YELLOW) sawYellow = true;
            }
            String yellow = lang.equals("en") ? "YELLOW" : "AMARILLO";
            for (String[] v : s.game.voice) if (v[0].equals(lang) && v[1].equals(yellow)) spokeYellow = true;
            k.check(sawYellow && s.lampWord().equals(yellow), lang + ": yellow shows " + yellow);
            k.check(spokeYellow, lang + ": the voice says " + yellow + " in " + lang);
        }
        lineCatalogs();
    }
}
