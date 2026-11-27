package com.g12k.papai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * The Moon: the family's rocket lands (flames, dust, the door opens), then everybody walks on the Moon in astronaut suits
 * (side view, scrolling right). The fun is LOW GRAVITY: one tap makes a very high jump and a slow floating fall, with dust
 * puffs when landing, and boot prints stay on the ground. Craters (jump over or slide in, climb out slowly, costs 1 coin),
 * low floating meteors (jump over, cost 1 coin), moon rocks, crystals and floating stars to collect, a friendly alien in a
 * crater who gives a star, a lunar rover to ride (tap it: everybody hops in and it bounces over the craters at speed) and a
 * flag to plant near the end (tap: a colorful flag with a star, a reward once). At the end everybody walks into the rocket,
 * counts "3, 2, 1!" and it flies away toward the Earth. No game over: a child who does nothing walks by himself, the
 * rover and the flag start by themselves after a few seconds and, after some idle seconds, hops help over the hazards.
 */
final class MoonStage extends Stage {
    static final float LENGTH = 2540f;
    static final float ROCKET_X = 44f, ROCKET2_X = LENGTH;
    static final float ALIEN_X = 330f, ROVER_X = 480f, TRUCK_X = 1120f, FLAG_X = 2300f;
    static final float WALK = 26f, RIDE_SPEED = 88f, TRUCK_SPEED = 100f;
    /** The moon truck jumps high over craters (about 40 px, 2 s in the air). */
    static final float TRUCK_HOP_V = 90f, TRUCK_G_UP = 100f, TRUCK_G_DOWN = 55f, TRUCK_T = 11f;
    /** Vehicles. */
    static final int ROVER = 0, TRUCK = 1;
    /** Low gravity: a high jump (about 65 px), a fast rise and a slow floating fall (about 2.8 s in the air). */
    static final float JUMP_V = 120f, G_UP = 110f, G_DOWN = 42f;
    /** The rover hop over craters. */
    static final float RHOP_V = 75f, RHOP_G = 160f;
    static final float LAND_T = 4.6f, CLIMB_T = 2.4f, PIT = 11f, RIDE_T = 6f;
    static final float HELP_IDLE = 6f, ROVER_WAIT_T = 3.5f, FLAG_WAIT_T = 4f, PLANT_T = 2.4f;
    static final float BLINK = 1.3f, LIFT_T = 4f;
    static final float EARTH_JUMP = 0.6f;
    /** Phases. */
    static final int LANDING = 0, WALKING = 1, ROVER_WAIT = 2, RIDING = 3, FLAG_WAIT = 4, PLANTING = 5, COUNT = 6, LIFTOFF = 7;
    /** Item kinds. */
    static final int ROCK = 0, CRYSTAL = 1, STAR = 2;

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

    static final class Puff {
        float x, y, vx, vy, t, r;
    }

    static final class Pop {
        float x, y, t;
        String text;
        boolean sparkle;
    }

    final List<Crater> craters = new ArrayList<>();
    final List<Meteor> meteors = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    final List<Puff> puffs = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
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
    // the rover
    float roverX = ROVER_X;
    boolean roverUsed, truckUsed;
    float truckX = TRUCK_X;
    int vehicle = ROVER;
    boolean saidTruck;
    float rideT, rideFrom, rh, rvy;
    boolean rAir;
    // the flag
    boolean flagUp, flagDone;
    int flagRewards;
    float flagHeight;
    // the alien
    boolean alienGave;
    float alienBob;
    // the end
    float countT, liftT;
    int countNum = 3;
    boolean inRocket;
    // words and talk
    final ArrayDeque<String[]> wordQueue = new ArrayDeque<>();
    String wordEn = "", wordEs = "";
    float wordTime;
    boolean saidRocket, saidMoon, saidAstronaut, saidEarth, saidRock, saidStar, saidCrater, saidSpace, saidRover, saidFlag;
    boolean saidLanded, saidTouch, saidMeteor, saidAlien;
    boolean touching;
    // the last frames of lift (lag of the companions): x offset and height of the boy
    final float[] histH = new float[24];
    int histI;

    MoonStage(Game game, long seed) {
        super(game, seed);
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

    private boolean inZone(float a, float b) {
        return b + 12 > ALIEN_X - 80 && a < ALIEN_X + 80 || b + 12 > ROVER_X - 60 && a < ROVER_X + 80 || b + 12 > TRUCK_X - 60 && a < TRUCK_X + 80;
    }

    private void build() {
        float px = 150;
        while (px < FLAG_X - 120) {
            float d = px / FLAG_X;
            boolean meteor = rnd.nextFloat() < 0.15f + 0.35f * d;
            float w = meteor ? 8 : 26 + 14 * d + rnd.nextInt(7);
            if (inZone(px, px + w)) {
                px += 40;
                continue;
            }
            if (meteor) {
                Meteor m = new Meteor();
                m.x = px + 4;
                m.hover = 8 + rnd.nextInt(7);
                m.ph = rnd.nextFloat() * 6;
                meteors.add(m);
                addStar(px + 4, 38 + rnd.nextInt(14));
            } else {
                Crater c = new Crater();
                c.x0 = px;
                c.x1 = px + w;
                craters.add(c);
                float mid = px + w / 2;
                addStar(mid - 12, 34);
                addStar(mid, 48 + rnd.nextInt(8));
                addStar(mid + 12, 34);
            }
            px += w + 95 - 25 * d + rnd.nextInt(40);
        }
        // moon rocks and crystals on the ground, away from craters
        for (float gx = 90; gx < FLAG_X - 60; gx += 45 + rnd.nextInt(60)) {
            if (inCrater(gx, 14) || nearMeteor(gx, 14)) continue;
            Item it = new Item();
            it.x = gx;
            it.kind = rnd.nextInt(4) == 0 ? CRYSTAL : ROCK;
            it.variant = rnd.nextInt(6);
            items.add(it);
        }
        // a few free floating stars
        for (float gx = 200; gx < FLAG_X - 100; gx += 140 + rnd.nextInt(120)) {
            addStar(gx, 36 + rnd.nextInt(34));
        }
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
        if (phase != LANDING && time > LAND_T) return 0;
        float p = Math.min(1, time / 3.4f);
        return -(1 - p) * (1 - p) * 240f;
    }

    float rocket0Flame() {
        if (time >= 3.4f) return time < 3.7f ? 0.3f : 0;
        float p = time / 3.4f;
        return 1 - 0.6f * p;
    }

    float rocket0Door() {
        return Math.max(0, Math.min(1, (time - 3.7f) / 0.7f));
    }

    /** The second rocket (the way home): door open when the family is near. */
    float rocket2Door() {
        return Math.max(0, Math.min(1, (x - (ROCKET2_X - 90)) / 50f));
    }

    float rocket2OffY() {
        return phase == LIFTOFF ? -18f * liftT * liftT : 0;
    }

    float rocket2OffX() {
        return phase == LIFTOFF ? -14f * liftT * liftT : 0;
    }

    float rocket2Flame() {
        if (phase == COUNT) return countT > 3.3f ? 0.35f : 0;
        if (phase == LIFTOFF) return Math.min(1, 0.6f + liftT);
        return 0;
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

    void jump() {
        vy = JUMP_V;
        air = true;
        airTime = 0;
        jumps++;
        sound(Game.S_JUMP);
        dust(x, 4, 4);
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
        talk(1, vehicle == TRUCK ? "VAMOS, PICAPE!" : "VRUUUM!");
        pop(vehicleStart(), 70, "VRUUM!", true);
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

    void dust(float wx, int count, float spread) {
        for (int i = 0; i < count; i++) {
            Puff p = new Puff();
            p.x = wx + (rnd.nextFloat() - 0.5f) * spread;
            p.y = 0;
            p.vx = (rnd.nextFloat() - 0.5f) * 36;
            p.vy = 6 + rnd.nextFloat() * 14;
            p.r = 1.5f + rnd.nextFloat() * 2.5f;
            puffs.add(p);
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
        wordTime = 2.8f;
        say("en", wordEn);
        say("es", wordEs);
    }

    private void collect(float baseH) {
        for (Item it : items) {
            if (it.taken) continue;
            float dx = Math.abs(x - it.x);
            boolean got;
            if (it.kind == STAR) got = dx < 10 && Math.abs(baseH + 14 - it.h) < 17;
            else got = dx < 8 && baseH < 14;
            if (!got) continue;
            it.taken = true;
            collected++;
            addCoins(1);
            pop(it.x, 120 - Math.min(60, it.h), "+1", true);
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
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            p.y -= 14 * dt;
            if (p.t > 1.2f) pops.remove(i);
        }
        for (Meteor m : meteors) if (m.hit) m.hitT += dt;
        // the alien peeks out when the family comes near, waves and gives a star
        float near = Math.abs(x - ALIEN_X);
        float target = near < 110 ? 1 : 0;
        alienBob += (target - alienBob) * Math.min(1, dt * 4);
        if (!alienGave && near < 24 && phase == WALKING) {
            alienGave = true;
            addCoins(1);
            sound(Game.S_UNLOCK);
            pop(ALIEN_X, 96, "+1 STAR", true);
            talk(1, "OLHA UM ALIENÍGENA!");
        }
    }

    private void tickLanding(float dt) {
        if (!saidRocket && time > 0.6f) {
            saidRocket = true;
            word("ROCKET", "COHETE");
            sound(Game.S_WHOOSH);
        }
        if (!saidTouch && time >= 3.4f) {
            saidTouch = true;
            sound(Game.S_BUMP);
            dust(ROCKET_X, 14, 40);
            dust(ROCKET_X - 10, 6, 20);
        }
        if (time > 3.4f && time < 3.9f && rnd.nextFloat() < 0.5f) dust(ROCKET_X, 1, 30);
        if (time >= LAND_T) {
            phase = WALKING;
            phaseT = 0;
            idle = 0;
            sound(Game.S_UNLOCK);
            talk(0, "ESTAMOS NA LUA!");
            if (game.companion == Game.C_TRIO) talk(2, "QUE LINDO!");
            word("MOON", "LUNA");
        }
    }

    private void tickWalking(float dt) {
        if (climbT > 0) {
            climbT -= dt;
            float p = 1 - Math.max(0, climbT) / CLIMB_T;
            x = climbFrom + (climbTo - climbFrom) * p;
            pit = PIT * (p < 0.12f ? p / 0.12f : 1 - (p - 0.12f) / 0.88f);
            if (climbT <= 0) {
                pit = 0;
                blink = 0.8f;
                sound(Game.S_BOING);
                dust(x, 6, 10);
            }
        } else {
            x += WALK * dt;
            if (air) {
                airTime += dt;
                h += vy * dt;
                vy -= (vy > 0 ? G_UP : G_DOWN) * dt;
                maxHeight = Math.max(maxHeight, h);
                if (h <= 0) land();
            } else if (idle > HELP_IDLE) {
                float d = hazardAhead(24);
                if (d >= 0) jump();
            }
            if (!air) {
                Crater c = craterAt(x);
                if (c != null) fallIn(c);
            }
            hitMeteors();
            collect(h);
            if (!air && climbT <= 0) {
                footAcc += WALK * dt;
                if (footAcc >= 12) {
                    footAcc = 0;
                    prints.add(new float[]{x, prints.size() % 2});
                }
            }
        }
        triggers();
        // the stops: the rover, the flag, the rocket
        if (climbT <= 0 && !air) {
            if (!roverUsed && x >= ROVER_X - 28) {
                vehicle = ROVER;
                phase = ROVER_WAIT;
                phaseT = 0;
                if (!saidRover) {
                    saidRover = true;
                    talk(0, "UM CARRO LUNAR! TOCA NELE!");
                    sound(Game.S_BEEP);
                }
            } else if (roverUsed && !truckUsed && x >= TRUCK_X - 28) {
                vehicle = TRUCK;
                phase = ROVER_WAIT;
                phaseT = 0;
                if (!saidTruck) {
                    saidTruck = true;
                    talk(0, "OLHA UMA PICAPE LUNAR! TOCA!");
                    word("MOON TRUCK", "CAMIONETA LUNAR");
                    sound(Game.S_BEEP);
                }
            } else if (!flagDone && x >= FLAG_X - 18) {
                phase = FLAG_WAIT;
                phaseT = 0;
                talk(0, "VAMOS PLANTAR A BANDEIRA!");
                sound(Game.S_BEEP);
            } else if (flagDone && x >= ROCKET2_X - 30) {
                phase = COUNT;
                phaseT = 0;
                countT = 0;
                countNum = 3;
                talk(0, "VOLTAMOS PRO FOGUETE!");
                say("pt", "TRÊS, DOIS, UM!");
                say("en", "THREE, TWO, ONE!");
                say("es", "TRES, DOS, UNO!");
            }
        }
    }

    private void land() {
        h = 0;
        vy = 0;
        air = false;
        landings++;
        lastAirTime = airTime;
        sound(Game.S_BOING);
        dust(x, 7, 12);
    }

    private void fallIn(Crater c) {
        craterHits++;
        if (game.coins > 0) addCoins(-1);
        sound(Game.S_BUMP);
        pop(x, 90, "-1", false);
        talk(1, "UI! QUE FUNDO!");
        dust(x, 6, 14);
        climbFrom = x;
        climbTo = c.x1 + 4;
        climbT = CLIMB_T;
        pit = 0;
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
                talk(1, saidMeteor ? "UI!" : "UM METEORO!");
                saidMeteor = true;
                dust(m.x, 4, 8);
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
            talk(1, "OLHA A TERRA LÁ LONGE!");
            word("EARTH", "TIERRA");
        }
        if (!saidCrater && !craters.isEmpty() && craters.get(0).x0 - x < 110) {
            saidCrater = true;
            word("CRATER", "CRÁTER");
        }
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
                dust(x, 4, 18);
            }
        } else if (hazardAhead(30) >= 0 && hazardAheadIsCrater()) {
            rvy = truck ? TRUCK_HOP_V : RHOP_V;
            rAir = true;
            sound(Game.S_BOING);
        }
        h = rh;
        collect(rh);
        if (rideT > 0.6f && rideT % 0.25f < dt) dust(x - 20, 2, 6);
        float limit = truck ? FLAG_X - 40 : TRUCK_X - 40;
        if (rideT >= (truck ? TRUCK_T : RIDE_T) || x >= limit) endRide();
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
        sound(Game.S_BOING);
        talk(0, vehicle == TRUCK ? "QUE PICAPE LEGAL!" : "QUE PASSEIO!");
        dust(x, 6, 12);
    }

    private void tickFlagWait(float dt) {
        if (phaseT > FLAG_WAIT_T) plant();
    }

    private void tickPlanting(float dt) {
        flagHeight = Math.min(1, Math.max(0, (phaseT - 0.5f) / 1.1f));
        if (phaseT > 1.6f && !flagUp) {
            flagUp = true;
            flagRewards++;
            addCoins(3);
            sound(Game.S_HOORAY);
            pop(FLAG_X, 70, "+3", true);
            talk(1, "A LUA É NOSSA!");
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
        if (countT < 0.8f) {
            x = x + (ROCKET2_X - x) * Math.min(1, dt * 4);
            return;
        }
        inRocket = true;
        int n = 3 - (int) ((countT - 0.8f) / 1.1f);
        if (n != countNum && n >= 1) {
            countNum = n;
            sound(Game.S_BEEP);
        }
        if (countT >= 0.8f + 3 * 1.1f) {
            phase = LIFTOFF;
            phaseT = 0;
            liftT = 0;
            sound(Game.S_GO);
            sound(Game.S_WHOOSH);
            talk(0, "ATÉ A PRÓXIMA, LUA!");
        }
    }

    private void tickLiftoff(float dt) {
        liftT += dt;
        if (!saidSpace && liftT > 0.4f) {
            saidSpace = true;
            word("SPACE", "ESPACIO");
        }
        if (liftT > 1.5f && liftT - dt <= 1.5f) sound(Game.S_WHOOSH);
        if (liftT >= LIFT_T) finish();
    }

    /** Which frame the walking astronauts show (0 stand, 1, 2). */
    int walkFrame() {
        if (phase != WALKING || air || climbT > 0) return 0;
        return 1 + ((int) (time * 5)) % 2;
    }

    boolean showHint() {
        if (phase == ROVER_WAIT || phase == FLAG_WAIT) return true;
        if (phase != WALKING || air || climbT > 0) return false;
        float d = hazardAhead(80);
        return d >= 0 && (jumps == 0 || idle > 4);
    }
}
