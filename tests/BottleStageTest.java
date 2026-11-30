package com.g12k.papai;

/** The bottle climb: walking, ladders, jumping over toys, hits, the pillow power, the ending and the idle helper. */
public final class BottleStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("bottle", BottleStage::new);
        walkingMovesAlongTheFloor(k);
        climbsOnlyAtALadder(k);
        jumpingOverAToyGivesCoins(k);
        theButtonAndAQuickTapJump(k);
        theJumpClearsEveryToy(k);
        jumpBufferingWorks(k);
        theIdleCompanionJumpsToys(k);
        pleaseJumpHintShows(k);
        aHitCostsOneCoinAndBlinks(k);
        downMoveRules(k);
        penaltyAmountsNeverNegative(k);
        everyToyCanBeDodgedByJumpOrDrop(k);
        toysComeOnBothLevels(k);
        aClumsyChildStillFinishes(k);
        staysOnScreenAndOnTheFloors(k);
        toysRollDownAndLeave(k);
        pillowBonksToys(k);
        reachingTheBottleEndsTheStage(k);
        idleAndBot(k);
        k.finish("BottleStageTest");
    }

    static BottleStage quiet(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 10;
        BottleStage s = new BottleStage(g, seed);
        s.spawnOn = false;
        s.pillows.clear();
        return s;
    }

    static void run(BottleStage s, float seconds) {
        for (float t = 0; t < seconds && !s.finished(); t += DT) s.update(DT);
    }

    static void walkingMovesAlongTheFloor(StageKit k) {
        BottleStage s = quiet(320, 1);
        float x0 = s.x;
        s.onDown(10, 100);
        run(s, 1);
        k.check(s.x < x0 - 25, "holding the left quarter walks left (" + (int) (x0 - s.x) + " px)");
        k.check(Math.abs(s.feet - s.floorY(s.floor, s.x)) < 0.01f, "the companion walks on the floor");
        float x1 = s.x;
        s.onMove(310, 100);
        run(s, 0.5f);
        k.check(s.x > x1, "holding the right quarter walks right");
        s.onUp(310, 100);
        float x2 = s.x;
        run(s, 0.5f);
        k.check(s.x == x2, "letting go stops");
    }

    static void climbsOnlyAtALadder(StageKit k) {
        BottleStage s = quiet(320, 2);
        s.x = s.ladderX[0] + 40;
        s.onDown(160, 100);
        s.onUp(160, 100);
        k.check(!s.climbing && s.air, "a middle tap away from a ladder jumps, no climbing");
        run(s, 2);
        k.check(s.floor == 0, "still on the ground away from the ladder");
        s.x = s.ladderX[0] + 3;
        k.check(s.atLadder(), "standing at the ladder bottom shows the UP button");
        float[] b = s.upButton();
        s.onDown(b[0], b[1]);
        s.onUp(b[0], b[1]);
        k.check(s.climbing, "the UP button climbs");
        run(s, 2);
        k.check(s.floor == 1 && !s.climbing, "the climb ends on the next plank");
        // holding toward a ladder climbs by itself
        BottleStage h = quiet(320, 2);
        h.onDown(10, 100);
        run(h, 6);
        k.check(h.floor >= 1, "holding a direction at a ladder climbs it by itself");
    }

    static void jumpingOverAToyGivesCoins(StageKit k) {
        BottleStage s = quiet(320, 3);
        s.floor = 2;
        s.x = s.ladderX[2] - 60;
        s.feet = s.floorY(2, s.x);
        BottleStage.Roller r = s.spawn(BottleStage.BALL);
        r.floor = 2;
        r.dir = BottleStage.DIR[2];
        r.x = s.x - 40;
        r.y = s.floorY(2, r.x) - r.r();
        int coins = s.game.coins;
        boolean jumped = false;
        for (float t = 0; t < 3; t += DT) {
            if (!jumped && s.x - r.x < 8) {
                s.jump();
                jumped = true;
            }
            s.update(DT);
        }
        k.check(s.jumpsOver == 1 && s.game.coins == coins + 1 && s.hits == 0, "jumping over a rolling toy gives a coin, no hit");
    }

    static void theButtonAndAQuickTapJump(StageKit k) {
        BottleStage s = quiet(320, 20);
        float[] b = s.jumpButton();
        k.check(b[0] + b[2] <= s.viewW && b[1] + b[2] <= 180 && b[0] > s.viewW * 3 / 4f, "the JUMP button sits in the bottom right corner");
        s.onDown(b[0], b[1]);
        k.check(s.air && s.hold == 0, "pressing the button jumps and does not walk");
        s.onUp(b[0], b[1]);
        run(s, 2);
        k.check(!s.air, "the button jump lands");
        // a quick tap on a walk side jumps on release; a long hold does not
        s.onDown(10, 100);
        run(s, 0.1f);
        s.onUp(10, 100);
        k.check(s.air, "a quick tap on a walk side jumps");
        run(s, 2);
        s.onDown(10, 100);
        run(s, 0.6f);
        s.onUp(10, 100);
        k.check(!s.air, "a long hold only walks");
        // at a ladder the same button climbs
        BottleStage l = quiet(320, 21);
        l.x = l.ladderX[0] + 2;
        l.onDown(b[0], b[1]);
        k.check(l.climbing && !l.air, "at a ladder the button climbs");
    }

    /** One toy of the given kind rolls toward a companion who jumps at the best moment (the toy passes under the middle of the flight). */
    static boolean clears(int kind, float time, float offset) {
        BottleStage s = quiet(320, 22);
        s.time = time;
        s.floor = 2;
        s.x = 160;
        s.feet = s.floorY(2, s.x);
        BottleStage.Roller r = s.spawn(kind);
        r.floor = 2;
        r.dir = BottleStage.DIR[2] * -1;
        r.x = s.x + (r.dir < 0 ? 70 : -70) + offset;
        r.y = s.floorY(2, r.x) - r.r();
        boolean jumped = false;
        for (float t = 0; t < 3; t += DT) {
            if (!jumped && Math.abs(r.x - s.x) < r.speed * BottleStage.JUMP_LEAD) {
                s.jump();
                jumped = true;
            }
            s.update(DT);
        }
        return s.hits == 0 && s.jumpsOver == 1;
    }

    static void theJumpClearsEveryToy(StageKit k) {
        boolean ok = true;
        for (int kind = 0; kind < BottleStage.KINDS; kind++)
            for (float t : new float[]{0, 100})
                for (float off = 0; off < 6; off += 1.3f) {
                    boolean c = clears(kind, t, off);
                    ok &= c;
                }
        k.check(ok, "the jump clears balls, oranges, ducks and the toy car with margin");
        float apex = BottleStage.JUMP_V * BottleStage.JUMP_V / (2 * BottleStage.GRAVITY);
        float tallest = 2 * BottleStage.KIND_R[BottleStage.DUCK] + 5;
        k.check(apex >= tallest * 1.2f && apex <= tallest * 1.5f, "a short hop about 1.3x the tallest toy (" + (int) apex + " px)");
        BottleStage a = quiet(320, 31);
        a.jump();
        float air = 0, maxUp = 0, base = a.feet;
        while (a.air && air < 3) {
            a.update(DT);
            air += DT;
            maxUp = Math.max(maxUp, base - a.feet);
        }
        k.check(air > 0.38f && air < 0.52f, "a quick hop: " + air + " s in the air");
        k.check(a.squash() > 0.5f, "a small squash on landing");
        BottleStage h = quiet(320, 32);
        h.touching = true;
        h.jump();
        float hMax = 0, hb = h.feet, ha = 0;
        while (h.air && ha < 3) {
            h.update(DT);
            ha += DT;
            hMax = Math.max(hMax, hb - h.feet);
        }
        k.check(hMax > maxUp + 3 && hMax <= tallest * 2.1f && ha < 0.7f, "a held jump is a bit higher but capped (" + (int) hMax + " px, " + ha + " s)");
    }

    static void jumpBufferingWorks(StageKit k) {
        BottleStage s = quiet(320, 23);
        s.jump();
        float t = 0;
        while (s.vy < 0 || s.feet < s.floorY(0, s.x) - 4) {
            s.update(DT);
            t += DT;
        }
        // 0.1 s before landing: buffered
        while (s.floorY(0, s.x) - s.feet > Math.abs(s.vy) * 0.1f) s.update(DT);
        s.jump();
        run(s, 0.3f);
        k.check(s.jumpBuffer >= 0 && (s.air || s.vy != 0), "a jump pressed just before landing jumps again at once");
        BottleStage e = quiet(320, 24);
        e.jump();
        while (e.vy < 0) e.update(DT);
        e.jump();
        run(e, 1.3f);
        k.check(!e.air, "a jump pressed too early (more than 0.15 s) is forgotten");
    }

    static void theIdleCompanionJumpsToys(StageKit k) {
        BottleStage s = quiet(320, 25);
        s.x = 100;
        s.feet = s.floorY(0, s.x);
        s.idle = 7;
        BottleStage.Roller r = s.spawn(BottleStage.CAR);
        r.floor = 0;
        r.dir = -1;
        r.x = 220;
        r.y = s.floorY(0, r.x) - r.r();
        r.helperDecided = true;
        r.helperJumps = true;
        int coins = s.game.coins;
        run(s, 2.5f);
        k.check(s.jumpsOver == 1 && s.hits == 0 && s.game.coins == coins + 1, "the idle companion jumps over a toy by itself");
    }

    static void pleaseJumpHintShows(StageKit k) {
        BottleStage s = quiet(320, 26);
        k.check(!s.toyClose(), "no PULE! hint without toys");
        BottleStage.Roller r = s.spawn(BottleStage.BALL);
        r.floor = 0;
        r.dir = -1;
        r.x = s.x + 30;
        k.check(s.toyClose(), "PULE! flashes when a toy comes close");
        r.x = s.x - 30;
        k.check(!s.toyClose(), "no PULE! for a toy that already passed");
    }

    static void aHitCostsOneCoinAndBlinks(StageKit k) {
        BottleStage s = quiet(320, 4);
        s.floor = 1;
        s.x = 150;
        s.feet = s.floorY(1, s.x);
        BottleStage.Roller a = s.spawn(BottleStage.ORANGE);
        a.floor = 1;
        a.dir = BottleStage.DIR[1];
        a.x = s.x + 20;
        BottleStage.Roller b = s.spawn(BottleStage.BALL);
        b.floor = 1;
        b.dir = BottleStage.DIR[1];
        b.x = s.x + 34;
        int coins = s.game.coins;
        run(s, 1.2f);
        k.check(s.hits == 1 && s.game.coins == coins - BottlePenalty.COIN_LOSS, "a hit costs " + BottlePenalty.COIN_LOSS + " coins and the second toy during the blink does not (" + s.hits + " hits)");
        k.check(s.blink > 0 && s.floor == 0, "a hit gives a blink and one plank down, never back to the start");
        Game g = StageKit.game(320);
        g.coins = 0;
        BottleStage z = new BottleStage(g, 4);
        z.hit();
        k.check(g.coins == 0, "a hit with no coins keeps zero");
    }

    static void downMoveRules(StageKit k) {
        BottleStage g = quiet(320, 30);
        k.check(!g.canDrop(), "on the ground there is nothing below to drop to");
        BottleStage s = quiet(320, 31);
        s.floor = 3;
        s.x = 100;
        s.feet = s.floorY(3, s.x);
        float[] d = s.downButton();
        k.check(d[0] - d[2] >= 0 && d[1] + d[2] <= 180 && d[0] < s.viewW / 4f, "the DOWN button sits in the bottom left corner");
        s.onDown(d[0], d[1]);
        k.check(s.floor == 2 && s.air && s.hold == 0, "the DOWN button drops one plank");
        s.onUp(d[0], d[1]);
        run(s, 1);
        k.check(!s.air && s.floor == 2 && Math.abs(s.feet - s.floorY(2, s.x)) < 0.01f, "the drop lands on the plank below");
        // a swipe down anywhere drops too, once per touch, and does not jump on release
        s.onDown(160, 60);
        s.onMove(160, 100);
        k.check(s.floor == 1 && s.air, "a swipe down drops one plank");
        run(s, 1);
        s.onMove(160, 140);
        k.check(s.floor == 1, "one touch drops only once");
        s.onUp(160, 140);
        k.check(!s.air, "the swipe release does not jump");
        // no drop while climbing, dizzy or in the air
        BottleStage c = quiet(320, 32);
        c.floor = 1;
        c.x = c.ladderX[1] + 2;
        c.feet = c.floorY(1, c.x);
        c.startClimb();
        c.drop();
        k.check(c.floor == 1 && c.climbing, "no drop while climbing");
        BottleStage a = quiet(320, 33);
        a.floor = 2;
        a.feet = a.floorY(2, a.x);
        a.jump();
        a.drop();
        k.check(a.floor == 1 && a.air && a.vy >= 0, "a drop in mid jump falls through, never rising");
        run(a, 1);
        a.dizzy = 0.3f;
        a.drop();
        k.check(a.floor == 1, "no drop while dizzy");
        // it works on every plank and always stays on screen and on the floors
        for (int f = 1; f < BottleStage.FLOORS; f++) {
            for (int w : new int[]{240, 420}) {
                BottleStage q = new BottleStage(StageKit.game(w), 34 + f);
                q.spawnOn = false;
                q.floor = f;
                q.x = q.x0[f] + 7;
                q.feet = q.floorY(f, q.x);
                q.drop();
                run(q, 1);
                k.check(q.floor == f - 1 && q.x >= q.x0[f - 1] && q.x <= q.x1[f - 1] && !q.air, "drop from plank " + f + " (w" + w + ")");
            }
        }
    }

    static void penaltyAmountsNeverNegative(StageKit k) {
        k.check(BottlePenalty.coinsLost(10) == BottlePenalty.COIN_LOSS && BottlePenalty.coinsLost(1) == 1 && BottlePenalty.coinsLost(0) == 0, "the coin loss is small and never more than held");
        k.check(BottlePenalty.coinsLost(-5) == 0, "a negative balance loses nothing");
        k.check(!BottlePenalty.fallsBack(0, 1) && BottlePenalty.fallsBack(2, 1) && !BottlePenalty.fallsBack(2, BottlePenalty.FALLS_ALLOWED + 1), "falls back only with a plank below and only for the first hits");
        BottleStage s = quiet(320, 40);
        s.floor = 3;
        s.x = 100;
        s.feet = s.floorY(3, s.x);
        s.game.coins = 5;
        s.hit();
        k.check(s.game.coins == 5 - BottlePenalty.COIN_LOSS && s.floor == 2 && s.air && s.dizzy > 0 && s.blink > 0, "a hit: coins lost, one plank down, dizzy and blink");
        int flying = 0;
        for (BottleStage.Pop p : s.pops) if (p.kind == 3) flying++;
        k.check(flying == BottlePenalty.COIN_LOSS, "each lost coin flies off");
        run(s, 0.5f);
        boolean moved = false;
        for (BottleStage.Pop p : s.pops) if (p.kind == 3 && Math.abs(p.vx) > 0 && p.t > 0) moved = true;
        k.check(moved, "the lost coins move");
        // zero coins: nothing lost, nothing flies, still falls back
        BottleStage z = quiet(320, 41);
        z.game.coins = 0;
        z.floor = 2;
        z.x = 100;
        z.feet = z.floorY(2, z.x);
        z.hit();
        boolean any = false;
        for (BottleStage.Pop p : z.pops) if (p.kind == 3) any = true;
        k.check(z.game.coins == 0 && !any && z.floor == 1, "with no coins nothing flies off and the coins stay at zero");
        // many hits: never negative, never below the ground, never a game over
        BottleStage m = quiet(320, 42);
        m.game.coins = 3;
        m.floor = 4;
        m.x = 100;
        m.feet = m.floorY(4, m.x);
        boolean ok = true;
        for (int i = 0; i < 12; i++) {
            m.blink = 0;
            m.hit();
            run(m, 0.2f);
            ok &= m.game.coins >= 0 && m.floor >= 0 && m.floor <= 4;
        }
        k.check(ok && m.phase == BottleStage.PLAY && !m.finished(), "any number of hits keeps coins and floor in range and never ends the stage");
        k.check(m.floor >= 1, "later hits no longer push the companion down (kind): plank " + m.floor);
        // hit on a ladder: back to the bottom of it
        BottleStage l = quiet(320, 43);
        l.floor = 1;
        l.x = l.ladderX[1];
        l.feet = l.floorY(1, l.x);
        l.startClimb();
        run(l, 0.5f);
        l.hit();
        k.check(!l.climbing && l.floor == 1 && Math.abs(l.feet - l.floorY(1, l.x)) < 0.01f, "a hit on a ladder drops the companion to its bottom");
    }

    /** A toy comes at the companion: it either jumps (works) or drops (works): both dodge every kind without a hit. */
    static void everyToyCanBeDodgedByJumpOrDrop(StageKit k) {
        for (int kind = 0; kind < BottleStage.KINDS; kind++) {
            for (int mode = 0; mode < 2; mode++) {
                for (int w : new int[]{240, 420}) {
                    BottleStage s = quiet(w, 50 + kind);
                    s.floor = 2;
                    s.x = s.x0[2] + (s.x1[2] - s.x0[2]) / 2;
                    s.feet = s.floorY(2, s.x);
                    BottleStage.Roller r = s.spawn(kind);
                    r.floor = 2;
                    r.dir = BottleStage.DIR[2];
                    r.x = s.x - r.dir * 70;
                    r.lastLadderCheck = 1;
                    r.y = s.floorY(2, r.x) - r.r();
                    boolean acted = false;
                    for (float t = 0; t < 4 && s.hits == 0; t += DT) {
                        float closing = r.speed * 0.23f;
                        if (!acted && Math.abs(r.x - s.x) < (mode == 0 ? closing : 30)) {
                            if (mode == 0) s.jump();
                            else s.drop();
                            acted = true;
                        }
                        s.update(DT);
                    }
                    k.check(acted && s.hits == 0, (mode == 0 ? "jumping" : "dropping") + " dodges toy kind " + kind + " (w" + w + ")");
                }
            }
        }
    }

    /** Toys roll on the ground floor and on the planks: up and down both matter. */
    static void toysComeOnBothLevels(StageKit k) {
        BottleStage s = new BottleStage(StageKit.game(320), 60);
        boolean[] seen = new boolean[BottleStage.FLOORS];
        for (float t = 0; t < 120; t += DT) {
            s.update(DT);
            s.hits = 0;
            for (BottleStage.Roller r : s.things) if (r.state == 0) seen[r.floor] = true;
        }
        boolean all = true;
        for (boolean b : seen) all &= b;
        k.check(all, "toys roll on the ground and on every plank");
    }

    /** A child who only mashes jump and drop at random, never walks properly: the stage still finishes. */
    static void aClumsyChildStillFinishes(StageKit k) {
        for (int w : new int[]{240, 420}) {
            BottleStage s = new BottleStage(StageKit.game(w), 70);
            java.util.Random rnd = new java.util.Random(5);
            float done = -1;
            for (float t = 0; t < Stage.MAX_IDLE + 5; t += DT) {
                if (t < 30 && rnd.nextFloat() < 0.02f) {
                    if (rnd.nextBoolean()) s.onDown(10 + rnd.nextInt(s.viewW - 20), 80);
                    else s.drop();
                    s.onUp(0, 0);
                }
                s.update(DT);
                k.check(s.game.coins >= 0 && s.floor >= 0 && s.floor < BottleStage.FLOORS, "clumsy play stays in range");
                if (s.finished()) {
                    done = t;
                    break;
                }
            }
            k.check(done > 0 && s.boyHasBottle, "a clumsy child still finishes (w" + w + ", " + (int) done + " s, " + s.hits + " hits)");
        }
    }

    static void staysOnScreenAndOnTheFloors(StageKit k) {
        boolean ok = true;
        for (int w : new int[]{240, 420}) {
            BottleStage s = new BottleStage(StageKit.game(w), 5);
            java.util.Random rnd = new java.util.Random(9);
            for (float t = 0; t < 90 && !s.finished(); t += DT) {
                if (rnd.nextFloat() < 0.03f) {
                    float tx = rnd.nextFloat() * w;
                    s.onUp(tx, 100);
                    s.onDown(tx, 100);
                }
                s.update(DT);
                float ground = s.floorY(s.floor, s.x);
                if (s.x < 0 || s.x > w || s.feet > ground + 0.01f && !s.climbing && s.phase == BottleStage.PLAY) ok = false;
                if (s.feet < 0 || s.feet > 180) ok = false;
            }
        }
        k.check(ok, "the companion never leaves the screen or falls through a plank");
    }

    static void toysRollDownAndLeave(StageKit k) {
        BottleStage s = quiet(320, 6);
        s.x = s.boyX - 10;
        BottleStage.Roller r = s.spawn(BottleStage.BALL);
        boolean downhill = true, followsFloor = true;
        int lastFloor = r.floor;
        float lastX = r.x;
        boolean left = false;
        for (float t = 0; t < 60; t += DT) {
            s.update(DT);
            if (!s.things.contains(r)) {
                left = true;
                break;
            }
            if (r.floor > lastFloor) downhill = false;
            if (r.state == 0 && r.floor == lastFloor && (r.x - lastX) * r.dir < -0.01f) downhill = false;
            if (r.state == 0 && Math.abs(r.y - (s.floorY(r.floor, r.x) - r.r())) > 0.01f) followsFloor = false;
            lastFloor = r.floor;
            lastX = r.x;
        }
        k.check(left && lastFloor == 0 && lastX < 30, "a rolling toy goes all the way down and leaves in the toy box");
        k.check(downhill && followsFloor, "toys roll downhill along the tilted planks");
        // a whole minute of toys: they always land on lower planks
        BottleStage m = new BottleStage(StageKit.game(320), 7);
        m.x = m.boyX - 10;
        int spawned = 0;
        boolean fair = true;
        for (float t = 0; t < 60; t += DT) {
            int n = m.things.size();
            m.update(DT);
            if (m.things.size() > n) spawned++;
            for (BottleStage.Roller a : m.things)
                for (BottleStage.Roller b : m.things)
                    if (a != b && a.floor == BottleStage.TOP && b.floor == BottleStage.TOP && a.state == 0 && b.state == 0
                        && a.x < m.catX + 30 && b.x < m.catX + 30 && Math.abs(a.x - b.x) < 20) fair = false;
        }
        k.check(spawned >= 10, "the cat keeps pushing toys (" + spawned + " in a minute)");
        k.check(fair, "toys leave the cat with safe gaps between them");
        BottleStage e = new BottleStage(StageKit.game(320), 8), l = new BottleStage(StageKit.game(320), 8);
        e.time = 0;
        l.time = 100;
        k.check(l.difficulty() > e.difficulty(), "the cat pushes faster over time");
        int[] seen = new int[BottleStage.KINDS];
        BottleStage v = new BottleStage(StageKit.game(320), 9);
        for (float t = 0; t < 120; t += DT) {
            int n = v.things.size();
            v.x = v.boyX - 10;
            v.update(DT);
            if (v.things.size() > n) seen[v.things.get(v.things.size() - 1).kind]++;
        }
        k.check(seen[0] > 0 && seen[1] > 0 && seen[2] > 0 && seen[3] > 0, "balls, oranges, ducks and the toy car all show up");
        boolean ball = false, pelota = false;
        for (String[] w : v.game.voice) {
            if (w[1].equals("BALL")) ball = true;
            if (w[1].equals("PELOTA")) pelota = true;
        }
        k.check(ball && pelota, "the first ball is named in English and Spanish");
    }

    static void pillowBonksToys(StageKit k) {
        BottleStage s = quiet(320, 10);
        s.floor = 1;
        s.x = 150;
        s.feet = s.floorY(1, s.x);
        s.pillows.add(new float[]{150, 1});
        s.update(DT);
        k.check(s.pillowTime > 0 && s.pillows.isEmpty(), "walking onto the pillow picks it up");
        BottleStage.Roller r = s.spawn(BottleStage.DUCK);
        r.floor = 1;
        r.dir = BottleStage.DIR[1];
        r.x = s.x + 40;
        int coins = s.game.coins;
        run(s, 2);
        k.check(s.bonks == 1 && s.hits == 0 && s.game.coins == coins + 1 && s.things.isEmpty(), "the pillow bonks the toy away: POF! and a coin");
    }

    static void reachingTheBottleEndsTheStage(StageKit k) {
        BottleStage s = quiet(320, 11);
        s.floor = BottleStage.TOP;
        s.x = s.goalX + 30;
        s.feet = s.floorY(s.floor, s.x);
        s.onDown(10, 100);
        run(s, 2);
        s.onUp(10, 100);
        k.check(s.phase != BottleStage.PLAY && (s.bottleHeld || s.boyHasBottle), "reaching the bottle grabs it and starts the ending scene");
        boolean milk = false, leche = false;
        for (String[] w : s.game.voice) {
            if (w[1].equals("MILK")) milk = true;
            if (w[1].equals("LECHE")) leche = true;
        }
        k.check(milk && leche, "MILK and LECHE are said at the grab");
        run(s, 30);
        k.check(s.finished() && s.boyHasBottle && s.floor == 0, "the companion slides home, gives the bottle and the stage finishes");
    }

    /** Plays well: walks toward the next ladder and jumps over toys coming close. */
    static float bot(BottleStage s) {
        for (float t = 0; t < Stage.MAX_IDLE; t += DT) {
            if (s.phase == BottleStage.PLAY) {
                int dir = s.helperDir();
                boolean danger = false;
                for (BottleStage.Roller r : s.things)
                    if (r.floor == s.floor && r.state == 0 && Math.abs(r.x - s.x) < 14 && Math.signum(r.x - s.x) != r.dir) danger = true;
                if (danger && !s.climbing) {
                    s.onUp(0, 0);
                    s.onDown(s.viewW / 2f, 100);
                    s.onUp(0, 0);
                }
                float tx = dir < 0 ? 5 : s.viewW - 5;
                if (!s.touching) s.onDown(tx, 100);
                else s.onMove(tx, 100);
            }
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    static void idleAndBot(StageKit k) {
        for (int w : new int[]{240, 420}) {
            BottleStage idle = new BottleStage(StageKit.game(w), 12);
            float ti = StageKit.idle(idle);
            BottleStage good = new BottleStage(StageKit.game(w), 12);
            float tb = bot(good);
            k.check(ti > 0 && ti < Stage.MAX_IDLE && idle.boyHasBottle, "the idle child reaches the bottle alone (w" + w + ", " + (int) ti + " s)");
            k.check(tb > 0 && tb < ti, "a good player finishes faster (w" + w + ", " + (int) tb + " s vs " + (int) ti + " s)");
        }
    }
}
