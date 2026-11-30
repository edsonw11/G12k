package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The cars of the crossing (no Android classes). Lane 0 is the near lane (cars come from the left and drive right),
 * lane 1 the far lane (from the right, driving left). Cars brake for the stop line when the light is not green, queue
 * behind each other and count when their front passes the middle of the zebra.
 */
final class TrafficLightTraffic {
    static final int CAR = 0, HATCH = 1, PICKUP = 2, VAN = 3, MOTO = 4, BUS = 5, KINDS = 6;
    static final float[] LEN = {34, 28, 38, 36, 20, 66};
    static final float ZEBRA_HALF = 18, STOP_GAP = 5, QUEUE_GAP = 6, BRAKE = 3.2f;
    static final int MAX_PER_LANE = 5;
    /** Where the wheels of the far and the near lane stand on the screen. */
    static final float FAR_BASE = 113, NEAR_BASE = 138;

    static final class Car {
        int kind, lane, color;
        /** The front bumper. */
        float x;
        float speed, v, wheel, honk;
        boolean counted;
        /** Tapped by the child (the counting game) and the number it got. */
        boolean tapped;
        int number;

        int dir() {
            return lane == 0 ? 1 : -1;
        }

        float len() {
            return LEN[kind];
        }

        /** The two ends of the body, low and high x. */
        float lo() {
            return lane == 0 ? x - len() : x;
        }

        float hi() {
            return lane == 0 ? x : x + len();
        }
    }

    final List<Car> cars = new ArrayList<>();
    private final Random rnd;
    final float viewW, zebraX;
    int lanes = 1;
    boolean busComing;
    final float[] spawnIn = new float[2];
    /** Cars that passed the zebra in the last tick (for honks and the counter). */
    final List<Car> passed = new ArrayList<>();
    boolean spawnOn = true;

    TrafficLightTraffic(Random rnd, float viewW) {
        this.rnd = rnd;
        this.viewW = viewW;
        this.zebraX = Math.round(viewW / 2f);
        setRound(0);
    }

    /** Round 0: one lane; round 1: two lanes and the school bus; round 2: two lanes, the bus and busier traffic. */
    void setRound(int round) {
        cars.clear();
        lanes = round == 0 ? 1 : 2;
        busComing = round >= 1;
        spawnIn[0] = 0.4f;
        spawnIn[1] = 1.4f;
        // a few cars already on the street so it is alive at once
        Car a = make(rnd.nextBoolean() ? CAR : HATCH, 0);
        a.x = zebraX - 70;
        cars.add(a);
        if (lanes > 1) {
            Car b = make(PICKUP, 1);
            b.x = zebraX + 60;
            cars.add(b);
        }
    }

    private float gapAfter(int round) {
        return round == 0 ? 1.6f + rnd.nextFloat() * 1.6f : 1.1f + rnd.nextFloat() * 1.4f;
    }

    Car make(int kind, int lane) {
        Car c = new Car();
        c.kind = kind;
        c.lane = lane;
        c.color = rnd.nextInt(6);
        c.speed = kind == BUS ? 44 : kind == MOTO ? 82 : 56 + rnd.nextFloat() * 20;
        c.v = c.speed;
        c.x = lane == 0 ? -8 : viewW + 8;
        return c;
    }

    private int pickKind() {
        int r = rnd.nextInt(10);
        if (r < 3) return CAR;
        if (r < 5) return HATCH;
        if (r < 7) return PICKUP;
        if (r < 8) return VAN;
        return MOTO;
    }

    /** Where the front of a car of that lane must stop. */
    float stopX(int lane) {
        return lane == 0 ? zebraX - ZEBRA_HALF - STOP_GAP : zebraX + ZEBRA_HALF + STOP_GAP;
    }

    /** One frame. light is TrafficLightRules.light. Fills `passed` and returns how many cars passed the zebra. */
    int tick(float dt, int light, int round) {
        passed.clear();
        if (spawnOn) spawn(dt, round);
        for (Car c : cars) move(c, dt, light);
        for (int i = cars.size() - 1; i >= 0; i--) {
            Car c = cars.get(i);
            if (c.honk > 0) c.honk -= dt;
            if (c.lane == 0 ? c.lo() > viewW + 20 : c.hi() < -20) cars.remove(i);
        }
        return passed.size();
    }

    private void spawn(float dt, int round) {
        for (int lane = 0; lane < lanes; lane++) {
            spawnIn[lane] -= dt;
            if (spawnIn[lane] > 0) continue;
            Car last = lastIn(lane);
            int count = countIn(lane);
            boolean room = last == null || (lane == 0 ? last.lo() > 14 : last.hi() < viewW - 14);
            if (!room || count >= MAX_PER_LANE) {
                spawnIn[lane] = 0.3f;
                continue;
            }
            int kind = pickKind();
            if (busComing && lane == 1) { // the school bus comes once per round, in the far lane
                kind = BUS;
                busComing = false;
            }
            Car c = make(kind, lane);
            c.x = lane == 0 ? -8 : viewW + 8;
            cars.add(c);
            spawnIn[lane] = gapAfter(round);
        }
    }

    private Car lastIn(int lane) {
        Car best = null;
        for (Car c : cars) {
            if (c.lane != lane) continue;
            if (best == null || (lane == 0 ? c.x < best.x : c.x > best.x)) best = c;
        }
        return best;
    }

    private int countIn(int lane) {
        int n = 0;
        for (Car c : cars) if (c.lane == lane) n++;
        return n;
    }

    /** The car right ahead in the same lane, or null. */
    Car ahead(Car me) {
        Car best = null;
        for (Car c : cars) {
            if (c == me || c.lane != me.lane) continue;
            boolean in = me.lane == 0 ? c.x > me.x : c.x < me.x;
            if (in && (best == null || Math.abs(c.x - me.x) < Math.abs(best.x - me.x))) best = c;
        }
        return best;
    }

    /** True when this car should stop at the line: red or the walking man, or yellow far enough to brake. */
    boolean mustStop(Car c, int light) {
        if (light == TrafficLightRules.CAR_GREEN) return false;
        float d = (stopX(c.lane) - c.x) * c.dir();
        if (light == TrafficLightRules.CAR_YELLOW) return d > 10;
        return d >= -1;
    }

    private void move(Car c, float dt, int light) {
        int dir = c.dir();
        float room = Float.MAX_VALUE;
        if (mustStop(c, light)) room = (stopX(c.lane) - c.x) * dir;
        Car a = ahead(c);
        if (a != null) {
            float rear = dir > 0 ? a.lo() : a.hi();
            room = Math.min(room, (rear - c.x) * dir - QUEUE_GAP);
        }
        float target = room == Float.MAX_VALUE ? c.speed : Math.max(0, Math.min(c.speed, room * BRAKE));
        c.v += (target - c.v) * Math.min(1f, dt * 4f);
        if (c.v < 0.5f && target == 0) c.v = 0;
        float step = c.v * dt;
        if (room != Float.MAX_VALUE) step = Math.min(step, Math.max(0, room));
        float before = c.x;
        c.x += dir * step;
        c.wheel += step;
        if (!c.counted && (before - zebraX) * dir < 0 && (c.x - zebraX) * dir >= 0) {
            c.counted = true;
            passed.add(c);
        }
    }

    /** No car body on the zebra. */
    boolean zebraClear() {
        for (Car c : cars) if (c.hi() > zebraX - ZEBRA_HALF - 1 && c.lo() < zebraX + ZEBRA_HALF + 1) return false;
        return true;
    }

    /** The car nearest to the zebra honks (after a GO on red). Returns it, or null. */
    Car honkNearest() {
        Car best = null;
        for (Car c : cars) {
            float d = Math.abs((c.lo() + c.hi()) / 2 - zebraX);
            if (best == null || d < Math.abs((best.lo() + best.hi()) / 2 - zebraX)) best = c;
        }
        if (best != null) best.honk = 1f;
        return best;
    }

    boolean moving() {
        for (Car c : cars) if (c.v > 5) return true;
        return false;
    }
}
