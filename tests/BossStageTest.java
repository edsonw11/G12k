package com.g12k.papai;

/** The final boss: tap throws and always hits, hold walks, three phases, few slow announced attacks, no game over, idle and bot wins. */
public final class BossStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("boss", BossStage::new);

        // a tap throws a fruit that always hits him, wherever he is
        for (int w : new int[]{240, 420}) {
            for (float tapX : new float[]{10, w / 2f, w - 10}) {
                BossStage s = fight(w, 1);
                int hp = s.phaseHp, ammo = s.ammo;
                tap(s, tapX, 100);
                run(s, 1f);
                k.check(s.ammo <= ammo && s.playerThrows == 1, "boss: a tap at x " + (int) tapX + " throws one fruit (w" + w + ")");
                k.check(s.phaseHp == hp - 1, "boss: the fruit hits and lowers his health (w" + w + ", " + hp + " -> " + s.phaseHp + ")");
            }
        }
        {
            BossStage s = fight(320, 2);
            s.attacksOn = false;
            s.ammo = 0;
            int hp = s.phaseHp;
            tap(s, 160, 100);
            run(s, 1f);
            k.check(s.phaseHp == hp && s.playerThrows == 0, "boss: no fruit ready, no throw");
            s.ammo = 0;
            s.recharge = 0;
            run(s, BossStage.RECHARGE + 0.2f);
            k.check(s.ammo == 1, "boss: a fruit comes back every " + BossStage.RECHARGE + " s");
            run(s, 20f);
            k.check(s.ammo == BossStage.MAX_AMMO, "boss: the fruits stop at " + BossStage.MAX_AMMO);
        }

        // the villain laughs now and then, never while he is being defeated
        {
            BossStage s = fight(320, 11);
            int lateLaughs = 0, soundLaughs = 0;
            for (float t = 0; t < 40f && s.state != BossStage.ST_DEFEAT; t += DT) {
                s.game.sounds.clear();
                s.update(DT);
                if (s.game.sounds.contains(Game.S_LAUGH)) soundLaughs++;
            }
            k.check(s.laughCount >= 3 && soundLaughs >= 3, "boss: he laughs at least 3 times in a fight (" + s.laughCount + ")");
            s.attacksOn = false;
            s.startDefeatForTest();
            int before = s.laughCount;
            s.laughTimer = 0;
            s.sinceLaugh = 99;
            for (float t = 0; t < 6f; t += DT) {
                s.game.sounds.clear();
                s.update(DT);
                if (s.game.sounds.contains(Game.S_LAUGH)) lateLaughs++;
            }
            s.villainLaugh();
            k.check(lateLaughs == 0 && s.laughCount == before, "boss: he never laughs while being defeated");
        }

        // controls: hold a half to walk, tap a side to step
        for (int w : new int[]{240, 420}) {
            BossStage s = fight(w, 6);
            s.attacksOn = false;
            float x0 = s.px;
            s.onDown(5, 100);
            run(s, 0.6f);
            k.check(s.px < x0 - 25, "boss: holding the left half walks left (w" + w + ")");
            run(s, 6f);
            s.onUp(5, 100);
            k.check(s.px >= s.halfW() && s.holdDir == 0 && s.playerThrows == 0, "boss: stops at the left edge, a hold does not throw");
            s.onDown(w - 5, 100);
            run(s, 9f);
            s.onUp(w - 5, 100);
            k.check(s.px <= w - s.halfW() && s.px > w * 0.8f, "boss: holding the right half walks right and stops inside (" + (int) s.px + ")");
            s.px = w / 2f;
            float before = s.px;
            tap(s, 5, 100);
            run(s, 0.5f);
            k.check(s.px < before - 15 && s.playerThrows == 1, "boss: tapping the left side steps left and throws");
            before = s.px;
            tap(s, w - 5, 100);
            run(s, 0.5f);
            k.check(s.px > before + 15, "boss: tapping the right side steps right");
        }

        // the three phases happen in order, the attacks are few, slow and announced, the defeat ends with finish()
        float idleWorst = 0, idleSum = 0;
        int idleHits = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Game g = StageKit.game(320);
            g.coins = 30;
            BossStage s = new BossStage(g, seed);
            String states = "";
            int last = -1;
            float t = 0;
            for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
                s.update(DT);
                if (s.state != last) {
                    last = s.state;
                    states += last;
                }
                if (s.activeCount() > 2) s.maxActiveSeen = 99;
            }
            k.check(s.finished(), "boss: the idle child still wins (seed " + seed + ", " + (int) t + " s, " + s.hits + " hits)");
            k.check(t < Stage.MAX_IDLE, "boss: idle win in under 240 s (" + (int) t + " s)");
            k.check(s.phaseLog.toString().equals("012"), "boss: the three phases come in order (" + s.phaseLog + ")");
            k.check(states.equals("0121213"), "boss: intro, fight, taunt, fight, taunt, fight, defeat (" + states + ")");
            k.check(s.kindsSeen == (1 << BossStage.KINDS) - 1, "boss: balls, gears and dives all happen");
            k.check(s.minWarn >= BossStage.MIN_WARN, "boss: every attack has a warning of at least " + BossStage.MIN_WARN + " s (" + s.minWarn + ")");
            k.check(s.maxActiveSeen <= 2, "boss: never more than 2 things in the air (" + s.maxActiveSeen + ")");
            k.check(s.helperThrows >= BossStage.TOTAL_HP / 2, "boss: the companion throws by itself (" + s.helperThrows + ")");
            k.check(s.sputter && s.popped && s.umbrella && s.lockBroken && s.ended, "boss: defeat scene: sputter, puff, umbrella, gate opens");
            k.check(s.time - s.defeatStart >= BossStage.DEFEAT_END - 0.1f, "boss: finish() comes at the end of the defeat scene");
            k.check(g.coins >= 0, "boss: coins never below zero");
            idleWorst = Math.max(idleWorst, t);
            idleSum += t;
            idleHits += s.hits;
        }

        // a hit costs 1 coin and gives a blink with no second hit; standing outside the ring is safe
        {
            BossStage s = fight(320, 3);
            s.attacksOn = false;
            s.game.coins = 10;
            s.place(BossStage.BALL, s.px, 0.3f);
            run(s, 0.5f);
            k.check(s.game.coins == 9 && s.hits == 1, "boss: standing in the ring costs 1 coin (" + s.game.coins + ")");
            k.check(s.blink > 1f && s.wobble > 0, "boss: a hit gives a wobble and a blink");
            s.place(BossStage.GEARS, s.px, 0.3f);
            run(s, 0.6f);
            k.check(s.game.coins == 9 && s.hits == 1, "boss: no second hit while blinking");
            run(s, 1.5f);
            s.place(BossStage.GEARS, s.px, 0.3f);
            run(s, 0.6f);
            k.check(s.game.coins == 8 && s.hits == 2, "boss: after the blink a hit counts again");
            s.game.coins = 0;
            run(s, 2f);
            s.place(BossStage.BALL, s.px, 0.3f);
            run(s, 0.6f);
            k.check(s.game.coins == 0, "boss: a hit never takes coins below zero");
            run(s, 2f);
            int h = s.hits;
            s.place(BossStage.BALL, s.px + s.impactRadius() + 10, 0.3f);
            run(s, 0.6f);
            k.check(s.hits == h, "boss: a ball landing outside the ring is harmless");
            k.check(s.state == BossStage.ST_FIGHT && !s.finished(), "boss: a hit never ends or restarts the fight");
        }

        // the lazy child is not hit: he aims beside the pair
        {
            BossStage s = fight(320, 8);
            s.idleT = BossStage.IDLE_MERCY + 1;
            s.attackT = 0;
            run(s, 0.05f);
            boolean aside = false;
            for (BossStage.Attack a : s.attacks) aside |= Math.abs(a.tx - s.px) > s.impactRadius();
            k.check(aside, "boss: when the child does nothing his attacks land beside the pair");
        }

        // the phases change clearly
        {
            BossStage s = fight(320, 5);
            float sp0 = s.bossSpeed();
            int k0 = s.pickKind();
            s.phase = 1;
            int k1 = s.pickKind();
            s.phase = 2;
            k.check(s.bossSpeed() > sp0 && s.bossAngry(), "boss: phase 3 is faster and angry");
            k.check(k0 == BossStage.BALL && k1 == BossStage.GEARS && s.pickKind() == BossStage.DIVE, "boss: a different attack in each phase");
            s.hits = 8;
            k.check(s.ease() > 0 && s.warnFor(BossStage.BALL) > 1.0f, "boss: many hits make the fight gentler (ease " + s.ease() + ")");
        }

        // a dive: the ring shows the spot, standing there at the landing costs a coin, walking away does not
        for (int mode = 0; mode < 2; mode++) {
            BossStage s = fight(320, 4);
            s.attacksOn = false;
            s.phase = 2;
            s.px = 160;
            s.spawn(BossStage.DIVE);
            for (float t = 0; t < 4f; t += DT) {
                if (mode == 1 && t == 0) s.onDown(5, 100);
                if (mode == 1 && t > 1.0f) s.onUp(5, 100);
                s.update(DT);
            }
            k.check(mode == 0 ? s.hits == 1 : s.hits == 0, "boss: a dive " + (mode == 0 ? "hits the pair standing in the ring" : "misses the pair that walked away"));
        }

        // a skilled bot (taps all the time, dodges the rings) wins clearly faster
        float botSum = 0;
        int botHits = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Game g = StageKit.game(320);
            g.coins = 30;
            BossStage s = new BossStage(g, seed);
            float t = bot(s);
            k.check(s.finished(), "boss: the bot wins (seed " + seed + ", " + (int) t + " s, " + s.hits + " hits, " + s.playerThrows + " throws)");
            k.check(t > 45 && t < 95, "boss: it lasts about 60 to 90 s for a child who plays (" + (int) t + " s)");
            botSum += t;
            botHits += s.hits;
        }
        k.check(botSum < idleSum * 0.7f, "boss: the bot wins clearly faster (" + (int) (botSum / 4) + " s vs idle " + (int) (idleSum / 4) + " s)");
        k.check(botHits <= 4, "boss: the bot takes few hits (" + botHits + ", idle " + idleHits + ")");
        k.check(idleWorst < Stage.MAX_IDLE, "boss: worst idle time " + (int) idleWorst + " s");

        // the trio fights too
        {
            Game g = StageKit.game(240);
            g.companion = Game.C_TRIO;
            BossStage s = new BossStage(g, 9);
            k.check(s.halfW() > 14 && StageKit.idle(s) > 0, "boss: the trio plays and wins at 240");
        }
        k.finish("BossStageTest");
    }

    static void tap(BossStage s, float x, float y) {
        s.onDown(x, y);
        s.update(DT);
        s.onUp(x, y);
    }

    static BossStage fight(int w, long seed) {
        Game g = StageKit.game(w);
        g.coins = 20;
        BossStage s = new BossStage(g, seed);
        while (s.state != BossStage.ST_FIGHT) s.update(DT);
        return s;
    }

    static void run(BossStage s, float seconds) {
        for (float t = 0; t < seconds; t += DT) s.update(DT);
    }

    /** Plays like a careful child: taps all the time and walks out of the rings. */
    static float bot(BossStage s) {
        float t = 0;
        int dir = 0;
        for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
            int want = 0;
            for (BossStage.Attack a : s.attacks) {
                if (a.landed || Math.abs(s.px - a.tx) >= a.radius + 14) continue;
                // leave on the side that has room
                int side = s.px < a.tx ? -1 : 1;
                float safe = a.tx + side * (a.radius + 18);
                if (safe < s.minX() || safe > s.maxX()) side = -side;
                want = side;
                break;
            }
            if (want != dir) {
                if (dir != 0) s.onUp(dir < 0 ? 5 : s.viewW - 5, 100);
                dir = want;
                if (dir != 0) s.onDown(dir < 0 ? 5 : s.viewW - 5, 100);
            }
            if (dir == 0 && s.ammo > 0 && s.throwCd <= 0 && s.state == BossStage.ST_FIGHT) {
                s.onDown(s.viewW / 2f, 100);
                s.onUp(s.viewW / 2f, 100);
            }
            s.update(DT);
        }
        return t;
    }
}
