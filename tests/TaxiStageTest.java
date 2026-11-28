package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The driver stage: smooth driving, long rides, pickup and drop off zones, road events, learning, bot vs idle child. */
public final class TaxiStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("taxi", TaxiStage::new);
        controls(k);
        smoothness(k);
        layout(k);
        pickup(k);
        dropOff(k);
        overshoot(k);
        roadEvents(k);
        crossings(k);
        otherCars(k);
        fourRidesFinish(k);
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
        run(s, 3.5f);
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
    }

    /** No jumps: speed, car position and camera only change a little each frame. */
    static void smoothness(StageKit k) {
        for (int w : new int[]{240, 420}) {
            TaxiStage s = new TaxiStage(StageKit.game(w), 3);
            float maxDv = 0, maxCam = 0, maxScreen = 0, maxDScreen = 0, minScreen = 1e9f;
            float pv = 0, pc = s.cam, ps = s.carX - s.cam;
            for (float t = 0; t < 40f; t += DT) {
                boolean down = (t % 9f) < 5.5f;
                if (down && !s.hold) s.onDown(w * 0.8f, 100);
                if (!down && s.hold) s.onUp(w * 0.8f, 100);
                s.update(DT);
                maxDv = Math.max(maxDv, Math.abs(s.speed - pv));
                maxCam = Math.max(maxCam, Math.abs(s.cam - pc));
                float scr = s.carX - s.cam;
                maxDScreen = Math.max(maxDScreen, Math.abs(scr - ps));
                maxScreen = Math.max(maxScreen, scr);
                minScreen = Math.min(minScreen, scr);
                pv = s.speed;
                pc = s.cam;
                ps = scr;
            }
            k.check(maxDv < 2.0f, "w" + w + ": speed changes smoothly, max step " + maxDv);
            k.check(maxCam < 2.0f, "w" + w + ": the camera moves at most " + maxCam + " px per frame");
            k.check(maxDScreen < 0.6f, "w" + w + ": the car never jumps on screen (" + maxDScreen + " px per frame)");
            k.check(minScreen > 40f && maxScreen < w - 60f, "w" + w + ": the car stays inside the screen (" + (int) minScreen + ".." + (int) maxScreen + ")");
        }
        TaxiStage s = make(3);
        s.onDown(250, 100);
        run(s, 0.3f);
        k.check(s.speed < 14f, "the car starts gently (" + (int) s.speed + " after 0.3 s)");
    }

    /** Long rides: the place is 2 to 3 screens away. */
    static void layout(StageKit k) {
        for (long seed = 1; seed <= 8; seed++) {
            TaxiStage s = make(seed);
            boolean far = true, ordered = true;
            for (int i = 0; i < TaxiStage.RIDES; i++) {
                if (s.destX[i] - s.pickX[i] < 2f * 420f) far = false;
                if (i > 0 && s.pickX[i] < s.destX[i - 1] + 200f) ordered = false;
            }
            k.check(far && ordered, "seed " + seed + ": every destination is at least 2 screens (840 px) from its pickup");
        }
        TaxiStage s = make(2);
        k.check(s.lights.size() >= 5 && s.crossings.size() >= 6 && s.bumps.size() >= 3 && s.coins.size() >= 20 && s.others.size() >= 8,
            "the road has lights " + s.lights.size() + ", crossings " + s.crossings.size() + ", bumps " + s.bumps.size() + ", coins " + s.coins.size()
                + ", other cars " + s.others.size());
        k.check(s.destPlace() != null && s.places.size() >= TaxiStage.RIDES, "the places stand along the road");
        k.check(s.meters() > 0 && s.carScreenX() >= 72f, "the HUD distance is positive");
    }

    static void pickup(StageKit k) {
        TaxiStage s = make(3);
        s.carX = s.pickX[0] - 60;
        s.speed = 40;
        run(s, 0.1f);
        k.check(!s.riding, "driving past a passenger fast does not pick them up");
        TaxiStage t = make(3);
        t.carX = t.pickX[0] - 40;
        t.speed = 0;
        run(t, 0.1f);
        k.check(t.riding && t.game.sounds.contains(Game.S_DOORBELL), "stopping inside the big pickup zone picks them up (ding)");
        float d0 = t.distToTarget();
        k.check(d0 > 840f, "after the pickup the target is far away (" + (int) d0 + " px)");
        k.check(!t.bubble.isEmpty(), "the passenger says where to go");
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
        t.carX = t.destX[0] - 50;
        t.speed = 0;
        run(t, 0.1f);
        k.check(!t.riding && t.rides == 1 && t.game.coins >= before + 2, "stopping inside the destination zone drops the passenger and pays (" + (t.game.coins - before) + " coins)");
        TaxiStage f = riding(4);
        f.carX = f.destX[0] - 40;
        f.speed = 55;
        run(f, 0.05f);
        k.check(f.riding, "passing the zone at speed does not drop the passenger");
        // release when the zone is close: the brake help stops the car inside it
        TaxiStage r = riding(4);
        r.carX = r.destX[0] - 330;
        r.cam = r.carX - r.carScreenX();
        r.onDown(250, 100);
        for (float t2 = 0; t2 < 12f && r.riding; t2 += DT) {
            if (r.hold && r.destX[0] - r.carX < 90f) r.onUp(250, 100);
            r.update(DT);
        }
        k.check(!r.riding && r.rides == 1, "releasing 90 px before the place still stops inside the zone");
    }

    /** Passing the place is not a failure: the car backs up slowly and smoothly. */
    static void overshoot(StageKit k) {
        TaxiStage t = riding(5);
        t.carX = t.destX[0] + TaxiStage.DROP_ZONE + 35f;
        t.speed = 20f;
        float maxStep = 0, prev = t.speed;
        boolean back = false;
        for (float s = 0; s < 14f && t.riding; s += DT) {
            t.update(DT);
            maxStep = Math.max(maxStep, Math.abs(t.speed - prev));
            prev = t.speed;
            back |= t.backing;
        }
        k.check(back && !t.riding && t.rides == 1, "passing the place makes the car back up and it still drops off");
        k.check(maxStep < 2f, "backing up is smooth (max speed step " + maxStep + ")");
    }

    static void roadEvents(StageKit k) {
        // a red light stops the car smoothly at the line
        TaxiStage t = make(6);
        TaxiStage.Light l = t.lights.get(0);
        t.time = 9f - l.phase;
        t.carX = l.x - 22 - 28 - 150;
        t.speed = 70f;
        t.throttle = 1f;
        t.riding = true;
        t.hold = true;
        t.idle = 0;
        float stopFront = 0;
        for (float s = 0; s < 3f; s += DT) {
            t.idle = 0;
            t.update(DT);
            stopFront = t.carX + TaxiStage.FRONT;
        }
        k.check(t.isRed(l) && t.speed < 3f && stopFront < l.x - 15f, "a red light stops the car before the line even with the pedal down");
        k.check(l.rewarded && t.stars == 1, "waiting at the red light pays a coin");
        // speed bump
        TaxiStage b = make(7);
        TaxiStage.Bump bump = b.bumps.get(0);
        b.carX = bump.x - 20;
        b.speed = 80;
        b.throttle = 1f;
        b.riding = true;
        b.game.coins = 5;
        for (TaxiStage.Coin cn : b.coins) cn.taken = true;
        int c0 = b.game.coins;
        b.hold = true;
        run(b, 0.5f);
        k.check(bump.used && b.bumpsHit == 1 && b.game.coins == Math.max(0, c0 - 1), "a speed bump taken fast costs a coin");
        TaxiStage g = make(7);
        TaxiStage.Bump bump2 = g.bumps.get(0);
        g.carX = bump2.x - 20;
        g.speed = 30;
        g.riding = true;
        for (TaxiStage.Coin cn : g.coins) cn.taken = true;
        c0 = g.game.coins;
        g.hold = false;
        g.idle = 0;
        for (float s = 0; s < 0.6f; s += DT) {
            g.idle = 0;
            g.speed = Math.max(g.speed, 30f);
            g.update(DT);
        }
        k.check(bump2.used && g.bumpsOk == 1 && g.game.coins == c0 + 1, "a speed bump taken slowly gives a coin");
        // coins
        TaxiStage m = make(8);
        TaxiStage.Coin coin = m.coins.get(0);
        m.carX = coin.x - 3;
        int c1 = m.game.coins;
        run(m, 0.2f);
        k.check(coin.taken && m.game.coins == c1 + 1, "driving through a coin collects it");
    }

    /** Drives a stage with the pedal always down from before the crossing until it is done. Returns the smallest gap to the crossing. */
    static float driveThrough(TaxiStage d, TaxiStage.Crossing cr, boolean[] waited) {
        d.lights.clear();
        for (TaxiStage.Coin cn : d.coins) cn.taken = true;
        for (TaxiStage.Bump bp : d.bumps) bp.used = true;
        for (TaxiStage.Crossing o : d.crossings) if (o != cr) o.done = true;
        d.carX = cr.x - 260;
        d.cam = d.carX - d.carScreenX();
        d.speed = 60;
        d.throttle = 1f;
        d.rides = TaxiStage.RIDES;
        float minGap = 1e9f;
        for (float s = 0; s < 16f && !cr.done; s += DT) {
            d.hold = true;
            d.idle = 0;
            d.update(DT);
            if (cr.onRoad()) minGap = Math.min(minGap, cr.x - (d.carX + TaxiStage.FRONT));
            waited[0] |= d.speed < 3f && cr.onRoad();
        }
        return minGap;
    }

    static boolean said(TaxiStage s, String lang, String text) {
        for (String[] v : s.game.voice) if (v[0].equals(lang) && v[1].equals(text)) return true;
        return false;
    }

    /** Pedestrians and animals: the car waits, never touches them, pays 1 or 2 coins and says the animal names. */
    static void crossings(StageKit k) {
        Set<Integer> kinds = new HashSet<>();
        int[] perKind = new int[TaxiStage.ANIMALS + 1];
        for (long seed = 1; seed <= 12; seed++) {
            TaxiStage s = make(seed);
            boolean ok = true, events = true, dur = true;
            for (int i = 0; i < TaxiStage.RIDES; i++) {
                int n = 0;
                for (TaxiStage.Light l : s.lights) if (l.x > s.pickX[i] && l.x < s.destX[i]) n++;
                for (TaxiStage.Crossing c : s.crossings) if (c.x > s.pickX[i] && c.x < s.destX[i]) n++;
                if (n < 2 || n > 4) events = false;
            }
            for (TaxiStage.Crossing c : s.crossings) {
                kinds.add(c.kind);
                perKind[c.kind]++;
                if (c.dur < 2f || c.dur > 4f) dur = false;
            }
            for (int i = 0; i < s.crossings.size(); i++)
                for (int j = i + 1; j < s.crossings.size(); j++) if (Math.abs(s.crossings.get(i).x - s.crossings.get(j).x) < 120f) ok = false;
            k.check(events, "seed " + seed + ": every ride has 2 to 4 road events (lights, people, animals)");
            k.check(dur && ok, "seed " + seed + ": crossings take 2 to 4 s and are spread apart");
        }
        k.check(kinds.size() == TaxiStage.ANIMALS + 1, "every animal kind and the pedestrian appear across seeds " + kinds);
        for (long seed = 1; seed <= 6; seed++) {
            TaxiStage s = make(seed);
            boolean person = false;
            for (TaxiStage.Crossing c : s.crossings) person |= c.kind == TaxiStage.PERSON;
            k.check(person, "seed " + seed + ": a pedestrian waits to cross somewhere");
        }
        k.check(TaxiStage.label(TaxiStage.GIRAFFE).equals("GIRAFFE - JIRAFA") && TaxiStage.label(TaxiStage.HIPPO).equals("HIPPO - HIPOPÓTAMO")
            && TaxiStage.label(TaxiStage.LION).equals("LION - LEÓN") && TaxiStage.label(TaxiStage.DUCK).equals("DUCK - PATO")
            && !TaxiStage.label(TaxiStage.HIPPO).contains("/"), "the on screen names use a dash, never a slash");
        // each crossing kind on its own: the car waits with the pedal down, keeps a gap and is paid
        for (int kind = 0; kind <= TaxiStage.PERSON; kind++) {
            boolean found = false;
            for (long seed = 1; seed <= 12 && !found; seed++) {
                TaxiStage d = make(seed);
                TaxiStage.Crossing cr = null;
                for (TaxiStage.Crossing c : d.crossings) if (c.kind == kind) cr = c;
                if (cr == null) continue;
                found = true;
                boolean[] waited = {false};
                int before = d.game.coins;
                d.game.coins = 10;
                before = 10;
                float gap = driveThrough(d, cr, waited);
                String nm = kind == TaxiStage.PERSON ? "pedestrian" : TaxiStage.ANIMAL_EN[kind];
                k.check(waited[0] && cr.done && gap > 25f, "the car waits for the " + nm + " and never touches it (gap " + (int) gap + ")");
                int gain = d.game.coins - before;
                k.check(cr.waited && (kind == TaxiStage.PERSON ? gain == 1 : gain == 2), "waiting for the " + nm + " pays coins (" + gain + ") with a happy sound");
                k.check(d.game.sounds.contains(Game.S_HOORAY), "the " + nm + " crossing plays the happy sound");
                if (kind < TaxiStage.ANIMALS) {
                    k.check(said(d, "en", TaxiStage.ANIMAL_EN[kind]) && said(d, "es", TaxiStage.ANIMAL_ES[kind]),
                        "the phone says " + TaxiStage.ANIMAL_EN[kind] + " and " + TaxiStage.ANIMAL_ES[kind]);
                } else {
                    k.check(d.peopleCrossed == 1, "the pedestrian crossed and waved");
                }
            }
            k.check(found, "a crossing of kind " + kind + " exists in the first 12 seeds");
        }
        // the car waits the whole time even when the child holds the pedal, and goes on right after
        TaxiStage w = make(5);
        TaxiStage.Crossing cr = w.crossings.get(0);
        boolean[] waited = {false};
        driveThrough(w, cr, waited);
        run(w, 1.5f);
        k.check(w.speed > 5f || w.carX > cr.x - 60f, "after the crossing is clear the car drives on");
        // an idle child (autopilot) also never touches anything
        TaxiStage a = make(4);
        float minGap = 1e9f;
        for (float t = 0; t < Stage.MAX_IDLE && !a.finished(); t += DT) {
            a.update(DT);
            for (TaxiStage.Crossing c : a.crossings) if (c.onRoad()) minGap = Math.min(minGap, c.x - (a.carX + TaxiStage.FRONT));
        }
        k.check(minGap > 25f, "the autopilot keeps a gap to every crossing too (" + (int) minGap + ")");
    }

    static void otherCars(StageKit k) {
        TaxiStage s = make(9);
        TaxiStage.Other o = s.others.get(0);
        s.carX = o.spawnAt + 5;
        run(s, 0.2f);
        k.check(o.spawned && o.x > s.carX + 200, "another car appears ahead on the other lane");
        float x0 = o.x;
        run(s, 1f);
        k.check(o.x < x0 - 30f, "it drives toward us");
        int c0 = s.game.coins;
        s.onDown(30, 100);
        run(s, 1f);
        k.check(o.honked && s.answered == 1 && s.game.coins == c0 + 1, "honking at another car makes it honk back and pays a coin");
        int c1 = s.game.coins;
        s.honkCool = 0;
        s.onDown(30, 100);
        run(s, 0.2f);
        k.check(s.game.coins == c1, "the same car pays only once");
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

    static void fourRidesFinish(StageKit k) {
        TaxiStage s = make(6);
        for (int i = 0; i < TaxiStage.RIDES; i++) {
            s.carX = s.pickX[i];
            s.speed = 0;
            run(s, 0.1f);
            s.carX = s.destX[i];
            s.speed = 0;
            run(s, 0.1f);
        }
        k.check(s.rides == 4 && s.finished() && s.progress() == 1f, "4 rides finish the stage");
        k.check(s.game.speech.current() != null || !s.game.sounds.isEmpty(), "the boy talks and the stage celebrates at the end");
        for (long seed = 1; seed <= 4; seed++) {
            TaxiStage b = make(seed);
            float t = botTime(b);
            k.check(t >= 70f && t <= 105f && b.rides == 4, "seed " + seed + ": a driving bot completes 4 rides in " + (int) t + " s (70 to 105)");
        }
    }

    static void variety(StageKit k) {
        Set<String> dests = new HashSet<>(), types = new HashSet<>(), roads = new HashSet<>();
        for (long seed = 1; seed <= 12; seed++) {
            TaxiStage s = make(seed);
            StringBuilder d = new StringBuilder(), p = new StringBuilder(), r = new StringBuilder();
            for (int i = 0; i < TaxiStage.RIDES; i++) {
                d.append(s.destId[i]).append(',');
                p.append(s.ptype[i]).append(',');
            }
            for (TaxiStage.Light l : s.lights) r.append((int) l.x).append(',');
            dests.add(d.toString());
            types.add(p.toString());
            roads.add(r.toString());
        }
        k.check(dests.size() >= 8, "destinations vary across seeds (" + dests.size() + " of 12)");
        k.check(types.size() >= 8, "passengers vary across seeds (" + types.size() + " of 12)");
        k.check(roads.size() >= 10, "the road events change every time (" + roads.size() + " of 12)");
        TaxiStage s = make(9);
        Set<Integer> uniq = new HashSet<>();
        for (int i = 0; i < TaxiStage.RIDES; i++) uniq.add(s.destId[i]);
        k.check(uniq.size() == 4, "the four destinations are different places");
    }

    static void learning(StageKit k) {
        Set<Integer> seen = new HashSet<>();
        for (long seed = 1; seed <= 6; seed++) {
            TaxiStage t = make(seed);
            for (int i = 0; i < TaxiStage.RIDES; i++) {
                t.game.voice.clear();
                t.carX = t.pickX[i];
                t.speed = 0;
                run(t, 0.1f);
                boolean early = !t.game.voice.isEmpty();
                t.carX = t.destX[i];
                t.speed = 0;
                run(t, 0.1f);
                int id = t.destId[i];
                seen.add(id);
                boolean en = false, es = false;
                for (String[] v : t.game.voice) {
                    if (v[0].equals("en") && v[1].equals(TaxiStage.EN[id])) en = true;
                    if (v[0].equals("es") && v[1].equals(TaxiStage.ES[id])) es = true;
                }
                if (!(en && es) || early) k.check(false, "seed " + seed + " ride " + i + ": names said on drop off (" + TaxiStage.EN[id] + "/" + TaxiStage.ES[id] + ")");
            }
        }
        k.check(seen.size() == TaxiStage.IDS, "every place was taught in English and Spanish on drop off");
        k.check(TaxiStage.EN[TaxiStage.BAKERY].equals("BAKERY") && TaxiStage.ES[TaxiStage.BAKERY].equals("PANADERÍA")
            && TaxiStage.ES[TaxiStage.PARK].equals("PARQUE") && TaxiStage.ES[TaxiStage.SCHOOL].equals("ESCUELA")
            && TaxiStage.ES[TaxiStage.ZOO].equals("ZOOLÓGICO") && TaxiStage.ES[TaxiStage.BEACH].equals("PLAYA")
            && TaxiStage.EN[TaxiStage.HOSPITAL].equals("HOSPITAL") && TaxiStage.ES[TaxiStage.HOSPITAL].equals("HOSPITAL"), "the six names are right");
        k.check(make(1).title().equals("MOTORISTA!"), "the title is MOTORISTA!");
    }

    static void botBeatsIdle(StageKit k) {
        for (long seed = 1; seed <= 3; seed++) {
            float b = botTime(make(seed));
            float i = StageKit.idle(make(seed));
            k.check(b > 0 && i > 0 && b < i, "seed " + seed + ": bot " + (int) b + " s is faster than the idle child " + (int) i + " s");
            k.check(i < Stage.MAX_IDLE - 20, "seed " + seed + ": the idle child finishes in " + (int) i + " s, well under the limit");
        }
        TaxiStage s = make(2);
        run(s, 3f);
        k.check(!s.auto, "the autopilot waits for a few idle seconds");
        run(s, 3f);
        k.check(s.auto && s.speed > 0 && s.speed <= TaxiStage.AUTO_V + 0.1f, "after idle seconds the car drives itself slowly");
    }
}
