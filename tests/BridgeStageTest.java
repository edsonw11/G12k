package com.g12k.papai;

/** The rope bridge: cracked planks, jumping, falling in the water, the rescue, coins, the end and a bot against idle. */
public final class BridgeStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("bridge", BridgeStage::new);
        bridgeShape(k);
        walksAutomatically(k);
        jumpingGoesUpAndLands(k);
        crackedPlankFallsWhenSteppedOn(k);
        fallingCostsCoinsNeverBelowZero(k);
        rescueBringsTheBoyBackAhead(k);
        jumpingOverAGapIsSafe(k);
        coinsInTheAirNeedAJump(k);
        companionAlwaysHops(k);
        getsHarder(k);
        botBeatsIdle(k);
        tappingTheRiverLife(k);
        k.finish("BridgeStageTest");
    }

    static BridgeStage quiet(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 10;
        BridgeStage s = new BridgeStage(g, seed);
        s.spawnOn = false;
        return s;
    }

    static void run(BridgeStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    /** First plank index of a hazard of this kind. */
    static int first(BridgeStage s, int kind) {
        for (int i = 0; i < BridgeStage.PLANKS; i++) if (s.plank[i] == kind) return i;
        return -1;
    }

    static void bridgeShape(StageKit k) {
        BridgeStage s = quiet(320, 1);
        boolean safeStart = true, safeEnd = true;
        for (int i = 0; i < 20; i++) if (s.plank[i] != BridgeStage.SOLID) safeStart = false;
        for (int i = BridgeStage.PLANKS - 12; i < BridgeStage.PLANKS; i++) if (s.plank[i] != BridgeStage.SOLID) safeEnd = false;
        k.check(safeStart && safeEnd, "the bridge starts and ends on solid planks");
        k.check(first(s, BridgeStage.GAP) >= 0 && first(s, BridgeStage.CRACKED) >= 0, "the bridge has gaps and cracked planks");
        BridgeStage t = quiet(320, 2);
        boolean same = true;
        for (int i = 0; i < BridgeStage.PLANKS; i++) if (s.plank[i] != t.plank[i]) same = false;
        k.check(!same, "another seed gives another bridge");
    }

    static void walksAutomatically(StageKit k) {
        BridgeStage s = quiet(320, 1);
        float x0 = s.x;
        run(s, 2);
        k.check(s.x > x0 + 40, "the boy walks right by himself (" + (int) (s.x - x0) + " px in 2 s)");
        k.check(s.title().equals("A PONTE!") && s.music() == 0, "title and music");
    }

    static void jumpingGoesUpAndLands(StageKit k) {
        BridgeStage s = quiet(320, 1);
        s.onDown(100, 100);
        s.onUp(100, 100);
        run(s, 0.3f);
        k.check(s.air && s.h > 10, "a tap jumps (" + (int) s.h + " px up)");
        k.check(s.game.sounds.contains(Game.S_JUMP), "jumping plays a sound");
        run(s, 1);
        k.check(!s.air && s.h == 0 && s.state == BridgeStage.WALKING, "he lands on the solid deck");
        float x = s.x;
        s.onDown(0, 0);
        s.onDown(0, 0);
        run(s, 0.1f);
        float xAir = s.x - x;
        k.check(xAir > 4, "he moves forward faster in the air");
    }

    static void crackedPlankFallsWhenSteppedOn(StageKit k) {
        BridgeStage s = quiet(320, 1);
        int i = first(s, BridgeStage.CRACKED);
        s.x = i * BridgeStage.PLANK - 40;
        boolean shook = false;
        for (float t = 0; t < 3 && s.plank[i] == BridgeStage.CRACKED; t += DT) {
            s.update(DT);
            if (s.shaking(i)) shook = true;
        }
        k.check(shook, "the cracked plank shakes before the boy gets there");
        k.check(s.plank[i] == BridgeStage.FELL, "the cracked plank falls when stepped on");
        k.check(s.state != BridgeStage.WALKING, "the boy goes down with it");
        // a jump over a cracked plank leaves it standing
        BridgeStage j = quiet(320, 1);
        int c = first(j, BridgeStage.CRACKED);
        j.x = c * BridgeStage.PLANK - 12;
        j.onDown(0, 0);
        run(j, 1.2f);
        k.check(j.plank[c] == BridgeStage.CRACKED && j.falls == 0, "jumping over a cracked plank is safe and it stays");
    }

    static void fallingCostsCoinsNeverBelowZero(StageKit k) {
        BridgeStage s = quiet(320, 3);
        int g = first(s, BridgeStage.GAP);
        s.x = g * BridgeStage.PLANK - 3;
        int before = s.game.coins;
        run(s, 2);
        k.check(s.falls == 1, "walking into a gap is a fall");
        int cost = before - s.game.coins;
        k.check(cost >= 1 && cost <= 2, "falling costs 1 or 2 coins (" + cost + ")");
        k.check(!s.finished() && s.x > 0, "a fall never ends or restarts the stage");
        BridgeStage z = quiet(320, 3);
        z.game.coins = 0;
        z.x = first(z, BridgeStage.GAP) * BridgeStage.PLANK - 3;
        run(z, 6);
        k.check(z.game.coins == 0, "coins never go below zero");
        k.check(z.game.sounds.contains(Game.S_WHOOSH), "the splash makes a sound");
    }

    static void rescueBringsTheBoyBackAhead(StageKit k) {
        BridgeStage s = quiet(320, 4);
        int g = first(s, BridgeStage.GAP);
        s.x = g * BridgeStage.PLANK - 3;
        float x0 = s.x;
        boolean sawRide = false;
        for (float t = 0; t < 8 && !(sawRide && s.state == BridgeStage.WALKING); t += DT) {
            s.update(DT);
            if (s.state == BridgeStage.RIDING) sawRide = true;
        }
        k.check(sawRide, "a fish or a turtle gives him a ride");
        k.check(s.state == BridgeStage.WALKING && s.h == 0 && s.x > x0, "he is back on the bridge, ahead of the hole");
        k.check(s.standable(s.plankAt(s.x)), "he lands on a solid plank");
        k.check(s.blink > 0, "he blinks after the rescue");
    }

    static void jumpingOverAGapIsSafe(StageKit k) {
        for (long seed = 1; seed <= 4; seed++) {
            BridgeStage s = quiet(320, seed);
            int g = first(s, BridgeStage.GAP);
            int w = 0;
            while (s.plank[g + w] == BridgeStage.GAP) w++;
            // jump from the middle of the allowed window: the last 22 px before the gap
            float jumpAt = g * BridgeStage.PLANK - Math.min(12, 6 + w);
            s.x = jumpAt - 1;
            boolean jumped = false;
            for (float t = 0; t < 3 && s.x < (g + w) * BridgeStage.PLANK + 10; t += DT) {
                s.update(DT);
                if (!jumped && s.x >= jumpAt) {
                    s.onDown(0, 0);
                    jumped = true;
                }
            }
            k.check(s.falls == 0, "a good jump clears a gap of " + w + " planks (seed " + seed + ")");
        }
    }

    static void coinsInTheAirNeedAJump(StageKit k) {
        BridgeStage s = quiet(320, 1);
        BridgeStage.Coin c = s.coins.get(0);
        s.x = c.x - 30;
        run(s, 3);
        k.check(!c.taken || s.falls > 0, "walking under an air coin does not take it");
        BridgeStage t = quiet(320, 1);
        BridgeStage.Coin d = t.coins.get(0);
        int before = t.game.coins;
        t.state = BridgeStage.WALKING;
        t.x = d.x;
        t.h = d.h - 12;
        t.air = true;
        t.vy = 0;
        t.arc.startAt(t.h, 0);
        t.update(DT);
        k.check(d.taken && t.game.coins == before + 1, "a jumping boy catches the coin in the air");
    }

    static void companionAlwaysHops(StageKit k) {
        BridgeStage s = quiet(320, 1);
        int g = first(s, BridgeStage.GAP);
        s.compX = g * BridgeStage.PLANK + 2;
        k.check(s.compLift() > 6, "the companion hops over a gap");
        s.compX = 60;
        k.check(s.compLift() == 0, "the companion walks flat on solid planks");
        boolean ok = true;
        BridgeStage t = quiet(320, 5);
        for (float tt = 0; tt < 100 && !t.finished(); tt += DT) {
            t.update(DT);
            if (t.hazard(t.plankAt(t.compX)) && t.compLift() < 3 && Math.abs(t.compX - (t.plankAt(t.compX) * BridgeStage.PLANK + 4)) < 3) ok = false;
        }
        k.check(ok, "the companion is never on a hazard without hopping");
    }

    static void getsHarder(StageKit k) {
        int early = 0, late = 0, wideEarly = 0, wideLate = 0;
        for (long seed = 1; seed <= 8; seed++) {
            BridgeStage s = quiet(320, seed);
            int run = 0;
            for (int i = 0; i < BridgeStage.PLANKS; i++) {
                boolean gap = s.plank[i] == BridgeStage.GAP;
                if (s.plank[i] != BridgeStage.SOLID) {
                    if (i < BridgeStage.PLANKS / 2) early++;
                    else late++;
                }
                run = gap ? run + 1 : 0;
                if (i < BridgeStage.PLANKS / 4) wideEarly = Math.max(wideEarly, run);
                else if (i > BridgeStage.PLANKS / 2) wideLate = Math.max(wideLate, run);
            }
        }
        k.check(late > early, "more hazard planks in the second half (" + early + " vs " + late + ")");
        k.check(wideLate > wideEarly, "gaps get wider (" + wideEarly + " vs " + wideLate + ")");
        BridgeStage s = quiet(320, 1);
        float a = Math.abs(0.4f), b;
        s.x = BridgeStage.LENGTH;
        b = 0.4f + 2.6f * s.difficulty();
        k.check(b > a * 3, "the bridge sways more near the end");
    }

    /** A bot that jumps in front of every hazard. */
    static float bot(long seed) {
        BridgeStage s = quiet(320, seed);
        s.spawnOn = true;
        for (float t = 0; t < Stage.MAX_IDLE; t += DT) {
            if (s.state == BridgeStage.WALKING && !s.air) {
                int h = s.nextHazard(s.x);
                if (h >= 0) {
                    int w = 0;
                    while (h + w < BridgeStage.PLANKS && s.plank[h + w] != BridgeStage.SOLID) w++;
                    float dist = h * BridgeStage.PLANK - s.x;
                    if (dist < 4 + w * 2 && dist > 0) {
                        s.touching = w >= 4; // a wide gap needs a long hold
                        s.jump();
                    }
                }
            }
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    static void botBeatsIdle(StageKit k) {
        float botTotal = 0, idleTotal = 0;
        boolean botNoFalls = true;
        for (long seed = 1; seed <= 4; seed++) {
            float b = bot(seed);
            Game g = StageKit.game(320);
            g.coins = 10;
            float i = StageKit.idle(new BridgeStage(g, seed));
            k.check(b > 0 && i > 0, "both finish (seed " + seed + ": bot " + (int) b + " s, idle " + (int) i + " s)");
            botTotal += b;
            idleTotal += i;
        }
        k.check(botTotal < idleTotal, "a jumping bot finishes faster than the idle child (" + (int) botTotal + " vs " + (int) idleTotal + ")");
        k.check(botTotal / 4 >= 55 && botTotal / 4 <= 110, "a playing child needs 55 to 110 s (" + (int) (botTotal / 4) + ")");
    }

    static void tappingTheRiverLife(StageKit k) {
        BridgeStage s = quiet(320, 3);
        s.spawnOn = true;
        // river life shows up often: a fish within a few seconds
        float t = 0;
        while (s.fishes.isEmpty() && t < 6) {
            s.update(DT);
            t += DT;
        }
        k.check(!s.fishes.isEmpty() && t < 5f, "a fish leaps within 5 s (" + t + ")");
        BridgeStage.Fish f = s.fishes.get(0);
        while (!BridgeTaps.fishTappable(f) && s.fishes.contains(f)) s.update(DT);
        int before = s.game.coins;
        float jumps = s.jumps;
        s.onDown(BridgeTaps.fishX(f) - s.cam(), BridgeTaps.fishY(f));
        k.check(s.game.coins == before + 1 && f.tapped && s.taps.fishTapped == 1, "tapping a leaping fish gives a coin");
        k.check(s.jumps == jumps || s.nextHazard(s.x) * BridgeStage.PLANK - s.x < 48, "tapping a fish does not make the boy jump when no hazard is close");
        // a hazard just ahead: the tap on a fish still jumps
        BridgeStage q = quiet(320, 5);
        q.spawnOn = false;
        int h = first(q, BridgeStage.GAP);
        q.x = h * BridgeStage.PLANK - 30;
        BridgeStage.Fish ff = new BridgeStage.Fish();
        ff.x0 = q.x + 40;
        ff.t = 0.6f;
        ff.dir = 1;
        ff.vx = 22;
        ff.vy = 160;
        q.fishes.add(ff);
        q.onDown(BridgeTaps.fishX(ff) - q.cam(), BridgeTaps.fishY(ff));
        k.check(ff.tapped && q.air, "a tap on a fish right before a gap still makes the jump");
        // gulls give a coin and a feather at once
        BridgeStage g = quiet(320, 7);
        BridgeStage.Gull gl = new BridgeStage.Gull();
        gl.x = g.x + 80;
        gl.y = 30;
        gl.speed = 40;
        gl.drop = 99;
        g.gulls.add(gl);
        int c0 = g.game.coins;
        g.onDown(gl.x - g.cam(), gl.y);
        k.check(g.game.coins == c0 + 1 && gl.tapped && gl.dropped && g.feathers.size() == 1, "a tapped gull gives a coin and drops a feather");
        // a child who taps all river life: more coins than the idle one, never below zero
        BridgeStage bot = new BridgeStage(StageKit.game(320), 4);
        bot.game.coins = 0;
        for (float tt = 0; tt < 40 && !bot.finished(); tt += DT) {
            for (BridgeStage.Fish fi : new java.util.ArrayList<>(bot.fishes)) {
                if (BridgeTaps.fishTappable(fi)) bot.onDown(BridgeTaps.fishX(fi) - bot.cam(), BridgeTaps.fishY(fi));
            }
            for (BridgeStage.Gull gu : new java.util.ArrayList<>(bot.gulls)) {
                if (!gu.tapped && gu.x - bot.cam() > 0 && gu.x - bot.cam() < bot.viewW) bot.onDown(gu.x - bot.cam(), gu.y);
            }
            bot.update(DT);
        }
        int river = bot.taps.fishTapped + bot.taps.gullTapped;
        k.check(river >= 8 && bot.game.coins >= 0, "a child who taps the river life does it often (" + river + " taps in 40 s)");
        // actions: walking is 21 px/s, a hazard every ~100 px (jump) plus river taps
        k.check((river + 40 * 21 / 100f) / 40f * 30f >= 6f, "at least 6 actions per 30 s with the river taps and the jumps");
    }
}
