package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The farm ride: vehicles, controls, hits, pickups, chickens, the gate, difficulty, learning, bot vs idle child. */
public final class FarmRideStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("farm ride", FarmRideStage::new);
        for (int v = 0; v < 3; v++) {
            final int vehicle = v;
            k.contract("farm ride vehicle " + v, (g, seed) -> new FarmRideStage(g, seed, vehicle));
        }
        vehicles(k);
        controls(k);
        hits(k);
        oxMud(k);
        pickups(k);
        chickens(k);
        gate(k);
        harder(k);
        learning(k);
        botBeatsIdle(k);
        k.finish("FarmRideStageTest");
    }

    static FarmRideStage make(int vehicle, long seed) {
        return new FarmRideStage(StageKit.game(320), seed, vehicle);
    }

    static void run(Stage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    /** The same stage with nothing on the road, so a test can place exactly what it needs. */
    static FarmRideStage empty(int vehicle) {
        FarmRideStage s = make(vehicle, 5);
        s.obstacles.clear();
        s.items.clear();
        s.chickens.clear();
        s.animals.clear();
        s.gates.clear();
        return s;
    }

    static void vehicles(StageKit k) {
        Set<Integer> seen = new HashSet<>();
        for (long seed = 1; seed <= 20; seed++) seen.add(new FarmRideStage(StageKit.game(320), seed).vehicle);
        k.check(seen.size() == 3, "the vehicle is picked at random across seeds (" + seen.size() + " of 3)");
        k.check(make(FarmRideStage.HORSE_CART, 1).vehicle == 0 && make(FarmRideStage.OX_CART, 1).vehicle == 1 && make(FarmRideStage.TRACTOR, 1).vehicle == 2,
            "the vehicle can be forced");
        k.check(make(0, 1).title().equals("CARROÇA!") && make(1, 1).title().equals("CARROÇA!") && make(2, 1).title().equals("TRATOR!"),
            "titles: cart for horse and ox, tractor for the tractor");
        FarmRideStage t = make(2, 1);
        k.check(!t.engine(), "the tractor is silent while standing");
        t.onDown(250, 100);
        run(t, 1f);
        k.check(t.engine() && t.engineRate() > 0.75f && t.music() == 1, "the tractor has an engine sound and drive music");
        FarmRideStage h = make(0, 1);
        h.onDown(250, 100);
        run(h, 1f);
        k.check(!h.engine(), "the horse cart has no engine");
        k.check(h.game.sounds.contains(Game.S_STOMP), "the horse trots (stomp sound)");
        k.check(FarmRideStage.VMAX[1] < FarmRideStage.VMAX[0] && FarmRideStage.VMAX[0] < FarmRideStage.VMAX[2], "oxen are slow, the tractor is fast");
        for (int v = 0; v < 3; v++) {
            FarmRideStage s = make(v, 3);
            float len = s.endX / FarmRideStage.VMAX[v];
            k.check(len >= 60 && len <= 100, "the track takes 60 to 100 s at full speed (vehicle " + v + ": " + (int) len + " s)");
        }
    }

    static void controls(StageKit k) {
        FarmRideStage s = empty(0);
        run(s, 3f);
        float idleV = s.speed;
        k.check(idleV > 5 && idleV < FarmRideStage.VMAX[0] * 0.5f && s.carX > 0, "an idle child rolls slowly forward (" + (int) idleV + ")");
        s.onDown(250, 100);
        run(s, 2f);
        k.check(s.speed > idleV * 1.8f, "holding the right half goes faster (" + (int) s.speed + ")");
        s.onUp(250, 100);
        run(s, 2f);
        k.check(s.speed > 0 && s.speed < FarmRideStage.VMAX[0] * 0.5f, "releasing slows down to the slow roll, it never stops");
        FarmRideStage j = empty(0);
        j.onDown(40, 100);
        run(j, 0.2f);
        k.check(j.airborne() && j.jumpH() > 3 && j.hops == 1 && j.game.sounds.contains(Game.S_JUMP), "tapping the left half hops the cart");
        float peak = 0;
        for (int i = 0; i < 90; i++) {
            j.update(DT);
            peak = Math.max(peak, j.jumpH());
        }
        k.check(peak > 15 && !j.airborne() && j.jumpH() == 0, "the hop goes up and lands again (peak " + (int) peak + ")");
        FarmRideStage b = empty(2);
        b.onDown(b.viewW - 20, 50);
        run(b, 0.1f);
        k.check(b.honks == 1 && !b.hold && b.game.sounds.contains(Game.S_HONK), "the bell button honks the tractor horn and does not start the cart");
        FarmRideStage b2 = empty(0);
        b2.onDown(b2.viewW - 20, 50);
        k.check(b2.honks == 1 && b2.game.sounds.contains(Game.S_BEEP), "the bell of the horse cart rings (beep)");
        FarmRideStage e = empty(0);
        run(e, 12f);
        k.check(e.auto && e.progress() > 0.01f, "after idle seconds the autopilot is on");
        k.check(e.progress() < 1f && !e.finished(), "progress starts below 1");
    }

    static void hits(StageKit k) {
        int[] types = {FarmRideStage.OB_MUD, FarmRideStage.OB_ROCK, FarmRideStage.OB_LOG, FarmRideStage.OB_BIGROCK};
        for (int type : types) {
            FarmRideStage s = empty(0);
            s.game.coins = 10;
            FarmRideStage.Obs o = new FarmRideStage.Obs(s.refX() + 14, type);
            s.obstacles.add(o);
            s.onDown(250, 100);
            run(s, 1f);
            int cost = o.cost;
            k.check(o.used && s.game.coins == 10 - cost && cost >= 1 && cost <= 3, "obstacle " + type + " costs " + cost + " coins (" + s.game.coins + " left)");
            k.check(s.hits == 1 && s.game.sounds.contains(Game.S_BUMP), "a hit bumps and counts once");
            k.check(!s.finished() && s.progress() > 0, "a hit never stops the stage");
        }
        FarmRideStage w = empty(0);
        w.game.coins = 10;
        w.obstacles.add(new FarmRideStage.Obs(w.refX() + 14, FarmRideStage.OB_ROCK));
        w.onDown(250, 100);
        run(w, 1f);
        k.check(w.wobbleT > 0, "a hit makes the cart wobble");
        FarmRideStage z = empty(0);
        z.game.coins = 0;
        z.obstacles.add(new FarmRideStage.Obs(z.refX() + 10, FarmRideStage.OB_BIGROCK));
        run(z, 3f);
        k.check(z.game.coins == 0, "coins never go below zero");
        for (int type : types) {
            FarmRideStage s = empty(0);
            s.game.coins = 10;
            s.speed = FarmRideStage.VMAX[0];
            s.onDown(250, 100);
            FarmRideStage.Obs o = new FarmRideStage.Obs(s.refX() + 30, type);
            s.obstacles.add(o);
            boolean tapped = false;
            for (int i = 0; i < 180; i++) {
                if (!tapped && o.x - s.refX() < s.speed * s.jumpTime() * 0.5f) {
                    s.onDown(40, 100);
                    s.onDown(250, 100);
                    tapped = true;
                }
                s.update(DT);
            }
            k.check(s.game.coins == 10 && s.hits == 0 && o.cleared, "hopping over obstacle " + type + " costs nothing");
        }
        FarmRideStage a = empty(0);
        a.game.coins = 10;
        a.obstacles.add(new FarmRideStage.Obs(a.refX() + 150, FarmRideStage.OB_ROCK));
        run(a, 40f);
        k.check(a.hops >= 1 && a.hits == 0, "the idle child's cart hops by itself after a few seconds");
    }

    static void oxMud(StageKit k) {
        FarmRideStage s = empty(1);
        s.game.coins = 10;
        s.obstacles.add(new FarmRideStage.Obs(s.refX() + 14, FarmRideStage.OB_MUD));
        s.obstacles.add(new FarmRideStage.Obs(s.refX() + 140, FarmRideStage.OB_ROCK));
        s.onDown(250, 100);
        float before = s.speed;
        run(s, 2f);
        k.check(s.mudPushed == 1 && s.hits == 0 && s.game.coins == 11, "the oxen push through the mud and earn a coin");
        run(s, 4f);
        k.check(s.hits == 1, "oxen still hit a rock");
        FarmRideStage h = empty(0);
        h.game.coins = 10;
        h.obstacles.add(new FarmRideStage.Obs(h.refX() + 14, FarmRideStage.OB_MUD));
        h.onDown(250, 100);
        run(h, 1f);
        k.check(h.hits == 1 && h.game.coins == 9, "the horse is slowed by the mud and it costs a coin");
    }

    static void pickups(StageKit k) {
        FarmRideStage s = empty(0);
        s.game.coins = 0;
        s.items.add(new FarmRideStage.Item(s.refX() + 12, 0, FarmRideStage.IT_COIN));
        s.onDown(250, 100);
        run(s, 1f);
        k.check(s.game.coins == 1 && s.coinsTaken == 1, "a coin gives 1 coin");
        FarmRideStage e = empty(0);
        e.game.coins = 20;
        e.items.add(new FarmRideStage.Item(e.refX() + 12, 0, FarmRideStage.IT_EGG));
        e.onDown(250, 100);
        run(e, 1f);
        k.check(e.game.coins == 22 && e.eggs == 1, "an egg gives 2 coins");
        FarmRideStage c = empty(0);
        int fruits = c.game.fruits;
        c.items.add(new FarmRideStage.Item(c.refX() + 12, 0, FarmRideStage.IT_CARROT));
        c.onDown(250, 100);
        run(c, 1f);
        k.check(c.game.fruits == fruits + 1 && c.fruits == 1, "a carrot is a fruit");
        FarmRideStage a = empty(0);
        int f0 = a.game.fruits;
        a.items.add(new FarmRideStage.Item(a.refX() + 30, 20, FarmRideStage.IT_APPLE));
        a.onDown(250, 100);
        run(a, 2f);
        k.check(a.fruits == 0, "an apple in the tree is too high without hopping");
        FarmRideStage b = empty(0);
        b.speed = FarmRideStage.VMAX[0];
        b.onDown(250, 100);
        b.items.add(new FarmRideStage.Item(b.refX() + 20, 20, FarmRideStage.IT_APPLE));
        b.onDown(40, 100);
        b.onDown(250, 100);
        run(b, 2f);
        k.check(b.fruits == 1 && b.game.fruits == f0 + 1, "hopping at the right time picks the apple");
    }

    static void chickens(StageKit k) {
        FarmRideStage s = empty(0);
        s.game.coins = 10;
        FarmRideStage.Chicken ch = new FarmRideStage.Chicken(s.refX() + 40, 1f);
        s.chickens.add(ch);
        s.onDown(250, 100);
        run(s, 2f);
        k.check(ch.fly > 0 && s.chickensFlown == 1 && s.game.coins == 10 && s.hits == 0, "chickens flap away and nobody loses coins");
        k.check(s.game.sounds.contains(Game.S_TWEET), "chickens make noise");
        FarmRideStage h = empty(0);
        FarmRideStage.Chicken far = new FarmRideStage.Chicken(h.refX() + 90, -1f);
        h.chickens.add(far);
        h.onDown(h.viewW - 20, 50);
        run(h, 0.1f);
        k.check(far.fly >= 0, "the bell scares nearby chickens away");
    }

    static void gate(StageKit k) {
        FarmRideStage h = empty(0);
        FarmRideStage.Gate g3 = new FarmRideStage.Gate(400);
        h.gates.add(g3);
        h.game.coins = 5;
        h.onDown(250, 100);
        float t0 = 0;
        for (; t0 < 30 && !(h.waitingAtGate()); t0 += DT) h.update(DT);
        run(h, 0.5f);
        k.check(h.waitingAtGate() && !g3.open && h.speed == 0 && h.carX < g3.x - FarmRideStage.FRONT, "the closed gate stops the cart in front of it (x " + (int) h.carX + ")");
        h.onUp(250, 100);
        h.onDown(h.viewW - 20, 50);
        run(h, 0.1f);
        k.check(g3.open && g3.byHonk && h.game.coins == 7, "ringing the bell makes the farmer open the gate (+2)");
        h.onDown(250, 100);
        run(h, 8f);
        k.check(h.carX > g3.x && g3.passed, "the cart goes through the open gate");
        FarmRideStage u = empty(0);
        FarmRideStage.Gate g4 = new FarmRideStage.Gate(400);
        u.gates.add(g4);
        u.game.coins = 5;
        u.onDown(250, 100);
        u.onUp(250, 100);
        run(u, 80f);
        k.check(g4.open && !g4.byHonk && u.game.coins == 5 && u.carX > g4.x, "an idle child: the farmer opens the gate alone after a few seconds");
        FarmRideStage far = empty(0);
        FarmRideStage.Gate g5 = new FarmRideStage.Gate(900);
        far.gates.add(g5);
        far.honk();
        k.check(!g5.open, "a far gate does not open with a bell ring");
    }

    static int countObstacles(FarmRideStage s, boolean second) {
        int n = 0;
        for (FarmRideStage.Obs o : s.obstacles) if ((o.x > s.endX / 2) == second) n++;
        return n;
    }

    static void harder(StageKit k) {
        int first = 0, second = 0, big1 = 0, big2 = 0;
        for (long seed = 1; seed <= 20; seed++) {
            FarmRideStage s = make((int) (seed % 3), seed);
            first += countObstacles(s, false);
            second += countObstacles(s, true);
            for (FarmRideStage.Obs o : s.obstacles) {
                if (o.type == FarmRideStage.OB_BIGROCK) {
                    if (o.x > s.endX / 2) big2++;
                    else big1++;
                }
            }
        }
        k.check(second > first, "it gets harder: more obstacles in the second half (" + first + " then " + second + ")");
        k.check(big1 == 0 && big2 > 0, "the big 3 coin rocks only come late (" + big1 + " early, " + big2 + " late)");
        k.check(FarmRideStage.gapAt(0.9f) < FarmRideStage.gapAt(0.1f), "the gap between things shrinks");
        Set<String> layouts = new HashSet<>();
        for (long seed = 1; seed <= 6; seed++) {
            FarmRideStage s = make(0, seed);
            layouts.add(s.obstacles.size() + ":" + (int) s.obstacles.get(0).x + ":" + s.obstacles.get(0).type);
        }
        k.check(layouts.size() >= 5, "the road is different every time (" + layouts.size() + " of 6)");
        FarmRideStage s = make(0, 4);
        k.check(s.gates.size() >= 2 && s.animals.size() >= 4 && s.chickens.size() >= 2 && s.items.size() > 20, "the road has gates, animals, chickens and pickups");
        Set<Integer> types = new HashSet<>();
        for (FarmRideStage.Item it : s.items) types.add(it.type);
        k.check(types.size() >= 3, "pickup types vary (" + types.size() + ")");
    }

    static void learning(StageKit k) {
        for (int v = 0; v < 3; v++) {
            FarmRideStage s = make(v, 2);
            run(s, 3f);
            String en = FarmRideStage.EN[s.vehicleKind()], es = FarmRideStage.ES[s.vehicleKind()];
            k.check(said(s, "en", en) && said(s, "es", es), "the vehicle is named in English and Spanish: " + en + "/" + es);
        }
        k.check(FarmRideStage.EN[FarmRideStage.K_COW].equals("COW") && FarmRideStage.ES[FarmRideStage.K_COW].equals("VACA")
            && FarmRideStage.EN[FarmRideStage.K_CHICKEN].equals("CHICKEN") && FarmRideStage.ES[FarmRideStage.K_CHICKEN].equals("GALLINA")
            && FarmRideStage.EN[FarmRideStage.K_PIG].equals("PIG") && FarmRideStage.ES[FarmRideStage.K_PIG].equals("CERDO")
            && FarmRideStage.EN[FarmRideStage.K_SHEEP].equals("SHEEP") && FarmRideStage.ES[FarmRideStage.K_SHEEP].equals("OVEJA")
            && FarmRideStage.EN[FarmRideStage.K_HORSE].equals("HORSE") && FarmRideStage.ES[FarmRideStage.K_HORSE].equals("CABALLO")
            && FarmRideStage.EN[FarmRideStage.K_OX].equals("OX") && FarmRideStage.ES[FarmRideStage.K_OX].equals("BUEY")
            && FarmRideStage.EN[FarmRideStage.K_TRACTOR].equals("TRACTOR") && FarmRideStage.ES[FarmRideStage.K_TRACTOR].equals("TRACTOR"),
            "the animal names are right in both languages");
        FarmRideStage s = make(0, 6);
        s.onDown(250, 100);
        for (float t = 0; t < 200 && !s.finished(); t += DT) {
            bot(s);
            s.update(DT);
        }
        int said = 0;
        for (boolean b : s.said) if (b) said++;
        k.check(said >= 5, "a full ride names at least 5 things (" + said + ")");
        k.check(s.said[FarmRideStage.K_COW] || s.said[FarmRideStage.K_PIG] || s.said[FarmRideStage.K_SHEEP], "farm animals are named when they appear");
    }

    static boolean said(Stage s, String lang, String word) {
        for (String[] v : s.game.voice) if (v[0].equals(lang) && v[1].equals(word)) return true;
        return false;
    }

    /** A child who plays well: holds the right half, hops at the right time, rings the bell at gates. */
    static void bot(FarmRideStage s) {
        if (!s.hold) s.onDown(s.viewW * 0.75f, 100);
        if (!s.airborne()) {
            float lead = s.speed * s.jumpTime() * 0.5f;
            for (FarmRideStage.Obs o : s.obstacles) {
                float dx = o.x - s.refX();
                if (!o.used && dx > 0 && dx <= lead) {
                    s.onDown(40, 100);
                    s.onDown(s.viewW * 0.75f, 100);
                    break;
                }
            }
        }
        if (s.waitingAtGate()) s.onDown(s.viewW - 20, 50);
    }

    static float botTime(FarmRideStage s) {
        for (float t = 0; t < Stage.MAX_IDLE + 5; t += DT) {
            bot(s);
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    static void botBeatsIdle(StageKit k) {
        for (int v = 0; v < 3; v++) {
            for (long seed = 1; seed <= 2; seed++) {
                FarmRideStage b = make(v, seed);
                b.game.coins = 20;
                float bt = botTime(b);
                float it = StageKit.idle(make(v, seed));
                k.check(bt > 0 && it > 0 && bt < it * 0.6f, "vehicle " + v + " seed " + seed + ": bot " + (int) bt + " s is much faster than the idle child " + (int) it + " s");
                k.check(it < Stage.MAX_IDLE - 20, "vehicle " + v + " seed " + seed + ": the idle child finishes in " + (int) it + " s, under the limit");
                k.check(bt >= 55 && bt <= 110, "vehicle " + v + " seed " + seed + ": a good player takes " + (int) bt + " s (60 to 100 wanted)");
                k.check(b.hits <= 2, "the bot hits at most twice (" + b.hits + ")");
            }
        }
    }
}
