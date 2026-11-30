package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The life around the crossing (no Android classes): birds in the sky and on the wire, people walking on the far sidewalk,
 * a neighbor who waits at the far curb and crosses towards us on the walking man, and the clouds.
 */
final class TrafficLightLife {
    static final class Bird {
        float x, y, vx, flap;
        /** Sitting on the wire until this many seconds pass. */
        float perch;
    }

    static final class Walker {
        float x, speed, step;
        int dir, shirt, skin, hair;
        boolean child, dog;
    }

    final List<Bird> birds = new ArrayList<>();
    final List<Walker> walkers = new ArrayList<>();
    final float[] clouds = new float[4];
    private final Random rnd;
    private final float viewW;
    /** The neighbor across the street: 0 waiting at the far curb, then 0..1 crossing towards us, then gone. */
    float neighborT;
    int neighborShirt;
    boolean neighborGone;

    TrafficLightLife(Random rnd, float viewW) {
        this.rnd = rnd;
        this.viewW = viewW;
        for (int i = 0; i < 4; i++) {
            Bird b = new Bird();
            b.x = rnd.nextFloat() * viewW;
            b.y = 20 + rnd.nextFloat() * 30;
            b.vx = (rnd.nextBoolean() ? 1 : -1) * (14 + rnd.nextFloat() * 14);
            b.flap = rnd.nextFloat() * 6;
            b.perch = i < 2 ? 2 + rnd.nextFloat() * 6 : 0;
            birds.add(b);
        }
        for (int i = 0; i < 3; i++) walkers.add(walker(rnd.nextFloat() * viewW));
        for (int i = 0; i < clouds.length; i++) clouds[i] = rnd.nextFloat() * (viewW + 80);
        newNeighbor();
    }

    void newNeighbor() {
        neighborT = 0;
        neighborGone = false;
        neighborShirt = rnd.nextInt(6);
    }

    private Walker walker(float x) {
        Walker w = new Walker();
        w.x = x;
        w.dir = rnd.nextBoolean() ? 1 : -1;
        w.speed = 10 + rnd.nextFloat() * 10;
        w.shirt = rnd.nextInt(6);
        w.skin = rnd.nextInt(3);
        w.hair = rnd.nextInt(3);
        w.child = rnd.nextInt(3) == 0;
        w.dog = !w.child && rnd.nextInt(4) == 0;
        w.step = rnd.nextFloat();
        return w;
    }

    /** One frame. walk: the walking man is green (the neighbor crosses). */
    void tick(float dt, boolean walk) {
        for (Bird b : birds) {
            if (b.perch > 0) {
                b.perch -= dt;
                continue;
            }
            b.x += b.vx * dt;
            b.flap += dt * 9;
            b.y += (float) Math.sin(b.flap * 0.3f) * dt * 4;
            if (b.x < -20 || b.x > viewW + 20) {
                b.vx = -b.vx;
                b.y = 16 + rnd.nextFloat() * 34;
                if (rnd.nextInt(3) == 0) b.perch = 3 + rnd.nextFloat() * 5;
            }
        }
        for (int i = 0; i < walkers.size(); i++) {
            Walker w = walkers.get(i);
            w.x += w.dir * w.speed * dt;
            w.step += dt * w.speed * 0.2f;
            if (w.x < -24 || w.x > viewW + 24) {
                Walker n = walker(0);
                n.x = n.dir > 0 ? -20 : viewW + 20;
                walkers.set(i, n);
            }
        }
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] -= dt * (3 + i);
            if (clouds[i] < -50) clouds[i] = viewW + 40;
        }
        if (!neighborGone && (walk || neighborT > 0)) {
            neighborT += dt / 3.6f;
            if (neighborT >= 1.6f) neighborGone = true;
        }
    }

    /** The perched birds fly off (a car honked). */
    void scare() {
        for (Bird b : birds) if (b.perch > 0) b.perch = 0;
    }
}
