package com.g12k.papai.racing;

/**
 * Reads one finger of the motorbike ride: a horizontal drag steers one lane at a time (each DRAG_STEP of travel), a vertical swipe
 * is a trick (up a flip, down a wheelie) and a short touch is a tap. No Android classes.
 */
public final class SwipeInput {
    public enum Gesture { NONE, LEFT, RIGHT, UP, DOWN, TAP }

    public static final float DRAG_STEP = 14f, SWIPE_MIN = 16f;

    private boolean active, moved;
    private float ax, ay;

    public void down(float x, float y) {
        active = true;
        moved = false;
        ax = x;
        ay = y;
    }

    /** The finger moved: a gesture is reported once, then the travel starts again from here. */
    public Gesture move(float x, float y) {
        if (!active) return Gesture.NONE;
        float dx = x - ax, dy = y - ay;
        if (Math.abs(dx) >= DRAG_STEP && Math.abs(dx) >= Math.abs(dy)) {
            return reanchor(x, y, dx < 0 ? Gesture.LEFT : Gesture.RIGHT);
        }
        if (Math.abs(dy) >= SWIPE_MIN && Math.abs(dy) > Math.abs(dx)) {
            return reanchor(x, y, dy < 0 ? Gesture.UP : Gesture.DOWN);
        }
        return Gesture.NONE;
    }

    /** The finger left the screen: a TAP when it never dragged or swiped. */
    public Gesture up() {
        boolean tap = active && !moved;
        active = false;
        return tap ? Gesture.TAP : Gesture.NONE;
    }

    public void cancel() {
        active = false;
    }

    private Gesture reanchor(float x, float y, Gesture g) {
        ax = x;
        ay = y;
        moved = true;
        return g;
    }
}
