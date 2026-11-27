package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The taxi driver stage: controls, pickups, drop offs, wrong stops, five rides, variety, learning, bot vs idle child. */
public final class TaxiStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("taxi", TaxiStage::new);
        controls(k);
        pickup(k);
        dropOff(k);
        wrongStop(k);
        fiveRidesFinish(k);
        variety(k);
        learning(k);
        botBeatsIdle(k);
        k.finish("TaxiStageTest");
    }

    static TaxiStage make(long seed) {
        return new TaxiStage(StageKit.game(320), seed);
    }

    static void run(TaxiStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    static void controls(StageKit k) {
        TaxiStage s = make(1);
        s.onDown(250, 100);
        run(s, 1f);
        float fast = s.speed;
        k.check(fast > 15 && s.carX > 5, "holding the right half accelerates the car (" + (int) fast + ")");
        s.onUp(250, 100);
        run(s, 0.5f);
        k.check(s.speed < fast && s.speed > 0, "releasing brakes slowly, it does not stop at once");
        run(s, 2.5f);
        k.check(s.speed == 0, "the car stops after a while when released");
        TaxiStage h = make(1);
        h.onDown(40, 100);
        run(h, 0.1f);
        k.check(h.honks == 1 && h.game.sounds.contains(Game.S_HONK) && h.speed == 0, "tapping the left half honks and does not move");
        TaxiStage e = make(1);
        k.check(!e.engine(), "no engine sound while standing");
        e.onDown(250, 100);
        run(e, 0.5f);
        k.check(e.engine() && e.engineRate() > 0.7f && e.music() == 1, "engine sound and music while moving");
        TaxiStage p = make(2);
        p.carX = p.pigeons.get(0).x - 30;
        p.onDown(30, 100);
        run(p, 0.1f);
        k.check(p.pigeonsFlown >= 1, "honking makes the pigeons fly");
    }

    static void pickup(StageKit k) {
        TaxiStage s = make(3);
        s.carX = s.pickX[0] - 60;
        s.speed = 40;
        run(s, 0.1f);
        k.check(!s.riding, "driving past a passenger fast does not pick them up");
        TaxiStage t = make(3);
        t.carX = t.pickX[0] - 8;
        t.speed = 0;
        run(t, 0.1f);
        k.check(t.riding && t.game.sounds.contains(Game.S_DOORBELL), "stopping next to a waiting passenger picks them up (ding)");
    }

    static TaxiStage riding(long seed) {
        TaxiStage t = make(seed);
        t.carX = t.pickX[0];
        run(t, 0.1f);
        return t;
    }

    static void dropOff(StageKit k) {
        TaxiStage t = riding(4);
        int before = t.game.coins;
        t.carX = t.destPlace().x - 5;
        t.speed = 0;
        run(t, 0.1f);
        k.check(!t.riding && t.rides == 1 && t.game.coins >= before + 2, "stopping at the matching place drops the passenger and pays (" + (t.game.coins - before) + " coins)");
    }

    static void wrongStop(StageKit k) {
        TaxiStage t = make(5);
        for (int i = 0; i < 3; i++) {
            t.carX = t.pickX[i];
            t.speed = 0;
            run(t, 0.1f);
            if (i < 2) {
                t.carX = t.destPlace().x;
                run(t, 0.1f);
            }
        }
        TaxiStage.Place right = t.destPlace(), wrong = null;
        for (TaxiStage.Place p : t.places) if (p != right && p.x < right.x) wrong = p;
        int before = t.game.coins;
        t.carX = wrong.x;
        t.speed = 0;
        run(t, 0.2f);
        k.check(t.wrongStops == 1 && t.riding && t.game.coins == before && t.bubble.equals("NÃO É AQUI!"), "a wrong stop gives no coins, keeps the passenger and says NÃO É AQUI!");
    }

    /** Drives well: pedal down until it is time to brake for the next stop. */
    static void bot(TaxiStage s) {
        boolean go = s.wantsToGo(TaxiStage.VMAX);
        if (go && !s.hold) s.onDown(250, 100);
        if (!go && s.hold) s.onUp(250, 100);
    }

    static float botTime(TaxiStage s) {
        for (float t = 0; t < Stage.MAX_IDLE; t += DT) {
            bot(s);
            s.update(DT);
            if (s.finished()) return t;
        }
        return -1;
    }

    static void fiveRidesFinish(StageKit k) {
        TaxiStage s = make(6);
        for (int i = 0; i < TaxiStage.RIDES; i++) {
            s.carX = s.pickX[i];
            s.speed = 0;
            run(s, 0.1f);
            s.carX = s.destPlace().x;
            s.speed = 0;
            run(s, 0.1f);
        }
        k.check(s.rides == 5 && s.finished() && s.progress() == 1f, "5 rides finish the stage");
        k.check(s.game.speech.current() != null || !s.game.sounds.isEmpty(), "the boy talks and the stage celebrates at the end");
        TaxiStage b = make(7);
        float t = botTime(b);
        k.check(t > 0 && b.rides == 5, "a driving bot completes 5 rides (" + (int) t + " s)");
    }

    static void variety(StageKit k) {
        Set<String> dests = new HashSet<>(), types = new HashSet<>();
        for (long seed = 1; seed <= 12; seed++) {
            TaxiStage s = make(seed);
            StringBuilder d = new StringBuilder(), p = new StringBuilder();
            for (int i = 0; i < TaxiStage.RIDES; i++) {
                d.append(s.destId[i]).append(',');
                p.append(s.ptype[i]).append(',');
            }
            dests.add(d.toString());
            types.add(p.toString());
        }
        k.check(dests.size() >= 8, "destinations vary across seeds (" + dests.size() + " of 12)");
        k.check(types.size() >= 8, "passengers vary across seeds (" + types.size() + " of 12)");
        TaxiStage s = make(9);
        Set<Integer> uniq = new HashSet<>();
        for (int i = 0; i < TaxiStage.RIDES; i++) uniq.add(s.destId[i]);
        k.check(uniq.size() == 5, "the five destinations are different places");
        k.check(s.destPlace().x - s.pickX[0] < 300 && s.places.size() >= 5, "the first ride is close");
    }

    static void learning(StageKit k) {
        for (long seed = 1; seed <= 4; seed++) {
            TaxiStage t = make(seed);
            t.game.voice.clear();
            t.carX = t.pickX[0];
            run(t, 0.1f);
            int id = t.destId[0];
            boolean en = false, es = false;
            for (String[] v : t.game.voice) {
                if (v[0].equals("en") && v[1].equals(TaxiStage.EN[id])) en = true;
                if (v[0].equals("es") && v[1].equals(TaxiStage.ES[id])) es = true;
            }
            k.check(en && es, "the destination is said in English and Spanish (" + TaxiStage.EN[id] + "/" + TaxiStage.ES[id] + ")");
        }
        k.check(TaxiStage.EN[TaxiStage.H_RED].equals("RED HOUSE") && TaxiStage.ES[TaxiStage.H_RED].equals("CASA ROJA"), "houses are named with their color");
    }

    static void botBeatsIdle(StageKit k) {
        float bot = 0, idle = 0;
        for (long seed = 1; seed <= 3; seed++) {
            float b = botTime(make(seed));
            float i = StageKit.idle(make(seed));
            k.check(b > 0 && i > 0 && b < i, "seed " + seed + ": bot " + (int) b + " s is faster than the idle child " + (int) i + " s");
            k.check(i < Stage.MAX_IDLE - 20, "seed " + seed + ": the idle child finishes in " + (int) i + " s, well under the limit");
            bot += b;
            idle += i;
        }
        TaxiStage s = make(2);
        run(s, 3f);
        k.check(!s.auto, "the autopilot waits for a few idle seconds");
        run(s, 3f);
        k.check(s.auto && s.speed > 0, "after idle seconds the car drives itself");
    }
}
