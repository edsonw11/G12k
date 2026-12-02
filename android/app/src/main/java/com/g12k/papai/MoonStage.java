package com.g12k.papai;

import com.g12k.papai.input.ControlPad;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * The Moon, fast and full of things: the family's rocket lands (3 s), then everybody runs on the Moon in astronaut suits
 * (side view, scrolling right) and something new happens every 3 to 4 seconds. The fun is LOW GRAVITY: one tap makes a
 * very high jump, and trampoline pads on the crater rims throw the family up for a super jump through a trail of stars.
 * Stars caught in the air make a combo and a short speed boost. The lunar rover and the moon truck come early and ride
 * long (craters are hopped at speed). A friendly alien races the family, a meteor shower (with a warning and shadows on
 * the ground) must be dodged by jumping, and a big crystal cave is full of shiny things. A flag is planted near the end,
 * then everybody counts "3, 2, 1!" and the rocket flies to the Earth (3 s). No game over: a child who does nothing walks by
 * himself, the rover and the flag start by themselves after a few seconds, and after some idle seconds hops help.
 */
final class MoonStage extends Stage {
    static final float LENGTH = 4100f;
    static final float ROCKET_X = 44f, ROCKET2_X = LENGTH;
    static final float ROVER_X = 230f, RACE_A = 1180f, RACE_B = 1540f, SHOWER_X = 1590f, TRUCK_X = 2000f;
    static final float CAVE_X = 3380f, CAVE_W = 270f, FLAG_X = 3840f;
    static final float WALK = 52f, BOOST_MULT = 1.45f, BOOST_T = 1.1f, RIDE_SPEED = 130f, TRUCK_SPEED = 150f;
    /** The moon truck jumps high over craters (about 38 px). */
    static final float TRUCK_HOP_V = 100f, TRUCK_G_UP = 130f, TRUCK_G_DOWN = 80f, TRUCK_T = 9f;
    /** Vehicles. */
    static final int ROVER = 0, TRUCK = 1;
    /** Low gravity: a high jump (about 65 px), a fast rise and a slower floating fall (about 2.6 s in the air). */
    static final float JUMP_V = 120f, G_UP = 110f, G_DOWN = 52f;
    /** The trampoline pads throw higher (about 89 px, 3 s in the air). */
    static final float SUPER_V = 140f;
    /** The rover hop over craters. */
    static final float RHOP_V = 75f, RHOP_G = 160f;
    static final float LAND_T = 3f, TOUCH_T = 2.2f, CLIMB_T = 1.8f, PIT = 11f, RIDE_T = 7.5f;
    static final float HELP_IDLE = 5f, ROVER_WAIT_T = 2.5f, FLAG_WAIT_T = 3.5f, PLANT_T = 1.8f;
    static final float BLINK = 1.2f, LIFT_T = 3f;
    static final float COUNT_IN = 0.4f, COUNT_STEP = 0.75f;
    static final float EARTH_JUMP = 0.6f;
    /** The meteor shower: a warning, then falling meteors with a shadow on the ground. */
    static final float WARN_T = 1.3f, SHOWER_T = 4.5f, STRIKE_FALL = 1f;
    static final int MAX_STRIKE_HITS = 3;
    /** Phases. */
    static final int LANDING = 0, WALKING = 1, ROVER_WAIT = 2, RIDING = 3, FLAG_WAIT = 4, PLANTING = 5, COUNT = 6, LIFTOFF = 7;
    /** Item kinds. */
    static final int ROCK = 0, CRYSTAL = 1, STAR = 2, BIG = 3;
    /** Race states. */
    static final int R_NONE = 0, R_RUN = 1, R_DONE = 2;
    /** Zones of the world (what the builder puts there). */
    private static final int Z_WALK = 0, Z_BLOCK = 1, Z_RIDE = 2, Z_RACE = 3, Z_SHOWER = 4, Z_CAVE = 5;

    static final class Crater {
        float x0, x1;
    }

    static final class Meteor {
        float x, hover, ph;
        boolean hit;
        float hitT;
    }

    static final class Item {
        float x, h;
        int kind, variant;
        boolean taken;
    }

    /** A trampoline pad on a crater rim: walking on it throws the family up. */
    static final class Pad {
        float x, squash;
    }

    /** A meteor falling during the shower: it lands at tx after STRIKE_FALL seconds. */
    static final class Strike {
        float tx, t;
        boolean done;
    }

    static final class Puff {
        float x, y, vx, vy, t, r;
    }

    static final class Spark {
        float x, y, vx, vy, t;
        int color;
    }

    static final class Pop {
        float x, y, t;
        String text;
        boolean sparkle;
    }

    final List<Crater> craters = new ArrayList<>();
    final List<Meteor> meteors = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    final List<Pad> pads = new ArrayList<>();
    final List<Strike> strikes = new ArrayList<>();
    final List<Puff> puffs = new ArrayList<>();
    final List<Spark> sparks = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    /** Where a jump should start to catch a trail of stars. */
    final List<Float> cues = new ArrayList<>();
    /** Boot prints: world x, flipped. */
    final List<float[]> prints = new ArrayList<>();

    int phase = LANDING;
    float phaseT;
    // the family (the boy's position; the companions follow a bit behind)
    float x = ROCKET_X + 8, h, vy, pit;
    boolean air;
    float blink, idle, footAcc;
    float climbT, climbFrom, climbTo;
    int jumps, craterHits, meteorHits, collected, landings;
    float maxHeight, lastAirTime, airTime;
    boolean facingRight = true;
    // speed boost, pads and the star combo
    float boost, padCool, comboT;
    int combo, bestCombo, superJumps, strikeHits;
    // the rover and the truck
    float roverX = ROVER_X;
    boolean roverUsed, truckUsed;
    /** The furthest point the boy has walked to: a stop is picked once this reaches it, even if the stick walked him back. */
    float reach;
    float truckX = TRUCK_X;
    int vehicle = ROVER;
    boolean saidTruck;
    float rideT, rideFrom, rh, rvy;
    boolean rAir;
    // the flag
    boolean flagUp, flagDone;
    int flagRewards;
    float flagHeight;
    // the racing alien
    int raceState = R_NONE;
    boolean raceWon;
    float alienX, alienSpeed, alienT;
    // the meteor shower: 0 not yet, 1 warning, 2 falling, 3 over
    int showerState;
    float showerT, strikeCd, beepT;
    // the crystal cave
    boolean caveIn, saidCave;
    float caveGlow;
    // the end
    float countT, liftT;
    int countNum = 3;
    boolean inRocket;
    // words and talk
    final ArrayDeque<String[]> wordQueue = new ArrayDeque<>();
    String wordEn = "", wordEs = "";
    float wordTime;
    boolean saidRocket, saidMoon, saidAstronaut, saidEarth, saidRock, saidStar, saidCrater, saidSpace, saidRover, saidFlag;
    boolean saidLanded, saidTouch, saidMeteor, saidShower, saidPad, saidRace;
    boolean touching;
    /** The joystick (walk left and right) and the JUMP button (hold to charge, release to jump). */
    final ControlPad pad;
    // the last frames of lift (lag of the companions): x offset and height of the boy
    final float[] histH = new float[24];
    int histI;

    MoonStage(Game game, long seed) {
        super(game, seed);
        pad = new ControlPad(viewW, game.safeL, game.safeR);
        build();
    }

    @Override
    String title() {
        return "NA LUA!";
    }

    @Override
    int music() {
        return 2;
    }

    @Override
    float progress() {
        if (finished()) return 1;
        float p;
        if (phase == LANDING) p = 0.02f * Math.min(1, time / LAND_T);
        else if (phase == COUNT) p = 0.93f;
        else if (phase == LIFTOFF) p = 0.93f + 0.06f * Math.min(1, liftT / LIFT_T);
        else p = 0.02f + 0.9f * Math.max(0, Math.min(1, x / ROCKET2_X));
        return Math.max(0, Math.min(0.995f, p));
    }

    /** 0..1 along the walk: more craters and meteors. */
    float difficulty() {
        return Math.max(0, Math.min(1, x / FLAG_X));
    }

    // the world

    private int zoneAt(float p) {
        if (p >= CAVE_X - 10 && p < CAVE_X + CAVE_W + 10) return Z_CAVE;
        if (Math.abs(p - ROVER_X) < 70 || Math.abs(p - TRUCK_X) < 70 || Math.abs(p - FLAG_X) < 70) return Z_BLOCK;
        if (p >= ROVER_X && p < RACE_A - 60 || p >= TRUCK_X && p < CAVE_X - 40) return Z_RIDE;
        if (p >= RACE_A - 30 && p < RACE_B + 20) return Z_RACE;
        if (p >= SHOWER_X - 10 && p < SHOWER_X + 340) return Z_SHOWER;
        return Z_WALK;
    }

    /** The height of a jump with start speed v after t seconds. */
    static float arcHeight(float v, float t) {
        float up = v / G_UP;
        if (t <= up) return v * t - 0.5f * G_UP * t * t;
        float peak = v * v / (2 * G_UP);
        float d = t - up;
        return Math.max(0, peak - 0.5f * G_DOWN * d * d);
    }

    /** A trail of n stars along the jump that starts at sx: catch them in the air for a combo. */
    private void trail(float sx, float v, int n, float gap) {
        for (int i = 1; i <= n; i++) {
            float dx = gap * i;
            float hh = arcHeight(v, dx / WALK);
            if (hh < 6) break;
            addStar(sx + dx, hh + 12);
        }
    }

    private void addPad(float px, int stars) {
        Pad p = new Pad();
        p.x = px;
        pads.add(p);
        trail(px, SUPER_V, stars, 15);
    }

    private void build() {
        // the first thing: a crater with a trampoline pad, so everybody learns to bounce
        addCrater(118, 30);
        addPad(100, 10);
        float px = 168;
        while (px < ROCKET2_X - 90) {
            float d = Math.min(1, px / FLAG_X);
            switch (zoneAt(px)) {
                case Z_BLOCK:
                case Z_CAVE:
                    px += 20;
                    break;
                case Z_RIDE: {
                    if (rnd.nextFloat() < 0.35f) {
                        // a low meteor in the road: the vehicle smashes it
                        Meteor m = new Meteor();
                        m.x = px + 4;
                        m.hover = 8 + rnd.nextInt(5);
                        m.ph = rnd.nextFloat() * 6;
                        meteors.add(m);
                        px += 200 + rnd.nextInt(60);
                        break;
                    }
                    float w = 30 + rnd.nextInt(10);
                    addCrater(px, w);
                    float mid = px + w / 2;
                    addStar(mid - 12, 34);
                    addStar(mid, 48 + rnd.nextInt(8));
                    addStar(mid + 12, 34);
                    px += w + 220 + rnd.nextInt(70);
                    break;
                }
                case Z_RACE:
                    if (rnd.nextBoolean()) addPad(px, 8);
                    else {
                        cues.add(px);
                        trail(px, JUMP_V, 8, 14);
                    }
                    px += 170 + rnd.nextInt(40);
                    break;
                case Z_SHOWER:
                    cues.add(px);
                    trail(px, JUMP_V, 8, 14);
                    px += 170;
                    break;
                default:
                    px = buildWalkSlot(px, d);
                    break;
            }
        }
        buildCave();
        // moon rocks and crystals on the ground, away from craters
        for (float gx = 90; gx < ROCKET2_X - 60; gx += 70 + rnd.nextInt(70)) {
            if (inCrater(gx, 14) || nearMeteor(gx, 14) || nearPad(gx, 12) || zoneAt(gx) == Z_CAVE) continue;
            Item it = new Item();
            it.x = gx;
            it.kind = rnd.nextInt(4) == 0 ? CRYSTAL : ROCK;
            it.variant = rnd.nextInt(6);
            items.add(it);
        }
    }

    /** One slot on the open Moon: a crater (maybe with a trampoline pad), a low meteor or a star trail. Returns the next x. */
    private float buildWalkSlot(float px, float d) {
        float r = rnd.nextFloat();
        if (r < 0.45f) {
            float w = 26 + 14 * d + rnd.nextInt(7);
            addCrater(px + 14, w);
            if (rnd.nextFloat() < 0.55f) {
                addPad(px, 10);
            } else {
                float mid = px + 14 + w / 2;
                addStar(mid - 12, 34);
                addStar(mid, 48 + rnd.nextInt(8));
                addStar(mid + 12, 34);
            }
            return px + 14 + w + 115 - 20 * d + rnd.nextInt(60);
        }
        if (r < 0.60f + 0.15f * d) {
            Meteor m = new Meteor();
            m.x = px + 4;
            m.hover = 8 + rnd.nextInt(7);
            m.ph = rnd.nextFloat() * 6;
            meteors.add(m);
            addStar(px + 4, 38 + rnd.nextInt(14));
            return px + 130 + rnd.nextInt(50);
        }
        cues.add(px);
        trail(px, JUMP_V, 8, 14);
        return px + 150 + rnd.nextInt(50);
    }

    private void buildCave() {
        for (float gx = CAVE_X + 20; gx < CAVE_X + CAVE_W - 60; gx += 30) {
            Item it = new Item();
            it.x = gx;
            it.kind = CRYSTAL;
            it.variant = rnd.nextInt(6);
            items.add(it);
        }
        cues.add(CAVE_X + 20);
        trail(CAVE_X + 20, JUMP_V, 8, 14);
        addPad(CAVE_X + 120, 9);
        Item big = new Item();
        big.x = CAVE_X + CAVE_W - 40;
        big.kind = BIG;
        items.add(big);
    }

    private void addCrater(float x0, float w) {
        Crater c = new Crater();
        c.x0 = x0;
        c.x1 = x0 + w;
        craters.add(c);
    }

    private void addStar(float sx, float sh) {
        Item it = new Item();
        it.x = sx;
        it.h = sh;
        it.kind = STAR;
        items.add(it);
    }

    boolean inCrater(float wx, float margin) {
        for (Crater c : craters) if (wx > c.x0 - margin && wx < c.x1 + margin) return true;
        return false;
    }

    private boolean nearMeteor(float wx, float margin) {
        for (Meteor m : meteors) if (Math.abs(wx - m.x) < margin + 6) return true;
        return false;
    }

    private boolean nearPad(float wx, float margin) {
        for (Pad p : pads) if (Math.abs(wx - p.x) < margin) return true;
        return false;
    }

    /** How far a meteor floats above the ground right now. */
    float meteorHeight(Meteor m) {
        return m.hover + (float) Math.sin(time * 2 + m.ph) * 2.5f;
    }

    /** Distance to the next crater edge or meteor ahead (-1 when none within range). */
    float hazardAhead(float range) {
        float best = -1;
        for (Crater c : craters) {
            float d = c.x0 - x;
            if (c.x1 > x + 2 && d <= range && (d >= -2) && (best < 0 || d < best)) best = Math.max(0, d);
        }
        for (Meteor m : meteors) {
            float d = m.x - 6 - x;
            if (!m.hit && d <= range && d >= -2 && (best < 0 || d < best)) best = Math.max(0, d);
        }
        return best;
    }

    /** Distance to the next hazard or the start of a star trail (-1 when none within range): where a jump is a good idea. */
    float cueAhead(float range) {
        float best = hazardAhead(range);
        for (float cx : cues) {
            float d = cx - x;
            if (d <= range && d >= -2 && (best < 0 || d < best)) best = Math.max(0, d);
        }
        return best;
    }

    Crater craterAt(float wx) {
        for (Crater c : craters) if (wx > c.x0 + 4 && wx < c.x1 - 4) return c;
        return null;
    }

    // the screen: the camera follows the family, and stays at the rocket at the end

    float camX() {
        float cam = x - viewW * 0.3f;
        return Math.max(0, Math.min(cam, ROCKET2_X + 60 - viewW));
    }

    /** Height of the member i (0 the boy, 1 the first companion, 2 Beatriz) above the ground: they follow a little late. */
    float lift(int who) {
        if (who == 0) return h - pit;
        int lag = who == 1 ? 7 : 14;
        return histH[(histI - lag + histH.length * 2) % histH.length];
    }

    // landing animation helpers for the view

    /** The first rocket: how far above its landing spot (0 when landed). */
    float rocket0Off() {
        if (phase != LANDING && time > TOUCH_T) return 0;
        float p = Math.min(1, time / TOUCH_T);
        return -(1 - p) * (1 - p) * 240f;
    }

    float rocket0Flame() {
        if (time >= TOUCH_T) return time < TOUCH_T + 0.25f ? 0.3f : 0;
        float p = time / TOUCH_T;
        return 1 - 0.6f * p;
    }

    float rocket0Door() {
        return Math.max(0, Math.min(1, (time - TOUCH_T - 0.3f) / 0.5f));
    }

    /** The second rocket (the way home): door open when the family is near. */
    float rocket2Door() {
        return Math.max(0, Math.min(1, (x - (ROCKET2_X - 90)) / 50f));
    }

    float rocket2OffY() {
        return phase == LIFTOFF ? -26f * liftT * liftT : 0;
    }

    float rocket2OffX() {
        return phase == LIFTOFF ? -20f * liftT * liftT : 0;
    }

    float rocket2Flame() {
        if (phase == COUNT) return countT > COUNT_IN + COUNT_STEP * 2.5f ? 0.35f : 0;
        if (phase == LIFTOFF) return Math.min(1, 0.6f + liftT);
        return 0;
    }

    /** 0..1: how red the screen edges blink during the meteor warning. */
    float warning() {
        return showerState == 1 ? 0.5f + 0.5f * (float) Math.sin(time * 14) : 0;
    }

    // input

    @Override
    void onDown(float tx, float ty) {
        touching = true;
        idle = 0;
        switch (phase) {
            case WALKING:
                if (!air && climbT <= 0) jump();
                break;
            case ROVER_WAIT:
                board();
                break;
            case RIDING:
                if (!rAir && rideT > 0.6f) {
                    rvy = vehicle == TRUCK ? TRUCK_HOP_V : RHOP_V;
                    rAir = true;
                    sound(Game.S_BOING);
                }
                break;
            case FLAG_WAIT:
                plant();
                break;
            default:
                break;
        }
    }

    @Override
    void onUp(float tx, float ty) {
        touching = false;
    }

    /** True while a stage phase takes the JUMP button (the button is drawn then). */
    boolean padShown() {
        return phase == WALKING || phase == ROVER_WAIT || phase == RIDING || phase == FLAG_WAIT;
    }

    @Override
    boolean fingerDown(int id, float x, float y) {
        ControlPad.Role role = pad.down(id, x, y, phase == WALKING, padShown());
        if (role == ControlPad.Role.NONE) return false;
        idle = 0;
        if (role == ControlPad.Role.BUTTON) {
            if (phase != WALKING) onDown(x, y); // board, hop or plant: one press is enough
            else if (!air && climbT <= 0) pad.charge.start();
        }
        return true;
    }

    @Override
    boolean fingerMove(int id, float x, float y) {
        return pad.move(id, x, y);
    }

    @Override
    boolean fingerUp(int id) {
        ControlPad.Role role = pad.up(id);
        if (role == ControlPad.Role.BUTTON) {
            float power = pad.charge.release();
            if (power > 0 && phase == WALKING && !air && climbT <= 0) jump(power);
        }
        return role != ControlPad.Role.NONE;
    }

    @Override
    void fingersCancel() {
        pad.reset();
    }

    /** How fast the boy walks for a stick push: 1 alone, up to BOOST_MULT to the right, backwards to the left. */
    static float walkFactor(float axisX) {
        return axisX >= 0 ? 1 + (BOOST_MULT - 1) * axisX : 1 + 1.75f * axisX;
    }

    void jump() {
        jump(1f);
    }

    void jump(float power) {
        vy = JUMP_V * power;
        air = true;
        airTime = 0;
        jumps++;
        sound(Game.S_JUMP);
        dust(x, 8, 8);
    }

    private void board() {
        if (phase != ROVER_WAIT) return;
        phase = RIDING;
        phaseT = 0;
        rideT = 0;
        rideFrom = x;
        rAir = false;
        rh = 0;
        rvy = 0;
        sound(Game.S_BOING);
        sound(Game.S_WHOOSH);
        talk(1, vehicle == TRUCK ?  Lines.get("stage.moon.come_on_pickup")  :  Lines.get("stage.moon.vrooom"));
        pop(vehicleStart(), 70, "VRUUM!", true);
        dust(vehicleStart(), 12, 20);
    }

    float vehicleStart() {
        return vehicle == TRUCK ? TRUCK_X : ROVER_X;
    }

    private void plant() {
        if (phase != FLAG_WAIT) return;
        phase = PLANTING;
        phaseT = 0;
        sound(Game.S_BOING);
    }

    // helpers

    void pop(float wx, float y, String text, boolean sparkle) {
        Pop p = new Pop();
        p.x = wx;
        p.y = y;
        p.text = text;
        p.sparkle = sparkle;
        pops.add(p);
    }

    /** Big dust clouds on the ground. */
    void dust(float wx, int count, float spread) {
        for (int i = 0; i < count; i++) {
            Puff p = new Puff();
            p.x = wx + (rnd.nextFloat() - 0.5f) * spread;
            p.y = 0;
            p.vx = (rnd.nextFloat() - 0.5f) * 56;
            p.vy = 8 + rnd.nextFloat() * 22;
            p.r = 2 + rnd.nextFloat() * 3.5f;
            puffs.add(p);
        }
    }

    private static final int[] SPARK_COLORS = {0xFFFFD23F, 0xFFFFFFFF, 0xFFFFE680, 0xFF7FE8FF};

    /** A burst of little sparks at the world x and the height above the ground. */
    void burst(float wx, float hy, int count) {
        for (int i = 0; i < count; i++) {
            Spark s = new Spark();
            double a = rnd.nextFloat() * Math.PI * 2;
            float v = 25 + rnd.nextFloat() * 45;
            s.x = wx;
            s.y = hy;
            s.vx = (float) Math.cos(a) * v;
            s.vy = (float) Math.sin(a) * v + 10;
            s.color = SPARK_COLORS[rnd.nextInt(SPARK_COLORS.length)];
            sparks.add(s);
        }
    }

    private void word(String en, String es) {
        wordQueue.add(new String[]{en, es});
    }

    private void pumpWords() {
        if (wordTime > 0 || wordQueue.isEmpty()) return;
        String[] w = wordQueue.poll();
        wordEn = w[0];
        wordEs = w[1];
        wordTime = 2.2f;
        say("en", wordEn);
        say("es", wordEs);
    }

    private void endCombo() {
        combo = 0;
    }

    private void collect(float baseH) {
        for (Item it : items) {
            if (it.taken) continue;
            float dx = Math.abs(x - it.x);
            boolean got;
            if (it.kind == STAR) got = dx < 10 && Math.abs(baseH + 14 - it.h) < 17;
            else if (it.kind == BIG) got = dx < 13 && baseH < 26;
            else got = dx < 8 && baseH < 14;
            if (!got) continue;
            it.taken = true;
            collected++;
            if (it.kind == BIG) {
                addCoins(3);
                sound(Game.S_HOORAY);
                pop(it.x, 70, "+3", true);
                burst(it.x, 14, 18);
                talk(1, Lines.get("stage.moon.a_giant_crystal"));
                continue;
            }
            addCoins(1);
            if (it.kind == STAR && baseH > 8) {
                combo++;
                bestCombo = Math.max(bestCombo, combo);
                comboT = 1.6f;
                boost = BOOST_T;
                burst(it.x, it.h, 8 + Math.min(10, combo));
                pop(it.x, 120 - Math.min(60, it.h), combo >= 2 ? "x" + combo : "+1", true);
                if (combo == 5 || combo == 8) {
                    addCoins(2);
                    sound(Game.S_UNLOCK);
                    pop(it.x, 60, "COMBO!", true);
                    talk(1, combo == 5 ?  Lines.get("stage.moon.what_a_streak")  :  Lines.get("stage.moon.super_combo"));
                }
            } else {
                burst(it.x, it.h + 4, 5);
                pop(it.x, 120 - Math.min(60, it.h), "+1", true);
            }
            if (it.kind == STAR && !saidStar) {
                saidStar = true;
                word("STAR", "ESTRELLA");
            } else if (it.kind != STAR && !saidRock) {
                saidRock = true;
                word("ROCK", "ROCA");
            }
        }
    }

    // rules

    @Override
    void tick(float dt) {
        idle += dt;
        phaseT += dt;
        if (blink > 0) blink -= dt;
        if (wordTime > 0) wordTime -= dt;
        if (comboT > 0) comboT -= dt;
        histH[histI] = h - pit;
        histI = (histI + 1) % histH.length;
        updateEffects(dt);
        pumpWords();
        switch (phase) {
            case LANDING:
                tickLanding(dt);
                break;
            case WALKING:
                tickWalking(dt);
                break;
            case ROVER_WAIT:
                tickRoverWait(dt);
                break;
            case RIDING:
                tickRiding(dt);
                break;
            case FLAG_WAIT:
                tickFlagWait(dt);
                break;
            case PLANTING:
                tickPlanting(dt);
                break;
            case COUNT:
                tickCount(dt);
                break;
            default:
                tickLiftoff(dt);
                break;
        }
    }

    private void updateEffects(float dt) {
        for (int i = puffs.size() - 1; i >= 0; i--) {
            Puff p = puffs.get(i);
            p.t += dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy -= 10 * dt;
            p.vx *= 0.97f;
            if (p.t > 1.1f) puffs.remove(i);
        }
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.t += dt;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy -= 70 * dt;
            if (s.t > 0.7f || s.y < -2) sparks.remove(i);
        }
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            p.y -= 16 * dt;
            if (p.t > 1.2f) pops.remove(i);
        }
        for (Meteor m : meteors) if (m.hit) m.hitT += dt;
        for (Pad p : pads) if (p.squash > 0) p.squash = Math.max(0, p.squash - dt * 2.5f);
        if (padCool > 0) padCool -= dt;
        // the strikes of the shower fall and land
        for (int i = strikes.size() - 1; i >= 0; i--) {
            Strike s = strikes.get(i);
            s.t += dt;
            if (!s.done && s.t >= STRIKE_FALL) impact(s);
            if (s.t > STRIKE_FALL + 0.5f) strikes.remove(i);
        }
        // the cave glows when the family is inside
        caveIn = x >= CAVE_X && x <= CAVE_X + CAVE_W;
        float target = x >= CAVE_X - 24 && x <= CAVE_X + CAVE_W + 24 ? 1 : 0;
        caveGlow += (target - caveGlow) * Math.min(1, dt * 5);
        // the racing alien runs to the finish line and waits there
        if (raceState != R_NONE) {
            alienT += dt;
            if (alienX < RACE_B + 30) alienX = Math.min(RACE_B + 30, alienX + alienSpeed * dt);
        }
    }

    private void tickLanding(float dt) {
        if (!saidRocket && time > 0.5f) {
            saidRocket = true;
            word("ROCKET", "COHETE");
            sound(Game.S_WHOOSH);
        }
        if (!saidTouch && time >= TOUCH_T) {
            saidTouch = true;
            sound(Game.S_BUMP);
            dust(ROCKET_X, 18, 50);
            dust(ROCKET_X - 10, 8, 26);
            burst(ROCKET_X, 6, 10);
        }
        if (time > TOUCH_T && time < TOUCH_T + 0.4f && rnd.nextFloat() < 0.6f) dust(ROCKET_X, 1, 36);
        if (time >= LAND_T) {
            phase = WALKING;
            phaseT = 0;
            idle = 0;
            sound(Game.S_UNLOCK);
            talk(0, Lines.get("stage.moon.we_are_on_the_moon"));
            if (game.companion == Game.C_TRIO) talk(2, Lines.get("stage.moon.how_pretty"));
            word("MOON", "LUNA");
        }
    }

    private void tickWalking(float dt) {
        reach = Math.max(reach, x);
        if (climbT > 0) {
            climbT -= dt;
            float p = 1 - Math.max(0, climbT) / CLIMB_T;
            x = climbFrom + (climbTo - climbFrom) * p;
            pit = PIT * (p < 0.12f ? p / 0.12f : 1 - (p - 0.12f) / 0.88f);
            if (climbT <= 0) {
                pit = 0;
                blink = 0.8f;
                sound(Game.S_BOING);
                dust(x, 8, 12);
            }
        } else {
            float speed = WALK;
            if (!air && boost > 0) {
                speed *= BOOST_MULT;
                boost -= dt;
                if (rnd.nextFloat() < 0.4f) dust(x - 6, 1, 4);
            }
            if (pad.stick.active()) {
                idle = 0;
                float f = walkFactor(pad.stick.axisX());
                speed *= f;
                facingRight = f >= 0;
            } else {
                facingRight = true;
            }
            x = Math.max(ROCKET_X + 8, x + speed * dt);
            pad.charge.tick(dt);
            if (air) {
                airTime += dt;
                h += vy * dt;
                vy -= (vy > 0 ? G_UP : G_DOWN) * dt;
                maxHeight = Math.max(maxHeight, h);
                if (h <= 0) land();
            } else if (idle > HELP_IDLE) {
                if (hazardAhead(24) >= 0 || strikeThreat()) jump();
            }
            checkPads();
            if (!air) {
                Crater c = craterAt(x);
                if (c != null) fallIn(c);
            }
            hitMeteors();
            collect(h);
            if (!air && climbT <= 0) {
                footAcc += Math.abs(speed) * dt;
                if (footAcc >= 16) {
                    footAcc = 0;
                    prints.add(new float[]{x, prints.size() % 2});
                }
            }
        }
        triggers();
        tickRace();
        tickShower(dt);
        reach = Math.max(reach, x);
        // the stops: the rover, the flag, the rocket (judged by the furthest point reached, so walking back never loses one)
        if (climbT <= 0 && !air) {
            if (!roverUsed && reach >= ROVER_X - 28) {
                vehicle = ROVER;
                phase = ROVER_WAIT;
                phaseT = 0;
                if (!saidRover) {
                    saidRover = true;
                    talk(0, Lines.get("stage.moon.a_moon_buggy_tap_it"));
                    sound(Game.S_BEEP);
                }
            } else if (roverUsed && !truckUsed && reach >= TRUCK_X - 28) {
                vehicle = TRUCK;
                phase = ROVER_WAIT;
                phaseT = 0;
                if (!saidTruck) {
                    saidTruck = true;
                    talk(0, Lines.get("stage.moon.look_a_moon_pickup_tap"));
                    word("MOON TRUCK", "CAMIONETA LUNAR");
                    sound(Game.S_BEEP);
                }
            } else if (!flagDone && reach >= FLAG_X - 18) {
                phase = FLAG_WAIT;
                phaseT = 0;
                talk(0, Lines.get("stage.moon.lets_plant_the_flag"));
                sound(Game.S_BEEP);
            } else if (flagDone && reach >= ROCKET2_X - 30) {
                phase = COUNT;
                phaseT = 0;
                countT = 0;
                countNum = 3;
                boost = 0;
                talk(0, Lines.get("stage.moon.back_to_the_rocket"));
                say("pt", "TRÊS, DOIS, UM!");
                say("en", "THREE, TWO, ONE!");
                say("es", "TRES, DOS, UNO!");
            }
        }
    }

    /** Walking on a trampoline pad throws the family up: a super jump. */
    private void checkPads() {
        if (padCool > 0 || climbT > 0 || (air && h > 30)) return;
        for (Pad p : pads) {
            if (Math.abs(x - p.x) >= 7) continue;
            p.squash = 1;
            padCool = 0.6f;
            vy = SUPER_V;
            h = Math.max(h, 0.5f);
            air = true;
            airTime = 0;
            superJumps++;
            sound(Game.S_BOING);
            sound(Game.S_JUMP);
            dust(p.x, 12, 14);
            burst(p.x, 4, 10);
            pop(p.x, 100, "BOING!", true);
            if (!saidPad) {
                saidPad = true;
                talk(1, Lines.get("stage.moon.wooow_so_high"));
            }
            return;
        }
    }

    private void land() {
        float fall = Math.abs(vy);
        h = 0;
        vy = 0;
        air = false;
        landings++;
        lastAirTime = airTime;
        endCombo();
        sound(Game.S_BOING);
        dust(x, 10 + Math.min(10, (int) (fall / 7)), 20);
    }

    private void fallIn(Crater c) {
        craterHits++;
        if (game.coins > 0) addCoins(-1);
        sound(Game.S_BUMP);
        pop(x, 90, "-1", false);
        talk(1, Lines.get("stage.moon.whoa_so_deep"));
        dust(x, 10, 18);
        climbFrom = x;
        climbTo = c.x1 + 4;
        climbT = CLIMB_T;
        pit = 0;
        boost = 0;
        endCombo();
    }

    private void hitMeteors() {
        if (blink > 0) return;
        for (Meteor m : meteors) {
            if (m.hit || Math.abs(x - m.x) > 8) continue;
            if (h < meteorHeight(m) + 6) {
                m.hit = true;
                meteorHits++;
                blink = BLINK;
                if (game.coins > 0) addCoins(-1);
                sound(Game.S_BUMP);
                pop(m.x, 90, "-1", false);
                talk(1, saidMeteor ?  Lines.get("stage.moon.whoa")  :  Lines.get("stage.moon.a_meteor"));
                saidMeteor = true;
                dust(m.x, 6, 10);
                burst(m.x, meteorHeight(m), 8);
                return;
            }
        }
    }

    private void triggers() {
        if (!saidAstronaut && x > ROCKET_X + 40) {
            saidAstronaut = true;
            word("ASTRONAUT", "ASTRONAUTA");
        }
        if (!saidEarth && x > 120) {
            saidEarth = true;
            talk(1, Lines.get("stage.moon.look_at_the_earth_far"));
            word("EARTH", "TIERRA");
        }
        if (!saidCrater && !craters.isEmpty() && craters.get(0).x0 - x < 110) {
            saidCrater = true;
            word("CRATER", "CRÁTER");
        }
        if (!saidCave && caveIn) {
            saidCave = true;
            sound(Game.S_UNLOCK);
            talk(0, Lines.get("stage.moon.a_crystal_cave"));
            word("CRYSTAL", "CRISTAL");
        }
    }

    // the race against the friendly alien

    private void tickRace() {
        if (raceState == R_NONE && x >= RACE_A - 30 && x < RACE_B) {
            raceState = R_RUN;
            alienX = x + 55;
            alienSpeed = 47 + rnd.nextInt(5);
            alienT = 0;
            sound(Game.S_BEEP);
            talk(0, Lines.get("stage.moon.an_alien_wants_to_race"));
            if (!saidRace) {
                saidRace = true;
                talk(1, Lines.get("stage.moon.lets_win"));
            }
        }
        if (raceState == R_RUN && x >= RACE_B) {
            raceState = R_DONE;
            raceWon = alienX < RACE_B;
            int prize = raceWon ? 3 : 1;
            addCoins(prize);
            sound(raceWon ? Game.S_HOORAY : Game.S_UNLOCK);
            pop(RACE_B, 80, "+" + prize, true);
            burst(RACE_B, 20, raceWon ? 20 : 8);
            talk(raceWon ? 1 : 0, raceWon ?  Lines.get("stage.moon.we_won")  :  Lines.get("stage.moon.so_close_the_alien_is"));
        }
        if (raceState == R_NONE && x >= RACE_B) raceState = R_DONE;
    }

    // the meteor shower

    private void tickShower(float dt) {
        if (showerState == 0 && x >= SHOWER_X - 10 && x < SHOWER_X + 60) {
            showerState = 1;
            showerT = 0;
            beepT = 0;
            if (!saidShower) {
                saidShower = true;
                talk(0, Lines.get("stage.moon.watch_out_meteor_shower"));
                word("METEOR", "METEORO");
            }
        } else if (showerState == 1) {
            showerT += dt;
            beepT -= dt;
            if (beepT <= 0) {
                beepT = 0.45f;
                sound(Game.S_BEEP);
            }
            if (showerT >= WARN_T) {
                showerState = 2;
                showerT = 0;
                strikeCd = 0;
                talk(1, Lines.get("stage.moon.jump_jump"));
            }
        } else if (showerState == 2) {
            showerT += dt;
            strikeCd -= dt;
            if (strikeCd <= 0) {
                strikeCd = 0.5f;
                spawnStrike();
            }
            if (showerT >= SHOWER_T) {
                showerState = 3;
                talk(0, Lines.get("stage.moon.phew_it_missed_us"));
            }
        }
    }

    private void spawnStrike() {
        float tx;
        if (rnd.nextBoolean()) tx = x + WALK * STRIKE_FALL + (rnd.nextFloat() - 0.5f) * 12;
        else tx = x + (rnd.nextFloat() * 1.6f - 0.2f) * 90;
        for (Strike o : strikes) if (!o.done && Math.abs(o.tx - tx) < 14) return;
        Strike s = new Strike();
        s.tx = tx;
        strikes.add(s);
        sound(Game.S_WHOOSH);
    }

    private void impact(Strike s) {
        s.done = true;
        sound(Game.S_CRASH);
        dust(s.tx, 14, 16);
        burst(s.tx, 4, 10);
        if (phase == WALKING && blink <= 0 && climbT <= 0 && strikeHits < MAX_STRIKE_HITS && Math.abs(x - s.tx) < 9 && h < 12) {
            strikeHits++;
            blink = BLINK;
            if (game.coins > 0) addCoins(-1);
            pop(s.tx, 90, "-1", false);
            talk(1, Lines.get("stage.moon.whoa"));
            endCombo();
        }
    }

    /** True when a meteor is about to land where the family will be (the idle help jumps). */
    boolean strikeThreat() {
        for (Strike s : strikes) {
            float left = STRIKE_FALL - s.t;
            if (s.done || left > 0.45f) continue;
            if (Math.abs(x + WALK * left - s.tx) < 14) return true;
        }
        return false;
    }

    private void tickRoverWait(float dt) {
        if (phaseT > ROVER_WAIT_T) board();
    }

    private void tickRiding(float dt) {
        rideT += dt;
        if (rideT < 0.5f) {
            float p = rideT / 0.5f;
            x = rideFrom + (vehicleStart() - rideFrom) * p;
            h = 22 * (float) Math.sin(Math.PI * p);
            return;
        }
        boolean truck = vehicle == TRUCK;
        x += (truck ? TRUCK_SPEED : RIDE_SPEED) * dt;
        if (truck) truckX = x;
        else roverX = x;
        if (rAir) {
            rh += rvy * dt;
            rvy -= (truck ? (rvy > 0 ? TRUCK_G_UP : TRUCK_G_DOWN) : RHOP_G) * dt;
            if (rh <= 0) {
                rh = 0;
                rvy = 0;
                rAir = false;
                dust(x, 10, 22);
                endCombo();
            }
        } else if (hazardAhead(30) >= 0 && hazardAheadIsCrater()) {
            rvy = truck ? TRUCK_HOP_V : RHOP_V;
            rAir = true;
            sound(Game.S_BOING);
        }
        h = rh;
        collect(rh);
        smashMeteors();
        if (rideT > 0.6f && rideT % 0.12f < dt) dust(x - 22, 3, 8);
        float limit = truck ? CAVE_X - 40 : RACE_A - 60;
        if (rideT >= (truck ? TRUCK_T : RIDE_T) || x >= limit) endRide();
    }

    /** The rover and the truck smash the low meteors on the road: they fly away and give a coin. */
    private void smashMeteors() {
        for (Meteor m : meteors) {
            if (m.hit || Math.abs(x - m.x) > 16 || rh > meteorHeight(m) + 10) continue;
            m.hit = true;
            addCoins(1);
            sound(Game.S_BREAK);
            pop(m.x, 80, "+1", true);
            burst(m.x, meteorHeight(m), 14);
            dust(m.x, 8, 12);
        }
    }

    private boolean hazardAheadIsCrater() {
        for (Crater c : craters) if (c.x1 > x + 2 && c.x0 - x <= 30 && c.x0 - x >= -2) return true;
        return false;
    }

    private void endRide() {
        phase = WALKING;
        phaseT = 0;
        if (vehicle == TRUCK) {
            truckUsed = true;
            truckX = x;
        } else {
            roverUsed = true;
            roverX = x;
        }
        x += 6;
        h = 0;
        rh = 0;
        rAir = false;
        idle = 0;
        endCombo();
        sound(Game.S_BOING);
        talk(0, vehicle == TRUCK ?  Lines.get("stage.moon.what_a_cool_pickup")  :  Lines.get("stage.moon.what_a_ride"));
        dust(x, 12, 16);
    }

    private void tickFlagWait(float dt) {
        if (phaseT > FLAG_WAIT_T) plant();
    }

    private void tickPlanting(float dt) {
        flagHeight = Math.min(1, Math.max(0, (phaseT - 0.3f) / 0.8f));
        if (phaseT > 1.1f && !flagUp) {
            flagUp = true;
            flagRewards++;
            addCoins(3);
            sound(Game.S_HOORAY);
            pop(FLAG_X, 70, "+3", true);
            burst(FLAG_X, 40, 22);
            talk(1, Lines.get("stage.moon.the_moon_is_ours"));
        }
        if (phaseT >= PLANT_T) {
            flagDone = true;
            phase = WALKING;
            phaseT = 0;
            idle = 0;
        }
    }

    private void tickCount(float dt) {
        countT += dt;
        if (countT < COUNT_IN) {
            x = x + (ROCKET2_X - x) * Math.min(1, dt * 8);
            return;
        }
        inRocket = true;
        int n = 3 - (int) ((countT - COUNT_IN) / COUNT_STEP);
        if (n != countNum && n >= 1) {
            countNum = n;
            sound(Game.S_BEEP);
        }
        if (countT >= COUNT_IN + 3 * COUNT_STEP) {
            phase = LIFTOFF;
            phaseT = 0;
            liftT = 0;
            sound(Game.S_GO);
            sound(Game.S_WHOOSH);
            talk(0, Lines.get("stage.moon.see_you_next_time_moon"));
        }
    }

    private void tickLiftoff(float dt) {
        liftT += dt;
        if (!saidSpace && liftT > 0.4f) {
            saidSpace = true;
            word("SPACE", "ESPACIO");
        }
        if (liftT > 1.2f && liftT - dt <= 1.2f) sound(Game.S_WHOOSH);
        if (liftT >= LIFT_T) finish();
    }

    /** Which frame the walking astronauts show (0 stand, 1, 2). */
    int walkFrame() {
        if (phase != WALKING || air || climbT > 0) return 0;
        return 1 + ((int) (time * (boost > 0 ? 12 : 8))) % 2;
    }

    boolean showHint() {
        if (phase == ROVER_WAIT || phase == FLAG_WAIT) return true;
        if (phase != WALKING || air || climbT > 0) return false;
        float d = cueAhead(80);
        return d >= 0 && (jumps == 0 || idle > 4);
    }
}
