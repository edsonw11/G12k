package com.g12k.papai.racing;

/** The lane of the player car: a target lane, a smooth position for drawing and a cooldown between two lane changes. */
public final class LaneControl {
    public static final int LANES = 3;
    public static final float COOLDOWN = 0.22f;
    /** Lanes per second the drawn position slides. */
    public static final float SLIDE = 7f;

    private int lane = 1;
    private float pos = 1f, cool;

    /** Moves one lane: dir -1 is up (lane 0 is the top lane), +1 is down. Returns false when blocked by the cooldown or the road edge. */
    public boolean change(int dir) {
        if (cool > 0 || dir == 0) return false;
        int next = Math.max(0, Math.min(LANES - 1, lane + (dir < 0 ? -1 : 1)));
        if (next == lane) return false;
        lane = next;
        cool = COOLDOWN;
        return true;
    }

    /** Moves to a lane at once, with no cooldown: the car veers away after a hit. */
    public void veer(int to) {
        lane = Math.max(0, Math.min(LANES - 1, to));
        cool = COOLDOWN;
    }

    public void tick(float dt) {
        cool = Math.max(0f, cool - dt);
        float d = lane - pos, step = SLIDE * dt;
        pos += Math.abs(d) <= step ? d : Math.signum(d) * step;
    }

    /** The lane the player asked for. */
    public int lane() {
        return lane;
    }

    /** The smooth position, 0..2: what collisions and drawing use. */
    public float pos() {
        return pos;
    }

    public float cooldown() {
        return cool;
    }
}
