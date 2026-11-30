package com.g12k.papai;

/**
 * Counting the cars by tapping them while the pair waits at the curb: every tap on a car that was not counted yet gives the next
 * number (the voice says it, the car wears it). Pure rules, no Android classes. Counting is play, never a duty: a missed car
 * costs nothing and the walking man rules stay as they were. A small forgiving box around every car, in both lanes.
 */
final class CarCounter {
    /** Taps below this line belong to the buttons, not to the cars. */
    static final float AREA_BOTTOM = 146f;
    static final float PAD_X = 10f, TOP_PAD = 8f, HINT_AFTER = 3f;
    static final float[] HEIGHT = {30f, 26f, 28f, 32f, 24f, 42f};

    int count;
    /** Seconds since the last counted car (or since the street started). */
    float since;

    /** Starts a new street: the count goes back to zero. */
    void reset() {
        count = 0;
        since = 0f;
    }

    void tick(float dt) {
        since += dt;
    }

    /** Where the wheels of a lane stand. */
    static float base(int lane) {
        return lane == 0 ? TrafficLightTraffic.NEAR_BASE : TrafficLightTraffic.FAR_BASE;
    }

    /** True when the point is on the car or close around it. */
    static boolean onCar(TrafficLightTraffic.Car c, float x, float y) {
        float b = base(c.lane), h = HEIGHT[c.kind];
        return x >= c.lo() - PAD_X && x <= c.hi() + PAD_X && y >= b - h - TOP_PAD && y <= b + 6f;
    }

    /** A tap. Returns the car counted (its number is count), or null when no new car was hit. */
    TrafficLightTraffic.Car tap(TrafficLightTraffic traffic, float x, float y) {
        TrafficLightTraffic.Car best = null;
        float bestD = Float.MAX_VALUE;
        for (TrafficLightTraffic.Car c : traffic.cars) {
            if (c.tapped || !onCar(c, x, y)) continue;
            float d = Math.abs((c.lo() + c.hi()) / 2f - x) - (c.lane == 0 ? 1000f : 0f); // the near lane is drawn on top
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        if (best != null) {
            best.tapped = true;
            best.number = ++count;
            since = 0f;
        }
        return best;
    }

    /** The car the hint hand points at: the nearest car to the zebra that was not counted, once the child waited a while. */
    TrafficLightTraffic.Car hint(TrafficLightTraffic traffic) {
        if (since < HINT_AFTER) return null;
        TrafficLightTraffic.Car best = null;
        float bestD = Float.MAX_VALUE;
        for (TrafficLightTraffic.Car c : traffic.cars) {
            if (c.tapped) continue;
            float cx = (c.lo() + c.hi()) / 2f;
            if (cx < 6f || cx > traffic.viewW - 6f) continue;
            float d = Math.abs(cx - traffic.zebraX);
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }
}
