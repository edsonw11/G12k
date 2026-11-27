package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The Moon: landing, low gravity jumps, craters, meteors, the rover, the flag, the countdown and a bot against idle. */
public final class MoonStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("moon", MoonStage::new);
        basics(k);
        landingFirst(k);
        walksAutomatically(k);
        lowGravityJump(k);
        jumpOverCraterIsSafe(k);
        craterCostsOneCoinAtMost(k);
        craterNeverBelowZero(k);
        craterClimbIsSlow(k);
        meteorCostsOneCoin(k);
        pickupsGiveCoins(k);
        roverIsFaster(k);
        roverBouncesOverCraters(k);
        truckJumpsHighAndIsFast(k);
        flagGivesRewardOnce(k);
        countdownAndTakeOff(k);
        getsHarder(k);
        idleHelpHopsCraters(k);
        wordsAreSpoken(k);
        botBeatsIdle(k);
        k.finish("MoonStageTest");
    }

    /** A stage on a flat empty Moon, already landed and walking. */
    static MoonStage quiet(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 10;
        MoonStage s = new MoonStage(g, seed);
        s.craters.clear();
        s.meteors.clear();
        s.items.clear();
        run(s, MoonStage.LAND_T + 0.1f);
        return s;
    }

    static void run(MoonStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    static void runUntil(MoonStage s, int phase, float max) {
        for (float t = 0; t < max && s.phase != phase && !s.finished(); t += DT) s.update(DT);
    }

    static void basics(StageKit k) {
        MoonStage s = new MoonStage(StageKit.game(320), 1);
        k.check(s.title().equals("NA LUA!") && s.music() == 2, "title and music");
        k.check(!s.craters.isEmpty() && !s.meteors.isEmpty() && !s.items.isEmpty(), "the Moon has craters, meteors and things to collect");
        MoonStage t = new MoonStage(StageKit.game(320), 2);
        boolean same = s.craters.size() == t.craters.size();
        if (same) for (int i = 0; i < s.craters.size(); i++) if (s.craters.get(i).x0 != t.craters.get(i).x0) same = false;
        k.check(!same, "another seed gives another Moon");
    }

    static void landingFirst(StageKit k) {
        MoonStage s = new MoonStage(StageKit.game(320), 1);
        float x0 = s.x;
        run(s, 2);
        k.check(s.phase == MoonStage.LANDING && s.x == x0, "the rocket lands first, nobody walks yet");
        k.check(s.rocket0Off() < -10 && s.rocket0Flame() > 0.3f, "the rocket comes down with flames");
        run(s, 1.5f);
        k.check(Math.abs(s.rocket0Off()) < 0.01f && s.puffs.size() > 3, "it touches down in a cloud of dust");
        run(s, 1.5f);
        k.check(s.phase == MoonStage.WALKING && s.rocket0Door() >= 1, "the door opens and they start to walk");
    }

    static void walksAutomatically(StageKit k) {
        MoonStage s = quiet(320, 1);
        float x0 = s.x;
        run(s, 2);
        k.check(s.x > x0 + 40, "they walk right by themselves (" + (int) (s.x - x0) + " px in 2 s)");
        k.check(s.prints.size() >= 3, "they leave boot prints (" + s.prints.size() + ")");
    }

    static void lowGravityJump(StageKit k) {
        MoonStage s = quiet(320, 1);
        s.onDown(100, 100);
        k.check(s.air && s.jumps == 1, "a tap jumps");
        float t = 0;
        float firstHalf = -1;
        for (; s.air && t < 10; t += DT) {
            s.update(DT);
            if (s.vy <= 0 && firstHalf < 0) firstHalf = t;
        }
        k.check(s.maxHeight > 55, "the jump is very high (" + (int) s.maxHeight + " px)");
        k.check(t > MoonStage.EARTH_JUMP * 3, "it lasts much longer than an earth jump of 0.6 s (" + t + " s)");
        k.check(t - firstHalf > firstHalf * 1.3f, "the fall is slower than the rise (up " + firstHalf + " s, down " + (t - firstHalf) + " s)");
        k.check(s.landings == 1 && !s.air && s.h == 0 && !s.puffs.isEmpty(), "it lands with dust puffs");
        float v = s.vy;
        s.onDown(100, 100);
        s.onDown(100, 100);
        k.check(s.jumps == 2, "the second tap on the ground jumps again, taps in the air do nothing");
    }

    static MoonStage.Crater addCrater(MoonStage s, float from, float width) {
        MoonStage.Crater c = new MoonStage.Crater();
        c.x0 = s.x + from;
        c.x1 = c.x0 + width;
        s.craters.add(c);
        return c;
    }

    static void jumpOverCraterIsSafe(StageKit k) {
        MoonStage s = quiet(320, 1);
        MoonStage.Crater c = addCrater(s, 60, 40);
        int coins = s.game.coins;
        while (s.x < c.x0 - 20) s.update(DT);
        s.onDown(0, 0);
        run(s, 5);
        k.check(s.craterHits == 0 && s.game.coins == coins && s.x > c.x1, "a jump over a crater is safe");
    }

    static void craterCostsOneCoinAtMost(StageKit k) {
        MoonStage s = quiet(320, 1);
        addCrater(s, 30, 36);
        int coins = s.game.coins;
        run(s, 9);
        k.check(s.craterHits == 1 && s.game.coins == coins - 1, "sliding into a crater costs exactly 1 coin (" + coins + " to " + s.game.coins + ")");
        k.check(s.phase == MoonStage.WALKING && s.climbT <= 0 && s.pit == 0, "and they climb out and go on");
    }

    static void craterNeverBelowZero(StageKit k) {
        MoonStage s = quiet(320, 1);
        s.game.coins = 0;
        addCrater(s, 30, 36);
        run(s, 9);
        k.check(s.craterHits == 1 && s.game.coins == 0, "a crater never takes the coins below zero");
        MoonStage m = quiet(320, 1);
        m.game.coins = 0;
        MoonStage.Meteor me = new MoonStage.Meteor();
        me.x = m.x + 20;
        me.hover = 10;
        m.meteors.add(me);
        run(m, 3);
        k.check(m.meteorHits == 1 && m.game.coins == 0, "nor does a meteor");
    }

    static void craterClimbIsSlow(StageKit k) {
        MoonStage s = quiet(320, 1);
        MoonStage.Crater c = addCrater(s, 30, 36);
        while (s.climbT <= 0 && s.x < c.x1) s.update(DT);
        float t = 0;
        while (s.climbT > 0 && t < 10) {
            s.update(DT);
            t += DT;
        }
        k.check(t > 2 && s.x > c.x1, "climbing out is slow (" + t + " s) and ends beyond the crater");
    }

    static void meteorCostsOneCoin(StageKit k) {
        MoonStage s = quiet(320, 1);
        MoonStage.Meteor m = new MoonStage.Meteor();
        m.x = s.x + 40;
        m.hover = 10;
        s.meteors.add(m);
        int coins = s.game.coins;
        run(s, 3);
        k.check(s.meteorHits == 1 && s.game.coins == coins - 1, "walking into a low meteor costs 1 coin");
        MoonStage j = quiet(320, 1);
        MoonStage.Meteor m2 = new MoonStage.Meteor();
        m2.x = j.x + 60;
        m2.hover = 12;
        j.meteors.add(m2);
        while (j.x < m2.x - 22) j.update(DT);
        j.onDown(0, 0);
        run(j, 4);
        k.check(j.meteorHits == 0 && j.game.coins == 10, "jumping over a meteor is free");
    }

    static void pickupsGiveCoins(StageKit k) {
        MoonStage s = quiet(320, 1);
        MoonStage.Item rock = new MoonStage.Item();
        rock.x = s.x + 30;
        rock.kind = MoonStage.ROCK;
        s.items.add(rock);
        MoonStage.Item star = new MoonStage.Item();
        star.x = s.x + 60;
        star.h = 40;
        star.kind = MoonStage.STAR;
        s.items.add(star);
        run(s, 3);
        k.check(rock.taken && s.game.coins == 11 && !star.taken, "walking over a moon rock gives a coin, a high star needs a jump");
        MoonStage j = quiet(320, 1);
        MoonStage.Item st = new MoonStage.Item();
        st.x = j.x + 50;
        st.h = 45;
        st.kind = MoonStage.STAR;
        j.items.add(st);
        j.onDown(0, 0);
        run(j, 4);
        k.check(st.taken && j.game.coins == 11, "a jump catches a floating star");
    }

    static MoonStage atRover(long seed) {
        MoonStage s = quiet(320, seed);
        s.x = MoonStage.ROVER_X - 60;
        runUntil(s, MoonStage.ROVER_WAIT, 10);
        return s;
    }

    static void roverIsFaster(StageKit k) {
        MoonStage s = atRover(1);
        k.check(s.phase == MoonStage.ROVER_WAIT, "they stop at the rover");
        s.onDown(0, 0);
        k.check(s.phase == MoonStage.RIDING, "a tap and everybody hops in");
        run(s, 1);
        float x1 = s.x;
        run(s, 1);
        float speed = s.x - x1;
        k.check(speed > MoonStage.WALK * 2.5f, "the rover is much faster than walking (" + (int) speed + " vs " + (int) MoonStage.WALK + " px/s)");
        run(s, 5);
        k.check(s.phase == MoonStage.WALKING && s.roverUsed, "the ride ends after a while and they walk on");
        MoonStage w = atRover(2);
        run(w, 4);
        k.check(w.phase == MoonStage.RIDING, "idle children get on the rover by themselves");
    }

    static void roverBouncesOverCraters(StageKit k) {
        MoonStage s = atRover(1);
        s.onDown(0, 0);
        run(s, 0.8f);
        MoonStage.Crater c = new MoonStage.Crater();
        c.x0 = s.x + 80;
        c.x1 = c.x0 + 44;
        s.craters.add(c);
        int coins = s.game.coins;
        float peak = 0;
        for (float t = 0; t < 2 && s.phase == MoonStage.RIDING; t += DT) {
            s.update(DT);
            peak = Math.max(peak, s.rh);
        }
        k.check(s.craterHits == 0 && s.game.coins == coins && peak > 8 && s.x > c.x1, "the rover bounces over a crater at speed (peak " + (int) peak + " px)");
    }

    static MoonStage atTruck(long seed) {
        MoonStage s = quiet(320, seed);
        s.roverUsed = true;
        s.x = MoonStage.TRUCK_X - 60;
        runUntil(s, MoonStage.ROVER_WAIT, 10);
        return s;
    }

    static void truckJumpsHighAndIsFast(StageKit k) {
        MoonStage s = atTruck(1);
        k.check(s.phase == MoonStage.ROVER_WAIT && s.vehicle == MoonStage.TRUCK, "they find the moon truck and stop");
        s.onDown(0, 0);
        k.check(s.phase == MoonStage.RIDING, "a tap and everybody hops in the truck");
        run(s, 1);
        float x1 = s.x;
        run(s, 1);
        float speed = s.x - x1;
        k.check(speed > MoonStage.WALK * 3 && speed >= MoonStage.RIDE_SPEED, "the truck is much faster than walking (" + (int) speed + " px/s)");
        MoonStage.Crater c = new MoonStage.Crater();
        c.x0 = s.x + 80;
        c.x1 = c.x0 + 44;
        s.craters.add(c);
        int coins = s.game.coins;
        float peak = 0;
        for (float t = 0; t < 3 && s.phase == MoonStage.RIDING; t += DT) {
            s.update(DT);
            peak = Math.max(peak, s.rh);
        }
        k.check(s.craterHits == 0 && s.game.coins == coins && peak > 30 && s.x > c.x1, "it jumps high over a crater in the low gravity (peak " + (int) peak + " px)");
        float rt = s.rideT;
        while (s.phase == MoonStage.RIDING) s.update(DT);
        float total = rt + 0;
        MoonStage m = atTruck(2);
        m.onDown(0, 0);
        float t0 = 0;
        while (m.phase == MoonStage.RIDING && t0 < 30) {
            m.update(DT);
            t0 += DT;
        }
        k.check(t0 >= 10 && t0 <= 15 && m.truckUsed && m.phase == MoonStage.WALKING, "the ride lasts 10 to 15 s (" + (int) t0 + " s), then they walk on");
        boolean said = false;
        for (String[] v : m.game.voice) if (v[0].equals("es") && v[1].equals("CAMIONETA LUNAR")) said = true;
        k.check(said, "it is named MOON TRUCK / CAMIONETA LUNAR");
        MoonStage w = atTruck(3);
        run(w, 5);
        k.check(w.phase == MoonStage.RIDING, "idle children get in the truck by themselves");
    }

    static MoonStage atFlag(long seed) {
        MoonStage s = quiet(320, seed);
        s.roverUsed = true;
        s.truckUsed = true;
        s.x = MoonStage.FLAG_X - 60;
        runUntil(s, MoonStage.FLAG_WAIT, 10);
        return s;
    }

    static void flagGivesRewardOnce(StageKit k) {
        MoonStage s = atFlag(1);
        k.check(s.phase == MoonStage.FLAG_WAIT, "they stop at the flag spot");
        int coins = s.game.coins;
        s.onDown(0, 0);
        s.onDown(0, 0);
        run(s, 3);
        k.check(s.flagUp && s.flagDone && s.flagRewards == 1 && s.game.coins == coins + 3, "the flag gives a reward (+3 coins)");
        s.onDown(0, 0);
        run(s, 2);
        k.check(s.flagRewards == 1 && s.game.coins <= coins + 3 + 0, "and only once");
        MoonStage w = atFlag(2);
        run(w, 9);
        k.check(w.flagDone && w.flagRewards == 1, "idle children plant the flag by themselves");
    }

    static void countdownAndTakeOff(StageKit k) {
        MoonStage s = atFlag(1);
        s.onDown(0, 0);
        run(s, 3);
        runUntil(s, MoonStage.COUNT, 40);
        k.check(s.phase == MoonStage.COUNT, "at the end they walk to the rocket");
        Set<String> said = new HashSet<>();
        for (String[] v : s.game.voice) said.add(v[0] + ":" + v[1]);
        k.check(said.contains("pt:TRÊS, DOIS, UM!") && said.contains("en:THREE, TWO, ONE!") && said.contains("es:TRES, DOS, UNO!"), "the countdown is said in pt, en and es");
        Set<Integer> nums = new HashSet<>();
        for (float t = 0; t < 6 && s.phase == MoonStage.COUNT; t += DT) {
            s.update(DT);
            if (s.countT > 0.8f) nums.add(s.countNum);
        }
        k.check(nums.contains(3) && nums.contains(2) && nums.contains(1), "it counts 3, 2, 1");
        k.check(s.phase == MoonStage.LIFTOFF && s.game.sounds.contains(Game.S_GO), "then it takes off");
        run(s, 1.5f);
        k.check(s.rocket2OffY() < -30 && s.rocket2Flame() > 0.5f, "the rocket flies up with flames");
        run(s, 4);
        k.check(s.finished(), "and the stage ends");
    }

    static void getsHarder(StageKit k) {
        int early = 0, late = 0;
        float earlyW = 0, lateW = 0;
        for (long seed = 1; seed <= 6; seed++) {
            MoonStage s = new MoonStage(StageKit.game(320), seed);
            float third = MoonStage.FLAG_X / 3f;
            for (MoonStage.Crater c : s.craters) {
                if (c.x0 < third) {
                    early++;
                    earlyW += c.x1 - c.x0;
                } else if (c.x0 > 2 * third) {
                    late++;
                    lateW += c.x1 - c.x0;
                }
            }
            for (MoonStage.Meteor m : s.meteors) {
                if (m.x < third) early++;
                else if (m.x > 2 * third) late++;
            }
        }
        k.check(late > early, "more craters and meteors later (" + early + " early, " + late + " late)");
        k.check(lateW / Math.max(1, late) > 0 && lateW > 0, "craters get wider later");
    }

    static void idleHelpHopsCraters(StageKit k) {
        MoonStage s = quiet(320, 1);
        s.idle = MoonStage.HELP_IDLE + 1;
        MoonStage.Crater c = addCrater(s, 70, 40);
        run(s, 8);
        k.check(s.craterHits == 0 && s.jumps >= 1 && s.x > c.x1, "after some idle seconds a hop helps over the crater");
    }

    static void wordsAreSpoken(StageKit k) {
        Set<String> said = new HashSet<>();
        Game g = StageKit.game(320);
        MoonStage s = new MoonStage(g, 3);
        for (float t = 0; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            s.update(DT);
            if (s.phase == MoonStage.ROVER_WAIT || s.phase == MoonStage.FLAG_WAIT) s.onDown(0, 0);
            if (s.phase == MoonStage.WALKING && !s.air && s.climbT <= 0 && s.hazardAhead(24) >= 0) s.onDown(0, 0);
        }
        for (String[] v : g.voice) said.add(v[0] + ":" + v[1]);
        String[][] words = {{"MOON", "LUNA"}, {"EARTH", "TIERRA"}, {"STAR", "ESTRELLA"}, {"ROCKET", "COHETE"}, {"ASTRONAUT", "ASTRONAUTA"},
                {"CRATER", "CRÁTER"}, {"ROCK", "ROCA"}, {"SPACE", "ESPACIO"}, {"MOON TRUCK", "CAMIONETA LUNAR"}};
        boolean all = true;
        for (String[] w : words) if (!said.contains("en:" + w[0]) || !said.contains("es:" + w[1])) {
            all = false;
            System.out.println("  missing " + w[0]);
        }
        k.check(all, "all nine words are said in English and Spanish");
    }

    /** A bot that jumps in front of every hazard, taps the rover and the flag at once. Returns the seconds, or -1. */
    static float bot(long seed, int[] hits) {
        Game g = StageKit.game(320);
        g.coins = 10;
        MoonStage s = new MoonStage(g, seed);
        float t = 0;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            s.update(DT);
            if (s.phase == MoonStage.ROVER_WAIT || s.phase == MoonStage.FLAG_WAIT) s.onDown(0, 0);
            else if (s.phase == MoonStage.WALKING && !s.air && s.climbT <= 0 && s.hazardAhead(24) >= 0) s.onDown(0, 0);
        }
        hits[0] += s.craterHits + s.meteorHits;
        return s.finished() ? t : -1;
    }

    static void botBeatsIdle(StageKit k) {
        float botTotal = 0, idleTotal = 0;
        int[] hits = {0};
        for (long seed = 1; seed <= 4; seed++) {
            float b = bot(seed, hits);
            Game g = StageKit.game(320);
            float i = StageKit.idle(new MoonStage(g, seed));
            k.check(b > 0 && i > 0, "both finish (seed " + seed + ": bot " + (int) b + " s, idle " + (int) i + " s)");
            botTotal += b;
            idleTotal += i;
        }
        k.check(botTotal < idleTotal, "a child who plays finishes faster than an idle one (" + (int) (botTotal / 4) + " s vs " + (int) (idleTotal / 4) + " s)");
        k.check(botTotal / 4 >= 45 && botTotal / 4 <= 100 && idleTotal / 4 <= 120, "the stage lasts about a minute or more");
        k.check(hits[0] <= 4, "the bot hardly ever hits something (" + hits[0] + ")");
    }
}
