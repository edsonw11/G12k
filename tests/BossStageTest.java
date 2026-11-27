package com.g12k.papai;

/** The final boss: fruits hurt him, three phases in order, fair telegraphed attacks, hits cost coins, idle and bot wins. */
public final class BossStageTest {
    static final float DT = StageKit.DT;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        k.contract("boss", BossStage::new);

        // a thrown fruit that hits lowers his health (tap on the villain and the fruit button)
        for (int w : new int[]{240, 420}) {
            BossStage s = fight(w, 1);
            int hp = s.phaseHp, ammo = s.ammo;
            s.onDown(s.bx, s.by);
            s.onUp(s.bx, s.by);
            run(s, 1.2f);
            k.check(s.ammo == ammo - 1, "boss: a throw uses one fruit (w" + w + ")");
            k.check(s.phaseHp == hp - 1, "boss: a fruit thrown at him hits and lowers his health (w" + w + ", " + hp + " -> " + s.phaseHp + ")");
            hp = s.phaseHp;
            s.onDown(s.buttonX(), s.buttonY());
            s.onUp(s.buttonX(), s.buttonY());
            run(s, 1.2f);
            k.check(s.phaseHp == hp - 1, "boss: the FRUIT button throws too and hits");
        }
        {
            BossStage s = fight(320, 2);
            s.ammo = 0;
            int hp = s.phaseHp;
            s.onDown(s.buttonX(), s.buttonY());
            s.onUp(s.buttonX(), s.buttonY());
            run(s, 1f);
            k.check(s.phaseHp == hp && s.ammo == 0, "boss: no fruit, no throw (the throw count is limited)");
            BossStage.Drop d = new BossStage.Drop();
            d.kind = 1;
            d.x = s.px;
            d.y = BossStage.GROUND - 6;
            d.landed = true;
            d.life = 5;
            s.drops.add(d);
            run(s, 0.1f);
            k.check(s.ammo == 4, "boss: a fruit basket refills 4 fruits");
            BossStage.Drop f = new BossStage.Drop();
            f.x = s.px;
            f.y = BossStage.GROUND - 30;
            f.life = 5;
            s.drops.add(f);
            int fr = s.game.fruits;
            run(s, 0.1f);
            k.check(s.ammo == 5 && s.game.fruits == fr + 1, "boss: catching a falling fruit gives one more throw");
        }

        // the three phases happen in order, every attack is telegraphed, the defeat scene ends with finish()
        float idleWorst = 0;
        int idleHits = 0;
        float idleSum = 0;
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
            }
            k.check(s.finished(), "boss: the idle child still wins (seed " + seed + ", " + (int) t + " s, " + s.hits + " hits)");
            k.check(t < Stage.MAX_IDLE, "boss: idle win in under 240 s (" + (int) t + " s)");
            k.check(s.phaseLog.toString().equals("012"), "boss: the three phases come in order (" + s.phaseLog + ")");
            k.check(states.equals("0121213"), "boss: intro, fight, taunt, fight, taunt, fight, defeat (" + states + ")");
            k.check(s.kindsSeen == (1 << BossStage.KINDS) - 1, "boss: springs, bombs, waves, gears and dives all happen");
            k.check(s.minWarn >= BossStage.MIN_WARN, "boss: every attack has a warning of at least " + BossStage.MIN_WARN + " s (" + s.minWarn + ")");
            k.check(!s.hitBeforeWarn, "boss: no attack hits before its warning is over");
            k.check(s.hits > 0, "boss: the idle pair gets hit sometimes (" + s.hits + ")");
            k.check(s.helperThrows >= BossStage.TOTAL_HP, "boss: the companion throws the fruits by itself (" + s.helperThrows + ")");
            k.check(s.sputter && s.spinning && s.umbrella && s.lockBroken && s.ended, "boss: defeat scene: sputter, spin, umbrella, padlock breaks");
            k.check(s.time - s.defeatStart >= BossStage.DEFEAT_END - 0.1f, "boss: finish() comes at the end of the defeat scene");
            k.check(g.coins >= 0, "boss: coins never below zero");
            idleWorst = Math.max(idleWorst, t);
            idleHits += s.hits;
            idleSum += t;
        }

        // the phases get harder
        {
            BossStage s = fight(320, 5);
            float i0 = s.attackInterval(), sp0 = s.bossSpeed();
            s.phase = 2;
            k.check(s.attackInterval() < i0 && s.bossSpeed() > sp0, "boss: phase 3 is faster than phase 1");
            s.hits = 10;
            k.check(s.ease() > 0 && s.warnFor(BossStage.WAVE) > 0.9f, "boss: many hits make the fight gentler (ease " + s.ease() + ")");
        }

        // a hit costs 2 coins and gives a blink with no second hit
        {
            BossStage s = fight(320, 3);
            s.attacksOn = false;
            s.game.coins = 10;
            s.place(BossStage.SPRING, s.px, BossStage.GROUND - 12, 0);
            run(s, DT * 2);
            k.check(s.game.coins == 8 && s.hits == 1, "boss: a hit costs 2 coins (" + s.game.coins + ")");
            k.check(s.blink > 1.5f && s.wobble > 0, "boss: a hit gives a wobble and a blink");
            s.attacks.clear();
            s.place(BossStage.SPRING, s.px, BossStage.GROUND - 12, 0);
            run(s, 1f);
            k.check(s.game.coins == 8 && s.hits == 1, "boss: no second hit while blinking");
            run(s, 1.2f);
            s.attacks.clear();
            s.place(BossStage.GEAR, s.px, BossStage.GROUND - 9, 0);
            run(s, DT * 2);
            k.check(s.game.coins == 6 && s.hits == 2, "boss: after the blink a hit counts again");
            s.game.coins = 1;
            run(s, 2.2f);
            s.attacks.clear();
            s.place(BossStage.BOMB, s.px, BossStage.GROUND - 5, 0);
            run(s, DT * 2);
            k.check(s.game.coins == 0, "boss: a hit never takes coins below zero");
        }

        // jumping over a shock wave avoids it
        {
            BossStage s = fight(320, 4);
            s.attacksOn = false;
            s.attacks.clear();
            s.place(BossStage.WAVE, s.px + 60, BossStage.GROUND, -95);
            run(s, 1.2f);
            k.check(s.hits == 1, "boss: a shock wave hits the pair standing still");
            BossStage j = fight(320, 4);
            j.attacksOn = false;
            j.attacks.clear();
            BossStage.Attack wave = j.place(BossStage.WAVE, j.px + 60, BossStage.GROUND, -95);
            for (float t = 0; t < 1.2f; t += DT) {
                if (wave.x - j.px < 34 && j.jumpH == 0 && wave.x > j.px) {
                    j.onDown(j.viewW / 2f, 172);
                    j.onUp(j.viewW / 2f, 172);
                }
                j.update(DT);
            }
            k.check(j.hits == 0 && wave.x < j.px - 30, "boss: jumping over the shock wave avoids it");
        }

        // running moves the pair and keeps it inside the screen
        for (int w : new int[]{240, 420}) {
            BossStage s = fight(w, 6);
            s.attacksOn = false;
            float x0 = s.px;
            s.onDown(5, 100);
            run(s, 0.5f);
            k.check(s.px < x0 - 30, "boss: holding the left third runs left (w" + w + ")");
            run(s, 6f);
            s.onUp(5, 100);
            k.check(s.px >= s.halfW() && s.holdDir == 0, "boss: the pair stops at the left edge, inside the screen");
            s.onDown(w - 5, 125);
            run(s, 9f);
            s.onUp(w - 5, 125);
            k.check(s.px <= w - s.halfW() && s.px > w * 0.8f, "boss: holding the right third runs right and stops inside (" + (int) s.px + ")");
            float y = s.jumpH;
            s.onDown(w / 2f, 172);
            s.onUp(w / 2f, 172);
            run(s, 0.2f);
            k.check(y == 0 && s.jumpH > 10, "boss: a tap in the middle jumps");
        }

        // a skilled bot wins clearly faster and with fewer hits
        float botSum = 0;
        int botHits = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Game g = StageKit.game(320);
            g.coins = 30;
            BossStage s = new BossStage(g, seed);
            float t = bot(s);
            k.check(s.finished(), "boss: the bot wins (seed " + seed + ", " + (int) t + " s, " + s.hits + " hits, " + s.playerThrows + " throws)");
            botSum += t;
            botHits += s.hits;
        }
        k.check(botSum < idleSum * 0.7f, "boss: the bot wins clearly faster (" + (int) (botSum / 4) + " s vs idle " + (int) (idleSum / 4) + " s)");
        k.check(botHits * 2 <= idleHits, "boss: the bot takes far fewer hits (" + botHits + " vs idle " + idleHits + ")");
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

    /** Plays like a careful child: dodges what is coming, jumps the waves, picks up fruits and throws all the time. */
    static float bot(BossStage s) {
        float t = 0;
        int held = 0;
        for (; t < Stage.MAX_IDLE + 5 && !s.finished(); t += DT) {
            boolean jump = false;
            float flee = 0;
            for (BossStage.Attack a : s.attacks) {
                float dx = a.x - s.px;
                float adx = Math.abs(dx);
                if (a.kind == BossStage.DIVE) {
                    if (Math.abs(s.diveX - s.px) < 60) flee -= Math.signum(s.diveX - s.px + 0.01f) * 3;
                    continue;
                }
                if (!a.released()) {
                    if (a.kind != BossStage.WAVE && adx < 40) flee -= Math.signum(dx + 0.01f);
                    continue;
                }
                if (a.kind == BossStage.WAVE && adx < 30 && dx * a.vx < 0) jump = true;
                if (a.kind == BossStage.GEAR && a.y > BossStage.GROUND - 16 && adx < 30 && dx * a.vx < 0) jump = true;
                if (a.kind == BossStage.BOMB && a.onGround && adx < 44) flee -= Math.signum(dx + 0.01f) * 2;
                if (a.kind == BossStage.SPRING && adx < 50) flee -= Math.signum(dx + 0.01f) * 2;
            }
            int dir = 0;
            if (flee != 0) dir = flee < 0 ? -1 : 1;
            else if (s.ammo < 3) {
                float best = 9999;
                for (BossStage.Drop d : s.drops) {
                    float dd = d.x - s.px;
                    if (Math.abs(dd) < Math.abs(best)) best = dd;
                }
                if (Math.abs(best) > 4 && best != 9999) dir = best < 0 ? -1 : 1;
            }
            if (dir < 0 && s.px <= s.minX() + 2 || dir > 0 && s.px >= s.maxX() - 2) dir = -dir;
            if (dir != s.holdDir) {
                if (s.holdDir != 0) s.onUp(dir < 0 ? 5 : s.viewW - 5, 100);
                if (dir != 0) s.onDown(dir < 0 ? 5 : s.viewW - 5, 100);
            }
            if (jump && s.jumpH == 0) {
                s.onDown(s.viewW / 2f, 172);
                s.onUp(s.viewW / 2f, 172);
            }
            if (s.ammo > 0 && s.throwCd <= 0 && s.state == BossStage.ST_FIGHT) {
                s.onDown(s.buttonX(), s.buttonY());
                s.onUp(s.buttonX(), s.buttonY());
            }
            s.update(DT);
            held = s.holdDir;
        }
        return t;
    }
}
