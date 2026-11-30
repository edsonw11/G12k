package com.g12k.papai;

import java.util.Random;

/**
 * The happy things of the morning room: little birds that fly across the room, the sun in the window and the stopped clock.
 * Every tap on one gives a joy (a chirp, a sparkle). The screen needs JOY_GOAL joys before the boy finishes his cheer, so there
 * is always something to tap while the boy stretches and jumps. Pure rules, no Android classes.
 */
final class WakeFriends {
    static final int BIRD = 0, JOY_GOAL = 3;
    static final float CLOCK_COOLDOWN = 0.8f, SUN_COOLDOWN = 1.0f, SPAWN_EVERY = 1.6f, BIRD_R = 16f, SPOT_R = 22f;
    static final int NONE = -1, TAP_BIRD = 0, TAP_SUN = 1, TAP_CLOCK = 2;

    final TapTargets birds;
    private final Random rnd;
    private final float left, right;
    int joys;
    boolean active;
    float spawnT = 0.5f, clockCool, sunCool;

    WakeFriends(Random rnd, float left, float right) {
        this.rnd = rnd;
        this.left = left;
        this.right = right;
        this.birds = new TapTargets(left, right);
    }

    void tick(float dt) {
        clockCool = Math.max(0f, clockCool - dt);
        sunCool = Math.max(0f, sunCool - dt);
        birds.tick(dt);
        if (!active) return;
        spawnT -= dt;
        if (spawnT <= 0f && birds.live() < 2) {
            spawnT = SPAWN_EVERY;
            boolean fromLeft = rnd.nextBoolean();
            float speed = 24f + rnd.nextFloat() * 10f;
            birds.add(BIRD, fromLeft ? left - 10f : right + 10f, 44f + rnd.nextFloat() * 56f, fromLeft ? speed : -speed, 0f, 14f, 4f, 5f, rnd.nextFloat() * 6f);
        }
    }

    /** A tap. clockOn and sunOn tell which of the two fixed friends may be tapped now. Returns what it hit, or NONE. */
    int tap(float x, float y, boolean clockOn, float cx, float cy, boolean sunOn, float sx, float sy) {
        if (active && birds.tap(x, y, BIRD_R) != null) {
            joys++;
            return TAP_BIRD;
        }
        if (sunOn && sunCool <= 0f && near(x, y, sx, sy)) {
            sunCool = SUN_COOLDOWN;
            joys++;
            return TAP_SUN;
        }
        if (clockOn && clockCool <= 0f && near(x, y, cx, cy)) {
            clockCool = CLOCK_COOLDOWN;
            joys++;
            return TAP_CLOCK;
        }
        return NONE;
    }

    private static boolean near(float x, float y, float tx, float ty) {
        float dx = x - tx, dy = y - ty;
        return dx * dx + dy * dy <= SPOT_R * SPOT_R;
    }

    boolean enough() {
        return joys >= JOY_GOAL;
    }

    /** 0..1 of the goal. */
    float fraction() {
        return Math.min(1f, joys / (float) JOY_GOAL);
    }

    /** The help of the tests: one joy without a finger. */
    void help() {
        joys++;
        birds.popOne();
    }

    /** Where the hint hand points: the first live bird, or null. */
    float[] hint() {
        TapTargets.Target t = birds.first();
        return t == null ? null : new float[]{t.x, t.yNow()};
    }
}
