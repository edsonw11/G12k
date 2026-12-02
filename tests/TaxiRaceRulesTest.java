package com.g12k.papai;

import com.g12k.papai.racing.BoostTimer;
import com.g12k.papai.racing.LaneControl;
import com.g12k.papai.racing.RaceCoin;
import com.g12k.papai.racing.RaceEvent;
import com.g12k.papai.racing.RaceObstacle;
import com.g12k.papai.racing.RaceSchedule;
import com.g12k.papai.racing.TaxiRaceRules;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The pure rules of the taxi race: lanes, the seeded road, hits, boost, finish, bot against idle. No Android, no stage. */
public final class TaxiRaceRulesTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        laneChange(k);
        schedule(k);
        fairness(k);
        hits(k);
        lights(k);
        animals(k);
        coins(k);
        boost(k);
        speedRamp(k);
        finish(k);
        botAndIdle(k);
        k.finish("TaxiRaceRulesTest");
    }

    static void tick(TaxiRaceRules r, float seconds) {
        for (float t = 0; t < seconds; t += DT) r.tick(DT);
    }

    /** A player who steers into the lane of the next obstacle on purpose: every obstacle gets touched. */
    static void stubborn(TaxiRaceRules r) {
        RaceObstacle next = null;
        for (RaceObstacle o : r.obstacles()) {
            if (o.spent || o.xAt(r.time()) < r.x() - 5f) continue;
            if (next == null || o.xAt(r.time()) < next.xAt(r.time())) next = o;
        }
        if (next == null) return;
        int lane = Math.round(next.laneAt(r.time()));
        if (lane != r.lane()) r.changeLane(lane < r.lane() ? -1 : 1);
    }

    /** A player who dodges with the suggested lane and holds the boost. */
    static void bot(TaxiRaceRules r, boolean boost) {
        int want = r.suggestedLane();
        if (want != r.lane()) r.changeLane(want < r.lane() ? -1 : 1);
        r.setBoostHeld(boost);
    }

    static void laneChange(StageKit k) {
        LaneControl l = new LaneControl();
        k.check(l.lane() == 1 && l.pos() == 1f, "the car starts in the middle lane");
        k.check(l.change(-1) && l.lane() == 0, "a change goes one lane up");
        k.check(!l.change(1) && l.lane() == 0, "a second change inside the cooldown is ignored");
        l.tick(LaneControl.COOLDOWN + 0.01f);
        k.check(!l.change(-1) && l.lane() == 0, "the top lane is the edge: it clamps at 0");
        l.tick(LaneControl.COOLDOWN + 0.01f);
        k.check(l.change(1) && l.change(1) == false, "after the cooldown it moves again, and not twice at once");
        l.tick(LaneControl.COOLDOWN + 0.01f);
        k.check(l.change(1) && l.lane() == 2, "the bottom lane is 2");
        l.tick(LaneControl.COOLDOWN + 0.01f);
        k.check(!l.change(1) && l.lane() == 2, "the bottom lane is the edge: it clamps at 2");
        LaneControl s = new LaneControl();
        s.change(1);
        float maxStep = 0, prev = s.pos();
        for (int i = 0; i < 30; i++) {
            s.tick(DT);
            maxStep = Math.max(maxStep, Math.abs(s.pos() - prev));
            prev = s.pos();
        }
        k.check(s.pos() == 2f && maxStep <= LaneControl.SLIDE * DT + 1e-4f, "the drawn position slides smoothly to the new lane (max step " + maxStep + ")");
        TaxiRaceRules r = new TaxiRaceRules(1);
        r.changeLane(-1);
        k.check(r.lane() == 0 && r.drainEvents().get(0).type == RaceEvent.Type.LANE, "a lane change is reported as an event");
        k.check(r.drainEvents().isEmpty(), "events are forgotten after they are read");
    }

    static String signature(RaceSchedule s) {
        StringBuilder b = new StringBuilder();
        for (RaceObstacle o : s.obstacles) b.append(o.kind()).append((int) o.x0).append(':').append(o.laneMask()).append(',');
        for (RaceCoin c : s.coins) b.append((int) c.x).append('/').append(c.lane).append(',');
        return b.toString();
    }

    static void schedule(StageKit k) {
        boolean same = true;
        for (long seed = 1; seed <= 20; seed++) {
            same &= signature(new RaceSchedule(seed, TaxiRaceRules.LENGTH)).equals(signature(new RaceSchedule(seed, TaxiRaceRules.LENGTH)));
        }
        k.check(same, "the same seed always builds the same road");
        Set<String> roads = new HashSet<>();
        Set<RaceObstacle.Kind> kinds = EnumSet.noneOf(RaceObstacle.Kind.class);
        boolean wavesOk = true, spaced = true, inside = true;
        for (long seed = 1; seed <= 40; seed++) {
            RaceSchedule s = new RaceSchedule(seed, TaxiRaceRules.LENGTH);
            roads.add(signature(s));
            wavesOk &= s.waves >= 6 && s.waves <= 11;
            float last = -1e9f;
            for (RaceObstacle o : s.obstacles) {
                kinds.add(o.kind());
                if (o.kind() == RaceObstacle.Kind.SLOW_CAR) continue;
                if (o.x0 < RaceSchedule.FIRST_WAVE - 1 || o.x0 > TaxiRaceRules.LENGTH - RaceSchedule.END_MARGIN + 200f) inside = false;
                if (o.wave > 0 && o.x0 - last < 100f && o.x0 > last) spaced = false;
                last = Math.max(last, o.x0);
            }
        }
        k.check(roads.size() >= 38, "the road changes with the seed (" + roads.size() + " of 40)");
        k.check(wavesOk, "a road has 6 to 11 waves (seed 1..40)");
        k.check(kinds.size() == 4, "cones, slow cars, animals and lights all appear " + kinds);
        k.check(inside, "waves start after the first straight and end before the finish");
    }

    static void fairness(StageKit k) {
        boolean free = true, coinsFree = true, coinsInLane = true;
        for (long seed = 1; seed <= 200; seed++) {
            RaceSchedule s = new RaceSchedule(seed, TaxiRaceRules.LENGTH);
            int[] mask = new int[s.waves];
            for (RaceObstacle o : s.obstacles) mask[o.wave] |= o.laneMask();
            for (int m : mask) if (Integer.bitCount(m) > 2) free = false;
            for (RaceCoin c : s.coins) coinsInLane &= c.lane >= 0 && c.lane < 3;
            for (int i = 0; i < s.coins.size(); i += RaceSchedule.COINS_PER_LINE) {
                int wave = i / RaceSchedule.COINS_PER_LINE;
                if ((mask[wave] & (1 << s.coins.get(i).lane)) != 0) coinsFree = false;
            }
        }
        k.check(free, "every wave leaves at least one free lane (200 seeds)");
        k.check(coinsFree && coinsInLane, "every coin line sits in a lane its wave leaves free (200 seeds)");
    }

    /** Runs a stubborn player and returns the rules. */
    static TaxiRaceRules stubbornRun(long seed) {
        TaxiRaceRules r = new TaxiRaceRules(seed);
        for (float t = 0; t < 200f && !r.finished(); t += DT) {
            stubborn(r);
            r.tick(DT);
        }
        return r;
    }

    static void hits(StageKit k) {
        Set<RaceObstacle.Kind> hitKinds = EnumSet.noneOf(RaceObstacle.Kind.class);
        boolean cost = true, never = true, finished = true;
        int stagger = 0;
        for (long seed = 1; seed <= 12; seed++) {
            TaxiRaceRules r = new TaxiRaceRules(seed);
            boolean wasStagger = false;
            float vBefore = 0;
            for (float t = 0; t < 200f && !r.finished(); t += DT) {
                stubborn(r);
                float v = r.speed();
                r.tick(DT);
                for (RaceEvent e : r.drainEvents()) {
                    if (e.type != RaceEvent.Type.HIT) continue;
                    hitKinds.add(e.obstacle.kind());
                    cost &= e.coins >= 1 && e.coins <= 2 && e.coins == e.obstacle.coinCost();
                    k.check(r.staggering() && r.blinking(), "a hit staggers and blinks the car (seed " + seed + ")");
                    wasStagger = true;
                    vBefore = v;
                    solidVeer(k, r, e.obstacle);
                }
                if (wasStagger && r.speed() < vBefore * 0.8f) {
                    stagger++;
                    wasStagger = false;
                }
            }
            finished &= r.finished();
            never &= r.coinsLost() <= r.hits() * 2 && r.hits() >= 1;
        }
        k.check(hitKinds.contains(RaceObstacle.Kind.CONE) && hitKinds.contains(RaceObstacle.Kind.SLOW_CAR) && hitKinds.contains(RaceObstacle.Kind.ANIMAL),
            "cones, slow cars and animals all cost coins when touched " + hitKinds);
        k.check(cost, "a hit costs 1 or 2 coins, as the obstacle says");
        k.check(never, "every run lost at most 2 coins per hit");
        k.check(stagger >= 8, "after a hit the speed drops (" + stagger + " staggers seen)");
        k.check(finished, "a player who hits everything still finishes: there is no game over");
        // no double hit: each obstacle costs once, and the blink protects the next one
        TaxiRaceRules r = stubbornRun(3);
        int cones = 0, twice = 0;
        for (RaceObstacle o : r.obstacles()) if (o.spent) cones++;
        k.check(r.hits() <= cones && r.hits() > 0, "hits never exceed the obstacles that were touched (" + r.hits() + "/" + cones + ")");
        // blink: two obstacles inside the blink time cost only the first
        boolean blinkSaved = false;
        for (long seed = 1; seed <= 40 && !blinkSaved; seed++) {
            TaxiRaceRules b = stubbornRun(seed);
            int spent = 0;
            for (RaceObstacle o : b.obstacles()) if (o.spent) spent++;
            if (spent > b.hits()) blinkSaved = true;
        }
        k.check(blinkSaved, "an obstacle touched during the blink costs nothing");
    }

    /** After hitting a cone or a slow car the car veers out of its lane (when a free lane exists), so it never drives through it. */
    static void solidVeer(StageKit k, TaxiRaceRules r, RaceObstacle o) {
        if (o.kind() != RaceObstacle.Kind.CONE && o.kind() != RaceObstacle.Kind.SLOW_CAR) return;
        boolean blocked = true;
        for (int l = 0; l < LaneControl.LANES; l++) if ((o.laneMask() & (1 << l)) == 0) blocked = false;
        k.check(blocked || (o.laneMask() & (1 << r.lane())) == 0, "after hitting a " + o.kind() + " the car veers out of its lane");
        k.check(r.blinking(), "the car blinks (1.2 s of protection) while it veers");
    }

    static void lights(StageKit k) {
        boolean greenFree = true, redHits = false;
        for (long seed = 1; seed <= 30; seed++) {
            TaxiRaceRules r = new TaxiRaceRules(seed);
            for (float t = 0; t < 200f && !r.finished(); t += DT) {
                stubborn(r);
                r.tick(DT);
                for (RaceEvent e : r.drainEvents()) {
                    if (e.type != RaceEvent.Type.HIT || e.obstacle.kind() != RaceObstacle.Kind.LIGHT) continue;
                    RaceObstacle.Light l = (RaceObstacle.Light) e.obstacle;
                    if (!l.redAt(r.time())) greenFree = false;
                    else redHits = true;
                }
            }
        }
        k.check(greenFree, "a green light never costs anything");
        k.check(redHits, "a red light blocks its lane: touching it costs a coin");
        RaceObstacle.Light probe = null;
        for (RaceObstacle o : new RaceSchedule(5, TaxiRaceRules.LENGTH).obstacles) if (o instanceof RaceObstacle.Light) probe = (RaceObstacle.Light) o;
        boolean cycles = false, red = false, green = false;
        for (float t = 0; t < RaceObstacle.Light.PERIOD; t += 0.1f) {
            red |= probe.redAt(t);
            green |= !probe.redAt(t);
        }
        cycles = red && green;
        k.check(cycles && probe.dangerousAt(0) == probe.redAt(0), "a light cycles between red and green on a timer");
    }

    static void animals(StageKit k) {
        boolean warned = false, moves = false, twoLanes = true;
        for (long seed = 1; seed <= 10; seed++) {
            TaxiRaceRules r = new TaxiRaceRules(seed);
            for (float t = 0; t < 200f && !r.finished(); t += DT) {
                bot(r, false);
                r.tick(DT);
                for (RaceEvent e : r.drainEvents()) {
                    if (e.type != RaceEvent.Type.WARN) continue;
                    RaceObstacle.Animal a = (RaceObstacle.Animal) e.obstacle;
                    warned = true;
                    twoLanes &= Integer.bitCount(a.laneMask()) == 2 && a.animal >= 0 && a.animal < 4;
                    float l0 = a.laneAt(r.time());
                    float l1 = a.laneAt(r.time() + 1f);
                    moves |= Math.abs(l1 - l0) > 0.3f && a.xAt(0) - r.x() <= RaceObstacle.Animal.WARN_DIST + 3f;
                }
            }
        }
        k.check(warned, "an animal warns the stage when the car comes near");
        k.check(moves, "the animal walks over to the next lane after the warning");
        k.check(twoLanes, "a crossing animal covers two lanes and has a kind 0 to 3");
    }

    static void coins(StageKit k) {
        // a bot that always stays in the middle lane only takes coins of the middle lane
        // (until its first hit: a hit makes the car veer out of the lane around a cone or a slow car)
        boolean onlyMiddle = true;
        int taken = 0, middle = 0;
        for (long seed = 1; seed <= 20; seed++) {
            TaxiRaceRules r = new TaxiRaceRules(seed);
            for (float t = 0; t < 200f && !r.finished() && r.hits() == 0; t += DT) r.tick(DT);
            int n = 0;
            for (RaceCoin c : r.coins()) {
                if (c.lane == 1) middle++;
                if (!c.taken) continue;
                n++;
                onlyMiddle &= c.lane == 1;
            }
            onlyMiddle &= r.coinsTaken() == n;
            taken += n;
        }
        k.check(onlyMiddle && taken >= 1 && taken <= middle, "coins are collected only in the lane the car drives in (" + taken + " of " + middle + ")");
        TaxiRaceRules g = new TaxiRaceRules(4);
        int events = 0;
        for (float t = 0; t < 200f && !g.finished(); t += DT) {
            RaceCoin next = null;
            for (RaceCoin c : g.coins()) if (!c.taken && c.x > g.x() - 5 && (next == null || c.x < next.x)) next = c;
            if (next != null && next.lane != g.lane() && next.x - g.x() < 150f) g.changeLane(next.lane < g.lane() ? -1 : 1);
            g.tick(DT);
            for (RaceEvent e : g.drainEvents()) if (e.type == RaceEvent.Type.COIN) events++;
        }
        k.check(g.coinsTaken() > taken / 20 + 5 && events == g.coinsTaken(), "steering into the coin lines collects more coins (" + g.coinsTaken() + ") and reports each one");
    }

    static void boost(StageKit k) {
        BoostTimer b = new BoostTimer();
        k.check(!b.active() && b.factor() == 1f && b.ready() == 1f, "the boost starts ready and off");
        k.check(!b.tick(DT, false) && !b.active(), "without the button nothing happens");
        k.check(b.tick(DT, true) && b.active() && b.factor() > 1.3f, "holding the button starts the boost");
        float on = 0;
        for (float t = 0; t < 3f && b.active(); t += DT) {
            b.tick(DT, true);
            on += DT;
        }
        k.check(!b.active() && on <= BoostTimer.MAX + 0.05f && on >= BoostTimer.MAX - 0.1f, "the boost is short (" + on + " s)");
        k.check(!b.tick(DT, true) && !b.active() && b.ready() < 0.1f, "holding on does not boost during the cooldown");
        float cool = 0;
        while (!b.tick(DT, true) && cool < 10f) cool += DT;
        k.check(Math.abs(cool - BoostTimer.COOLDOWN) < 0.2f, "the boost is back after the cooldown (" + cool + " s)");
        BoostTimer early = new BoostTimer();
        early.tick(DT, true);
        early.tick(DT, false);
        k.check(!early.active() && early.ready() < 1f, "letting go ends the boost early and starts the cooldown");
        TaxiRaceRules plain = new TaxiRaceRules(2), fast = new TaxiRaceRules(2);
        fast.setBoostHeld(true);
        tick(plain, 3f);
        tick(fast, 3f);
        k.check(fast.x() > plain.x() + 15f && fast.drainEvents().stream().anyMatch(e -> e.type == RaceEvent.Type.BOOST), "a boost carries the car further and reports it");
    }

    static void speedRamp(StageKit k) {
        TaxiRaceRules r = new TaxiRaceRules(7);
        float prev = r.speed();
        boolean monotonic = true;
        float maxStep = 0;
        float max = 0;
        for (float t = 0; t < 200f && !r.finished(); t += DT) {
            for (RaceObstacle o : r.obstacles()) o.spent = true; // no hits: only the ramp
            r.tick(DT);
            monotonic &= r.speed() >= prev - 1e-3f;
            maxStep = Math.max(maxStep, Math.abs(r.speed() - prev));
            prev = r.speed();
            max = Math.max(max, r.speed());
        }
        k.check(monotonic, "the speed only rises along a clean race");
        k.check(max <= TaxiRaceRules.SPEED_END + 0.5f && max > TaxiRaceRules.SPEED_START + 30f, "the speed is capped (" + (int) max + ")");
        k.check(maxStep < 3f, "the speed changes smoothly (max step " + maxStep + ")");
        TaxiRaceRules h = stubbornRun(1);
        k.check(h.hits() > 0, "the stubborn run does get hit");
    }

    static void finish(StageKit k) {
        TaxiRaceRules r = new TaxiRaceRules(8);
        tick(r, 5f);
        k.check(!r.finished() && r.progress() > 0f && r.progress() < 0.2f, "there is no finish before the line");
        int finishes = 0;
        boolean inRange = true;
        for (float t = 0; t < 200f; t += DT) {
            r.tick(DT);
            inRange &= r.progress() >= 0f && r.progress() <= 1f;
            for (RaceEvent e : r.drainEvents()) if (e.type == RaceEvent.Type.FINISH) finishes++;
        }
        float x = r.x();
        tick(r, 2f);
        k.check(r.finished() && finishes == 1 && r.progress() == 1f && inRange, "the finish happens once at progress 1");
        k.check(r.x() == x && x == TaxiRaceRules.LENGTH, "the car stops on the line");
        k.check(!r.changeLane(1), "no lane change after the finish");
    }

    static float run(long seed, boolean dodge, boolean boost, int[] hits) {
        TaxiRaceRules r = new TaxiRaceRules(seed);
        for (float t = 0; t < Stage.MAX_IDLE; t += DT) {
            if (dodge) bot(r, boost);
            r.tick(DT);
            if (r.finished()) {
                hits[0] = r.hits();
                return t;
            }
        }
        return -1;
    }

    static void botAndIdle(StageKit k) {
        for (long seed = 1; seed <= 6; seed++) {
            int[] hb = new int[1], hi = new int[1];
            float bot = run(seed, true, true, hb);
            float idle = run(seed, false, false, hi);
            k.check(bot >= 55f && bot <= 90f, "seed " + seed + ": a dodging bot with the boost finishes in " + (int) bot + " s (55 to 90)");
            k.check(idle > 0 && idle < Stage.MAX_IDLE - 20f, "seed " + seed + ": a child who does nothing finishes in " + (int) idle + " s");
            k.check(bot < idle, "seed " + seed + ": the bot (" + (int) bot + " s) beats the idle child (" + (int) idle + " s)");
            k.check(hb[0] <= 2, "seed " + seed + ": the bot is hit at most twice (" + hb[0] + ")");
        }
    }
}
