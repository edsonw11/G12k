package com.g12k.papai;

/** The coral reef dive: swimming up and down, jellyfish, ink, the chest, the turtle ride, fish, words, harder and a bot. */
public final class DiveStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("dive", DiveStage::new);
        carriedByTheCurrent(k);
        swimmingUpAndDown(k);
        staysInTheWater(k);
        jellyfishCostOneCoin(k);
        octopusInkIsHarmless(k);
        chestGivesCoins(k);
        pickupsGiveCoins(k);
        turtleRideIsFaster(k);
        streamIsFaster(k);
        fishPartAroundTheBoy(k);
        learnsTheWords(k);
        getsHarder(k);
        everyCompanionDives(k);
        botBeatsIdle(k);
        k.finish("DiveStageTest");
    }

    static DiveStage quiet(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 10;
        DiveStage s = new DiveStage(g, seed);
        s.things.clear();
        return s;
    }

    static void run(DiveStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    static void carriedByTheCurrent(StageKit k) {
        DiveStage s = quiet(320, 1);
        float x0 = s.x;
        run(s, 2);
        k.check(s.x > x0 + 40, "the current carries the divers right by itself (" + (int) (s.x - x0) + " px in 2 s)");
        k.check(s.title().equals("MERGULHO!") && s.music() == 2, "title and music");
    }

    static void swimmingUpAndDown(StageKit k) {
        DiveStage s = quiet(320, 1);
        float y0 = s.y;
        s.onDown(100, 20);
        run(s, 1);
        k.check(s.y < y0 - 20, "holding the top half swims up (" + (int) y0 + " to " + (int) s.y + ")");
        s.onUp(100, 20);
        float y1 = s.y;
        s.onDown(100, 160);
        run(s, 1);
        k.check(s.y > y1 + 20, "holding the bottom half swims down (" + (int) y1 + " to " + (int) s.y + ")");
        s.onMove(100, 30);
        run(s, 0.5f);
        k.check(s.vy < 0, "dragging to the top half turns the diver around");
        DiveStage f = quiet(320, 1);
        float a = f.y;
        run(f, 3);
        k.check(Math.abs(f.y - a) < 10, "without touching, the divers just float gently (" + (int) Math.abs(f.y - a) + " px)");
    }

    static void staysInTheWater(StageKit k) {
        DiveStage s = quiet(320, 1);
        s.onDown(0, 10);
        run(s, 8);
        boolean top = s.y >= DiveStage.TOP - 0.01f;
        s.onUp(0, 10);
        s.onDown(0, 170);
        run(s, 8);
        k.check(top && s.y <= DiveStage.BOTTOM + 0.01f && s.y > 100, "the diver stays between the surface and the sand");
    }

    static void jellyfishCostOneCoin(StageKit k) {
        DiveStage s = quiet(320, 1);
        DiveStage.Thing j = s.add(DiveStage.JELLY, s.x + 4, s.y);
        j.y0 = s.y;
        int before = s.game.coins;
        float x0 = s.x;
        run(s, 0.2f);
        k.check(before - s.game.coins == 1, "a jellyfish costs exactly 1 coin (" + (before - s.game.coins) + ")");
        k.check(s.wobble > 0 && s.blink > 0 && s.hits == 1, "the diver wobbles and blinks");
        k.check(s.game.sounds.contains(Game.S_BOING), "the jellyfish bounces with a boing");
        run(s, 0.6f);
        k.check(s.x < x0 + 10, "the bounce pushes him back a little");
        k.check(s.game.coins == before - 1, "no second charge while he blinks");
        DiveStage z = quiet(320, 1);
        z.game.coins = 0;
        z.add(DiveStage.JELLY, z.x + 4, z.y).y0 = z.y;
        run(z, 6);
        k.check(z.game.coins == 0 && !z.finished(), "coins never go below zero and it never ends");
    }

    static void octopusInkIsHarmless(StageKit k) {
        DiveStage s = quiet(320, 1);
        s.add(DiveStage.OCTOPUS, s.x + 40, s.y);
        int before = s.game.coins;
        run(s, 0.5f);
        k.check(s.inks == 1 && before - s.game.coins == 1, "the octopus inks once and it costs 1 coin");
        k.check(s.inkTime > 0 && s.inkTime <= 1f, "the screen is dark for up to 1 s");
        run(s, 1.2f);
        k.check(s.inkTime == 0, "the ink clears up");
        run(s, 3);
        k.check(s.game.coins == before - 1, "the same octopus never charges twice");
    }

    static void chestGivesCoins(StageKit k) {
        DiveStage s = quiet(320, 1);
        DiveStage.Thing c = s.add(DiveStage.CHEST, s.x + 30, DiveStage.floorY(s.x + 30) - 6);
        s.y = DiveStage.BOTTOM;
        int before = s.game.coins;
        run(s, 3);
        k.check(c.flag && s.game.coins - before >= 3, "the treasure chest opens and gives coins (+" + (s.game.coins - before) + ")");
        k.check(s.game.sounds.contains(Game.S_UNLOCK), "the chest plays the unlock sound");
        int after = s.game.coins;
        run(s, 2);
        k.check(s.game.coins == after, "a chest only opens once");
    }

    static void pickupsGiveCoins(StageKit k) {
        for (int kind : new int[]{DiveStage.RING, DiveStage.STARFISH, DiveStage.SEAHORSE, DiveStage.CLAM}) {
            DiveStage s = quiet(320, 1);
            float ty = kind == DiveStage.STARFISH || kind == DiveStage.CLAM ? DiveStage.BOTTOM : s.y;
            s.add(kind, s.x + 20, ty).y0 = ty;
            s.y = ty;
            int before = s.game.coins;
            run(s, 2);
            k.check(s.game.coins > before, "pickup kind " + kind + " gives coins (+" + (s.game.coins - before) + ")");
        }
    }

    static void turtleRideIsFaster(StageKit k) {
        DiveStage plain = quiet(320, 1);
        float base = plain.speed();
        DiveStage s = quiet(320, 1);
        s.add(DiveStage.TURTLE, s.x + 10, s.y);
        run(s, 0.3f);
        k.check(s.rideTime > 0 && s.rides == 1, "touching the turtle starts a ride");
        k.check(s.speed() > base * 1.8f, "the turtle ride is faster (" + (int) s.speed() + " vs " + (int) base + ")");
        float x0 = s.x;
        run(s, DiveStage.RIDE_TIME + 0.5f);
        k.check(s.rideTime <= 0 && s.speed() <= base + 0.01f, "the ride lasts a few seconds and ends");
        k.check(s.x - x0 > base * DiveStage.RIDE_TIME, "he travels further during the ride");
    }

    static void streamIsFaster(StageKit k) {
        DiveStage s = quiet(320, 1);
        float base = s.speed();
        s.add(DiveStage.STREAM, s.x - 10, s.y);
        k.check(s.speed() > base * 1.5f, "a stream pushes forward");
        s.y = DiveStage.BOTTOM;
        k.check(s.speed() <= base + 0.01f, "outside the stream band there is no push");
    }

    static void fishPartAroundTheBoy(StageKit k) {
        DiveStage s = quiet(320, 2);
        DiveStage.Thing f = s.add(DiveStage.FISH, s.x + 50, s.y);
        float closest = 999;
        for (float t = 0; t < 2.5f; t += DT) {
            s.update(DT);
            for (int i = 0; i < DiveStage.FX.length; i++) {
                float dx = Math.abs(s.fishX(f, i) - s.x);
                if (dx < 8) closest = Math.min(closest, Math.abs(s.fishY(f, i) - s.y));
            }
        }
        k.check(closest > 11, "the fish school parts around the boy (closest " + (int) closest + " px)");
    }

    static void learnsTheWords(StageKit k) {
        java.util.Set<String> en = new java.util.HashSet<>(), es = new java.util.HashSet<>();
        for (long seed = 1; seed <= 3; seed++) {
            Game g = StageKit.game(320);
            DiveStage s = new DiveStage(g, seed);
            StageKit.idle(s);
            for (String[] v : g.voice) (v[0].equals("en") ? en : es).add(v[1]);
        }
        String[] wantEn = {"FISH", "OCTOPUS", "TURTLE", "STARFISH", "SHARK", "JELLYFISH", "SEAHORSE", "TREASURE"};
        String[] wantEs = {"PEZ", "PULPO", "TORTUGA", "ESTRELLA DE MAR", "TIBURÓN", "MEDUSA", "CABALLITO DE MAR", "TESORO"};
        boolean all = true;
        for (int i = 0; i < wantEn.length; i++) if (!en.contains(wantEn[i]) || !es.contains(wantEs[i])) all = false;
        k.check(all, "all eight words are said in English and Spanish: " + en + " " + es);
    }

    static void getsHarder(StageKit k) {
        int early = 0, late = 0, curEarly = 0, curLate = 0;
        for (long seed = 1; seed <= 6; seed++) {
            DiveStage s = new DiveStage(StageKit.game(320), seed);
            for (DiveStage.Thing t : s.things) {
                if (t.kind == DiveStage.JELLY) {
                    if (t.x < DiveStage.LENGTH / 2) early++;
                    else late++;
                }
                if (t.kind == DiveStage.CURRENT) {
                    if (t.x < DiveStage.LENGTH / 2) curEarly++;
                    else curLate++;
                }
            }
        }
        k.check(late > early, "more jellyfish later (" + early + " then " + late + ")");
        k.check(curLate > curEarly, "more currents later (" + curEarly + " then " + curLate + ")");
        DiveStage c = quiet(320, 1);
        DiveStage.Thing cur = c.add(DiveStage.CURRENT, c.x - 5, 90);
        cur.dir = 1;
        float y0 = c.y;
        run(c, 1.5f);
        k.check(c.y > y0 + 15, "a current pushes the diver (" + (int) y0 + " to " + (int) c.y + ")");
    }

    static void everyCompanionDives(StageKit k) {
        for (int who = 0; who < Game.COMPANIONS; who++) {
            Game g = StageKit.game(320);
            g.companion = who;
            DiveStage s = new DiveStage(g, 3);
            k.check(StageKit.idle(s) > 0, "companion " + who + " dives to the end");
        }
    }

    /** A bot: takes the turtle and the streams, picks up coins, steers around jellyfish. */
    static float bot(long seed) {
        Game g = StageKit.game(320);
        g.coins = 10;
        DiveStage s = new DiveStage(g, seed);
        for (float t = 0; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            float ty = 90, bestScore = -1;
            for (DiveStage.Thing th : s.things) {
                float dx = th.x - s.x;
                if (th.done || th.flag || dx < -5 || dx > 170) continue;
                float score = th.kind == DiveStage.TURTLE ? 10 : th.kind == DiveStage.STREAM ? 8 : th.kind == DiveStage.CHEST || th.kind == DiveStage.RING ? 5
                        : th.kind == DiveStage.SEAHORSE || th.kind == DiveStage.STARFISH ? 3 : 0;
                if (score > 0 && score - dx / 100f > bestScore) {
                    bestScore = score - dx / 100f;
                    ty = th.kind == DiveStage.STREAM ? th.y : th.y;
                }
            }
            for (DiveStage.Thing th : s.things) {
                float dx = th.x - s.x;
                if (th.kind != DiveStage.JELLY || dx < -12 || dx > 60 || Math.abs(th.y - ty) > 24) continue;
                ty = th.y > ty ? th.y - 26 : th.y + 26;
                ty = Math.max(DiveStage.TOP, Math.min(DiveStage.BOTTOM, ty));
            }
            if (Math.abs(ty - s.y) > 4) s.onDown(0, ty < s.y ? 10 : 170);
            else s.onUp(0, 0);
            s.update(DT);
        }
        return s.finished() ? s.time : -1;
    }

    static void botBeatsIdle(StageKit k) {
        float botTotal = 0, idleTotal = 0;
        for (long seed = 1; seed <= 4; seed++) {
            float b = bot(seed);
            Game g = StageKit.game(320);
            g.coins = 10;
            float i = StageKit.idle(new DiveStage(g, seed));
            k.check(b > 0 && i > 0, "both finish (seed " + seed + ": bot " + (int) b + " s, idle " + (int) i + " s)");
            botTotal += b;
            idleTotal += i;
        }
        k.check(botTotal < idleTotal - 8, "a playing bot finishes faster than the idle child (" + (int) botTotal + " vs " + (int) idleTotal + ")");
        k.check(botTotal / 4 >= 55 && botTotal / 4 <= 110, "a playing child needs 55 to 110 s (" + (int) (botTotal / 4) + ")");
        k.check(idleTotal / 4 < 140, "the idle child still finishes in a reasonable time (" + (int) (idleTotal / 4) + " s)");
    }
}
