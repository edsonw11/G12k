package com.g12k.papai;

import com.g12k.papai.combat.BossPhases;
import com.g12k.papai.combat.EnemyFish;
import com.g12k.papai.combat.HarpoonRules;
import com.g12k.papai.combat.Hearts;

/** The pure combat rules: hearts, the harpoon, the enemy fish and the three phase shark boss. */
public final class CombatRulesTest {
    static final float DT = 1f / 60f;

    public static void main(String[] args) {
        StageKit k = new StageKit();
        hearts(k);
        harpoon(k);
        enemyFish(k);
        bossStartsGentle(k);
        bossHitsOnlyWhenCircling(k);
        telegraphIsFair(k);
        phasesAdvance(k);
        phaseThreeNeedsAStreak(k);
        dizzyTimesOut(k);
        losingRestartsOnlyThePhase(k);
        assistAfterRepeatedLosses(k);
        everyChargeCanBeDodged(k);
        tiredSharkGivesUp(k);
        defeatedSharkSwimsAway(k);
        k.finish("CombatRulesTest");
    }

    static BossPhases circling(float w) {
        BossPhases b = new BossPhases(w, 30, 146);
        for (int i = 0; i < 600 && b.state() != BossPhases.State.CIRCLE; i++) b.update(DT, 80);
        return b;
    }

    /** Runs the boss until it is in the given state (false when it never gets there in 30 s). */
    static boolean until(BossPhases b, BossPhases.State st, float boyY) {
        for (int i = 0; i < 1800 && b.state() != st; i++) b.update(DT, boyY);
        return b.state() == st;
    }

    static void hearts(StageKit k) {
        Hearts h = new Hearts(3, 1.5f);
        k.check(h.hearts() == 3 && !h.empty() && !h.invulnerable(), "hearts start full");
        k.check(h.hit() == Hearts.Result.HURT && h.hearts() == 2 && h.invulnerable(), "a hit costs one heart and blinks");
        k.check(h.hit() == Hearts.Result.IGNORED && h.hearts() == 2, "a hit while blinking does nothing");
        h.update(1.6f);
        k.check(h.hit() == Hearts.Result.HURT && h.hearts() == 1, "after the blink a hit counts again");
        h.update(1.6f);
        k.check(h.hit() == Hearts.Result.EMPTY && h.empty(), "the last heart reports EMPTY");
        k.check(h.hit() == Hearts.Result.IGNORED, "no hit counts while empty");
        h.refill();
        k.check(h.hearts() == 3 && h.invulnerable() && h.lost() == 3, "refill gives full hearts and a protected moment");
    }

    static void harpoon(StageKit k) {
        HarpoonRules r = new HarpoonRules();
        HarpoonRules.Shot s = r.fire(10, 80);
        k.check(s != null && r.fired() == 1 && !r.canFire(), "a tap fires one shot and starts the cooldown");
        k.check(r.fire(10, 80) == null && r.fired() == 1, "no second shot during the cooldown");
        r.update(HarpoonRules.COOLDOWN - 0.01f);
        k.check(!r.canFire() && r.ready() > 0.9f && r.ready() < 1f, "still reloading just before the cooldown ends");
        r.update(0.02f);
        k.check(r.canFire() && r.ready() == 1f, "ready again after the cooldown");
        k.check(r.fire(10, 80) != null, "fires again");
        HarpoonRules q = new HarpoonRules();
        HarpoonRules.Shot f = q.fire(0, 50);
        q.update(0.5f);
        k.check(Math.abs(f.x - HarpoonRules.SPEED * 0.5f) < 0.01f && f.y == 50, "the shot flies straight right at SPEED");
        k.check(HarpoonRules.hits(f, f.x + 5, 50 + 8, 6, 6), "hit test: inside the box");
        k.check(!HarpoonRules.hits(f, f.x + 5, 50 + 30, 6, 6), "hit test: a fish in another lane is missed");
        k.check(!HarpoonRules.hits(f, f.x + 40, 50, 6, 6), "hit test: not yet there");
        k.check(q.take(f.x, 50, 6, 6) == f && !f.alive(), "a hit spends the shot");
        q.update(DT);
        k.check(q.shots().isEmpty(), "a spent shot is gone");
        HarpoonRules p = new HarpoonRules();
        p.fire(0, 50);
        for (float t = 0; t < 3; t += DT) p.update(DT);
        k.check(p.shots().isEmpty(), "a shot that flew RANGE pixels is gone");
        k.check(p.take(100, 50, 50, 50) == null, "nothing to take from an empty harpoon");
    }

    static void enemyFish(StageKit k) {
        EnemyFish a = new EnemyFish(7, 200, 60), b = new EnemyFish(7, 200, 60), c = new EnemyFish(8, 200, 60);
        for (int i = 0; i < 120; i++) {
            a.update(DT, 50, 100);
            b.update(DT, 50, 100);
            c.update(DT, 50, 100);
        }
        k.check(a.x() == b.x() && a.y() == b.y(), "the same seed swims the same way");
        k.check(a.x() != c.x() || a.y() != c.y(), "another seed swims another way");
        k.check(a.x() < 200 && a.y() > 60, "the fish swims at the boy: left and toward his depth (" + (int) a.x() + "," + (int) a.y() + ")");
        EnemyFish f = new EnemyFish(3, 100, 80);
        k.check(f.touches(100, 80, 7, 6) && !f.touches(100, 120, 7, 6), "a fish touches the boy only when close");
        k.check(f.flip() && f.state() == EnemyFish.State.FLIPPED && !f.flip(), "a harpoon hit flips it once");
        k.check(!f.touches(100, 80, 7, 6), "a flipped fish is harmless");
        float y0 = f.y();
        for (float t = 0; t < 0.5f; t += DT) f.update(DT, 0, 80);
        k.check(f.y() < y0 && f.angle() > 3 && f.x() > 100, "it spins up and away (comic)");
        for (float t = 0; t < EnemyFish.FLIP_TIME; t += DT) f.update(DT, 0, 80);
        k.check(f.gone(), "and is gone after a moment");
        EnemyFish p = new EnemyFish(1, 60, 80);
        for (int i = 0; i < 60 * 30 && !p.gone(); i++) p.update(DT, 100, 80);
        k.check(p.gone(), "a fish that swam past the boy leaves");
    }

    static void bossStartsGentle(StageKit k) {
        BossPhases b = new BossPhases(320, 30, 146);
        k.check(b.phase() == BossPhases.Phase.ONE && b.bossHearts() == 3 && b.state() == BossPhases.State.ENTER, "the shark enters in phase 1 with 3 hearts");
        k.check(until(b, BossPhases.State.CIRCLE, 80) && b.hittable(), "then it circles, and can be hit");
        k.check(b.x() > 160 && b.x() < 320, "the shark stays on the right half of the arena");
    }

    static void bossHitsOnlyWhenCircling(StageKit k) {
        BossPhases b = circling(320);
        k.check(until(b, BossPhases.State.TELEGRAPH, 80), "it flashes before a charge");
        k.check(b.onHarpoonHit() == BossPhases.Hit.IGNORED && b.bossHearts() == 3, "a hit while it flashes does nothing");
        k.check(until(b, BossPhases.State.CHARGE, 80), "then it charges");
        k.check(b.onHarpoonHit() == BossPhases.Hit.IGNORED && b.bossHearts() == 3 && b.phase() == BossPhases.Phase.ONE, "a hit while it charges does nothing");
    }

    static void telegraphIsFair(StageKit k) {
        boolean ok = true;
        for (BossPhases.Phase p : BossPhases.Phase.values()) ok &= p.telegraph >= 0.9f;
        k.check(ok, "every phase warns for at least 0.9 s");
        BossPhases b = circling(320);
        until(b, BossPhases.State.TELEGRAPH, 80);
        float t0 = 0;
        float lane = b.laneY();
        while (b.state() == BossPhases.State.TELEGRAPH) {
            b.update(DT, 80);
            t0 += DT;
        }
        k.check(t0 >= 0.9f && t0 < 1.6f, "the flash lasts " + t0 + " s");
        k.check(lane == 80, "the lane is where the boy was when it started");
    }

    static void phasesAdvance(StageKit k) {
        BossPhases b = circling(320);
        k.check(b.onHarpoonHit() == BossPhases.Hit.NEXT_PHASE && b.phase() == BossPhases.Phase.TWO && b.bossHearts() == 2, "a hit in phase 1 moves to phase 2");
        k.check(b.takePhaseChange() && !b.takePhaseChange(), "the phase change is told once (the boy's hearts refill)");
        k.check(b.state() == BossPhases.State.HURT && b.onHarpoonHit() == BossPhases.Hit.IGNORED, "the shark is bonked and cannot be hit twice at once");
        k.check(BossPhases.Phase.TWO.chargeSpeed > BossPhases.Phase.ONE.chargeSpeed * 1.3f, "phase 2 charges faster");
        k.check(BossPhases.Phase.ONE.helperEvery == 0 && BossPhases.Phase.TWO.helperEvery > 0, "fish helpers only come in phase 2");
        BossPhases one = circling(320);
        int none = 0;
        for (int i = 0; i < 60 * 3; i++) {
            one.update(DT, 80);
            if (one.takeHelper()) none++;
        }
        k.check(none == 0, "no helpers in phase 1");
        BossPhases two = circling(320);
        two.onHarpoonHit();
        until(two, BossPhases.State.CIRCLE, 80);
        int h = 0;
        for (int i = 0; i < 60 * 12; i++) {
            two.update(DT, 80);
            if (two.takeHelper()) h++;
            if (two.state() == BossPhases.State.CHARGE) {
                until(two, BossPhases.State.CIRCLE, 80);
            }
        }
        k.check(h >= 2, "phase 2 sends fish helpers (" + h + " in 12 s)");
    }

    static BossPhases phaseThree(float w) {
        BossPhases b = circling(w);
        b.onHarpoonHit();
        until(b, BossPhases.State.CIRCLE, 80);
        b.onHarpoonHit();
        until(b, BossPhases.State.CIRCLE, 80);
        return b;
    }

    static void phaseThreeNeedsAStreak(StageKit k) {
        BossPhases b = phaseThree(320);
        k.check(b.phase() == BossPhases.Phase.THREE && b.bossHearts() == 1, "phase 3 has the last heart");
        k.check(b.onHarpoonHit() == BossPhases.Hit.BONK && b.bossHearts() == 1 && b.streak() == 1, "the first hit only bonks (a streak starts)");
        until(b, BossPhases.State.CIRCLE, 80);
        k.check(b.onHarpoonHit() == BossPhases.Hit.DIZZY && b.state() == BossPhases.State.DIZZY, "the second hit makes it dizzy");
        k.check(!b.defeated() && b.bossHearts() == 1, "dizzy is not defeated yet");
        k.check(b.onHarpoonHit() == BossPhases.Hit.DEFEATED && b.defeated() && b.bossHearts() == 0, "the last harpoon hit while dizzy wins");
    }

    static void dizzyTimesOut(StageKit k) {
        BossPhases b = phaseThree(320);
        b.onHarpoonHit();
        until(b, BossPhases.State.CIRCLE, 80);
        b.onHarpoonHit();
        for (float t = 0; t < BossPhases.DIZZY_TIME + 0.5f; t += DT) b.update(DT, 80);
        k.check(b.state() != BossPhases.State.DIZZY && b.streak() == 0 && !b.defeated(), "a dizzy shark that is not hit wakes up and the streak starts over");
    }

    static void losingRestartsOnlyThePhase(StageKit k) {
        BossPhases b = circling(320);
        b.onHarpoonHit();
        until(b, BossPhases.State.CIRCLE, 80);
        b.restartPhase();
        k.check(b.phase() == BossPhases.Phase.TWO && b.bossHearts() == 2 && b.losses() == 1 && b.state() == BossPhases.State.ENTER, "losing restarts phase 2 only: the boss hearts stay");
        BossPhases d = circling(320);
        d.onHarpoonHit();
        until(d, BossPhases.State.CIRCLE, 80);
        d.onHarpoonHit();
        k.check(d.state() == BossPhases.State.HURT, "phase 3 reached");
        d.restartPhase();
        k.check(d.phase() == BossPhases.Phase.THREE && d.bossHearts() == 1, "losing in phase 3 stays in phase 3");
    }

    static void assistAfterRepeatedLosses(StageKit k) {
        BossPhases b = circling(320);
        float tele = b.telegraphTime();
        b.restartPhase();
        b.restartPhase();
        k.check(b.speedScale() < 0.75f && b.telegraphTime() > tele + 0.4f && b.telegraphTime() >= 0.9f, "after two losses the shark is slower and warns longer");
        b.restartPhase();
        until(b, BossPhases.State.CIRCLE, 80);
        boolean shot = false;
        for (int i = 0; i < 60 * 6 && !shot; i++) {
            b.update(DT, 80);
            if (b.state() != BossPhases.State.CIRCLE) until(b, BossPhases.State.CIRCLE, 80);
            shot = b.takeCompanionShot();
        }
        k.check(shot, "after three losses a companion shot is offered");
    }

    /** The worst child: only drifts away at the sink speed (28 px/s) or a slow stroke (30 px/s) when the flash starts. */
    static void everyChargeCanBeDodged(StageKit k) {
        int hits = 0, charges = 0;
        for (BossPhases.Phase ph : BossPhases.Phase.values()) {
            for (float startY : new float[]{30, 60, 88, 120, 146}) {
                BossPhases b = circling(320);
                if (ph != BossPhases.Phase.ONE) {
                    b.onHarpoonHit();
                    until(b, BossPhases.State.CIRCLE, startY);
                }
                if (ph == BossPhases.Phase.THREE) {
                    b.onHarpoonHit();
                    until(b, BossPhases.State.CIRCLE, startY);
                }
                float y = startY;
                for (int cycle = 0; cycle < 3; cycle++) {
                    until(b, BossPhases.State.TELEGRAPH, y);
                    charges++;
                    float lane = b.laneY();
                    while (b.state() != BossPhases.State.CIRCLE && b.state() != BossPhases.State.ENTER) {
                        boolean down = lane < 88;
                        y = Math.max(30, Math.min(146, y + (down ? 28 : -30) * DT));
                        b.update(DT, y);
                        if (b.hitsBoy(96, y, 7, 6)) {
                            hits++;
                            break;
                        }
                    }
                    until(b, BossPhases.State.CIRCLE, y);
                    if (b.phase() != ph) break;
                }
            }
        }
        k.check(charges >= 30 && hits == 0, "every charge can be dodged by moving up or down (" + charges + " charges, " + hits + " hits)");
    }

    static void tiredSharkGivesUp(StageKit k) {
        BossPhases b = new BossPhases(320, 30, 146);
        for (float t = 0; t < BossPhases.TIRED_AT + 5 && !b.defeated(); t += DT) b.update(DT, 80);
        k.check(b.defeated(), "a shark nobody hits gets tired and gives up (never an endless fight)");
    }

    static void defeatedSharkSwimsAway(StageKit k) {
        BossPhases b = phaseThree(320);
        b.onHarpoonHit();
        until(b, BossPhases.State.CIRCLE, 80);
        b.onHarpoonHit();
        b.onHarpoonHit();
        float x0 = b.x();
        for (float t = 0; t < 1; t += DT) b.update(DT, 80);
        k.check(b.x() > x0 && !b.gone() && !b.hittable() && b.onHarpoonHit() == BossPhases.Hit.IGNORED, "the defeated shark swims away and cannot be hit");
        for (float t = 0; t < BossPhases.AWAY_TIME; t += DT) b.update(DT, 80);
        k.check(b.gone(), "and is gone after a few seconds");
    }
}
