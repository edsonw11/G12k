package com.g12k.papai;

/**
 * Which windows of a building are lit. Pure and deterministic: a window is lit or dark by a fixed hash of its building seed,
 * column and row, so it never flickers while the building scrolls. At night one small group of windows may change state, and
 * only once per EVENT_EVERY seconds for the whole screen (never a shimmering).
 */
final class WindowLights {
    /** Seconds between two night events (one change moment on the whole screen is at least 0.85 times this). */
    static final float EVENT_EVERY = 12f;
    /** The event happens in the first part of its period, so two events are never closer than 0.85 periods. */
    private static final float JITTER = 0.15f;
    /** How many windows share an event target: about one window in MODULUS flips at an event. */
    private static final int MODULUS = 40;

    private WindowLights() {
    }

    static int hash(int a, int b, int c) {
        int h = a * 0x9E3779B1 + b * 0x85EBCA6B + c * 0xC2B2AE35;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 13;
        return h & 0x7FFFFFFF;
    }

    /** The fixed state of a window (the same by day and by night, so the blend between chapters never pops): a bit more than half are lit. */
    static boolean base(int seed, int col, int row) {
        return hash(seed, col, row) % 100 < 58;
    }

    /** The moment of event k, in seconds. */
    static float eventTime(int k) {
        return k * EVENT_EVERY + (hash(k, 91, 5) % 1000) / 1000f * JITTER * EVENT_EVERY;
    }

    /** The last event that already happened at time t, or -1 before the first. */
    static int currentEvent(float t) {
        if (t < 0f) return -1;
        int k = (int) Math.floor(t / EVENT_EVERY);
        return t >= eventTime(k) ? k : k - 1;
    }

    /** The state of a window at time t (seconds). By day it never changes. */
    static boolean lit(int seed, int col, int row, boolean night, float t) {
        boolean on = base(seed, col, row);
        if (!night) return on;
        int k = currentEvent(t);
        if (k < 0) return on;
        boolean target = hash(seed, col, row) % MODULUS == hash(k, 17, 3) % MODULUS;
        return target ? !on : on;
    }
}
