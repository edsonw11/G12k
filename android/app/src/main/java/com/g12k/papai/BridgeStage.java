package com.g12k.papai;

import com.g12k.papai.platform.Checkpoint;
import com.g12k.papai.platform.GapRules;
import com.g12k.papai.platform.JumpArc;
import com.g12k.papai.platform.PlankMotion;

import java.util.ArrayList;
import java.util.List;

/**
 * The old rope bridge: the boy and his companion cross a long wooden bridge over a river near the beach (side view).
 * Walking is automatic, slowly to the right. Some planks are missing (gaps) and some are cracked: a cracked plank shakes
 * when the boy comes close and falls into the water when stepped on. One tap jumps. Missing the jump is no game over:
 * he falls in the water (TCHIBUM), loses 1 or 2 coins and a fish or a turtle carries him up to the bridge again, a bit
 * further ahead. Coins hang in the air above the hazards (only a jumping boy reaches them), fish leap from the river
 * through a coin, seagulls fly by and drop feathers (a bonus), crabs wave from the posts. The companion always jumps fine.
 * Some planks move: a moving plank tilts down on a timer, so the landing must be timed. Holding the button longer makes a higher
 * and longer jump (wide gaps need it). The plank in the middle is a checkpoint: after it, a fall brings him back there.
 * It gets harder: more hazards, wider gaps, more sway. At the end the bridge reaches a beach with palm trees.
 */
final class BridgeStage extends Stage {
    static final float PLANK = 8f;
    static final int PLANKS = 200;
    static final float LENGTH = PLANKS * PLANK;
    static final float GOAL = LENGTH + 36;
    static final float WALK = 21f, AIR_SPEED = 56f, JUMP_V = JumpArc.TAKEOFF_V, GRAVITY = JumpArc.GRAVITY;
    static final float WATER_DROP = 46f, SHAKE_RANGE = 52f;
    static final float BLINK = 1.3f, IDLE_HINT = 4f;
    /** The screen height of the water line, and how often the river life shows up (seconds between two). */
    static final float WATER_Y = 140f, FISH_EVERY = 2.2f, GULL_EVERY = 4.5f;
    /** Plank states. */
    static final int SOLID = 0, GAP = 1, CRACKED = 2, FELL = 3, MOVER = 4;
    /** The checkpoint plank in the middle of the bridge. */
    static final int CHECKPOINT_PLANK = PLANKS / 2;
    /** Boy states. */
    static final int WALKING = 0, FALLING = 1, SWIMMING = 2, RIDING = 3;
    /** Rescue animals. */
    static final int FISH_RIDE = 0, TURTLE_RIDE = 1;

    static final class Coin {
        float x, h;
        boolean taken, ring;
    }

    static final class Fish {
        float x0, t, dir, vx, vy;
        boolean done, tapped;
    }

    static final class Gull {
        float x, y, speed, drop;
        boolean dropped, tapped;
    }

    static final class Feather {
        float x, h, t;
        boolean taken;
    }

    static final class Pop {
        float x, y, t;
        String text;
        boolean sparkle;
    }

    final int[] plank = new int[PLANKS];
    final float[] fall = new float[PLANKS];
    final List<Coin> coins = new ArrayList<>();
    final List<Fish> fishes = new ArrayList<>();
    final List<Gull> gulls = new ArrayList<>();
    final List<Feather> feathers = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    /** Plank indexes where a post stands (with a crab on some). */
    final List<Integer> posts = new ArrayList<>();
    final List<Boolean> crabs = new ArrayList<>();

    // the boy
    float x = 14, h, vy;
    boolean air;
    final JumpArc arc = new JumpArc();
    final Checkpoint checkpoint = new Checkpoint(CHECKPOINT_PLANK * PLANK + PLANK / 2f);
    final long moveSeed;
    int state = WALKING;
    float blink, stateTime, fallX, targetX, rideDur;
    int rescueKind;
    int falls, jumps, caught;
    float jumpBuffer;
    boolean spawnOn = true;

    // the companion
    float compX = -6;

    // input and flow
    boolean touching;
    final BridgeTaps taps = new BridgeTaps();
    float idle, spawnFish = 1.5f, spawnGull = 3f, wordTime;
    String wordEn = "", wordEs = "";
    boolean saidBridge, saidWater, saidCrab, saidFish, saidTurtle, saidBird, saidStart, nearEnd;

    BridgeStage(Game game, long seed) {
        super(game, seed);
        moveSeed = seed;
        build();
    }

    @Override
    String title() {
        return "A PONTE!";
    }

    @Override
    int music() {
        return 0;
    }

    @Override
    float progress() {
        return Math.max(0, Math.min(1, x / GOAL));
    }

    /** 0..1 along the bridge: more hazards, wider gaps, more sway. */
    float difficulty() {
        return Math.max(0, Math.min(1, x / LENGTH));
    }

    // the bridge

    private void build() {
        int i = 22;
        while (i < PLANKS - 14) {
            if (i > CHECKPOINT_PLANK - 10 && i < CHECKPOINT_PLANK + 5) i = CHECKPOINT_PLANK + 5; // solid ground around the checkpoint
            float d = (float) i / PLANKS;
            int maxGap = d < 0.25f ? 1 : d < 0.55f ? 2 : d < 0.75f ? 3 : 4;
            int hazard = rnd.nextFloat() < 0.35f + 0.3f * d ? GAP : (d > 0.12f && rnd.nextInt(3) == 0 ? MOVER : CRACKED);
            int width = hazard == GAP ? 1 + rnd.nextInt(maxGap) : hazard == MOVER ? 2
                    : 1 + (d > 0.4f && rnd.nextInt(3) == 0 ? 1 : 0);
            int start = i;
            for (int k = 0; k < width; k++) plank[i + k] = hazard;
            float c = hazard == GAP ? width * PLANK : width * PLANK + 6;
            int air = Math.max(1, Math.round(c / 12));
            addCoins(start, width, air);
            i += width + 6 + rnd.nextInt(5) + Math.round(5 * (1 - d));
        }
        for (int p = 10; p < PLANKS - 6; p += 11 + rnd.nextInt(5)) {
            posts.add(p);
            crabs.add(rnd.nextInt(3) != 0);
        }
    }

    private void addCoins(int start, int width, int count) {
        float mid = (start + width / 2f) * PLANK + PLANK / 2f - 4;
        for (int k = 0; k < count; k++) {
            Coin c = new Coin();
            float t = count == 1 ? 0 : (k / (float) (count - 1) - 0.5f);
            c.x = mid + t * 12 * (count - 1) * 0.8f;
            c.h = 30 - Math.abs(t) * 6;
            coins.add(c);
        }
    }

    int plankAt(float wx) {
        return (int) Math.floor(wx / PLANK);
    }

    /** True when the plank at this index holds a person (solid, or the start and the beach). */
    boolean standable(int i) {
        if (i >= 0 && i < PLANKS && plank[i] == MOVER) return PlankMotion.holds(i, time, moveSeed);
        return i < 0 || i >= PLANKS || plank[i] == SOLID;
    }

    boolean hazard(int i) {
        return i >= 0 && i < PLANKS && plank[i] != SOLID;
    }

    /** Index of the next hazard plank at or after world x, or -1. */
    int nextHazard(float wx) {
        for (int i = Math.max(0, plankAt(wx)); i < PLANKS; i++) if (plank[i] == GAP || plank[i] == CRACKED) return i;
        return -1;
    }

    /** How much the deck sways up and down at world x. */
    float sway(float wx) {
        float amp = 0.4f + 2.6f * difficulty();
        return amp * (float) Math.sin(wx * 0.03f + time * 1.6f);
    }

    /** Height of the companion over the deck: it hops over every gap and cracked plank. */
    float compLift() {
        return compLift(compX);
    }

    /** Same for a companion standing at world x cx. */
    float compLift(float cx) {
        int a = plankAt(cx - 10), b = plankAt(cx + 10);
        float best = 0;
        for (int i = a; i <= b; i++) {
            if (!hazard(i)) continue;
            float d = Math.abs(cx - (i * PLANK + PLANK / 2f));
            best = Math.max(best, 13 * Math.max(0, 1 - d / 15f));
        }
        return Math.min(13, best * 1.6f);
    }

    boolean showHint() {
        return state == WALKING && !air && (time < 8 || idle > IDLE_HINT) && nextHazard(x) >= 0
                && nextHazard(x) * PLANK - x < 90;
    }

    // input

    @Override
    void onDown(float tx, float ty) {
        touching = true;
        idle = 0;
        int hit = taps.tap(fishes, gulls, tx + cam(), ty);
        if (hit != BridgeTaps.NONE) {
            collectCritter(hit);
            // a hazard just ahead still gets its jump, so tapping a fish never makes the boy miss
            float hz = nextHazard(x) * PLANK - x;
            if (nextHazard(x) >= 0 && hz < 48 && hz > -PLANK) jump();
            return;
        }
        jump();
    }

    /** The camera: world x at the left edge of the screen (the boy stands at 36 percent of the width). */
    float cam() {
        return Math.round(x - viewW * 0.36f);
    }

    private void collectCritter(int kind) {
        addCoins(1);
        caught++;
        pop(taps.hitX, taps.hitY - 6, "+1", true);
        if (kind == BridgeTaps.FISH) {
            sound(Game.S_BOING);
            if (!saidFish) {
                saidFish = true;
                word("FISH", "PEZ", true);
            }
        } else {
            sound(Game.S_TWEET);
            for (Gull g : gulls) {
                if (g.tapped && !g.dropped) { // the happy gull drops a feather for the boy at once
                    g.dropped = true;
                    Feather f = new Feather();
                    f.x = g.x;
                    f.h = 140 - g.y;
                    feathers.add(f);
                }
            }
            if (!saidBird) {
                saidBird = true;
                word("BIRD", "PÁJARO", true);
            }
        }
    }

    @Override
    void onUp(float tx, float ty) {
        touching = false;
    }

    void jump() {
        if (state != WALKING) return;
        if (air) {
            jumpBuffer = 0.15f;
            return;
        }
        air = true;
        arc.start();
        vy = arc.velocity();
        jumps++;
        sound(Game.S_JUMP);
    }

    // rules

    @Override
    void tick(float dt) {
        if (!touching) idle += dt;
        if (blink > 0) blink -= dt;
        if (jumpBuffer > 0) jumpBuffer -= dt;
        if (wordTime > 0) wordTime -= dt;
        stateTime += dt;
        if (!saidStart && time > 0.6f) {
            saidStart = true;
            talk(0, Lines.get("stage.bridge.lets_cross"));
            word("BRIDGE", "PUENTE", true);
        }
        switch (state) {
            case WALKING:
                walk(dt);
                break;
            case FALLING:
                vy -= GRAVITY * dt;
                h += vy * dt;
                if (h <= -WATER_DROP) {
                    h = -WATER_DROP;
                    splash();
                }
                break;
            case SWIMMING:
                if (stateTime > 0.7f) startRide();
                break;
            default:
                ride();
        }
        for (int i = 0; i < PLANKS; i++) if (plank[i] == FELL) fall[i] += dt;
        if (state == WALKING && !air) checkpoint.update(x);
        companion(dt);
        if (spawnOn) {
            nature(dt);
        }
        events();
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            p.y -= 14 * dt;
            if (p.t > 1.1f) pops.remove(i);
        }
        collect();
        if (x >= GOAL) {
            talk(0, Lines.get("stage.bridge.we_arrived_at_the_beach"));
            finish();
        }
    }

    private void walk(float dt) {
        x += (air ? AIR_SPEED : WALK) * dt;
        if (air) {
            boolean landed = arc.step(dt, touching);
            h = arc.height();
            vy = arc.velocity();
            if (landed) {
                air = false;
                land();
                if (state == WALKING && jumpBuffer > 0) {
                    jumpBuffer = 0;
                    jump();
                }
            }
        } else if (!standable(plankAt(x))) {
            tumble(plankAt(x));
        }
    }

    private void land() {
        if (!GapRules.lands(x, PLANK, this::standable)) tumble(plankAt(x));
    }

    /** The boy steps on a missing or cracked plank: the plank drops and he goes with it. */
    private void tumble(int i) {
        if (i >= 0 && i < PLANKS && plank[i] == CRACKED) {
            plank[i] = FELL;
            fall[i] = 0;
            sound(Game.S_BREAK);
        }
        state = FALLING;
        stateTime = 0;
        vy = air ? 0 : 30;
        air = false;
        fallX = x;
        falls++;
    }

    private void splash() {
        state = SWIMMING;
        stateTime = 0;
        int cost = 1 + rnd.nextInt(2);
        addCoins(-cost);
        sound(Game.S_WHOOSH);
        talk(1, Lines.get("stage.bridge.splash"));
        pop(x, 140, "TCHIBUM!", true);
        if (!saidWater) {
            saidWater = true;
            word("WATER", "AGUA", true);
        }
    }

    private void startRide() {
        state = RIDING;
        stateTime = 0;
        int i = Math.max(0, plankAt(fallX));
        while (i < PLANKS - 1 && !(standable(i) && standable(i + 1) && plank[i] == SOLID && plank[i + 1] == SOLID)) i++;
        targetX = checkpoint.respawn(fallX, i * PLANK + PLANK);
        rescueKind = rnd.nextBoolean() ? FISH_RIDE : TURTLE_RIDE;
        rideDur = Math.min(3.5f, 1.4f + Math.abs(targetX - fallX) / 120f);
        sound(Game.S_BOING);
        if (rescueKind == FISH_RIDE) {
            talk(0, Lines.get("stage.bridge.a_friendly_fish"));
            if (!saidFish) {
                saidFish = true;
                word("FISH", "PEZ", true);
            }
        } else {
            talk(0, Lines.get("stage.bridge.a_turtle"));
            if (!saidTurtle) {
                saidTurtle = true;
                word("TURTLE", "TORTUGA", true);
            }
        }
    }

    private void ride() {
        float t = Math.min(1, stateTime / rideDur);
        x = fallX + (targetX - fallX) * t;
        float lift = 0.4f;
        if (t < lift) {
            h = -WATER_DROP;
        } else {
            float u = (t - lift) / (1 - lift);
            h = -WATER_DROP * (1 - u) + (float) Math.sin(u * Math.PI) * 14;
        }
        if (t >= 1) {
            h = 0;
            state = WALKING;
            air = false;
            vy = 0;
            blink = BLINK;
            sound(Game.S_BOING);
            talk(1, Lines.get("stage.bridge.yay_again"));
        }
    }

    /** True while a cracked plank is close enough to the boy to tremble. */
    boolean shaking(int i) {
        return i >= 0 && i < PLANKS && plank[i] == CRACKED && state == WALKING && i * PLANK - x < SHAKE_RANGE && i * PLANK - x > -PLANK;
    }

    private void companion(float dt) {
        float goal = x - 17;
        float speed = state == WALKING ? 70 : 90;
        if (compX < goal) compX = Math.min(goal, compX + speed * dt);
        else compX = Math.max(goal, compX - speed * dt);
    }

    private void nature(float dt) {
        spawnFish -= dt;
        if (spawnFish <= 0 && x < LENGTH - 60) {
            spawnFish = FISH_EVERY + rnd.nextFloat() * 1.6f;
            Fish f = new Fish();
            f.x0 = x + 70 + rnd.nextFloat() * 70;
            f.dir = rnd.nextBoolean() ? 1 : -1;
            f.vx = 22 * f.dir;
            f.vy = 160;
            fishes.add(f);
        }
        spawnGull -= dt;
        if (spawnGull <= 0 && x < LENGTH - 60) {
            spawnGull = GULL_EVERY + rnd.nextFloat() * 3f;
            Gull g = new Gull();
            g.x = x + viewW;
            g.y = 22 + rnd.nextFloat() * 20;
            g.speed = 38 + rnd.nextFloat() * 14;
            g.drop = 1.2f + rnd.nextFloat() * 1.2f;
            gulls.add(g);
            sound(Game.S_TWEET);
        }
        for (int i = fishes.size() - 1; i >= 0; i--) {
            Fish f = fishes.get(i);
            float t0 = f.t;
            f.t += dt;
            // apex of the leap: drop a coin that hangs in the air for the boy
            float apex = f.vy / (GRAVITY * 0.45f);
            if (t0 < apex && f.t >= apex) {
                Coin c = new Coin();
                c.x = f.x0 + f.vx * apex;
                c.h = 30;
                c.ring = true;
                coins.add(c);
                sound(Game.S_BOING);
            }
            if (f.t > apex * 2 + 0.1f) fishes.remove(i);
        }
        for (int i = gulls.size() - 1; i >= 0; i--) {
            Gull g = gulls.get(i);
            g.x -= g.speed * dt;
            g.drop -= dt;
            if (!g.dropped && g.drop <= 0 && g.x - x < viewW * 0.55f && g.x - x > 20) {
                g.dropped = true;
                Feather f = new Feather();
                f.x = g.x;
                f.h = 140 - g.y;
                feathers.add(f);
                if (!saidBird) {
                    saidBird = true;
                    word("BIRD", "PÁJARO", true);
                }
            }
            if (g.x < x - viewW) gulls.remove(i);
        }
        for (int i = feathers.size() - 1; i >= 0; i--) {
            Feather f = feathers.get(i);
            f.t += dt;
            f.h -= 24 * dt;
            if (f.taken || f.h < 8) feathers.remove(i);
        }
    }

    /** Height of a fish above the water at time t of its leap. */
    static float fishHeight(Fish f) {
        float g = GRAVITY * 0.45f;
        return f.vy * f.t - 0.5f * g * f.t * f.t;
    }

    private void events() {
        if (!saidCrab) {
            for (int k = 0; k < posts.size(); k++) {
                if (crabs.get(k) && Math.abs(posts.get(k) * PLANK - x) < 40 && x > 40) {
                    saidCrab = true;
                    word("CRAB", "CANGREJO", true);
                    break;
                }
            }
        }
        if (!nearEnd && x > LENGTH - 80) {
            nearEnd = true;
            talk(1, Lines.get("stage.bridge.the_beach"));
        }
    }

    private void collect() {
        if (state != WALKING) return;
        float cy = h + 12;
        for (Coin c : coins) {
            if (c.taken) continue;
            if (Math.abs(c.x - x) < 9 && Math.abs(c.h - cy) < 10) {
                c.taken = true;
                caught++;
                addCoins(1);
                pop(c.x, 120 - c.h, "+1", false);
            }
        }
        for (Feather f : feathers) {
            if (f.taken) continue;
            if (Math.abs(f.x - x) < 10 && Math.abs(f.h - cy) < 12) {
                f.taken = true;
                caught++;
                addCoins(2);
                sound(Game.S_TWEET);
                pop(f.x, 120 - f.h, "+2", true);
            }
        }
    }

    void pop(float wx, float y, String text, boolean sparkle) {
        Pop p = new Pop();
        p.x = wx;
        p.y = y;
        p.text = text;
        p.sparkle = sparkle;
        pops.add(p);
    }

    /** Shows the English word big and the Spanish word smaller, and says both aloud. */
    void word(String en, String es, boolean speak) {
        wordEn = en;
        wordEs = es;
        wordTime = 2.6f;
        if (speak) {
            say("en", en);
            say("es", es);
        }
    }
}
