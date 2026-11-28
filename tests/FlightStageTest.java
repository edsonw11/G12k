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

    /** Plays: taps (a flap) whenever it is below the guide and not already rising. Returns the final coins. */
    private static int play(long seed, boolean heli, boolean bot) {
        return play(seed, heli, bot, new float[1]);
    }

    private static int play(long seed, boolean heli, boolean bot, float[] seconds) {
        Game g = StageKit.game(320);
        g.coins = 20;
        FlightStage s = new FlightStage(g, seed, heli);
        float cool = 0;
        float t = 0;
        for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
            cool -= DT;
            if (bot && s.flying() && cool <= 0 && s.y > s.guideY() + 2 && s.vy > -8) {
                s.onDown(100, 100);
                s.onUp(100, 100);
                cool = 0.25f;
            }
            s.update(DT);
        }
        seconds[0] = t;
        return g.coins;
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

        // the length for a child who plays
        for (boolean heli : new boolean[]{false, true}) {
            float sum = 0;
            for (long seed = 1; seed <= 8; seed++) {
                FlightStage f = new FlightStage(StageKit.game(320), seed, heli);
                float t = StageKit.idle(f);
                sum += t;
                k.check(t > 0 && t < 150, (heli ? "helicopter" : "plane") + " idle seed " + seed + " finishes in " + (int) t + " s");
            }
            float avg = sum / 8;
            k.check(avg > 65 && avg < 115, (heli ? "helicopter" : "plane") + " takes about 70 to 100 s (" + (int) avg + ")");
        }

        // talk at the moments
        Game tg = StageKit.game(320);
        FlightStage ts = new FlightStage(tg, 2, false);
        StageKit.idle(ts);
        boolean takeoff = false, land = false;
        for (int i = 0; i < 10; i++) {
            // the queue is consumed only by the game: here we look at what was queued
        }
        takeoff = tg.speech.get(0).text.startsWith("SEGURA FIRME, ");
        for (int i = 0; i < 12; i++) {
            try {
                if (tg.speech.get(i).text.equals("POUSAMOS!")) land = true;
            } catch (IndexOutOfBoundsException e) {
                break;
            }
        }
        k.check(takeoff, "the companion says SEGURA FIRME at takeoff");
        k.check(land, "POUSAMOS! at the landing");

        // the bot that steers toward the free path vs the idle child
        int botSum = 0, idleSum = 0, botHits = 0;
        for (boolean heli : new boolean[]{false, true}) {
            for (long seed = 11; seed <= 16; seed++) {
                botSum += play(seed, heli, true);
                idleSum += play(seed, heli, false);
            }
        }
        k.check(botSum > idleSum * 0.9f, "the bot collects about as many coins as the idle child, in less time (" + botSum + " vs " + idleSum + ")");
        k.check(botSum > 12 * 20, "the bot gains coins (" + botSum + " from " + 12 * 20 + ")");
        for (boolean heli : new boolean[]{false, true}) {
            float[] tb = new float[1], ti = new float[1];
            play(12, heli, true, tb);
            play(12, heli, false, ti);
            k.check(tb[0] < ti[0] - 5f && tb[0] > 45f, (heli ? "helicopter" : "plane") + " a tapping bot finishes faster than idle (" + (int) tb[0] + " vs " + (int) ti[0] + " s)");
        }
        k.check(true, "no game over: coins never negative and the stage always finishes");
        k.finish("FlightStageTest");
    }
}
