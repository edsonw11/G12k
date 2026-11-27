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

    /** Bot: dodges the obstacles of the next stretch and prefers the lane with coins. Returns {seconds, coins, hits}. */
    private static float[] play(int kind, long seed, boolean bot) {
        BoatStage s = make(kind, seed, 20);
        float t = 0;
        boolean down = false;
        for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
            if (bot) {
                int target = pick(s);
                if (target != s.lane) {
                    if (!down) {
                        s.onDown(1, target < s.lane ? 30 : 160);
                        down = true;
                    }
                } else if (down) {
                    s.onUp(1, 100);
                    down = false;
                }
            }
            s.update(DT);
        }
        return new float[]{s.finished() ? t : -1, s.game.coins, s.hits};
    }

    private static int pick(BoatStage s) {
        float wx = s.worldX();
        int best = s.lane;
        float bestScore = -1e9f;
        for (int l = 0; l < 3; l++) {
            float score = -Math.abs(l - s.lane) * 2f;
            for (BoatStage.Obj o : s.objs) {
                if (o.lane != l || o.taken || o.friend() || o.kind == BoatStage.K_WAVE) continue;
                float d = o.x - wx;
                if (d < -20 || d > 95) continue;
                if (o.solid()) score -= 100;
                else score += 3;
            }
            if (score > bestScore) {
                bestScore = score;
                best = l;
            }
        }
        return best;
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

            // lanes
            k.check(s.lane == 1, names[kind] + " starts in the middle lane");
            s.onDown(100, 30);
            s.onUp(100, 30);
            k.check(s.lane == 0, names[kind] + " top half goes up a lane");
            s.onDown(100, 30);
            s.onUp(100, 30);
            k.check(s.lane == 0, names[kind] + " cannot go above the top lane");
            run(s, 1f);
            k.check(Math.abs(s.by - BoatStage.LANE_Y[0]) < 0.5f, names[kind] + " glides to the lane");
            s.onDown(100, 160);
            run(s, 1.3f);
            k.check(s.lane == 2, names[kind] + " holding the bottom half keeps going down to the last lane");
            s.onUp(100, 160);
            s.onDown(100, 100);
            s.onMove(100, 140);
            s.onMove(100, 40);
            s.onUp(100, 40);
            k.check(s.lane == 0, names[kind] + " dragging up reaches the top lane");

            // hits cost coins, never below zero
            BoatStage h = make(kind, 4, 10);
            h.objs.clear();
            BoatStage.Obj rock = h.make(BoatStage.K_ROCK, h.lane, h.worldX());
            rock.variant = 1;
            h.objs.add(rock);
            h.update(DT);
            k.check(h.game.coins == 7 && h.hits == 1 && h.wobble > 0, names[kind] + " a crab rock costs 3 coins and wobbles");
            h.update(DT);
            k.check(h.game.coins == 7 && !h.finished(), names[kind] + " the same hit is not charged twice");
            BoatStage z = make(kind, 4, 0);
            z.objs.clear();
            z.objs.add(z.make(BoatStage.K_BUOY, z.lane, z.worldX()));
            z.update(DT);
            k.check(z.game.coins == 0 && z.hits == 1 && !z.finished(), names[kind] + " a hit with no coins never goes below 0");

            // chest and coin
            BoatStage ch = make(kind, 4, 5);
            ch.objs.clear();
            ch.objs.add(ch.make(BoatStage.K_CHEST, ch.lane, ch.worldX()));
            ch.update(DT);
            k.check(ch.game.coins == 8 && ch.chests == 1, names[kind] + " a chest gives 3 coins");
            ch.objs.add(ch.make(BoatStage.K_BOTTLE, ch.lane, ch.worldX()));
            ch.update(DT);
            k.check(ch.game.coins == 10 && ch.bottles == 1, names[kind] + " a bottle with a message gives a star (2 coins)");

            // a big wave makes it jump over an obstacle
            BoatStage j = make(kind, 4, 10);
            j.objs.clear();
            BoatStage.Obj w = j.make(BoatStage.K_WAVE, 1, j.worldX() - 2);
            j.objs.add(w);
            j.update(DT);
            k.check(j.airborne(), names[kind] + " a big wave makes the boat jump");
            j.objs.add(j.make(BoatStage.K_LOG, j.lane, j.worldX() + 8));
            run(j, 0.4f);
            k.check(j.hits == 0 && j.game.coins == 10, names[kind] + " flying over a log costs nothing");

            // a dolphin tap
            BoatStage d = make(kind, 4, 5);
            d.objs.clear();
            BoatStage.Obj dol = new BoatStage.Obj();
            dol.kind = BoatStage.K_DOLPHIN;
            dol.x = d.dist + 150;
            dol.y = BoatStage.HORIZON + 24;
            d.objs.add(dol);
            int lane0 = d.lane;
            d.onDown(150, d.friendY(dol));
            k.check(d.friendsTapped == 1 && d.lane == lane0 && !d.touching, names[kind] + " tapping a dolphin sparkles and does not steer");
            k.check(d.game.sounds.contains(Game.S_BOING), names[kind] + " the dolphin boings");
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
