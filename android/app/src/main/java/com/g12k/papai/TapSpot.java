package com.g12k.papai;

/** One fixed thing that reacts to a tap (the cat, a lamp, a bird on a wire): a hit area, a cooldown and a reaction timer. Pure rules. */
final class TapSpot {
    float x, y;
    final float radius, cooldown;
    float since = 99f, cool;
    int taps;

    TapSpot(float x, float y, float radius, float cooldown) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.cooldown = cooldown;
    }

    void tick(float dt) {
        since += dt;
        cool = Math.max(0f, cool - dt);
    }

    boolean hit(float px, float py) {
        float dx = px - x, dy = py - y;
        return dx * dx + dy * dy <= radius * radius;
    }

    /** A tap: true when it hit and the spot was not cooling down. */
    boolean tap(float px, float py) {
        if (cool > 0f || !hit(px, py)) return false;
        cool = cooldown;
        since = 0f;
        taps++;
        return true;
    }

    /** True for a short time after a tap, for the reaction animation. */
    boolean reacting(float seconds) {
        return since < seconds;
    }
}
