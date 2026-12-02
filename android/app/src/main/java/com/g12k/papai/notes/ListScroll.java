package com.g12k.papai.notes;

/**
 * Vertical drag scrolling for a list on a touch screen, plus the tap test: a finger that moved less than SLOP counts as a
 * tap on lift. Rows are a fixed height. No Android classes.
 */
public final class ListScroll {
    public static final float SLOP = 4f;

    private final float rowH, viewH;
    private int rows;
    private float offset, startY, lastY, travel;
    private boolean down;

    public ListScroll(float rowH, float viewH) {
        this.rowH = rowH;
        this.viewH = viewH;
    }

    public void setRows(int n) {
        rows = n;
        offset = clamp(offset);
    }

    public float offset() {
        return offset;
    }

    public float maxOffset() {
        return Math.max(0, rows * rowH - viewH);
    }

    private float clamp(float v) {
        return Math.max(0, Math.min(maxOffset(), v));
    }

    public void down(float y) {
        down = true;
        startY = y;
        lastY = y;
        travel = 0;
    }

    public void move(float y) {
        if (!down) return;
        offset = clamp(offset - (y - lastY));
        travel = Math.max(travel, Math.abs(y - startY));
        lastY = y;
    }

    /** Lifts the finger: true when it was a tap (it did not drag). */
    public boolean up() {
        boolean tap = down && travel < SLOP;
        down = false;
        return tap;
    }

    /** The row under a y (from the top of the list area), or -1 outside the rows. */
    public int rowAt(float y) {
        if (y < 0 || y > viewH) return -1;
        int r = (int) ((y + offset) / rowH);
        return r >= 0 && r < rows ? r : -1;
    }

    /** The y where a row starts, from the top of the list area. */
    public float rowTop(int row) {
        return row * rowH - offset;
    }
}
