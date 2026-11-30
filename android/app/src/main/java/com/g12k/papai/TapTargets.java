package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Small things that drift across a screen and pop when the child taps them (birds, fish, gulls, bubbles). Pure rules, no
 * Android classes: motion, lifetime, the forgiving hit test and the pop timer. What spawns them and what a pop gives is the
 * business of the screen that owns the group. A tap near a target always pops the nearest one, so a small finger never misses.
 */
final class TapTargets {
    static final float POP_TIME = 0.45f;

    /** One drifting thing. y is the baseline, bob is added by yNow(). */
    static final class Target {
        float x, y, vx, vy, age, life, popT, bobAmp, bobSpeed, phase;
        int kind;
        boolean popped;

        float yNow() {
            return y + (float) Math.sin(age * bobSpeed + phase) * bobAmp;
        }

        /** 0..1 along the pop animation, 0 while alive. */
        float pop() {
            return popped ? Math.min(1f, popT / POP_TIME) : 0f;
        }
    }

    final List<Target> items = new ArrayList<>();
    final float minX, maxX;
    int popCount;

    TapTargets(float minX, float maxX) {
        this.minX = minX;
        this.maxX = maxX;
    }

    Target add(int kind, float x, float y, float vx, float vy, float life, float bobAmp, float bobSpeed, float phase) {
        Target t = new Target();
        t.kind = kind;
        t.x = x;
        t.y = y;
        t.vx = vx;
        t.vy = vy;
        t.life = life;
        t.bobAmp = bobAmp;
        t.bobSpeed = bobSpeed;
        t.phase = phase;
        items.add(t);
        return t;
    }

    void tick(float dt) {
        for (int i = items.size() - 1; i >= 0; i--) {
            Target t = items.get(i);
            t.age += dt;
            if (t.popped) {
                t.popT += dt;
                if (t.popT >= POP_TIME) items.remove(i);
                continue;
            }
            t.x += t.vx * dt;
            t.y += t.vy * dt;
            if (t.age > t.life || t.x < minX - 30f || t.x > maxX + 30f) items.remove(i);
        }
    }

    /** Pops the nearest live target within radius of x,y. Returns it, or null on a miss. */
    Target tap(float x, float y, float radius) {
        Target best = null;
        float bestD = radius * radius;
        for (Target t : items) {
            if (t.popped) continue;
            float dx = t.x - x, dy = t.yNow() - y, d = dx * dx + dy * dy;
            if (d <= bestD) {
                bestD = d;
                best = t;
            }
        }
        if (best != null) {
            best.popped = true;
            best.popT = 0f;
            popCount++;
        }
        return best;
    }

    /** How many can still be tapped. */
    int live() {
        int n = 0;
        for (Target t : items) if (!t.popped) n++;
        return n;
    }

    int live(int kind) {
        int n = 0;
        for (Target t : items) if (!t.popped && t.kind == kind) n++;
        return n;
    }

    /** The live target closest to the middle of the area (for hints), or null. */
    Target first() {
        for (Target t : items) if (!t.popped) return t;
        return null;
    }

    /** Pops the oldest live target without a finger (the help of the tests). Returns it or null. */
    Target popOne() {
        Target t = first();
        if (t != null) {
            t.popped = true;
            t.popT = 0f;
            popCount++;
        }
        return t;
    }
}
