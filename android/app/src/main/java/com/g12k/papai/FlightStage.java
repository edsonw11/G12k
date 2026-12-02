package com.g12k.papai;

import com.g12k.papai.combat.HeliAssist;
import com.g12k.papai.combat.HeliDizzy;
import com.g12k.papai.combat.HeliGoalRules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The flight: a side view over cities, forests, beaches, farms and (sometimes) mountains, scrolling right to left by itself.
 * Flappy style controls: every tap flaps up, a soft gravity pulls down, the fall speed is capped. Holding a finger flaps
 * again and again. Touching the sky band or the ground line only bumps (1 coin, a blink), never more. After AUTO_AFTER
 * seconds without a tap an auto pilot flaps gently around the safe altitude (a bit slower), so the stage always ends.
 * The plane rolls down a runway, takes off, flies through rings, around birds and storm clouds, and the PLAYER lands it:
 * a glide path guide shows where to be, a gentle touchdown on the runway lands, a high, short or steep one bounces and
 * goes around (after 3 go arounds the tower helps), then the player holds the screen to brake.
 * The helicopter lifts off a roof and flies between tall buildings, cranes and bridges (Flappy style gates). If it hits
 * a gate or touches the ground it loses one of 3 hearts (LivesRules: a 1.5 s blink, no coins lost). The 3rd heart lost is
 * a crash (cartoon spin and smoke, nobody is hurt) and the screen restarts from its beginning with 3 hearts after a
 * short get ready (TENTE DE NOVO). Gates start wide and narrow over the course; after 3 crashes they widen; after 5 the
 * tower helps (hits are soft, auto pilot) so a small child always finishes. A plane hit never ends anything: a blink and 2 coins.
 * The helicopter also shoots (FIRE button or a tap on a target; PopShooter, unlimited ammo, 0.4 s cooldown) at floating
 * targets with a letter or a word (PopTargetRules rounds; a wrong one only wobbles) and at enemy drones that throw slow
 * foam balls (1 heart). Rare heart pickups heal one. An idle child gets auto fire and calmer targets.
 *
 * Fairness: the world is cut into slots. Every slot has a free corridor (cy +- h). Ground obstacles stay below it, sky
 * obstacles stay above or below it, coins are inside it, and neighbour corridors always overlap, so a free path exists.
 * When the child is idle the aircraft keeps the middle and the corridors drift to the middle.
 */
final class FlightStage extends Stage {
    static final int CITY = 0, FOREST = 1, BEACH = 2, FARM = 3, MOUNTAIN = 4;
    static final String[] EN = {"CITY", "FOREST", "BEACH", "FARM", "MOUNTAIN"};
    static final String[] ES = {"CIUDAD", "BOSQUE", "PLAYA", "GRANJA", "MONTAÑA"};

    // object kinds: ground obstacles, sky obstacles, pickups, decoration
    static final int K_BUILDING = 0, K_TREE = 1, K_PALM = 2, K_SILO = 3, K_BARN = 4, K_PEAK = 5;
    static final int K_BIRD = 10, K_GULL = 11, K_BALLOON = 12, K_KITE = 13, K_STORM = 14;
    static final int K_CRANE = 15, K_BRIDGE = 16;
    static final int K_COIN = 20, K_FRUIT = 21, K_STAR = 22, K_RING = 23, K_HEART = 24;
    static final int K_COW = 30, K_UMBRELLA = 31, K_BUSH = 32, K_CAR = 33;

    static final int GROUND = 0, CLIMB = 1, CRUISE = 2, LANDING = 3, ROLLOUT = 4, CRASH = 5, PREPARE = 6, AROUND = 7;

    // plane landing
    static final float APPROACH = 370f;     // distance from the start of the approach to the runway
    static final float RUNWAY_LEN = 360f;
    static final float TOUCH_OFF = 50f;     // the glide path meets the ground this far into the runway
    static final float PATH_Y0 = 62f;       // the glide path starts at this altitude
    static final float LAND_G = 30f, LAND_KICK = 18f, LAND_FALL = 24f, LAND_HOLD = 1.2f;
    static final float TOUCH_VY = 16f;      // a touchdown faster than this bounces
    static final float TOUCH_EXTRA = 4f;    // more tolerance after each go around
    static final int HELP_AROUNDS = 3;      // go arounds before the tower helps with the glide path
    static final float BAND = 9f;           // the guide band around the path
    static final float ROLL_FRICTION = 0.1f, ROLL_BRAKE = 1.1f;

    // helicopter gates
    static final float GAP_START = 86f, GAP_END = 54f;
    static final int WIDEN_AFTER = 3, SOFT_AFTER = 5;
    static final float CRASH_T = 1.4f, PREPARE_T = 1.8f;

    // helicopter shooting
    static final float FIRE_W = 40f, FIRE_H = 34f, FIRE_Y = 106f;   // the FIRE button, right side, thumb reach
    static final float CALM_AFTER = 5f;        // seconds without a shot before targets float slower and enemies stop

    static final float GY = 150f;          // the ground line
    static final float PX = 70f;           // the aircraft screen x
    static final float YMIN = 26f;         // under the HUD
    static final float YMAX = GY - 18f;    // above the ground
    static final float MID = 78f;          // the safe altitude of an idle child
    static final float START_X = 260f;
    static final float PAD_TOP = GY - 36f; // top of the helipad roofs
    static final float CLIMB_SPEED = 52f;
    static final float AUTO_AFTER = 4f;    // seconds without a tap before the auto pilot flaps
    static final float PLANE_G = 110f, PLANE_FLAP = 56f, PLANE_FALL = 46f;
    static final float HELI_G = 80f, HELI_FLAP = 48f, HELI_FALL = 32f;    // the helicopter is floatier
    static final float HOLD_FLAP = 0.6f;   // a held finger flaps again every 0.6 s
    static final float AUTO_PACE = 0.88f;   // the world is a bit slower while the auto pilot flies

    static final class Obj {
        int kind, variant;
        float bx, by, x, y, hw, hh, ax, ay, f, ph, age, len;
        boolean taken, near, counted;

        boolean solid() {
            return kind < K_COIN;
        }

        boolean ground() {
            return kind <= K_PEAK;
        }

        /** The storm cloud flashes (warning) before the bolt falls. */
        boolean warning() {
            return kind == K_STORM && (age + ph) % 4f > 2.2f && (age + ph) % 4f <= 3.2f;
        }

        boolean bolt() {
            return kind == K_STORM && (age + ph) % 4f > 3.2f && (age + ph) % 4f <= 3.7f;
        }

        static Obj make(int kind, float x, float y, float hw, float hh) {
            Obj o = new Obj();
            o.kind = kind;
            o.bx = o.x = x;
            o.by = o.y = y;
            o.hw = hw;
            o.hh = hh;
            return o;
        }
    }

    static final class Slot {
        float x0, x1, cy, h, gx;
    }

    static final class Pop {
        float x, y, age;
        boolean star;
    }

    /** Smoke of a cartoon crash. */
    static final class Puff {
        float x, y, vx, vy, age, r;
    }

    final boolean helicopter;
    final float speed;
    final int[] zoneKind;
    final float[] zoneStart;
    final float length;       // where the course ends (world x)
    final float goal;         // the distance flown when it stops
    final float runwayX;      // plane: where the last runway starts
    final float padX;         // helicopter: the centre of the last helipad
    final List<Obj> objs = new ArrayList<>();
    final List<Slot> slots = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    final List<Puff> puffs = new ArrayList<>();
    final LivesRules lives = new LivesRules();
    final PopTargetRules rules;               // the learning rounds (helicopter only)
    final PopShooter gun = new PopShooter();
    final HeliAssist assist = new HeliAssist();       // one thumb mode: fires for a child who never fires
    final HeliGoalRules shootGoal = new HeliGoalRules(); // the stage ends after enough targets are hit
    final HeliDizzy dizzy = new HeliDizzy();          // no hearts left: hover dizzy, refill, play on
    final List<PopTarget> targets = new ArrayList<>();
    private final Random trnd = new Random();  // targets, enemies and hearts (apart from the course layout)
    private final Random fx = new Random(7);
    /** The words drawn every frame, resolved once when the stage starts. */
    final String prepareText = Lines.get("stage.flight.prepare"), tryAgainText = Lines.get("stage.flight.try_again_heli"),
            crashText = Lines.get("stage.flight.poof_short"), crashHeliText = Lines.get("stage.flight.dizzy"),
            brakeText = Lines.get("stage.flight.brake"), roundText = Lines.get("stage.flight.round_complete");
    String tryMsg = "";
    float tryMsgT, roundMsgT, promptT, fireFlash, hitFlash;
    int roundsDone, targetHits;
    private boolean announced;

    float dist, y, vy, f;
    int phase = GROUND;
    float phaseT, ramp;
    boolean touching;
    float idleTime, holdFlap, autoCool, bumpCool;
    int flaps;
    boolean auto;
    float blink, invincible, wobble;
    int hits, nearMisses, coinsGot, ringsGot, zoneIdx = -1;
    float labelT;
    int labelKind;
    float lastNear = -10f, holdT;
    private float nextSlot = START_X + 40f;
    private float landX0, landY0, stormCool;
    private boolean beachTold, cloudTold;
    boolean landed, brakeUsed, goodLanding;
    int goArounds, crashes;
    float crashX, crashY, roll, goAroundT, rollEnd;
    String landMsg = "";
    float landMsgT;
    private final long seed;

    FlightStage(Game game, long seed, boolean helicopter) {
        super(game, seed);
        this.seed = seed;
        this.helicopter = helicopter;
        this.rules = helicopter ? new PopTargetRules(seed, game.chapterNo) : null;
        trnd.setSeed(seed ^ 0x7A12F3L);
        this.speed = helicopter ? 47f : 48f;
        List<Integer> kinds = new ArrayList<>();
        for (int k = 0; k < 4; k++) kinds.add(k);
        Collections.shuffle(kinds, rnd);
        if (rnd.nextBoolean()) {
            int extra = rnd.nextInt(10) < 6 ? MOUNTAIN : rnd.nextInt(4);
            List<Integer> spots = new ArrayList<>();
            for (int p = 0; p <= kinds.size(); p++) {
                boolean left = p == 0 || kinds.get(p - 1) != extra;
                boolean right = p == kinds.size() || kinds.get(p) != extra;
                if (left && right) spots.add(p);
            }
            kinds.add(spots.get(rnd.nextInt(spots.size())), extra);
        }
        int n = kinds.size();
        zoneKind = new int[n];
        zoneStart = new float[n];
        float x = 0;
        for (int i = 0; i < n; i++) {
            zoneKind[i] = kinds.get(i);
            zoneStart[i] = x;
            x += (helicopter ? 400 + rnd.nextInt(240) : 640 + rnd.nextInt(320)) + (i == 0 ? START_X : 0) + (i == n - 1 ? (helicopter ? 300 : 400) : 0);
        }
        length = x;
        runwayX = length - 330f;
        padX = length - 200f;
        goal = helicopter ? padX - PX : length - 300f;
        y = helicopter ? PAD_TOP - 8f : GY - 8f;
        rnd.setSeed(seed ^ 0x5DEECE66DL);   // the layout is the same after every restart
    }

    float approachX() {
        return runwayX - APPROACH;
    }

    float touchX() {
        return runwayX + TOUCH_OFF;
    }

    /** The altitude of the glide path at a world x. */
    float pathY(float wx) {
        float u = clamp((wx - approachX()) / (touchX() - approachX()), 0f, 1f);
        return PATH_Y0 + (GY - 8f - PATH_Y0) * u;
    }

    boolean soft() {
        return helicopter && crashes >= SOFT_AFTER;
    }

    /** Gate gap widening after crashes (the helicopter). */
    float widen() {
        return crashes >= SOFT_AFTER ? 1.45f : crashes >= WIDEN_AFTER ? 1.2f : 1f;
    }

    /** Full height of the gate gap at a difficulty 0..1 for the current crash count. */
    float gapFor(float d) {
        float base = d < 0.12f ? GAP_START + 6f : GAP_START + (GAP_END - GAP_START) * clamp((d - 0.12f) / 0.88f, 0f, 1f);
        return base * widen();
    }

    boolean landingPhase() {
        return phase == LANDING || phase == AROUND;
    }

    /** The tower speaks a short word in the game language (the word key), then English and Spanish. */
    private void tower(String wordKey, String en, String es) {
        talk(0, Lines.get("stage.flight.tower_pt", "pt", Lines.get(wordKey)));
        say("en", en);
        say("es", es);
    }

    @Override
    String title() {
        return helicopter ? "HELICÓPTERO!" : "VOANDO!";
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.max(0f, Math.min(0.999f, dist / goal));
    }

    @Override
    boolean engine() {
        return true;
    }

    @Override
    float engineRate() {
        float base = helicopter ? 0.75f : 0.95f;
        if (phase == GROUND) return base + (helicopter ? 0.15f : 0.3f * f);
        float up = Math.max(0f, Math.min(1f, -vy / CLIMB_SPEED));
        return base + 0.12f + 0.45f * up;
    }

    @Override
    int music() {
        return 2;
    }

    @Override
    void onDown(float x, float yy) {
        if (helicopter && (phase == CRUISE || phase == CLIMB)) {
            if (inFire(x, yy)) {
                shoot(null);
                return;
            }
            PopTarget t = targetAt(x, yy);
            if (t != null) {
                shoot(t);
                return;
            }
        }
        touching = true;
        idleTime = 0;
        holdFlap = 0f;
        auto = false;
        if (phase == CRUISE) flap(1f);
        else if (phase == LANDING && !helicopter) lift();
    }

    @Override
    void onMove(float x, float yy) {
    }

    @Override
    boolean fingerPerJob() {
        return helicopter;
    }

    @Override
    void onUp(float x, float yy) {
        if (helicopter && inFire(x, yy)) return; // the firing thumb lifted: the steering thumb keeps flapping
        touching = false;
        idleTime = 0;
    }

    float worldX() {
        return dist + PX;
    }

    // ---- shooting (helicopter) ----

    float fireX() {
        return viewW - FIRE_W - 8f;
    }

    /** True when a screen point is on the FIRE button (a little bigger than drawn, for a thumb). */
    boolean inFire(float x, float yy) {
        return x >= fireX() - 6f && x <= fireX() + FIRE_W + 6f && yy >= FIRE_Y - 6f && yy <= FIRE_Y + FIRE_H + 6f;
    }

    /** The target under a screen point (ahead of the helicopter), or null. */
    PopTarget targetAt(float x, float yy) {
        float wx = x + dist;
        PopTarget best = null;
        for (PopTarget t : targets) {
            if (t.popped || t.x - dist < PX + 20f) continue;
            if (t.contains(wx, yy, 8f) && (best == null || t.x < best.x)) best = t;
        }
        return best;
    }

    /** Fires at a target, or at the best target ahead (an enemy first, then the answer), or straight ahead. */
    boolean shoot(PopTarget aim) {
        if (!fire(aim)) return false;
        assist.childFired();
        return true;
    }

    private boolean fire(PopTarget aim) {
        if (!helicopter) return false;
        PopTarget t = aim != null ? aim : PopShooter.pick(targets, worldX(), worldX() + viewW - 6f, rules);
        PopShooter.Shot s = gun.fire(worldX() + 10f, y + 2f, t);
        if (s == null) return false;
        fireFlash = 0.15f;
        sound(Game.S_WHOOSH);
        return true;
    }

    private void announce() {
        PopTargetRules.Item a = rules.answer();
        say(a.lang, a.speak);
        promptT = 0f;
    }

    /** A target was reached (a shot, or flown through): the rules judge it. A wrong one only wobbles. */
    private void hitTarget(PopTarget t) {
        if (t.enemy()) {
            popTarget(t);
            addCoins(2);
            countGoal();
            return;
        }
        PopTargetRules.Verdict v = rules.judge(t.item);
        if (v == PopTargetRules.Verdict.WRONG) {
            t.wobble();
            tryMsg = Lines.get("stage.flight.try_other");
            tryMsgT = 1.2f;
            sound(Game.S_BOING);
            return;
        }
        targetHits++;
        popTarget(t);
        addCoins(2);
        countGoal();
        say(t.item.lang, t.item.speak);
        if (v == PopTargetRules.Verdict.ROUND_COMPLETE) {
            roundsDone++;
            roundMsgT = 2.2f;
            addCoins(3);
            talk(0, Lines.get("stage.flight.well_done_call", "call", game.who().call));
            announce();
        }
        retarget();
    }

    /** One target was hit: the goal counts it (the landing starts in the cruise, see goalLanding). */
    private void countGoal() {
        shootGoal.hit();
    }

    /** The goal is reached: the helicopter lands where it is and the stage ends (also when the last hit came while dizzy). */
    private void goalLanding() {
        f = 0f;
        landMsg = Lines.get("stage.flight.good_aim");
        landMsgT = 2.5f;
        setPhase(ROLLOUT);
    }

    private void popTarget(PopTarget t) {
        t.popped = true;
        t.pop = 0f;
        gun.burst(t.x, t.y, fx, t.enemy() ? 10 : 18);
        Pop p = new Pop();
        p.x = t.x;
        p.y = t.y;
        p.star = true;
        pops.add(p);
        sound(Game.S_UNLOCK);
    }

    /** After a new prompt: when the answer is nowhere ahead, the nearest hidden target (still off screen) becomes it. */
    private void retarget() {
        PopTargetRules.Item a = rules.answer();
        PopTarget spare = null;
        for (PopTarget t : targets) {
            if (t.popped || t.enemy() || t.x < worldX()) continue;
            if (rules.isAnswer(t.item)) return;
            if (t.x > worldX() + viewW + 4f && (spare == null || t.x < spare.x)) spare = t;
        }
        if (spare != null) spare.item = a;
    }

    private void shootingTick(float dt) {
        fireFlash = Math.max(0f, fireFlash - dt);
        hitFlash = Math.max(0f, hitFlash - dt);
        tryMsgT = Math.max(0f, tryMsgT - dt);
        roundMsgT = Math.max(0f, roundMsgT - dt);
        boolean live = phase == CRUISE || phase == CLIMB || phase == LANDING;
        float calm = gun.sinceShot > CALM_AFTER ? 0.4f : 1f;
        for (PopTarget t : targets) t.move(dt, calm);
        for (int i = targets.size() - 1; i >= 0; i--) {
            PopTarget t = targets.get(i);
            if (t.x < dist - 60f || (t.popped && t.pop > 0.5f)) targets.remove(i);
        }
        gun.step(dt, targets, (t, shot) -> hitTarget(t));
        if (phase == CRUISE) {
            if (!announced) {
                announced = true;
                announce();
            }
            promptT += dt;
            if (promptT > 14f && tryMsgT <= 0f) announce();
            assist.update(dt);
            PopTarget ahead = PopShooter.pick(targets, worldX(), worldX() + viewW - 6f, rules);
            if (assist.shouldFire(gun.ready(), ahead != null)) fire(ahead);
            for (PopTarget t : targets) {
                float sx = t.x - dist;
                if (t.enemy() && sx < viewW) t.shootCool = Math.max(0f, t.shootCool - dt);
                if (t.enemy() && !t.popped && !soft() && gun.sinceShot <= CALM_AFTER && t.shootCool <= 0f && sx > PX + 50f && sx < viewW - 10f) {
                    gun.throwFoam(sx, t.y, PX, y);
                    t.shootCool = PopShooter.enemyCooldown(lives.restarts());
                }
            }
        }
        int foam = gun.stepFoam(dt, PX, y, 9f, helicopter ? 6f : 5f);
        if (foam > 0 && live) heartHit();
    }

    /** Gravity in pixels per second squared. */
    float gravity() {
        return helicopter ? HELI_G : PLANE_G;
    }

    /** The fastest fall in pixels per second (capped so it stays gentle). */
    float maxFall() {
        return helicopter ? HELI_FALL : PLANE_FALL;
    }

    /** One flap: an upward kick. */
    void flap(float strength) {
        vy = -(helicopter ? HELI_FLAP : PLANE_FLAP) * strength;
        flaps++;
        sound(Game.S_JUMP);
    }

    boolean flying() {
        return phase == CRUISE;
    }

    /** One gentle tap while landing: it slows the sink or lifts a little. */
    void lift() {
        vy = Math.max(-LAND_KICK, vy - 16f);   // slows the sink, so one tap near the ground is a soft flare
        flaps++;
        sound(Game.S_JUMP);
    }

    /** The arrows show at the start and whenever the child does nothing. */
    boolean showArrows() {
        return (phase <= CRUISE || phase == PREPARE) && !touching && (time < 7f || idleTime > 2.5f);
    }

    float difficulty() {
        return Math.max(0f, Math.min(1f, worldX() / length));
    }

    int zoneIndexAt(float wx) {
        int idx = 0;
        for (int i = 0; i < zoneStart.length; i++) if (wx >= zoneStart[i]) idx = i;
        return idx;
    }

    int zoneAt(float wx) {
        if (helicopter) return CITY; // the helicopter always flies over a city: its gates are buildings, cranes and bridges
        return zoneKind[zoneIndexAt(wx)];
    }

    Slot slotAt(float wx) {
        Slot best = null;
        for (Slot s : slots) {
            if (wx >= s.x0 && wx < s.x1) return s;
            if (s.x1 <= wx) best = s;
        }
        return best;
    }

    /** Centre of the free corridor at a world x. */
    float corridorAt(float wx) {
        Slot s = slotAt(wx);
        if (s != null) return s.cy;
        return slots.isEmpty() ? 84f : slots.get(0).cy;
    }

    /** Where a good player aims: the next coin inside the corridor, or the corridor centre. */
    float guideY() {
        float wx = worldX();
        if (landingPhase()) return pathY(wx + 10f);
        if (helicopter) {
            for (Slot s : slots) {
                if (s.gx + 34f > wx) return s.cy;
            }
        }
        Obj best = null;
        for (Obj o : objs) {
            if (o.kind == K_COIN && !o.taken && o.x > wx + 8 && o.x < wx + 70 && (best == null || o.x < best.x)) best = o;
        }
        if (best != null) return best.y;
        return corridorAt(wx + 34f);
    }

    boolean onGround() {
        return phase == GROUND || phase == ROLLOUT || phase == PREPARE;
    }

    // ---- rules ----

    @Override
    void tick(float dt) {
        idleTime = touching ? 0f : idleTime + dt;
        auto = phase == CRUISE && idleTime > AUTO_AFTER && (!helicopter || soft());
        autoCool = Math.max(0f, autoCool - dt);
        bumpCool = Math.max(0f, bumpCool - dt);
        phaseT += dt;
        float oldY = y;
        stepFlight(dt);
        boolean ownVy = phase == CRUISE || phase == CRASH || (phase == LANDING && !helicopter) || phase == AROUND;
        if (dt > 0 && !ownVy) vy = phase == GROUND || phase == ROLLOUT || phase == PREPARE ? 0f : (y - oldY) / dt;
        dist += speed * f * dt;
        blink = Math.max(0f, blink - dt);
        invincible = Math.max(0f, invincible - dt);
        wobble = Math.max(0f, wobble - dt);
        if (helicopter) {
            lives.tick(dt);
            shootingTick(dt);
        }
        labelT = Math.max(0f, labelT - dt);
        landMsgT = Math.max(0f, landMsgT - dt);
        stormCool -= dt;
        while (nextSlot < worldX() + viewW + 90f && nextSlot < spawnCap() && phase < LANDING) spawnSlot();
        for (Obj o : objs) moveObj(o, dt);
        for (int i = objs.size() - 1; i >= 0; i--) {
            if (objs.get(i).x < dist - 70f) objs.remove(i);
        }
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.age += dt;
            if (p.age > 0.6f) pops.remove(i);
        }
        for (int i = puffs.size() - 1; i >= 0; i--) {
            Puff p = puffs.get(i);
            p.age += dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.age > 1.4f) puffs.remove(i);
        }
        if (phase == CLIMB || phase == CRUISE) collide();
        if (phase != CRASH && phase != PREPARE) zones();
        if (phase == CRUISE) cloudHint();
    }

    /** The last world x where gates, obstacles or slots may start. */
    private float spawnCap() {
        return helicopter ? length - 520f : approachX() - 140f;
    }

    private void cloudHint() {
        if (cloudTold || helicopter) return;
        float wx = worldX();
        for (Obj o : objs) {
            if (o.kind == K_STORM && o.x > wx + 20f && o.x < wx + viewW - 30f) {
                cloudTold = true;
                tower("stage.flight.tower_word_cloud", "CLOUD", "NUBE");
                return;
            }
        }
    }

    private void stepFlight(float dt) {
        switch (phase) {
            case GROUND:
                if (helicopter) {
                    f = 0f;
                } else {
                    f = 0.25f + 0.75f * Math.min(1f, phaseT / 2.4f);
                }
                if (phaseT >= (helicopter ? 1.4f : 2.4f)) {
                    setPhase(CLIMB);
                    sound(Game.S_WHOOSH);
                    talk(0, Lines.get("stage.flight.hold_on_tight_call", "call", game.who().call));
                    if (game.trio()) talk(2, Lines.get("stage.flight.whooo"));
                }
                break;
            case PREPARE:
                f = 0f;
                if (phaseT >= PREPARE_T) {
                    setPhase(CLIMB);
                    sound(Game.S_GO);
                } else if ((int) (phaseT * 2f) != (int) ((phaseT - dt) * 2f)) {
                    sound(Game.S_BEEP);
                }
                break;
            case CLIMB:
                f = helicopter ? Math.min(1f, phaseT / 3f) : 1f;
                y -= (helicopter ? 40f : 36f) * dt;
                if (y <= 88f) {
                    y = Math.max(y, 88f);
                    setPhase(CRUISE);
                }
                break;
            case CRUISE:
                if (helicopter) ramp = Math.min(1f, ramp + dt / 3f);
                f = helicopter ? Math.max(f, Math.min(1f, phaseT / 3f + 0.3f)) : 1f;
                if (auto) f *= AUTO_PACE;
                steer(dt);
                if (helicopter && shootGoal.reached()) {
                    goalLanding();
                    break;
                }
                if (phase == CRUISE && worldX() >= (helicopter ? length - 480f : approachX())) {
                    landX0 = worldX();
                    landY0 = y;
                    setPhase(LANDING);
                    if (!helicopter) startApproach(true);
                }
                break;
            case LANDING:
                landing(dt);
                break;
            case AROUND:
                goAround(dt);
                break;
            case CRASH:
                crashing(dt);
                break;
            default:
                rollout(dt);
        }
    }

    private void setPhase(int p) {
        phase = p;
        phaseT = 0f;
    }

    private void steer(float dt) {
        if (touching) {
            holdFlap += dt;
            if (holdFlap >= HOLD_FLAP) {
                holdFlap = 0f;
                flap(0.85f);
            }
        } else if (auto && autoCool <= 0f && y > MID + 4f && vy > -4f) {
            autoCool = 0.35f;
            flap(0.75f);
        }
        vy = Math.min(maxFall(), vy + gravity() * dt);
        y += vy * dt;
        if (y < YMIN) {
            y = YMIN;
            vy = Math.max(vy, 18f);
            if (!helicopter) bump();
        }
        if (y > YMAX) {
            y = YMAX;
            if (helicopter) {
                if (!soft()) heartHit();
                if (phase == CRASH) return;
                vy = -22f;
                return;
            }
            vy = -22f;
            bump();
        }
    }

    /** The sky band or the ground line: a soft bump that costs 1 coin (never at the very start of the cruise). */
    private void bump() {
        if (bumpCool > 0f || blink > 0f || invincible > 0f || phaseT < 6f) return;
        bumpCool = 1.5f;
        blink = 1f;
        wobble = 1f;
        hits++;
        sound(Game.S_BUMP);
        addCoins(-1);
    }

    // ---- helicopter crash and restart ----

    private void crash() {
        if (phase == CRASH) return;
        crashes++;
        crashX = worldX();
        crashY = y;
        vy = 0f;
        f = 0f;
        touching = false;
        setPhase(CRASH);
        sound(Game.S_CRASH);
        dizzy.start();
        addCoins(-HeliDizzy.coinLoss(game.coins));
        if (crashes == WIDEN_AFTER) {
            talk(0, Lines.get("stage.flight.lets_try_again_the_gap"));
        } else if (crashes == SOFT_AFTER) {
            talk(0, Lines.get("stage.flight.the_tower_will_help_call", "call", game.who().call));
        } else {
            talk(0, crashes % 2 == 1 ?  Lines.get("stage.flight.poof_nobody_got_hurt")  :  Lines.get("stage.flight.oops_lets_try_again"));
        }
    }

    /** No hearts left: the helicopter hovers dizzy, then the hearts refill and it flies on from the same spot. */
    private void crashing(float dt) {
        f = 0f;
        vy = 0f;
        y += (Math.min(crashY, GY - 34f) - y) * Math.min(1f, 4f * dt);
        dizzy.update(dt);
        if (phaseT % 0.25f < dt) puff();
        if (dizzy.active()) return;
        lives.refill();
        blink = 0f;
        invincible = 2f;
        idleTime = 0f;
        holdFlap = 0f;
        gun.foams.clear();
        setPhase(CRUISE);
        sound(Game.S_GO);
    }

    private void puff() {
        for (int i = 0; i < 3; i++) {
            Puff p = new Puff();
            p.x = worldX() + (rnd.nextFloat() - 0.5f) * 12f;
            p.y = y - 4f;
            p.vx = (rnd.nextFloat() - 0.5f) * 14f;
            p.vy = -10f - rnd.nextFloat() * 12f;
            p.r = 4f + rnd.nextFloat() * 4f;
            puffs.add(p);
        }
    }

    // ---- plane landing ----

    private void startApproach(boolean first) {
        // the approach is free of obstacles
        for (int i = objs.size() - 1; i >= 0; i--) {
            Obj o = objs.get(i);
            if (o.kind < K_COW && o.x > approachX() - 80f) objs.remove(i);
        }
        y = pathY(approachX()) - (first ? 0f : 0f);
        if (first) y = Math.min(y, landY0);
        vy = 0f;
        f = 1f;
        holdFlap = 0f;
        if (first) {
            tower("stage.flight.tower_word_runway", "RUNWAY", "PISTA");
        } else {
            talk(0, Lines.get("stage.flight.tower_again_you_can_do"));
        }
    }

    private void landing(float dt) {
        float wx = worldX();
        if (helicopter) {
            y += (80f - y) * Math.min(1f, 3f * dt);
            f = clamp((padX - wx) / 80f, 0.05f, 1f);
            if (wx >= padX - 1f) {
                f = 0f;
                setPhase(ROLLOUT);
            }
            return;
        }
        f = 1f;
        if (phaseT > 2.6f && phaseT - dt <= 2.6f && goArounds == 0) tower("stage.flight.tower_word_landing", "LANDING", "ATERRIZAJE");
        if (touching) {
            holdFlap += dt;
            if (holdFlap >= LAND_HOLD) {
                holdFlap = 0f;
                lift();
            }
        }
        vy = Math.min(LAND_FALL, vy + LAND_G * dt);
        y += vy * dt;
        if (goArounds >= HELP_AROUNDS) {
            // the tower helps: the plane is pulled to the glide path
            float p = pathY(wx);
            y += (p - y) * Math.min(1f, 2.5f * dt);
            vy = Math.min(vy, 9f);
        }
        if (y < YMIN) {
            y = YMIN;
            vy = Math.max(vy, 10f);
        }
        float ground = GY - 8f;
        boolean onRunway = wx >= runwayX - 4f && wx <= runwayX + RUNWAY_LEN - 10f;
        if (y >= ground) {
            y = ground;
            float limit = TOUCH_VY + TOUCH_EXTRA * Math.min(goArounds, HELP_AROUNDS);
            if (!onRunway) {
                bounce(Lines.get("stage.flight.runway_line"));
            } else if (vy > limit) {
                bounce(Lines.get("stage.flight.slow_line"));
            } else {
                goodLanding = vy < 9f;
                setPhase(ROLLOUT);
                roll = 0f;
                sound(Game.S_STOMP);
                touchdown();
                int gain = goodLanding ? 3 : 1;
                addCoins(gain);
                landMsg = Lines.get(goodLanding ? "stage.flight.perfect_landing" : "stage.flight.landed");
                landMsgT = 2f;
                talk(0, Lines.get("stage.flight.tower_brake_hold_the_screen"));
            }
        } else if (wx >= runwayX + RUNWAY_LEN - 60f || (wx >= runwayX + 70f && y < pathY(wx) - 34f)) {
            goAroundNow(Lines.get("stage.flight.go_around_line"));
        }
    }

    private void bounce(String line) {
        sound(Game.S_BOING);
        addCoins(-1);
        hits++;
        wobble = 1f;
        goAroundNow(line);
    }

    private void goAroundNow(String line) {
        goArounds++;
        landMsg = Lines.get("stage.flight.go_again");
        landMsgT = 2f;
        goAroundT = 0f;
        setPhase(AROUND);
        vy = -30f;
        sound(Game.S_WHOOSH);
        talk(0, Lines.get("stage.flight.tower_line", "line", line));
    }

    private void goAround(float dt) {
        f = 1f;
        vy = Math.max(-34f, vy - 20f * dt);
        y = Math.max(YMIN + 8f, y + vy * dt);
        if (phaseT >= 2.2f) {
            // the circuit: back to the start of the approach
            dist = approachX() - PX;
            setPhase(LANDING);
            startApproach(false);
        }
    }

    private void rollout(float dt) {
        if (helicopter) {
            f = 0f;
            float pad = PAD_TOP - 8f;
            if (y != pad) {
                // a landing after the goal can start below the pad (a gate near the ground): it settles up or down
                y = y < pad ? Math.min(pad, y + 24f * dt) : Math.max(pad, y - 24f * dt);
                if (y == pad) {
                    sound(Game.S_STOMP);
                    touchdown();
                }
            }
            if (landed) holdT += dt;
        } else {
            boolean brake = touching;
            if (brake) brakeUsed = true;
            f = Math.max(0f, f - (brake ? ROLL_BRAKE : ROLL_FRICTION) * dt);
            y = GY - 8f;
            if (worldX() > runwayX + RUNWAY_LEN - 10f && f > 0.2f) {
                // off the end of the runway: a soft stop on the grass
                f = 0f;
                sound(Game.S_BUMP);
                addCoins(-1);
                landMsg = Lines.get("stage.flight.phew");
                landMsgT = 2f;
                brakeUsed = false;
            }
            if (f <= 0f) {
                if (holdT == 0f && brakeUsed && worldX() < runwayX + RUNWAY_LEN - 40f) {
                    addCoins(2);
                    landMsg = Lines.get("stage.flight.braked");
                    landMsgT = 2f;
                }
                holdT += dt;
            }
        }
        if (holdT > 0.8f) finish();
    }

    private void touchdown() {
        landed = true;
        talk(1, Lines.get("stage.flight.we_landed"));
        if (game.trio()) talk(2, Lines.get("stage.flight.yay"));
    }

    private void zones() {
        if (helicopter) return; // one place (the city): the chapters (day, sunset, night) are only a look
        float wx = worldX();
        int idx = zoneIndexAt(wx);
        if (idx != zoneIdx && wx >= Math.max(zoneStart[idx], 230f) && phase >= CLIMB && phase <= CRUISE) {
            zoneIdx = idx;
            int k = zoneKind[idx];
            labelKind = k;
            labelT = 2.6f;
            say("en", EN[k]);
            say("es", ES[k]);
            if (k == BEACH && !beachTold) {
                beachTold = true;
                talk(1, Lines.get("stage.flight.look_at_the_beach"));
            }
        }
    }

    private void moveObj(Obj o, float dt) {
        o.age += dt;
        if (o.ax != 0 || o.ay != 0) {
            o.x = o.bx + o.ax * (float) Math.cos(o.ph + o.age * o.f);
            o.y = o.by + o.ay * (float) Math.sin(o.ph + o.age * o.f);
        }
    }

    private void collide() {
        float ax = worldX();
        float ahw = 9f, ahh = helicopter ? 6f : 5f;
        if (helicopter) collideTargets(ax, ahw, ahh);
        for (Obj o : objs) {
            if (o.taken || o.kind >= K_COW) continue;
            if (o.solid()) {
                float gx = Math.abs(o.x - ax) - (ahw + o.hw);
                float gy = Math.abs(o.y - y) - (ahh + o.hh - 1f);
                boolean hit = gx < 0 && gy < 0;
                if (o.bolt() && !hit) {
                    float bx = Math.abs(o.x - ax) - (ahw + 2f);
                    float top = o.y + o.hh, bot = top + o.len;
                    hit = bx < 0 && y + ahh > top && y - ahh < bot;
                }
                if (hit) {
                    hurt();
                } else if (gx < 0 && gy < 6f) {
                    o.near = true;
                }
                if (!o.counted && o.near && o.x < ax - o.hw - ahw) {
                    o.counted = true;
                    nearMisses++;
                    if (time - lastNear > 7f && blink <= 0f) {
                        lastNear = time;
                        talk(1, Lines.get("stage.flight.phew"));
                    }
                }
            } else if (o.kind == K_RING) {
                if (Math.abs(o.x - ax) < 3f && Math.abs(o.y - y) < o.hh - 1f) {
                    ringsGot++;
                    take(o);
                }
            } else if (Math.abs(o.x - ax) < ahw + o.hw + 2f && Math.abs(o.y - y) < ahh + o.hh + 3f) {
                take(o);
            }
        }
    }

    private void collideTargets(float ax, float ahw, float ahh) {
        for (PopTarget t : targets) {
            if (t.popped || t.touchCool > 0f) continue;
            if (Math.abs(t.x - ax) < ahw + t.hw * 0.8f && Math.abs(t.y - y) < ahh + t.hh * 0.8f) {
                t.touchCool = 0.9f;
                if (t.enemy()) {
                    popTarget(t);
                    heartHit();
                } else {
                    hitTarget(t);
                }
            }
        }
    }

    private void take(Obj o) {
        o.taken = true;
        Pop p = new Pop();
        p.x = o.x;
        p.y = o.y;
        pops.add(p);
        if (o.kind == K_RING) {
            addCoins(2);
            p.star = true;
            if (ringsGot == 1) talk(1, Lines.get("stage.flight.whoo_a_ring"));
        } else if (o.kind == K_COIN) {
            coinsGot++;
            addCoins(1);
        } else if (o.kind == K_FRUIT) {
            addFruit();
            addCoins(1);
        } else if (o.kind == K_HEART) {
            p.star = true;
            if (lives.heal()) sound(Game.S_UNLOCK);
            else addCoins(2);
        } else {
            invincible = 2f;
            p.star = true;
            sound(Game.S_UNLOCK);
        }
    }

    /**
     * The helicopter is hit (an obstacle, an enemy drone, a foam ball or the ground): one heart goes, a 1.5 s blink, no coins
     * lost. The last heart is a crash. When the tower helps (after 5 crashes) a hit only blinks. One system for every hit.
     */
    private void heartHit() {
        if (blink > 0f || invincible > 0f || phase == CRASH) return;
        if (soft()) {
            hits++;
            blink = LivesRules.BLINK;
            wobble = 1.5f;
            hitFlash = 0.4f;
            sound(Game.S_BUMP);
            return;
        }
        LivesRules.Result r = lives.hit();
        if (r == LivesRules.Result.IGNORED) return;
        hits++;
        hitFlash = 0.4f;
        if (r == LivesRules.Result.EMPTY) {
            crash();
            return;
        }
        blink = lives.blinkLeft();
        wobble = 1.5f;
        sound(Game.S_BUMP);
        vy = Math.min(vy, -14f);
        puff();
        if (lives.hearts() == 1) talk(0, Lines.get("stage.flight.careful_call", "call", game.who().call));
    }

    private void hurt() {
        if (blink > 0f || invincible > 0f) return;
        if (helicopter) {
            heartHit();
            return;
        }
        hits++;
        blink = 1.5f;
        wobble = 1.5f;
        sound(Game.S_BUMP);
        addCoins(-2);
    }

    // ---- the pattern generator ----

    private void spawnSlot() {
        if (helicopter) {
            spawnGate();
            return;
        }
        Slot s = new Slot();
        s.x0 = nextSlot;
        s.x1 = s.x0 + 105 + rnd.nextInt(30);
        nextSlot = s.x1;
        float d = clamp(s.x0 / length, 0f, 1f);
        s.h = 21f - 3f * d;
        float prev = slots.isEmpty() ? 84f : slots.get(slots.size() - 1).cy;
        if (idleTime > AUTO_AFTER) {
            float tgt = MID + (rnd.nextFloat() - 0.5f) * 12f;
            s.cy = prev + clamp(tgt - prev, -16f, 16f);
        } else {
            s.cy = clamp(prev + (rnd.nextFloat() * 2f - 1f) * 16f, 46f, 112f);
        }
        slots.add(s);
        int zone = zoneAt((s.x0 + s.x1) / 2f);
        groundObstacles(s, zone, d);
        skyObstacles(s, zone, d);
        pickups(s, d);
        decor(s, zone);
    }

    /** One gate: a tall building under the gap and a crane or a bridge over it, coins through the middle. */
    private void spawnGate() {
        Slot s = new Slot();
        s.x0 = nextSlot;
        float d = clamp((s.x0 - START_X) / (spawnCap() - START_X), 0f, 1f);
        s.x1 = s.x0 + 175f - 35f * d + rnd.nextInt(16);
        s.gx = s.x0 + 60f;
        nextSlot = s.x1;
        float gap = gapFor(d);
        s.h = gap / 2f;
        float prev = slots.isEmpty() ? MID : slots.get(slots.size() - 1).cy;
        float lo = s.h + 16f, hi = GY - 26f - s.h;
        if (soft()) {
            s.cy = clamp(MID + (rnd.nextFloat() - 0.5f) * 12f, lo, hi);
        } else {
            float step = 14f + 24f * d;
            s.cy = clamp(prev + (rnd.nextFloat() * 2f - 1f) * step, lo, hi);
        }
        slots.add(s);
        float top = s.cy - s.h, bot = s.cy + s.h;
        int variant = rnd.nextInt(6);
        float bw = 13f + rnd.nextInt(6);
        float bh = GY - bot;
        Obj b = Obj.make(K_BUILDING, s.gx, GY - bh / 2f, bw, bh / 2f);
        b.len = bh;
        b.variant = variant;
        objs.add(b);
        boolean bridge = rnd.nextInt(3) == 0;
        Obj t = bridge ? Obj.make(K_BRIDGE, s.gx, top / 2f, 24f, top / 2f) : Obj.make(K_CRANE, s.gx, top / 2f, 8f, top / 2f);
        t.len = top;
        t.variant = rnd.nextInt(4);
        objs.add(t);
        for (int i = -1; i <= 1; i++) objs.add(Obj.make(K_COIN, s.gx + i * 24f, s.cy, 4f, 4f));
        if (rnd.nextInt(4) == 0) {
            Obj fr = Obj.make(K_FRUIT, fruitX(s), clamp(s.cy + (rnd.nextFloat() - 0.5f) * 20f, YMIN + 8f, YMAX - 8f), 6f, 6f);
            fr.variant = rnd.nextInt(4);
            objs.add(fr);
        }
        decor(s, zoneAt((s.x0 + s.x1) / 2f));
        spawnTargets(s, d);
    }

    /** Targets float in the free air after the gate: 3 columns from x0 + 88 to x1 + 20 (the next gate starts at x1 + 42). */
    private float colX(Slot s, int i) {
        return s.x0 + 88f + i * (s.x1 + 20f - s.x0 - 88f) / 2f;
    }

    private float fruitX(Slot s) {
        return (colX(s, 0) + colX(s, 1)) / 2f;
    }

    /**
     * One group per gate: the current answer and two others (or an enemy drone in place of one), and sometimes a heart.
     * The random draws never depend on the game state, so the layout repeats after a restart.
     */
    private void spawnTargets(Slot s, float d) {
        float rEnemy = trnd.nextFloat(), rHeart = trnd.nextFloat();
        int enemyCol = trnd.nextInt(3);
        boolean mirror = trnd.nextBoolean();
        int kindBase = trnd.nextInt(3);
        float[] rows = mirror ? new float[]{-16f, 14f, -2f} : new float[]{14f, -16f, 2f};
        boolean enemy = d > 0.2f && !soft() && rEnemy < Math.max(0f, 0.32f - 0.07f * crashes);
        List<PopTargetRules.Item> items = rules.choices(enemy ? 2 : 3);
        int ni = 0;
        for (int i = 0; i < 3; i++) {
            float y = clamp(s.cy + rows[i], YMIN + 22f, YMAX - 22f);
            if (enemy && i == enemyCol) {
                PopTarget e = new PopTarget(PopTarget.ENEMY, null, colX(s, i), y);
                e.shootCool = 2.5f;
                e.ph = i * 1.3f;
                targets.add(e);
            } else {
                PopTarget t = new PopTarget((kindBase + i) % 3, items.get(ni++), colX(s, i), y);
                t.ph = i * 1.9f + s.x0;
                targets.add(t);
            }
        }
        if (rHeart < 0.11f && slots.size() > 2) {
            objs.add(Obj.make(K_HEART, (colX(s, 1) + colX(s, 2)) / 2f, clamp(s.cy, YMIN + 14f, YMAX - 14f), 7f, 7f));
        }
    }

    private void groundObstacles(Slot s, int zone, float d) {
        float avail = GY - (s.cy + s.h);
        if (avail < 14f) return;
        float p = zone == MOUNTAIN ? 0.55f + 0.2f * d : (zone == CITY ? 0.8f : 0.5f) + 0.3f * d;
        if (rnd.nextFloat() > p) return;
        int count = d > 0.35f && rnd.nextFloat() < 0.4f ? 2 : 1;
        float span = (s.x1 - s.x0 - 32f) / count;
        for (int i = 0; i < count; i++) {
            float lo = s.x0 + 16f + i * span, hi = lo + span;
            Obj o = ground(zone, avail, lo, hi);
            if (o != null) objs.add(o);
        }
    }

    private Obj ground(int zone, float avail, float lo, float hi) {
        int kind;
        float hw, minH, maxH;
        switch (zone) {
            case CITY:
                kind = K_BUILDING;
                hw = 10 + rnd.nextInt(5);
                minH = 18;
                maxH = 84;
                break;
            case FOREST:
                kind = K_TREE;
                hw = 8;
                minH = 20;
                maxH = 54;
                break;
            case BEACH:
                kind = K_PALM;
                hw = 7;
                minH = 22;
                maxH = 52;
                break;
            case FARM:
                if (rnd.nextInt(5) < 2) {
                    kind = K_SILO;
                    hw = 8;
                    minH = 24;
                    maxH = 46;
                } else {
                    kind = K_BARN;
                    hw = 15;
                    minH = 20;
                    maxH = 28;
                }
                break;
            default:
                kind = K_PEAK;
                hw = 13;
                minH = 30;
                maxH = 74;
        }
        float cap = Math.min(avail, maxH);
        if (cap < minH) {
            if (avail < 14f) return null;
            minH = Math.min(minH, cap);
        }
        float h = minH + rnd.nextFloat() * (cap - minH);
        if (hi - lo < 2 * hw) return null;
        float x = lo + hw + rnd.nextFloat() * (hi - lo - 2 * hw);
        Obj o = Obj.make(kind, x, GY - h / 2f, hw, h / 2f);
        o.variant = rnd.nextInt(6);
        o.len = h;
        return o;
    }

    private void skyObstacles(Slot s, int zone, float d) {
        if (rnd.nextFloat() > 0.3f + 0.4f * d) return;
        float x0 = s.x0 + 18f;
        int pick = rnd.nextInt(10);
        if (d > 0.3f && stormCool <= 0f && pick < 2) {
            float top = YMIN + 1f, bot = s.cy - s.h - 17f;
            if (bot > top) {
                Obj o = Obj.make(K_STORM, x0 + 40f, top + rnd.nextFloat() * (bot - top), 20f, 9f);
                o.len = (s.cy - s.h - 3f) - (o.y + 9f);
                o.ph = rnd.nextFloat() * 4f;
                objs.add(o);
                stormCool = 12f;
                return;
            }
        }
        if (pick < 6) {
            flock(s, zone, d, x0);
        } else if (pick < 8 || zone == BEACH) {
            float by = placeSky(s, 22f);
            if (!Float.isNaN(by)) {
                Obj o = Obj.make(K_BALLOON, x0 + 38f, by, 9f, 12f);
                o.ay = 8f;
                o.f = 0.8f + 0.5f * d;
                o.ph = rnd.nextFloat() * 6f;
                o.variant = rnd.nextInt(4);
                objs.add(o);
            }
        } else {
            float by = placeSky(s, 17f);
            if (!Float.isNaN(by)) {
                Obj o = Obj.make(K_KITE, x0 + 38f, by, 6f, 7f);
                o.ay = 6f;
                o.ax = 5f;
                o.f = 1.2f;
                o.ph = rnd.nextFloat() * 6f;
                o.variant = rnd.nextInt(4);
                objs.add(o);
            }
        }
    }

    private void flock(Slot s, int zone, float d, float x0) {
        boolean wave = rnd.nextFloat() < 0.4f + 0.3f * d;
        float amp = wave ? 7f : 2f;
        float by = placeSky(s, amp + 8f);
        if (Float.isNaN(by)) return;
        int n = 3 + rnd.nextInt(d > 0.5f ? 3 : 2);
        for (int i = 0; i < n; i++) {
            Obj o = Obj.make(zone == BEACH ? K_GULL : K_BIRD, x0 + 10f * i, by, 5f, 4f);
            o.bx = x0 + 10f * i;
            o.by = by + (wave ? 0f : Math.abs(i - n / 2) * 3f);
            o.ay = amp;
            o.ax = 4f;
            o.f = 2.5f + 1.5f * d;
            o.ph = i * 0.9f;
            objs.add(o);
        }
    }

    /** A y for a sky obstacle (half extent `need`) above or below the corridor, or NaN when there is no room. */
    private float placeSky(Slot s, float need) {
        float upLo = 18f + need, upHi = s.cy - s.h - need - 2f;
        float dnLo = s.cy + s.h + need + 2f, dnHi = GY - 12f - need;
        boolean up = upHi > upLo, down = dnHi > dnLo;
        if (!up && !down) return Float.NaN;
        boolean goUp = up && (!down || rnd.nextBoolean());
        return goUp ? upLo + rnd.nextFloat() * (upHi - upLo) : dnLo + rnd.nextFloat() * (dnHi - dnLo);
    }

    private void pickups(Slot s, float d) {
        float r = rnd.nextFloat();
        float a = s.h - 9f;
        float x0 = s.x0 + 16f;
        if (slots.size() > 1 && rnd.nextFloat() < 0.4f) {
            // a ring with a coin in it, inside the free corridor
            Obj ring = Obj.make(K_RING, x0 + 36f, s.cy + (rnd.nextFloat() * 2f - 1f) * Math.max(0f, s.h - 12f), 4f, 12f);
            objs.add(ring);
            objs.add(Obj.make(K_COIN, ring.x, ring.y, 4f, 4f));
            return;
        }
        if (r < 0.55f) {
            // arcs that match one flap each: a hop, two small hops, a climb of hops, a glide down
            int shape = rnd.nextInt(4);
            int n = shape == 1 ? 8 : 6;
            for (int i = 0; i < n; i++) {
                float u = i / (float) (n - 1);
                float off;
                switch (shape) {
                    case 0:
                        off = a * 0.6f - (float) Math.sin(u * Math.PI) * a * 1.2f;
                        break;
                    case 1:
                        off = a * 0.6f - Math.abs((float) Math.sin(u * Math.PI * 2f)) * a * 0.9f;
                        break;
                    case 2:
                        off = a - 2 * a * u - Math.abs((float) Math.sin(u * Math.PI * 2f)) * a * 0.3f;
                        break;
                    default:
                        off = -a + 2 * a * u;
                }
                objs.add(Obj.make(K_COIN, x0 + i * 11f, s.cy + clamp(off, -a, a), 4f, 4f));
            }
        } else if (r < 0.7f) {
            Obj o = Obj.make(K_FRUIT, x0 + 36f, s.cy + (rnd.nextFloat() * 2f - 1f) * a, 6f, 6f);
            o.variant = rnd.nextInt(4);
            objs.add(o);
        } else if (r < 0.75f && slots.size() > 2) {
            objs.add(Obj.make(K_STAR, x0 + 36f, s.cy, 6f, 6f));
        }
    }

    private void decor(Slot s, int zone) {
        int n = 1 + rnd.nextInt(2);
        for (int i = 0; i < n; i++) {
            int kind;
            switch (zone) {
                case CITY:
                    kind = K_CAR;
                    break;
                case BEACH:
                    kind = K_UMBRELLA;
                    break;
                case FARM:
                    kind = rnd.nextBoolean() ? K_COW : K_BUSH;
                    break;
                default:
                    kind = K_BUSH;
            }
            Obj o = Obj.make(kind, s.x0 + rnd.nextFloat() * (s.x1 - s.x0), GY + 8f + rnd.nextInt(14), 0, 0);
            o.variant = rnd.nextInt(4);
            objs.add(o);
        }
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
