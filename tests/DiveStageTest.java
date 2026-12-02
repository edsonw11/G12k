package com.g12k.papai;

import com.g12k.papai.combat.BossPhases;
import com.g12k.papai.combat.EnemyFish;

/** The coral reef dive and the sunken ship with the shark boss: swimming up and down, jellyfish, ink, the chest, the turtle ride, fish, words, harder and a bot. */
public final class DiveStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("dive", DiveStage::new);
        carriedByTheCurrent(k);
        swimmingUpAndDown(k);
        autoPilot(k);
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
        harpoonButton(k);
        fishEnemies(k);
        sunkenShipFlow(k);
        bossFightIsGentle(k);
        bossWords(k);
        botBeatsTheBoss(k);
        idleChildBeatsTheBoss(k);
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

    /** Runs while keeping the diver at a depth (the test wants to touch a thing, not to swim). */
    static void runAt(DiveStage s, float y, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) {
            s.y = y;
            s.vy = 0;
            s.update(DT);
        }
    }

    static void swimmingUpAndDown(StageKit k) {
        DiveStage s = quiet(320, 1);
        run(s, 1.5f);
        float y0 = s.y;
        float maxSink = 0;
        k.check(s.vy > 5, "gravity slowly sinks the diver (vy " + s.vy + ")");
        s.onDown(100, 100);
        k.check(s.vy < -40 && s.strokes == 1, "a tap is a stroke up (vy " + s.vy + ")");
        s.onUp(100, 100);
        float top = y0;
        for (int i = 0; i < 90; i++) {
            s.update(DT);
            top = Math.min(top, s.y);
        }
        k.check(top < y0 - 10, "a stroke raises the diver (" + (int) y0 + " to " + (int) top + ")");
        DiveStage f = quiet(320, 1);
        for (int i = 0; i < 60 * 8 && f.y < DiveStage.BOTTOM - 1; i++) {
            f.update(DT);
            maxSink = Math.max(maxSink, f.vy);
        }
        k.check(maxSink > 10 && maxSink <= DiveStage.MAX_SINK + 0.01f, "the sink speed is capped (" + maxSink + ")");
        DiveStage h = quiet(320, 1);
        run(h, 7);
        h.onDown(100, 100);
        run(h, 4);
        k.check(h.strokes >= 5 && h.y < DiveStage.BOTTOM - 20, "holding a finger strokes again and again (" + h.strokes + ")");
    }

    static void autoPilot(StageKit k) {
        DiveStage s = quiet(320, 1);
        s.onDown(100, 100);
        s.onUp(100, 100);
        int n0 = s.strokes;
        run(s, DiveStage.IDLE_HINT - 0.5f);
        k.check(!s.auto, "no auto pilot before 4 s");
        run(s, 8);
        k.check(s.auto && s.strokes > n0 + 4, "after 4 s the auto pilot strokes gently (" + (s.strokes - n0) + ")");
        k.check(s.y > DiveStage.TOP + 10 && s.y < DiveStage.BOTTOM - 10, "the auto pilot keeps the diver afloat in the reef (" + (int) s.y + ")");
        DiveStage t = quiet(320, 1);
        int c = t.game.coins;
        run(t, 30);
        k.check(t.game.coins >= c - 1 && !t.finished(), "an idle diver loses at most a coin and is never out");
    }

    static void staysInTheWater(StageKit k) {
        DiveStage s = quiet(320, 1);
        run(s, 7);
        int before = s.game.coins;
        for (float t = 0; t < 8; t += DT) {
            if (((int) (t * 60)) % 20 == 0) s.onDown(0, 100);
            s.update(DT);
        }
        k.check(s.y >= DiveStage.TOP - 0.01f && s.y < DiveStage.TOP + 20 && s.bumps >= 1, "the surface stops the diver and only bumps (" + s.bumps + ")");
        k.check(before - s.game.coins <= s.bumps, "a surface bump costs 1 coin");
        s.onUp(0, 0);
        run(s, 6);
        k.check(s.y <= DiveStage.BOTTOM + 0.01f && !s.finished(), "the sand is a soft rest and never ends the stage");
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
        int before = s.game.coins;
        runAt(s, DiveStage.BOTTOM, 3);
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
            int before = s.game.coins;
            runAt(s, ty, 2);
            k.check(s.game.coins > before, "pickup kind " + kind + " gives coins (+" + (s.game.coins - before) + ")");
        }
    }

    static void turtleRideIsFaster(StageKit k) {
        DiveStage plain = quiet(320, 1);
        float base = plain.speed();
        DiveStage s = quiet(320, 1);
        s.add(DiveStage.TURTLE, s.x + 10, s.y);
        runAt(s, s.y, 0.3f);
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
            s.vy = 0;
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
        DiveStage n = quiet(320, 1);
        float y0 = c.y;
        run(c, 1.5f);
        run(n, 1.5f);
        k.check(c.y > n.y + 8, "a current pushes the diver (" + (int) n.y + " without, " + (int) c.y + " with)");
    }

    static void everyCompanionDives(StageKit k) {
        for (int who = 0; who < Game.COMPANIONS; who++) {
            Game g = StageKit.game(320);
            g.companion = who;
            DiveStage s = new DiveStage(g, 3);
            k.check(StageKit.idle(s) > 0, "companion " + who + " dives to the end");
        }
    }

    // the second half: harpoon, fish enemies, the shark boss

    static final float FIRE_X = 300, FIRE_Y = 150;

    static void fireButton(DiveStage s) {
        s.onDown(s.viewW - 20, FIRE_Y);
        s.onUp(s.viewW - 20, FIRE_Y);
    }

    static DiveStage atShip(long seed) {
        DiveStage s = quiet(320, seed);
        s.x = DiveStage.LENGTH + 1;
        run(s, 0.05f);
        return s;
    }

    static DiveStage atBoss(long seed) {
        DiveStage s = quiet(320, seed);
        s.combat.jumpToBoss();
        return s;
    }

    static void harpoonButton(StageKit k) {
        DiveStage r = quiet(320, 1);
        k.check(!r.combat.fighting() && !r.fingerPerJob(), "no harpoon button in the reef");
        r.onDown(300, 150);
        k.check(r.strokes == 1 && r.combat.harpoon.fired() == 0, "in the reef the whole screen is a swim stroke");
        DiveStage s = atShip(1);
        k.check(s.combat.part == DiveCombat.Part.SHIP && s.combat.fighting() && s.fingerPerJob(), "after the reef the harpoon button shows and every thumb has its own job");
        int strokes = s.strokes;
        fireButton(s);
        k.check(s.combat.harpoon.fired() == 1 && s.strokes == strokes && !s.touching, "a tap on the button fires and does not swim");
        fireButton(s);
        k.check(s.combat.harpoon.fired() == 1, "no second shot during the cooldown");
        run(s, HarpoonCooldown());
        fireButton(s);
        k.check(s.combat.harpoon.fired() == 2, "a shot after the cooldown");
        s.onDown(60, 100);
        fireButton(s);
        k.check(s.touching && s.strokes == strokes + 1, "firing with the other thumb does not stop the swimming thumb");
        s.onUp(60, 100);
        k.check(!s.touching, "lifting the swimming thumb stops the hold");
        k.check(DiveCombat.inFire(300, 150, 320) && !DiveCombat.inFire(100, 150, 320) && !DiveCombat.inFire(300, 20, 320), "the button zone is bottom right");
        for (int w : new int[]{240, 320, 420}) k.check(DiveCombat.inFire(w - 26, 150, w), "the button is inside the screen at " + w);
    }

    static float HarpoonCooldown() {
        return com.g12k.papai.combat.HarpoonRules.COOLDOWN + 0.05f;
    }

    static void fishEnemies(StageKit k) {
        DiveStage s = atShip(2);
        int coins = s.game.coins;
        EnemyFish f = new EnemyFish(5, s.x + 6, s.y);
        s.combat.fish.add(f);
        run(s, 0.05f);
        k.check(s.combat.hearts.hearts() == 2 && s.game.coins == coins, "a fish that touches the boy costs a heart and no coin");
        k.check(f.state() == EnemyFish.State.FLIPPED, "the fish flips away too (comic)");
        k.check(s.blink > 0, "the boy blinks");
        DiveStage h = atShip(2);
        int c0 = h.game.coins;
        EnemyFish t = new EnemyFish(6, h.x + 60, h.y);
        h.combat.fish.add(t);
        h.combat.harpoon.fire(h.x + 12, h.y);
        for (int i = 0; i < 60 && t.state() == EnemyFish.State.SWIMMING; i++) h.update(DT);
        k.check(t.state() != EnemyFish.State.SWIMMING && h.combat.flipped == 1, "a harpoon hit flips the fish away");
        k.check(h.game.coins == c0 + 1 && h.combat.hearts.hearts() == 3, "and gives a coin");
        k.check(h.wordEn.equals("PUFFERFISH") && h.wordEs.equals("PEZ GLOBO"), "the hit says the name of the fish");
        run(h, 3);
        k.check(h.combat.fish.stream().noneMatch(x -> x == t), "the flipped fish leaves");
        DiveStage e = atShip(2);
        for (int i = 0; i < 3; i++) {
            e.combat.fish.add(new EnemyFish(i, e.x + 5, e.y));
            run(e, 1.7f);
        }
        k.check(e.combat.hearts.hearts() == 3 && !e.finished() && e.game.coins >= 0, "losing all hearts in the ship refills them and nothing else happens");
        k.check(e.combat.part == DiveCombat.Part.SHIP, "still in the ship section");
    }

    static void sunkenShipFlow(StageKit k) {
        for (int w : new int[]{240, 320, 420}) {
            Game g = StageKit.game(w);
            DiveStage s = new DiveStage(g, 4);
            int chests = 0, ships = 0;
            for (DiveStage.Thing t : s.things) {
                if (t.kind == DiveStage.SHIP) ships++;
                if (t.kind == DiveStage.CHEST && t.x > DiveStage.LENGTH) chests++;
            }
            k.check(ships == 2 && chests == 1, "the ship section has two wrecks and a chest to collect (w" + w + ")");
            boolean reefKept = false;
            for (DiveStage.Thing t : s.things) if (t.kind == DiveStage.FISH && t.x < DiveStage.LENGTH) reefKept = true;
            k.check(reefKept, "the reef is still there");
        }
        DiveStage s = new DiveStage(StageKit.game(320), 3);
        int spawned = 0;
        int max = 0;
        for (float t = 0; t < 120 && s.combat.part != DiveCombat.Part.BOSS; t += DT) {
            s.update(DT);
            max = Math.max(max, s.combat.fish.size());
        }
        k.check(s.combat.part == DiveCombat.Part.BOSS, "the swimmer reaches the shark arena");
        k.check(s.combat.fish.size() >= 0 && max >= 1 && max <= 5, "small fish come at him, never a crowd (" + max + " at once)");
        k.check(s.x >= DiveCombat.ARENA_X - 0.5f && s.progress() >= 0.7f && s.progress() < 1f, "the camera stops in the arena");
        run(s, 2);
        float x = s.x;
        run(s, 2);
        k.check(s.x == x && x == DiveCombat.ARENA_X, "and stays there");
        DiveStage q = quiet(320, 1);
        q.things.add(new DiveStage.Thing());
        DiveStage.Thing chest = q.add(DiveStage.CHEST, q.x + 4, q.y);
        int c = q.game.coins;
        runAt(q, q.y, 0.2f);
        k.check(chest.flag && q.game.coins == c + 5, "the chest gives coins");
    }

    static void bossFightIsGentle(StageKit k) {
        DiveStage s = atBoss(5);
        BossPhases b = s.combat.boss;
        k.check(s.combat.part == DiveCombat.Part.BOSS && b != null && b.phase() == BossPhases.Phase.ONE && b.bossHeartsMax() == 3, "the arena starts the 3 phase boss");
        k.check(s.combat.hearts.hearts() == 3, "the boy has 3 hearts");
        int coins = s.game.coins;
        // let the shark charge at a boy who never moves until all his hearts are gone
        for (float t = 0; t < 60 && s.combat.phaseRestarts == 0; t += DT) {
            s.y = 88;
            s.vy = 0;
            s.idle = 0; // a child who is playing (no autopilot) but never moves
            s.update(DT);
        }
        k.check(s.combat.phaseRestarts >= 1, "a boy who lets the shark hit him loses his hearts");
        k.check(s.combat.hearts.hearts() == 3 && s.combat.hearts.invulnerable(), "the hearts refill at once");
        k.check(b.phase() == BossPhases.Phase.ONE && b.bossHearts() == 3 && b.losses() >= 1, "only the current phase starts again");
        k.check(!s.finished() && s.combat.part == DiveCombat.Part.BOSS && s.x == DiveCombat.ARENA_X, "the stage is not restarted and is not over");
        k.check(s.game.coins >= coins, "no coin was lost");
        DiveStage p = atBoss(5);
        BossPhases pb = p.combat.boss;
        for (float t = 0; t < 20 && pb.state() != BossPhases.State.CIRCLE; t += DT) p.update(DT);
        p.combat.harpoon.fire(p.x, pb.y());
        // a shot right on the shark
        p.combat.harpoon.shots().get(0).x = p.combat.worldX(pb.x()) - 5;
        p.combat.harpoon.shots().get(0).y = pb.y();
        int hearts = p.combat.hearts.hearts();
        p.update(DT);
        k.check(pb.phase() == BossPhases.Phase.TWO && pb.bossHearts() == 2, "a harpoon hit while it circles moves it to phase 2");
        p.combat.hearts.hit();
        p.update(DT);
        k.check(p.combat.hearts.hearts() == 3 || p.combat.hearts.hearts() == hearts, "the boy's hearts are full for the new phase");
    }

    static void bossWords(StageKit k) {
        Game g = StageKit.game(320);
        DiveStage s = new DiveStage(g, 5);
        s.things.clear();
        s.combat.jumpToBoss();
        BossPhases b = s.combat.boss;
        int hits = 0;
        for (float t = 0; t < 90 && !s.finished() && hits < 4; t += DT) {
            s.y = 88;
            s.vy = 0;
            s.combat.hearts.refill();
            if (b.hittable() && s.combat.harpoon.canFire() && !b.defeated()) {
                s.combat.harpoon.fire(s.x, b.y());
                hits++;
            }
            s.update(DT);
        }
        int en = 0, es = 0, harp = 0;
        for (String[] v : g.voice) {
            if (v[0].equals("en") && v[1].equals("SHARK")) en++;
            if (v[0].equals("es") && v[1].equals("TIBURÓN")) es++;
            if (v[0].equals("en") && v[1].equals("HARPOON")) harp++;
        }
        k.check(en == 1 && es == 1, "harpoon hits on the shark say SHARK and TIBURÓN once (" + en + ", " + es + ")");
        Game g2 = StageKit.game(320);
        DiveStage a = new DiveStage(g2, 6);
        a.x = DiveStage.LENGTH + 1;
        a.things.clear();
        run(a, 0.1f);
        a.x = DiveStage.LENGTH + 2;
        run(a, 0.1f);
        int h = 0, hes = 0;
        for (String[] v : g2.voice) {
            if (v[0].equals("en") && v[1].equals("HARPOON")) h++;
            if (v[0].equals("es") && v[1].equals("ARPÓN")) hes++;
        }
        k.check(h == 1 && hes == 1, "HARPOON and ARPÓN are said once when the button appears (" + h + ", " + hes + ")");
    }

    /** What the bot wants at a depth: the reef logic, then fish and the shark in the second half. */
    static float botTarget(DiveStage s) {
        float ty = 90, bestScore = -1;
        for (DiveStage.Thing th : s.things) {
            float dx = th.x - s.x;
            if (th.done || th.flag || dx < -5 || dx > 170) continue;
            float score = th.kind == DiveStage.TURTLE ? 10 : th.kind == DiveStage.STREAM ? 8 : th.kind == DiveStage.CHEST || th.kind == DiveStage.RING ? 5
                    : th.kind == DiveStage.SEAHORSE || th.kind == DiveStage.STARFISH ? 3 : 0;
            if (score > 0 && score - dx / 100f > bestScore) {
                bestScore = score - dx / 100f;
                ty = th.y;
            }
        }
        for (DiveStage.Thing th : s.things) {
            float dx = th.x - s.x;
            if (th.kind != DiveStage.JELLY || dx < -12 || dx > 60 || Math.abs(th.y - ty) > 24) continue;
            ty = th.y > ty ? th.y - 26 : th.y + 26;
            ty = Math.max(DiveStage.TOP, Math.min(DiveStage.BOTTOM, ty));
        }
        return ty;
    }

    /** A bot: the reef as before, then it shoots every fish, dodges every charge and aims at the shark. Returns the seconds (or -1). */
    static float bot(long seed) {
        Game g = StageKit.game(320);
        g.coins = 10;
        DiveStage s = new DiveStage(g, seed);
        float cool = 0;
        for (float t = 0; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            float ty = botTarget(s);
            boolean aim = false;
            DiveCombat c = s.combat;
            if (c.part == DiveCombat.Part.TREASURE) {
                ty = c.treasureY;
            } else if (c.boss != null && (c.boss.state() == BossPhases.State.TELEGRAPH || c.boss.state() == BossPhases.State.CHARGE)) {
                ty = c.boss.laneY() < 88 ? c.boss.laneY() + 50 : c.boss.laneY() - 50;
                ty = Math.max(DiveStage.TOP + 6, Math.min(DiveStage.BOTTOM - 6, ty));
            } else if (c.fighting()) {
                EnemyFish near = null;
                for (EnemyFish f : c.fish) {
                    float dx = f.x() - s.x;
                    if (f.state() == EnemyFish.State.SWIMMING && dx > 8 && dx < 120 && (near == null || dx < near.x() - s.x)) near = f;
                }
                if (near != null) {
                    ty = near.y();
                    aim = true;
                } else if (c.boss != null && c.boss.hittable()) {
                    ty = c.boss.aimY(s.boyScreenX() + 12, com.g12k.papai.combat.HarpoonRules.SPEED);
                    aim = true;
                }
            }
            cool -= DT;
            if (s.y > ty + 3 && s.vy > -10 && cool <= 0) {
                s.onDown(0, 100);
                s.onUp(0, 100);
                cool = 0.3f;
            }
            if (aim && Math.abs(s.y - ty) < 5 && c.harpoon.canFire()) fireButton(s);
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
        k.check(idleTotal / 4 < 200, "the idle child still finishes in a reasonable time (" + (int) (idleTotal / 4) + " s)");
    }

    static void botBeatsTheBoss(StageKit k) {
        float total = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Game g = StageKit.game(320);
            g.coins = 10;
            DiveStage s = new DiveStage(g, seed);
            float b = bot(seed);
            total += b;
            k.check(b > 0, "the bot beats the shark and finishes (seed " + seed + ": " + (int) b + " s)");
        }
        k.check(total / 4 >= 60 && total / 4 <= 135, "a playing child needs 60 to 135 s (" + (int) (total / 4) + ")");
        Game g = StageKit.game(320);
        g.coins = 10;
        DiveStage s = new DiveStage(g, 2);
        float t = 0;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            if (s.combat.part == DiveCombat.Part.BOSS) break;
            s.update(DT);
        }
        k.check(s.combat.part == DiveCombat.Part.BOSS && s.combat.hearts.max() == 3, "the swim reaches the boss");
    }

    static void idleChildBeatsTheBoss(StageKit k) {
        for (long seed = 1; seed <= 3; seed++) {
            Game g = StageKit.game(320);
            g.coins = 10;
            DiveStage s = new DiveStage(g, seed);
            float t = StageKit.idle(s);
            k.check(t > 0 && t < 215, "an idle child finishes the whole dive (seed " + seed + ": " + (int) t + " s)");
            k.check(s.combat.boss != null && s.combat.boss.defeated() && s.combat.boss.bossHearts() == 0, "the idle child's shark ends defeated (hits " + s.combat.bossHits + ", restarts " + s.combat.phaseRestarts + ")");
            k.check(g.coins >= 10, "and no coins were lost on the way");
        }
        DiveStage a = atBoss(1);
        a.onDown(10, 10);
        a.onUp(10, 10);
        run(a, 1);
        k.check(!a.auto || a.idle > 0, "the autopilot only starts after a pause");
    }
}
