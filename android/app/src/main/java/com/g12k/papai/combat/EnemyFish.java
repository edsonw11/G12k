package com.g12k.papai.combat;

import java.util.Random;

/**
 * A small hostile fish that swims at the boy. Its wobble and pace come from its seed only, so the same seed always swims the
 * same way. A harpoon hit makes it flip away (comic spin, no harm done). No Android classes.
 */
public final class EnemyFish {
    public enum State { SWIMMING, FLIPPED, GONE }

    public static final float HALF_W = 7f, HALF_H = 6f, FLIP_TIME = 1.1f, GONE_BEHIND = 220f;

    private final float speed, amp, freq, phase, chase;
    private float x, y, t, flipT, angle;
    private State state = State.SWIMMING;

    public EnemyFish(long seed, float x, float y) {
        Random r = new Random(seed);
        this.speed = 16f + r.nextFloat() * 10f;
        this.amp = 6f + r.nextFloat() * 8f;
        this.freq = 1.4f + r.nextFloat() * 1.4f;
        this.phase = r.nextFloat() * 6.28f;
        this.chase = 6f + r.nextFloat() * 6f;
        this.x = x;
        this.y = y;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public State state() {
        return state;
    }

    public boolean gone() {
        return state == State.GONE;
    }

    /** Spin angle in radians while flipped. */
    public float angle() {
        return angle;
    }

    /** Swims left at the boy and drifts toward his depth; once past him it just keeps going. */
    public void update(float dt, float targetX, float targetY) {
        t += dt;
        switch (state) {
            case SWIMMING:
                x -= speed * dt;
                float want = x > targetX ? targetY - y : 0f;
                y += Math.max(-chase, Math.min(chase, want)) * dt + (float) Math.cos(t * freq + phase) * amp * freq * 0.25f * dt;
                if (x < targetX - GONE_BEHIND) state = State.GONE;
                break;
            case FLIPPED:
                flipT += dt;
                angle += 11f * dt;
                x += 60f * dt;
                y -= (40f - flipT * 30f) * dt;
                if (flipT >= FLIP_TIME) state = State.GONE;
                break;
            default:
                break;
        }
    }

    /** A harpoon hit: true when it flipped (a fish already flipped or gone ignores it). */
    public boolean flip() {
        if (state != State.SWIMMING) return false;
        state = State.FLIPPED;
        return true;
    }

    public boolean touches(float px, float py, float halfW, float halfH) {
        return state == State.SWIMMING && Math.abs(x - px) < HALF_W + halfW && Math.abs(y - py) < HALF_H + halfH;
    }
}
