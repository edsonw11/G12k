package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The cartoon cannon of the "pop it" screens: rules only, no Android classes. Unlimited ammo, a short cooldown
 * (COOLDOWN seconds). The shots are confetti balls, water balloons (a clear arc) and star missiles (a straight line), in
 * turn. A shot aimed at a target gets a little help (it homes in), so a small child still hits. A hit pops the target
 * into confetti bits. Enemy drones throw slow foam balls (screen coordinates), cooled down longer after every restart.
 */
final class PopShooter {
    static final float COOLDOWN = 0.4f, SHOT_SPEED = 170f, LIFE = 1.8f, HOMING = 7f, ARC_G = 70f, HIT_PAD = 4f;
    static final int CONFETTI = 0, WATER = 1, STAR = 2;
    static final float FOAM_SPEED = 62f, FOAM_R = 4f;

    static final class Shot {
        float x, y, vx, vy, age;
        int kind;
        PopTarget lock;
        boolean dead;
    }

    /** A slow foam ball of an enemy drone, in screen coordinates. */
    static final class Foam {
        float x, y, vx, vy, age;
        boolean dead;
    }

    /** A bit of confetti or a star (world coordinates). */
    static final class Bit {
        float x, y, vx, vy, age;
        int color;
        boolean star;
    }

    interface Hits {
        void onHit(PopTarget target, Shot shot);
    }

    final List<Shot> shots = new ArrayList<>();
    final List<Foam> foams = new ArrayList<>();
    final List<Bit> bits = new ArrayList<>();
    float cooldown, sinceShot;
    int fired;

    boolean ready() {
        return cooldown <= 0f;
    }

    /** Time in seconds before an enemy throws again: longer after every restart, so a struggling child gets calmer enemies. */
    static float enemyCooldown(int restarts) {
        return 3.6f * (1f + 0.5f * Math.max(0, restarts));
    }

    /** The best target for a shot from x: an enemy ahead first, then the answer, then the nearest one (null when none). */
    static PopTarget pick(List<PopTarget> targets, float fromX, float maxX, PopTargetRules rules) {
        PopTarget enemy = null, answer = null, any = null;
        for (PopTarget t : targets) {
            if (t.popped || t.x < fromX + 16f || t.x > maxX) continue;
            if (t.enemy()) {
                if (enemy == null || t.x < enemy.x) enemy = t;
            } else {
                if (rules != null && rules.isAnswer(t.item) && (answer == null || t.x < answer.x)) answer = t;
                if (any == null || t.x < any.x) any = t;
            }
        }
        return enemy != null ? enemy : answer != null ? answer : any;
    }

    /** Fires from (mx, my) at a target (null: straight ahead). Returns the shot, or null while the cannon cools down. */
    Shot fire(float mx, float my, PopTarget aim) {
        if (cooldown > 0f) return null;
        Shot s = new Shot();
        s.kind = fired % 3;
        s.x = mx;
        s.y = my;
        fired++;
        cooldown = COOLDOWN;
        sinceShot = 0f;
        if (aim == null) {
            s.vx = SHOT_SPEED * (s.kind == WATER ? 0.8f : 1f);
            s.vy = s.kind == WATER ? -22f : 0f;
        } else {
            float dx = aim.x - mx, dy = aim.y - my;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            float t = Math.max(0.2f, dist / SHOT_SPEED);
            if (s.kind == WATER) {
                s.vx = dx / t;
                s.vy = (dy - 0.5f * ARC_G * t * t) / t;
            } else {
                s.vx = dx / t;
                s.vy = dy / t;
                s.lock = aim;
            }
        }
        shots.add(s);
        return s;
    }

    /** Moves the shots, pops what they touch, ages the confetti. Targets are in world x like the shots. */
    void step(float dt, List<PopTarget> targets, Hits hits) {
        cooldown = Math.max(0f, cooldown - dt);
        sinceShot += dt;
        for (Shot s : shots) {
            s.age += dt;
            if (s.kind == WATER) s.vy += ARC_G * dt;
            if (s.lock != null && !s.lock.popped) {
                float dx = s.lock.x - s.x, dy = s.lock.y - s.y;
                float d = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
                float k = Math.min(1f, HOMING * dt);
                s.vx += (dx / d * SHOT_SPEED - s.vx) * k;
                s.vy += (dy / d * SHOT_SPEED - s.vy) * k;
            }
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            if (s.age > LIFE || s.y < 0f || s.y > 190f) s.dead = true;
            if (s.dead) continue;
            for (PopTarget t : targets) {
                // a shot aimed at a target only pops that one (a tap on a target hits it, whatever floats in between)
                if (t.popped || (s.lock != null && !s.lock.popped && t != s.lock) || !t.contains(s.x, s.y, HIT_PAD)) continue;
                s.dead = true;
                hits.onHit(t, s);
                break;
            }
        }
        for (int i = shots.size() - 1; i >= 0; i--) if (shots.get(i).dead) shots.remove(i);
        for (int i = bits.size() - 1; i >= 0; i--) {
            Bit b = bits.get(i);
            b.age += dt;
            b.vy += 60f * dt;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            if (b.age > 0.9f) bits.remove(i);
        }
    }

    /** A burst of confetti (and a few stars) around a point. */
    void burst(float x, float y, Random r, int n) {
        for (int i = 0; i < n; i++) {
            Bit b = new Bit();
            double a = r.nextDouble() * Math.PI * 2;
            float v = 20f + r.nextFloat() * 50f;
            b.x = x;
            b.y = y;
            b.vx = (float) Math.cos(a) * v;
            b.vy = (float) Math.sin(a) * v - 25f;
            b.color = r.nextInt(5);
            b.star = i % 4 == 0;
            bits.add(b);
        }
    }

    /** An enemy throws a slow foam ball from screen (sx, sy) aimed at the aircraft at (px, py). */
    void throwFoam(float sx, float sy, float px, float py) {
        Foam f = new Foam();
        f.x = sx;
        f.y = sy;
        float dx = px - sx, dy = py - sy;
        float d = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
        f.vx = dx / d * FOAM_SPEED;
        f.vy = dy / d * FOAM_SPEED;
        foams.add(f);
    }

    /** Moves the foam balls (screen coordinates). Returns how many touched the aircraft box (and removes them). */
    int stepFoam(float dt, float px, float py, float hw, float hh) {
        int hit = 0;
        for (Foam f : foams) {
            f.age += dt;
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            if (Math.abs(f.x - px) < hw + FOAM_R && Math.abs(f.y - py) < hh + FOAM_R) {
                f.dead = true;
                hit++;
            } else if (f.x < -10f || f.y < -10f || f.y > 200f || f.age > 8f) {
                f.dead = true;
            }
        }
        for (int i = foams.size() - 1; i >= 0; i--) if (foams.get(i).dead) foams.remove(i);
        return hit;
    }

    void clear() {
        shots.clear();
        foams.clear();
        bits.clear();
        cooldown = 0f;
        sinceShot = 0f;
    }
}
