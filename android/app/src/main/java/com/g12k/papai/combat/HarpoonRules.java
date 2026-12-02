package com.g12k.papai.combat;

import java.util.ArrayList;
import java.util.List;

/**
 * The harpoon: a tap fires one shot straight ahead, then a short cooldown. A shot flies right at SPEED and is spent after RANGE
 * pixels or at its first hit. Rules only: the caller says what the shot touches. No Android classes, no game reference.
 */
public final class HarpoonRules {
    public static final float COOLDOWN = 0.5f, SPEED = 220f, RANGE = 300f, HALF_H = 3f;

    public static final class Shot {
        public float x, y;
        final float startX;
        boolean alive = true;

        Shot(float x, float y) {
            this.x = x;
            this.y = y;
            this.startX = x;
        }

        public boolean alive() {
            return alive;
        }

        /** How far the shot has flown, 0..RANGE. */
        public float flown() {
            return x - startX;
        }
    }

    private final List<Shot> shots = new ArrayList<>();
    private float cooldown;
    private int fired;

    public boolean canFire() {
        return cooldown <= 0f;
    }

    public float cooldownLeft() {
        return cooldown;
    }

    /** 0 (just fired) to 1 (ready): for the button. */
    public float ready() {
        return 1f - Math.min(1f, cooldown / COOLDOWN);
    }

    public int fired() {
        return fired;
    }

    /** Fires from (x, y) when the cooldown allows. Returns the shot, or null while the harpoon is reloading. */
    public Shot fire(float x, float y) {
        if (cooldown > 0f) return null;
        Shot s = new Shot(x, y);
        shots.add(s);
        cooldown = COOLDOWN;
        fired++;
        return s;
    }

    public void update(float dt) {
        cooldown = Math.max(0f, cooldown - dt);
        for (int i = shots.size() - 1; i >= 0; i--) {
            Shot s = shots.get(i);
            if (s.alive) {
                s.x += SPEED * dt;
                if (s.flown() >= RANGE) s.alive = false;
            }
            if (!s.alive) shots.remove(i);
        }
    }

    public List<Shot> shots() {
        return shots;
    }

    /** True when the shot overlaps a box centred at (cx, cy) with these half sizes. */
    public static boolean hits(Shot s, float cx, float cy, float halfW, float halfH) {
        return s.alive && Math.abs(s.x - cx) <= halfW && Math.abs(s.y - cy) <= halfH + HALF_H;
    }

    /** The first live shot that touches the box, spent by the touch; null when none does. */
    public Shot take(float cx, float cy, float halfW, float halfH) {
        for (Shot s : shots) {
            if (hits(s, cx, cy, halfW, halfH)) {
                s.alive = false;
                return s;
            }
        }
        return null;
    }
}
