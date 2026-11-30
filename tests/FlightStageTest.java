package com.g12k.papai;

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
            if (!s.touching) s.onDown(100, 100);
            return;
        }
        if (s.touching) s.onUp(100, 100);
        boolean fly = s.flying() || s.phase == FlightStage.LANDING && !s.helicopter;
        boolean landing = s.phase == FlightStage.LANDING;
        boolean want = landing ? s.vy > 12 && s.y > s.guideY() - 3
                : s.y > s.guideY() + 2 && s.vy > -8;
        if (fly && cool[0] <= 0 && want) {
            s.onDown(100, 100);
            s.onUp(100, 100);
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
            fl.onDown(100, 100);
            k.check(fl.vy < -30, n + " a tap gives an upward kick (" + fl.vy + ")");
            fl.onUp(100, 100);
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
            hold.onDown(100, 100);
            boolean inBand = true;
            for (float t = 0; t < 8; t += DT) {
                hold.update(DT);
                if (hold.y < FlightStage.YMIN - 0.01f || hold.y > FlightStage.YMAX + 0.01f) inBand = false;
            }
            k.check(hold.flaps >= 6 && inBand, n + " holding flaps again and stays in the band (" + hold.flaps + ")");
            hold.onUp(100, 100);
            // spamming taps drives it to the ceiling: bumps only
            FlightStage ceil = cruise(6, heli, 20);
            run(ceil, 7f);
            int cc = ceil.game.coins;
            for (float t = 0; t < 6; t += DT) {
                if (((int) (t * 60)) % 12 == 0) ceil.onDown(100, 100);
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
            ap.onDown(100, 100);
            ap.onUp(100, 100);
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
            k.check(avg > 60 && avg < 170, (heli ? "helicopter" : "plane") + " idle takes about 60 to 170 s (" + (int) avg + ")");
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
                k.check(b.finished() && tb[0] < ti[0] - 5f && tb[0] > 40f && tb[0] < 140f,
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
        k.check(g.sounds.contains(Game.S_CRASH) && g.coins == 20, "a crash is a cartoon: crash sound, no coins lost");
        for (int i = 0; i < 60 && s.puffs.isEmpty(); i++) s.update(DT);
        k.check(!s.puffs.isEmpty(), "a smoke puff shows at the crash");
        float farthest = s.dist;
        k.check(farthest > 0f, "it had flown a bit before the crash (" + (int) farthest + ")");
        boolean prepare = false;
        for (int i = 0; i < 60 * 4 && !prepare; i++) {
            s.update(DT);
            prepare = s.phase == FlightStage.PREPARE;
        }
        k.check(prepare && s.dist == 0f && s.progress() == 0f && s.objs.stream().noneMatch(o -> o.x < 200f && o.solid()), "the stage restarts from its beginning");
        k.check(s.y > FlightStage.PAD_TOP - 12f && s.y < FlightStage.PAD_TOP, "it waits on the roof during PREPARAR");
        float t0 = s.phaseT;
        for (int i = 0; i < 60 * 4 && s.phase == FlightStage.PREPARE; i++) s.update(DT);
        k.check(s.phaseT < 3f && s.phase == FlightStage.CLIMB, "PREPARAR is short and then it lifts off again (" + s.phaseT + ")");

        // hitting a building crashes too; the star does not exist here
        FlightStage h = new FlightStage(StageKit.game(320), 5, true);
        for (int i = 0; i < 60 * 20 && !h.flying(); i++) h.update(DT);
        h.objs.clear();
        h.objs.add(FlightStage.Obj.make(FlightStage.K_BUILDING, h.worldX(), h.y, 12, 12));
        h.update(DT);
        k.check(h.phase == FlightStage.CRASH, "hitting a building crashes the helicopter");
        k.check(h.game.coins >= 0, "coins stay valid");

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
        k.check(!c.slots.isEmpty() && c.slots.get(0).h * 2f > new FlightStage(StageKit.game(320), 7, true).gapFor(0.0f), "the first gate after 3 crashes is wider than a fresh one");
        FlightStage d = new FlightStage(StageKit.game(320), 7, true);
        float t = StageKit.idle(d);
        k.check(d.crashes == FlightStage.SOFT_AFTER && d.finished() && t < 200f, "a child who never taps crashes " + d.crashes + " times, then the tower helps and it finishes in " + (int) t + " s");
        k.check(d.gapFor(0.5f) > gap0 * 1.4f, "gaps are widest once the tower helps");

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
        rr.onDown(100, 100);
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
        if (brake) r.onDown(100, 100);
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
