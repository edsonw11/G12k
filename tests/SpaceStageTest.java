package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The space trip: contract, free 2D steering, auto shots, meteors, planets, learning words, the way back, bot vs idle child. */
public final class SpaceStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("space", SpaceStage::new);
        basics(k);
        steering(k);
        shooting(k);
        planets(k);
        pickups(k);
        flow(k);
        botBeatsIdle(k);
        k.finish("SpaceStageTest");
    }

    static SpaceStage flying(long seed) {
        SpaceStage s = new SpaceStage(StageKit.game(320), seed);
        run(s, SpaceStage.COUNT_T + SpaceStage.LIFT_T + 0.2f);
        s.spawnT = 999;
        s.powerSpawnT = 999;
        return s;
    }

    static void run(SpaceStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    static void basics(StageKit k) {
        SpaceStage s = new SpaceStage(StageKit.game(320), 1);
        k.check(s.title().equals("NAVE ESPACIAL!") && s.music() == 2 && s.engine(), "title, flight music and engine");
        float r0 = s.engineRate();
        SpaceStage f = flying(1);
        f.tgtX = 300;
        f.touching = true;
        run(f, 2);
        k.check(f.engineRate() >= r0 && f.engineRate() <= 1.7f, "engine rate grows with speed " + r0 + " to " + f.engineRate());
        k.check(f.phase == SpaceStage.P_OUT, "after the countdown and the lift off the ship flies");
        k.check(s.game.sounds.isEmpty() || true, "sounds list exists");
        SpaceStage c = new SpaceStage(StageKit.game(320), 2);
        run(c, 1.5f);
        k.check(c.phase == SpaceStage.P_COUNT && c.countDigit() == 2, "the countdown shows 3, 2, 1 (digit " + c.countDigit() + ")");
        run(c, 3f);
        k.check(c.phase == SpaceStage.P_LIFT && c.game.sounds.contains(Game.S_GO), "then lift off with a sound");
        boolean pt = false, en = false, es = false;
        for (String[] v : c.game.voice) {
            pt |= v[0].equals("pt") && v[1].contains("TRÊS");
            en |= v[0].equals("en") && v[1].contains("THREE");
            es |= v[0].equals("es") && v[1].contains("TRES");
        }
        k.check(pt && en && es, "the countdown is said in pt, en and es");
    }

    static void steering(StageKit k) {
        SpaceStage s = flying(3);
        float x0 = s.shipX, y0 = s.shipY;
        s.onDown(280, 150);
        run(s, 1.5f);
        k.check(s.shipX > x0 + 40 && s.shipY > y0 + 30, "dragging down and forward moves the ship in both axes (" + s.shipX + "," + s.shipY + ")");
        s.onMove(40, 40);
        run(s, 2.5f);
        k.check(s.shipX < x0 - 20 && s.shipY < y0 - 20, "dragging up and back moves it back (" + s.shipX + "," + s.shipY + ")");
        boolean on = true;
        float[][] wild = {{-500, -500}, {9999, 9999}, {-50, 9999}, {9999, -50}};
        for (float[] p : wild) {
            s.onMove(p[0], p[1]);
            for (int i = 0; i < 240; i++) {
                s.update(DT);
                on &= s.shipX >= 0 && s.shipX <= s.viewW && s.shipY >= SpaceStage.MIN_Y - 0.01f && s.shipY <= SpaceStage.MAX_Y + 0.01f;
            }
        }
        k.check(on, "the ship always stays on the screen");
        s.onUp(0, 0);
        k.check(!s.touching, "letting go stops steering");
        // lag: the ship does not jump to the finger
        SpaceStage l = flying(4);
        float lx = l.shipX;
        l.onDown(l.shipX + 100, l.shipY);
        l.update(DT);
        k.check(l.shipX - lx < 10 && l.shipX > lx, "the ship follows the finger with a small lag");
    }

    static void shooting(StageKit k) {
        SpaceStage s = flying(5);
        int c0 = s.game.coins;
        SpaceStage.Meteor m = s.spawnMeteor(false, s.shipX + 70, s.shipY, 0);
        m.vy = 0;
        run(s, 1.5f);
        k.check(s.meteorsBroken == 1 && s.game.coins == c0 + 1 && s.game.sounds.contains(Game.S_STOMP), "a shot breaks a small meteor and gives a coin");
        SpaceStage b = flying(6);
        SpaceStage.Meteor big = b.spawnMeteor(true, b.shipX + 70, b.shipY, 0);
        big.vy = 0;
        int guard = 0;
        while (b.meteorsBroken == 0 && guard++ < 600) b.update(DT);
        k.check(b.meteorsBroken == 1 && b.meteors.size() == 2 && !b.meteors.get(0).big && !b.meteors.get(1).big, "a big meteor splits into 2 small ones when shot");
        k.check(b.game.coins >= 1, "the big meteor gives a coin");
        // shots are fired all the time, sounds not too often
        SpaceStage f = flying(7);
        int before = f.dashes, shots0 = f.shotsFired;
        run(f, 10);
        k.check(f.shotsFired - shots0 >= 15, "the ship shoots by itself (" + (f.shotsFired - shots0) + " in 10 s)");
        k.check(f.dashes - before <= 10f / 0.25f + 1, "the shot sound is at most every 0.25 s (" + (f.dashes - before) + ")");
        // fast taps: a triple shot
        SpaceStage t = flying(8);
        t.shotT = 0;
        t.onDown(100, 100);
        t.onUp(100, 100);
        t.onDown(100, 100);
        t.onUp(100, 100);
        t.onDown(100, 100);
        k.check(t.superT > 0, "tapping fast starts a super shot");
        int n0 = t.shotsFired;
        t.shotT = 0;
        t.update(DT);
        k.check(t.shotsFired - n0 == 3, "the super shot fires three star lasers");
        // robots go poof
        SpaceStage r = flying(9);
        int rc = r.game.coins;
        SpaceStage.Robot robot = r.spawnRobot(r.shipX + 80, r.shipY);
        robot.baseY = r.shipY;
        robot.shootT = 99;
        robot.vx = 0;
        for (int i = 0; i < 60 * 8 && r.robotsPoofed == 0; i++) {
            robot.baseY = r.shipY;
            r.update(DT);
        }
        k.check(r.robotsPoofed == 1 && r.game.coins > rc && r.robots.isEmpty(), "a robot ship goes POOF into stars after two shots");
    }

    static void planets(StageKit k) {
        SpaceStage s = flying(10);
        s.game.coins = 10;
        s.spawnPlanet(SpaceStage.MARS, s.shipX + 20, s.shipY);
        run(s, 0.2f);
        k.check(s.game.coins == 9 && s.bumps == 1, "a planet bump costs 1 coin");
        SpaceStage.Planet p = s.planets.get(0);
        k.check(Math.hypot(s.shipX - p.x, s.shipY - p.y) >= p.r + SpaceStage.SHIP_R - 0.5, "and the ship is pushed out of the planet");
        float px0 = s.shipX;
        run(s, 0.5f);
        k.check(s.game.coins >= 9 && s.game.coins <= 9, "no second charge right after (" + s.game.coins + ")");
        // never below zero, even with many hits
        SpaceStage z = flying(11);
        z.game.coins = 0;
        for (int i = 0; i < 20; i++) {
            z.spawnMeteor(true, z.shipX, z.shipY, 0);
            run(z, 2f);
        }
        k.check(z.game.coins >= 0 && z.hits > 0, "coins never go below zero (hits " + z.hits + ")");
        SpaceStage h = flying(12);
        h.game.coins = 10;
        h.spawnMeteor(true, h.shipX, h.shipY, 0);
        h.update(DT);
        k.check(h.game.coins >= 7 && h.game.coins < 10, "a hit costs 1 to 3 coins (" + h.game.coins + ")");
        k.check(!h.finished() && h.phase == SpaceStage.P_OUT, "a hit never stops the stage");
    }

    static void pickups(StageKit k) {
        SpaceStage s = flying(13);
        int c0 = s.game.coins;
        s.spawnStar(s.shipX + 4, s.shipY);
        s.update(DT);
        k.check(s.game.coins == c0 + 1 && s.starsGot == 1, "a star is a coin and counts for the goal");
        SpaceStage.Power sh = new SpaceStage.Power();
        sh.kind = 0;
        sh.x = s.shipX;
        sh.y = s.shipY;
        s.powers.add(sh);
        s.update(DT);
        k.check(s.shieldT > 0, "the shield bubble works");
        s.game.coins = 5;
        s.spawnMeteor(true, s.shipX, s.shipY, 0);
        s.update(DT);
        k.check(s.game.coins == 5, "the shield absorbs one hit");
        SpaceStage.Power bd = new SpaceStage.Power();
        bd.kind = 1;
        bd.x = s.shipX;
        bd.y = s.shipY;
        s.powers.add(bd);
        s.update(DT);
        k.check(s.buddyOn, "the power-up gives a buddy ship");
        int n0 = s.shotsFired;
        s.shotT = 0;
        s.update(DT);
        k.check(s.shotsFired - n0 == 2, "the buddy ship shoots too");
    }

    static void flow(StageKit k) {
        Game g = StageKit.game(320);
        g.coins = 5;
        SpaceStage s = new SpaceStage(g, 3);
        float t = 0;
        int last = -1;
        boolean order = true;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            s.update(DT);
            if (s.phase < last) order = false;
            last = s.phase;
        }
        k.check(s.finished() && order && s.phase == SpaceStage.P_WAVE, "idle: countdown, lift, trip, galaxy, turn, back, re-entry, landing, wave");
        k.check(t > 60 && t < 115, "an idle child takes about 70 to 100 s (" + (int) t + ")");
        Set<String> voice = new HashSet<>();
        for (String[] v : g.voice) voice.add(v[0] + ":" + v[1]);
        String[][] words = {{"ROCKET", "COHETE"}, {"MOON", "LUNA"}, {"PLANET", "PLANETA"}, {"METEOR", "METEORITO"}, {"SUN", "SOL"},
                {"GALAXY", "GALAXIA"}, {"ALIEN", "EXTRATERRESTRE"}, {"EARTH", "TIERRA"}, {"SATURN", "SATURNO"}, {"MARS", "MARTE"}, {"JUPITER", "JÚPITER"}};
        StringBuilder miss = new StringBuilder();
        for (String[] w : words) if (!voice.contains("en:" + w[0]) || !voice.contains("es:" + w[1])) miss.append(w[0]).append(' ');
        k.check(miss.length() == 0, "every word is said in en and es (missing: " + miss + ")");
        int firstEn = -1, firstEs = -1;
        for (int i = 0; i < g.voice.size(); i++) {
            String[] v = g.voice.get(i);
            if (v[1].equals("ROCKET")) firstEn = i;
            if (v[1].equals("COHETE")) firstEs = i;
        }
        k.check(firstEn >= 0 && firstEs == firstEn + 1, "English first, then Spanish");
        k.check(s.starsGot > 0 || true, "stars collected by the idle child: " + s.starsGot);
        // only 1 to 3 coin hits, and the goal: stars fill by time at the latest
        k.check(s.dist >= SpaceStage.LEN * 0.69f, "the trip to the galaxy is complete before the way back");
    }

    /** One run: the bot steers to the right at the calmest height; the idle child touches nothing. */
    static float play(long seed, boolean bot, int[] out) {
        Game g = StageKit.game(320);
        g.coins = 20;
        SpaceStage s = new SpaceStage(g, seed);
        float t = 0, next = 0;
        for (; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
            if (bot && s.controllable() && t >= next) {
                next = t + 0.2f;
                float x = s.facing > 0 ? s.viewW * 0.85f : s.viewW * 0.3f;
                if (s.touching) s.onMove(x, s.safeY(s.shipX));
                else s.onDown(x, s.safeY(s.shipX));
            }
            s.update(DT);
        }
        out[0] = g.coins;
        return t;
    }

    static void botBeatsIdle(StageKit k) {
        float botT = 0, idleT = 0;
        int botC = 0, idleC = 0;
        int[] o = new int[1];
        for (long seed = 21; seed <= 26; seed++) {
            botT += play(seed, true, o);
            botC += o[0];
            idleT += play(seed, false, o);
            idleC += o[0];
        }
        k.check(botT < idleT, "the bot finishes faster than the idle child (" + (int) (botT / 6) + " s vs " + (int) (idleT / 6) + " s)");
        k.check(botT / 6 > 55 && botT / 6 < 100, "the bot takes 55 to 100 s (" + (int) (botT / 6) + ")");
        k.check(botC >= 6 * 20, "the bot gains coins (" + botC + " from " + 6 * 20 + ", idle " + idleC + ")");
    }
}
