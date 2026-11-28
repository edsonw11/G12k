package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The flight: a side view over cities, forests, beaches, farms and (sometimes) mountains, scrolling right to left by itself.
 * Flappy style controls: every tap flaps up, a soft gravity pulls down, the fall speed is capped. Holding a finger flaps
 * again and again. Touching the sky band or the ground line only bumps (1 coin, a blink), never more. After AUTO_AFTER
 * seconds without a tap an auto pilot flaps gently around the safe altitude (a bit slower), so the stage always ends.
 * The plane rolls down a runway, takes off, flies and lands on another runway; the helicopter lifts off a roof and lands
 * on another roof. A hit never ends anything: a blink, a wobble and 2 coins.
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
    static final int K_COIN = 20, K_FRUIT = 21, K_STAR = 22;
    static final int K_COW = 30, K_UMBRELLA = 31, K_BUSH = 32, K_CAR = 33;

    static final int GROUND = 0, CLIMB = 1, CRUISE = 2, LANDING = 3, ROLLOUT = 4;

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
        float x0, x1, cy, h;
    }

    static final class Pop {
        float x, y, age;
        boolean star;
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

    float dist, y, vy, f;
    int phase = GROUND;
    float phaseT, ramp;
    boolean touching;
    float idleTime, holdFlap, autoCool, bumpCool;
    int flaps;
    boolean auto;
    float blink, invincible, wobble;
    int hits, nearMisses, coinsGot, zoneIdx = -1;
    float labelT;
    int labelKind;
    float lastNear = -10f, holdT;
    private float nextSlot = START_X + 40f;
    private float landX0, landY0, stormCool;
    private boolean beachTold, landed;

    FlightStage(Game game, long seed, boolean helicopter) {
        super(game, seed);
        this.helicopter = helicopter;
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
            x += 640 + rnd.nextInt(320) + (i == 0 ? START_X : 0) + (i == n - 1 ? 400 : 0);
        }
        length = x;
        runwayX = length - 330f;
        padX = length - 200f;
        goal = helicopter ? padX - PX : length - 300f;
        y = helicopter ? PAD_TOP - 8f : GY - 8f;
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
        touching = true;
        idleTime = 0;
        holdFlap = 0f;
        auto = false;
        if (phase == CRUISE) flap(1f);
    }

    @Override
    void onMove(float x, float yy) {
    }

    @Override
    void onUp(float x, float yy) {
        touching = false;
        idleTime = 0;
    }

    float worldX() {
        return dist + PX;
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

    /** The arrows show at the start and whenever the child does nothing. */
    boolean showArrows() {
        return phase <= CRUISE && !touching && (time < 7f || idleTime > 2.5f);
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
        Obj best = null;
        for (Obj o : objs) {
            if (o.kind == K_COIN && !o.taken && o.x > wx + 8 && o.x < wx + 70 && (best == null || o.x < best.x)) best = o;
        }
        if (best != null) return best.y;
        return corridorAt(wx + 34f);
    }

    boolean onGround() {
        return phase == GROUND || phase == ROLLOUT;
    }

    // ---- rules ----

    @Override
    void tick(float dt) {
        idleTime = touching ? 0f : idleTime + dt;
        auto = phase == CRUISE && idleTime > AUTO_AFTER;
        autoCool = Math.max(0f, autoCool - dt);
        bumpCool = Math.max(0f, bumpCool - dt);
        phaseT += dt;
        float oldY = y;
        stepFlight(dt);
        if (dt > 0) vy = phase == GROUND || phase == ROLLOUT ? 0f : (phase == CRUISE ? vy : (y - oldY) / dt);
        dist += speed * f * dt;
        blink = Math.max(0f, blink - dt);
        invincible = Math.max(0f, invincible - dt);
        wobble = Math.max(0f, wobble - dt);
        labelT = Math.max(0f, labelT - dt);
        stormCool -= dt;
        while (nextSlot < worldX() + viewW + 90f && nextSlot < length - 620f) spawnSlot();
        for (Obj o : objs) moveObj(o, dt);
        for (int i = objs.size() - 1; i >= 0; i--) {
            if (objs.get(i).x < dist - 70f) objs.remove(i);
        }
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.age += dt;
            if (p.age > 0.6f) pops.remove(i);
        }
        if (phase >= CLIMB && phase <= LANDING) collide();
        zones();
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
                    talk(0, "SEGURA FIRME, " + game.who().call + "!");
                    if (game.trio()) talk(2, "UHUUU!");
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
                if (worldX() >= length - (helicopter ? 480f : 700f)) {
                    landX0 = worldX();
                    landY0 = y;
                    setPhase(LANDING);
                }
                break;
            case LANDING:
                landing(dt);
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
            bump();
        }
        if (y > YMAX) {
            y = YMAX;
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

    private void landing(float dt) {
        float wx = worldX();
        if (helicopter) {
            y += (80f - y) * Math.min(1f, 3f * dt);
            f = clamp((padX - wx) / 80f, 0.05f, 1f);
            if (wx >= padX - 1f) {
                f = 0f;
                setPhase(ROLLOUT);
            }
        } else {
            float touchX = runwayX + 40f;
            float u = clamp((wx - landX0) / (touchX - landX0), 0f, 1f);
            float yT = landY0 + (GY - 8f - landY0) * u;
            y += (yT - y) * Math.min(1f, 6f * dt);
            f = 1f;
            if (u >= 1f) {
                y = GY - 8f;
                setPhase(ROLLOUT);
                sound(Game.S_STOMP);
                touchdown();
            }
        }
    }

    private void rollout(float dt) {
        if (helicopter) {
            f = 0f;
            float pad = PAD_TOP - 8f;
            if (y < pad) {
                y = Math.min(pad, y + 24f * dt);
                if (y >= pad) {
                    sound(Game.S_STOMP);
                    touchdown();
                }
            }
            if (landed) holdT += dt;
        } else {
            f = Math.max(0f, f - 0.4f * dt);
            y = GY - 8f;
            if (f <= 0f) holdT += dt;
        }
        if (holdT > 0.8f) finish();
    }

    private void touchdown() {
        landed = true;
        talk(1, "POUSAMOS!");
        if (game.trio()) talk(2, "OBA!");
    }

    private void zones() {
        float wx = worldX();
        int idx = zoneIndexAt(wx);
        if (idx != zoneIdx && wx >= Math.max(zoneStart[idx], 230f) && phase >= CLIMB) {
            zoneIdx = idx;
            int k = zoneKind[idx];
            labelKind = k;
            labelT = 2.6f;
            say("en", EN[k]);
            say("es", ES[k]);
            if (k == BEACH && !beachTold) {
                beachTold = true;
                talk(1, "OLHA A PRAIA!");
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
                        talk(1, "UFA!");
                    }
                }
            } else if (Math.abs(o.x - ax) < ahw + o.hw + 2f && Math.abs(o.y - y) < ahh + o.hh + 3f) {
                take(o);
            }
        }
    }

    private void take(Obj o) {
        o.taken = true;
        Pop p = new Pop();
        p.x = o.x;
        p.y = o.y;
        pops.add(p);
        if (o.kind == K_COIN) {
            coinsGot++;
            addCoins(1);
        } else if (o.kind == K_FRUIT) {
            addFruit();
            addCoins(1);
        } else {
            invincible = 2f;
            p.star = true;
            sound(Game.S_UNLOCK);
        }
    }

    private void hurt() {
        if (blink > 0f || invincible > 0f) return;
        hits++;
        blink = 1.5f;
        wobble = 1.5f;
        sound(Game.S_BUMP);
        addCoins(-2);
    }

    // ---- the pattern generator ----

    private void spawnSlot() {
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
