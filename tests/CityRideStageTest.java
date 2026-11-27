package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The city ride stage: five vehicles, controls, ramps, obstacles, crushing, difficulty, learning, bot vs idle child. */
public final class CityRideStageTest {
    static final float DT = StageKit.DT;
    static final String[] NAMES = {"bike", "tricycle", "motorbike", "monster truck", "super pickup"};

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("city ride (random vehicle)", CityRideStage::new);
        for (int v = 0; v < CityRideStage.VEHICLES; v++) {
            final int vv = v;
            k.contract("city ride " + NAMES[v], (g, seed) -> new CityRideStage(g, seed, vv));
        }
        vehicles(k);
        controls(k);
        ramps(k);
        obstacles(k);
        crushing(k);
        pickups(k);
        harder(k);
        learning(k);
        botBeatsIdle(k);
        k.finish("CityRideStageTest");
    }

    static CityRideStage make(long seed, int v) {
        return new CityRideStage(StageKit.game(320), seed, v);
    }

    static void run(CityRideStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    static void vehicles(StageKit k) {
        String[] titles = {"BICICLETA!", "TRICICLO!", "MOTO!", "MONSTRÃO!", "SUPER PICAPE!"};
        for (int v = 0; v < CityRideStage.VEHICLES; v++) {
            k.check(make(1, v).vehicle == v && make(1, v).title().equals(titles[v]), NAMES[v] + " is forced by the constructor with its title");
        }
        Set<Integer> seen = new HashSet<>();
        for (long seed = 1; seed <= 40; seed++) seen.add(new CityRideStage(StageKit.game(320), seed).vehicle);
        k.check(seen.size() == CityRideStage.VEHICLES, "the random constructor picks every vehicle (" + seen.size() + ")");
        Set<Integer> paints = new HashSet<>();
        for (long seed = 1; seed <= 20; seed++) paints.add(make(seed, CityRideStage.SUPER_PICKUP).paint);
        k.check(paints.size() == 2, "the super pickup paint varies with the seed");
        k.check(!make(1, 0).engine() && !make(1, 1).engine(), "pedal vehicles have no engine sound");
        CityRideStage m = make(1, CityRideStage.MOTORBIKE), t = make(1, CityRideStage.MONSTER_TRUCK), p = make(1, CityRideStage.SUPER_PICKUP);
        run(m, 3);
        run(t, 3);
        run(p, 3);
        k.check(m.engine() && t.engine() && p.engine() && m.engineRate() > t.engineRate() && m.music() == 1,
            "motorbike, monster truck and pickup have an engine, the motorbike is higher (" + m.engineRate() + " vs " + t.engineRate() + ")");
        k.check(CityRideStage.VMAX[CityRideStage.SUPER_PICKUP] > CityRideStage.VMAX[CityRideStage.MONSTER_TRUCK], "the super pickup is faster than the monster truck");
        k.check(CityRideStage.RAMP_VY[CityRideStage.SUPER_PICKUP] > CityRideStage.RAMP_VY[CityRideStage.BIKE], "the super pickup jumps ramps higher than the bike");
    }

    static void controls(StageKit k) {
        CityRideStage idle = make(1, 0), fast = make(1, 0);
        run(idle, 4);
        fast.onDown(250, 100);
        run(fast, 4);
        k.check(fast.x > idle.x + 20 && fast.speed > idle.speed, "holding the right half goes faster (" + (int) fast.x + " vs " + (int) idle.x + ")");
        k.check(idle.speed > 5, "the ride keeps rolling with no touch");
        CityRideStage j = make(1, 0);
        j.onDown(40, 100);
        run(j, 0.1f);
        k.check(j.airborne() && j.h > 0 && j.game.sounds.contains(Game.S_JUMP) && !j.hold, "tapping the left half jumps");
        float apex = 0;
        for (int i = 0; i < 90; i++) {
            j.update(DT);
            apex = Math.max(apex, j.h);
        }
        k.check(!j.airborne() && apex > 15, "the jump lands again (apex " + (int) apex + ")");
        CityRideStage b = make(1, 0);
        b.onDown(40, 100);
        run(b, 0.2f);
        while (b.vy > 0 || b.h > 6) b.update(DT);
        b.onDown(40, 100);
        run(b, 1f);
        k.check(b.jumps >= 2, "a tap just before landing is remembered (" + b.jumps + " jumps)");
    }

    static void ramps(StageKit k) {
        for (int v = 0; v < CityRideStage.VEHICLES; v++) {
            CityRideStage s = make(2, v);
            s.obstacles.clear();
            s.pickups.clear();
            CityRideStage.Ramp r = s.ramps.get(0);
            s.x = r.x - 3;
            int coins = s.game.coins;
            float apex = 0;
            boolean spun = false;
            for (int i = 0; i < 200; i++) {
                s.update(DT);
                apex = Math.max(apex, s.h);
                if (s.spin() > 3f) spun = true;
            }
            k.check(apex > 30 && spun && s.rampJumps == 1 && s.game.coins >= coins + 2 && s.stars >= 1,
                NAMES[v] + " ramp: big jump with a spin and a prize (apex " + (int) apex + ")");
        }
    }

    static void obstacles(StageKit k) {
        CityRideStage s = make(3, 0);
        s.obstacles.clear();
        s.ramps.clear();
        s.pickups.clear();
        s.game.coins = 10;
        s.obstacles.add(new CityRideStage.Obstacle(s.x + 40, CityRideStage.CONE));
        s.onDown(250, 100);
        for (int i = 0; i < 300 && s.hits == 0; i++) s.update(DT);
        k.check(s.hits == 1 && s.game.coins >= 7 && s.game.coins <= 9 && s.wobbleT > 0 && !s.finished(), "a cone costs 1 to 3 coins and wobbles (coins " + s.game.coins + ")");
        float after = s.x;
        run(s, 2);
        k.check(s.x > after, "a hit never stops the ride");
        CityRideStage jump = make(3, 0);
        jump.obstacles.clear();
        jump.ramps.clear();
        jump.pickups.clear();
        jump.game.coins = 10;
        jump.obstacles.add(new CityRideStage.Obstacle(jump.x + 30, CityRideStage.CONE));
        jump.onDown(250, 100);
        for (int i = 0; i < 360; i++) {
            CityRideStage.Obstacle o = jump.obstacles.get(0);
            if (o.x - jump.x < 16 && o.x - jump.x > 4 && !jump.airborne()) jump.onDown(40, 100);
            jump.update(DT);
        }
        k.check(jump.hits == 0 && jump.game.coins == 10, "jumping over a cone costs nothing");
        CityRideStage z = make(3, 0);
        z.obstacles.clear();
        z.ramps.clear();
        z.pickups.clear();
        z.game.coins = 0;
        z.obstacles.add(new CityRideStage.Obstacle(z.x + 20, CityRideStage.POTHOLE));
        run(z, 3);
        k.check(z.hits == 1 && z.game.coins == 0, "coins never go below zero");
        CityRideStage pd = make(3, 0);
        pd.obstacles.clear();
        pd.ramps.clear();
        pd.pickups.clear();
        pd.game.coins = 10;
        pd.obstacles.add(new CityRideStage.Obstacle(pd.x + 20, CityRideStage.PUDDLE));
        run(pd, 2);
        k.check(pd.game.coins == 10 && pd.hits == 0 && pd.game.sounds.contains(Game.S_WHOOSH), "a puddle splashes but costs nothing");
        CityRideStage g = make(4, 0);
        g.onDown(250, 100);
        run(g, 60);
        k.check(g.pigeonsFlown >= 1, "pigeons fly away and never cost coins (" + g.pigeonsFlown + ")");
        boolean worst = true;
        for (int v = 0; v < CityRideStage.VEHICLES; v++) {
            CityRideStage w = make(5, v);
            w.game.coins = 50;
            for (CityRideStage.Obstacle o : w.obstacles) o.done = false;
            run(w, 200);
            if (w.lost > 0 && (50 - w.game.coins + w.coinsGot) < w.hits) worst = false;
            if (w.hits > 0 && w.lostLast > 3) worst = false;
        }
        k.check(worst, "each hit costs at most 3 coins");
    }

    static void crushing(StageKit k) {
        for (int v : new int[]{CityRideStage.MONSTER_TRUCK, CityRideStage.SUPER_PICKUP}) {
            CityRideStage s = make(6, v);
            s.obstacles.clear();
            s.ramps.clear();
            s.pickups.clear();
            s.game.coins = 5;
            s.obstacles.add(new CityRideStage.Obstacle(s.x + 20, CityRideStage.BOX));
            s.obstacles.add(new CityRideStage.Obstacle(s.x + 70, CityRideStage.JUNK));
            s.onDown(250, 100);
            run(s, 4);
            k.check(s.crushed == 2 && s.hits == 0 && s.game.coins == 10 && s.game.sounds.contains(Game.S_CRASH),
                NAMES[v] + " crushes a box and a junk car for coins and a CRASH (coins " + s.game.coins + ")");
        }
        CityRideStage b = make(6, CityRideStage.BIKE);
        b.obstacles.clear();
        b.ramps.clear();
        b.pickups.clear();
        b.obstacles.add(new CityRideStage.Obstacle(b.x + 20, CityRideStage.BOX));
        run(b, 3);
        k.check(b.crushed == 0 && b.hits == 1, "a bike does not crush a box, it hits it");
    }

    static void pickups(StageKit k) {
        CityRideStage s = make(7, 0);
        s.obstacles.clear();
        s.ramps.clear();
        s.pickups.clear();
        s.game.coins = 0;
        s.pickups.add(new CityRideStage.Pickup(s.x + 15, 6, CityRideStage.COIN, 0));
        s.pickups.add(new CityRideStage.Pickup(s.x + 30, 6, CityRideStage.FRUIT, 1));
        s.pickups.add(new CityRideStage.Pickup(s.x + 45, 6, CityRideStage.STAR, 0));
        int fruits = s.game.fruits;
        run(s, 4);
        k.check(s.game.coins == 1 + 1 + 2 && s.game.fruits == fruits + 1 && s.stars == 1, "coin, fruit and star pickups give their prizes (coins " + s.game.coins + ")");
    }

    static void harder(StageKit k) {
        for (int v = 0; v < CityRideStage.VEHICLES; v++) {
            float early = 0, late = 0;
            for (long seed = 20; seed < 28; seed++) {
                CityRideStage s = make(seed, v);
                early += density(s, 0f, 0.4f) / 8f;
                late += density(s, 0.6f, 1f) / 8f;
            }
            k.check(late > early, NAMES[v] + " gets harder: more obstacles per 100 px late (" + String.format("%.2f", late) + " vs " + String.format("%.2f", early) + ")");
        }
        CityRideStage v1 = make(9, 0), v2 = make(10, 0);
        boolean differ = v1.obstacles.size() != v2.obstacles.size();
        for (int i = 0; !differ && i < Math.min(v1.obstacles.size(), v2.obstacles.size()); i++) differ = v1.obstacles.get(i).kind != v2.obstacles.get(i).kind || v1.obstacles.get(i).x != v2.obstacles.get(i).x;
        k.check(differ, "different seeds give different obstacle patterns");
        CityRideStage t = make(11, CityRideStage.MONSTER_TRUCK);
        int crush = 0;
        for (CityRideStage.Obstacle o : t.obstacles) if (t.crushable(o)) crush++;
        k.check(crush >= 6, "the monster truck course has plenty to crush (" + crush + ")");
    }

    static float density(CityRideStage s, float from, float to) {
        int n = 0;
        for (CityRideStage.Obstacle o : s.obstacles) if (o.x >= s.len * from && o.x < s.len * to) n++;
        return n * 100f / (s.len * (to - from));
    }

    static void learning(StageKit k) {
        CityRideStage s = make(12, 0);
        s.onDown(250, 100);
        run(s, 90);
        Set<String> said = new HashSet<>();
        for (String[] v : s.game.voice) said.add(v[0] + ":" + v[1]);
        boolean all = true;
        for (int i = 0; i < CityRideStage.LANDMARKS; i++) all &= said.contains("en:" + CityRideStage.EN[i]) && said.contains("es:" + CityRideStage.ES[i]);
        k.check(all, "all the city words are said in English and Spanish");
        k.check(CityRideStage.EN[CityRideStage.L_PICKUP].equals("PICKUP TRUCK") && CityRideStage.ES[CityRideStage.L_PICKUP].equals("CAMIONETA"), "PICKUP TRUCK / CAMIONETA is taught");
        CityRideStage p = make(12, CityRideStage.SUPER_PICKUP);
        int first = -1;
        for (CityRideStage.Landmark l : p.landmarks) if (first < 0 || l.x < p.landmarks.get(first).x) first = p.landmarks.indexOf(l);
        k.check(p.landmarks.get(first).id == CityRideStage.L_PICKUP, "the pickup ride teaches PICKUP TRUCK first");
    }

    /** A good player: holds the right half all the time and taps the left half before each hazard. */
    static void bot(CityRideStage s) {
        s.onDown(250, 100);
        if (s.airborne()) return;
        for (CityRideStage.Obstacle o : s.obstacles) {
            if (!s.hazard(o)) continue;
            float d = o.x - s.x;
            if (d > 3f && d < 12f + s.speed * 0.15f) {
                s.onDown(40, 100);
                s.onDown(250, 100);
                return;
            }
        }
    }

    static float botTime(CityRideStage s) {
        for (float t = 0; t < Stage.MAX_IDLE; t += DT) {
            bot(s);
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    static void botBeatsIdle(StageKit k) {
        for (int v = 0; v < CityRideStage.VEHICLES; v++) {
            float bot = 0, idle = 0;
            for (long seed = 1; seed <= 3; seed++) {
                CityRideStage b = make(seed, v);
                b.game.coins = 30;
                float tb = botTime(b);
                float ti = StageKit.idle(make(seed, v));
                k.check(tb > 0 && ti > 0 && tb < ti, NAMES[v] + " seed " + seed + ": bot " + (int) tb + " s is faster than the idle child " + (int) ti + " s (bot hits " + b.hits + ")");
                bot += tb;
                idle += ti;
            }
            float avg = bot / 3f;
            k.check(avg >= 55 && avg <= 100, NAMES[v] + " a playing child needs 55 to 100 s (" + (int) avg + " s)");
            k.check(idle / 3f < Stage.MAX_IDLE, NAMES[v] + " idle finishes within the limit (" + (int) (idle / 3f) + " s)");
        }
    }
}
