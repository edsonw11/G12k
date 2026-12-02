package com.g12k.papai.input;

/**
 * A floating joystick: the centre is where the finger lands inside the zone (kept clear of the zone edges), the knob follows
 * the finger up to the max radius, and a finger that goes further drags the centre along so the thumb never runs out of
 * travel. A dead zone around the centre reads as zero. Only the finger that owns the stick can move or release it.
 * Units are virtual pixels; y grows downward (axisY +1 is down). No Android classes.
 */
public final class JoystickModel {
    /** Ring 22 mm (radius 31 vpx), knob 11 mm (diameter 31 vpx), dead zone 12 percent of the radius. */
    public static final float RING_R = 31f, KNOB_R = 15.5f, DEAD = 0.12f, EDGE_MARGIN = 17f;

    private final float zx, zy, zw, zh;
    private int owner = -1;
    private float cx, cy, kx, ky;

    /** The zone is {x, y, w, h}. */
    public JoystickModel(float[] zone) {
        zx = zone[0];
        zy = zone[1];
        zw = zone[2];
        zh = zone[3];
    }

    /** True when a finger at (x, y) would start the stick: inside the zone and no finger owns it. */
    public boolean canCapture(float x, float y) {
        return owner < 0 && x >= zx && x <= zx + zw && y >= zy && y <= zy + zh;
    }

    /** Captures the stick for this finger when it can; the centre is the landing point, kept inside the zone. */
    public boolean down(int id, float x, float y) {
        if (!canCapture(x, y)) return false;
        owner = id;
        cx = clamp(x, zx + EDGE_MARGIN + RING_R, zx + zw - EDGE_MARGIN - RING_R, zx + zw / 2);
        cy = clamp(y, zy + RING_R, zy + zh - EDGE_MARGIN - RING_R, zy + zh / 2);
        kx = cx;
        ky = cy;
        return true;
    }

    /** The owner moved: the knob follows, the centre is dragged when the finger is past the ring. True when it was the owner. */
    public boolean move(int id, float x, float y) {
        if (id != owner) return false;
        float dx = x - cx, dy = y - cy;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d > RING_R) {
            float over = d - RING_R;
            cx += dx / d * over;
            cy += dy / d * over;
            dx = x - cx;
            dy = y - cy;
            d = RING_R;
        }
        kx = cx + dx;
        ky = cy + dy;
        return true;
    }

    /** The owner lifted: the stick resets. True when it was the owner. */
    public boolean up(int id) {
        if (id != owner) return false;
        reset();
        return true;
    }

    public void reset() {
        owner = -1;
        kx = cx;
        ky = cy;
    }

    public boolean active() {
        return owner >= 0;
    }

    public int owner() {
        return owner;
    }

    /** How far the knob is from the centre: 0 inside the dead zone, up to 1 at the ring. */
    public float magnitude() {
        if (owner < 0) return 0;
        float dx = kx - cx, dy = ky - cy;
        float m = Math.min(1f, (float) Math.sqrt(dx * dx + dy * dy) / RING_R);
        return m <= DEAD ? 0 : (m - DEAD) / (1 - DEAD);
    }

    /** Horizontal output, -1 (left) to 1 (right); 0 inside the dead zone or when nobody holds the stick. */
    public float axisX() {
        return axis(kx - cx);
    }

    /** Vertical output, -1 (up) to 1 (down). */
    public float axisY() {
        return axis(ky - cy);
    }

    private float axis(float delta) {
        float len = (float) Math.sqrt((kx - cx) * (kx - cx) + (ky - cy) * (ky - cy));
        if (owner < 0 || len == 0) return 0;
        return delta / len * magnitude();
    }

    public float centerX() {
        return cx;
    }

    public float centerY() {
        return cy;
    }

    public float knobX() {
        return kx;
    }

    public float knobY() {
        return ky;
    }

    private static float clamp(float v, float lo, float hi, float whenEmpty) {
        if (lo > hi) return whenEmpty;
        return Math.max(lo, Math.min(hi, v));
    }
}
