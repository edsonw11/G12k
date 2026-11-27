package com.g12k.papai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A boat trip on the sea, scrolling right to left by itself. Three wave lanes: touch the top half to go up a lane, the bottom
 * half to go down (hold to keep going), or drag up and down. Waves bob the boat and big waves make it jump (it flies over
 * obstacles while in the air). A hit costs 1 to 3 coins and a wobble, never more. The trip ends at the harbor of a big city
 * with a big green statue on its island.
 *
 * Fairness: the sea is cut into slots. Every slot has one free lane and the free lane moves at most one lane from the
 * previous slot, so a free path always exists. Pickups sit in the free lane. An idle child still arrives (a bit slower).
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

    float dist, by, speedNow;
    int lane = 1;
    boolean touching, dragging;
    float touchY, holdT, idleTime, sinceInput = 99f;
    float wobble, blink, hitSlow, jumpT, jumpH, bob;
    float waveT, nextWave, labelT, statueT, endT, hornT;
    String labelEn = "", labelEs = "";
    boolean statueShown, ended;
    int hits, coinsLost, coinsGot, chests, bottles, nearMisses, laneChanges, friendsTapped;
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
        by = LANE_Y[1];
        nextSlot = PX + 300f;
        nextFriend = PX + 260f;
        nextBigWave = PX + 420f;
        nextWave = 4f + rnd.nextFloat() * 3f;
        hornT = 6f + rnd.nextFloat() * 6f;
        makeLandmarks();
        talk(0, "OLHA O MAR, " + game.who().call + "!");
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

    float laneY(int l) {
        return LANE_Y[Math.max(0, Math.min(2, l))];
    }

    private void step(int dir) {
        int n = Math.max(0, Math.min(2, lane + dir));
        if (n == lane) return;
        lane = n;
        laneChanges++;
        sound(Game.S_WHOOSH);
    }

    private int nearestLane(float y) {
        int best = 0;
        for (int i = 1; i < 3; i++) if (Math.abs(LANE_Y[i] - y) < Math.abs(LANE_Y[best] - y)) best = i;
        return best;
    }

    /** The friend (dolphin, gull, turtle, fish) under a finger, or null. */
    private Obj friendAt(float x, float y) {
        Obj best = null;
        float bd = 22f * 22f;
        for (Obj o : objs) {
            if (!o.friend() || o.taken) continue;
            float dx = o.x - dist - x, dy = friendY(o) - y;
            float d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = o;
            }
        }
        return best;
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
                return o.y - (p % 2.4f < 0.9f ? s * 14f : -6f);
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
        Obj f = friendAt(x, y);
        if (f != null) {
            tapFriend(f);
            return;
        }
        touching = true;
        dragging = false;
        touchY = y;
        holdT = 0;
        step(y < 90f ? -1 : 1);
    }

    @Override
    void onMove(float x, float y) {
        sinceInput = 0;
        if (!touching) return;
        if (Math.abs(y - touchY) > 12f) dragging = true;
        if (dragging) {
            int n = nearestLane(y);
            if (n != lane) {
                lane = n;
                laneChanges++;
                sound(Game.S_WHOOSH);
            }
        }
    }

    @Override
    void onUp(float x, float y) {
        touching = false;
        dragging = false;
        sinceInput = 0;
    }

    private void tapFriend(Obj f) {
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
        if (f.kind == K_DOLPHIN) {
            addCoins(1);
            coinsGot++;
        }
        f.vx += baseSpeed * 0.8f;     // swims away happy
    }

    boolean showArrows() {
        return !touching && (time < 7f || idleTime > 3f) && !ended;
    }

    float difficulty() {
        return Math.max(0f, Math.min(1f, worldX() / length));
    }

    boolean airborne() {
        return jumpT > 0f && jumpT < 0.9f;
    }

    boolean waving() {
        return waveT > 0f;
    }

    // ---- rules ----

    @Override
    void tick(float dt) {
        sinceInput += dt;
        idleTime = touching ? 0f : idleTime + dt;
        if (touching && !dragging) {
            holdT += dt;
            if (holdT >= 0.55f) {
                holdT = 0f;
                step(touchY < 90f ? -1 : 1);
            }
        }
        float target = laneY(lane);
        float dy = target - by;
        float mv = 95f * dt;
        by += Math.abs(dy) <= mv ? dy : Math.signum(dy) * mv;

        // speed: a child who steers is faster; a hit slows down for a moment; wind pushes the sailboat
        boolean active = touching || sinceInput < 2.5f;
        speedNow = baseSpeed * (active ? 1f : 0.8f);
        if (hitSlow > 0f) speedNow *= 0.6f;
        if (boat == SAILBOAT) speedNow *= 1f + 0.08f * (float) Math.sin(time * 0.7f);
        if (!ended) dist = Math.min(length, dist + speedNow * dt);

        wobble = Math.max(0f, wobble - dt);
        blink = Math.max(0f, blink - dt);
        hitSlow = Math.max(0f, hitSlow - dt);
        float amp = 1.2f + 2.2f * difficulty();
        bob = (float) Math.sin(time * 2.3f) * amp;
        if (jumpT > 0f) {
            jumpT += dt / 1.1f;
            if (jumpT >= 1f) {
                jumpT = 0f;
                splash(worldX(), laneY(lane));
            }
        }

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
                talk(0, "CHEGAMOS EM NOVA YORK!");
                if (boat == FERRY) sound(Game.S_HONK);
            }
            endT += dt;
            if (endT > 2.2f) finish();
        }
    }

    private void spawn() {
        float edge = dist + viewW + 140f;
        while (nextSlot < edge) {
            if (nextSlot < length - 150f) spawnSlot(nextSlot);
            float d = Math.min(1f, nextSlot / length);
            nextSlot += 150f - 55f * d + rnd.nextInt(30);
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
        int free = Math.max(0, Math.min(2, prevFree + rnd.nextInt(3) - 1));
        float pBlock = (0.28f + 0.45f * d) * (x < 800f ? 0.5f : 1f);
        for (int l = 0; l < 3; l++) {
            if (l == free || rnd.nextFloat() >= pBlock) continue;
            int r = rnd.nextInt(100);
            int kind = r < 35 ? K_BUOY : r < 65 ? K_LOG : r < 92 ? K_ROCK : K_WHALE;
            if (!whaleDone && d > 0.25f) kind = K_WHALE;
            if (kind == K_WHALE) whaleDone = true;
            Obj o = make(kind, l, x);
            o.variant = kind == K_ROCK ? rnd.nextInt(2) : rnd.nextInt(3);
            objs.add(o);
        }
        prevFree = free;
        float r = rnd.nextFloat();
        if (r < 0.06f) {
            objs.add(make(K_CHEST, free, x));
        } else if (r < 0.12f) {
            objs.add(make(K_BOTTLE, free, x));
        } else if (r < 0.24f) {
            Obj f = make(K_FRUIT, free, x);
            f.variant = rnd.nextInt(4);
            objs.add(f);
        } else if (r < 0.9f) {
            for (int i = 0; i < 3; i++) objs.add(make(K_COIN, free, x - 16f + i * 16f));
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
                o.y = HORIZON + 22f + rnd.nextInt(8);
                o.vx = baseSpeed * 0.7f;
                break;
            case K_GULL:
                o.y = 34f + rnd.nextInt(34);
                o.vx = baseSpeed * 0.45f;
                break;
            case K_TURTLE:
                o.y = HORIZON + 18f + rnd.nextInt(6);
                o.vx = baseSpeed * 0.1f;
                break;
            default:
                o.y = laneY(rnd.nextInt(3)) - 4f;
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
        float bhw = boat == FERRY ? 18f : 12f;
        float cy = by;
        for (Obj o : objs) {
            if (o.taken || o.friend()) continue;
            float dx = Math.abs(o.x - wx);
            if (o.kind == K_WAVE) {
                if (dx < 6f && jumpT == 0f) {
                    jumpT = 0.001f;
                    jumpH = 8f + 6f * difficulty();
                    sound(Game.S_WHOOSH);
                    splash(wx, by);
                    o.taken = true;
                }
                continue;
            }
            if (dx >= o.hw + bhw) {
                if (o.solid() && !o.jumped && o.x < wx - o.hw - bhw) {
                    o.taken = true;
                    if (Math.abs(laneY(o.lane) - cy) < 22f) nearMisses++;
                }
                continue;
            }
            if (Math.abs(laneY(o.lane) - cy) > 10f) continue;
            if (o.solid()) {
                if (airborne()) {
                    if (!o.jumped) {
                        o.jumped = true;
                        nearMisses++;
                        if (nearMisses == 1) talk(1, "PULEI!");
                    }
                    continue;
                }
                if (blink > 0f) continue;
                o.taken = true;
                hit(o);
            } else {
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
            talk(1, "A BALEIA ESTÁ DORMINDO!");
        } else if (!firstHitTold) {
            firstHitTold = true;
            talk(0, "CUIDADO COM AS PEDRAS!");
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
                talk(0, "UM TESOURO!");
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
            talk(0, "OLHA A ESTÁTUA DA LIBERDADE!");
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
