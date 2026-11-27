package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The vehicle part of the journey, in retro pseudo 3D: a list of short segments, each one bends (curve) and climbs (y)
 * a little. Tap left or right to change lane. Three courses use the same engine:
 * TRUCK: the city road with a red light; with enough tickets it stops at the airport, otherwise it goes to school.
 * PLANE: take off, fly over a river dodging mountains, birds and balloons, then land on the runway.
 * JEEP: a dirt road with sharp curves, steep hills, rocks and jumps, to the school.
 * No Android classes here.
 */
final class Drive {
    static final int TRUCK = 0, PLANE = 1, JEEP = 2, FUSCA = 3;
    // how a course ends
    static final int R_NONE = 0, R_SCHOOL = 1, R_AIRPORT = 2, R_LANDED = 3, R_CAUGHT = 4;
    // the police: hit things too often in the city and a police car comes after you
    static final int HITS_FOR_POLICE = 3;
    static final float POLICE_WINDOW = 14f;
    static final int P_NONE = 0, P_CHASE = 1, P_STOPPED = 2;

    static final float SEG = 200f;
    static final float ROAD_W = 1200f;
    static final float CAM_H = 1000f;
    static final float CAM_DEPTH = 0.84f;
    static final float PLAYER_Z = CAM_H * CAM_DEPTH;
    static final int DRAW = 110;
    static final float MAX_SPEED = 5200f;
    static final float BOOST_SPEED = 7600f;
    static final float ACCEL = 2600f;
    static final float[] LANES = {-0.62f, 0f, 0.62f};
    static final float PICK = 0.34f; // how close (in road widths) catches a coin, a fruit or a ticket: generous
    static final float HIT = 0.26f;  // how close bumps into an obstacle: forgiving
    static final float CRUISE = 1000f; // plane altitude
    static final float PLANE_CAM = 500f; // the camera flies this much above the plane

    // item kinds: things in the lanes, then scenery beside the road
    static final int I_COIN = 0, I_FRUIT = 1, I_CONE = 2, I_RAMP = 3, I_BOOST = 4, I_TICKET = 5, I_ROCK = 6,
            I_MOUNTAIN = 7, I_BIRD = 8, I_BALLOON = 9,
            I_TREE = 10, I_HOUSE = 11, I_BUILDING = 12, I_LAMP = 13, I_LIGHT = 14, I_SCHOOL = 15, I_AIRPORT = 16,
            I_CLOUD = 17, I_PEAK = 18, I_BUSH = 19, I_SIGN = 20;

    static final class Item {
        int kind, variant;
        float offset, height, base, phase;
        boolean gone;
    }

    static final class Seg {
        int index;
        float curve, y1, y2;
        final List<Item> items = new ArrayList<>();
        // filled by the renderer every frame
        float scale, sx, sy, sw, clip;
        boolean visible;
    }

    static final class Traffic {
        float z, offset, speed;
        int color;
        boolean hit;
    }

    static final class Fx { // screen space effects (sparkles, flying cones, feathers)
        int kind;
        float x, y, vx, vy, life;
    }

    final Game game;
    final int kind;
    final float maxSpeed, boostSpeed;
    final List<Seg> segs = new ArrayList<>();
    final List<Traffic> traffic = new ArrayList<>();
    final List<Fx> fx = new ArrayList<>();
    final List<Item> birds = new ArrayList<>();
    final Random rnd;
    int lightSeg = -1000, airportSeg = -1000, stopSeg, schoolSeg, runwayEnd = -1, landSeg = -1;

    float z, speed, playerX = 0, jumpY, jumpVy, spinTime, boostTime, time, skyOffset, hintTime = 3.5f;
    float altitude; // plane only
    int lane = 1;
    boolean lightGreen, finished, waiting, airportAnnounced;
    int result = R_NONE;
    float stoppedTime;
    int police = P_NONE;
    float policeGap, policeTime;
    int escapes;
    private final List<Float> hitTimes = new ArrayList<>();
    private int lastSeg = -1;
    int coinsHere, fruitsHere, ticketsHere, hits;
    String banner;
    float bannerTime;

    Drive(Game game) {
        this(game, TRUCK);
    }

    Drive(Game game, int kind) {
        this.game = game;
        this.kind = kind;
        this.rnd = new Random(game.tripSeed + kind * 7);
        if (kind == PLANE) {
            maxSpeed = 6000;
            boostSpeed = 6000;
            buildPlane();
            lightGreen = true;
            banner("DECOLAR!");
        } else if (kind == JEEP) {
            maxSpeed = 4800;
            boostSpeed = 7000;
            buildJeep();
            lightGreen = true;
            banner("JIPE!");
        } else if (kind == FUSCA) { // the little green car: a bit slower, same city road
            maxSpeed = MAX_SPEED * 0.9f;
            boostSpeed = BOOST_SPEED * 0.9f;
            buildTruck();
            banner("FUSQUINHA!");
        } else {
            maxSpeed = MAX_SPEED;
            boostSpeed = BOOST_SPEED;
            buildTruck();
        }
    }

    float trackLength() {
        return segs.size() * SEG;
    }

    /** 0..1 along this course, to the school (or the landing). */
    float progress() {
        return Math.min(1f, (z + PLAYER_Z) / (stopSeg * SEG));
    }

    /** A car on the city road (pickup or the little green car): red light, airport, police. */
    boolean cityCar() {
        return kind == TRUCK || kind == FUSCA;
    }

    /** Is the player heading for the airport (enough tickets)? */
    boolean toAirport() {
        return cityCar() && game.tickets >= Game.TICKETS_FOR_PLANE && z + PLAYER_Z < airportSeg * SEG + SEG;
    }

    boolean isRunway(int idx) {
        return kind == PLANE && (idx < runwayEnd || idx >= landSeg);
    }

    /** How high the camera is above the ground under the player. */
    float camHeight() {
        return kind == PLANE ? altitude + PLANE_CAM : CAM_H;
    }

    private void banner(String s) {
        banner = s;
        bannerTime = 1.6f;
    }

    // ------------------------------------------------------------------ building the courses

    private void buildTruck() {
        addRoad(20, 30, 20, 0, 0);
        addRoad(40, 60, 40, 2.5f, 20);
        addRoad(30, 40, 30, 0, -20);
        addRoad(40, 50, 40, -4, 0);
        addRoad(25, 25, 25, 0, 30);
        addRoad(25, 25, 25, 0, -30);
        int lightStart = segs.size();
        addRoad(30, 60, 30, 0, 0);
        lightSeg = lightStart + 60;
        addRoad(40, 40, 40, 4, 10);
        int flat = segs.size();
        addRoad(20, 70, 20, 0, 0); // the airport is on this straight
        airportSeg = flat + 55;
        for (int i = 0; i < 3; i++) {
            addRoad(15, 15, 15, 0, 25);
            addRoad(15, 15, 15, 0, -25);
        }
        addRoad(40, 50, 40, -3, 0);
        addRoad(30, 40, 30, 2, -20);
        addRoad(40, 90, 10, 0, 0);
        schoolSeg = segs.size() - 6;
        stopSeg = schoolSeg - 28;
        placeTruckItems();
        placeTraffic(80, 220, Math.round(4 * game.chapter.difficulty));
    }

    private void buildPlane() {
        addRoad(10, 70, 10, 0, 0); // the runway
        runwayEnd = 75;
        addRoad(40, 60, 40, 3, 0);
        addRoad(40, 40, 40, -3.5f, 30);
        addRoad(30, 50, 30, 2, -30);
        addRoad(40, 60, 40, -2.5f, 0);
        addRoad(40, 40, 40, 4, 20);
        addRoad(40, 60, 40, -2, -20);
        addRoad(30, 40, 30, 3, 0);
        addRoad(20, 160, 10, 0, 0); // the landing runway
        int n = segs.size();
        stopSeg = n - 30;
        landSeg = stopSeg - 110;
        placePlaneItems();
    }

    private void buildJeep() {
        addRoad(15, 25, 15, 0, 0);
        addRoad(30, 30, 30, -5, 30);
        addRoad(25, 25, 25, 5, -30);
        addRoad(20, 20, 20, 0, 40);
        addRoad(20, 20, 20, 0, -40);
        addRoad(30, 40, 30, 5.5f, 0);
        addRoad(30, 30, 30, -5, 25);
        addRoad(15, 15, 15, 0, -35);
        addRoad(15, 15, 15, 0, 35);
        addRoad(30, 40, 30, -4, -25);
        addRoad(40, 90, 10, 0, 0);
        schoolSeg = segs.size() - 6;
        stopSeg = schoolSeg - 28;
        placeJeepItems();
    }

    private float lastY() {
        return segs.isEmpty() ? 0 : segs.get(segs.size() - 1).y2;
    }

    private void addSegment(float curve, float y) {
        Seg s = new Seg();
        s.index = segs.size();
        s.curve = curve;
        s.y1 = lastY();
        s.y2 = y;
        segs.add(s);
    }

    private void addRoad(int enter, int hold, int leave, float curve, float height) {
        // every trip bends and climbs differently; the straights (traffic light, airport, runway, school) stay straight
        if (game.varyTracks && curve != 0) curve *= (rnd.nextBoolean() ? -1 : 1) * (0.7f + rnd.nextFloat() * 0.6f);
        if (game.varyTracks && height != 0) height *= (rnd.nextBoolean() ? -1 : 1) * (0.5f + rnd.nextFloat() * 0.9f);
        float startY = lastY();
        float endY = startY + height * SEG;
        int total = enter + hold + leave;
        for (int n = 0; n < enter; n++) addSegment(easeIn(0, curve, (float) n / enter), easeInOut(startY, endY, (float) n / total));
        for (int n = 0; n < hold; n++) addSegment(curve, easeInOut(startY, endY, (float) (enter + n) / total));
        for (int n = 0; n < leave; n++) addSegment(easeInOut(curve, 0, (float) n / leave), easeInOut(startY, endY, (float) (enter + hold + n) / total));
    }

    private static float easeIn(float a, float b, float p) {
        return a + (b - a) * p * p;
    }

    private static float easeInOut(float a, float b, float p) {
        return a + (b - a) * (float) ((-Math.cos(p * Math.PI) / 2) + 0.5);
    }

    private Item item(int seg, int kind, float offset) {
        Item it = new Item();
        it.kind = kind;
        it.offset = offset;
        it.base = offset;
        it.variant = rnd.nextInt(2);
        segs.get(seg).items.add(it);
        return it;
    }

    private float side(int i) {
        return (i / 5) % 2 == 0 ? -1.5f - rnd.nextFloat() * 0.4f : 1.5f + rnd.nextFloat() * 0.4f;
    }

    private void placeTruckItems() {
        int n = segs.size();
        for (int i = 6; i < n - 8; i += 5) {
            if (Math.abs(i - airportSeg) < 8) continue;
            boolean city = i > lightSeg - 120 && i < lightSeg + 160;
            int k = city ? (i % 3 == 0 ? I_LAMP : I_BUILDING) : (i % 4 == 0 ? I_HOUSE : I_TREE);
            item(i, k, side(i));
            if (i % 10 == 0) item(i, I_TREE, -2.3f);
            if (i % 15 == 0) item(i, city ? I_BUILDING : I_TREE, 2.3f);
        }
        item(lightSeg, I_LIGHT, 1.15f);
        item(lightSeg, I_LIGHT, -1.15f);
        item(airportSeg, I_AIRPORT, -2.1f);
        item(airportSeg - 40, I_SIGN, 1.3f);
        item(airportSeg - 40, I_SIGN, -1.3f);
        item(schoolSeg, I_SCHOOL, 0);
        // things to catch and to avoid, never near the light, the airport or the school
        int pattern = 0;
        for (int i = 30; i < stopSeg - 40; i += 24) {
            if (Math.abs(i - lightSeg) < 30 || Math.abs(i - airportSeg) < 24) continue;
            int l = pattern(i, (i / 24) % 6);
            // golden tickets between the patterns, all before the airport
            if (pattern++ % 2 == 0 && i + 17 < airportSeg - 30 && Math.abs(i + 17 - lightSeg) > 12) {
                item(i + 17, I_TICKET, LANES[(l + 1 + rnd.nextInt(2)) % 3]);
            }
        }
    }

    /** One of six obstacle and reward patterns at segment i; returns the main lane it used. */
    private int pattern(int i, int roll) {
        int l = rnd.nextInt(3);
        int obstacle = kind == JEEP ? I_ROCK : I_CONE;
        if (roll == 0 || roll == 3) {
            for (int k = 0; k < 5; k++) item(i + k * 2, I_COIN, LANES[l]);
        } else if (roll == 1) {
            item(i, obstacle, LANES[l]);
            item(i + 4, I_FRUIT, LANES[(l + 1) % 3]);
        } else if (roll == 2) {
            item(i, I_RAMP, LANES[l]);
            for (int k = 2; k < 7; k++) item(i + k * 2, I_COIN, LANES[l]);
        } else if (roll == 4) {
            item(i, I_BOOST, LANES[l]);
            item(i + 6, I_FRUIT, LANES[l]);
            item(i + 9, obstacle, LANES[(l + 2) % 3]);
        } else {
            item(i, obstacle, LANES[l]);
            item(i, obstacle, LANES[(l + 1) % 3]);
            item(i + 3, I_COIN, LANES[(l + 2) % 3]);
        }
        return l;
    }

    private void placePlaneItems() {
        int n = segs.size();
        // far mountains, fields and clouds
        for (int i = 4; i < n - 4; i += 6) {
            if (i < runwayEnd + 10 || i > landSeg - 10) {
                item(i, I_TREE, side(i) * 1.2f);
            } else {
                item(i, I_PEAK, (i / 6) % 2 == 0 ? -3.4f - rnd.nextFloat() : 3.4f + rnd.nextFloat());
                if (i % 12 == 0) item(i, I_TREE, side(i) * 1.1f);
            }
            if (i % 18 == 0) item(i, I_CLOUD, rnd.nextFloat() * 6 - 3).height = 1700 + rnd.nextFloat() * 700;
        }
        item(stopSeg + 6, I_AIRPORT, -2.1f);
        item(8, I_AIRPORT, 2.1f);
        // the flight: obstacles in one or two lanes, coins in a free one. Calm before landing.
        int roll = 0;
        for (int i = runwayEnd + 40; i < landSeg - 110; i += 22) {
            int l = rnd.nextInt(3);
            int free = (l + 1 + rnd.nextInt(2)) % 3;
            switch (roll++ % 5) {
                case 0:
                    item(i, I_MOUNTAIN, LANES[l]);
                    break;
                case 1: { // a bird flies across between two lanes
                    Item b = item(i, I_BIRD, LANES[l]);
                    b.base = LANES[l];
                    b.phase = rnd.nextFloat() * 6;
                    b.height = CRUISE;
                    birds.add(b);
                    free = l == 0 ? 2 : 0; // the lanes the bird does not visit
                    break;
                }
                case 2:
                    item(i, I_BALLOON, LANES[l]).height = CRUISE;
                    break;
                case 3:
                    item(i, I_MOUNTAIN, LANES[l]);
                    item(i, I_MOUNTAIN, LANES[(l + 1) % 3]);
                    free = (l + 2) % 3;
                    break;
                default:
                    item(i, I_BALLOON, LANES[l]).height = CRUISE;
                    item(i + 8, I_MOUNTAIN, LANES[(l + 2) % 3]);
                    free = (l + 1) % 3;
                    break;
            }
            for (int k = 0; k < 4; k++) item(i + 8 + k * 2, I_COIN, LANES[free]).height = CRUISE;
        }
    }

    private void placeJeepItems() {
        int n = segs.size();
        for (int i = 5; i < n - 8; i += 4) {
            int k = i % 3 == 0 ? I_BUSH : I_TREE;
            item(i, k, side(i));
            if (i % 8 == 0) item(i, I_TREE, rnd.nextBoolean() ? -2.4f : 2.4f);
        }
        item(schoolSeg, I_SCHOOL, 0);
        for (int i = 24; i < stopSeg - 40; i += 22) pattern(i, (i / 22) % 6);
    }

    private void placeTraffic(int from, int to, int count) {
        for (int i = 0; i < count; i++) {
            Traffic t = new Traffic();
            t.z = (from + (to - from) * i / (float) count) * SEG;
            t.offset = LANES[rnd.nextInt(3)];
            t.speed = 2200 + rnd.nextFloat() * 800;
            t.color = rnd.nextInt(3);
            traffic.add(t);
        }
    }

    // ------------------------------------------------------------------ playing

    void tap(int dir) {
        if (finished) return;
        int next = Math.max(0, Math.min(2, lane + dir));
        if (next != lane) {
            lane = next;
            game.sounds.add(Game.S_WHOOSH);
        }
    }

    int segIndex(float zz) {
        return Math.max(0, Math.min(segs.size() - 1, (int) (zz / SEG)));
    }

    float playerY() {
        Seg s = segs.get(segIndex(z + PLAYER_Z));
        float p = ((z + PLAYER_Z) % SEG) / SEG;
        return s.y1 + (s.y2 - s.y1) * p;
    }

    /** Where the vehicle must stop next (world z), or -1. */
    private float stopAt(float pz) {
        if (cityCar()) {
            if (!lightGreen && pz < lightSeg * SEG) return (lightSeg - 5) * SEG;
            if (toAirport() && pz > (airportSeg - 90) * SEG) return airportSeg * SEG;
        }
        if (pz > (stopSeg - 90) * SEG) return stopSeg * SEG;
        return -1;
    }

    void update(float dt) {
        time += dt;
        hintTime -= dt;
        spinTime -= dt;
        boostTime -= dt;
        bannerTime -= dt;
        float pz = z + PLAYER_Z;

        float stopAt = stopAt(pz);
        float target = boostTime > 0 ? boostSpeed : maxSpeed;
        if (spinTime > 0) target *= kind == PLANE ? 0.7f : 0.45f;
        if (police == P_STOPPED) target = 0;
        if (stopAt >= 0) {
            float dist = stopAt - pz;
            float brake = dist <= 0 ? 0 : (float) Math.sqrt(2 * 4200 * dist);
            target = Math.min(target, brake);
        }
        if (speed < target) speed = Math.min(target, speed + ACCEL * dt);
        else speed = Math.max(target, speed - 9000 * dt);
        z += speed * dt;
        if (stopAt >= 0 && z + PLAYER_Z > stopAt) z = stopAt - PLAYER_Z;
        pz = z + PLAYER_Z;

        if (cityCar()) updateLight(dt, stopAt, pz);
        updatePolice(dt, pz);
        if (kind == PLANE) updateAltitude(dt, pz);
        boolean atEnd = stopAt >= 0 && speed < 40 && pz >= stopAt - 60;
        if (police == P_CHASE && stopAt >= 0 && speed < 40) { // stopped by the rules (red light, airport, school): the police leaves
            police = P_NONE;
            escapes++;
            hitTimes.clear();
            banner("UFA!");
        }
        if (police != P_NONE) atEnd = false;
        if (!finished && atEnd && stopAt == stopSeg * SEG) {
            finished = true;
            result = kind == PLANE ? R_LANDED : R_SCHOOL;
        } else if (!finished && atEnd && stopAt == airportSeg * SEG) {
            finished = true;
            result = R_AIRPORT;
        }

        // lane change and jumps
        float tx = LANES[lane];
        float step = 4.5f * dt;
        playerX += Math.max(-step, Math.min(step, tx - playerX));
        if (jumpY > 0 || jumpVy > 0) {
            jumpVy -= 320 * dt;
            jumpY += jumpVy * dt;
            if (jumpY <= 0) {
                jumpY = 0;
                jumpVy = 0;
                game.shake = 0.1f;
            }
        }
        Seg here = segs.get(segIndex(pz));
        skyOffset += here.curve * speed / maxSpeed * dt * 0.02f;

        for (Item b : birds) { // each bird swings between its lane and the next one (toward the right for the middle one)
            float dir = b.base > 0 ? -1 : 1;
            b.offset = b.base + dir * LANES[2] * (0.5f - 0.5f * (float) Math.cos(time * 1.3f + b.phase));
        }
        collide(here);
        updateTraffic(dt);
        updateFx(dt);
    }

    private void updateLight(float dt, float stopAt, float pz) {
        waiting = stopAt >= 0 && speed < 40 && !lightGreen && pz < lightSeg * SEG;
        if (waiting) {
            stoppedTime += dt;
            if (stoppedTime > 1.6f) {
                lightGreen = true;
                game.sounds.add(Game.S_GREEN);
                placeTraffic(lightSeg + 40, lightSeg + 260, Math.round(5 * game.chapter.difficulty));
            }
        }
        if (!airportAnnounced && toAirport() && pz > (airportSeg - 95) * SEG) {
            airportAnnounced = true;
            banner("AEROPORTO!");
        }
    }

    /** Take off once fast on the runway, fly at cruise height, glide down to the landing runway. */
    private void updateAltitude(float dt, float pz) {
        float seg = pz / SEG;
        float want;
        if (seg >= landSeg - 80) want = CRUISE * Math.max(0f, Math.min(1f, (landSeg + 4 - seg) / 80f));
        else want = speed > 3600 ? CRUISE : 0;
        float rate = seg >= landSeg - 80 ? 4000 : 520;
        float before = altitude;
        altitude += Math.max(-rate * dt, Math.min(rate * dt, want - altitude));
        if (before <= 0 && altitude > 0) game.sounds.add(Game.S_WHOOSH);
        if (before > 0 && altitude <= 0) {
            game.shake = 0.25f;
            game.sounds.add(Game.S_SKID);
            banner("POUSO!");
        }
    }

    /** Height of the vehicle above the ground, for things floating in the air. */
    float bodyHeight() {
        return kind == PLANE ? altitude : jumpY;
    }

    private void collide(Seg s) {
        for (Item it : s.items) {
            if (it.gone || it.kind >= I_TREE) continue;
            float d = Math.abs(it.offset - playerX);
            boolean obstacle = it.kind == I_CONE || it.kind == I_ROCK || it.kind == I_MOUNTAIN || it.kind == I_BIRD || it.kind == I_BALLOON;
            float reach = obstacle ? HIT : (it.kind == I_COIN && game.magnetOn() ? 0.9f : PICK); // the magnet reaches the next lanes
            if (d > reach) continue;
            switch (it.kind) {
                case I_COIN:
                    it.gone = true;
                    game.coins++;
                    game.coinPop = 0.2f;
                    coinsHere++;
                    game.sounds.add(Game.S_COIN);
                    sparkles(4);
                    break;
                case I_FRUIT:
                    it.gone = true;
                    fruitsHere++;
                    game.addFruit();
                    sparkles(6);
                    break;
                case I_TICKET:
                    it.gone = true;
                    ticketsHere++;
                    game.tickets++;
                    game.ticketPop = 0.3f;
                    game.sounds.add(Game.S_TICKET);
                    sparkles(8);
                    if (game.tickets == Game.TICKETS_FOR_PLANE) {
                        game.sounds.add(Game.S_UNLOCK);
                        game.ticketPop = 1.2f;
                        banner("AVIÃO!");
                    }
                    break;
                case I_CONE:
                case I_ROCK:
                    if (jumpY > 4) break;
                    it.gone = true;
                    hit();
                    Fx f = fx(it.kind == I_ROCK ? 3 : 1);
                    f.vx = (it.offset < playerX ? -1 : 1) * 160;
                    f.vy = -160;
                    break;
                case I_MOUNTAIN:
                case I_BALLOON:
                    if (kind == PLANE && altitude < CRUISE * 0.5f) break;
                    it.gone = it.kind == I_BALLOON; // the balloon floats away, the mountain stays
                    hit();
                    break;
                case I_BIRD:
                    if (altitude < CRUISE * 0.5f) break;
                    it.gone = true;
                    hit();
                    game.sounds.add(Game.S_TWEET);
                    for (int k = 0; k < 6; k++) {
                        Fx fe = fx(2);
                        fe.y = 110;
                        fe.vx = rnd.nextFloat() * 160 - 80;
                        fe.vy = -80 - rnd.nextFloat() * 60;
                    }
                    break;
                case I_RAMP:
                    if (jumpY > 0) break;
                    it.gone = true;
                    jumpVy = 165;
                    jumpY = 0.1f;
                    game.sounds.add(Game.S_BOING);
                    break;
                case I_BOOST:
                    it.gone = true;
                    boostTime = 1.6f;
                    game.sounds.add(Game.S_DASH);
                    break;
                default:
                    break;
            }
        }
    }

    /** The police car keeps closer while you bump into things; dodge and drive well to get away. */
    private void updatePolice(float dt, float pz) {
        if (police == P_CHASE) {
            policeTime += dt;
            if (speed > 2000) policeGap += 0.035f * dt;
            int seg = segIndex(pz);
            if (seg != lastSeg) { // an obstacle passed without touching it: a little further away
                lastSeg = seg;
                for (Item it : segs.get(seg).items) {
                    if (!it.gone && (it.kind == I_CONE || it.kind == I_ROCK) && Math.abs(it.offset - playerX) > HIT) policeGap += 0.035f;
                }
            }
            if (policeGap >= 1) {
                police = P_NONE;
                escapes++;
                hitTimes.clear();
                banner("UFA!");
                game.sounds.add(Game.S_GREEN);
            }
        } else if (police == P_STOPPED) {
            policeTime += dt;
            if (speed < 40 && policeTime > 2.8f) {
                finished = true;
                result = R_CAUGHT;
            }
        }
    }

    void hit() {
        if (spinTime > 0) return;
        if (game.powers.useShield()) { // the shield power takes the bump
            spinTime = 0.4f;
            game.sounds.add(Game.S_BOING);
            banner("ESCUDO!");
            return;
        }
        if (cityCar() && police == P_NONE) {
            hitTimes.add(time);
            while (!hitTimes.isEmpty() && time - hitTimes.get(0) > POLICE_WINDOW) hitTimes.remove(0);
            if (hitTimes.size() >= HITS_FOR_POLICE) {
                police = P_CHASE;
                policeGap = 0.45f;
                policeTime = 0;
                banner("POLÍCIA!");
            }
        } else if (police == P_CHASE) {
            policeGap -= 0.32f;
            if (policeGap <= 0) {
                police = P_STOPPED;
                policeTime = 0;
                banner("MULTA!");
                game.sounds.add(Game.S_POLICE);
                game.coins -= Math.min(10, game.coins);
            }
        }
        hits++;
        spinTime = 0.9f;
        game.shake = 0.3f;
        game.coins -= Math.min(3, game.coins);
        game.sounds.add(Game.S_SKID);
        game.sounds.add(Game.S_BUMP);
    }

    private void updateTraffic(float dt) {
        float pz = z + PLAYER_Z;
        // before the light turns green no car goes past it; near the airport and the school the road is free
        float limit = lightGreen ? (stopSeg - 60) * SEG : (lightSeg - 8) * SEG;
        if (toAirport()) limit = Math.min(limit, (airportSeg - 30) * SEG);
        for (int i = traffic.size() - 1; i >= 0; i--) {
            Traffic t = traffic.get(i);
            t.z += t.speed * dt;
            if (t.z < z - 2 * SEG || t.z >= limit) { // left behind, or turned into a side street
                traffic.remove(i);
                continue;
            }
            float dz = t.z - pz;
            if (!t.hit && jumpY < 6 && dz > -80 && dz < 120 && Math.abs(t.offset - playerX) < HIT + 0.05f) {
                t.hit = true;
                hit();
                game.sounds.add(Game.S_HONK);
            }
        }
    }

    private Fx fx(int kind) {
        Fx f = new Fx();
        f.kind = kind;
        f.x = game.viewW / 2f;
        f.y = Game.H - 30;
        f.life = 0.7f;
        fx.add(f);
        return f;
    }

    private void sparkles(int n) {
        for (int i = 0; i < n; i++) {
            Fx f = fx(0);
            if (kind == PLANE) f.y = 118;
            f.vx = rnd.nextFloat() * 160 - 80;
            f.vy = -60 - rnd.nextFloat() * 120;
            f.life = 0.5f;
        }
    }

    private void updateFx(float dt) {
        for (int i = fx.size() - 1; i >= 0; i--) {
            Fx f = fx.get(i);
            f.life -= dt;
            if (f.life <= 0) {
                fx.remove(i);
                continue;
            }
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.vy += (f.kind == 2 ? 120 : 400) * dt;
        }
    }
}
