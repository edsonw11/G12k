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
        aHitCostsOneCoinAndBlinks(k);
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
        run(s, 1);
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
            if (!jumped && s.x - r.x < 14) {
                s.jump();
                jumped = true;
            }
            s.update(DT);
        }
        k.check(s.jumpsOver == 1 && s.game.coins == coins + 1 && s.hits == 0, "jumping over a rolling toy gives a coin, no hit");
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
        k.check(s.hits == 1 && s.game.coins == coins - 1, "a hit costs 1 coin and the second toy during the blink does not (" + s.hits + " hits)");
        k.check(s.blink > 0 && s.floor == 1, "a hit gives a blink and never sends the companion back");
        Game g = StageKit.game(320);
        g.coins = 0;
        BottleStage z = new BottleStage(g, 4);
        z.hit();
        k.check(g.coins == 0, "a hit with no coins keeps zero");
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
