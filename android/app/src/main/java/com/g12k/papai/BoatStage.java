package com.g12k.papai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A boat trip on the sea, scrolling right to left by itself. Flappy style: the boat floats on the waves; every tap is a jump
 * (a flap on the water), gravity brings it back to the surface, the fall speed is capped. Tap again in the air to go higher.
 * Jump over logs, buoys, rocks and the sleeping whale; catch the coins in the air, the leaping dolphins and the gulls.
 * A hit costs 1 to 3 coins and a wobble, never more; touching the top of the sky costs 1 coin; nothing ends the stage.
 * After AUTO_AFTER seconds without a tap an auto pilot hops over the obstacles gently (the boat is a bit slower).
 * The trip ends at the harbor of a big city with a big green statue on its island.
 *
 * Fairness: obstacles come one per slot, always far enough apart for a jump, and coins arc over them.
 */
final class BoatStage extends Stage {
    static final int SPEEDBOAT = 0, SAILBOAT = 1, FERRY = 2;
    static final String[] TITLES = {"LANCHA!", "VELEIRO!", "BALSA!"};

    // obstacles (solid), pickups, friends, waves
    static final int K_BUOY = 0, K_LOG = 1, K_ROCK = 2, K_WHALE = 3;
    static final int K_COIN = 10, K_FRUIT = 11, K_CHEST = 12, K_BOTTLE = 13;
    static final int K_DOLPHIN = 20, K_GULL = 21, K_TURTLE = 22, K_FISH = 23;
    static final int K_WAVE = 30;

    static final int ISLAND = 0, LIGHTHOUSE = 1;

    static final float[] LANE_Y = {126f, 144f, 162f};
    static final float HORIZON = 94f;
    static final float PX = 84f;                 // the boat screen x
    static final float ISLAND_PAR = 0.45f;
    static final float MIN_FINALE = 520f;
    static final float SURF = LANE_Y[1];         // the water line the boat floats on
    static final float JUMP_V = 125f, GRAVITY = 190f, FALL_MAX = 90f, CEIL_H = 92f, HOLD_JUMP = 0.6f;
    static final float AUTO_AFTER = 4f;
    static final float BOAT_HW = 8f;            // the half width used for hits (a bit smaller than the drawing)

    static final class Obj {
        int kind, lane, variant;
        float x, y, hw, vx, ph, age;
        boolean taken, told, jumped;

        boolean solid() {
            return kind < K_COIN;
        }

        boolean friend() {
            return kind >= K_DOLPHIN && kind < K_WAVE;
        }

        /** How high the obstacle is above the water: a jump must be higher than this. */
        float top() {
            switch (kind) {
                case K_BUOY: return 10f;
                case K_LOG: return 6f;
                case K_ROCK: return 10f;
                default: return 11f;
            }
        }

        /** Half width used for the hit (the whale is only hit on its back). */
        float hitHw() {
            return kind == K_WHALE ? 12f : hw;
        }

        /** Coins a hit costs, 1 to 3. */
        int cost() {
            switch (kind) {
                case K_ROCK: return variant == 1 ? 3 : 2;
                default: return 1;
            }
        }
    }

    static final class Landmark {
        int kind, variant;
        float x;
        boolean told;
    }

    static final class Pop {
        float x, y, age;
        int type;           // 0 sparkle, 1 splash, 2 star
    }

    final int boat;
    final float baseSpeed;
    final float length;                 // the distance the boat travels
    final float finale;                 // the distance the city is in view
    final float cityPar, statueX;
    final List<Obj> objs = new ArrayList<>();
    final List<Landmark> landmarks = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    final Set<String> said = new HashSet<>();
    private final List<String[]> queue = new ArrayList<>();

    float dist, by = SURF, speedNow;
    int lane = 1;
    float height, vh;                   // height above the water and its speed (up is positive)
    boolean touching, auto;
    float holdT, idleTime, sinceInput = 99f;
    float wobble, blink, hitSlow, bob;
    int flaps, bumps;
    float waveT, nextWave, labelT, statueT, endT, hornT;
    String labelEn = "", labelEs = "";
    boolean statueShown, ended;
    int hits, coinsLost, coinsGot, chests, bottles, nearMisses, friendsTapped;
    private float nextSlot, nextFriend, nextBigWave;
    private int prevFree = 1;
    private boolean whaleDone, firstHitTold;

    BoatStage(Game game, long seed) {
        this(game, seed, -1);
    }

    BoatStage(Game game, long seed, int kind) {
        super(game, seed);
        this.boat = kind >= 0 ? kind : rnd.nextInt(3);
        this.baseSpeed = boat == SPEEDBOAT ? 72f : boat == SAILBOAT ? 54f : 46f;
        this.length = baseSpeed * 70f;
        this.finale = Math.max(MIN_FINALE, viewW * 1.4f);
        this.cityPar = 0.55f * viewW / finale;
        this.statueX = viewW + cityPar * (length - finale);
        nextSlot = PX + 300f;
        nextFriend = PX + 260f;
        nextBigWave = PX + 420f;
        nextWave = 4f + rnd.nextFloat() * 3f;
        hornT = 6f + rnd.nextFloat() * 6f;
        makeLandmarks();
        talk(0, Lines.get("stage.boat.look_at_the_sea_call", "call", game.who().call));
        word("BOAT", boat == SAILBOAT ? "VELERO" : "BARCO");
        word("SEA", "MAR");
    }

    private void makeLandmarks() {
        float x = 120f + rnd.nextInt(100);
        int kind = rnd.nextBoolean() ? ISLAND : LIGHTHOUSE;
        float limit = ISLAND_PAR * (length - finale) - 40f;
        while (x < limit) {
            Landmark l = new Landmark();
            l.kind = kind;
            l.x = x;
            l.variant = rnd.nextInt(4);
            landmarks.add(l);
            x += 330f + rnd.nextInt(180);
            if (rnd.nextInt(4) != 0) kind = 1 - kind;
        }
    }

    @Override
    String title() {
        return TITLES[boat];
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.max(0f, Math.min(0.999f, dist / length));
    }

    @Override
    boolean engine() {
        return boat != SAILBOAT;
    }

    @Override
    float engineRate() {
        return (boat == SPEEDBOAT ? 1.0f : 0.7f) + 0.25f * (speedNow / baseSpeed);
    }

    @Override
    int music() {
        return 1;
    }

    // ---- controls ----

    float worldX() {
        return dist + PX;
    }

    static float clampf(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    float laneY(int l) {
        return LANE_Y[Math.max(0, Math.min(2, l))];
    }

    /** One flap on the water: a jump, or a flap higher when already in the air. */
    void flap() {
        vh = height > 1f ? JUMP_V * 0.85f : JUMP_V;
        flaps++;
        sound(height > 1f ? Game.S_JUMP : Game.S_BOING);
        if (height <= 1f) splash(worldX(), SURF);
    }

    /** Screen y of the middle of the boat. */
    float boatY() {
        return by - height - 8f;
    }

    /** A friend can be caught while it is out of the water (a dolphin leaping, a fish jumping, a gull). */
    boolean catchable(Obj o) {
        switch (o.kind) {
            case K_DOLPHIN:
                return friendY(o) < o.y - 10f;
            case K_FISH:
                return friendY(o) < o.y - 3f;
            case K_GULL:
                return true;
            default:
                return false;
        }
    }

    /** Screen y of a friend now. */
    float friendY(Obj o) {
        float p = o.age + o.ph;
        switch (o.kind) {
            case K_DOLPHIN: {
                float s = (float) Math.sin(p * 2.6f);
                return o.y - Math.max(0f, s) * 26f;
            }
            case K_FISH: {
                float s = (float) Math.sin((p % 2.4f) / 0.9f * Math.PI);
                return o.y - (p % 2.4f < 0.9f ? s * 16f : -6f);
            }
            case K_GULL:
                return o.y + (float) Math.sin(p * 2f) * 4f;
            default:
                return o.y + (float) Math.sin(p * 1.5f) * 1f;
        }
    }

    @Override
    void onDown(float x, float y) {
        idleTime = 0;
        sinceInput = 0;
        auto = false;
        touching = true;
        holdT = 0;
        flap();
    }

    @Override
    void onMove(float x, float y) {
        sinceInput = 0;
    }

    @Override
    void onUp(float x, float y) {
        touching = false;
        sinceInput = 0;
    }

    private void catchFriend(Obj f) {
        f.taken = true;
        friendsTapped++;
        Pop p = new Pop();
        p.x = f.x;
        p.y = friendY(f);
        pops.add(p);
        if (f.kind == K_GULL) {
            sound(Game.S_TWEET);
        } else {
            sound(Game.S_BOING);
        }
        int n = f.kind == K_DOLPHIN ? 2 : 1;
        addCoins(n);
        coinsGot += n;
        f.vx += baseSpeed * 0.8f;     // swims away happy
    }

    boolean showArrows() {
        return !touching && (time < 7f || idleTime > 3f) && !ended;
    }

    float difficulty() {
        return Math.max(0f, Math.min(1f, worldX() / length));
    }

    boolean airborne() {
        return height > 2f;
    }

    boolean waving() {
        return waveT > 0f;
    }

    // ---- rules ----

    @Override
    void tick(float dt) {
        sinceInput += dt;
        idleTime = touching ? 0f : idleTime + dt;
        auto = idleTime > AUTO_AFTER && !ended;
        if (touching) {
            holdT += dt;
            if (holdT >= HOLD_JUMP) {
                holdT = 0f;
                flap();
            }
        }
        if (auto && height < 1.5f && vh <= 0f && obstacleAhead()) {
            vh = JUMP_V * 0.9f;
            flaps++;
            sound(Game.S_BOING);
            splash(worldX(), SURF);
        }
        physics(dt);

        // speed: a child who steers is faster; a hit slows down for a moment; wind pushes the sailboat
        boolean active = !auto;
        speedNow = baseSpeed * (active ? 1f : 0.8f);
        if (hitSlow > 0f) speedNow *= 0.6f;
        if (boat == SAILBOAT) speedNow *= 1f + 0.08f * (float) Math.sin(time * 0.7f);
        if (!ended) dist = Math.min(length, dist + speedNow * dt);

        wobble = Math.max(0f, wobble - dt);
        blink = Math.max(0f, blink - dt);
        hitSlow = Math.max(0f, hitSlow - dt);
        float amp = 1.2f + 2.2f * difficulty();
        bob = (float) Math.sin(time * 2.3f) * amp;

        waveT = waveT > 0f ? Math.max(0f, waveT - dt) : waveT;
        nextWave -= dt;
        if (nextWave <= 0f) {
            waveT = 1.8f;
            nextWave = 5f + rnd.nextFloat() * 4f;
        }
        hornT -= dt;
        if (hornT <= 0f) {
            hornT = 18f + rnd.nextFloat() * 8f;
            if (boat == FERRY) sound(Game.S_HONK);
        }

        spawn();
        move(dt);
        collide();
        scenery();
        cleanup(dt);
        labels(dt);

        if (dist >= length) {
            if (!ended) {
                ended = true;
                talk(0, Lines.get("stage.boat.we_arrived_in_new_york"));
                if (boat == FERRY) sound(Game.S_HONK);
            }
            endT += dt;
            if (endT > 2.2f) finish();
        }
    }

    /** Gravity and the water: the boat floats on the surface when idle, a jump goes up and falls back at a capped speed. */
    private void physics(float dt) {
        if (height <= 0f && vh <= 0f) {
            height = 0f;
            vh = 0f;
            return;
        }
        vh = Math.max(-FALL_MAX, vh - GRAVITY * dt);
        height += vh * dt;
        if (height >= CEIL_H) {
            height = CEIL_H;
            vh = Math.min(vh, -30f);
            bump();
        }
        if (height <= 0f) {
            if (vh < -45f) splash(worldX(), SURF);
            height = 0f;
            vh = 0f;
        }
    }

    /** The top of the sky: a soft bump that costs 1 coin. */
    private void bump() {
        if (blink > 0f) return;
        bumps++;
        blink = 1f;
        wobble = 0.8f;
        sound(Game.S_BUMP);
        addCoins(-1);
        coinsLost++;
    }

    /** The auto pilot looks for an obstacle 0.6 s ahead. */
    private boolean obstacleAhead() {
        float wx = worldX();
        for (Obj o : objs) {
            if (o.taken || !o.solid()) continue;
            float c = o.x - wx;
            if (c > 0f && c < speedNow * 0.62f) return true;     // the apex of the jump is then over the obstacle
        }
        return false;
    }

    private void spawn() {
        float edge = dist + viewW + 140f;
        while (nextSlot < edge) {
            if (nextSlot < length - 150f) spawnSlot(nextSlot);
            float d = Math.min(1f, nextSlot / length);
            nextSlot += 175f - 45f * d + rnd.nextInt(30);
        }
        while (nextFriend < edge) {
            if (nextFriend < length - 100f) spawnFriend(nextFriend);
            nextFriend += 150f + rnd.nextInt(170);
        }
        while (nextBigWave < edge) {
            if (nextBigWave < length - 200f) {
                Obj w = new Obj();
                w.kind = K_WAVE;
                w.x = nextBigWave;
                w.y = 130f;
                w.hw = 6f;
                objs.add(w);
            }
            float d = Math.min(1f, nextBigWave / length);
            nextBigWave += (11f - 5f * d) * baseSpeed * (0.8f + rnd.nextFloat() * 0.5f);
        }
    }

    Obj make(int kind, int lane, float x) {
        Obj o = new Obj();
        o.kind = kind;
        o.lane = lane;
        o.x = x;
        o.ph = rnd.nextFloat() * 6f;
        switch (kind) {
            case K_BUOY: o.hw = 6f; o.y = laneY(lane) - 2f; break;
            case K_LOG: o.hw = 11f; o.y = laneY(lane) - 1f; break;
            case K_ROCK: o.hw = 9f; o.y = laneY(lane) - 1f; break;
            case K_WHALE: o.hw = 24f; o.y = laneY(lane) - 1f; break;
            case K_CHEST: o.hw = 9f; o.y = laneY(lane) - 3f; break;
            default: o.hw = 7f; o.y = laneY(lane) - 8f;
        }
        return o;
    }

    private void spawnSlot(float x) {
        float d = Math.min(1f, x / length);
        float pBlock = (0.4f + 0.35f * d) * (x < 800f ? 0.5f : 1f);
        Obj block = null;
        if (rnd.nextFloat() < pBlock) {
            int r = rnd.nextInt(100);
            int kind = r < 35 ? K_BUOY : r < 65 ? K_LOG : r < 92 ? K_ROCK : K_WHALE;
            if (!whaleDone && d > 0.25f) kind = K_WHALE;
            if (kind == K_WHALE) whaleDone = true;
            block = make(kind, 1, x);
            block.variant = kind == K_ROCK ? rnd.nextInt(2) : rnd.nextInt(3);
            objs.add(block);
        }
        float r = rnd.nextFloat();
        if (block != null) {
            // coins arc over the obstacle: the jump that clears it collects them
            if (r < 0.8f) arc(x - 28f, 5, 14f, 18f + rnd.nextInt(10));
        } else if (r < 0.06f) {
            objs.add(make(K_CHEST, 1, x));
        } else if (r < 0.12f) {
            objs.add(make(K_BOTTLE, 1, x));
        } else if (r < 0.26f) {
            Obj f = make(K_FRUIT, 1, x);
            f.y = SURF - 24f - rnd.nextInt(8);
            f.variant = rnd.nextInt(4);
            objs.add(f);
        } else if (r < 0.7f) {
            arc(x - 28f, 5, 14f, 14f + rnd.nextInt(14));
        } else if (r < 0.9f) {
            for (int i = 0; i < 3; i++) objs.add(make(K_COIN, 1, x - 16f + i * 16f));
        }
    }

    /** Coins in the shape of one jump: a rhythm to tap. */
    private void arc(float x0, int n, float gap, float peak) {
        for (int i = 0; i < n; i++) {
            Obj c = make(K_COIN, 1, x0 + i * gap);
            c.y = SURF - 8f - (float) Math.sin(Math.PI * (i + 0.5f) / n) * peak;
            objs.add(c);
        }
    }

    private void spawnFriend(float x) {
        int r = rnd.nextInt(100);
        int kind = r < 35 ? K_DOLPHIN : r < 60 ? K_GULL : r < 75 ? K_TURTLE : K_FISH;
        if (!said.contains("DOLPHIN") && !hasKind(K_DOLPHIN)) kind = K_DOLPHIN;
        Obj o = new Obj();
        o.kind = kind;
        o.x = x;
        o.ph = rnd.nextFloat() * 6f;
        switch (kind) {
            case K_DOLPHIN:
                o.y = 126f + rnd.nextInt(6);
                o.vx = baseSpeed * 0.7f;
                break;
            case K_GULL:
                o.y = 62f + rnd.nextInt(18);
                o.vx = baseSpeed * 0.45f;
                break;
            case K_TURTLE:
                o.y = HORIZON + 18f + rnd.nextInt(6);
                o.vx = baseSpeed * 0.1f;
                break;
            default:
                o.y = SURF - 2f;
                o.vx = 0f;
        }
        objs.add(o);
    }

    private boolean hasKind(int kind) {
        for (Obj o : objs) if (o.kind == kind) return true;
        return false;
    }

    private void move(float dt) {
        for (Obj o : objs) {
            o.age += dt;
            o.x += o.vx * dt;
        }
        for (Pop p : pops) p.age += dt;
    }

    private void collide() {
        float wx = worldX();
        float cy = boatY();
        for (Obj o : objs) {
            if (o.taken) continue;
            float dx = Math.abs(o.x - wx);
            if (o.friend()) {
                if (dx < 15f && catchable(o) && Math.abs(friendY(o) - cy) < 17f) catchFriend(o);
                continue;
            }
            if (o.kind == K_WAVE) {
                if (dx < 6f) {
                    o.taken = true;
                    if (height < 1f && vh <= 0f) vh = 45f;     // a small free hop on the swell
                    splash(wx, SURF);
                }
                continue;
            }
            float reach = (o.solid() ? o.hitHw() : o.hw) + BOAT_HW;
            if (dx >= reach) {
                if (o.solid() && !o.jumped && o.x < wx - reach) {
                    o.taken = true;
                    if (height < o.top() + 12f) nearMisses++;
                }
                continue;
            }
            if (o.solid()) {
                if (height > o.top()) {
                    if (!o.jumped) {
                        o.jumped = true;
                        nearMisses++;
                        if (nearMisses == 1) talk(1, Lines.get("stage.boat.i_jumped"));
                    }
                    continue;
                }
                if (blink > 0f) continue;
                o.taken = true;
                hit(o);
            } else if (Math.abs(o.y - cy) < 14f) {
                o.taken = true;
                pickup(o);
            }
        }
    }

    private void hit(Obj o) {
        int before = game.coins;
        addCoins(-o.cost());
        coinsLost += before - game.coins;
        hits++;
        wobble = 1.3f;
        blink = 1.6f;
        hitSlow = 1.0f;
        sound(Game.S_BUMP);
        if (o.kind == K_WHALE) {
            sound(Game.S_BOING);
            talk(1, Lines.get("stage.boat.the_whale_is_sleeping"));
        } else if (!firstHitTold) {
            firstHitTold = true;
            talk(0, Lines.get("stage.boat.watch_out_for_the_rocks"));
        }
        splash(o.x, laneY(o.lane));
    }

    private void pickup(Obj o) {
        Pop p = new Pop();
        p.x = o.x;
        p.y = o.y;
        switch (o.kind) {
            case K_COIN:
                addCoins(1);
                coinsGot++;
                break;
            case K_FRUIT:
                addFruit();
                sound(Game.S_FRUIT);
                break;
            case K_CHEST:
                addCoins(3);
                coinsGot += 3;
                chests++;
                p.type = 2;
                talk(0, Lines.get("stage.boat.a_treasure"));
                break;
            default:
                addCoins(2);
                coinsGot += 2;
                bottles++;
                p.type = 2;
        }
        pops.add(p);
    }

    private void splash(float x, float y) {
        Pop p = new Pop();
        p.x = x;
        p.y = y;
        p.type = 1;
        pops.add(p);
    }

    private void scenery() {
        for (Landmark l : landmarks) {
            if (!l.told && l.x - ISLAND_PAR * dist < viewW - 40f) {
                l.told = true;
                if (l.kind == ISLAND) word("ISLAND", "ISLA");
                else word("LIGHTHOUSE", "FARO");
            }
        }
        if (!statueShown && statueX - cityPar * dist < viewW - 10f) {
            statueShown = true;
            statueT = 6.5f;
            say("en", "THE STATUE OF LIBERTY");
            say("es", "LA ESTATUA DE LA LIBERTAD");
            talk(0, Lines.get("stage.boat.look_at_the_statue_of"));
            if (boat == FERRY) sound(Game.S_HONK);
        }
        for (Obj o : objs) {
            if (!o.friend() || o.told || o.x - dist > viewW - 20f) continue;
            o.told = true;
            switch (o.kind) {
                case K_DOLPHIN: word("DOLPHIN", "DELFÍN"); break;
                case K_FISH: word("FISH", "PEZ"); break;
                case K_GULL: sound(Game.S_TWEET); break;
                default: word("TURTLE", "TORTUGA");
            }
        }
        for (Obj o : objs) {
            if (o.kind == K_WHALE && !o.told && o.x - dist < viewW - 20f) {
                o.told = true;
                word("WHALE", "BALLENA");
            }
        }
    }

    private void word(String en, String es) {
        if (said.contains(en)) return;
        for (String[] q : queue) if (q[0].equals(en)) return;
        queue.add(new String[]{en, es});
    }

    private void labels(float dt) {
        statueT = Math.max(0f, statueT - dt);
        labelT = Math.max(0f, labelT - dt);
        if (labelT <= 0f && statueT <= 0f && !queue.isEmpty()) {
            String[] w = queue.remove(0);
            said.add(w[0]);
            labelEn = w[0];
            labelEs = w[1];
            labelT = 2.4f;
            say("en", w[0]);
            say("es", w[1]);
        }
    }

    private void cleanup(float dt) {
        float behind = dist - 160f;
        for (int i = objs.size() - 1; i >= 0; i--) {
            Obj o = objs.get(i);
            if (o.x < behind || (o.taken && o.friend() && o.x - dist > viewW + 60f)) objs.remove(i);
        }
        for (int i = pops.size() - 1; i >= 0; i--) if (pops.get(i).age > 0.7f) pops.remove(i);
    }
}
