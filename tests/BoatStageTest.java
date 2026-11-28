package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** Rules of the boat trip: boats, lanes, hits, chests, friends, the statue and a bot that beats the idle child. */
public final class BoatStageTest {
    private static final float DT = StageKit.DT;

    private static BoatStage make(int kind, long seed, int coins) {
        Game g = StageKit.game(320);
        g.coins = coins;
        return new BoatStage(g, seed, kind);
    }

    private static void run(BoatStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    private static boolean said(Game g, String text) {
        for (String[] v : g.voice) if (v[1].equals(text)) return true;
        return false;
    }

    /** Bot: taps (a jump) when a solid obstacle is about to reach the boat. Returns {seconds, coins, hits}. */
    private static float[] play(int kind, long seed, boolean bot) {
        BoatStage s = make(kind, seed, 20);
        float t = 0, cool = 0;
        for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
            cool -= DT;
            if (bot && cool <= 0 && s.height < 2f && ahead(s)) {
                s.onDown(1, 100);
                s.onUp(1, 100);
                cool = 0.5f;
            }
            s.update(DT);
        }
        return new float[]{s.finished() ? t : -1, s.game.coins, s.hits};
    }

    private static boolean ahead(BoatStage s) {
        float wx = s.worldX();
        for (BoatStage.Obj o : s.objs) {
            if (o.taken || !o.solid()) continue;
            float c = o.x - wx;
            if (c > 0 && c < s.speedNow * 0.62f) return true;
        }
        return false;
    }

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("boat", BoatStage::new);
        String[] names = {"speedboat", "sailboat", "ferry"};
        for (int kind = 0; kind < 3; kind++) {
            final int kk = kind;
            k.contract(names[kind], (g, sd) -> new BoatStage(g, sd, kk));
            BoatStage s = make(kind, 4, 20);
            k.check(s.title().equals(BoatStage.TITLES[kind]) && s.music() == 1, names[kind] + " title and music");
            k.check(s.engine() == (kind != BoatStage.SAILBOAT), names[kind] + " engine only for speedboat and ferry");

            // floats on the surface when idle
            k.check(s.height == 0 && s.vh == 0, names[kind] + " floats on the water when idle");
            run(s, 1f);
            k.check(s.height == 0, names[kind] + " stays on the surface with no taps");

            // a tap jumps, gravity lowers, the fall is capped
            s.onDown(100, 100);
            s.onUp(100, 100);
            k.check(s.vh > 50 && s.flaps == 1, names[kind] + " a tap flaps up (" + s.vh + ")");
            float top = 0, fall = 0;
            boolean up = false;
            for (float t = 0; t < 4 && !(s.height == 0 && up); t += DT) {
                s.update(DT);
                top = Math.max(top, s.height);
                fall = Math.min(fall, s.vh);
                if (s.height > 5) up = true;
            }
            k.check(top > 25 && top < 50, names[kind] + " the jump goes up and gravity brings it back (" + top + ")");
            k.check(s.height == 0 && fall >= -BoatStage.FALL_MAX - 0.01f, names[kind] + " lands on the water, fall speed capped (" + fall + ")");

            // tapping in the air goes higher; the sky ceiling only bumps (1 coin)
            BoatStage up2 = make(kind, 4, 20);
            float c0 = 0;
            for (float t = 0; t < 6; t += DT) {
                if (((int) (t * 60)) % 15 == 0) up2.onDown(1, 100);
                up2.update(DT);
            }
            k.check(up2.height <= BoatStage.CEIL_H + 0.01f && up2.bumps >= 1 && !up2.finished(), names[kind] + " the ceiling bumps (" + up2.bumps + ")");
            k.check(up2.game.coins >= 20 - up2.bumps - up2.hits * 3 && up2.game.coins >= 0, names[kind] + " a bump costs 1 coin");

            // chest and coin
            BoatStage ch = make(kind, 4, 5);
            ch.objs.clear();
            ch.objs.add(ch.make(BoatStage.K_CHEST, ch.lane, ch.worldX()));
            ch.update(DT);
            k.check(ch.game.coins == 8 && ch.chests == 1, names[kind] + " a chest gives 3 coins");
            ch.objs.add(ch.make(BoatStage.K_BOTTLE, ch.lane, ch.worldX()));
            ch.update(DT);
            k.check(ch.game.coins == 10 && ch.bottles == 1, names[kind] + " a bottle with a message gives a star (2 coins)");

            // jumping over a log costs nothing, not jumping costs a coin
            BoatStage j = make(kind, 4, 10);
            j.objs.clear();
            j.objs.add(j.make(BoatStage.K_LOG, 1, j.worldX() + 40));
            j.onDown(1, 100);
            j.onUp(1, 100);
            run(j, 1.0f);
            k.check(j.hits == 0 && j.game.coins == 10 && j.nearMisses >= 1, names[kind] + " jumping over a log costs nothing");
            BoatStage nj = make(kind, 4, 10);
            nj.objs.clear();
            nj.objs.add(nj.make(BoatStage.K_LOG, 1, nj.worldX() + 40));
            run(nj, 1.0f);
            k.check(nj.hits == 1 && nj.game.coins == 9 && !nj.finished(), names[kind] + " a log in the way bumps and costs a coin");

            // a coin in the air needs a jump
            BoatStage ca = make(kind, 4, 10);
            ca.objs.clear();
            BoatStage.Obj air = ca.make(BoatStage.K_COIN, 1, ca.worldX() + 30);
            air.y = BoatStage.SURF - 30f;
            ca.objs.add(air);
            run(ca, 1f);
            k.check(ca.game.coins == 10, names[kind] + " a coin high in the air is not taken from the water");
            ca.onDown(1, 100);
            ca.onUp(1, 100);
            ca.objs.add(ca.make(BoatStage.K_COIN, 1, ca.worldX() + 1));
            ca.objs.get(ca.objs.size() - 1).y = ca.boatY();
            run(ca, 0.2f);
            k.check(ca.game.coins > 10, names[kind] + " a jump catches a coin in the air");

            // a leaping dolphin is caught with a jump
            BoatStage d = make(kind, 4, 5);
            d.objs.clear();
            BoatStage.Obj dol = new BoatStage.Obj();
            dol.kind = BoatStage.K_DOLPHIN;
            dol.x = d.worldX();
            dol.y = 128;
            dol.ph = (float) (Math.PI / 2 / 2.6f);        // at the top of the leap
            d.objs.add(dol);
            d.onDown(1, 100);
            d.onUp(1, 100);
            run(d, 0.3f);
            k.check(d.friendsTapped == 1 && d.game.coins == 7, names[kind] + " a jump catches the leaping dolphin (+2)");
            k.check(d.game.sounds.contains(Game.S_BOING), names[kind] + " the dolphin boings");

            // the auto pilot hops over obstacles after 4 s without taps and the trip is never over
            BoatStage ap = make(kind, 4, 10);
            ap.objs.clear();
            run(ap, BoatStage.AUTO_AFTER + 0.5f);
            ap.objs.add(ap.make(BoatStage.K_LOG, 1, ap.worldX() + 40));
            int f0 = ap.flaps;
            run(ap, 1.2f);
            k.check(ap.auto && ap.flaps > f0 && ap.hits == 0, names[kind] + " the auto pilot hops over the log after 4 s");
        }

        // variety: all three boats show up for different seeds, and the scenery changes
        Set<Integer> boats = new HashSet<>();
        Set<Float> firstSlots = new HashSet<>();
        for (long sd = 1; sd <= 30; sd++) {
            BoatStage s = new BoatStage(StageKit.game(320), sd);
            boats.add(s.boat);
            firstSlots.add(s.landmarks.get(0).x);
        }
        k.check(boats.size() == 3, "the seed picks speedboat, sailboat and ferry");
        k.check(firstSlots.size() > 5, "the scenery positions change with the seed");

        // difficulty grows: more obstacles per distance late than early
        BoatStage g = make(BoatStage.SPEEDBOAT, 9, 20);
        run(g, 38f);
        BoatStage g2 = make(BoatStage.SPEEDBOAT, 9, 20);
        g2.dist = g2.length * 0.8f;
        g2.update(DT);
        k.check(g2.difficulty() > g.difficulty(), "the sea gets harder along the way");

        // the statue shows near the end, with its words
        for (int kind = 0; kind < 3; kind++) {
            BoatStage s = make(kind, 11, 20);
            float pAt = -1;
            boolean earlyShown = false;
            for (float t = 0; t < Stage.MAX_IDLE && !s.finished(); t += DT) {
                s.update(DT);
                if (s.statueShown && pAt < 0) pAt = s.progress();
                if (s.statueShown && s.progress() < 0.8f) earlyShown = true;
            }
            k.check(pAt >= 0.8f && !earlyShown && s.finished(), names[kind] + " the statue appears near the end (progress " + pAt + ")");
            k.check(said(s.game, "THE STATUE OF LIBERTY") && said(s.game, "LA ESTATUA DE LA LIBERTAD"), names[kind] + " says the statue in English and Spanish");
        }

        // vocabulary
        BoatStage v = make(BoatStage.SAILBOAT, 12, 20);
        run(v, 90f);
        k.check(said(v.game, "BOAT") || said(v.game, "BARCO") || said(v.game, "VELERO"), "says boat");
        k.check(said(v.game, "SEA") && said(v.game, "MAR"), "says sea in English and Spanish");
        k.check(said(v.game, "DOLPHIN") && said(v.game, "DELFÍN"), "says dolphin in English and Spanish");
        k.check(said(v.game, "ISLAND") || said(v.game, "LIGHTHOUSE"), "says island or lighthouse");

        // idle vs bot
        for (int kind = 0; kind < 3; kind++) {
            float[] idle = play(kind, 5, false);
            float[] bot = play(kind, 5, true);
            System.out.println(names[kind] + " idle " + (int) idle[0] + " s coins " + (int) idle[1] + " hits " + (int) idle[2]
                    + " | bot " + (int) bot[0] + " s coins " + (int) bot[1] + " hits " + (int) bot[2]);
            k.check(bot[0] > 0 && bot[0] < idle[0], names[kind] + " the bot finishes faster than idle");
            k.check(bot[2] < idle[2] || idle[2] == 0, names[kind] + " the bot gets fewer hits than idle");
            k.check(bot[0] >= 55 && bot[0] <= 100, names[kind] + " the bot trip lasts 55 to 100 s (" + (int) bot[0] + ")");
            k.check(idle[0] > 0 && idle[0] < Stage.MAX_IDLE, names[kind] + " idle still finishes (" + (int) idle[0] + " s)");
        }
        k.finish("BoatStageTest");
    }
}
