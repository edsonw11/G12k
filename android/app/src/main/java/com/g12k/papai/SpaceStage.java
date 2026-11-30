package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Space trip: the family launches a rocket (countdown 3, 2, 1), flies past the Moon and the planets to a colorful galaxy
 * with friendly aliens, then turns around and flies back to Earth: re-entry glow, clouds, a soft landing in the city.
 * The ship moves freely in 2D (drag, or hold and it moves toward the finger) and shoots star lasers by itself.
 * Meteors, silly robot ships (they go POOF into stars, nobody is hurt), comets and planets cost 1 to 3 coins at most.
 * An idle child still finishes: the world scrolls by itself and the autopilot dodges a bit.
 */
final class SpaceStage extends Stage {
    static final int P_COUNT = 0, P_LIFT = 1, P_OUT = 2, P_GALAXY = 3, P_TURN = 4, P_BACK = 5, P_REENTRY = 6, P_LAND = 7, P_WAVE = 8;
    static final int SATURN = 0, MARS = 1, JUPITER = 2, ICE = 3;
    static final float LEN = 2200f, BASE_SPEED = 40f, BACK_SPEED = 34f;
    static final float COUNT_DIGIT = 1.3f, COUNT_T = 3.9f, LIFT_T = 2.6f, GALAXY_T = 6f, TURN_T = 1.6f, BACK_T = 11f;
    static final float REENTRY_T = 5f, LAND_T = 6f, WAVE_T = 3.6f;
    static final int GOAL_STARS = 20;
    static final float MIN_Y = 30f, MAX_Y = 166f, MARGIN = 18f, SHIP_R = 8f, PAD_Y = 116f, FLIGHT_Y = 90f, LANDED_Y = 118f;
    static final float[] PLANET_AT = {0.1f, 0.26f, 0.42f, 0.58f};
    static final float[] PLANET_R = {26f, 22f, 32f, 24f};
    static final String[] PLANET_EN = {"SATURN", "MARS", "JUPITER", ""};
    static final String[] PLANET_ES = {"SATURNO", "MARTE", "JÚPITER", ""};

    static final class Meteor { float x, y, vx, vy, r, rot, spin, hitT; boolean big; }
    static final class Robot { float x, y, baseY, vx, t, shootT, hitT; int hp = 2, color; }
    static final class Bubble { float x, y, vx, vy, t; }
    static final class Comet { float x, y, vx, vy, warn; }
    static final class Planet { int kind; float x, y, r; }
    static final class Star { float x, y, t; }
    static final class Power { int kind; float x, y, t; } // 0 shield, 1 buddy ship
    static final class Shot { float x, y, vx, vy, t; }
    static final class Puff { int kind; float x, y, t; } // 0 star burst, 1 sparkle, 2 dust
    static final class Float2 { float x, y, t; String text; int color; }

    final List<Meteor> meteors = new ArrayList<>();
    final List<Robot> robots = new ArrayList<>();
    final List<Bubble> bubbles = new ArrayList<>();
    final List<Comet> comets = new ArrayList<>();
    final List<Planet> planets = new ArrayList<>();
    final List<Star> stars = new ArrayList<>();
    final List<Power> powers = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final List<Puff> puffs = new ArrayList<>();
    final List<Float2> floats = new ArrayList<>();
    final List<String[]> pending = new ArrayList<>();

    int phase = P_COUNT;
    float phaseT, dist, scrollV, bgScroll, progMax;
    float shipX, shipY, tgtX, tgtY, knockX, knockY, bank, tilt, scaleX = 1f, facing = 1f;
    float buddyX, buddyY;
    boolean touching, buddyOn;
    float lastTouch = -99f, invuln, wobble, shieldT, buddyT, superT, shotT, soundT, apT, apY;
    float[] tapTimes = new float[3];
    int tapCount;
    int starsGot, hits, bumps, coinsLost, shotsFired, meteorsBroken, robotsPoofed, taps, dashes;
    float spawnT = 2.5f, powerSpawnT = 12f, wordT, wordCool;
    String wordEn = "", wordEs = "";
    int planetIdx;
    int[] planetOrder = {0, 1, 2, 3};
    boolean started, sunOn, stationOn, moonOn, goalReached, firstStar, firstMeteor, firstPlanet, alienWord, landedFx, galaxyEnter;
    float sunX, stationX, stationY, moonX, moonY;
    float skyK = 1f, groundRise, legsK, heatK, galaxyK, earthK, hintT;

    SpaceStage(Game game, long seed) {
        super(game, seed);
        for (int i = 3; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = planetOrder[i];
            planetOrder[i] = planetOrder[j];
            planetOrder[j] = t;
        }
        shipX = padX();
        shipY = PAD_Y;
        tilt = -90f;
        tgtX = shipX;
        tgtY = shipY;
    }

    float padX() {
        return viewW * 0.3f;
    }

    @Override
    String title() {
        return "NAVE ESPACIAL!";
    }

    @Override
    int music() {
        return 2;
    }

    @Override
    boolean engine() {
        return phase != P_WAVE && !finished();
    }

    @Override
    float engineRate() {
        float base = phase == P_COUNT ? 0.75f : 0.8f + 0.5f * Math.min(1f, (scrollV + 8f) / 60f);
        if (phase == P_REENTRY) base = 1.5f;
        return Math.min(1.7f, Math.max(0.7f, base));
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        float p;
        switch (phase) {
            case P_COUNT: p = 0.03f * Math.min(1f, phaseT / COUNT_T); break;
            case P_LIFT: p = 0.03f + 0.04f * Math.min(1f, phaseT / LIFT_T); break;
            case P_OUT: p = 0.07f + 0.55f * Math.min(1f, dist / LEN); break;
            case P_GALAXY: p = 0.62f + 0.06f * Math.min(1f, phaseT / GALAXY_T); break;
            case P_TURN: p = 0.68f + 0.02f * Math.min(1f, phaseT / TURN_T); break;
            case P_BACK: p = 0.70f + 0.12f * Math.min(1f, phaseT / BACK_T); break;
            case P_REENTRY: p = 0.82f + 0.08f * Math.min(1f, phaseT / REENTRY_T); break;
            case P_LAND: p = 0.90f + 0.07f * Math.min(1f, phaseT / LAND_T); break;
            default: p = 0.97f + 0.029f * Math.min(1f, phaseT / WAVE_T); break;
        }
        progMax = Math.max(progMax, Math.min(0.999f, p));
        return progMax;
    }

    /** 0..1 how hard it is: more meteors, faster enemies. */
    float difficulty() {
        return phase == P_BACK ? 0.5f : Math.max(0f, Math.min(1f, dist / LEN));
    }

    boolean controllable() {
        return phase == P_OUT || phase == P_BACK;
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float x, float y) {
        taps++;
        touching = true;
        lastTouch = time;
        aim(x, y);
        // tapping fast: a short super shot
        tapTimes[tapCount % 3] = time;
        tapCount++;
        if (tapCount >= 3) {
            float oldest = tapTimes[tapCount % 3];
            if (time - oldest < 1.0f && controllable() && superT <= 0) {
                superT = 2.5f;
                sound(Game.S_WHOOSH);
                floatText(shipX, shipY - 18, "SUPER!", 0xFFFFE14A);
            }
        }
    }

    @Override
    void onMove(float x, float y) {
        touching = true;
        lastTouch = time;
        aim(x, y);
    }

    @Override
    void onUp(float x, float y) {
        touching = false;
        lastTouch = time;
    }

    private void aim(float x, float y) {
        tgtX = Math.max(MARGIN, Math.min(viewW - MARGIN, x));
        tgtY = Math.max(MIN_Y, Math.min(MAX_Y, y));
    }

    // ---------------------------------------------------------------- the flow

    @Override
    void tick(float dt) {
        phaseT += dt;
        soundT -= dt;
        shotT -= dt;
        invuln = Math.max(0, invuln - dt);
        wobble = Math.max(0, wobble - dt);
        shieldT = Math.max(0, shieldT - dt);
        superT = Math.max(0, superT - dt);
        if (buddyT > 0) {
            buddyT -= dt;
            if (buddyT <= 0) buddyOn = false;
        }
        scrollV = 0;
        switch (phase) {
            case P_COUNT: tickCount(dt); break;
            case P_LIFT: tickLift(dt); break;
            case P_OUT: tickOut(dt); break;
            case P_GALAXY: tickGalaxy(dt); break;
            case P_TURN: tickTurn(dt); break;
            case P_BACK: tickBack(dt); break;
            case P_REENTRY: tickReentry(dt); break;
            case P_LAND: tickLand(dt); break;
            default: tickWave(dt); break;
        }
        bgScroll += facing * scrollV * dt;
        effects(dt);
        words(dt);
    }

    private void go(int p) {
        phase = p;
        phaseT = 0;
    }

    private void tickCount(float dt) {
        if (!started) {
            started = true;
            say("pt", "TRÊS, DOIS, UM!");
            say("en", "THREE, TWO, ONE!");
            say("es", "TRES, DOS, UNO!");
            talk(0, Lines.get("stage.space.lets_go_to_space_call", "call", game.who().call));
        }
        if (phaseT >= COUNT_T) {
            go(P_LIFT);
            sound(Game.S_GO);
            word("ROCKET", "COHETE");
            talk(1, Lines.get("stage.space.lift_off"));
        }
    }

    /** The digit shown during the countdown: 3, 2 or 1. */
    int countDigit() {
        return 3 - Math.min(2, (int) (phaseT / COUNT_DIGIT));
    }

    private void tickLift(float dt) {
        float k = Math.min(1f, phaseT / LIFT_T);
        float e = k * k * (3 - 2 * k);
        float startX = viewW * 0.3f;
        shipX = padX() + (startX - padX()) * e;
        shipY = PAD_Y + (FLIGHT_Y - PAD_Y) * e;
        float tk = Math.max(0, Math.min(1, (k - 0.25f) / 0.75f));
        tilt = -90f * (1 - tk * tk * (3 - 2 * tk));
        skyK = 1f - e;
        if (k < 0.5f && rnd.nextFloat() < dt * 18) puff(2, padX() + (rnd.nextFloat() - 0.5f) * 30, 148);
        if (phaseT >= LIFT_T) {
            go(P_OUT);
            tilt = 0;
            skyK = 0;
            tgtX = shipX;
            tgtY = shipY;
            lastTouch = -99f;
        }
    }

    private void tickOut(float dt) {
        float xf = (shipX - MARGIN) / (viewW - 2 * MARGIN);
        float speed = BASE_SPEED * (0.85f + 0.45f * xf);
        dist += speed * dt;
        scrollV = speed;
        moveShip(dt);
        scheduled(dt);
        world(dt);
        if (dist >= LEN || (starsGot >= GOAL_STARS && dist >= 0.7f * LEN)) enterGalaxy();
    }

    private void enterGalaxy() {
        goalReached = starsGot >= GOAL_STARS;
        go(P_GALAXY);
        galaxyEnter = true;
        for (Meteor m : meteors) puff(0, m.x, m.y);
        for (Robot r : robots) puff(0, r.x, r.y);
        meteors.clear();
        robots.clear();
        bubbles.clear();
        comets.clear();
        planets.clear();
        shots.clear();
        sound(Game.S_HOORAY);
        word("GALAXY", "GALAXIA");
        talk(0, Lines.get("stage.space.wow_another_galaxy"));
    }

    private void tickGalaxy(float dt) {
        scrollV = 14f;
        galaxyK = Math.min(1f, phaseT / 1.5f);
        autoGo(dt, viewW * 0.45f, FLIGHT_Y, 3f);
        collectStars(dt);
        if (!alienWord && phaseT > 2.6f) {
            alienWord = true;
            word("ALIEN", "EXTRATERRESTRE");
            talk(1, Lines.get("stage.space.hello_friends"));
        }
        if (phaseT >= GALAXY_T) {
            go(P_TURN);
            talk(0, Lines.get("stage.space.lets_go_back_home"));
            sound(Game.S_WHOOSH);
        }
    }

    private void tickTurn(float dt) {
        float k = Math.min(1f, phaseT / TURN_T);
        scaleX = (float) Math.cos(Math.PI * k);
        scrollV = 14f * (1 - k);
        autoGo(dt, viewW * 0.55f, FLIGHT_Y, 3f);
        if (phaseT >= TURN_T) {
            facing = -1f;
            scaleX = 1f;
            go(P_BACK);
            tgtX = shipX;
            tgtY = shipY;
            lastTouch = -99f;
            spawnT = 1.2f;
            word("EARTH", "TIERRA");
        }
    }

    private void tickBack(float dt) {
        scrollV = BACK_SPEED;
        galaxyK = Math.max(0f, galaxyK - dt * 0.8f);
        earthK = Math.min(1f, phaseT / BACK_T);
        moveShip(dt);
        world(dt);
        if (phaseT >= BACK_T) {
            go(P_REENTRY);
            facing = 1f;
            scaleX = 1f;
            for (Meteor m : meteors) puff(0, m.x, m.y);
            meteors.clear();
            bubbles.clear();
            comets.clear();
            shots.clear();
            stars.clear();
            powers.clear();
            sound(Game.S_WHOOSH);
            talk(0, Lines.get("stage.space.hold_on_tight"));
        }
    }

    private void tickReentry(float dt) {
        float k = Math.min(1f, phaseT / REENTRY_T);
        skyK = k;
        heatK = (float) Math.sin(Math.PI * k);
        scrollV = 0;
        shipX += (viewW / 2f - shipX) * Math.min(1f, 3f * dt);
        shipY += (60f - shipY) * Math.min(1f, 2f * dt);
        tilt = 55f * Math.min(1f, phaseT / 1.2f);
        groundRise = Math.max(0f, Math.min(1f, (k - 0.55f) / 0.45f));
        earthK = 1f;
        if (rnd.nextFloat() < dt * 25) puff(2, shipX - 18 + rnd.nextFloat() * 10, shipY - 14 - rnd.nextFloat() * 8);
        if (phaseT >= REENTRY_T) {
            go(P_LAND);
            sound(Game.S_WHOOSH);
        }
    }

    private void tickLand(float dt) {
        float k = Math.min(1f, phaseT / LAND_T);
        float e = k * k * (3 - 2 * k);
        skyK = 1f;
        heatK = 0;
        groundRise = 1f;
        shipX += (viewW / 2f - shipX) * Math.min(1f, 4f * dt);
        shipY = 60f + (LANDED_Y - 60f) * e;
        tilt = 55f + 35f * Math.min(1f, k * 2.5f);
        legsK = Math.max(0f, Math.min(1f, (k - 0.3f) / 0.3f));
        if (phaseT >= LAND_T) {
            go(P_WAVE);
            tilt = 90f;
            shipY = LANDED_Y;
            sound(Game.S_BOING);
            for (int i = 0; i < 8; i++) puff(2, shipX + (i - 3.5f) * 6, 148);
            talk(0, Lines.get("stage.space.we_are_home"));
        }
    }

    private void tickWave(float dt) {
        if (phaseT >= WAVE_T) {
            talk(1, Lines.get("stage.space.what_a_cool_trip"));
            finish();
        }
    }

    // ---------------------------------------------------------------- the ship

    private void moveShip(float dt) {
        boolean helping = !touching && time - lastTouch > 1.2f;
        float rate = 7f;
        if (helping) {
            autopilot(dt);
            rate = 2.6f;
        }
        float ox = shipX, oy = shipY;
        float k = Math.min(1f, rate * dt);
        float sx = (tgtX - shipX) * k, sy = (tgtY - shipY) * k;
        float cap = 170f * dt;
        float len = (float) Math.hypot(sx, sy);
        if (len > cap) {
            sx *= cap / len;
            sy *= cap / len;
        }
        shipX += sx + knockX * dt;
        shipY += sy + knockY * dt;
        float decay = Math.max(0f, 1f - 4f * dt);
        knockX *= decay;
        knockY *= decay;
        clampShip();
        float vy = dt > 0 ? (shipY - oy) / dt : 0;
        bank += (Math.max(-90f, Math.min(90f, vy)) * 0.14f - bank) * Math.min(1f, 8f * dt);
        tilt = bank;
        // buddy ship follows with a little lag
        if (buddyOn) {
            buddyX += (shipX - facing * 15f - buddyX) * Math.min(1f, 5f * dt);
            buddyY += (shipY + 17f - buddyY) * Math.min(1f, 5f * dt);
            buddyY = Math.min(MAX_Y + 8, buddyY);
        }
        shoot();
    }

    private void autoGo(float dt, float x, float y, float rate) {
        float k = Math.min(1f, rate * dt);
        shipX += (x - shipX) * k;
        shipY += (y - shipY) * k;
        bank *= Math.max(0f, 1f - 5f * dt);
        tilt = bank;
        clampShip();
    }

    private void clampShip() {
        shipX = Math.max(MARGIN, Math.min(viewW - MARGIN, shipX));
        shipY = Math.max(MIN_Y, Math.min(MAX_Y, shipY));
    }

    private void autopilot(float dt) {
        float homeX = facing > 0 ? viewW * 0.35f : viewW * 0.65f;
        tgtX = homeX;
        apT -= dt;
        if (apT <= 0) {
            apT = 0.25f;
            apY = safeY(shipX);
        }
        tgtY = apY;
    }

    /** The calmest height to be at, looking ahead of the ship: away from meteors, robots, bubbles, comets, planets. */
    float safeY(float fromX) {
        float bestY = shipY, best = -1e9f;
        for (int i = 0; i < 9; i++) {
            float y = MIN_Y + 8 + i * (MAX_Y - MIN_Y - 16) / 8f;
            float free = 60f;
            for (Meteor m : meteors) free = Math.min(free, gap(fromX, y, m.x, m.y, m.r));
            for (Robot r : robots) free = Math.min(free, gap(fromX, y, r.x, r.y, 9f));
            for (Bubble b : bubbles) free = Math.min(free, gap(fromX, y, b.x, b.y, 4f));
            for (Comet c : comets) free = Math.min(free, gap(fromX, y, c.x, c.y, 6f));
            for (Planet p : planets) free = Math.min(free, gap(fromX, y, p.x, p.y, p.r));
            float score = free - Math.abs(y - shipY) * 0.2f;
            for (Star s : stars) if ((s.x - fromX) * facing > 0 && (s.x - fromX) * facing < 90 && Math.abs(s.y - y) < 8) score += 6;
            if (score > best) {
                best = score;
                bestY = y;
            }
        }
        return bestY;
    }

    private float gap(float fromX, float y, float ox, float oy, float r) {
        float ahead = (ox - fromX) * facing;
        if (ahead < -r - 6 || ahead > 120f + r) return 1e9f;
        return Math.abs(oy - y) - r - SHIP_R;
    }

    private void shoot() {
        if (shotT > 0) return;
        float rate = superT > 0 ? 0.28f : 0.45f;
        shotT = rate;
        fire(shipX + facing * 14f, shipY, 0f);
        if (superT > 0) {
            fire(shipX + facing * 12f, shipY - 3, -26f);
            fire(shipX + facing * 12f, shipY + 3, 26f);
        }
        if (buddyOn) fire(buddyX + facing * 9f, buddyY, 0f);
        if (soundT <= 0) {
            soundT = 0.25f;
            dashes++;
            sound(Game.S_DASH);
        }
    }

    private void fire(float x, float y, float vy) {
        Shot s = new Shot();
        s.x = x;
        s.y = y;
        s.vx = facing * 170f;
        s.vy = vy;
        shots.add(s);
        shotsFired++;
    }

    /** A hit costs 1 to 3 coins with a wobble and blink; the shield absorbs it. Returns true when it cost coins. */
    boolean hurt(int n) {
        if (invuln > 0) return false;
        if (shieldT > 0) {
            shieldT = 0;
            invuln = 0.8f;
            sound(Game.S_WHOOSH);
            puff(1, shipX, shipY);
            return false;
        }
        int lost = Math.min(n, game.coins);
        addCoins(-n);
        coinsLost += lost;
        hits++;
        invuln = 1.6f;
        wobble = 0.7f;
        sound(Game.S_BOING);
        if (lost > 0) floatText(shipX, shipY - 16, "-" + lost, 0xFFFF6A5A);
        return lost > 0;
    }

    // ---------------------------------------------------------------- the world

    private void scheduled(float dt) {
        float prog = dist / LEN;
        if (planetIdx < PLANET_AT.length && prog >= PLANET_AT[planetIdx]) {
            spawnPlanet(planetOrder[planetIdx], viewW + PLANET_R[planetOrder[planetIdx]] + 6, rnd.nextBoolean() ? 48f : 148f);
            planetIdx++;
        }
        if (!moonOn && prog >= 0.2f) {
            moonOn = true;
            moonX = viewW + 50;
            moonY = 70 + rnd.nextInt(30);
            word("MOON", "LUNA");
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                spawnStar(viewW + 50 + (float) Math.cos(a) * 46, Math.max(MIN_Y, Math.min(MAX_Y, moonY + (float) Math.sin(a) * 46)));
            }
        }
        if (!stationOn && prog >= 0.45f) {
            stationOn = true;
            stationX = viewW + 40;
            stationY = rnd.nextBoolean() ? 60f : 128f;
            for (int i = 0; i < 4; i++) spawnStar(viewW + 20 + i * 16, stationY + (i % 2 == 0 ? -12 : 12));
        }
        if (!sunOn && prog >= 0.6f) {
            sunOn = true;
            sunX = viewW + 40;
            word("SUN", "SOL");
        }
    }

    private void world(float dt) {
        float d = difficulty();
        if (moonOn) moonX -= facing * scrollV * 0.35f * dt;
        if (stationOn) stationX -= facing * scrollV * 0.5f * dt;
        if (sunOn) sunX -= facing * scrollV * 0.12f * dt;
        spawnHazards(dt, d);
        updateMeteors(dt);
        updateRobots(dt, d);
        updateBubbles(dt);
        updateComets(dt);
        updatePlanets(dt);
        updateShots(dt);
        collectStars(dt);
        updatePowers(dt);
        // an idle child needs no help to finish: the world just keeps moving
    }

    private float edge() {
        return facing > 0 ? viewW + 16 : -16;
    }

    private float freeY(float y, float r) {
        for (Planet p : planets) {
            if (Math.abs(p.x - edge()) < p.r + 70 && Math.abs(p.y - y) < p.r + r + 14) return p.y < 90 ? 138f : 42f;
        }
        return y;
    }

    private float randY() {
        return MIN_Y + 6 + rnd.nextFloat() * (MAX_Y - MIN_Y - 12);
    }

    private void spawnHazards(float dt, float d) {
        spawnT -= dt;
        if (spawnT <= 0) {
            spawnT = Math.max(0.9f, 2.1f - 1.0f * d) * (0.8f + 0.4f * rnd.nextFloat()) * (phase == P_BACK ? 1.5f : 1f);
            float r = rnd.nextFloat();
            if (r < 0.2f) {
                starLine(randY());
            } else if (r < 0.4f) {
                spawnMeteor(true, edge(), freeY(randY(), 10), 24f + rnd.nextFloat() * 20f + d * 14f);
            } else if (r < 0.66f) {
                int n = 2 + (int) (d * 2.5f);
                for (int i = 0; i < n; i++) {
                    Meteor m = spawnMeteor(false, edge() + facing * i * 22f, freeY(randY(), 6), 30f + rnd.nextFloat() * 22f + d * 16f);
                    m.vy = (rnd.nextFloat() - 0.5f) * 14f;
                }
            } else if (r < 0.86f && phase == P_OUT && d > 0.08f && robots.size() < 2 + (int) (d * 2)) {
                spawnRobot(edge(), freeY(randY(), 10));
            } else if (r < 0.93f && phase == P_OUT && d > 0.3f && comets.isEmpty()) {
                Comet c = new Comet();
                c.x = edge();
                c.y = 40 + rnd.nextFloat() * 110;
                c.vx = 125f + 30f * d;
                c.vy = (rnd.nextFloat() - 0.5f) * 40f;
                c.warn = 1.3f;
                comets.add(c);
            } else if (r < 0.97f) {
                spawnMeteor(false, edge(), freeY(randY(), 6), 34f + rnd.nextFloat() * 20f);
            } else {
                starLine(randY());
            }
        }
        powerSpawnT -= dt;
        if (powerSpawnT <= 0) {
            powerSpawnT = 14f + rnd.nextFloat() * 6f;
            Power p = new Power();
            p.kind = rnd.nextInt(2);
            p.x = edge();
            p.y = freeY(randY(), 8);
            powers.add(p);
        }
    }

    private void starLine(float y0) {
        float amp = 8 + rnd.nextFloat() * 10;
        for (int i = 0; i < 5; i++) {
            float y = Math.max(MIN_Y, Math.min(MAX_Y, freeY(y0, 6) + (float) Math.sin(i * 0.9) * amp));
            spawnStar(edge() + facing * i * 14f, y);
        }
    }

    Star spawnStar(float x, float y) {
        Star s = new Star();
        s.x = x;
        s.y = y;
        stars.add(s);
        return s;
    }

    Meteor spawnMeteor(boolean big, float x, float y, float vx) {
        Meteor m = new Meteor();
        m.big = big;
        m.r = big ? 10f : 5f;
        m.x = x;
        m.y = y;
        m.vx = vx;
        m.vy = (rnd.nextFloat() - 0.5f) * 8f;
        m.spin = (rnd.nextFloat() - 0.5f) * 3f;
        meteors.add(m);
        if (!firstMeteor) {
            firstMeteor = true;
            word("METEOR", "METEORITO");
        }
        return m;
    }

    Robot spawnRobot(float x, float y) {
        Robot r = new Robot();
        r.x = x;
        r.y = y;
        r.baseY = y;
        r.vx = 16f + 14f * difficulty();
        r.t = rnd.nextFloat() * 6f;
        r.color = rnd.nextInt(3);
        r.shootT = 1.6f + rnd.nextFloat() * 1.5f;
        robots.add(r);
        return r;
    }

    Planet spawnPlanet(int kind, float x, float y) {
        Planet p = new Planet();
        p.kind = kind;
        p.r = PLANET_R[kind];
        p.x = x;
        p.y = y;
        planets.add(p);
        if (!firstPlanet) {
            firstPlanet = true;
            word("PLANET", "PLANETA");
        }
        if (!PLANET_EN[kind].isEmpty()) word(PLANET_EN[kind], PLANET_ES[kind]);
        return p;
    }

    private void updateMeteors(float dt) {
        for (int i = meteors.size() - 1; i >= 0; i--) {
            Meteor m = meteors.get(i);
            m.x -= facing * (m.vx + scrollV) * dt;
            m.y += m.vy * dt;
            m.rot += m.spin * dt;
            m.hitT = Math.max(0, m.hitT - dt);
            if (offscreen(m.x, 40f)) {
                meteors.remove(i);
                continue;
            }
            if (hits(m.x, m.y, m.r + SHIP_R - 1)) {
                hurt(m.big ? 2 : 1);
                puff(0, m.x, m.y);
                sound(Game.S_STOMP);
                meteors.remove(i);
            }
        }
    }

    private boolean offscreen(float x, float margin) {
        return x < -margin - 30 || x > viewW + margin + 70;
    }

    private boolean hits(float x, float y, float r) {
        return Math.hypot(x - shipX, y - shipY) < r;
    }

    private void updateRobots(float dt, float d) {
        for (int i = robots.size() - 1; i >= 0; i--) {
            Robot r = robots.get(i);
            r.t += dt;
            r.hitT = Math.max(0, r.hitT - dt);
            r.x -= facing * (r.vx + scrollV * 0.6f) * dt;
            r.y = r.baseY + (float) Math.sin(r.t * 2.2f) * 14f;
            r.shootT -= dt;
            if (r.shootT <= 0 && r.x > 20 && r.x < viewW - 10) {
                r.shootT = Math.max(1.8f, 3.4f - 1.2f * d) + rnd.nextFloat();
                Bubble b = new Bubble();
                b.x = r.x - 8;
                b.y = r.y;
                float dx = shipX - r.x, dy = shipY - r.y;
                float len = Math.max(1f, (float) Math.hypot(dx, dy));
                float sp = 36f + 14f * d;
                b.vx = dx / len * sp;
                b.vy = dy / len * sp * 0.6f;
                bubbles.add(b);
            }
            if (r.x < -40 || r.x > viewW + 80) {
                robots.remove(i);
                continue;
            }
            if (hits(r.x, r.y, 9 + SHIP_R - 1)) {
                hurt(1);
                poof(r);
                robots.remove(i);
            }
        }
    }

    private void poof(Robot r) {
        puff(0, r.x, r.y);
        floatText(r.x, r.y - 12, "POOF!", 0xFFFFE14A);
        sound(Game.S_STOMP);
    }

    private void updateBubbles(float dt) {
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            b.t += dt;
            b.x += (b.vx - facing * scrollV * 0.5f) * dt;
            b.y += b.vy * dt;
            if (b.x < -20 || b.x > viewW + 20 || b.y < -10 || b.y > 190 || b.t > 14f) {
                bubbles.remove(i);
                continue;
            }
            if (hits(b.x, b.y, 4 + SHIP_R - 1)) {
                hurt(1);
                puff(1, b.x, b.y);
                bubbles.remove(i);
            }
        }
    }

    private void updateComets(float dt) {
        for (int i = comets.size() - 1; i >= 0; i--) {
            Comet c = comets.get(i);
            if (c.warn > 0) {
                c.warn -= dt;
                continue;
            }
            c.x -= facing * c.vx * dt;
            c.y += c.vy * dt;
            if (offscreen(c.x, 60f)) {
                comets.remove(i);
                continue;
            }
            if (hits(c.x, c.y, 6 + SHIP_R - 1)) {
                hurt(2);
                puff(1, c.x, c.y);
            }
        }
    }

    private void updatePlanets(float dt) {
        for (int i = planets.size() - 1; i >= 0; i--) {
            Planet p = planets.get(i);
            p.x -= facing * scrollV * 0.85f * dt;
            if (p.x < -p.r - 20 || p.x > viewW + p.r + 80) {
                planets.remove(i);
                continue;
            }
            bump(p);
        }
    }

    /** Bumping a planet pushes the ship back softly and costs 1 coin. */
    void bump(Planet p) {
        float dx = shipX - p.x, dy = shipY - p.y;
        float d = (float) Math.hypot(dx, dy);
        float min = p.r + SHIP_R;
        if (d >= min) return;
        if (d < 0.01f) {
            dx = -1;
            dy = 0;
            d = 1;
        }
        float nx = dx / d, ny = dy / d;
        shipX += nx * (min - d);
        shipY += ny * (min - d);
        knockX = nx * 90f;
        knockY = ny * 90f;
        clampShip();
        if (invuln <= 0) {
            bumps++;
            hurt(1);
            puff(1, shipX - nx * SHIP_R, shipY - ny * SHIP_R);
        }
    }

    private void updateShots(float dt) {
        for (int i = shots.size() - 1; i >= 0; i--) {
            Shot s = shots.get(i);
            s.t += dt;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            boolean dead = s.x < -10 || s.x > viewW + 10 || s.y < -5 || s.y > 185 || s.t > 2f;
            if (!dead) dead = shotHits(s);
            if (dead) shots.remove(i);
        }
    }

    private boolean shotHits(Shot s) {
        for (Planet p : planets) if (Math.hypot(s.x - p.x, s.y - p.y) < p.r) return true;
        for (int i = meteors.size() - 1; i >= 0; i--) {
            Meteor m = meteors.get(i);
            if (Math.hypot(s.x - m.x, s.y - m.y) < m.r + 3) {
                breakMeteor(m);
                return true;
            }
        }
        for (int i = robots.size() - 1; i >= 0; i--) {
            Robot r = robots.get(i);
            if (Math.hypot(s.x - r.x, s.y - r.y) < 10) {
                r.hp--;
                r.hitT = 0.3f;
                if (r.hp <= 0) {
                    poof(r);
                    robotsPoofed++;
                    addCoins(2);
                    floatText(r.x, r.y - 4, "+2", 0xFFFFE14A);
                    robots.remove(i);
                } else {
                    sound(Game.S_BOING);
                    puff(1, r.x, r.y);
                }
                return true;
            }
        }
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            if (Math.hypot(s.x - b.x, s.y - b.y) < 6) {
                puff(1, b.x, b.y);
                bubbles.remove(i);
                return true;
            }
        }
        return false;
    }

    /** A big meteor splits into two small ones; a small one pops. Both give a coin. */
    void breakMeteor(Meteor m) {
        meteors.remove(m);
        meteorsBroken++;
        puff(0, m.x, m.y);
        sound(Game.S_STOMP);
        addCoins(1);
        floatText(m.x, m.y - 8, "+1", 0xFFFFE14A);
        if (m.big) {
            for (int i = 0; i < 2; i++) {
                Meteor c = new Meteor();
                c.big = false;
                c.r = 5f;
                c.x = m.x;
                c.y = m.y + (i == 0 ? -7 : 7);
                c.vx = m.vx + 6f;
                c.vy = (i == 0 ? -18f : 18f);
                c.spin = (rnd.nextFloat() - 0.5f) * 4f;
                meteors.add(c);
            }
        }
    }

    private void collectStars(float dt) {
        for (int i = stars.size() - 1; i >= 0; i--) {
            Star s = stars.get(i);
            s.t += dt;
            s.x -= facing * scrollV * dt;
            float dx = shipX - s.x, dy = shipY - s.y;
            float d = (float) Math.hypot(dx, dy);
            if (d < 30f && d > 0.1f && controllable()) { // a gentle magnet
                s.x += dx / d * 40f * dt;
                s.y += dy / d * 40f * dt;
            }
            if (d < 12f) {
                stars.remove(i);
                collectStar(s);
            } else if (offscreen(s.x, 20f)) {
                stars.remove(i);
            }
        }
    }

    private void collectStar(Star s) {
        starsGot++;
        addCoins(1);
        puff(1, s.x, s.y);
        if (!firstStar) {
            firstStar = true;
            word("STAR", "ESTRELLA");
        }
        if (starsGot == GOAL_STARS) {
            floatText(shipX, shipY - 18, "META!", 0xFF7CF0A0);
            talk(0, Lines.get("stage.space.we_collected_all_the_stars"));
        }
    }

    private void updatePowers(float dt) {
        for (int i = powers.size() - 1; i >= 0; i--) {
            Power p = powers.get(i);
            p.t += dt;
            p.x -= facing * scrollV * dt;
            if (hits(p.x, p.y, 12f)) {
                powers.remove(i);
                if (p.kind == 0) {
                    shieldT = 8f;
                    floatText(shipX, shipY - 18, "ESCUDO!", 0xFF8AE0FF);
                } else {
                    buddyOn = true;
                    buddyT = 15f;
                    buddyX = shipX;
                    buddyY = shipY + 17f;
                    floatText(shipX, shipY - 18, "NAVE AMIGA!", 0xFFFFA0F0);
                }
                sound(Game.S_WHOOSH);
                puff(1, p.x, p.y);
            } else if (offscreen(p.x, 20f)) {
                powers.remove(i);
            }
        }
    }

    // ---------------------------------------------------------------- effects and words

    void puff(int kind, float x, float y) {
        Puff p = new Puff();
        p.kind = kind;
        p.x = x;
        p.y = y;
        puffs.add(p);
    }

    void floatText(float x, float y, String text, int color) {
        Float2 f = new Float2();
        f.x = x;
        f.y = y;
        f.text = text;
        f.color = color;
        floats.add(f);
    }

    private void effects(float dt) {
        for (int i = puffs.size() - 1; i >= 0; i--) {
            Puff p = puffs.get(i);
            p.t += dt;
            if (p.t > 0.8f) puffs.remove(i);
        }
        for (int i = floats.size() - 1; i >= 0; i--) {
            Float2 f = floats.get(i);
            f.t += dt;
            f.y -= 12f * dt;
            if (f.t > 1.1f) floats.remove(i);
        }
    }

    void word(String en, String es) {
        pending.add(new String[]{en, es});
    }

    private void words(float dt) {
        wordT = Math.max(0, wordT - dt);
        wordCool = Math.max(0, wordCool - dt);
        if (wordT <= 0 && wordCool <= 0 && !pending.isEmpty()) {
            String[] w = pending.remove(0);
            wordEn = w[0];
            wordEs = w[1];
            wordT = 2.4f;
            wordCool = 2.7f;
            say("en", w[0]);
            say("es", w[1]);
        }
    }

    /** Radius of the small Earth that is left behind at the start of the trip (0 when it is gone). */
    float earthR() {
        if (phase == P_COUNT || phase == P_LIFT) return 0f;
        if (phase == P_OUT) return 70f / (1f + dist / 150f);
        return 0f;
    }

    float earthX() {
        return viewW * 0.25f - dist * 0.1f;
    }
}
