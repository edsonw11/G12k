package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The final boss: DOUTOR PARAFUSO, a mad inventor in a round flying machine, guards the locked school gate.
 * The boy and his companion run, jump and throw fruits at him. Three phases (springs and toy bombs; shock waves and
 * boomerang gears; angry red with dives), every attack telegraphed. Defeat is cartoon: the machine breaks and he floats
 * away on an umbrella. No game over: a hit costs 2 coins and a blink; a child who does nothing gets help from the companion.
 */
final class BossStage extends Stage {
    // world
    static final float GROUND = 152f, BOSS_Y = 58f;
    static final float RUN_SPEED = 80f, JUMP_V = 168f, GRAVITY = 440f;
    static final float FRUIT_GRAVITY = 260f, FRUIT_FLIGHT = 0.72f;
    static final int[] PHASE_HP = {8, 9, 9};
    static final int TOTAL_HP = 26;
    static final int MAX_AMMO = 6, START_AMMO = 4;
    static final float MIN_WARN = 0.6f, BLINK = 2f, WOBBLE = 0.6f;
    static final float IDLE_HELP = 6f, HELP_EVERY = 3.4f;
    static final float INTRO = 2.6f, TAUNT = 3f, DEFEAT_END = 7.5f;
    static final int HIT_COST = 2;

    // states
    static final int ST_INTRO = 0, ST_FIGHT = 1, ST_TAUNT = 2, ST_DEFEAT = 3;
    // attack kinds
    static final int SPRING = 0, BOMB = 1, WAVE = 2, GEAR = 3, DIVE = 4, KINDS = 5;
    // boss actions
    static final int B_MOVE = 0, B_SLAM = 1, B_DIVE_WARN = 2, B_DIVE_DOWN = 3, B_DIVE_HOLD = 4, B_RISE = 5;

    static final String[] FRUIT_EN = {"APPLE", "BANANA", "ORANGE", "STRAWBERRY"};
    static final String[] FRUIT_ES = {"MANZANA", "PLÁTANO", "NARANJA", "FRESA"};

    static final class Attack {
        int kind;
        float x, y, vx, vy;
        float warn, warnTotal, age, flight;
        int dir, side;
        boolean onGround, done;
        float fuse, pop;

        boolean released() {
            return warn <= 0;
        }
    }

    static final class Fruit {
        float x, y, vx, vy;
        int kind;
        boolean helper, done;
    }

    /** A falling fruit (kind 0) or a fruit basket on the ground (kind 1). */
    static final class Drop {
        int kind, fruit;
        float x, y, life;
        boolean landed, done;
    }

    /** kind 0 confetti, 1 smoke, 2 machine part, 3 star. */
    static final class Particle {
        int kind, color;
        float x, y, vx, vy, life, max, spin;
    }

    static final class FloatText {
        String text;
        float x, y, life;
    }

    final List<Attack> attacks = new ArrayList<>();
    final List<Fruit> fruits = new ArrayList<>();
    final List<Drop> drops = new ArrayList<>();
    final List<Particle> particles = new ArrayList<>();
    final List<FloatText> texts = new ArrayList<>();

    int state = ST_INTRO;
    float stateT;

    // the pair
    float px, jumpH, jumpV;
    int holdDir, facing = 1, downs;
    float wobble, blink, runAnim;
    int hits;
    int ammo = START_AMMO;
    float throwCd, sinceThrow, idleT, helperT = 0.8f, throwAnim;

    // the boss
    int phase, phaseHp = PHASE_HP[0], bossHits;
    float bx, by = -40, bvx, bvy, prevBx, prevBy;
    int bdir = 1;
    int action = B_MOVE;
    float actionT, diveX, hurt, laugh, shake, spin;
    String line1 = "MUAHAHA!", line2;
    float lineT = 2.4f;
    float attackT = 1.4f;
    int lastKind = -1, sameKind;
    boolean firstWave = true;

    // the end
    boolean sputter, spinning, umbrella, lockBroken, ended;
    float umbX, umbY, machineY, machineSpin;

    // drops
    float dropT = 1.2f, basketT = 6f;

    // talk and teaching
    float tipCd = 3f, sayCd, jumpSayCd;
    int sayCount, boyHits;

    // test hooks and records
    boolean attacksOn = true;
    final StringBuilder phaseLog = new StringBuilder("0");
    int kindsSeen;
    float minWarn = 99f;
    boolean hitBeforeWarn;
    int helperThrows, playerThrows;
    float defeatStart = -1;

    BossStage(Game game, long seed) {
        super(game, seed);
        px = viewW * 0.3f;
        bx = viewW * 0.62f;
        prevBx = bx;
        prevBy = by;
        talk(0, "VAMOS, " + game.who().call + "! JOGA A FRUTA!");
        if (game.trio()) talk(2, "BORA, GENTE! TODO MUNDO JUNTO!");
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
        return 44;
    }

    float bossMaxX() {
        return viewW - 44;
    }

    float feetY() {
        return GROUND - jumpH;
    }

    /** 0 normal, up to 0.45 when the child takes many hits: slower, fewer and more announced attacks. */
    float ease() {
        return Math.min(0.45f, Math.max(0, hits - 3) * 0.05f);
    }

    float attackInterval() {
        float base = phase == 0 ? 2.5f : phase == 1 ? 2.1f : 1.7f;
        return base * (1 + ease());
    }

    float warnFor(int kind) {
        float base = kind == SPRING ? 0.9f : kind == BOMB ? 1.0f : kind == WAVE ? 1.1f : kind == GEAR ? 0.9f : 1.3f;
        if (phase == 2) base *= 0.85f;
        return Math.max(MIN_WARN, base * (1 + ease() * 0.6f));
    }

    float bossSpeed() {
        float base = phase == 0 ? 42f : phase == 1 ? 62f : 82f;
        return base * (1 - ease() * 0.3f);
    }

    int maxActive() {
        return phase == 0 ? 2 : phase == 1 ? 3 : 4;
    }

    boolean showHint() {
        return state != ST_DEFEAT && (time < 6 || idleT > 4);
    }

    boolean showThrowHint() {
        return state == ST_FIGHT && sinceThrow > 4 && ammo > 0;
    }

    float buttonX() {
        return viewW - 22;
    }

    float buttonY() {
        return 158;
    }

    boolean inButton(float x, float y) {
        float dx = x - buttonX(), dy = y - buttonY();
        return dx * dx + dy * dy < 22 * 22;
    }

    boolean onBoss(float x, float y) {
        return state != ST_DEFEAT && Math.abs(x - bx) < 38 && Math.abs(y - by) < 36;
    }

    boolean bossAngry() {
        return phase == 2;
    }

    private float sign(float v) {
        return v < 0 ? -1 : 1;
    }

    private void floatText(String s, float x, float y) {
        FloatText t = new FloatText();
        t.text = s;
        t.x = x;
        t.y = y;
        t.life = 1f;
        texts.add(t);
    }

    private void burst(int kind, float x, float y, int n, float speed) {
        for (int i = 0; i < n; i++) {
            Particle p = new Particle();
            p.kind = kind;
            p.x = x;
            p.y = y;
            double a = rnd.nextDouble() * Math.PI * 2;
            float v = speed * (0.4f + rnd.nextFloat() * 0.6f);
            p.vx = (float) Math.cos(a) * v;
            p.vy = (float) Math.sin(a) * v - (kind == 0 ? speed * 0.4f : 0);
            p.max = p.life = kind == 1 ? 0.9f + rnd.nextFloat() * 0.6f : 0.8f + rnd.nextFloat() * 0.8f;
            p.color = CONFETTI[rnd.nextInt(CONFETTI.length)];
            p.spin = rnd.nextFloat() * 6;
            particles.add(p);
        }
    }

    static final int[] CONFETTI = {0xFFFF5A5A, 0xFFFFD23F, 0xFF4FC3F7, 0xFF7CD95B, 0xFFE07BFF, 0xFFFF9F43};

    private void bossSays(String a, String b, float seconds) {
        line1 = a;
        line2 = b;
        lineT = seconds;
    }

    private void tip(String s) {
        if (tipCd > 0) return;
        talk(0, s);
        tipCd = 5f;
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float x, float y) {
        idleT = 0;
        downs++;
        if (inButton(x, y) || onBoss(x, y)) {
            throwFruit(false);
            return;
        }
        if (x < viewW / 3f) {
            holdDir = -1;
        } else if (x > viewW * 2 / 3f) {
            holdDir = 1;
        } else {
            jump();
        }
    }

    @Override
    void onMove(float x, float y) {
        if (holdDir == 0) return;
        idleT = 0;
        if (x < viewW / 3f) holdDir = -1;
        else if (x > viewW * 2 / 3f) holdDir = 1;
    }

    @Override
    void onUp(float x, float y) {
        downs = Math.max(0, downs - 1);
        boolean middle = x >= viewW / 3f && x <= viewW * 2 / 3f;
        if (downs == 0 || !middle) holdDir = 0;
    }

    void jump() {
        if (jumpH > 0.01f || jumpV > 0) return;
        jumpV = JUMP_V;
        sound(Game.S_JUMP);
    }

    /** Throws a fruit at the boss in an arc, aimed where he will be. helper: the companion throws it, no ammo used. */
    boolean throwFruit(boolean helper) {
        if (state != ST_FIGHT) return false;
        if (!helper) {
            if (throwCd > 0) return false;
            if (ammo <= 0) {
                sound(Game.S_BEEP);
                floatText("0", px, feetY() - 40);
                tip("PEGA AS FRUTAS!");
                return false;
            }
            ammo--;
            throwCd = 0.3f;
            sinceThrow = 0;
            playerThrows++;
            throwAnim = 0.3f;
        } else {
            helperThrows++;
        }
        Fruit f = new Fruit();
        f.helper = helper;
        f.kind = rnd.nextInt(4);
        f.x = helper ? px - facing * 10 : px + facing * 4;
        f.y = feetY() - 24;
        float t = FRUIT_FLIGHT;
        float tx = predictBossX(t), ty = Math.min(GROUND - 30, by + bvy * t);
        f.vx = (tx - f.x) / t;
        f.vy = (ty - f.y - 0.5f * FRUIT_GRAVITY * t * t) / t;
        fruits.add(f);
        sound(Game.S_WHOOSH);
        return true;
    }

    /** Where the boss will be after t seconds, bouncing at the sides like his patrol does. */
    float predictBossX(float t) {
        float x = bx + bvx * t;
        float lo = bossMinX(), hi = bossMaxX();
        if (action == B_MOVE) {
            if (x > hi) x = hi - (x - hi);
            if (x < lo) x = lo + (lo - x);
        }
        return Math.max(lo - 10, Math.min(hi + 10, x));
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        stateT += dt;
        idleT += dt;
        sinceThrow += dt;
        tipCd -= dt;
        sayCd -= dt;
        jumpSayCd -= dt;
        throwCd -= dt;
        throwAnim -= dt;
        blink = Math.max(0, blink - dt);
        wobble = Math.max(0, wobble - dt);
        hurt = Math.max(0, hurt - dt);
        laugh = Math.max(0, laugh - dt);
        shake = Math.max(0, shake - dt);
        lineT = Math.max(0, lineT - dt);

        updatePair(dt);
        switch (state) {
            case ST_INTRO:
                by += (BOSS_Y - by) * Math.min(1, dt * 2.5f);
                if (stateT >= INTRO) setState(ST_FIGHT);
                break;
            case ST_FIGHT:
                updateBoss(dt);
                spawnAttacks(dt);
                helper(dt);
                break;
            case ST_TAUNT:
                bx += (viewW / 2f - bx) * Math.min(1, dt * 2);
                by += (BOSS_Y - 6 - by) * Math.min(1, dt * 2);
                if (stateT >= TAUNT) {
                    phase++;
                    phaseHp = PHASE_HP[phase];
                    phaseLog.append(phase);
                    attackT = 1.2f;
                    action = B_MOVE;
                    if (phase == 2) {
                        bossSays("AGORA EU FIQUEI", "BRAVO!", 2f);
                        tip("ELE TÁ BRAVO! CUIDADO!");
                    }
                    setState(ST_FIGHT);
                }
                break;
            case ST_DEFEAT:
                updateDefeat(dt);
                break;
            default:
                break;
        }
        bvx = (bx - prevBx) / dt;
        bvy = (by - prevBy) / dt;
        prevBx = bx;
        prevBy = by;
        spin += dt * (bossAngry() ? 26 : 18);

        updateAttacks(dt);
        updateFruits(dt);
        updateDrops(dt);
        updateParticles(dt);
    }

    private void setState(int s) {
        state = s;
        stateT = 0;
    }

    private void updatePair(float dt) {
        if (holdDir != 0) {
            facing = holdDir;
            px += holdDir * RUN_SPEED * dt;
            runAnim += dt;
        }
        px = Math.max(minX(), Math.min(maxX(), px));
        if (jumpH > 0 || jumpV > 0) {
            jumpH += jumpV * dt;
            jumpV -= GRAVITY * dt;
            if (jumpH <= 0) {
                jumpH = 0;
                jumpV = 0;
            }
        }
        if (state != ST_DEFEAT && holdDir == 0 && Math.abs(bx - px) > 4) facing = bx > px ? 1 : -1;
    }

    private void updateBoss(float dt) {
        actionT += dt;
        float sp = bossSpeed();
        switch (action) {
            case B_MOVE:
                bx += bdir * sp * dt;
                if (bx > bossMaxX()) {
                    bx = bossMaxX();
                    bdir = -1;
                }
                if (bx < bossMinX()) {
                    bx = bossMinX();
                    bdir = 1;
                }
                if (rnd.nextFloat() < dt * 0.25f) bdir = -bdir;
                float targetY = BOSS_Y + (float) Math.sin(time * 2.2f) * 6;
                by += (targetY - by) * Math.min(1, dt * 3);
                break;
            case B_SLAM:
                by += (BOSS_Y + 22 - by) * Math.min(1, dt * 4);
                if (actionT > warnFor(WAVE) + 0.45f) action = B_MOVE;
                break;
            case B_DIVE_WARN:
                by += (BOSS_Y - 8 - by) * Math.min(1, dt * 4);
                if (actionT >= currentDiveWarn) {
                    action = B_DIVE_DOWN;
                    actionT = 0;
                    diveFromX = bx;
                    diveFromY = by;
                    sound(Game.S_DASH);
                }
                break;
            case B_DIVE_DOWN: {
                float k = Math.min(1, actionT / 0.5f);
                bx = diveFromX + (diveX - diveFromX) * k;
                by = diveFromY + (GROUND - 34 - diveFromY) * k * k;
                if (k >= 1) {
                    action = B_DIVE_HOLD;
                    actionT = 0;
                    shake = 0.3f;
                    sound(Game.S_STOMP);
                }
                break;
            }
            case B_DIVE_HOLD:
                if (actionT > 0.35f) {
                    action = B_RISE;
                    actionT = 0;
                }
                break;
            case B_RISE:
                by += (BOSS_Y - by) * Math.min(1, dt * 2.5f);
                if (actionT > 0.9f) action = B_MOVE;
                break;
            default:
                break;
        }
    }

    private float currentDiveWarn, diveFromX, diveFromY;

    private void spawnAttacks(float dt) {
        if (!attacksOn) return;
        attackT -= dt;
        if (attackT > 0 || action != B_MOVE) return;
        int active = 0;
        for (Attack a : attacks) if (!a.done) active++;
        if (active >= maxActive()) {
            attackT = 0.3f;
            return;
        }
        spawn(pickKind());
        attackT = attackInterval() * (0.8f + rnd.nextFloat() * 0.4f);
    }

    int pickKind() {
        if (phase >= 1 && firstWave) {
            firstWave = false;
            return WAVE;
        }
        int k;
        do {
            float r = rnd.nextFloat();
            if (phase == 0) k = r < 0.5f ? SPRING : BOMB;
            else if (phase == 1) k = r < 0.2f ? SPRING : r < 0.35f ? BOMB : r < 0.7f ? WAVE : GEAR;
            else k = r < 0.15f ? SPRING : r < 0.3f ? BOMB : r < 0.55f ? WAVE : r < 0.75f ? GEAR : DIVE;
        } while (k == lastKind && sameKind >= 2);
        return k;
    }

    void spawn(int kind) {
        sameKind = kind == lastKind ? sameKind + 1 : 0;
        lastKind = kind;
        float w = warnFor(kind);
        int dir = px < bx ? -1 : 1;
        if (kind == WAVE) {
            for (int d = -1; d <= 1; d += 2) {
                Attack a = newAttack(kind, w);
                a.dir = d;
                a.x = bx;
                a.y = GROUND;
                attacks.add(a);
            }
            action = B_SLAM;
            actionT = 0;
            sound(Game.S_TWEET);
            if (jumpSayCd <= 0) {
                if (sayCount++ % 2 == 0) say("en", "JUMP");
                else say("es", "SALTA");
                jumpSayCd = 7f;
            }
            return;
        }
        Attack a = newAttack(kind, w);
        a.dir = dir;
        a.side = dir;
        a.x = bx + dir * 22;
        a.y = by + 24;
        if (kind == DIVE) {
            diveX = Math.max(bossMinX(), Math.min(bossMaxX(), px));
            action = B_DIVE_WARN;
            actionT = 0;
            currentDiveWarn = w;
            a.x = diveX;
            a.y = GROUND;
            sound(Game.S_POLICE);
            bossSays("LÁ VOU EU!", null, 1.2f);
        } else if (kind == BOMB) {
            sound(Game.S_BEEP);
        } else if (kind == GEAR) {
            sound(Game.S_WHOOSH);
        } else {
            sound(Game.S_BUTTON);
        }
        attacks.add(a);
    }

    private Attack newAttack(int kind, float w) {
        Attack a = new Attack();
        a.kind = kind;
        a.warn = a.warnTotal = w;
        kindsSeen |= 1 << kind;
        minWarn = Math.min(minWarn, w);
        return a;
    }

    /** Test hook: an attack already released at x,y (no warning), moving with vx. */
    Attack place(int kind, float x, float y, float vx) {
        Attack a = new Attack();
        a.kind = kind;
        a.x = x;
        a.y = y;
        a.vx = vx;
        a.dir = vx < 0 ? -1 : 1;
        a.onGround = true;
        a.fuse = 3f;
        attacks.add(a);
        return a;
    }

    private void updateAttacks(float dt) {
        for (Attack a : attacks) {
            if (a.done) continue;
            a.age += dt;
            if (a.warn > 0) {
                a.warn -= dt;
                if (a.kind == WAVE) a.x = bx;
                else if (a.kind != DIVE) {
                    a.x = bx + a.side * 22;
                    a.y = by + 24;
                }
                if (a.warn <= 0) release(a);
                continue;
            }
            a.flight += dt;
            moveAttack(a, dt);
            if (!a.done && harmful(a) && blink <= 0 && touches(a)) hitPair(a);
        }
        for (int i = attacks.size() - 1; i >= 0; i--) if (attacks.get(i).done) attacks.remove(i);
    }

    private void release(Attack a) {
        float slow = 1 - ease() * 0.3f;
        if (a.kind != WAVE) a.dir = px < a.x ? -1 : 1;
        switch (a.kind) {
            case SPRING:
                a.vx = a.dir * 42 * slow;
                a.vy = 0;
                sound(Game.S_BOING);
                break;
            case BOMB:
                a.vx = 0;
                a.vy = 0;
                a.fuse = 2.2f;
                break;
            case WAVE:
                a.vx = a.dir * (88 + phase * 10) * slow;
                a.y = GROUND;
                shake = 0.35f;
                sound(Game.S_STOMP);
                break;
            case GEAR:
                a.vx = a.dir * 130 * slow;
                a.vy = (GROUND - 9 - a.y) / 0.5f;
                sound(Game.S_WHOOSH);
                break;
            default:
                break;
        }
    }

    private void moveAttack(Attack a, float dt) {
        switch (a.kind) {
            case SPRING:
                a.vy += 400 * dt;
                a.x += a.vx * dt;
                a.y += a.vy * dt;
                if (a.y >= GROUND - 5) {
                    a.y = GROUND - 5;
                    a.vy = -175;
                }
                if (a.x < -10 || a.x > viewW + 10 || a.flight > 5) a.done = true;
                break;
            case BOMB:
                if (!a.onGround) {
                    a.vy += 400 * dt;
                    a.y += a.vy * dt;
                    if (a.y >= GROUND - 5) {
                        a.y = GROUND - 5;
                        a.onGround = true;
                        a.vx = (px < a.x ? -1 : 1) * 26 * (1 - ease() * 0.3f);
                    }
                } else if (a.pop > 0) {
                    a.pop -= dt;
                    if (a.pop <= 0) a.done = true;
                } else {
                    a.x += a.vx * dt;
                    a.fuse -= dt;
                    if (a.x < 6 || a.x > viewW - 6) a.vx = -a.vx;
                    if (a.fuse <= 0) popBomb(a);
                }
                break;
            case WAVE:
                a.x += a.vx * dt;
                if (a.x < -12 || a.x > viewW + 12) a.done = true;
                break;
            case GEAR:
                a.x += a.vx * dt;
                a.vx -= a.dir * 115 * dt;
                if (a.flight < 0.5f) a.y += a.vy * dt;
                else if (a.flight > 2.5f) a.y -= 90 * dt;
                else a.y = GROUND - 9;
                if (a.x < 6 && a.vx < 0 || a.x > viewW - 6 && a.vx > 0) a.vx = 0;
                if (a.y < -12 || a.flight > 4.5f) a.done = true;
                break;
            case DIVE:
                a.x = bx;
                a.y = by;
                if (action == B_MOVE) a.done = true;
                break;
            default:
                break;
        }
    }

    private void popBomb(Attack a) {
        a.pop = 0.25f;
        sound(Game.S_BREAK);
        burst(0, a.x, a.y, 14, 70);
    }

    boolean harmful(Attack a) {
        if (!a.released()) return false;
        if (a.kind == DIVE) return action == B_DIVE_DOWN && actionT > 0.25f || action == B_DIVE_HOLD;
        return true;
    }

    boolean touches(Attack a) {
        float hw = halfW(), top = feetY() - 28, bottom = feetY();
        switch (a.kind) {
            case WAVE:
                return Math.abs(a.x - px) < hw + 4 && bottom > GROUND - 10;
            case DIVE:
                return Math.abs(a.x - px) < hw + 24 && top < a.y + 26;
            case BOMB: {
                float r = a.pop > 0 ? 18 : 6;
                return a.x > px - hw - r && a.x < px + hw + r && a.y > top - r && a.y < bottom + r;
            }
            default: {
                float r = 6;
                return a.x > px - hw - r && a.x < px + hw + r && a.y > top - r && a.y < bottom + r;
            }
        }
    }

    void hitPair(Attack a) {
        if (a.age < a.warnTotal) hitBeforeWarn = true;
        hits++;
        addCoins(-HIT_COST);
        sound(Game.S_BUMP);
        blink = BLINK;
        wobble = WOBBLE;
        laugh = 1.2f;
        bossSays("MUAHAHA!", null, 1.2f);
        floatText("-" + HIT_COST, px, feetY() - 40);
        if (a.kind == BOMB && a.pop <= 0) popBomb(a);
        if (a.kind == WAVE || a.kind == GEAR || a.kind == BOMB) tip("PULA!");
        else if (sinceThrow > 4 && ammo > 0) tip("JOGA A FRUTA!");
        else tip("CORRE!");
    }

    private void helper(float dt) {
        if (sinceThrow < IDLE_HELP) {
            helperT = 0.8f;
            return;
        }
        helperT -= dt;
        if (helperT <= 0) {
            if (throwFruit(true)) {
                helperT = HELP_EVERY;
                if (helperThrows % 5 == 1) tip(game.trio() ? "A GENTE AJUDA!" : "EU AJUDO!");
            } else helperT = 0.5f;
        }
    }

    private void updateFruits(float dt) {
        for (Fruit f : fruits) {
            if (f.done) continue;
            f.vy += FRUIT_GRAVITY * dt;
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            if (state != ST_DEFEAT && Math.abs(f.x - bx) < 30 && f.y > by - 30 && f.y < by + 22) {
                f.done = true;
                if (state == ST_FIGHT) hitBoss(f);
                else {
                    burst(3, f.x, f.y, 3, 40);
                    sound(Game.S_BUTTON);
                }
                continue;
            }
            if (f.y > GROUND + 4 || f.x < -20 || f.x > viewW + 20) {
                f.done = true;
                burst(1, f.x, GROUND - 2, 3, 20);
            }
        }
        for (int i = fruits.size() - 1; i >= 0; i--) if (fruits.get(i).done) fruits.remove(i);
    }

    void hitBoss(Fruit f) {
        phaseHp--;
        bossHits++;
        hurt = 0.7f;
        sound(Game.S_STOMP);
        burst(3, f.x, f.y, 6, 60);
        floatText(phaseHp > 0 ? "POW!" : "UAU!", bx, by - 44);
        if (!f.helper) {
            boyHits++;
            addCoins(1);
            if (boyHits == 1 || boyHits % 7 == 0) talk(1, "TOMA ISSO!");
            if (game.trio() && boyHits % 9 == 4) talk(2, "ACERTOU!");
        }
        if (sayCd <= 0) {
            if (sayCount++ % 2 == 0) say("en", FRUIT_EN[f.kind]);
            else say("es", FRUIT_ES[f.kind]);
            sayCd = 2.5f;
        }
        if (phaseHp <= 0) {
            clearAttacks();
            if (phase < 2) {
                setState(ST_TAUNT);
                action = B_MOVE;
                laugh = 2f;
                bossSays("VOCÊS NUNCA VÃO", "CHEGAR NA ESCOLA!", 2.8f);
                sound(Game.S_HONK);
            } else {
                startDefeat();
            }
        }
    }

    private void clearAttacks() {
        for (Attack a : attacks) {
            if (a.released() || a.kind != WAVE) burst(0, a.x, a.y, 6, 50);
            a.done = true;
        }
        for (Fruit f : fruits) f.done = true;
    }

    private void startDefeat() {
        setState(ST_DEFEAT);
        defeatStart = time;
        sputter = true;
        machineY = by;
        hurt = 9f;
        sound(Game.S_CRASH);
        bossSays("NÃÃÃO! MINHA MÁQUINA!", null, 2f);
    }

    private void updateDefeat(float dt) {
        float t = stateT;
        if (t < 2f) {
            // sputter: smoke, parts fly off, the machine wobbles down
            machineY += (BOSS_Y + 18 - machineY) * Math.min(1, dt * 1.5f);
            by = machineY + (float) Math.sin(time * 30) * 2;
            if (rnd.nextFloat() < dt * 14) burst(1, bx + rnd.nextFloat() * 40 - 20, by - 10, 1, 15);
            if (rnd.nextFloat() < dt * 3) {
                burst(2, bx, by, 1, 110);
                sound(Game.S_BREAK);
            }
        } else if (t < 3f) {
            if (!spinning) {
                spinning = true;
                sound(Game.S_SKID);
            }
            machineSpin += dt * 20;
            by = machineY;
        } else {
            if (!umbrella) {
                umbrella = true;
                umbX = bx;
                umbY = by - 20;
                sound(Game.S_BOING);
                bossSays("EU VOLTO!", null, 3.5f);
                burst(1, bx, by, 10, 40);
            }
            umbX += 24 * dt;
            umbY -= 16 * dt;
            machineY = Math.min(GROUND - 12, machineY + 90 * dt);
            by = machineY;
            if (t > 4f && !lockBroken) {
                lockBroken = true;
                sound(Game.S_BREAK);
                sound(Game.S_UNLOCK);
                burst(0, viewW / 2f, 110, 50, 120);
                talk(0, "CONSEGUIMOS!");
            }
            if (t > 4.6f && !ended) {
                ended = true;
                talk(1, "AGORA PRA ESCOLA!");
                if (game.trio()) talk(2, "UHUUL! GANHAMOS!");
            }
            if (rnd.nextFloat() < dt * 10) burst(0, rnd.nextFloat() * viewW, -4, 1, 30);
        }
        if (t >= DEFEAT_END) finish();
    }

    private void updateDrops(float dt) {
        if (state == ST_FIGHT || state == ST_TAUNT) {
            dropT -= dt;
            if (dropT <= 0) {
                Drop d = new Drop();
                d.kind = 0;
                d.fruit = rnd.nextInt(4);
                d.x = 16 + rnd.nextFloat() * (viewW - 32);
                d.y = -8;
                d.life = 3.5f;
                drops.add(d);
                dropT = ammo == 0 ? 1f + rnd.nextFloat() * 0.5f : 1.6f + rnd.nextFloat();
            }
            basketT -= dt;
            if (basketT <= 0) {
                boolean have = false;
                for (Drop d : drops) if (d.kind == 1) have = true;
                if (!have) {
                    Drop d = new Drop();
                    d.kind = 1;
                    float x;
                    int tries = 0;
                    do {
                        x = 20 + rnd.nextFloat() * (viewW - 40);
                    } while (Math.abs(x - px) < 50 && ++tries < 10);
                    d.x = Math.min(viewW - 50, x);
                    d.y = GROUND - 6;
                    d.landed = true;
                    d.life = 9f;
                    drops.add(d);
                    sound(Game.S_DOORBELL);
                }
                basketT = 9f;
            }
        }
        float hw = halfW();
        for (Drop d : drops) {
            if (d.done) continue;
            if (!d.landed) {
                d.y += 38 * dt;
                d.x += (float) Math.sin(time * 3 + d.fruit) * 10 * dt;
                if (d.y >= GROUND - 6) {
                    d.y = GROUND - 6;
                    d.landed = true;
                }
            } else {
                d.life -= dt;
                if (d.life <= 0) d.done = true;
            }
            if (!d.done && Math.abs(d.x - px) < hw + 5 && d.y > feetY() - 36 && d.y < feetY() + 6) {
                d.done = true;
                if (d.kind == 0) {
                    ammo = Math.min(MAX_AMMO, ammo + 1);
                    addFruit();
                    floatText("+1", d.x, d.y - 10);
                } else {
                    ammo = Math.min(MAX_AMMO, ammo + 4);
                    sound(Game.S_FRUIT);
                    floatText("+4", d.x, d.y - 14);
                }
                burst(3, d.x, d.y, 4, 40);
            }
        }
        for (int i = drops.size() - 1; i >= 0; i--) if (drops.get(i).done) drops.remove(i);
    }

    private void updateParticles(float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= dt;
            if (p.life <= 0) {
                particles.remove(i);
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.kind == 1) {
                p.vy -= 10 * dt;
                p.vx *= 1 - dt;
            } else {
                p.vy += (p.kind == 0 ? 60 : 220) * dt;
                p.vx *= 1 - dt * (p.kind == 0 ? 1.5f : 0.2f);
            }
            p.spin += dt * 8;
        }
        for (int i = texts.size() - 1; i >= 0; i--) {
            FloatText t = texts.get(i);
            t.life -= dt;
            t.y -= 18 * dt;
            if (t.life <= 0) texts.remove(i);
        }
    }
}
