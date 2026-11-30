package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The final boss: DOUTOR PARAFUSO, a mad inventor in a round flying machine, guards the locked school gate.
 * Calm and readable for a 5 year old: tap anywhere to throw a fruit (auto aim, it always finds him), hold the left or
 * right half to walk and dodge. Three short phases (toy balls, falling gears, angry dives), at most two slow things in
 * the air, every attack is announced by a blink and a ring on the ground that shows exactly where it lands.
 * Defeat is cartoon: the machine pops into a puff and he floats away on an umbrella. No game over: a hit costs 1 coin.
 */
final class BossStage extends Stage {
    // world
    static final float GROUND = 152f, BOSS_Y = 70f;
    static final float WALK_SPEED = 84f, STEP = 22f;
    static final float FRUIT_FLIGHT = 0.55f;
    static final int[] PHASE_HP = {8, 8, 8};
    static final int TOTAL_HP = 24;
    static final int MAX_AMMO = 3, START_AMMO = 3;
    static final float RECHARGE = 2f, THROW_CD = 0.3f;
    static final float MIN_WARN = 0.8f, BLINK = 1.6f, WOBBLE = 0.5f;
    static final float IDLE_HELP = 5f, HELP_EVERY = 3.2f, IDLE_MERCY = 8f;
    static final float INTRO = 2.6f, TAUNT = 2.8f, DEFEAT_END = 7f;
    static final float TAP_TIME = 0.25f;
    static final int HIT_COST = 1;

    // states
    static final int ST_INTRO = 0, ST_FIGHT = 1, ST_TAUNT = 2, ST_DEFEAT = 3;
    // attack kinds: a ball lobbed in an arc, two gears falling from the sky, a dive of the machine itself
    static final int BALL = 0, GEARS = 1, DIVE = 2, KINDS = 3;

    static final String[] FRUIT_EN = {"APPLE", "BANANA", "ORANGE", "STRAWBERRY"};
    static final String[] FRUIT_ES = {"MANZANA", "PLÁTANO", "NARANJA", "FRESA"};

    /** One slow thing coming down: it is announced (warn), flies (flight) and lands at tx where the ring is. */
    static final class Attack {
        int kind;
        float x, y, sx, sy, tx, ty;
        float warn, warnTotal, age, flight, pop, radius;
        boolean landed, done, hurt;

        boolean released() {
            return warn <= 0;
        }
    }

    static final class Fruit {
        float x, y, sx, sy, age;
        int kind;
        boolean helper, done;
    }

    /** A big soft shape: kind 0 puff cloud, 1 star, 2 confetti. */
    static final class Puff {
        int kind, color;
        float x, y, vx, vy, life, max, size;
    }

    final List<Attack> attacks = new ArrayList<>();
    final List<Fruit> fruits = new ArrayList<>();
    final List<Puff> puffs = new ArrayList<>();

    int state = ST_INTRO;
    float stateT;

    // the pair
    float px, targetX = -1;
    int holdDir, facing = 1;
    float holdT, downX;
    boolean pressed;
    float wobble, blink, runAnim;
    int hits;
    int ammo = START_AMMO;
    float recharge, throwCd, sinceThrow, idleT, helperT = 1f, throwAnim;

    // the boss
    int phase, phaseHp = PHASE_HP[0], bossHits;
    float bx, by = -40;
    int bdir = 1;
    float hurt, laugh, shake;
    String line1 = "MUAHAHA!", line2;
    float lineT = 2.2f;
    float attackT = 2f;
    float diveT = -1, diveFromX, diveFromY, diveTx, diveWarn, diveFall;
    int lastKind = -1;

    // the end
    boolean sputter, popped, umbrella, lockBroken, ended;
    float umbX, umbY;

    float tipCd = 3f;
    // the villain laughs now and then, like a cartoon villain: never while he is being defeated
    static final float LAUGH_MIN_GAP = 4f;
    float laughTimer = 8f, sinceLaugh = 99f;
    int laughCount;
    boolean introLaughed;
    int sayCount;

    // test hooks and records
    boolean attacksOn = true;
    final StringBuilder phaseLog = new StringBuilder("0");
    int kindsSeen, maxActiveSeen, helperThrows, playerThrows;
    float minWarn = 99f;
    float defeatStart = -1;

    BossStage(Game game, long seed) {
        super(game, seed);
        px = viewW * 0.3f;
        bx = viewW * 0.62f;
        talk(0, Lines.get("stage.boss.come_on_call_throw_the", "call", game.who().call));
        if (game.trio()) talk(2, Lines.get("stage.boss.lets_go_guys"));
    }

    @Override
    String title() {
        return "O VILÃO!";
    }

    @Override
    int music() {
        return 1;
    }

    @Override
    float progress() {
        if (state == ST_DEFEAT) return 0.9f + 0.099f * Math.min(1f, stateT / DEFEAT_END);
        return 0.9f * bossHits / TOTAL_HP;
    }

    // ---------------------------------------------------------------- helpers

    float halfW() {
        return game.trio() ? 20f : 14f;
    }

    float minX() {
        return halfW() + 4;
    }

    float maxX() {
        return viewW - halfW() - 4;
    }

    float bossMinX() {
        return 50;
    }

    float bossMaxX() {
        return viewW - 50;
    }

    /** Radius of the ring where a ball or a gear lands: the pair is hurt when it stands inside. */
    float impactRadius() {
        return 11 + halfW() * 0.8f;
    }

    /** 0 normal, up to 0.5 when the child takes many hits: slower and fewer attacks. */
    float ease() {
        return Math.min(0.5f, Math.max(0, hits - 2) * 0.1f);
    }

    float attackInterval() {
        float base = phase == 0 ? 3.4f : phase == 1 ? 3.2f : 3.2f;
        return base * (1 + ease());
    }

    float warnFor(int kind) {
        float base = kind == BALL ? 1.0f : kind == GEARS ? 1.0f : 1.3f;
        return Math.max(MIN_WARN, base * (1 + ease() * 0.5f));
    }

    float flightFor(int kind) {
        float base = kind == BALL ? 1.7f : kind == GEARS ? 1.5f : 0.75f;
        if (phase == 2 && kind == BALL) base = 1.4f;
        return base * (1 + ease() * 0.4f);
    }

    float bossSpeed() {
        return phase == 0 ? 30f : phase == 1 ? 42f : 56f;
    }

    boolean bossAngry() {
        return phase == 2;
    }

    boolean idleMercy() {
        return idleT > IDLE_MERCY;
    }

    boolean showHint() {
        return state != ST_DEFEAT && (time < 6 || idleT > 4);
    }

    boolean showThrowHint() {
        return state == ST_FIGHT && sinceThrow > 5 && ammo > 0;
    }

    int activeCount() {
        int n = 0;
        for (Attack a : attacks) if (!a.done) n++;
        return n;
    }

    private float sign(float v) {
        return v < 0 ? -1 : 1;
    }

    private void puff(int kind, float x, float y, float vx, float vy, float size, float life, int color) {
        Puff p = new Puff();
        p.kind = kind;
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.size = size;
        p.max = p.life = life;
        p.color = color;
        puffs.add(p);
    }

    static final int[] CONFETTI = {0xFFFF5A5A, 0xFFFFD23F, 0xFF4FC3F7, 0xFF7CD95B, 0xFFE07BFF, 0xFFFF9F43};

    private void bossSays(String a, String b, float seconds) {
        line1 = a;
        line2 = b;
        lineT = seconds;
    }

    /** A goofy HA HA HA with a speech bubble. Skipped while being defeated, or when he laughed a moment ago. */
    void villainLaugh() {
        if (state == ST_DEFEAT || sinceLaugh < LAUGH_MIN_GAP) return;
        sinceLaugh = 0;
        laughCount++;
        laughTimer = 7f + rnd.nextFloat() * 5f;
        laugh = Math.max(laugh, 1f);
        sound(Game.S_LAUGH);
        bossSays(Lines.get("stage.boss.laugh"), null, 1.2f);
    }

    private void tip(String s) {
        if (tipCd > 0) return;
        talk(0, s);
        tipCd = 6f;
    }

    // ---------------------------------------------------------------- input

    /** A touch starts: it may be a tap (throw) or the start of a hold (walk). Decided on release or after TAP_TIME. */
    @Override
    void onDown(float x, float y) {
        idleT = 0;
        pressed = true;
        holdT = 0;
        downX = x;
        holdDir = 0;
    }

    @Override
    void onMove(float x, float y) {
        if (!pressed) return;
        idleT = 0;
        downX = x;
        if (holdDir != 0) holdDir = x < viewW / 2f ? -1 : 1;
    }

    @Override
    void onUp(float x, float y) {
        if (!pressed) return;
        pressed = false;
        idleT = 0;
        if (holdT < TAP_TIME) {
            // a tap: throw, and a small step toward the side that was touched
            throwFruit(false);
            if (x < viewW * 0.35f) targetX = px - STEP;
            else if (x > viewW * 0.65f) targetX = px + STEP;
        }
        holdDir = 0;
    }

    /** Throws a fruit at the boss. It flies to where he is and always hits. helper: the companion throws, no ammo used. */
    boolean throwFruit(boolean helper) {
        if (state != ST_FIGHT) return false;
        if (!helper) {
            if (throwCd > 0) return false;
            if (ammo <= 0) {
                sound(Game.S_BEEP);
                tip(Lines.get("stage.boss.tip_wait"));
                return false;
            }
            ammo--;
            throwCd = THROW_CD;
            sinceThrow = 0;
            playerThrows++;
            throwAnim = 0.3f;
        } else {
            helperThrows++;
        }
        Fruit f = new Fruit();
        f.helper = helper;
        f.kind = rnd.nextInt(4);
        f.sx = f.x = helper ? px - facing * 12 : px + facing * 4;
        f.sy = f.y = GROUND - 28;
        fruits.add(f);
        sound(Game.S_WHOOSH);
        return true;
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        stateT += dt;
        idleT += dt;
        sinceThrow += dt;
        tipCd -= dt;
        sinceLaugh += dt;
        throwCd -= dt;
        throwAnim -= dt;
        blink = Math.max(0, blink - dt);
        wobble = Math.max(0, wobble - dt);
        hurt = Math.max(0, hurt - dt);
        laugh = Math.max(0, laugh - dt);
        shake = Math.max(0, shake - dt);
        lineT = Math.max(0, lineT - dt);

        if (pressed) {
            holdT += dt;
            if (holdT >= TAP_TIME && holdDir == 0) holdDir = downX < viewW / 2f ? -1 : 1;
        }
        updatePair(dt);
        switch (state) {
            case ST_INTRO:
                if (!introLaughed && stateT > 0.5f) {
                    introLaughed = true;
                    villainLaugh();
                }
                by += (BOSS_Y - by) * Math.min(1, dt * 2.5f);
                if (stateT >= INTRO) setState(ST_FIGHT);
                break;
            case ST_FIGHT:
                laughTimer -= dt;
                if (laughTimer <= 0) villainLaugh();
                updateBoss(dt);
                spawnAttacks(dt);
                recharge(dt);
                helper(dt);
                break;
            case ST_TAUNT:
                bx += (viewW / 2f - bx) * Math.min(1, dt * 2);
                by += (BOSS_Y - by) * Math.min(1, dt * 2);
                recharge(dt);
                if (stateT >= TAUNT) {
                    phase++;
                    phaseHp = PHASE_HP[phase];
                    phaseLog.append(phase);
                    attackT = 1.8f;
                    lastKind = -1;
                    setState(ST_FIGHT);
                }
                break;
            case ST_DEFEAT:
                updateDefeat(dt);
                break;
            default:
                break;
        }
        updateAttacks(dt);
        updateFruits(dt);
        updatePuffs(dt);
    }

    private void setState(int s) {
        state = s;
        stateT = 0;
    }

    private void recharge(float dt) {
        if (ammo >= MAX_AMMO) {
            recharge = 0;
            return;
        }
        recharge += dt;
        if (recharge >= RECHARGE) {
            recharge = 0;
            ammo++;
            sound(Game.S_BUTTON);
        }
    }

    private void updatePair(float dt) {
        if (holdDir != 0) {
            facing = holdDir;
            px += holdDir * WALK_SPEED * dt;
            runAnim += dt;
            targetX = -1;
        } else if (targetX >= 0) {
            float d = targetX - px;
            float step = WALK_SPEED * 1.4f * dt;
            if (Math.abs(d) <= step) {
                px = targetX;
                targetX = -1;
            } else {
                px += sign(d) * step;
                facing = d < 0 ? -1 : 1;
                runAnim += dt;
            }
        }
        px = Math.max(minX(), Math.min(maxX(), px));
        if (state != ST_DEFEAT && holdDir == 0 && targetX < 0 && Math.abs(bx - px) > 4) facing = bx > px ? 1 : -1;
    }

    private void updateBoss(float dt) {
        if (diveT >= 0) {
            updateDive(dt);
            return;
        }
        boolean announcing = false;
        for (Attack a : attacks) if (!a.done && !a.released()) announcing = true;
        float sp = announcing ? 0 : bossSpeed();
        bx += bdir * sp * dt;
        if (bx > bossMaxX()) {
            bx = bossMaxX();
            bdir = -1;
        }
        if (bx < bossMinX()) {
            bx = bossMinX();
            bdir = 1;
        }
        if (!announcing && rnd.nextFloat() < dt * 0.2f) bdir = -bdir;
        float targetY = BOSS_Y + (float) Math.sin(time * 2f) * 4;
        by += (targetY - by) * Math.min(1, dt * 3);
    }

    private void updateDive(float dt) {
        diveT += dt;
        float warn = diveWarn, fall = diveFall, hold = 0.4f, rise = 0.9f;
        if (diveT < warn) {
            by += (BOSS_Y - 6 - by) * Math.min(1, dt * 4);
            diveFromX = bx;
            diveFromY = by;
        } else if (diveT < warn + fall) {
            float k = (diveT - warn) / fall;
            bx = diveFromX + (diveTx - diveFromX) * k;
            by = diveFromY + (GROUND - 36 - diveFromY) * k * k;
        } else if (diveT < warn + fall + hold) {
            bx = diveTx;
            by = GROUND - 36;
        } else if (diveT < warn + fall + hold + rise) {
            by += (BOSS_Y - by) * Math.min(1, dt * 3);
        } else {
            by = BOSS_Y;
            diveT = -1;
        }
    }

    private void spawnAttacks(float dt) {
        if (!attacksOn) return;
        attackT -= dt;
        if (attackT > 0 || diveT >= 0) return;
        if (activeCount() > 0) {
            attackT = 0.3f;
            return;
        }
        spawn(pickKind());
        attackT = attackInterval() * (0.85f + rnd.nextFloat() * 0.3f);
    }

    int pickKind() {
        if (phase == 0) return BALL;
        if (phase == 1) return GEARS;
        // angry phase: dives, with a faster ball in between
        return lastKind == DIVE ? BALL : DIVE;
    }

    /** Aim: the pair's spot, or beside it when the child does nothing for a while (he is a bad shot when lazy). */
    private float aimX() {
        float x = px;
        if (idleMercy()) {
            float away = impactRadius() + 30;
            x += px < viewW / 2f ? away : -away;
        }
        return Math.max(20, Math.min(viewW - 20, x));
    }

    void spawn(int kind) {
        lastKind = kind;
        if (kind == DIVE || rnd.nextFloat() < 0.4f) villainLaugh();
        kindsSeen |= 1 << kind;
        float warn = warnFor(kind);
        minWarn = Math.min(minWarn, warn);
        if (kind == DIVE) {
            diveT = 0;
            diveWarn = warn;
            diveFall = flightFor(DIVE);
            diveTx = aimX();
            Attack a = new Attack();
            a.kind = DIVE;
            a.warnTotal = a.warn = warn;
            a.flight = flightFor(DIVE);
            a.tx = diveTx;
            a.ty = GROUND;
            a.radius = 30 + halfW() * 0.3f;
            attacks.add(a);
        } else if (kind == GEARS) {
            float x1 = aimX();
            float off = 50 + rnd.nextFloat() * 20;
            float x2 = x1 + (x1 > viewW / 2f ? -off : off);
            x2 = Math.max(20, Math.min(viewW - 20, x2));
            for (float tx : new float[]{x1, x2}) {
                Attack a = new Attack();
                a.kind = GEARS;
                a.warnTotal = a.warn = warn;
                a.flight = flightFor(GEARS) + (tx == x2 ? 0.25f : 0);
                a.sx = a.x = tx;
                a.sy = a.y = -10;
                a.tx = tx;
                a.ty = GROUND - 8;
                a.radius = impactRadius();
                attacks.add(a);
            }
            sound(Game.S_BEEP);
        } else {
            Attack a = new Attack();
            a.kind = BALL;
            a.warnTotal = a.warn = warn;
            a.flight = flightFor(BALL);
            a.sx = a.x = bx;
            a.sy = a.y = by + 14;
            a.tx = aimX();
            a.ty = GROUND - 8;
            a.radius = impactRadius();
            attacks.add(a);
            sound(Game.S_BEEP);
        }
        maxActiveSeen = Math.max(maxActiveSeen, activeCount());
    }

    /** Test helper: a ready attack that lands at tx after `flight` seconds, already announced. */
    Attack place(int kind, float tx, float flight) {
        Attack a = new Attack();
        a.kind = kind;
        a.warn = 0;
        a.warnTotal = 0.5f;
        a.flight = flight;
        a.sx = a.x = tx;
        a.sy = a.y = -10;
        a.tx = tx;
        a.ty = GROUND - 8;
        a.radius = impactRadius();
        attacks.add(a);
        return a;
    }

    private void updateAttacks(float dt) {
        for (Attack a : attacks) {
            if (a.done) continue;
            if (!a.released()) {
                a.warn -= dt;
                if (a.released() && a.kind != DIVE) {
                    sound(Game.S_WHOOSH);
                    if (a.kind == BALL) {
                        a.sx = a.x = bx;
                        a.sy = a.y = by + 14;
                    }
                }
                continue;
            }
            if (a.landed) {
                a.pop -= dt;
                if (a.pop <= 0) a.done = true;
                else tryHit(a);
                continue;
            }
            a.age += dt;
            float k = Math.min(1, a.age / a.flight);
            if (a.kind == DIVE) {
                if (k >= 1) land(a);
            } else if (a.kind == BALL) {
                a.x = a.sx + (a.tx - a.sx) * k;
                a.y = a.sy + (a.ty - a.sy) * k - 46 * 4 * k * (1 - k);
                if (k >= 1) land(a);
            } else {
                a.x = a.tx;
                a.y = a.sy + (a.ty - a.sy) * k * k;
                if (k >= 1) land(a);
            }
        }
        attacks.removeIf(a -> a.done);
    }

    private void land(Attack a) {
        a.landed = true;
        a.pop = 0.4f;
        a.x = a.tx;
        a.y = a.ty;
        shake = a.kind == DIVE ? 0.3f : 0.12f;
        sound(a.kind == DIVE ? Game.S_STOMP : Game.S_BUMP);
        puff(0, a.tx, GROUND - 4, 0, -8, a.kind == DIVE ? 12 : 8, 0.5f, 0xFFFFFFFF);
        tryHit(a);
    }

    private void tryHit(Attack a) {
        if (a.hurt || blink > 0 || state == ST_DEFEAT) return;
        if (!a.landed) return;
        if (Math.abs(px - a.tx) < a.radius) {
            a.hurt = true;
            hitPair();
        }
    }

    void hitPair() {
        hits++;
        blink = BLINK;
        wobble = WOBBLE;
        addCoins(-HIT_COST);
        sound(Game.S_BUMP);
        laugh = 1f;
        if (hits == 1 || hits % 4 == 0) tip(Lines.get("stage.boss.tip_circle"));
    }

    private void helper(float dt) {
        if (idleT < IDLE_HELP) return;
        helperT -= dt;
        if (helperT <= 0) {
            throwFruit(true);
            helperT = HELP_EVERY;
        }
    }

    private void updateFruits(float dt) {
        for (Fruit f : fruits) {
            if (f.done) continue;
            f.age += dt;
            float k = Math.min(1, f.age / FRUIT_FLIGHT);
            if (state == ST_DEFEAT) {
                f.done = true;
                continue;
            }
            // always flying to where he is now: auto aim
            f.x = f.sx + (bx - f.sx) * k;
            f.y = f.sy + (by - f.sy) * k - 22 * 4 * k * (1 - k);
            if (k >= 1) {
                f.done = true;
                if (state == ST_FIGHT) hitBoss(f);
            }
        }
        fruits.removeIf(f -> f.done);
    }

    void hitBoss(Fruit f) {
        phaseHp--;
        bossHits++;
        hurt = 0.6f;
        sound(Game.S_FRUIT);
        puff(1, bx + (rnd.nextFloat() - 0.5f) * 20, by - 28, 0, -20, 3, 0.5f, 0xFFFFE14A);
        if (!f.helper) {
            addCoins(1);
            if (sayCount < 4 && rnd.nextFloat() < 0.5f) {
                say("en", FRUIT_EN[f.kind]);
                sayCount++;
            }
        }
        if (phaseHp <= 0) {
            attacks.clear();
            diveT = -1;
            if (phase < 2) {
                setState(ST_TAUNT);
                sound(Game.S_BOING);
                if (phase == 0) bossSays(Lines.get("stage.boss.taunt"), null, TAUNT - 0.2f);
                else {
                    bossSays(Lines.get("stage.boss.angry_1"), Lines.get("stage.boss.angry_2"), TAUNT - 0.2f);
                    talk(0, Lines.get("stage.boss.he_is_angry_watch_out"));
                }
            } else {
                startDefeat();
            }
        }
    }

    void startDefeatForTest() {
        startDefeat();
    }

    private void startDefeat() {
        setState(ST_DEFEAT);
        defeatStart = time;
        sputter = true;
        attacks.clear();
        hurt = 9f;
        sound(Game.S_CRASH);
        bossSays(Lines.get("stage.boss.defeat"), null, 1.6f);
    }

    private void updateDefeat(float dt) {
        float t = stateT;
        if (t < 1.6f) {
            // the machine shakes and coughs a few big clouds
            by += (BOSS_Y + 10 - by) * Math.min(1, dt * 2);
            if (rnd.nextFloat() < dt * 3) puff(0, bx + (rnd.nextFloat() - 0.5f) * 40, by - 12, 0, -14, 7, 0.9f, 0xFFB8B8C0);
        } else {
            if (!popped) {
                popped = true;
                sound(Game.S_BREAK);
                sound(Game.S_BOING);
                for (int i = 0; i < 7; i++) {
                    double a = i * Math.PI * 2 / 7;
                    puff(0, bx + (float) Math.cos(a) * 12, by + (float) Math.sin(a) * 8, (float) Math.cos(a) * 26,
                            (float) Math.sin(a) * 18, 10, 1.1f, i % 2 == 0 ? 0xFFFFFFFF : 0xFFD6D6DE);
                }
                puff(0, bx, by, 0, 0, 16, 1.0f, 0xFFFFFFFF);
                for (int i = 0; i < 3; i++) puff(1, bx + (i - 1) * 24, by - 16, (i - 1) * 14, -24, 4, 1f, 0xFFFFE14A);
                umbrella = true;
                umbX = bx;
                umbY = by;
                bossSays(Lines.get("stage.boss.retreat"), null, 2.6f);
            }
            umbX += 22 * dt;
            umbY -= 14 * dt;
            if (t > 3.6f && !lockBroken) {
                lockBroken = true;
                sound(Game.S_BREAK);
                sound(Game.S_UNLOCK);
                for (int i = 0; i < 8; i++) {
                    puff(2, viewW / 2f, 120, (i - 3.5f) * 14, -30 - rnd.nextFloat() * 20, 4, 1.1f, CONFETTI[i % CONFETTI.length]);
                }
                talk(0, Lines.get("stage.boss.we_did_it"));
            }
            if (t > 4.4f && !ended) {
                ended = true;
                talk(1, Lines.get("stage.boss.now_to_school"));
                if (game.trio()) talk(2, Lines.get("stage.boss.yaaay_we_won"));
            }
        }
        if (t >= DEFEAT_END) finish();
    }

    private void updatePuffs(float dt) {
        for (Puff p : puffs) {
            p.life -= dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.kind == 2) p.vy += 60 * dt;
        }
        puffs.removeIf(p -> p.life <= 0);
    }
}
