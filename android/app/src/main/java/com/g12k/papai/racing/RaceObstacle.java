package com.g12k.papai.racing;

/**
 * Something on the road that costs a few coins and a short stagger when touched. Each kind decides where it is over time,
 * which lanes it blocks, whether it is dangerous right now and how much it costs.
 */
public abstract class RaceObstacle {
    public enum Kind { CONE, SLOW_CAR, ANIMAL, LIGHT }

    /** Where it stands (at race time 0) and the wave it belongs to. */
    public final float x0;
    public final int wave;
    /** True once it cost the player (or the player was blinking): it never hits twice. */
    public boolean spent;

    RaceObstacle(float x0, int wave) {
        this.x0 = x0;
        this.wave = wave;
    }

    public abstract Kind kind();

    /** Coins lost on a hit (1 to 2). */
    public abstract int coinCost();

    /** The lane it is in at race time t, 0..2 (a crossing animal gives fractions). */
    public abstract float laneAt(float t);

    /** The lanes it blocks over the whole wave, as a bit mask (bit n is lane n). */
    public abstract int laneMask();

    /** Its position along the road at race time t. */
    public float xAt(float t) {
        return x0;
    }

    /** True when touching it costs something at race time t (a traffic light is only dangerous while red). */
    public boolean dangerousAt(float t) {
        return true;
    }

    /** Lets a crossing animal start walking when the player comes near. Returns true on the frame it starts. */
    boolean approach(float playerX, float t) {
        return false;
    }

    /** A static cone. */
    public static final class Cone extends RaceObstacle {
        private final int lane;

        Cone(float x, int lane, int wave) {
            super(x, wave);
            this.lane = lane;
        }

        @Override
        public Kind kind() {
            return Kind.CONE;
        }

        @Override
        public int coinCost() {
            return 1;
        }

        @Override
        public float laneAt(float t) {
            return lane;
        }

        @Override
        public int laneMask() {
            return 1 << lane;
        }
    }

    /** A slow car going the same way: the player catches up with it. */
    public static final class SlowCar extends RaceObstacle {
        public static final float SPEED = 30f;
        private final int lane;

        SlowCar(float x, int lane, int wave) {
            super(x, wave);
            this.lane = lane;
        }

        @Override
        public Kind kind() {
            return Kind.SLOW_CAR;
        }

        @Override
        public int coinCost() {
            return 2;
        }

        @Override
        public float laneAt(float t) {
            return lane;
        }

        @Override
        public int laneMask() {
            return 1 << lane;
        }

        @Override
        public float xAt(float t) {
            return x0 + SPEED * t;
        }
    }

    /** An animal that walks over to the next lane when the car comes near. */
    public static final class Animal extends RaceObstacle {
        public static final float WARN_DIST = 200f, CROSS_TIME = 2.0f;
        public final int animal;
        private final int from, to;
        private float start = -1f;

        Animal(float x, int from, int to, int animal, int wave) {
            super(x, wave);
            this.from = from;
            this.to = to;
            this.animal = animal;
        }

        @Override
        public Kind kind() {
            return Kind.ANIMAL;
        }

        @Override
        public int coinCost() {
            return 2;
        }

        @Override
        public float laneAt(float t) {
            if (start < 0f) return from;
            float k = Math.min(1f, (t - start) / CROSS_TIME);
            return from + (to - from) * k;
        }

        @Override
        public int laneMask() {
            return (1 << from) | (1 << to);
        }

        public boolean crossing() {
            return start >= 0f;
        }

        @Override
        boolean approach(float playerX, float t) {
            if (start >= 0f || x0 - playerX > WARN_DIST) return false;
            start = t;
            return true;
        }
    }

    /** A traffic light that blocks its lane while it is red. */
    public static final class Light extends RaceObstacle {
        public static final float PERIOD = 5f, RED = 2.6f;
        private final int lane;
        private final float phase;

        Light(float x, int lane, float phase, int wave) {
            super(x, wave);
            this.lane = lane;
            this.phase = phase;
        }

        @Override
        public Kind kind() {
            return Kind.LIGHT;
        }

        @Override
        public int coinCost() {
            return 1;
        }

        @Override
        public float laneAt(float t) {
            return lane;
        }

        @Override
        public int laneMask() {
            return 1 << lane;
        }

        @Override
        public boolean dangerousAt(float t) {
            return redAt(t);
        }

        public boolean redAt(float t) {
            return (t + phase) % PERIOD < RED;
        }
    }
}
