package com.g12k.papai;

/**
 * One floating target of the "pop it" screens: a balloon, a cartoon cloud monster or a robot drone carrying a letter or
 * a word, or an enemy drone (no label, it throws slow foam balls). Rules only, no Android classes. Positions are world x.
 */
final class PopTarget {
    static final int BALLOON = 0, CLOUD = 1, DRONE = 2, ENEMY = 3;
    static final float WOBBLE_T = 0.8f;

    final int kind;
    PopTargetRules.Item item;           // null for an enemy drone
    float x, y, bx, by, ax, ay, f, ph, hw, hh;
    float phase, wobble, touchCool, pop;
    float shootCool;                    // enemy: seconds before the next foam ball (the stage counts it down while visible)
    boolean popped;

    PopTarget(int kind, PopTargetRules.Item item, float x, float y) {
        this.kind = kind;
        this.item = item;
        this.bx = this.x = x;
        this.by = this.y = y;
        switch (kind) {
            case BALLOON:
                hw = 12f;
                hh = 15f;
                break;
            case CLOUD:
                hw = 19f;
                hh = 11f;
                break;
            case DRONE:
                hw = 15f;
                hh = 10f;
                break;
            default:
                hw = 14f;
                hh = 10f;
        }
        ax = 3f;
        ay = 5f;
        f = 1.4f;
    }

    boolean enemy() {
        return kind == ENEMY;
    }

    boolean alive() {
        return !popped;
    }

    /** Floats around its base point. calm 1 is normal; a smaller value slows the float (an idle child gets calmer targets). */
    void move(float dt, float calm) {
        phase += dt * f * calm;
        x = bx + ax * calm * (float) Math.cos(ph + phase);
        y = by + ay * calm * (float) Math.sin(ph + phase);
        wobble = Math.max(0f, wobble - dt);
        touchCool = Math.max(0f, touchCool - dt);
        if (popped) pop += dt;
    }

    void wobble() {
        wobble = WOBBLE_T;
    }

    /** True when a point (world x, y) is inside the target grown by margin pixels. */
    boolean contains(float px, float py, float margin) {
        return Math.abs(px - x) < hw + margin && Math.abs(py - y) < hh + margin;
    }
}
