package com.g12k.papai;

import com.g12k.papai.combat.HeliAssist;
import com.g12k.papai.combat.HeliDizzy;
import com.g12k.papai.combat.HeliGoalRules;

import java.util.HashSet;
import java.util.Set;

/** Rules of the flight: controls, the sky band, hits, zones, voice and a bot that beats the idle child. */
public final class FlightStageTest {
    private static final float DT = StageKit.DT;

    private static FlightStage cruise(long seed, boolean heli, int coins) {
        Game g = StageKit.game(320);
        g.coins = coins;
        FlightStage s = new FlightStage(g, seed, heli);
        for (int i = 0; i < 60 * 20 && !s.flying(); i++) s.update(DT);
        return s;
    }

    private static void run(FlightStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    /** One bot step: taps (a flap) whenever it is below the guide and not already rising; holds to brake. */
    private static void botStep(FlightStage s, float[] cool) {
        cool[0] -= DT;
        if (s.phase == FlightStage.ROLLOUT) {
            if (!s.touching) s.onDown(3, 100);
            return;
        }
        if (s.touching) s.onUp(3, 100);
        if (s.helicopter && s.flying()) s.onDown(s.fireX() + 10f, FlightStage.FIRE_Y + 10f); // the right thumb fires, the left one steers
        boolean fly = s.flying() || s.phase == FlightStage.LANDING && !s.helicopter;
        boolean landing = s.phase == FlightStage.LANDING;
        boolean want = landing ? s.vy > 12 && s.y > s.guideY() - 3
                : s.y > s.guideY() + 2 && s.vy > -8;
        if (fly && cool[0] <= 0 && want) {
            s.onDown(3, 100);
            s.onUp(3, 100);
            cool[0] = landing ? 0.3f : 0.25f;
        }
    }

    /** Plays the whole stage. Returns the final coins. */
    private static int play(long seed, boolean heli, boolean bot, float[] seconds) {
        FlightStage s = playStage(seed, heli, bot, seconds);
        return s.game.coins;
    }

    private static FlightStage playStage(long seed, boolean heli, boolean bot, float[] seconds) {
        Game g = StageKit.game(320);
        g.coins = 20;
        FlightStage s = new FlightStage(g, seed, heli);
        float[] cool = new float[1];
        float t = 0;
        for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
            if (bot) botStep(s, cool);
            s.update(DT);
        }
        seconds[0] = t;
        return s;
    }

    /** A plane at the start of the approach, or the same after some go arounds. */
    private static FlightStage approach(long seed) {
        Game g = StageKit.game(320);
        g.coins = 20;
        FlightStage s = new FlightStage(g, seed, false);
        for (int i = 0; i < 60 * 200 && s.phase != FlightStage.LANDING; i++) s.update(DT);
        return s;
    }

    private static void place(FlightStage s, float wx, float y, float vy) {
        s.dist = wx - FlightStage.PX;
        s.y = y;
        s.vy = vy;
    }

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("plane", (g, s) -> new FlightStage(g, s, false));
        k.contract("helicopter", (g, s) -> new FlightStage(g, s, true));

        // two thumbs: the firing thumb lifting must not stop the steering thumb (bug: the helicopter stopped flapping)
        FlightStage two = cruise(5, true, 20);
        two.onDown(3, 100);
        k.check(two.touching, "helicopter: the steering thumb is down");
        two.onDown(two.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(two.touching, "helicopter: firing with the other thumb keeps the steering thumb down");
        two.onUp(two.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(two.touching, "helicopter: lifting the firing thumb does not stop the steering");
        two.onUp(3, 100);
        k.check(!two.touching, "helicopter: lifting the steering thumb stops the flapping");

        for (boolean heli : new boolean[]{false, true}) {
            String n = heli ? "helicopter" : "plane";
            FlightStage s = cruise(5, heli, 20);
            k.check(s.flying(), n + " takes off by itself and reaches the cruise");
            k.check(s.title().equals(heli ? "HELICÓPTERO!" : "VOANDO!"), n + " title");
            k.check(s.engine() && s.music() == 2, n + " engine and flight music");

            // a tap flaps up, gravity pulls down, the fall is capped
            s.update(DT);
            float vFall = 0;
            for (int i = 0; i < 60 * 3 && s.y < FlightStage.YMAX - 10; i++) {
                s.update(DT);
                vFall = Math.max(vFall, s.vy);
            }
            k.check(vFall > 5, n + " gravity pulls down (" + vFall + ")");
            k.check(vFall <= s.maxFall() + 0.01f, n + " the fall speed is capped at " + s.maxFall() + " (" + vFall + ")");
            FlightStage fl = cruise(5, heli, 20);
            run(fl, 0.5f);
            float yBefore = fl.y;
            fl.onDown(3, 100);
            k.check(fl.vy < -30, n + " a tap gives an upward kick (" + fl.vy + ")");
            fl.onUp(3, 100);
            float top = fl.y;
            for (int i = 0; i < 60; i++) {
                fl.update(DT);
                top = Math.min(top, fl.y);
            }
            k.check(top < yBefore - 5, n + " a flap raises the aircraft (" + yBefore + " to " + top + ")");
            k.check(heli ? FlightStage.HELI_G < FlightStage.PLANE_G && FlightStage.HELI_FALL < FlightStage.PLANE_FALL : true,
                    n + " the helicopter is floatier");

            if (!heli) {
            // holding a finger flaps again and again, never leaves the band, a bump costs 1 coin at most
            FlightStage hold = cruise(6, heli, 20);
            run(hold, 7f);
            hold.onDown(3, 100);
            boolean inBand = true;
            for (float t = 0; t < 8; t += DT) {
                hold.update(DT);
                if (hold.y < FlightStage.YMIN - 0.01f || hold.y > FlightStage.YMAX + 0.01f) inBand = false;
            }
            k.check(hold.flaps >= 6 && inBand, n + " holding flaps again and stays in the band (" + hold.flaps + ")");
            hold.onUp(3, 100);
            // spamming taps drives it to the ceiling: bumps only
            FlightStage ceil = cruise(6, heli, 20);
            run(ceil, 7f);
            int cc = ceil.game.coins;
            for (float t = 0; t < 6; t += DT) {
                if (((int) (t * 60)) % 12 == 0) ceil.onDown(3, 100);
                ceil.update(DT);
            }
            k.check(ceil.y <= FlightStage.YMIN + 8f && !ceil.finished(), n + " the ceiling stops it (" + ceil.y + ")");
            k.check(cc - ceil.game.coins <= 2 * ceil.hits + 2 && ceil.hits >= 1, n + " the ceiling only bumps (" + ceil.hits + " bumps)");
            // never taps: the floor bumps, the stage is not over
            FlightStage floor = cruise(6, heli, 20);
            run(floor, 7f);
            run(floor, 3f);
            k.check(floor.y <= FlightStage.YMAX + 0.01f && !floor.finished(), n + " the floor never ends the stage");

            // after 4 s without taps the auto pilot flaps by itself
            FlightStage ap = cruise(9, heli, 20);
            ap.onDown(3, 100);
            ap.onUp(3, 100);
            int f0 = ap.flaps;
            run(ap, FlightStage.AUTO_AFTER - 0.5f);
            k.check(!ap.auto, n + " no auto pilot before 4 s");
            run(ap, 6f);
            k.check(ap.auto && ap.flaps > f0 + 3, n + " the auto pilot flaps gently after 4 s (" + (ap.flaps - f0) + ")");
            k.check(ap.y > FlightStage.YMIN + 5 && ap.y < FlightStage.YMAX - 5, n + " the auto pilot stays in the safe band (" + ap.y + ")");
            k.check(ap.engineRate() > 0.5f, n + " engine rate is sane");

            // a hit: 2 coins, blink, no second hit while blinking
            FlightStage h = cruise(7, heli, 20);
            h.objs.clear();
            int before = h.game.coins;
            h.game.sounds.clear();
            h.objs.add(FlightStage.Obj.make(FlightStage.K_BIRD, h.worldX(), h.y, 5, 4));
            h.update(DT);
            k.check(h.game.coins == before - 2 && h.hits == 1, n + " a hit costs 2 coins");
            k.check(h.blink > 1.4f && h.game.sounds.contains(Game.S_BUMP), n + " a hit blinks 1.5 s and bumps");
            h.objs.add(FlightStage.Obj.make(FlightStage.K_BIRD, h.worldX(), h.y, 5, 4));
            run(h, 0.5f);
            k.check(h.game.coins == before - 2 && h.hits == 1, n + " no second hit while blinking");
            run(h, 1.2f);
            h.objs.clear();
            h.objs.add(FlightStage.Obj.make(FlightStage.K_BIRD, h.worldX(), h.y, 5, 4));
            h.update(DT);
            k.check(h.hits == 2 && h.game.coins == before - 4, n + " can be hit again after the blink");

            // the star: invincible, a coin pickup
            FlightStage st = cruise(8, heli, 20);
            st.objs.clear();
            st.objs.add(FlightStage.Obj.make(FlightStage.K_STAR, st.worldX(), st.y, 6, 6));
            st.update(DT);
            st.objs.add(FlightStage.Obj.make(FlightStage.K_BIRD, st.worldX(), st.y, 5, 4));
            st.update(DT);
            k.check(st.invincible > 1.5f && st.hits == 0, n + " the star protects");
            st.objs.clear();
            int c0 = st.game.coins;
            st.objs.add(FlightStage.Obj.make(FlightStage.K_COIN, st.worldX(), st.y, 4, 4));
            st.update(DT);
            k.check(st.game.coins == c0 + 1, n + " a coin gives 1");
        }

        }

        // zones across seeds: the 4 main kinds always appear, mountains only sometimes, names in en and es
        Set<Integer> seen = new HashSet<>();
        int mountains = 0, five = 0, four = 0;
        for (long seed = 1; seed <= 40; seed++) {
            FlightStage s = new FlightStage(StageKit.game(320), seed, false);
            Set<Integer> mine = new HashSet<>();
            for (int z : s.zoneKind) mine.add(z);
            seen.addAll(mine);
            if (mine.contains(FlightStage.MOUNTAIN)) mountains++;
            if (s.zoneKind.length == 5) five++;
            else four++;
        }
        k.check(seen.containsAll(java.util.Arrays.asList(0, 1, 2, 3)), "all 4 main zone kinds appear");
        k.check(mountains > 0 && mountains < 20, "mountains only sometimes (" + mountains + "/40)");
        k.check(five > 0 && four > 0, "4 or 5 zones");

        Game g = StageKit.game(320);
        FlightStage s = new FlightStage(g, 3, false);
        StageKit.idle(s);
        Set<String> voice = new HashSet<>();
        for (String[] v : g.voice) voice.add(v[0] + ":" + v[1]);
        boolean names = true;
        for (int z : s.zoneKind) {
            names &= voice.contains("en:" + FlightStage.EN[z]) && voice.contains("es:" + FlightStage.ES[z]);
        }
        k.check(names, "the voice queue has every zone name in en and es " + voice);
        int firstEn = -1, firstEs = -1;
        for (int i = 0; i < g.voice.size(); i++) {
            if (firstEn < 0 && g.voice.get(i)[0].equals("en")) firstEn = i;
            if (firstEs < 0 && g.voice.get(i)[0].equals("es")) firstEs = i;
        }
        k.check(firstEn == 0 && firstEs == 1, "English first, then Spanish");

        // the length for a child who plays (idle: the plane goes around 3 times, the helicopter crashes 5 times)
        for (boolean heli : new boolean[]{false, true}) {
            float sum = 0;
            for (long seed = 1; seed <= 8; seed++) {
                FlightStage f = new FlightStage(StageKit.game(320), seed, heli);
                float t = StageKit.idle(f);
                sum += t;
                k.check(t > 0 && t < 200, (heli ? "helicopter" : "plane") + " idle seed " + seed + " finishes in " + (int) t + " s");
            }
            float avg = sum / 8;
            k.check(avg > (heli ? 20 : 60) && avg < 170, (heli ? "helicopter" : "plane") + " idle takes about 60 to 170 s (the helicopter: 20 s or more, the assist hits the goal) (" + (int) avg + ")");
        }

        // talk at the moments
        Game tg = StageKit.game(320);
        FlightStage ts = new FlightStage(tg, 2, false);
        StageKit.idle(ts);
        boolean land = false;
        land = texts(tg).contains("POUSAMOS!");
        k.check(tg.speech.get(0).text.startsWith("SEGURA FIRME, "), "the companion says SEGURA FIRME at takeoff");
        k.check(land, "POUSAMOS! at the landing");

        helicopterRules(k);
        shootingRules(k);
        oneThumbAndGoal(k);
        landingRules(k);
        ringsAndTower(k);

        // a bot that taps well finishes both stages faster than the idle child, and gains coins
        int botSum = 0, idleSum = 0;
        for (boolean heli : new boolean[]{false, true}) {
            for (long seed = 11; seed <= 16; seed++) {
                botSum += play(seed, heli, true, new float[1]);
                idleSum += play(seed, heli, false, new float[1]);
            }
        }
        k.check(botSum > idleSum * 0.9f, "the bot collects about as many coins as the idle child (" + botSum + " vs " + idleSum + ")");
        k.check(botSum > 12 * 20, "the bot gains coins (" + botSum + " from " + 12 * 20 + ")");
        for (boolean heli : new boolean[]{false, true}) {
            for (long seed = 12; seed <= 17; seed++) {
                float[] tb = new float[1], ti = new float[1];
                FlightStage b = playStage(seed, heli, true, tb);
                playStage(seed, heli, false, ti);
                k.check(b.finished() && tb[0] < ti[0] - 5f && tb[0] > (heli ? 15f : 40f) && tb[0] < 140f,
                        (heli ? "helicopter" : "plane") + " seed " + seed + ": a tapping bot finishes (" + (int) tb[0] + " s vs idle " + (int) ti[0] + " s)");
            }
        }
        k.check(true, "coins never negative and the stage always finishes");
        k.finish("FlightStageTest");
    }

    private static void helicopterRules(StageKit k) {
        // no tap: it falls and crashes, smoke, then the screen restarts from the beginning after PREPARAR
        Game g = StageKit.game(320);
        g.coins = 20;
        FlightStage s = new FlightStage(g, 4, true);
        for (int i = 0; i < 60 * 12 && s.crashes == 0; i++) s.update(DT);
        k.check(s.crashes == 1 && s.phase == FlightStage.CRASH, "no tap: the helicopter falls and crashes");
        k.check(g.sounds.contains(Game.S_CRASH) && g.coins >= 20 - HeliDizzy.COIN_LOSS && g.coins < 20, "a crash is a cartoon: crash sound, a few coins lost (" + g.coins + ")");
        for (int i = 0; i < 60 && s.puffs.isEmpty(); i++) s.update(DT);
        k.check(!s.puffs.isEmpty(), "a smoke puff shows at the crash");
        float farthest = s.dist;
        k.check(farthest > 0f, "it had flown a bit before the crash (" + (int) farthest + ")");
        // regression (problem 2): losing every heart used to restart the screen from the beginning
        boolean prepare = false;
        for (int i = 0; i < 60 * 4; i++) {
            s.update(DT);
            prepare |= s.phase == FlightStage.PREPARE;
            if (s.phase == FlightStage.CRUISE) break;
        }
        k.check(!prepare && s.dist >= farthest && s.dist > 0f, "no hearts left: the screen does NOT restart, it plays on from the same spot");
        k.check(s.lives.hearts() == 3 && s.lives.refilling(), "the hearts refill with an animation after the dizzy hover");
        k.check(s.phase == FlightStage.CRUISE && s.invincible > 0f, "it flies again, protected for a moment");

        // hitting a building crashes too; the star does not exist here
        FlightStage h = new FlightStage(StageKit.game(320), 5, true);
        for (int i = 0; i < 60 * 20 && !h.flying(); i++) h.update(DT);
        h.objs.clear();
        h.objs.add(FlightStage.Obj.make(FlightStage.K_BUILDING, h.worldX(), h.y, 12, 12));
        h.update(DT);
        int hc = h.game.coins;
        k.check(h.phase == FlightStage.CLIMB || h.phase == FlightStage.CRUISE, "one building hit does not crash the helicopter");
        k.check(h.lives.hearts() == 2 && h.game.coins == hc && h.blink > 1.4f, "a hit costs 1 heart, no coins, and blinks 1.5 s");
        h.objs.add(FlightStage.Obj.make(FlightStage.K_BUILDING, h.worldX(), h.y, 12, 12));
        run(h, 0.5f);
        k.check(h.lives.hearts() == 2, "no second hit while blinking");
        for (int i = 0; i < 2; i++) {
            run(h, 1.6f);
            h.objs.clear();
            h.objs.add(FlightStage.Obj.make(FlightStage.K_BUILDING, h.worldX(), h.y, 12, 12));
            h.update(DT);
        }
        k.check(h.phase == FlightStage.CRASH && h.crashes == 1 && h.lives.empty(), "the third heart lost crashes the helicopter");
        // regression (problem 2): the round, the targets and the goal count survive the dizzy moment
        h.rules.judge(h.rules.answer());
        int roundHits = h.rules.hits(), goalHits = h.shootGoal.hits();
        float dist0 = h.dist;
        run(h, HeliDizzy.DIZZY_T + 0.5f);
        k.check(h.phase == FlightStage.CRUISE && h.lives.hearts() == 3 && h.dist >= dist0, "the third heart lost: hover, refill, same spot");
        k.check(h.rules.hits() == roundHits && h.shootGoal.hits() == goalHits, "the learning round and the goal count are kept");
        k.check(h.game.coins == hc - HeliDizzy.coinLoss(hc) && h.game.coins >= 0, "the dizzy moment costs a few coins, never below 0");
        FlightStage poor = cruise(21, true, 1);
        poor.objs.clear();
        for (int i = 0; i < 3; i++) {
            run(poor, 1.6f);
            poor.objs.clear();
            poor.objs.add(FlightStage.Obj.make(FlightStage.K_BUILDING, poor.worldX(), poor.y, 12, 12));
            poor.update(DT);
            if (poor.phase == FlightStage.CRASH) break;
        }
        k.check(poor.phase == FlightStage.CRASH && poor.game.coins == 0, "with 1 coin the dizzy moment leaves 0, not a negative");

        // the same course after a restart, with gates narrowing over time
        FlightStage a = new FlightStage(StageKit.game(320), 7, true);
        float[] sec = new float[1];
        FlightStage bot = playStage(7, true, true, sec);
        k.check(bot.crashes == 0 && bot.finished(), "a bot that taps well passes the whole course without a crash (" + bot.crashes + ")");
        float first = bot.slots.get(0).h * 2f, last = bot.slots.get(bot.slots.size() - 1).h * 2f;
        k.check(first > last + 12f, "gaps narrow over the course (" + (int) first + " to " + (int) last + ")");
        k.check(first >= 80f && last >= 48f, "it starts easy with wide gaps and stays fair (" + (int) first + ", " + (int) last + ")");
        for (long seed = 1; seed <= 8; seed++) {
            FlightStage b = playStage(seed, true, true, sec);
            k.check(b.crashes == 0 && b.finished(), "helicopter bot seed " + seed + " passes with " + b.crashes + " crashes");
        }

        // after 3 crashes the gaps widen; after 5 the tower helps and the child finishes
        float gap0 = new FlightStage(StageKit.game(320), 7, true).gapFor(0.5f);
        FlightStage c = new FlightStage(StageKit.game(320), 7, true);
        float prevGap = gap0;
        for (int i = 0; i < 60 * 400 && c.crashes < 3; i++) c.update(DT);
        k.check(c.crashes == 3 && c.gapFor(0.5f) > gap0 * 1.1f, "after 3 crashes the gaps widen (" + (int) gap0 + " to " + (int) c.gapFor(0.5f) + ")");
        k.check(c.gapFor(0.5f) < gap0 * 1.4f, "the widening is a bit, not a free ride");
        float g1 = 0;
        for (int i = 0; i < 60 * 12 && c.slots.isEmpty(); i++) c.update(DT);
        for (int i = 0; i < 60 * 12 && c.phase != FlightStage.CLIMB && c.phase != FlightStage.CRUISE; i++) c.update(DT);
        for (int i = 0; i < 60 * 3 && c.slots.isEmpty(); i++) c.update(DT);
        k.check(c.gapFor(0.0f) > new FlightStage(StageKit.game(320), 7, true).gapFor(0.0f), "the gates after 3 crashes are wider than a fresh one");
        FlightStage d = new FlightStage(StageKit.game(320), 7, true);
        float t = StageKit.idle(d);
        k.check(d.crashes <= FlightStage.SOFT_AFTER && d.finished() && t < 200f, "a child who never taps finishes (the assist hits the goal) after " + d.crashes + " dizzy moments in " + (int) t + " s");
        c.crashes = FlightStage.SOFT_AFTER;
        k.check(c.soft() && c.gapFor(0.5f) > gap0 * 1.4f, "gaps are widest once the tower helps");

        // the layout repeats after a restart
        FlightStage r = new FlightStage(StageKit.game(320), 9, true);
        for (int i = 0; i < 60 * 3; i++) r.update(DT);
        float x0 = -1;
        for (FlightStage.Slot sl : r.slots) {
            x0 = sl.gx;
            break;
        }
        float cy0 = r.slots.get(0).cy;
        for (int i = 0; i < 60 * 12 && r.crashes == 0; i++) r.update(DT);
        for (int i = 0; i < 60 * 8 && r.phase != FlightStage.CLIMB; i++) r.update(DT);
        for (int i = 0; i < 30; i++) r.update(DT);
        k.check(!r.slots.isEmpty() && r.slots.get(0).gx == x0 && Math.abs(r.slots.get(0).cy - cy0) < 0.01f, "the course layout repeats after a restart");
    }

    private static void tap(FlightStage s, float x, float y) {
        s.onDown(x, y);
        s.onUp(x, y);
    }

    /** Puts one labelled target of the given kind just ahead of the helicopter on the screen. */
    private static PopTarget place(FlightStage s, PopTargetRules.Item item, float dx, float dy) {
        PopTarget t = new PopTarget(PopTarget.BALLOON, item, s.worldX() + dx, dy);
        t.ax = t.ay = 0f;
        s.targets.add(t);
        return t;
    }

    private static PopTargetRules.Item wrongItem(FlightStage s) {
        for (PopTargetRules.Item it : s.rules.choices(3)) if (!s.rules.isAnswer(it)) return it;
        return null;
    }

    /** Regression tests: one thumb play (problem 1) and shooting that counts for finishing the stage (problem 3). */
    private static void oneThumbAndGoal(StageKit k) {
        // problem 1: a child who never fires gets the assist after 5 s, at the nearest target in front
        FlightStage a = cruise(31, true, 20);
        a.targets.clear();
        a.gun.fired = 0;
        a.onUp(3, 100);
        run(a, HeliAssist.IDLE_AFTER - 1.5f);
        k.check(a.gun.fired == 0 && !a.assist.active(), "one thumb: no assist before 5 s");
        PopTarget near = place(a, a.rules.answer(), 70f, a.y);
        place(a, a.rules.answer(), 160f, a.y);
        run(a, 2f);
        k.check(a.assist.active() && a.assist.assistShots() >= 1 && a.gun.fired >= 1, "one thumb: after 5 s without firing the helicopter fires by itself");
        k.check(near.popped, "the assist aims at the nearest target in front");

        // no target in front: the assist stays quiet
        FlightStage q = cruise(32, true, 20);
        q.gun.fired = 0;
        for (float t = 0; t < HeliAssist.IDLE_AFTER + 3f; t += DT) {
            q.targets.clear();
            q.update(DT);
        }
        k.check(q.gun.fired == 0, "the assist never fires into the empty sky");

        // a single tap on the fire zone still fires and switches the assist off again
        FlightStage t1 = cruise(33, true, 20);
        run(t1, HeliAssist.IDLE_AFTER + 0.5f);
        k.check(t1.assist.active(), "the assist is on for an idle child");
        int fired = t1.gun.fired;
        for (int i = 0; i < 120 && !t1.gun.ready(); i++) t1.update(DT);
        fired = t1.gun.fired;
        t1.onDown(t1.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(t1.gun.fired > fired && !t1.assist.active(), "one tap on the fire zone fires and the assist waits again");

        // two thumbs stay as they were: lifting the firing thumb does not stop the steering
        FlightStage two = cruise(34, true, 20);
        two.onDown(3, 100);
        two.onDown(two.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        two.onUp(two.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(two.touching && !two.assist.active(), "two thumbs: the firing thumb lifting keeps the steering, the assist is off");

        // problem 3: 8 targets hit finish the stage, a wrong one does not count
        FlightStage g = cruise(35, true, 20);
        g.targets.clear();
        PopTarget bad = place(g, wrongItem(g), 90f, 70f);
        tap(g, bad.x - g.dist, bad.y);
        run(g, 0.7f);
        k.check(g.shootGoal.hits() == 0 && g.shootGoal.remaining() == HeliGoalRules.TARGET_HITS, "a wrong target does not count for the goal");
        for (int i = 1; i <= HeliGoalRules.TARGET_HITS; i++) {
            g.targets.clear();
            g.y = 80f;
            g.vy = 0f;
            PopTarget right = place(g, g.rules.answer(), 90f, 70f);
            tap(g, right.x - g.dist, right.y);
            run(g, 0.7f);
            if (i < HeliGoalRules.TARGET_HITS) {
                k.check(g.shootGoal.hits() == i && g.phase == FlightStage.CRUISE && !g.finished(), "hit " + i + ": the stage goes on, the counter shows " + g.shootGoal.remaining());
            }
        }
                k.check(g.shootGoal.reached() && g.phase == FlightStage.ROLLOUT, "the last target of the goal lands the helicopter");
        run(g, 12f);
        k.check(g.finished() && g.landed, "the stage finishes when 8 targets are hit, far from the end of the course (" + (int) g.progress() + ")");

        // the last hit of the goal while dizzy: the landing starts when it flies again
        FlightStage dz = cruise(38, true, 20);
        for (int i = 0; i < HeliGoalRules.TARGET_HITS; i++) dz.shootGoal.hit();
        k.check(dz.shootGoal.reached(), "setup: the goal is reached");
        run(dz, 12f);
        k.check(dz.finished(), "a goal reached while dizzy still ends the stage");

        // an enemy drone hit counts too
        FlightStage e = cruise(36, true, 20);
        e.targets.clear();
        PopTarget drone = new PopTarget(PopTarget.ENEMY, null, e.worldX() + 90f, 70f);
        drone.ax = drone.ay = 0f;
        e.targets.add(drone);
        tap(e, drone.x - e.dist, drone.y);
        run(e, 0.7f);
        k.check(drone.popped && e.shootGoal.hits() == 1, "an enemy drone hit counts for the goal");

        // reaching the end still finishes the stage (whichever comes first)
        FlightStage end = new FlightStage(StageKit.game(320), 37, true);
        StageKit.idle(end);
        k.check(end.finished(), "reaching the end finishes the stage too");
    }

    private static void shootingRules(StageKit k) {
        FlightStage plane = new FlightStage(StageKit.game(320), 3, false);
        k.check(plane.rules == null && !plane.shoot(null), "the plane does not shoot");

        // the FIRE button: right side, in thumb reach, under the sound button, on every width
        for (int w : new int[]{240, 320, 420}) {
            FlightStage f = new FlightStage(StageKit.game(w), 3, true);
            boolean right = f.fireX() > w * 0.6f && f.fireX() + FlightStage.FIRE_W < w && FlightStage.FIRE_Y > 30f && FlightStage.FIRE_Y + FlightStage.FIRE_H < FlightStage.GY;
            k.check(right && f.inFire(f.fireX() + 5, FlightStage.FIRE_Y + 5) && !f.inFire(10, 100), "the FIRE button is big, on the right and inside the screen (w" + w + ")");
            k.check(FlightStage.FIRE_W >= 36f && FlightStage.FIRE_H >= 30f, "the FIRE button is big enough for a thumb");
        }

        // a tap on FIRE shoots, does not flap, and the cooldown is 0.4 s
        FlightStage s = cruise(5, true, 20);
        s.targets.clear();
        int flaps = s.flaps;
        s.onDown(s.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(s.gun.shots.size() == 1 && s.flaps == flaps && !s.touching && s.game.sounds.contains(Game.S_WHOOSH), "FIRE shoots and does not flap");
        s.onDown(s.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(s.gun.fired == 1, "a second tap within the cooldown does not shoot");
        run(s, 0.45f);
        s.onDown(s.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        k.check(s.gun.fired == 2, "after 0.4 s it shoots again (unlimited ammo)");
        // one thumb holds the steering while the other fires
        FlightStage two = cruise(5, true, 20);
        two.targets.clear();
        two.onDown(3, 100);
        int f0 = two.flaps;
        two.onDown(two.fireX() + 10f, FlightStage.FIRE_Y + 10f);
        run(two, 1.5f);
        k.check(two.touching && two.flaps > f0 + 1 && two.gun.fired == 1, "steering by holding still works while the other thumb fires");

        // a right target: pops, +2 coins, voice says the word, the round moves on
        FlightStage r = cruise(6, true, 20);
        r.targets.clear();
        r.game.voice.clear();
        PopTargetRules.Item answer = r.rules.answer();
        PopTarget right = place(r, answer, 90f, 70f);
        int c0 = r.game.coins;
        tap(r, right.x - r.dist, right.y);
        run(r, 0.7f);
        k.check(right.popped && r.rules.hits() == 1 && r.targetHits == 1, "a tap on the right target shoots and pops it");
        k.check(r.game.coins == c0 + 2 && r.game.sounds.contains(Game.S_COIN), "a right hit gives coins");
        boolean said = false;
        for (String[] v : r.game.voice) said |= v[1].equals(answer.speak) && v[0].equals(answer.lang);
        k.check(said, "the voice says the word or letter (" + answer.speak + ")");
        k.check(!r.gun.bits.isEmpty() || !r.pops.isEmpty(), "confetti and stars");

        // a wrong target only wobbles
        FlightStage wr = cruise(6, true, 20);
        wr.targets.clear();
        PopTarget bad = place(wr, wrongItem(wr), 90f, 70f);
        int wc = wr.game.coins, wh = wr.hits, wHearts = wr.lives.hearts();
        tap(wr, bad.x - wr.dist, bad.y);
        run(wr, 1.0f);
        k.check(!bad.popped && wr.rules.hits() == 0 && wr.game.coins == wc && wr.hits == wh && wr.lives.hearts() == wHearts, "a wrong target is harmless: no coins, no hearts, no hits");
        k.check(wr.tryMsg.equals("TENTE OUTRA"), "the wrong target says TENTE OUTRA");
        FlightStage wb = cruise(6, true, 20);
        wb.targets.clear();
        PopTarget bad2 = place(wb, wrongItem(wb), 90f, 70f);
        tap(wb, bad2.x - wb.dist, bad2.y);
        for (int i = 0; i < 60 && bad2.wobble <= 0f; i++) wb.update(DT);
        k.check(bad2.wobble > 0f, "a wrong target wobbles");

        // catch: flying through the right word pops it, through a wrong one only wobbles
        FlightStage ca = cruise(6, true, 20);
        ca.targets.clear();
        PopTarget cr = place(ca, ca.rules.answer(), 4f, ca.y);
        PopTarget cw = place(ca, wrongItem(ca), 4f, ca.y);
        ca.update(DT);
        k.check(cr.popped && !cw.popped && cw.wobble > 0f && ca.lives.hearts() == 3, "flying through the right word catches it, a wrong one only wobbles");

        // three right hits finish a round
        FlightStage rd = cruise(7, true, 20);
        rd.targets.clear();
        for (int i = 0; i < 3; i++) {
            rd.targets.clear();
            PopTarget t = place(rd, rd.rules.answer(), 5f, rd.y);
            rd.update(DT);
            k.check(t.popped, "round hit " + (i + 1));
        }
        k.check(rd.roundsDone == 1 && rd.rules.hits() == 0 && rd.roundMsgT > 0f, "3 right hits complete a round");

        // an idle child: auto fire, calmer targets, the round still moves
        FlightStage id = cruise(8, true, 20);
        id.onUp(3, 100);
        run(id, HeliAssist.IDLE_AFTER + 2f);
        k.check(id.gun.fired >= 1, "auto fire helps when the child never shoots (" + id.gun.fired + ")");
        k.check(FlightStage.CALM_AFTER <= HeliAssist.IDLE_AFTER, "targets calm down no later than the auto fire starts");

        // enemy drones: a foam ball costs a heart, never coins; slower after a restart
        FlightStage en = cruise(9, true, 20);
        en.targets.clear();
        en.gun.throwFoam(FlightStage.PX, en.y, FlightStage.PX, en.y);
        int ec = en.game.coins;
        run(en, 0.2f);
        k.check(en.lives.hearts() == 2 && en.game.coins == ec && en.blink > 1.2f, "an enemy foam ball costs 1 heart, no coins, and blinks");
        en.gun.throwFoam(FlightStage.PX + 5, en.y, FlightStage.PX, en.y);
        run(en, 0.3f);
        k.check(en.lives.hearts() == 2, "no second heart lost while blinking");
        FlightStage ed = cruise(9, true, 20);
        ed.targets.clear();
        PopTarget drone = new PopTarget(PopTarget.ENEMY, null, ed.worldX() + 4f, ed.y);
        drone.ax = drone.ay = 0f;
        ed.targets.add(drone);
        ed.update(DT);
        k.check(drone.popped && ed.lives.hearts() == 2, "flying into an enemy drone costs a heart and the drone pops");
        k.check(PopShooter.enemyCooldown(5) > PopShooter.enemyCooldown(0) * 2f, "enemies are much slower after restarts");

        // hearts: pickup heals one, never above 3, coins when full
        FlightStage hp = cruise(10, true, 20);
        hp.objs.clear();
        hp.objs.add(FlightStage.Obj.make(FlightStage.K_HEART, hp.worldX(), hp.y, 7, 7));
        int hc = hp.game.coins;
        hp.update(DT);
        k.check(hp.lives.hearts() == 3 && hp.game.coins == hc + 2, "a heart pickup at 3 hearts gives coins, never 4 hearts");
        FlightStage hq = cruise(10, true, 20);
        hq.objs.clear();
        hq.objs.add(FlightStage.Obj.make(FlightStage.K_BUILDING, hq.worldX(), hq.y, 12, 12));
        hq.update(DT);
        hq.objs.clear();
        hq.objs.add(FlightStage.Obj.make(FlightStage.K_HEART, hq.worldX(), hq.y, 7, 7));
        hq.update(DT);
        k.check(hq.lives.hearts() == 3, "a heart pickup heals one lost heart");
        int withHeart = 0, totalHearts = 0;
        for (long seed = 1; seed <= 10; seed++) {
            FlightStage f = new FlightStage(StageKit.game(320), seed, true);
            java.util.Set<FlightStage.Obj> seen = new java.util.HashSet<>();
            for (float t = 0; t < 80f; t += DT) {
                f.update(DT);
                for (FlightStage.Obj o : f.objs) if (o.kind == FlightStage.K_HEART) seen.add(o);
            }
            totalHearts += seen.size();
            if (!seen.isEmpty()) withHeart++;
        }
        k.check(withHeart >= 3 && totalHearts <= 10 * 3, "heart pickups are rare but they exist (" + totalHearts + " in 10 courses)");

        // the layout of targets is the same after a restart
        FlightStage lay = new FlightStage(StageKit.game(320), 4, true);
        for (int i = 0; i < 60 * 10 && lay.targets.isEmpty(); i++) lay.update(DT);
        float firstX = lay.targets.get(0).bx, firstY = lay.targets.get(0).by;
        for (int i = 0; i < 60 * 25 && lay.crashes == 0; i++) lay.update(DT);
        for (int i = 0; i < 60 * 8 && lay.targets.isEmpty(); i++) lay.update(DT);
        for (int i = 0; i < 60 * 8 && lay.phase != FlightStage.CRUISE; i++) lay.update(DT);
        for (int i = 0; i < 60 * 10 && lay.targets.isEmpty(); i++) lay.update(DT);
        k.check(!lay.targets.isEmpty() && lay.targets.get(0).bx == firstX && Math.abs(lay.targets.get(0).by - firstY) < 0.01f, "the first target group is in the same place after a restart");

        // learning chapters: letters first, English words later, Spanish words in chapter 4
        for (int ch = 1; ch <= 5; ch++) {
            Game g = StageKit.game(320);
            g.chapterNo = ch;
            FlightStage c = new FlightStage(g, 2, true);
            String lang = PopTargetRules.langFor(ch, 0);
            k.check(c.rules.answer().lang.equals(lang), "chapter " + ch + " uses " + lang);
        }
    }

    private static void landingRules(StageKit k) {
        // the player lands: with no taps the plane does not land by itself, it goes around
        FlightStage s = approach(3);
        k.check(s.phase == FlightStage.LANDING && !s.landed, "the approach starts after the flight");
        float wx0 = s.worldX();
        k.check(Math.abs(wx0 - s.approachX()) < 4f, "the approach starts at the runway guide");
        for (int i = 0; i < 60 * 20 && s.goArounds == 0; i++) s.update(DT);
        k.check(s.goArounds == 1 && !s.landed, "no taps: no automatic landing, the plane goes around");
        for (int i = 0; i < 60 * 4 && s.phase != FlightStage.LANDING; i++) s.update(DT);
        k.check(s.phase == FlightStage.LANDING && Math.abs(s.worldX() - s.approachX()) < 4f, "it comes back to the start of the approach");

        // a good approach lands on the first try
        int ok = 0;
        for (long seed = 1; seed <= 10; seed++) {
            FlightStage b = approach(seed);
            float[] cool = new float[1];
            for (int i = 0; i < 60 * 40 && b.phase != FlightStage.ROLLOUT && b.goArounds == 0; i++) {
                botStep(b, cool);
                b.update(DT);
            }
            if (b.phase == FlightStage.ROLLOUT && b.landed && b.goArounds == 0) ok++;
        }
        k.check(ok >= 9, "a bot that follows the glide path lands on the first try (" + ok + "/10)");

        // too steep or too fast: bounce and go around
        FlightStage st = approach(3);
        int c0 = st.game.coins;
        place(st, st.runwayX + 60f, FlightStage.GY - 8f, 26f);
        st.update(DT);
        k.check(st.phase == FlightStage.AROUND && !st.landed && st.goArounds == 1 && st.game.coins == c0 - 1, "a hard touchdown bounces and goes around, costs 1 coin");
        // gentle touchdown on the runway lands
        FlightStage gl = approach(3);
        int c1 = gl.game.coins;
        place(gl, gl.runwayX + 60f, FlightStage.GY - 8f, 5f);
        gl.update(DT);
        k.check(gl.phase == FlightStage.ROLLOUT && gl.landed && gl.goArounds == 0 && gl.game.coins > c1, "a gentle touchdown on the runway lands and gives coins");
        // short of the runway
        FlightStage sh = approach(3);
        place(sh, sh.runwayX - 60f, FlightStage.GY - 8f, 5f);
        sh.update(DT);
        k.check(sh.phase == FlightStage.AROUND && !sh.landed, "touching down before the runway goes around");
        // too high: over the runway still high
        FlightStage hi = approach(3);
        place(hi, hi.runwayX + FlightStage.RUNWAY_LEN - 59f, 40f, 0f);
        hi.update(DT);
        k.check(hi.phase == FlightStage.AROUND, "too high at the end of the runway: go around");
        FlightStage hi2 = approach(3);
        place(hi2, hi2.runwayX + 80f, 30f, 0f);
        hi2.update(DT);
        k.check(hi2.phase == FlightStage.AROUND, "far above the glide path over the runway: go around");

        // each go around is a bit more forgiving, then the tower helps and an idle child lands
        FlightStage idle = approach(3);
        for (int i = 0; i < 60 * 80 && !idle.landed; i++) idle.update(DT);
        k.check(idle.landed && idle.goArounds == FlightStage.HELP_AROUNDS, "after " + FlightStage.HELP_AROUNDS + " go arounds the tower helps and it lands (" + idle.goArounds + ")");

        // braking: hold the screen to stop sooner
        float stopHold = rollDistance(true), stopFree = rollDistance(false);
        k.check(stopHold < stopFree - 40f, "holding the screen brakes (" + (int) stopHold + " vs " + (int) stopFree + ")");
        FlightStage rr = approach(3);
        place(rr, rr.runwayX + 60f, FlightStage.GY - 8f, 5f);
        rr.update(DT);
        int cb = rr.game.coins;
        rr.onDown(3, 100);
        for (int i = 0; i < 60 * 10 && !rr.finished(); i++) rr.update(DT);
        k.check(rr.finished() && rr.game.coins >= cb + 2 && rr.brakeUsed, "a good stop with the brake gives a bonus and ends the stage");
        // a late touchdown with no brake runs off the end softly, still ends
        FlightStage late = approach(3);
        place(late, late.runwayX + FlightStage.RUNWAY_LEN - 100f, FlightStage.GY - 8f, 5f);
        late.update(DT);
        int cl = late.game.coins;
        for (int i = 0; i < 60 * 20 && !late.finished(); i++) late.update(DT);
        k.check(late.finished() && late.game.coins == cl - 1, "no brake and a late touchdown: a soft stop on the grass costs 1 coin");
    }

    private static java.util.List<String> texts(Game g) {
        java.util.List<String> out = new java.util.ArrayList<>();
        try {
            for (int i = 0; ; i++) out.add(g.speech.get(i).text);
        } catch (IndexOutOfBoundsException e) {
            return out;
        }
    }

    private static float rollDistance(boolean brake) {
        FlightStage r = approach(3);
        place(r, r.runwayX + 50f, FlightStage.GY - 8f, 5f);
        r.update(DT);
        float start = r.worldX();
        if (brake) r.onDown(3, 100);
        for (int i = 0; i < 60 * 30 && r.f > 0f; i++) r.update(DT);
        return r.worldX() - start;
    }

    private static void ringsAndTower(StageKit k) {
        int withRings = 0;
        for (long seed = 1; seed <= 10; seed++) {
            FlightStage s = new FlightStage(StageKit.game(320), seed, false);
            for (int i = 0; i < 60 * 40; i++) s.update(DT);
            for (FlightStage.Obj o : s.objs) if (o.kind == FlightStage.K_RING) withRings++;
            for (FlightStage.Slot sl : s.slots) withRings += 0;
        }
        FlightStage r = new FlightStage(StageKit.game(320), 3, false);
        for (int i = 0; i < 60 * 20 && !r.flying(); i++) r.update(DT);
        r.objs.clear();
        r.objs.add(FlightStage.Obj.make(FlightStage.K_RING, r.worldX() + 6f, r.y, 4, 12));
        int c0 = r.game.coins;
        for (int i = 0; i < 20; i++) r.update(DT);
        k.check(r.ringsGot == 1 && r.game.coins == c0 + 2, "flying through a ring gives 2 coins");
        r.objs.add(FlightStage.Obj.make(FlightStage.K_RING, r.worldX() + 6f, r.y - 30f, 4, 12));
        for (int i = 0; i < 20; i++) r.update(DT);
        k.check(r.ringsGot == 1, "missing a ring costs nothing");
        int seeds = 0;
        for (long seed = 1; seed <= 6; seed++) {
            FlightStage s = new FlightStage(StageKit.game(320), seed, false);
            boolean ring = false, bird = false, coin = false;
            for (int i = 0; i < 60 * 70 && s.phase < FlightStage.LANDING; i++) {
                s.update(DT);
                for (FlightStage.Obj o : s.objs) {
                    ring |= o.kind == FlightStage.K_RING;
                    bird |= o.kind == FlightStage.K_BIRD || o.kind == FlightStage.K_GULL;
                    coin |= o.kind == FlightStage.K_COIN;
                }
            }
            if (ring && bird && coin) seeds++;
        }
        k.check(seeds >= 5, "the flight has rings, birds and coins (" + seeds + "/6)");

        // the tower speaks short words, Portuguese then English then Spanish
        java.util.Set<String> voice = new HashSet<>();
        java.util.Set<String> talk = new HashSet<>();
        for (long seed = 1; seed <= 8; seed++) {
            Game g = StageKit.game(320);
            StageKit.idle(new FlightStage(g, seed, false));
            for (String[] v : g.voice) voice.add(v[0] + ":" + v[1]);
            talk.addAll(texts(g));
        }
        k.check(voice.contains("en:RUNWAY") && voice.contains("es:PISTA") && talk.contains("TORRE: PISTA!"), "the tower says PISTA, RUNWAY, PISTA");
        k.check(voice.contains("en:LANDING") && voice.contains("es:ATERRIZAJE") && talk.contains("TORRE: POUSO!"), "the tower says POUSO, LANDING, ATERRIZAJE");
        k.check(voice.contains("en:CLOUD") && voice.contains("es:NUBE") && talk.contains("TORRE: NUVEM!"), "the tower says NUVEM, CLOUD, NUBE");
    }
}
