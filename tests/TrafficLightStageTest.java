package com.g12k.papai;

import java.util.Random;

/** The crossing at the school gate: the light cycle, the green window, gentle early taps, looking, rounds, idle and a bot. */
public final class TrafficLightStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("traffic light", TrafficLightStage::new);
        lightCycles(k);
        earlyTapIsAGentleWobble(k);
        earlyTapsNeverFail(k);
        mustLookBothWays(k);
        lookOnRedDoesNotCount(k);
        nagsBringHelp(k);
        idleGetsHintThenHelp(k);
        roundsAndLanes(k);
        neverCrossWithACarOnTheZebra(k);
        carsStopAtTheLine(k);
        countsAndWords(k);
        zones(k);
        botBeatsIdle(k);
        k.finish("TrafficLightStageTest");
    }

    static TrafficLightStage stage(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 10;
        return new TrafficLightStage(g, seed);
    }

    static void run(TrafficLightStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    static void runUntilWalk(TrafficLightStage s) {
        for (float t = 0; t < 40 && !s.rules.walkGreen() && !s.finished(); t += DT) s.update(DT);
    }

    static void lightCycles(StageKit k) {
        TrafficLightRules r = new TrafficLightRules(new Random(1));
        k.check(r.light == TrafficLightRules.CAR_GREEN && !r.walkGreen(), "it starts with the cars on green and the red man");
        int start = r.countdown();
        k.check(start >= 7 && start <= 9, "the timer shows the seconds to the walking man (" + start + ")");
        boolean sawYellow = false, sawRed = false, sawWalk = false, timerDown = true;
        int last = start;
        for (float t = 0; t < 30 && !sawWalk; t += DT) {
            r.tick(DT, true);
            if (r.light == TrafficLightRules.CAR_YELLOW) sawYellow = true;
            if (r.light == TrafficLightRules.ALL_RED) sawRed = true;
            if (r.light == TrafficLightRules.WALK) sawWalk = true;
            if (!sawWalk && r.countdown() > last) timerDown = false;
            last = r.countdown();
        }
        k.check(sawYellow && sawRed && sawWalk, "green, yellow, red, then the walking man");
        k.check(timerDown, "the timer only counts down while waiting");
        // the walking man waits for the zebra to be clear
        TrafficLightRules b = new TrafficLightRules(new Random(2));
        for (float t = 0; t < 20; t += DT) b.tick(DT, false);
        k.check(b.light == TrafficLightRules.ALL_RED, "no walking man while a car is on the zebra");
        // and the light cycles back to green when nobody crosses
        for (float t = 0; t < 2; t += DT) b.tick(DT, true);
        k.check(b.walkGreen(), "the walking man comes when the zebra is clear");
        for (float t = 0; t < TrafficLightRules.WALK_TIME + 0.5f; t += DT) b.tick(DT, true);
        k.check(b.light == TrafficLightRules.CAR_GREEN || b.state == TrafficLightRules.CROSSING, "the light cycles on (or the companion took him across)");
    }

    static void earlyTapIsAGentleWobble(StageKit k) {
        TrafficLightStage s = stage(320, 1);
        int coins = s.game.coins;
        s.onDown(160, 100);
        k.check(s.rules.state == TrafficLightRules.WOBBLE && s.rules.earlyTaps == 1, "VAI on red: a wobble");
        k.check(s.game.coins == coins, "a GO on red costs no coins");
        boolean honked = false;
        for (TrafficLightTraffic.Car c : s.traffic.cars) if (c.honk > 0) honked = true;
        k.check(honked && s.game.sounds.contains(Game.S_HONK), "a car honks");
        run(s, TrafficLightRules.WOBBLE_TIME + 0.1f);
        k.check(s.rules.state == TrafficLightRules.WAIT && s.rules.crossT() == 0,
                "after the wobble they are back at the curb");
        k.check(!s.rules.perfect, "the round is not perfect any more");
    }

    static void earlyTapsNeverFail(StageKit k) {
        TrafficLightStage s = stage(320, 3);
        float t = 0;
        int minCoins = s.game.coins;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            if (((int) (t * 60)) % 12 == 0 && !s.rules.walkGreen()) s.onDown(160, 100); // taps VAI on red all the time
            s.update(DT);
            minCoins = Math.min(minCoins, s.game.coins);
        }
        k.check(s.finished(), "a child who always taps on red still finishes (" + (int) t + " s, " + s.rules.earlyTaps + " early taps)");
        k.check(s.rules.stars() == 1 && minCoins >= 10, "one star, and the coins never went down");
    }

    static void mustLookBothWays(StageKit k) {
        TrafficLightStage s = stage(320, 4);
        runUntilWalk(s);
        k.check(s.rules.walkGreen(), "the walking man turns green");
        k.check(s.rules.tapGo() == TrafficLightRules.NEED_LOOK && s.rules.state == TrafficLightRules.WAIT, "VAI without looking: look first");
        k.check(s.rules.tapLook(-1) && s.rules.lookedLeft, "looking left counts on green");
        k.check(s.rules.tapGo() == TrafficLightRules.NEED_LOOK || s.rules.assisting, "still the right side to look");
        TrafficLightStage t = stage(320, 4);
        runUntilWalk(t);
        t.onDown(10, 150);
        t.onDown(310, 150);
        t.onDown(160, 150);
        k.check(t.rules.state == TrafficLightRules.CROSSING, "left, right, VAI: they cross");
        run(t, TrafficLightRules.CROSS_TIME + 0.1f);
        k.check(t.rules.crossed == 1 && t.rules.state == TrafficLightRules.ARRIVED && t.rules.perfectRounds == 1, "on the far side: a perfect crossing");
    }

    static void lookOnRedDoesNotCount(StageKit k) {
        TrafficLightRules r = new TrafficLightRules(new Random(5));
        k.check(!r.tapLook(-1) && !r.lookedLeft && r.lookTime > 0, "on red the boy turns his head but it does not count yet");
    }

    static void nagsBringHelp(StageKit k) {
        TrafficLightStage s = stage(320, 6);
        runUntilWalk(s);
        for (int i = 0; i < TrafficLightRules.NAGS_BEFORE_HELP; i++) s.onDown(160, 100);
        k.check(s.rules.assisting, "VAI twice without looking: the companion shows how");
        run(s, TrafficLightRules.LOOK_TIME * 2 + 0.2f);
        k.check(s.rules.state == TrafficLightRules.CROSSING && s.rules.lookedLeft && s.rules.lookedRight, "then they look both ways and cross");
    }

    static void idleGetsHintThenHelp(StageKit k) {
        TrafficLightStage s = stage(320, 7);
        boolean hinted = false, helped = false, hintOnRed = false;
        for (float t = 0; t < 60 && s.rules.crossed == 0; t += DT) {
            s.update(DT);
            if (s.rules.hint() != TrafficLightRules.HINT_NONE) {
                hinted = true;
                if (!s.rules.walkGreen()) hintOnRed = true;
            }
            if (s.rules.assisting) helped = true;
        }
        k.check(hinted && !hintOnRed, "an idle child sees the hint hand, only on the walking man");
        k.check(helped && s.rules.crossed == 1, "then the companion helps them across");
        float t = StageKit.idle(stage(420, 8));
        k.check(t > 0 && t < Stage.MAX_IDLE, "an idle child finishes the three streets (" + (int) t + " s)");
    }

    static void roundsAndLanes(StageKit k) {
        TrafficLightStage s = stage(320, 9);
        k.check(s.traffic.lanes == 1 && s.rules.round == 0, "the first street has one lane");
        boolean twoLanes = false, bus = false;
        float t = 0;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            bot(s);
            s.update(DT);
            if (s.rules.round >= 1 && s.traffic.lanes == 2) twoLanes = true;
            for (TrafficLightTraffic.Car c : s.traffic.cars) if (c.kind == TrafficLightTraffic.BUS) bus = true;
        }
        k.check(twoLanes && bus, "the next streets have two lanes and the school bus");
        k.check(s.finished() && s.rules.crossed == TrafficLightRules.ROUNDS, "three crossings finish the stage");
        k.check(s.rules.stars() == 3 && s.progress() == 1f, "three stars for three good crossings");
        k.check(s.game.coins == 10 + 3 * (TrafficLightStage.COINS_PER_CROSSING + TrafficLightStage.COINS_PERFECT) + TrafficLightStage.COINS_END,
                "coins for every crossing and the end (" + s.game.coins + ")");
    }

    static void neverCrossWithACarOnTheZebra(StageKit k) {
        boolean safe = true, walkOnClear = true;
        for (long seed = 1; seed <= 6; seed++) {
            TrafficLightStage s = stage(seed % 2 == 0 ? 240 : 420, seed);
            for (float t = 0; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
                if (seed % 3 == 0) bot(s);
                s.update(DT);
                if (s.rules.state == TrafficLightRules.CROSSING && !s.traffic.zebraClear()) safe = false;
                if (s.rules.walkGreen() && s.rules.lightTime < DT * 1.5f && !s.traffic.zebraClear()) walkOnClear = false;
            }
        }
        k.check(walkOnClear, "the walking man only turns green with the zebra clear");
        k.check(safe, "no car ever drives on the zebra while they cross");
    }

    static void carsStopAtTheLine(StageKit k) {
        TrafficLightStage s = stage(320, 10);
        runUntilWalk(s);
        run(s, 4);
        boolean moving = false, waiting = false;
        for (TrafficLightTraffic.Car c : s.traffic.cars) {
            boolean before = (s.traffic.stopX(c.lane) - c.x) * c.dir() >= -1;
            if (before && c.v > 1 && Math.abs(s.traffic.stopX(c.lane) - c.x) < 4) moving = true;
            if (before && c.v < 1) waiting = true;
        }
        k.check(!moving, "on the walking man the cars stand still at the line");
        k.check(waiting || s.traffic.cars.isEmpty(), "cars wait in line for the green");
    }

    /** Like runUntilWalk, but taps every car it sees (a child who counts). */
    static void tapCarsUntilWalk(TrafficLightStage s) {
        for (float t = 0; t < 60 && !s.rules.walkGreen(); t += DT) {
            s.update(DT);
            for (TrafficLightTraffic.Car c : s.traffic.cars) {
                if (!c.tapped && c.lo() > 0 && c.hi() < s.viewW) s.onDown((c.lo() + c.hi()) / 2f, CarCounter.base(c.lane) - 8);
            }
        }
    }

    static void countsAndWords(StageKit k) {
        TrafficLightStage s = stage(320, 11);
        tapCarsUntilWalk(s);
        k.check(s.counted >= 1, "the cars the child taps are counted (" + s.counted + ")");
        boolean saidGreen = false, saidRed = false, saidRojo = false, saidNumber = false;
        int greens = 0;
        run(s, 40);
        for (String[] v : s.game.voice) {
            if (v[0].equals("en") && v[1].equals("YELLOW")) saidGreen = true;
            if (v[0].equals("en") && v[1].equals("RED")) saidRed = true;
            if (v[0].equals("es") && v[1].equals("ROJO")) saidRojo = true;
            if (v[0].equals("pt") && v[1].equals("UM")) saidNumber = true;
            if (v[0].equals("en") && v[1].equals("GREEN")) greens++;
        }
        k.check(saidGreen && saidRed && saidRojo, "the colors are said in English and Spanish");
        k.check(saidNumber, "the counting is said aloud");
        k.check(greens <= 1, "each word is said in three languages only once");
    }

    static void zones(StageKit k) {
        TrafficLightStage s = stage(240, 12);
        k.check(s.zoneOf(5) == -1 && s.zoneOf(235) == 1 && s.zoneOf(120) == 0, "left third looks left, right third looks right, middle is VAI");
        k.check(s.title().equals("O SEMÁFORO!") && s.music() == 0, "title and music");
        k.check(Stages.create(Stages.TRAFFIC, StageKit.game(320), 1) instanceof TrafficLightStage
                && Stages.label(Stages.TRAFFIC).equals("O SEMÁFORO"), "registered as Stages.TRAFFIC");
        boolean listed = false;
        for (int x : Stages.ALL) if (x == Stages.TRAFFIC) listed = true;
        k.check(listed, "listed in Stages.ALL (dev menu and stage:16)");
    }

    /** Plays well: waits for the walking man, looks left and right, then VAI. */
    static void bot(TrafficLightStage s) {
        TrafficLightRules r = s.rules;
        if (r.state != TrafficLightRules.WAIT || !r.walkGreen()) return;
        if (!r.lookedLeft) s.onDown(5, 150);
        else if (!r.lookedRight) s.onDown(s.viewW - 5, 150);
        else s.onDown(s.viewW / 2f, 150);
    }

    static void botBeatsIdle(StageKit k) {
        TrafficLightStage s = stage(320, 13);
        float t = 0;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            bot(s);
            s.update(DT);
        }
        float idle = StageKit.idle(stage(320, 13));
        k.check(s.finished() && t < idle, "the bot (" + (int) t + " s) is faster than the idle child (" + (int) idle + " s)");
    }
}
