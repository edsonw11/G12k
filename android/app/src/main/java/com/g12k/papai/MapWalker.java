package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The marker on the map (the boy and his companion). It never walks by itself: it walks along the path only while the
 * child holds a finger down (on an arrow or on the path ahead) and stops when the finger is let go. It never walks past
 * the frontier (the next node to play) and never leaves the path. Passing a pad it stops for a moment, so a pad is easy
 * to land on. Positions are node indexes with a fraction (see MapLayout). No Android classes.
 */
final class MapWalker {
    /** Pads per second. */
    static final float SPEED = 1.1f;
    /** A press shorter than this is a tap: it does not walk (a tap on a node shows a hint). */
    static final float HOLD_DELAY = 0.12f;
    /** The short stop on every pad passed while walking. */
    static final float PAD_PAUSE = 0.3f;
    /** Let go this close to a pad and the marker stands on it. */
    static final float SNAP = 0.15f;
    /** A dust puff every step, kept for PUFF_LIFE seconds. */
    static final float STEP = 0.22f, PUFF_LIFE = 0.45f;

    float pos;
    /** The furthest position allowed: the frontier pad. */
    float max;
    boolean pressed, moving;
    float pressTime, walkTime;
    /** +1 walking on along the path, -1 walking back (the last way it went). */
    int dir = 1;
    private float target, pause, stepTime;
    /** Dust puffs: {position on the path, age}. */
    final List<float[]> puffs = new ArrayList<>();

    /** Stands on a pad (no animation). */
    void place(int pad) {
        pos = Math.max(0, Math.min(max, pad));
        pressed = false;
        moving = false;
        pause = 0;
        puffs.clear();
    }

    /** A finger goes down: walk toward that path position while it stays down. */
    void press(float toward) {
        pressed = true;
        pressTime = 0;
        target = clamp(toward);
    }

    /** The finger moves while down. */
    void retarget(float toward) {
        if (pressed) target = clamp(toward);
    }

    /** The finger goes up: the marker stops right there (on the pad when it is very close to one). */
    void release() {
        pressed = false;
        moving = false;
        float r = Math.round(pos);
        if (Math.abs(pos - r) <= SNAP && r <= max) pos = r;
    }

    void update(float dt) {
        for (int i = puffs.size() - 1; i >= 0; i--) {
            float[] p = puffs.get(i);
            p[1] += dt;
            if (p[1] > PUFF_LIFE) puffs.remove(i);
        }
        moving = false;
        if (!pressed) return;
        pressTime += dt;
        if (pressTime < HOLD_DELAY) return;
        if (pause > 0) {
            pause -= dt;
            return;
        }
        float d = target - pos;
        if (Math.abs(d) < 1e-4f) return;
        int way = d > 0 ? 1 : -1;
        float next = pos + way * Math.min(Math.abs(d), SPEED * dt);
        float from = pos;
        // passing a pad on the way (not the one it starts from): stop on it for a moment
        float pad = way > 0 ? (float) Math.floor(next) : (float) Math.ceil(next);
        boolean crossed = way > 0 ? pad > from + 1e-4f : pad < from - 1e-4f;
        if (crossed) {
            next = pad;
            if (Math.abs(target - pad) > 1e-4f) pause = PAD_PAUSE;
        }
        pos = clamp(next);
        dir = way;
        moving = pos != from;
        if (!moving) return;
        walkTime += dt;
        stepTime += dt;
        if (stepTime >= STEP) {
            stepTime -= STEP;
            puffs.add(new float[]{pos, 0});
        }
    }

    /** The pad the marker stands on, or -1 between two pads or while walking. */
    int pad() {
        float r = Math.round(pos);
        return !moving && Math.abs(pos - r) < 1e-4f ? (int) r : -1;
    }

    private float clamp(float p) {
        return Math.max(0, Math.min(max, p));
    }
}
