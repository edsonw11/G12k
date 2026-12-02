package com.g12k.papai;

import com.g12k.papai.combat.BossPhases;
import com.g12k.papai.combat.EnemyFish;
import com.g12k.papai.combat.HarpoonRules;
import com.g12k.papai.combat.Hearts;

import java.util.ArrayList;
import java.util.List;

/**
 * The second half of the dive: the sunken ship with small hostile fish, a chest, then the shark boss and the treasure.
 * Glue between the stage and the pure rules in the combat package. Gentle: a hit costs a heart, losing all three refills them
 * and only restarts the current phase (never the stage, never coins). A child who does nothing gets an autopilot that
 * dodges and shoots; after repeated losses the shark slows down and a companion shot helps.
 */
final class DiveCombat {
    enum Part { REEF, SHIP, BOSS, TREASURE, DONE }

    static final float SHIP_LEN = 520f, ARENA_X = DiveStage.LENGTH + SHIP_LEN, BOY_HW = 7f, BOY_HH = 6f;
    static final int SHIP_FISH = 8;
    static final float FINISH_DELAY = 1.2f, TREASURE_WAIT = 9f;

    final DiveStage s;
    final Hearts hearts = new Hearts(3, Hearts.BLINK);
    final HarpoonRules harpoon = new HarpoonRules();
    final List<EnemyFish> fish = new ArrayList<>();
    BossPhases boss;
    Part part = Part.REEF;
    int flipped, bossHits, phaseRestarts;
    float treasureX, treasureY, treasureT, doneT;
    boolean treasureOn, saidFish, saidShark, saidHarpoon;
    boolean aimed;

    private final float[] spawnAt = new float[SHIP_FISH];
    private int nextSpawn;

    DiveCombat(DiveStage stage) {
        this.s = stage;
        for (int i = 0; i < SHIP_FISH; i++) spawnAt[i] = DiveStage.LENGTH + 70 + i * 52 + s.rnd.nextInt(14);
    }

    /** True while the harpoon button is on screen. */
    boolean fighting() {
        return part == Part.SHIP || part == Part.BOSS || part == Part.TREASURE;
    }

    /** True when a touch is on the harpoon button (bottom right). */
    static boolean inFire(float tx, float ty, int viewW) {
        return tx > viewW - 60 && ty > 100;
    }

    float progress() {
        switch (part) {
            case REEF:
                return 0.55f * Math.max(0, Math.min(1, s.x / DiveStage.LENGTH));
            case SHIP:
                return 0.55f + 0.15f * Math.max(0, Math.min(1, (s.x - DiveStage.LENGTH) / SHIP_LEN));
            case BOSS:
                return 0.7f + 0.25f * (3 - boss.bossHearts()) / 3f;
            case TREASURE:
                return 0.97f;
            default:
                return 1f;
        }
    }

    boolean readyToFinish() {
        return part == Part.DONE && doneT >= FINISH_DELAY;
    }

    /** World x of an arena x (the camera is frozen in the arena, so this is also a fixed screen position). */
    float worldX(float arenaX) {
        return s.x - s.boyScreenX() + arenaX;
    }

    /** Jumps straight to the shark arena (the dev launch "dive:boss"). */
    void jumpToBoss() {
        s.x = ARENA_X;
        update(0.001f);
    }

    // frame

    void update(float dt) {
        hearts.update(dt);
        harpoon.update(dt);
        if (part == Part.REEF && s.x >= DiveStage.LENGTH) {
            part = Part.SHIP;
            if (!saidHarpoon) {
                saidHarpoon = true;
                s.showWord("HARPOON", "ARPÓN");
                s.talk(0, Lines.get("stage.dive.use_harpoon"));
            }
        }
        if (part == Part.SHIP) {
            if (s.x >= ARENA_X - 0.5f) {
                nextSpawn = SHIP_FISH;
                startBoss();
            }
            while (nextSpawn < SHIP_FISH && s.x >= spawnAt[nextSpawn]) {
                nextSpawn++;
                spawnFish(worldX(s.viewW) + 10);
            }
        }
        if (part == Part.BOSS || part == Part.TREASURE) bossFrame(dt);
        fishFrame(dt);
        shots();
        if (part == Part.TREASURE) treasure(dt);
        if (part == Part.DONE) doneT += dt;
    }

    private void spawnFish(float wx) {
        fish.add(new EnemyFish(s.rnd.nextLong(), wx, 44 + s.rnd.nextInt(84)));
    }

    private void startBoss() {
        part = Part.BOSS;
        boss = new BossPhases(s.viewW, DiveStage.TOP, DiveStage.BOTTOM);
        s.talk(0, Lines.get("stage.dive.big_shark"));
    }

    private void bossFrame(float dt) {
        boss.update(dt, s.y);
        if (boss.takePhaseChange()) {
            hearts.refill();
            s.sound(Game.S_UNLOCK);
        }
        if (boss.takeHelper()) spawnFish(worldX(s.viewW) + 10);
        if (boss.takeCompanionShot()) {
            s.pop(worldX(boss.x()), boss.y() - 14, "!", true);
            onBossHit(boss.onHarpoonHit());
        }
        if (part == Part.BOSS && boss.hitsBoy(s.boyScreenX(), s.y, BOY_HW, BOY_HH)) hurt();
        if (part == Part.BOSS && boss.defeated()) startTreasure();
    }

    private void fishFrame(float dt) {
        for (int i = fish.size() - 1; i >= 0; i--) {
            EnemyFish f = fish.get(i);
            f.update(dt, s.x, s.y);
            if (f.gone()) {
                fish.remove(i);
            } else if (part != Part.DONE && f.touches(s.x, s.y, BOY_HW, BOY_HH) && hearts.hit() != Hearts.Result.IGNORED) {
                f.flip();
                hurtEffects();
            }
        }
    }

    private void shots() {
        for (EnemyFish f : fish) {
            if (f.state() != EnemyFish.State.SWIMMING) continue;
            HarpoonRules.Shot sh = harpoon.take(f.x(), f.y(), EnemyFish.HALF_W, EnemyFish.HALF_H);
            if (sh != null && f.flip()) {
                flipped++;
                s.addCoins(1);
                s.pop(f.x(), f.y() - 8, "+1", true);
                s.sound(Game.S_BOING);
                if (!saidFish) {
                    saidFish = true;
                    s.showWord("PUFFERFISH", "PEZ GLOBO");
                }
            }
        }
        if (boss != null && !boss.defeated()) {
            HarpoonRules.Shot sh = harpoon.take(worldX(boss.x()), boss.y(), BossPhases.HALF_W, BossPhases.HALF_H);
            if (sh != null) onBossHit(boss.onHarpoonHit());
        }
    }

    private void onBossHit(BossPhases.Hit r) {
        if (!saidShark) {
            saidShark = true;
            s.showWord("SHARK", "TIBURÓN");
        }
        if (r == BossPhases.Hit.IGNORED) {
            s.sound(Game.S_BUMP);
            return;
        }
        bossHits++;
        s.sound(Game.S_BOING);
        s.pop(worldX(boss.x()), boss.y() - 16, r == BossPhases.Hit.DEFEATED ? "!!!" : "!", true);
        if (r == BossPhases.Hit.DIZZY) s.talk(0, Lines.get("stage.dive.shark_dizzy"));
    }

    /** The boy was touched by the charging shark. */
    private void hurt() {
        if (hearts.hit() != Hearts.Result.IGNORED) hurtEffects();
    }

    private void hurtEffects() {
        s.wobble = 0.8f;
        s.blink = Hearts.BLINK;
        s.vy = 40f;
        if (part == Part.SHIP) s.bounceVx = -40f;
        s.sound(Game.S_BOING);
        if (hearts.empty()) {
            // a bubble lifts him back up: hearts full again, only this phase starts over
            hearts.refill();
            if (boss != null && part == Part.BOSS) {
                boss.restartPhase();
                phaseRestarts++;
                fish.clear();
            }
            s.y = DiveStage.AUTO_Y;
            s.vy = 0;
            s.blink = 1.5f;
            s.talk(0, Lines.get("stage.dive.try_again"));
        }
    }

    private void startTreasure() {
        part = Part.TREASURE;
        treasureOn = true;
        treasureX = worldX(boss.x());
        treasureY = boss.y();
        treasureT = 0;
        fish.clear();
        s.sound(Game.S_HOORAY);
        s.talk(0, Lines.get("stage.dive.shark_swims_away"));
    }

    private void treasure(float dt) {
        treasureT += dt;
        float floor = DiveStage.BOTTOM - 8;
        treasureY = Math.min(floor, treasureY + 34 * dt);
        float tx = s.x + 6;
        treasureX += Math.max(-30 * dt, Math.min(30 * dt, tx - treasureX));
        boolean near = Math.abs(treasureX - s.x) < 15 && Math.abs(treasureY - s.y) < 18;
        if (near || treasureT > TREASURE_WAIT) {
            treasureOn = false;
            part = Part.DONE;
            s.addCoins(10);
            s.sound(Game.S_UNLOCK);
            s.pop(s.x, s.y - 12, "+10", true);
            s.showWord("TREASURE", "TESORO");
            s.talk(0, Lines.get("stage.dive.what_a_cool_dive"));
        }
    }

    // input

    /** The harpoon button: one straight shot when the cooldown allows. */
    boolean fire() {
        if (!fighting() || part == Part.TREASURE) return false;
        if (harpoon.fire(s.x + 12, s.y) == null) return false;
        s.sound(Game.S_WHOOSH);
        return true;
    }

    // autopilot: dodges the charge, aims at the nearest fish or the circling shark, and shoots

    /** The depth the autopilot wants; sets aimed when it lines up with a target. */
    float autoTargetY(float fallback) {
        aimed = false;
        float lo = DiveStage.TOP + 8, hi = DiveStage.BOTTOM - 6;
        if (part == Part.TREASURE) return clamp(treasureY, lo, hi);
        if (part == Part.BOSS && (boss.state() == BossPhases.State.TELEGRAPH || boss.state() == BossPhases.State.CHARGE)) {
            float lane = boss.laneY(), mid = (DiveStage.TOP + DiveStage.BOTTOM) / 2f;
            return clamp(lane < mid ? lane + 48 : lane - 48, lo, hi);
        }
        EnemyFish near = nearestFish(110f);
        if (near != null) {
            aimed = true;
            return clamp(near.y(), lo, hi);
        }
        if (part == Part.BOSS && boss.hittable()) {
            aimed = true;
            return clamp(boss.aimY(s.boyScreenX() + 12, HarpoonRules.SPEED), lo, hi);
        }
        return fallback;
    }

    /** Fires when the autopilot is lined up with its target. */
    void autoFire(float targetY) {
        if (aimed && Math.abs(s.y - targetY) < 6f) fire();
    }

    private EnemyFish nearestFish(float maxDx) {
        EnemyFish best = null;
        for (EnemyFish f : fish) {
            float dx = f.x() - s.x;
            if (f.state() == EnemyFish.State.SWIMMING && dx > 8 && dx < maxDx && (best == null || dx < best.x() - s.x)) best = f;
        }
        return best;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
