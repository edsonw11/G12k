package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Pedro's skateboard ride (our own take on the early 90s side scrolling skate prank games). Once per walk, only with Pedro
 * along, a glowing skateboard waits on the street with coins leading to it. When the boy touches it Pedro hops on and the
 * trio rides for about RIDE_TIME seconds at a faster speed: one tap is an ollie (a jump over hydrants, trash cans, cones
 * and a barking dog), a tap near the start of a fence or a bench is a grind with sparks, a tap when a glowing target is
 * close tags it in a harmless funny way (a sticker, a chalk smile, a water balloon, a confetti balloon). A hit only makes
 * Pedro wobble and step off for a moment: there is no game over, and a child who never taps still finishes the walk.
 * The normal pranks rest while the ride runs. No Android classes here.
 */
final class SkateRide {
    enum Phase { IDLE, RIDING, DONE }

    // what is on the street
    static final int OBSTACLE = 0, RAIL = 1, RAMP = 2, TARGET = 3;
    static final int HYDRANT = 0, TRASH = 1, CONE = 2, DOG = 3;
    static final int FENCE = 0, BENCH = 1;
    static final int MAILBOX = 0, STATUE = 1, NEIGHBOR = 2, PIGEONS = 3;
    // the harmless tags
    static final int STICKER = 0, CHALK = 1, SPLASH = 2, CONFETTI = 3;

    static final float SPEED = 115f, RIDE_TIME = 25f;
    static final float JUMP_V = 200f, GRAVITY = 520f, HOP_V = 130f, RAMP_V = 290f;
    /** How far ahead of the rider a tap still grinds a rail or tags a target (and how far behind it still counts). */
    static final float GRIND_AHEAD = 46f, TAG_AHEAD = 52f, TAG_BEHIND = 12f;
    static final float WOBBLE_TIME = 1.0f, SAFE_AFTER_HIT = 1.6f, CHAIN_TIME = 3f;
    static final int TARGETS = 6;
    /** The pickup waits this far from the start of the walk (random inside). */
    static final float PICKUP_MIN = 330f, PICKUP_SPAN = 370f;

    /** One thing on the ride course: x is its left edge, h its height (a rail: the height of the grinding surface). */
    static final class Item {
        int kind, sub;
        float x, w, h;
        /** Seconds since it was tagged, -1 before. */
        float t = -1;
        boolean done, hit, over, seen;
    }

    private final Game g;
    Phase phase = Phase.IDLE;
    final List<Item> items = new ArrayList<>();
    float pickupX;
    boolean pickupOn;
    /** How many pickups were put on the walk and how many rides were done. */
    int pickups, rides;
    float rideTime, startX, endX, endTime;
    /** The rider's height over the street and its vertical speed. */
    float h, vh;
    float wobble, invuln, idleTime, chainTime;
    Item grind;
    int tagged, hits, grinds, ollies, clears, ramps, chain, score;
    String banner = "";
    float bannerTime;
    /** After the ride Pedro carries the board for the rest of the walk. */
    boolean carrying;

    SkateRide(Game g) {
        this.g = g;
    }

    void clear() {
        phase = Phase.IDLE;
        items.clear();
        pickupX = 0;
        pickupOn = false;
        pickups = 0;
        rides = 0;
        rideTime = 0;
        startX = 0;
        endX = 0;
        endTime = 0;
        h = 0;
        vh = 0;
        wobble = 0;
        invuln = 0;
        idleTime = 0;
        chainTime = 0;
        grind = null;
        tagged = 0;
        hits = 0;
        grinds = 0;
        ollies = 0;
        clears = 0;
        ramps = 0;
        chain = 0;
        score = 0;
        banner = "";
        bannerTime = 0;
        carrying = false;
    }

    // ------------------------------------------------------------------ the pickup

    /** Called when the walk is built: one pickup (only with Pedro along) with coins leading to it. */
    void plan() {
        clear();
        if (!g.withPedro()) return;
        placeAt(PICKUP_MIN + g.rnd.nextFloat() * PICKUP_SPAN);
    }

    /** The validation menu: the pickup right ahead of the boy. */
    void placeAhead(float x) {
        if (phase != Phase.IDLE) return;
        placeAt(x);
    }

    private void placeAt(float x) {
        if (!pickupOn) pickups++;
        pickupX = x;
        pickupOn = true;
        clearHazards(x - 40, x + 50);
        for (int i = 0; i < 4; i++) g.add(Game.COIN, x - 90 + i * 20).y = Game.GROUND - 16;
    }

    private static boolean keeps(int kind) {
        return kind == Game.COIN || kind == Game.FRUIT || kind == Game.LOOSE;
    }

    /** The street of the ride has its own props: the usual hazards (and the springs and boosts) there are taken away. */
    private void clearHazards(float from, float to) {
        for (Thing t : g.things) if (!t.gone && !keeps(t.kind) && t.x > from && t.x < to) t.gone = true;
    }

    boolean active() {
        return phase == Phase.RIDING;
    }

    /** The ride is over and its last banner is gone (the validation menu goes back then). */
    boolean finished() {
        return phase == Phase.DONE && bannerTime <= 0;
    }

    /** The speed of the trio: faster on the board, back to a walk while Pedro is off it. */
    float speed() {
        return wobble > 0 ? Game.RUN : SPEED;
    }

    /** The prank scenes keep away from the pickup and rest during the whole ride. */
    boolean blocksPrank(float sceneX) {
        return phase == Phase.RIDING || (pickupOn && Math.abs(sceneX - pickupX) < 150f);
    }

    /** The middle of Pedro (the front of the trio) in the world. */
    float rx() {
        return g.x + 6;
    }

    // ------------------------------------------------------------------ the loop

    void update(float dt) {
        bannerTime = Math.max(0, bannerTime - dt);
        switch (phase) {
            case IDLE:
                if (pickupOn && g.bumpTime <= 0 && g.pranks.target == null && !g.pranks.onTrike() && g.feetY > Game.GROUND - 70
                        && rx() >= pickupX - 4) {
                    begin();
                }
                break;
            case RIDING:
                ride(dt);
                break;
            default:
                endTime += dt;
                break;
        }
    }

    private void begin() {
        phase = Phase.RIDING;
        pickupOn = false;
        rideTime = 0;
        startX = g.x;
        endX = Math.min(Game.CURB_X - 50, g.x + SPEED * RIDE_TIME);
        h = 0;
        vh = 0;
        wobble = 0;
        invuln = 0.8f;
        idleTime = 0;
        chain = 0;
        chainTime = 0;
        grind = null;
        tagged = 0;
        hits = 0;
        grinds = 0;
        ollies = 0;
        clears = 0;
        ramps = 0;
        score = 0;
        g.boostTime = 0;
        clearHazards(g.x - 10, endX + 90);
        build();
        g.pranks.pause();
        g.sounds.add(Game.S_UNLOCK);
        g.sounds.add(Game.S_HOORAY);
        for (int i = 0; i < 10; i++) g.fx.sparkle(rx(), Game.GROUND - 16, 100);
        g.fx.text(rx(), Game.GROUND - 50, "SKATE!");
        shout("SKATE!");
        g.speech.clear();
        g.speech.say(0, Lines.get("skate.lets_skate"), 1.3f);
        g.speech.say(1, Lines.get("skate.yaaay"), 1.0f);
        if (g.trio()) g.speech.say(2, Lines.get("skate.wait_for_me"), 1.2f);
        g.reactCooldown = 3.5f;
    }

    /** Lays out the whole street of the ride ahead: targets, rails, ramps and obstacles in a shuffled order. */
    private void build() {
        items.clear();
        float first = startX + 170, last = endX - 130;
        int slots = Math.max(11, (int) ((last - first) / 150f));
        float step = (last - first) / slots;
        List<int[]> bag = new ArrayList<>();
        int[] subs = {MAILBOX, STATUE, NEIGHBOR, PIGEONS};
        for (int i = 0; i < TARGETS; i++) {
            if (i % 4 == 0) shuffle(subs);
            bag.add(new int[]{TARGET, subs[i % 4]});
        }
        for (int i = 0; i < 3; i++) bag.add(new int[]{RAIL, g.rnd.nextInt(2)});
        for (int i = 0; i < 2; i++) bag.add(new int[]{RAMP, 0});
        while (bag.size() < slots) bag.add(new int[]{OBSTACLE, g.rnd.nextInt(4)});
        java.util.Collections.shuffle(bag, g.rnd);
        for (int i = 0; i < bag.size(); i++) add(bag.get(i)[0], bag.get(i)[1], first + i * step + g.rnd.nextFloat() * step * 0.2f);
    }

    /** Puts one thing on the course: the street builder uses it, and so do the tests. */
    Item add(int kind, int sub, float x) {
        Item it = new Item();
        it.kind = kind;
        it.sub = sub;
        it.x = x;
        size(it);
        items.add(it);
        return it;
    }

    private void shuffle(int[] a) {
        for (int i = a.length - 1; i > 0; i--) {
            int j = g.rnd.nextInt(i + 1);
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
    }

    private static void size(Item it) {
        switch (it.kind) {
            case OBSTACLE:
                it.w = it.sub == DOG ? 20 : it.sub == TRASH ? 12 : 10;
                it.h = it.sub == HYDRANT ? 14 : it.sub == TRASH ? 16 : it.sub == CONE ? 12 : 12;
                break;
            case RAIL:
                it.w = it.sub == FENCE ? 56 : 40;
                it.h = 11;
                break;
            case RAMP:
                it.w = 30;
                it.h = 14;
                break;
            default:
                it.w = it.sub == MAILBOX ? 16 : it.sub == STATUE ? 20 : it.sub == NEIGHBOR ? 26 : 28;
                it.h = it.sub == MAILBOX ? 26 : it.sub == STATUE ? 38 : it.sub == NEIGHBOR ? 26 : 14;
                break;
        }
    }

    private void ride(float dt) {
        rideTime += dt;
        idleTime += dt;
        chainTime -= dt;
        if (chainTime <= 0) chain = 0;
        invuln = Math.max(0, invuln - dt);
        float before = wobble;
        wobble = Math.max(0, wobble - dt);
        if (before > 0 && wobble <= 0) { // Pedro hops back on
            g.sounds.add(Game.S_BOING);
            g.fx.text(rx(), Game.GROUND - 44, "DE NOVO!");
        }
        float rx = rx();
        if (grind != null) {
            h = grind.h;
            vh = 0;
            if (g.rnd.nextFloat() < dt * 40) g.fx.sparkle(rx - 2, Game.GROUND - h, 90);
            if (rx >= grind.x + grind.w - 3) endGrind();
        } else if (h > 0 || vh > 0) {
            vh -= GRAVITY * dt;
            h += vh * dt;
            if (h <= 0) {
                h = 0;
                vh = 0;
                g.fx.dust(rx - 3, Game.GROUND, 3);
            }
        }
        for (Item it : items) {
            if (it.t >= 0) it.t += dt;
            float dx = it.x - rx;
            if (dx > 220 || dx < -140) continue;
            switch (it.kind) {
                case OBSTACLE: obstacle(it, rx); break;
                case RAMP: ramp(it, rx); break;
                case RAIL: autoLand(it, rx); break;
                default:
                    if (!it.done && it.x + it.w < rx - TAG_BEHIND) it.done = true; // missed: it stays for next time
                    break;
            }
        }
        if (rideTime >= RIDE_TIME || g.x >= endX) finish();
    }

    private void obstacle(Item it, float rx) {
        if (it.done) return;
        float c = it.x + it.w / 2f;
        if (it.sub == DOG && !it.seen && it.x - rx < 90) {
            it.seen = true;
            g.fx.text(it.x + 8, Game.GROUND - 24, "AU AU!");
            g.sounds.add(Game.S_TALK_LO);
        }
        boolean inside = Math.abs(rx - c) < it.w * 0.4f + 3f;
        if (inside && h > 0) it.over = true;
        if (inside && h < it.h - 2f && grind == null && wobble <= 0 && invuln <= 0 && !it.hit) {
            hit(it);
        } else if (rx > it.x + it.w + 3f) {
            it.done = true;
            if (it.over && !it.hit) cleared(it);
        }
    }

    /** The kicker: the rider rolls up its slope and flies off the top (an ollie high over it flies on, no launch). */
    private void ramp(Item it, float rx) {
        if (it.done) return;
        if (rx > it.x + it.w) {
            it.done = true;
            return;
        }
        if (rx < it.x) return;
        float slope = it.h * (rx - it.x) / it.w;
        if (grind != null || h > slope + 1f) return;
        h = Math.max(h, slope);
        if (vh < 0) vh = 0;
        if (wobble > 0 || rx < it.x + it.w - 4) return;
        it.done = true;
        h = it.h;
        vh = RAMP_V;
        ramps++;
        invuln = Math.max(invuln, 1.6f);
        g.coins += 2;
        g.coinPop = 0.3f;
        g.sounds.add(Game.S_BOING);
        g.sounds.add(Game.S_COIN);
        g.fx.text(rx, Game.GROUND - 60, "UAU! +2");
        for (int i = 0; i < 6; i++) g.fx.sparkle(rx, Game.GROUND - 20, 100);
        trick();
    }

    /** Falling onto a rail counts as a grind: forgiving for a small child. */
    private void autoLand(Item it, float rx) {
        if (it.done || grind != null || wobble > 0 || vh >= 0) return;
        if (rx > it.x + 2 && rx < it.x + it.w - 14 && h <= it.h + 3 && h >= it.h - 6) startGrind(it);
    }

    private void hit(Item it) {
        it.hit = true;
        hits++;
        wobble = WOBBLE_TIME;
        invuln = WOBBLE_TIME + SAFE_AFTER_HIT;
        chain = 0;
        chainTime = 0;
        h = 0;
        vh = 0;
        g.coins = Math.max(0, g.coins - 1);
        g.shake = 0.15f;
        g.sounds.add(Game.S_BUMP);
        g.fx.text(rx(), Game.GROUND - 46, "UPA!");
        for (int i = 0; i < 5; i++) g.fx.sparkle(rx(), Game.GROUND - 18, 80);
        g.speech.clear();
        g.speech.say(0, Lines.get("skate.whoa_easy"), 0.9f);
        g.speech.say(1, Lines.get("skate.hahaha"), 0.8f);
        g.reactCooldown = 2f;
    }

    private void cleared(Item it) {
        clears++;
        g.coins++;
        g.coinPop = 0.2f;
        g.sounds.add(Game.S_COIN);
        g.fx.text(it.x + it.w / 2f, Game.GROUND - 40, "+1");
        trick();
    }

    // ------------------------------------------------------------------ the child's tap

    /** Any tap while riding: grind near a rail, tag a target close ahead, or else an ollie. */
    void tap() {
        if (phase != Phase.RIDING || wobble > 0) return;
        idleTime = 0;
        float rx = rx();
        if (grind != null) { // a tap on the rail: hop off early
            Item r = grind;
            grind = null;
            r.done = true;
            vh = HOP_V;
            invuln = Math.max(invuln, 0.5f);
            g.sounds.add(Game.S_JUMP);
            return;
        }
        Item rail = railNear(rx);
        if (rail != null) {
            startGrind(rail);
            return;
        }
        Item target = targetNear(rx);
        if (target != null) {
            tag(target);
            if (h <= 0) vh = HOP_V;
            return;
        }
        if (h <= 0) {
            vh = JUMP_V;
            ollies++;
            g.sounds.add(Game.S_JUMP);
            g.fx.dust(rx - 3, Game.GROUND, 3);
        }
    }

    private Item railNear(float rx) {
        for (Item it : items) {
            if (it.kind == RAIL && !it.done && rx > it.x - GRIND_AHEAD && rx < it.x + it.w - 14) return it;
        }
        return null;
    }

    private Item targetNear(float rx) {
        Item best = null;
        for (Item it : items) {
            if (it.kind != TARGET || it.done) continue;
            float d = it.x - rx;
            if (d > -TAG_BEHIND && d < TAG_AHEAD && (best == null || it.x < best.x)) best = it;
        }
        return best;
    }

    private void startGrind(Item rail) {
        grind = rail;
        grinds++;
        h = rail.h;
        vh = 0;
        g.sounds.add(Game.S_SKID);
        g.fx.text(rx(), Game.GROUND - 40, "ZIIIU!");
        for (int i = 0; i < 6; i++) g.fx.sparkle(rx() - 2, Game.GROUND - h, 100);
    }

    private void endGrind() {
        Item r = grind;
        grind = null;
        r.done = true;
        vh = 70f;
        invuln = Math.max(invuln, 0.5f);
        g.coins += 2;
        g.coinPop = 0.3f;
        g.sounds.add(Game.S_COIN);
        g.fx.text(rx(), Game.GROUND - 52, "+2");
        trick();
    }

    static int tagOf(int targetSub) {
        switch (targetSub) {
            case MAILBOX: return STICKER;
            case STATUE: return CHALK;
            case NEIGHBOR: return SPLASH;
            default: return CONFETTI;
        }
    }

    private void tag(Item it) {
        it.done = true;
        it.t = 0;
        tagged++;
        g.coins += 3;
        g.coinPop = 0.3f;
        g.sounds.add(Game.S_COIN);
        float cx = it.x + it.w / 2f;
        switch (tagOf(it.sub)) {
            case STICKER:
                g.sounds.add(Game.S_BUTTON);
                g.fx.text(cx, Game.GROUND - it.h - 12, "TCHAN! +3");
                break;
            case CHALK:
                g.sounds.add(Game.S_WHOOSH);
                g.fx.text(cx, Game.GROUND - it.h - 12, "HIHI! +3");
                break;
            case SPLASH:
                g.sounds.add(Game.S_BREAK);
                g.sounds.add(Game.S_LAUGH);
                g.fx.text(cx, Game.GROUND - it.h - 12, "QUE FRESQUINHO! +3");
                break;
            default:
                g.sounds.add(Game.S_BREAK);
                g.sounds.add(Game.S_TWEET);
                g.fx.text(cx, Game.GROUND - it.h - 18, "PRU PRU! +3");
                for (int i = 0; i < 6; i++) g.fx.particle(Game.P_BIRD, it.x + 4 + i * 4, Game.GROUND - 8, 30 + g.rnd.nextFloat() * 60,
                        -70 - g.rnd.nextFloat() * 50, 1.4f, 0);
                break;
        }
        g.fx.confetti(cx - 30, 60, 8);
        trick();
        if (tagged == TARGETS) {
            g.coins += 5;
            g.sounds.add(Game.S_HOORAY);
            g.fx.text(rx(), Game.GROUND - 70, "TODOS OS ALVOS! +5");
            shout("TODOS OS ALVOS!");
        }
    }

    /** A trick done: the chain grows and the banner cheers (MANOBRA! after two, RADICAL! after four, then every second one). */
    private void trick() {
        chain++;
        chainTime = CHAIN_TIME;
        score += 10 * chain;
        if (chain == 2) {
            shout("MANOBRA!");
            g.coins++;
        } else if (chain >= 4 && chain % 2 == 0) {
            shout("RADICAL!");
            g.coins += 2;
        }
    }

    private void shout(String s) {
        banner = s;
        bannerTime = 1.6f;
    }

    private void finish() {
        phase = Phase.DONE;
        rides++;
        endTime = 0;
        grind = null;
        h = 0;
        vh = 0;
        wobble = 0;
        carrying = true;
        banner = "BOA, PEDRO!";
        bannerTime = 3f;
        g.safeTime = 1f;
        g.pranks.pause();
        g.sounds.add(Game.S_HOORAY);
        g.fx.confetti(g.camX(), g.viewW, 24);
        g.speech.clear();
        g.speech.say(0, tagged >= TARGETS ?  Lines.get("skate.i_hit_everything")  :  Lines.get("skate.that_was_radical"), 1.4f);
        g.speech.say(1, Lines.get("skate.again"), 1.1f);
        if (g.trio()) g.speech.say(2, Lines.get("skate.can_i_have_a_turn"), 1.2f);
        g.reactCooldown = 3.5f;
    }

    // ------------------------------------------------------------------ what the child should do now

    /** 0 nothing, 1 tap to jump, 2 tap to grind, 3 tap to tag: shown with the hand at the start and when the child is idle. */
    int hint() {
        if (phase != Phase.RIDING || wobble > 0 || grind != null || (rideTime > 8f && idleTime < 2.2f)) return 0;
        float rx = rx();
        if (railNear(rx) != null) return 2;
        if (targetNear(rx) != null) return 3;
        for (Item it : items) {
            if (it.kind == OBSTACLE && !it.done && h <= 0 && it.x - rx > 14 && it.x - rx < 80) return 1;
        }
        return 0;
    }
}
